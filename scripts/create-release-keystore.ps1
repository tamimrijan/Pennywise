$ErrorActionPreference = "Stop"

$KeystoreDir = Join-Path $env:USERPROFILE ".pennywise-signing"
$KeystorePath = Join-Path $KeystoreDir "pennywise-release.p12"
$Alias = "pennywise-release"

New-Item -ItemType Directory -Force -Path $KeystoreDir | Out-Null

if (Test-Path $KeystorePath) {
    Write-Host "Keystore already exists at $KeystorePath"
    exit 0
}

$StorePass = Read-Host -Prompt "Enter new keystore password" -AsSecureString
$Bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($StorePass)
$PlainPass = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($Bstr)

& keytool -genkeypair `
    -v `
    -keystore $KeystorePath `
    -storetype PKCS12 `
    -alias $Alias `
    -keyalg RSA `
    -keysize 4096 `
    -validity 10000 `
    -storepass $PlainPass `
    -keypass $PlainPass `
    -dname "CN=Tamim Ahmed Rijan, O=Pennywise, C=BD"

if ($LASTEXITCODE -ne 0) { throw "keytool failed with exit code $LASTEXITCODE" }

# Restrict ACLs to current user only
& icacls $KeystorePath /inheritance:r /grant:r "$($env:USERNAME):(R,W)" | Out-Null

$EscapedPath = $KeystorePath.Replace("\", "\\")
$PropsContent = @"
storeFile=$EscapedPath
storePassword=$PlainPass
keyAlias=$Alias
keyPassword=$PlainPass
"@

Set-Content -Path (Join-Path $PSScriptRoot "..\keystore.properties") -Value $PropsContent -Encoding ASCII
Write-Host "Created 4096-bit PKCS12 keystore at $KeystorePath and wrote git-ignored keystore.properties."
