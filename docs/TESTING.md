# Testing

## Unit Tests

Pure JVM JUnit 4 tests cover all core calculations and rules:
- `FinanceEngineTest`: partial repayments, settled/overdue transitions, balance math, reports, budgets, search/filter/sort.
- `ReminderEngineTest`: pre-deadline reminders (e.g., Nov 30 alert for Dec 3 due date), overdue alerts, settled silence.
- `RecurringAndBackupTest`: recurring materialization, JSON backup round-trip fidelity, money formatting and parsing.

Run unit tests:
```powershell
.\gradlew.bat :app:testDebugUnitTest
```

## Headless Screenshots

Robolectric + Roborazzi capture Light and Dark PNGs of all 5 primary screens into `docs/screenshots/`:
```powershell
.\gradlew.bat :app:testDebugUnitTest -Pscreenshots
```
