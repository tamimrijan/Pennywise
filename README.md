<div align="center">
  <img src="docs/logo.svg" alt="Pennywise Logo" width="96" height="96" />
  <h1>Pennywise</h1>
  <p><strong>Spend wisely. Live freely.</strong></p>
  <p>
    An offline-first Android personal finance app for daily expenses, monthly income, budgets,
    automated recurring bills, and lending/borrowing records.
  </p>
  <p>
    <a href="../../releases/latest">
      <img src="https://img.shields.io/badge/Download_APK-v2.6.1_(2.56_MB)-006A65?style=for-the-badge&logo=android&logoColor=82D5CE" alt="Download Pennywise APK v2.6.1" />
    </a>
  </p>
  <p>
    <a href="#download--install">Download</a> &nbsp;·&nbsp;
    <a href="#features">Features</a> &nbsp;·&nbsp;
    <a href="#screenshots">Screenshots</a> &nbsp;·&nbsp;
    <a href="#tech-stack">Tech Stack</a> &nbsp;·&nbsp;
    <a href="#building-locally">Build Locally</a>
  </p>
</div>

---

## Why Pennywise

Most personal finance apps force cloud accounts, fill the screen with ads, or ignore how everyday money actually moves between friends, family, cash, and mobile wallets like bKash, Nagad, and Rocket.

Pennywise keeps everything on your phone. `android.permission.INTERNET` is intentionally omitted from the manifest. Every calculation uses exact integer minor units (paisa/cents) in a local SQLite database, wrapped in a clean Material 3 Expressive interface.

## Download & Install

Grab the signed release APK from the [GitHub Releases](../../releases/latest) page:

| Release | Android Version | APK Size | SHA-256 Checksum |
| :--- | :--- | :--- | :--- |
| **v2.6.1** | Android 8.0+ (API 26+) | 2.56 MB | `ac959013d423875d7699b2ebce51c928728552b242ae958f44ac0162c153ed79` |

1. Download `Pennywise-v2.6.1.apk` from [Releases](../../releases/latest).
2. Open the APK on your Android phone and allow installation from your browser or file manager if prompted.
3. Set up your 4-digit App PIN (and optionally enable Fingerprint unlock) on first launch.

## Features

| Area | What it does |
| :--- | :--- |
| **Financial Dashboard** | Separates **Available Cash** from **Net Balance** using double-entry cashflow logic, with monthly earned income, monthly expenses, receivables, payables, upcoming deadlines, budget alerts, and quick actions. |
| **Daily Expenses & Income** | Fast entry with remembered recent category & payment method, native Material 3 Date Picker, one-tap presets (Breakfast, Lunch, Dinner, Tea, Transport, Mobile recharge, Internet bill), compact pill search, and a dedicated Filter & Sort sheet. |
| **Payment Methods** | Built-in support for Cash, bKash, Nagad, Rocket, Bank Account, Debit/Credit Card, and Mobile Recharge, plus custom payment methods. |
| **Lending & Borrowing** | Contact profiles with local-only phone contact suggestions (`READ_CONTACTS`), chronological Active and Settled records, partial repayments with animated progress bars, and overdue tracking. |
| **Automated Recurring Rules** | Daily, weekly, monthly, yearly, and custom-interval schedules powered by `WorkManager` with boot/resume catch-up, unique SQLite occurrence keys to prevent duplicates, auto-record vs confirm-first mode, and 1-tap Pause, Resume, Skip, and Record actions. |
| **App Security** | Separate 4-digit Pennywise App PIN (salted 120,000-iteration PBKDF2-HMAC-SHA256 wrapped with Android Keystore AES-256-GCM), dedicated `Unlock with Fingerprint` via Android `BiometricPrompt`, Forgot PIN recovery via Android Device Credential, 30-second background auto-lock, and progressive cooldowns without wiping data. |
| **Reports & Calendar** | Monthly and yearly interactive Canvas charts (income vs expense bars, daily spending trend, category donut, payment method breakdown, 6-month comparison) plus a full Financial Calendar. |
| **Offline Backup & Restore** | Re-authenticated JSON export and validated atomic SQLite restore through Android Storage Access Framework (SAF), with a confirmation summary before replacing local records. |

## Screenshots

<div align="center">

