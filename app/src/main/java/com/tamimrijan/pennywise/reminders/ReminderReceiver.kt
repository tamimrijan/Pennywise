package com.tamimrijan.pennywise.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tamimrijan.pennywise.graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val app = context.graph
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val inserted = app.repository.materializeDueRecurring()
                val settings = app.settingsRepository.settings.value
                val snapshot = app.repository.snapshot.value
                if (inserted.isNotEmpty()) {
                    ReminderScheduler.postRecurringRecordedNotifications(context, inserted, settings)
                }
                ReminderScheduler.dispatchDueReminders(context, snapshot, settings)
                ReminderScheduler.scheduleNextDailyCheck(context, settings)
                RecurringSyncScheduler.schedulePeriodicSync(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
