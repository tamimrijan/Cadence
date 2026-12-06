# Release Signing

Signing credentials and private keys are never committed to this repository (`.gitignore` excludes `keystore.properties`, `*.p12`, `*.jks`, `*.keystore`, and `dist/`).

## One-Time Keystore Generation
Run:

```powershell
.\scripts\create-release-keystore.ps1
```

This creates a 4096-bit RSA PKCS12 keystore outside the repository at `%USERPROFILE%\.cadence-signing\cadence-release.p12`, locks down Windows ACLs with `icacls`, and writes a local git-ignored `keystore.properties` in the project root.

## CI / Environment Variables
You can also pass signing values via environment variables instead of `keystore.properties`:
- `CADENCE_KEYSTORE`
- `CADENCE_KEYSTORE_PASSWORD`
- `CADENCE_KEY_ALIAS`
- `CADENCE_KEY_PASSWORD`
