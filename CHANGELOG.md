# Changelog

## 2.6.1

- Updated the Welcome screen tagline underneath `"Pennywise"` to `"Spend wisely. Live freely."`.

## 2.6.0

- Added a unified Material 3 Expressive authentication success transition (~1050 ms) shared by both 4-digit PIN verification and Fingerprint unlock: smoothly morphs the auth emblem into a mint-green checkmark (`#82D5CE` on `#006A65`) with spring scaling, expands a subtle mint and deep-teal circular ripple, fades in `"Welcome back"`, and hands off directly to the Home Dashboard with a coordinated fade-and-slide transition.
- Added duplicate-trigger and duplicate-navigation guards, never exposing the dashboard before verification succeeds, and respected Android reduced-motion settings with a clean simplified transition.

## 2.5.0

- Fixed both the Welcome screen notification permission crash and the Backup & Restore crash after PIN/fingerprint verification by upgrading `androidx.fragment` from `1.2.5` (pulled transitively by `biometric:1.1.0`) to `androidx.fragment:fragment-ktx:1.8.6`, eliminating the 16-bit `requestCode` conflict with `androidx.activity:1.12.0`'s `ActivityResultContracts`.
- Hardened Backup & Restore into a clean two-step flow (authentication first, then Storage Access Framework file selection on `Dispatchers.IO`), added full JSON structure and foreign-key validation in `BackupCodec.decode`, added a confirmation dialog summarizing records before replacing local data, and ensured atomic SQLite restoration with zero recurring duplicates.
- Hardened runtime notification permission handling with duplicate-request protection, safe channel setup, and `ON_START` permission refresh when returning from Android Settings.
- Simplified the Welcome screen to show only the Pennywise logo, `"Pennywise"`, `"Human-first. 100% offline. 100% private."`, and the existing notification/continue buttons.
- Added automated regression tests (`BackupRestoreAndPermissionTest`) covering `ActivityResultContracts` on `MainActivity`, full backup/restore round-trips, corrupted/invalid JSON rejection, and recurring duplicate prevention.

## 2.4.1

- Fixed an immediate startup crash in release APKs (v2.1.0 to v2.4.0) caused by R8 full mode stripping `androidx.work.impl.WorkDatabase_Impl.<init>()` needed by `WorkManagerInitializer` on launch. Added explicit ProGuard/R8 keep rules for `RoomDatabase`, `WorkDatabase_Impl`, `ListenableWorker`, and `androidx.startup.Initializer` constructors.

## 2.4.0

- Restored the slow, continuous flower-emblem rotation on the Home Dashboard hero card using the exact Logo 2 scalloped deep-teal badge (`#006A65`), mint rim (`#82D5CE`), and steady inner minted-P coin symbol (`#FFFFFF` + `#EFC07F`). Automatically pauses when the screen is not active or when Android reduced motion is enabled, while keeping the native Android splash screen completely static.
- Upgraded app-wide Material 3 Expressive motion components: animated `FloatingNav` icons with `AnimatedContent` morphing, spring press scaling, and Settings gear rotation; reusable `ExpressiveActionIcon` micro-motion on Dashboard quick actions; animated numeric crossfades and press feedback on `StatTile` and `SegmentedRowCard`; and gentle lifecycle-aware scalloped rotation on `EmptyState` badges.

## 2.3.1

- Removed `FLAG_SECURE` and all screenshot/screen-recording restrictions across the entire application (including PIN unlock, biometric prompt, Dashboard, Ledger, Lending, Reports, and Settings) while keeping 4-digit App PIN, Keystore protection, biometric authentication, and 30-second auto-lock intact.

## 2.3.0

