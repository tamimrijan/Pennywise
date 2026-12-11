package com.tamimrijan.pennywise.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tamimrijan.pennywise.MainActivity
import com.tamimrijan.pennywise.R
import com.tamimrijan.pennywise.domain.BudgetAlertNotification
import com.tamimrijan.pennywise.domain.BudgetWarningLevel
import com.tamimrijan.pennywise.domain.DueReminder
import com.tamimrijan.pennywise.domain.FinanceSnapshot
import com.tamimrijan.pennywise.domain.RecurringDueReminder
import com.tamimrijan.pennywise.domain.ReminderEngine
import com.tamimrijan.pennywise.domain.Settings
import java.time.LocalDate

object ReminderScheduler {
    const val CHANNEL_ID = "pennywise_repayment_reminders"
    const val CHANNEL_BUDGET_ALERTS = "pennywise_budget_alerts"
    private const val REQUEST_CODE_DAILY = 4101

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Repayment & Recurring Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts before lending/borrowing deadlines, overdue balances, and scheduled recurring bills."
            }
            manager.createNotificationChannel(channel)
        }
        if (manager.getNotificationChannel(CHANNEL_BUDGET_ALERTS) == null) {
            val budgetChannel = NotificationChannel(
                CHANNEL_BUDGET_ALERTS,
                "Budget Limit Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications when monthly spending approaches or exceeds a budget limit."
            }
            manager.createNotificationChannel(budgetChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun scheduleNextDailyCheck(context: Context, settings: Settings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!settings.remindersEnabled) {
            alarmManager.cancel(pending)
            return
        }

        val triggerAtMillis = ReminderEngine.nextDailyTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            hour = settings.reminderHour,
            minute = settings.reminderMinute
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
    }

    fun dispatchDueReminders(
        context: Context,
        snapshot: FinanceSnapshot,
        settings: Settings,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): Int {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return 0
        val dueDebts = ReminderEngine.evaluateDueReminders(snapshot, settings, todayEpochDay)
        dueDebts.forEach { reminder ->
            postNotification(context, reminder)
        }
        val dueRecurring = ReminderEngine.evaluateRecurringReminders(snapshot.recurringRules, settings, todayEpochDay)
        dueRecurring.forEach { rec ->
            postRecurringNotification(context, rec)
        }
        return dueDebts.size + dueRecurring.size
    }

    fun postBudgetAlert(context: Context, alert: BudgetAlertNotification) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            (8000 + alert.budgetId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
            .setPriority(
                if (alert.warningLevel == BudgetWarningLevel.EXCEEDED) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                (8000 + (alert.budgetId % 10_000)).toInt(),
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked between check and post
        }
    }

    fun postTestNotification(context: Context) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return
        val sample = DueReminder(
            debtId = 999_999L,
            personName = "Rahim",
            direction = com.tamimrijan.pennywise.domain.DebtDirection.LENT,
            remainingMinor = 2_500_00L,
            dueDateEpochDay = LocalDate.now().plusDays(3).toEpochDay(),
            daysUntilDue = 3L,
            isOverdue = false,
            title = "Pennywise reminders are active",
            body = "You'll get timely alerts for repayment deadlines, recurring bills, and monthly budget limits."
        )
        postNotification(context, sample)
    }

    private fun postNotification(context: Context, reminder: DueReminder) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            reminder.debtId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(reminder.title)
            .setContentText(reminder.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.body))
            .setPriority(
                if (reminder.isOverdue) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                (5000 + (reminder.debtId % 100_000)).toInt(),
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked between check and post
        }
    }

    private fun postRecurringNotification(context: Context, reminder: RecurringDueReminder) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            (9000 + reminder.ruleId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(reminder.title)
            .setContentText(reminder.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                (9000 + (reminder.ruleId % 10_000)).toInt(),
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked between check and post
        }
    }

    fun postRecurringRecordedNotifications(
        context: Context,
        recorded: List<com.tamimrijan.pennywise.domain.Transaction>,
        settings: Settings
    ) {
        if (!settings.remindersEnabled || !settings.recurringRemindersEnabled || recorded.isEmpty()) return
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        recorded.forEach { tx ->
            val kind = if (tx.type == com.tamimrijan.pennywise.domain.TransactionType.INCOME) {
                "Recurring income recorded"
            } else {
                "Recurring expense recorded"
            }
            val amountStr = com.tamimrijan.pennywise.domain.MoneyFormat.format(tx.amountMinor, settings.currencySymbol)
            val label = tx.description.ifBlank { tx.categoryLabel }
            val body = "$label ($amountStr, ${tx.paymentMethodLabel}) was added to your ledger."
            val notifId = (11_000 + (tx.id % 10_000)).toInt()
            val pending = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(kind)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            } catch (_: SecurityException) {
                // Permission revoked
            }
        }
    }

    fun postRecurringPendingConfirmations(
        context: Context,
        pendingRules: List<com.tamimrijan.pennywise.domain.RecurringRule>,
        settings: Settings
    ) {
        if (!settings.remindersEnabled || !settings.recurringRemindersEnabled || pendingRules.isEmpty()) return
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        pendingRules.forEach { rule ->
            val amountStr = com.tamimrijan.pennywise.domain.MoneyFormat.format(rule.amountMinor, settings.currencySymbol)
            val title = "Confirm recurring: ${rule.title}"
            val body = "$amountStr (${rule.paymentMethodLabel}) is due. Open Ledger > Recurring to record or skip."
            val notifId = (12_000 + (rule.id % 10_000)).toInt()
            val pending = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            } catch (_: SecurityException) {
                // Permission revoked
            }
        }
    }
}
