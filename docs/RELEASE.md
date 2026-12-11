# Release Process

1. Update `versionCode` and `versionName` in `app/build.gradle.kts` and document changes in `CHANGELOG.md`.
2. Refresh screenshots if UI changed: `.\gradlew.bat :app:testDebugUnitTest -Pscreenshots`.
3. Run `.\scripts\build-release.ps1`, which executes `clean`, `:app:testDebugUnitTest`, `:app:lintRelease`, `:app:assembleRelease`, verifies the APK signature with `apksigner`, and writes `dist\Pennywise-v<version>.apk` plus `.sha256`.
