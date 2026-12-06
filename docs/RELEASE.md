# Release Build Guide

Build, test, lint, sign, and verify the production Release APK in one step:

```powershell
.\scripts\build-release.ps1
```

What this script performs:
1. `clean :app:testDebugUnitTest :app:lintRelease :app:assembleRelease` (with R8 minification and resource shrinking enabled).
2. Verifies APK v1/v2/v3 signatures with `apksigner verify --verbose --print-certs`.
3. Copies the signed Release APK to `dist/Cadence-v<version>.apk` and writes its SHA-256 checksum to `dist/Cadence-v<version>.apk.sha256`.
