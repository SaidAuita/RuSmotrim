$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)

Write-Host "=== RuSmotrim: Running Unit Tests & Building Release APK ===" -ForegroundColor Cyan
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease
if ($LASTEXITCODE -ne 0) {
    throw "Gradle build failed with exit code $LASTEXITCODE"
}

$apkSrc = Join-Path $PWD "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apkSrc)) {
    throw "Release APK not found at $apkSrc"
}

$gradleText = Get-Content "app\build.gradle.kts" -Raw
if ($gradleText -match 'versionName\s*=\s*"([^"]+)"') {
    $ver = $Matches[1]
} else {
    $ver = "1.00"
}

$relDir = Join-Path $PWD "releases"
New-Item -ItemType Directory -Force -Path $relDir | Out-Null
$destApk = Join-Path $relDir "RuSmotrim-v$ver.apk"
Copy-Item $apkSrc $destApk -Force

$sizeMb = [Math]::Round((Get-Item $destApk).Length / 1MB, 2)
Write-Host "[OK] Built $destApk ($sizeMb MB)" -ForegroundColor Green

$installDir = "Z:\0\RuSmotrim\Install"
if (Test-Path "Z:\0") {
    New-Item -ItemType Directory -Force -Path $installDir | Out-Null
    Copy-Item $destApk (Join-Path $installDir "RuSmotrim-v$ver.apk") -Force
    Write-Host "[OK] Mirrored APK to $installDir\RuSmotrim-v$ver.apk" -ForegroundColor Green
}
