# Runs unit tests, release lint, builds the signed Release APK,
# verifies APK signatures with apksigner, and exports SHA-256 checksum to dist/.

$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path "$PSScriptRoot\..").Path
Push-Location $repoRoot

try {
    Write-Host "==> Running clean, unit tests, lintRelease, and assembleRelease..."
    & .\gradlew.bat clean :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle release build failed with exit code $LASTEXITCODE"
    }

    $apkSource = Join-Path $repoRoot "app\build\outputs\apk\release\app-release.apk"
    if (-not (Test-Path $apkSource)) {
        throw "Expected signed release APK at $apkSource, but it was not found. Did you run scripts\create-release-keystore.ps1?"
    }

    $sdkDir = "$env:LOCALAPPDATA\Android\Sdk"
    $apksigner = Get-ChildItem "$sdkDir\build-tools" -Recurse -Filter "apksigner.bat" |
        Sort-Object FullName -Descending |
        Select-Object -First 1 -ExpandProperty FullName

    if ($apksigner) {
        Write-Host "==> Verifying APK signature with $apksigner..."
        & $apksigner verify --verbose --print-certs $apkSource
        if ($LASTEXITCODE -ne 0) {
            throw "apksigner verification failed!"
        }
    }

    $distDir = Join-Path $repoRoot "dist"
    New-Item -ItemType Directory -Force -Path $distDir | Out-Null

    $versionMatch = Select-String -Path (Join-Path $repoRoot "app\build.gradle.kts") -Pattern 'versionName\s*=\s*"([^"]+)"'
    $version = if ($versionMatch) { $versionMatch.Matches[0].Groups[1].Value } else { "1.0.0" }
    $destApk = Join-Path $distDir "Cadence-v$version.apk"
    Copy-Item -Force $apkSource $destApk

    $hash = (Get-FileHash -Algorithm SHA256 -Path $destApk).Hash.ToLowerInvariant()
    "$hash  Cadence-v$version.apk" | Set-Content -Path "$destApk.sha256" -Encoding ASCII

    $sizeMb = [Math]::Round((Get-Item $destApk).Length / 1MB, 2)
    Write-Host ""
    Write-Host "Release APK ready: $destApk ($sizeMb MB)"
    Write-Host "SHA-256:           $hash"
} finally {
    Pop-Location
}
