# Release Signing

Pennywise keeps release signing keys outside the repository.

1. Run `.\scripts\create-release-keystore.ps1` to generate a 4096-bit RSA PKCS12 keystore at `%USERPROFILE%\.pennywise-signing\pennywise-release.p12` with restricted NTFS ACLs and write git-ignored `keystore.properties`.
2. Back up the `.p12` file and password in a secure password manager.
3. Never commit `keystore.properties` or any `.p12`/`.jks` file.
