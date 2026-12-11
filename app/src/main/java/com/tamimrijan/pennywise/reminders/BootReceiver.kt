package com.tamimrijan.pennywise.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tamimrijan.pennywise.graph

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val settings = context.graph.settingsRepository.settings.value
            ReminderScheduler.ensureChannel(context)
            ReminderScheduler.scheduleNextDailyCheck(context, settings)
            RecurringSyncScheduler.schedulePeriodicSync(context)
            RecurringSyncScheduler.enqueueImmediateSync(context)
        }
    }
}
