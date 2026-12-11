package com.tamimrijan.pennywise.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tamimrijan.pennywise.domain.FinanceEngine
import com.tamimrijan.pennywise.domain.RecurringEngine
import com.tamimrijan.pennywise.graph
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.TimeUnit

class RecurringSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext.graph
        val today = LocalDate.now()
        val todayEpochDay = today.toEpochDay()
        val beforeSnapshot = app.repository.snapshot.value
        val inserted = app.repository.materializeDueRecurring(todayEpochDay)
        val settings = app.settingsRepository.settings.value
        val snapshot = app.repository.snapshot.value

        if (inserted.isNotEmpty()) {
            ReminderScheduler.postRecurringRecordedNotifications(
                context = applicationContext,
                recorded = inserted,
                settings = settings
            )
            if (settings.budgetAlertsEnabled) {
                val alerts = FinanceEngine.detectNewBudgetAlerts(
                    beforeTransactions = beforeSnapshot.transactions,
                    afterTransactions = snapshot.transactions,
                    budgets = snapshot.budgets,
                    month = YearMonth.from(today),
                    currencySymbol = settings.currencySymbol
                )
                alerts.forEach { alert ->
                    ReminderScheduler.postBudgetAlert(applicationContext, alert)
                }
            }
        }

        val pendingConfirmations = RecurringEngine.pendingConfirmations(
            rules = snapshot.recurringRules,
            todayEpochDay = todayEpochDay
        )
        if (pendingConfirmations.isNotEmpty()) {
            ReminderScheduler.postRecurringPendingConfirmations(
                context = applicationContext,
                pendingRules = pendingConfirmations,
                settings = settings
            )
        }

        return Result.success()
    }
}

object RecurringSyncScheduler {
    private const val PERIODIC_WORK_NAME = "pennywise_recurring_periodic_sync"
    private const val IMMEDIATE_WORK_NAME = "pennywise_recurring_immediate_sync"

    fun schedulePeriodicSync(context: Context) {
        runCatching {
            val request = PeriodicWorkRequestBuilder<RecurringSyncWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    fun enqueueImmediateSync(context: Context) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<RecurringSyncWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
