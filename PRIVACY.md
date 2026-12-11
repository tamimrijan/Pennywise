# Privacy Policy

Pennywise is designed to work 100% offline.

- **No internet permission:** `android.permission.INTERNET` is deliberately omitted from `AndroidManifest.xml`. Pennywise cannot transmit data off your device.
- **Local storage only:** Transactions, lending records, repayments, recurring rules, budgets, and settings are stored locally in an app-private SQLite database and `SharedPreferences`.
- **Android Auto Backup disabled:** `android:allowBackup="false"` is set so sensitive financial records are never silently uploaded to cloud backup services.
- **User-controlled backups:** Exported JSON backups are only written to locations you explicitly pick through Android's Storage Access Framework.
- **Permissions used:**
  - `POST_NOTIFICATIONS` (optional, Android 13+): Only used to display repayment deadline reminders and overdue alerts.
  - `RECEIVE_BOOT_COMPLETED`: Only used to re-schedule local repayment reminder alarms after a device reboot.