- Redesigned the Pennywise unlock experience around a dedicated full-screen **4-digit App PIN** interface with the updated Pennywise logo, `"Enter your PIN"` heading, 4 animated PIN dots, and a clean numeric keypad.
- Completely separated fingerprint authentication from PIN entry: removed automatic `BiometricPrompt` popups on launch and re-authentication dialogs, and placed a dedicated **`Unlock with Fingerprint`** button below the numeric keypad with duplicate-prompt protection so the native biometric dialog never overlaps the PIN UI.
- Moved unlock session state into `PennywiseViewModel` so screen rotation preserves the active session while cold starts and 30-second background timeouts always re-lock safely, with smooth migration for existing 6-digit PIN users.

## 2.2.0

- Redesigned the **Ledger Filter & Sort** sheet with a sticky header showing live active-filter count, compact single-row Date Range selector, aligned Min/Max currency inputs, expressive segmented Sort selector, responsive checkable Payment Method & Category chips, and a persistent inset-safe bottom bar for Reset and Apply.
- Redesigned the **Lending & Borrowing Person Details** screen with a cleaner contact summary card highlighting the outstanding balance and direction, balanced Lend and Borrow action buttons, chronological grouping into Active and Settled records, subtle tonal overdue styling, confirmation dialogs before deleting a person or record, a primary **Repay** action per active record, and a contextual three-dot menu for Edit and Delete.

## 2.1.0

- Upgraded Recurring Transactions into an automated financial engine backed by Android `WorkManager` (`RecurringSyncWorker`) with periodic background checks, boot/package-update catch-up, and foreground resume sync.
- Added SQLite `DB_VERSION = 3` migration with a unique `occurrence_key` index (`rec:<ruleId>:<dueEpochDay>`) on `transactions` (`CONFLICT_IGNORE`) to guarantee zero duplicate recurring transactions across restarts, reboots, and repeated worker runs.
- Added `Custom` recurring schedules (repeat every N days) alongside Daily, Weekly, Monthly, and Yearly frequencies, plus per-rule `Auto-record when due` vs `Ask before recording` confirmation mode.
- Added a **Due to confirm** section and 1-tap **Pause / Resume**, **Skip next**, and **Record now** controls in Ledger > Recurring while preserving all previously generated transactions when a rule is deleted (`ON DELETE SET NULL`).
- Added automated unit and SQLite tests (`RecurringAutomationTest`) covering monthly subscriptions, yearly and custom schedules, missed-date catch-up, duplicate prevention, manual confirmation, pause/skip/delete, and Available Cash / Reports accuracy.

## 2.0.0

- Added a complete app security and authentication system with a separate 6-digit Pennywise App PIN (salted 120,000-iteration PBKDF2-HMAC-SHA256 wrapped with Android Keystore AES-256-GCM) and official Android `BiometricPrompt` fingerprint unlock.
- Added first-launch PIN setup and fingerprint enrollment, automatic fingerprint prompt on every fresh launch with 1-tap fallback to the 6-digit App PIN, and a Material 3 Expressive Lock Screen with progressive brute-force cooldowns that never wipe financial data.
- Added Forgot PIN recovery backed by Android's official Device Credential verification (`BiometricPrompt(DEVICE_CREDENTIAL)` on Android 11+ and `KeyguardManager` on Android 8-10) with clear disclosure and a Settings shortcut when no phone lock is configured.
- Added automatic 30-second background locking (configurable to Immediate, 30s, 1m, or 5m), optional Recents screen protection (`FLAG_SECURE`), Lock Now, and re-authentication prompts before Backup Export, Backup Restore, Reset All Data, PIN changes, and security settings updates.
- Added automated unit and Robolectric tests (`SecurityEngineTest`, `SecurityRepositoryTest`) covering PIN hashing, constant-time verification, brute-force lockouts, 30-second background timeout, and recovery PIN reset.

## 1.9.1

- Removed `100% Offline` subtitle text from the About section version line.

## 1.9.0

- Fixed the Reports `Monthly / Yearly` segmented selector by replacing the static buttons with the spring-sliding Material 3 Expressive `PillTabs` component so the active indicator glides smoothly between options.
- Unified the Pennywise brand logo into a single reusable `PennywiseLogo` component backed by `ic_launcher_foreground.xml`, replacing all outdated logo variations across Home Dashboard, About, Onboarding, Launcher icon, and native SplashScreen.
- Completely removed the custom animated `OpeningSplashOverlay` intro and implemented the native Android `androidx.core:core-splashscreen` API (`installSplashScreen()` + `Theme.Pennywise.Splash`) with theme-matched Light (`#F7FAF9`) and Dark (`#0F1514`) backgrounds for an instant, flash-free startup.