| Dashboard | Ledger | Lending | Reports | Settings |
| :---: | :---: | :---: | :---: | :---: |
| ![Dashboard Light](docs/screenshots/01_dashboard_light.png) | ![Ledger Light](docs/screenshots/02_ledger_light.png) | ![Lending Light](docs/screenshots/03_lending_light.png) | ![Reports Light](docs/screenshots/04_reports_light.png) | ![Settings Light](docs/screenshots/05_settings_light.png) |
| ![Dashboard Dark](docs/screenshots/01_dashboard_dark.png) | ![Ledger Dark](docs/screenshots/02_ledger_dark.png) | ![Lending Dark](docs/screenshots/03_lending_dark.png) | ![Reports Dark](docs/screenshots/04_reports_dark.png) | ![Settings Dark](docs/screenshots/05_settings_dark.png) |

</div>

## Tech Stack

- **Language:** Kotlin (`2.4.21`)
- **UI:** Jetpack Compose (`BOM 2026.11.01`) + Material 3 Expressive (`1.5.0`) + native `core-splashscreen`
- **Database:** Hand-written `SQLiteOpenHelper` (schema v3, WAL mode, foreign keys, unique recurring occurrence index)
- **Security:** `androidx.biometric:biometric`, `androidx.fragment:fragment-ktx:1.8.6`, Android Keystore AES-256-GCM, PBKDF2-HMAC-SHA256
- **Scheduling:** `androidx.work:work-runtime-ktx` (`WorkManager`) + `AlarmManager` local reminders
- **Architecture:** Manual dependency injection (`PennywiseApp`), pure JVM domain engines with zero Android imports, single `AndroidViewModel`
- **Testing:** JUnit 4 + Robolectric (SQLite, accounting, recurring, security, and backup/restore tests) + Roborazzi screenshots
- **Build:** Gradle `9.9.2`, Android Gradle Plugin `9.5.3`, R8 minification & resource shrinking (`2.56 MB` signed release APK)

No Hilt/Dagger, no Room/KSP, no Navigation Compose, and no third-party JSON reflection libraries.

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/tamimrijan/pennywise/
│       │   │   ├── domain/       # Models, FinanceEngine, ReminderEngine, RecurringEngine, SecurityEngine, BackupCodec
│       │   │   ├── data/         # SQLiteOpenHelper (v3), PennywiseRepository, SettingsRepository
│       │   │   ├── security/     # SecurityRepository (Keystore AES-GCM), BiometricHelper
│       │   │   ├── reminders/    # WorkManager RecurringSyncWorker, AlarmManager scheduler, Receivers
│       │   │   └── ui/           # Material 3 Expressive theme, animated components, Canvas charts, ViewModel, screens
│       │   └── res/
│       └── test/                 # JUnit + Robolectric tests (accounting, security, recurring, backup/restore, screenshots)
├── docs/
│   ├── logo.svg
│   ├── ARCHITECTURE.md
│   ├── TESTING.md
│   ├── SIGNING.md
│   ├── RELEASE.md
│   └── screenshots/
├── scripts/
│   ├── create-release-keystore.ps1
│   └── build-release.ps1
├── keystore.properties.example
├── CHANGELOG.md
├── PRIVACY.md
└── LICENSE
```

## Building Locally

### Requirements

- **JDK 17** (Temurin or equivalent)
- **Android SDK** with platform `android-37.2` (`minSdk 26`, `targetSdk 36`)

### Setup

1. Clone the repository:

```bash
git clone https://github.com/tamimrijan/Pennywise.git
cd Pennywise
```

2. Create `local.properties` in the project root (ignored by git):

```properties
sdk.dir=/path/to/your/Android/Sdk
```

### Run & Test

```bash
# Install debug build on a connected device or emulator
./gradlew :app:installDebug

# Run all unit and Robolectric integration tests
./gradlew :app:testDebugUnitTest
```

On Windows PowerShell, use `.\gradlew.bat`.

### Release Signing & APK Build

Pennywise has no API keys or `.env` secrets. The only optional local file is `keystore.properties` for release signing (see [keystore.properties.example](keystore.properties.example) and [docs/SIGNING.md](docs/SIGNING.md)).

```powershell
# Generate a local 4096-bit RSA PKCS12 keystore outside the repository
.\scripts\create-release-keystore.ps1

# Run clean, tests, lintRelease, signed assembleRelease, and apksigner verify
.\scripts\build-release.ps1
```

The signed APK and `.sha256` file are written to `dist/`.

## Notes & Privacy

- **Offline only:** No `INTERNET` permission is declared. Your data never leaves your phone unless you manually export a JSON backup.
- **No cloud auto-backup:** `android:allowBackup="false"` is set so financial records are not silently synced to cloud storage.
- **Local-only contacts & biometrics:** Phone contacts (`READ_CONTACTS`) are queried strictly on-device when requested, and fingerprint verification is handled entirely by Android's `BiometricPrompt`.

## License

See [LICENSE](LICENSE) for details.
