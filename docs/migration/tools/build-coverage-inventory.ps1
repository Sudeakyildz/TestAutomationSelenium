param(
    [string]$PlaywrightRoot = 'C:\Users\ridva\Desktop\TestAutomation',
    [string]$SeleniumRoot = 'C:\Users\ridva\Desktop\TestAutomationSelenium',
    [string]$OutputRoot = (Join-Path $PSScriptRoot '..')
)

$ErrorActionPreference = 'Stop'

function Get-LineNumber([string]$text, [int]$index) {
    if ($index -le 0) { return 1 }
    return ([regex]::Matches($text.Substring(0, $index), "`n").Count + 1)
}

function Get-Domain([string]$relativePath) {
    $normalized = $relativePath.Replace('\', '/').ToLowerInvariant()
    if ($normalized -match '(^|/)auth/') { return 'authentication' }
    if ($normalized -match '(^|/)providers/' -and $normalized -match 'storage') { return 'storage' }
    if ($normalized -match '(^|/)providers/') { return 'repository-provider' }
    if ($normalized -match '(^|/)backups/' -and $normalized -match 'scheduler') { return 'scheduler' }
    if ($normalized -match '(^|/)backups/' -and $normalized -match 'restore') { return 'restore' }
    if ($normalized -match '(^|/)audit/') { return 'audit-activity' }
    if ($normalized -match '(^|/)billing/') { return 'billing' }
    if ($normalized -match '(^|/)ui/') { return 'global-workspace-ui' }
    if ($normalized -match 'edge-case') { return 'system-edge-cases' }
    return 'other'
}

function Get-ScenarioType([string]$relativePath, [string]$title) {
    $value = ($relativePath + ' ' + $title).ToLowerInvariant()
    if ($value -match 'mock') { return 'mocked' }
    if ($value -match 'failure|error|invalid|validation|edge|wrong|empty|eksik|hata|geçersiz|gecersiz') { return 'edge-validation' }
    if ($value -match 'api') { return 'api' }
    return 'happy-functional'
}

$playwrightTests = [System.Collections.Generic.List[object]]::new()
$specRoot = Join-Path $PlaywrightRoot 'tests\e2e'
$testPattern = [regex]::new('(?ms)^\s*test(?:\.(?:skip|only|fixme))?\s*\(\s*([''"`])(?<title>.*?)\1')

Get-ChildItem -LiteralPath $specRoot -Recurse -Filter '*.spec.ts' | Sort-Object FullName | ForEach-Object {
    $content = Get-Content -LiteralPath $_.FullName -Raw -Encoding UTF8
    $relative = $_.FullName.Substring($specRoot.Length + 1)
    foreach ($match in $testPattern.Matches($content)) {
        $title = ($match.Groups['title'].Value -replace '\s+', ' ').Trim()
        $playwrightTests.Add([pscustomobject]@{
            SourceId = 'PW-' + ($playwrightTests.Count + 1).ToString('000')
            Domain = Get-Domain $relative
            ScenarioType = Get-ScenarioType $relative $title
            SourceSpec = $relative
            SourceLine = Get-LineNumber $content $match.Index
            SourceScenario = $title
            SeleniumClass = ''
            SeleniumMethod = ''
            Status = 'missing'
            MatchConfidence = 'none'
            Evidence = ($_.FullName + ':' + (Get-LineNumber $content $match.Index))
            Notes = ''
        })
    }
}

$seleniumTests = [System.Collections.Generic.List[object]]::new()
$javaRoot = Join-Path $SeleniumRoot 'src\test\java'
$javaPattern = [regex]::new('(?ms)@Test(?<annotation>\s*\([^)]*\))?\s*(?:public\s+)?(?:final\s+)?void\s+(?<method>[A-Za-z_$][A-Za-z0-9_$]*)\s*\(')

Get-ChildItem -LiteralPath $javaRoot -Recurse -Filter '*Test.java' | Sort-Object FullName | ForEach-Object {
    $content = Get-Content -LiteralPath $_.FullName -Raw -Encoding UTF8
    $relative = $_.FullName.Substring($javaRoot.Length + 1)
    foreach ($match in $javaPattern.Matches($content)) {
        $annotation = $match.Groups['annotation'].Value
        $groups = ''
        $groupsMatch = [regex]::Match($annotation, 'groups\s*=\s*\{(?<groups>[^}]*)\}')
        if ($groupsMatch.Success) {
            $groups = (($groupsMatch.Groups['groups'].Value -replace '[\"\s]', '') -replace ',', '|')
        }
        $methodName = $match.Groups['method'].Value
        $methodStart = $match.Index
        $nextTest = $content.IndexOf('@Test', $match.Index + $match.Length)
        $methodText = if ($nextTest -gt $methodStart) { $content.Substring($methodStart, $nextTest - $methodStart) } else { $content.Substring($methodStart) }
        $assertionCount = ([regex]::Matches($methodText, 'assertThat\s*\(|Assertions\.|\.should(?:Be|Have|Not)|wait\.until\s*\(')).Count
        $mainOnlySignal = $methodText -match '\$\(\"main\"\)\.shouldBe' -and $assertionCount -le 2
        $seleniumTests.Add([pscustomobject]@{
            SeleniumId = 'SE-' + ($seleniumTests.Count + 1).ToString('000')
            JavaFile = $relative
            JavaLine = Get-LineNumber $content $match.Index
            Class = $_.BaseName
            Method = $methodName
            Groups = $groups
            AssertionSignals = $assertionCount
            SkeletonSignal = $mainOnlySignal
            Evidence = ($_.FullName + ':' + (Get-LineNumber $content $match.Index))
        })
    }
}

New-Item -ItemType Directory -Path $OutputRoot -Force | Out-Null
$playwrightCsv = Join-Path $OutputRoot 'PLAYWRIGHT_SCENARIO_INVENTORY.csv'
$seleniumCsv = Join-Path $OutputRoot 'SELENIUM_TEST_INVENTORY.csv'
$playwrightTests | Export-Csv -LiteralPath $playwrightCsv -NoTypeInformation -Encoding UTF8
$seleniumTests | Export-Csv -LiteralPath $seleniumCsv -NoTypeInformation -Encoding UTF8

$domainSummary = $playwrightTests | Group-Object Domain | Sort-Object Name | ForEach-Object {
    [pscustomobject]@{ Domain = $_.Name; PlaywrightScenarios = $_.Count }
}

$summary = @()
$summary += '# Coverage Envanteri — Otomatik Çıktı'
$summary += ''
$summary += ('Üretim zamanı: ' + (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'))
$summary += ''
$summary += ('- Playwright spec: ' + (Get-ChildItem -LiteralPath $specRoot -Recurse -Filter '*.spec.ts').Count)
$summary += ('- Playwright senaryosu: ' + $playwrightTests.Count)
$summary += ('- Selenium test sınıfı: ' + (Get-ChildItem -LiteralPath $javaRoot -Recurse -Filter '*Test.java').Count)
$summary += ('- Selenium `@Test` metodu: ' + $seleniumTests.Count)
$summary += ('- Otomatik skeleton sinyali: ' + ($seleniumTests | Where-Object SkeletonSignal).Count)
$summary += ''
$summary += '## Playwright domain dağılımı'
$summary += ''
$summary += '| Domain | Senaryo |'
$summary += '|---|---:|'
foreach ($row in $domainSummary) { $summary += ('| ' + $row.Domain + ' | ' + $row.PlaywrightScenarios + ' |') }
$summary += ''
$summary += '> Bu çıktı yalnızca envanterdir. Otomatik isim eşleşmesi davranış eşdeğerliği sayılmaz; `verified` durumunu insan incelemesi ve başarılı koşum belirler.'

$summary | Set-Content -LiteralPath (Join-Path $OutputRoot 'COVERAGE_INVENTORY_SUMMARY.md') -Encoding UTF8

[pscustomobject]@{
    PlaywrightSpecs = (Get-ChildItem -LiteralPath $specRoot -Recurse -Filter '*.spec.ts').Count
    PlaywrightScenarios = $playwrightTests.Count
    SeleniumClasses = (Get-ChildItem -LiteralPath $javaRoot -Recurse -Filter '*Test.java').Count
    SeleniumTests = $seleniumTests.Count
    SkeletonSignals = ($seleniumTests | Where-Object SkeletonSignal).Count
    PlaywrightInventory = $playwrightCsv
    SeleniumInventory = $seleniumCsv
} | ConvertTo-Json