## 1.8.0

- Implemented proper double-entry separation between **Available Cash** (`Income + Borrowed + Repayments Received - Expenses - Lent - Repayments Paid`) and **Net Balance** (`Available Cash - Outstanding Payables + Outstanding Receivables`) in `FinanceEngine.computeLifetimeCashflow`.
- Redesigned the Home Dashboard hero card to display both **Available cash** and **Net balance** prominently alongside monthly Earned Income, monthly Expenses, **Receivables**, and **Payables** without counting borrowed money as income or lent money as expenses.
- Added automated unit and SQLite accounting tests verifying the ৳9,000 salary + ৳3,000 borrowed scenario, lending, partial repayments, full settlements, and cross-month switching.

## 1.7.1

- Updated Android adaptive launcher icon, monochrome themed icon, and Android 12+ splash icon to Logo 2 (Minted P: 6-sided scalloped deep teal badge with mint rim and white/gold coin `P` monogram).

## 1.7.0

- Centralized all lifetime cashflow, monthly, yearly, and filtered ledger calculations inside `FinanceEngine` (`computeLifetimeCashflow`, `computeMonthTotals`, `computeTransactionTotals`) so Dashboard, Ledger, Reports, Budgets, Lending, and Calendar always produce identical numbers.
- Fixed Available Cash Balance calculation to explicitly track actual cash movements (`Income + Borrowed + Repayments Received - Expenses - Lent - Repayments Paid`), separated from per-month income/expense totals, with a Dashboard month selector (`< Dec 2026 >`) and clear month/all-time labels.
- Moved the Home `Add Expense` Extended FAB into a proper `Scaffold` inside `DashboardScreen` that smoothly collapses into a compact `+` FAB on scroll, with `WindowInsets` navigation bar padding and generous bottom scroll clearance so it never overlaps upcoming deadlines or recent transactions.
- Added multi-month financial audit tests and native SQLite CRUD integration tests (`DatabaseFinancialAuditTest`).

## 1.6.0

- Redesigned the Ledger search bar into a compact `50.dp` Material 3 Expressive pill with animated focus border/tint, single-line non-wrapping placeholder, animated clear button, and a matching integrated filter pill with active filter count badge.
- Added transaction search by amount and min/max amount-range filtering alongside Type, Date range, Category, Payment method, and Sort inside an expressive tonal filter sheet.
- Completely removed the Load Sample Data feature and demo generator from production code and Settings > Backup, leaving only Export JSON backup, Restore from backup, and Reset all data.

## 1.5.0

- Streamlined Add Expense with smart defaults (remembers last used category and payment method, defaults to Today + Now), 9 one-tap daily presets (`Breakfast`, `Lunch`, `Dinner`, `Tea`, `Snacks`, `Transport`, `Shopping`, `Mobile Recharge`, `Internet Bill`), collapsible Date/Time & Note details, and a prominent Home `Add Expense` Extended FAB.
- Added on-device Android contact integration (`ContactsHelper` + `READ_CONTACTS` requested only on demand) in Lending & Borrowing forms: live contact suggestions dropdown as you type and a native contact picker button that auto-fills Name and Phone locally.
- Upgraded `PillTabs` across the entire app to a fluid spring-sliding Material 3 Expressive active indicator pill.
- Upgraded `AnimatedWalletHero` so the outer flower/cookie emblem rotates gently and continuously around its center (pausing automatically when backgrounded via `repeatOnLifecycle(RESUMED)`) while the inner wallet icon stays upright and responds with a soft spring pulse on tap.

## 1.4.0

