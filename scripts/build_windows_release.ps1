param(
    [string]$CopyToDir = "Z:\0\RuSmotrim\Install\windows",
    [switch]$SkipTests
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$gradleText = Get-Content (Join-Path $root "app\build.gradle.kts") -Raw
if ($gradleText -match 'versionName\s*=\s*"([^"]+)"') {
    $version = $Matches[1]
} else {
    throw "Cannot detect versionName in app/build.gradle.kts"
}
$versionCode = if ($gradleText -match 'versionCode\s*=\s*(\d+)') { $Matches[1] } else { "100" }

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$desktopBuildConfig = Join-Path $root "desktop\src\main\kotlin\com\rusmotrim\app\BuildConfig.kt"
if (Test-Path $desktopBuildConfig) {
    $bc = [System.IO.File]::ReadAllText($desktopBuildConfig, $utf8NoBom)
    $bc = $bc -replace 'VERSION_CODE:\s*Int\s*=\s*\d+', "VERSION_CODE: Int = $versionCode"
    $bc = $bc -replace 'VERSION_NAME:\s*String\s*=\s*"[^"]+"', "VERSION_NAME: String = `"$version`""
    [System.IO.File]::WriteAllText($desktopBuildConfig, $bc, $utf8NoBom)
}
$desktopGradle = Join-Path $root "desktop\build.gradle.kts"
if (Test-Path $desktopGradle) {
    $dg = [System.IO.File]::ReadAllText($desktopGradle, $utf8NoBom)
    $dg = $dg -replace 'packageVersion\s*=\s*"[^"]+"', "packageVersion = `"$version.0`""
    [System.IO.File]::WriteAllText($desktopGradle, $dg, $utf8NoBom)
}

Write-Host "=== Building RuSmotrim Windows 11 Release v$version ===" -ForegroundColor Cyan
$tasks = @()
if (-not $SkipTests) {
    $tasks += ":desktop:test"
    $tasks += ":app:testDebugUnitTest"
}
$tasks += ":desktop:createReleaseDistributable"

& .\gradlew.bat @tasks --no-daemon
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$winOutDir = Join-Path $root "releases\windows"
New-Item -ItemType Directory -Force -Path $winOutDir | Out-Null

$builtAppDir = Join-Path $root "desktop\build\compose\binaries\main-release\app\RuSmotrim"
if (-not (Test-Path (Join-Path $builtAppDir "RuSmotrim.exe"))) {
    throw "Packaged RuSmotrim.exe not found in $builtAppDir"
}

$running = Get-Process -Name "RuSmotrim" -ErrorAction SilentlyContinue
if ($running) {
    $running | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Milliseconds 800
}
$readyAppDir = Join-Path $winOutDir "RuSmotrim"
New-Item -ItemType Directory -Force -Path $readyAppDir | Out-Null
Get-ChildItem -Path $readyAppDir -Force -ErrorAction SilentlyContinue | Where-Object { $_.Name -ne "data" -and $_.Name -ne ".portable" } | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
Copy-Item -Path (Join-Path $builtAppDir "*") -Destination $readyAppDir -Recurse -Force

$portableStaging = Join-Path $root "desktop\build\compose\tmp\portable_staging"
if (Test-Path $portableStaging) { Remove-Item $portableStaging -Recurse -Force }
New-Item -ItemType Directory -Force -Path $portableStaging | Out-Null
$portableInner = Join-Path $portableStaging "RuSmotrim"
Copy-Item -Path $builtAppDir -Destination $portableInner -Recurse -Force
Set-Content -Path (Join-Path $portableInner ".portable") -Value "RuSmotrim Portable Mode (stores settings, databases and downloads in .\data\)" -Encoding UTF8
$portableZip = Join-Path $winOutDir "RuSmotrim-v$version-Win11-Portable.zip"
Compress-Archive -Path $portableInner -DestinationPath $portableZip -CompressionLevel Optimal -Force
Remove-Item $portableStaging -Recurse -Force

Write-Host "[OK] Windows 11 Release & Portable ZIP ready in $winOutDir" -ForegroundColor Green
if ($CopyToDir -and $CopyToDir.Trim() -ne "") {
    $qualifier = Split-Path -Qualifier $CopyToDir -ErrorAction SilentlyContinue
    if (-not $qualifier -or (Test-Path "$qualifier\")) {
        New-Item -ItemType Directory -Force -Path $CopyToDir | Out-Null
        Copy-Item -Path $portableZip -Destination (Join-Path $CopyToDir (Split-Path -Leaf $portableZip)) -Force
        Write-Host "[OK] Mirrored Portable ZIP to $CopyToDir" -ForegroundColor Green
    }
}
