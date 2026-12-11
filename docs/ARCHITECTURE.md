# Architecture

Pennywise uses a lean, single-module Android architecture without heavy codegen or reflection frameworks:

- **Manual Dependency Injection (`PennywiseApp.kt`):** Singletons (`PennywiseDbHelper`, `PennywiseRepository`, `SettingsRepository`) are lazily initialized in `Application` and accessed via `Context.graph`.
- **Pure Domain Layer (`domain/`):** Zero Android imports. All financial math uses exact `Long` minor units (paisa/cents) to avoid floating-point drift. `FinanceEngine`, `ReminderEngine`, `RecurringEngine`, `BackupCodec`, and `MoneyFormat` are shared between UI and background receivers.
- **Hand-written SQLite (`data/PennywiseDbHelper.kt`):** Foreign keys and Write-Ahead Logging (WAL) enabled in `onConfigure`. Every write executes inside an explicit transaction.
- **Write-through Repositories (`data/PennywiseRepository.kt`, `data/SettingsRepository.kt`):** Persist to disk first on `Dispatchers.IO` under synchronization, then publish immutable snapshots via `StateFlow`.
- **Material 3 Expressive UI (`ui/`):** Wrapped in `MaterialExpressiveTheme` with `MotionScheme.expressive()`, `MorphShape`, `MaterialShapes`, `FloatingNav`, and `SegmentedGroup` rows. Navigation uses a lightweight `Tab` enum and `Overlay` stack without Navigation Compose.
