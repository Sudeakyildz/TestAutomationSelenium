$ErrorActionPreference = 'Stop'

$targetDir = Join-Path $PSScriptRoot "..\.chrome-testing"
if (-not (Test-Path $targetDir)) {
    New-Item -ItemType Directory -Path $targetDir -Force | Out-Null
}

Write-Host "Fetching latest Chrome for Testing download links..."
$meta = Invoke-RestMethod -Uri "https://googlechromelabs.github.io/chrome-for-testing/last-known-good-versions-with-downloads.json"
$version = $meta.channels.Stable.version
Write-Host "Latest Stable Version: $version"

$chromeUrl = ($meta.channels.Stable.downloads.chrome | Where-Object { $_.platform -eq "win64" }).url
$driverUrl = ($meta.channels.Stable.downloads.chromedriver | Where-Object { $_.platform -eq "win64" }).url

$chromeZip = Join-Path $targetDir "chrome-win64.zip"
$driverZip = Join-Path $targetDir "chromedriver-win64.zip"

if (-not (Test-Path (Join-Path $targetDir "chrome-win64\chrome.exe"))) {
    Write-Host "Downloading Chrome for Testing from $chromeUrl ..."
    Invoke-WebRequest -Uri $chromeUrl -OutFile $chromeZip
    Write-Host "Extracting Chrome..."
    Expand-Archive -Path $chromeZip -DestinationPath $targetDir -Force
    Remove-Item $chromeZip -Force
}

if (-not (Test-Path (Join-Path $targetDir "chromedriver-win64\chromedriver.exe"))) {
    Write-Host "Downloading ChromeDriver from $driverUrl ..."
    Invoke-WebRequest -Uri $driverUrl -OutFile $driverZip
    Write-Host "Extracting ChromeDriver..."
    Expand-Archive -Path $driverZip -DestinationPath $targetDir -Force
    Remove-Item $driverZip -Force
}

$chromeExe = (Resolve-Path (Join-Path $targetDir "chrome-win64\chrome.exe")).Path
$driverExe = (Resolve-Path (Join-Path $targetDir "chromedriver-win64\chromedriver.exe")).Path

Write-Host "Chrome Exe : $chromeExe"
Write-Host "Driver Exe : $driverExe"

$env:CHROME_BINARY_PATH = $chromeExe
$env:CHROMEDRIVER_PATH = $driverExe

# Verify with doctor
& (Join-Path $PSScriptRoot "browser-driver-doctor.ps1") -ChromeBinary $chromeExe -ChromeDriver $driverExe