- Implemented native Material 3 `DatePickerDialog` across Lending, Borrowing, Expense, Income, Repayment, and Recurring forms so tapping any date or calendar icon opens a full calendar picker with month/year navigation, Cancel/Confirm actions, and UTC-safe persistence.
- Enforced `SelectableDates` validation on Expected Repayment Date so it cannot accidentally be set earlier than the Lending/Borrowing date, and surfaced Lending/Borrowing Date directly in the main form alongside optional `+7/+14/+30d` and `-1d/+1d` shortcuts.
- Added an Edit action on existing lending/borrowing records in `PersonDetailScreen` so changing a repayment date updates SQLite and reschedules local reminder notifications.

## 1.3.0

- Added interactive Material 3 Expressive `AnimatedWalletHero` on the Home Dashboard with morphing backdrop, opening wallet flap, and coin glide animation respecting Android system animation scale.
- Redesigned Add Expense, Add Income, Lending, Borrowing, Repayment, Recurring, and Budget bottom sheets with a hero tonal `AmountInputCard`, single-row quick expense presets, horizontal tonal icon category tiles, compact expandable Date & Time selectors, and collapsible "More options" on Lending/Borrowing.
- Stripped verbose helper copy and generic empty-state paragraphs across Dashboard, Ledger, Lending, Reports, and Settings.
- Renamed Settings `Reminders` tab to `Alerts` and tuned `PillTabs` / `FloatingNav` spring icon micro-interactions so every tab fits cleanly with zero truncation.

## 1.2.0

- Fixed dark mode contrast bugs at their root by wrapping `PennywiseRoot` in a theme-aware `Surface` with proper `LocalContentColor` and explicit semantic tints on period navigation arrows, headers, and About labels.
- Fixed all About screen links and legal items: GitHub (`@tamimrijan`), Instagram (`@tamim_ahmed_rijan`), Jetpack Compose, and Kotlin open via Android `ACTION_VIEW` intents; MIT License and Privacy Policy open readable offline dialogs.
- Added first-launch permission onboarding (`OnboardingScreen`) explaining offline privacy and requesting Android 13+ notification permission once without nagging on repeat launches, plus an Android App Settings shortcut in Settings > Reminders.
- Added a money-themed Material 3 Expressive opening animation (`OpeningSplashOverlay`) with rising balance bars and a morphing coin/wallet emblem, paired with Android 12+ Light/Dark splash screen themes.
- Upgraded UI scale and typography hierarchy across all screens (`AppTypography`, `FloatingNav`, `PillTabs`, `ListRow`, `StatTile`, and expressive pill selectors).

## 1.1.0

- Added Daily Expense Tracker quick presets (Breakfast, Lunch, Dinner, Tea & snacks, Transport, Mobile recharge, Internet bill), interactive time picker, and `Mobile & Internet` category.
- Added custom payment methods with SQLite v2 migration, inline creation in transaction forms, Settings management, and JSON backup v2 persistence.
- Added Daily Spending Trend chart, Month-to-Month Comparison card with 6-month history, and itemized period transactions inside Monthly Reports.
- Added automatic Budget Limit notifications (80% warning and 100% exceeded) on a dedicated notification channel plus recurring bill/income reminders.
- Upgraded Financial Calendar with Income/Expense/Due-Recurring indicators, legend, per-day totals, and date-specific quick-add.
- Added Monthly Report, Set Budget, and Calendar shortcuts to the Dashboard.

## 1.0.0

- Initial release of Pennywise with Material 3 Expressive UI (Light & Dark themes).
- Financial dashboard with net balance, monthly income/expense, receivables, payables, budget warnings, and quick actions.
- Lending & Borrowing Manager with person profiles, partial repayments, remaining balance auto-updates, and full repayment history.
- Customizable repayment deadline reminders (1, 3, 7, or custom days before due date) and overdue notifications.
- Daily Expense Tracker, Income & Salary Manager, Recurring Rules, Search/Filter/Sort, Monthly & Yearly Reports, Calendar View, Monthly Budgets, and Offline JSON Backup/Restore.
