$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

Write-Host "Running clean, unit tests, lintRelease, and assembleRelease..."
& .\gradlew.bat clean :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw "Gradle release build failed." }

$ApkPath = "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $ApkPath)) {
    $ApkPath = "app\build\outputs\apk\release\app-release-unsigned.apk"
}
if (-not (Test-Path $ApkPath)) { throw "Release APK not found." }

$BuildTools = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" | Sort-Object Name -Descending | Select-Object -First 1
if ($BuildTools -and $ApkPath -notlike "*unsigned*") {
    $ApkSigner = Join-Path $BuildTools.FullName "apksigner.bat"
    if (Test-Path $ApkSigner) {
        & $ApkSigner verify --verbose --print-certs $ApkPath
        if ($LASTEXITCODE -ne 0) { throw "apksigner verification failed." }
    }
}

$GradleFile = Get-Content "app\build.gradle.kts" -Raw
$VersionMatch = [regex]::Match($GradleFile, 'versionName\s*=\s*"([^"]+)"')
$VersionName = if ($VersionMatch.Success) { $VersionMatch.Groups[1].Value } else { "1.0.0" }

New-Item -ItemType Directory -Force -Path "dist" | Out-Null
$OutApk = "dist\Pennywise-v$VersionName.apk"
Copy-Item -Path $ApkPath -Destination $OutApk -Force

$Hash = (Get-FileHash -Path $OutApk -Algorithm SHA256).Hash.ToLowerInvariant()
Set-Content -Path "$OutApk.sha256" -Value "$Hash  Pennywise-v$VersionName.apk" -Encoding ASCII

$SizeMb = [math]::Round((Get-Item $OutApk).Length / 1MB, 2)
Write-Host "Release APK ready: $OutApk ($SizeMb MB)"
Write-Host "SHA-256: $Hash"
