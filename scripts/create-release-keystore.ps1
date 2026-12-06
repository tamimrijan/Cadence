# Creates a 4096-bit RSA PKCS12 release keystore OUTSIDE the repository
# and writes a git-ignored keystore.properties file in the project root.

param(
    [string]$Alias = "cadence-release",
    [string]$DName = "CN=Tamim Ahmed Rijan, OU=Android, O=Cadence, L=Dhaka, C=BD"
)

$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path "$PSScriptRoot\..").Path
$keystoreDir = Join-Path $env:USERPROFILE ".cadence-signing"
$keystorePath = Join-Path $keystoreDir "cadence-release.p12"
$propsPath = Join-Path $repoRoot "keystore.properties"

if (-not (Test-Path $keystoreDir)) {
    New-Item -ItemType Directory -Force -Path $keystoreDir | Out-Null
}

function New-StrongPassword([int]$length = 28) {
    $chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#%^&*"
    $bytes = New-Object byte[] $length
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })
}

if (Test-Path $keystorePath) {
    Write-Host "Keystore already exists at $keystorePath"
    exit 0
}

$password = New-StrongPassword

& keytool -genkeypair `
    -v `
    -storetype PKCS12 `
    -keystore $keystorePath `
    -alias $Alias `
    -keyalg RSA `
    -keysize 4096 `
    -validity 10000 `
    -storepass $password `
    -keypass $password `
    -dname $DName

if ($LASTEXITCODE -ne 0) {
    throw "keytool failed with exit code $LASTEXITCODE"
}

# Restrict keystore permissions to current user only
$currentUser = "$env:USERDOMAIN\$env:USERNAME"
& icacls $keystoreDir /inheritance:r /grant:r "${currentUser}:(OI)(CI)F" | Out-Null
& icacls $keystorePath /inheritance:r /grant:r "${currentUser}:F" | Out-Null

$escapedPath = $keystorePath.Replace("\", "\\")
@"
storeFile=$escapedPath
storePassword=$password
keyAlias=$Alias
keyPassword=$password
"@ | Set-Content -Path $propsPath -Encoding ASCII

& icacls $propsPath /inheritance:r /grant:r "${currentUser}:F" | Out-Null

Write-Host "Release keystore created at: $keystorePath"
Write-Host "Signing config written to:   $propsPath (git-ignored)"
