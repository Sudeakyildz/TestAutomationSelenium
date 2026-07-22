param(
    [string]$ChromeBinary = $env:CHROME_BINARY_PATH,
    [string]$ChromeDriver = $env:CHROMEDRIVER_PATH
)

$ErrorActionPreference = 'Stop'

function Resolve-Executable([string]$Configured, [string[]]$Candidates) {
    if ($Configured -and (Test-Path -LiteralPath $Configured -PathType Leaf)) {
        return (Resolve-Path -LiteralPath $Configured).Path
    }
    foreach ($candidate in $Candidates) {
        if ($candidate -and (Test-Path -LiteralPath $candidate -PathType Leaf)) {
            return (Resolve-Path -LiteralPath $candidate).Path
        }
    }
    return $null
}

function Read-Version([string]$Executable) {
    if (-not $Executable) { return $null }
    try {
        $ver = (Get-Item -LiteralPath $Executable).VersionInfo.ProductVersion
        if ($ver -and $ver -match '^\d+\.\d+\.\d+\.\d+$') { return $ver }
    } catch {}
    $output = & $Executable --version 2>&1 | Out-String
    $match = [regex]::Match($output, '(\d+)\.(\d+)\.(\d+)\.(\d+)')
    if (-not $match.Success) { throw "Version could not be read from: $Executable" }
    return $match.Value
}

$localChrome = Join-Path $PSScriptRoot "..\.chrome-testing\chrome-win64\chrome.exe"
$localDriver = Join-Path $PSScriptRoot "..\.chrome-testing\chromedriver-win64\chromedriver.exe"

$chrome = Resolve-Executable $ChromeBinary @(
    $localChrome,
    "$env:ProgramFiles\Google\Chrome\Application\chrome.exe",
    "${env:ProgramFiles(x86)}\Google\Chrome\Application\chrome.exe",
    "$env:LOCALAPPDATA\Google\Chrome\Application\chrome.exe"
)
$driver = Resolve-Executable $ChromeDriver @(
    $localDriver
)

if (-not $chrome) {
    Write-Error 'Chrome was not found. Set CHROME_BINARY_PATH to a Chrome for Testing chrome.exe.'
}
if (-not $driver) {
    Write-Error 'ChromeDriver was not found. Set CHROMEDRIVER_PATH to chromedriver.exe.'
}

$chromeVersion = Read-Version $chrome
$driverVersion = Read-Version $driver
$chromeBuild = ($chromeVersion -split '\.')[0..2] -join '.'
$driverBuild = ($driverVersion -split '\.')[0..2] -join '.'

Write-Host "Chrome       : $chromeVersion"
Write-Host "Chrome path  : $chrome"
Write-Host "ChromeDriver : $driverVersion"
Write-Host "Driver path  : $driver"

if ($chromeBuild -ne $driverBuild) {
    Write-Error "Incompatible versions. Expected the same MAJOR.MINOR.BUILD; got Chrome $chromeBuild and driver $driverBuild."
}

Write-Host 'OK: Chrome and ChromeDriver MAJOR.MINOR.BUILD versions match.' -ForegroundColor Green
