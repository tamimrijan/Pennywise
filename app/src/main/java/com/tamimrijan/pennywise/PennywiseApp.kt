package com.tamimrijan.pennywise

import android.app.Application
import android.content.Context
import com.tamimrijan.pennywise.data.PennywiseDbHelper
import com.tamimrijan.pennywise.data.PennywiseRepository
import com.tamimrijan.pennywise.data.SettingsRepository
import com.tamimrijan.pennywise.reminders.RecurringSyncScheduler
import com.tamimrijan.pennywise.reminders.ReminderScheduler
import com.tamimrijan.pennywise.security.SecurityRepository

class PennywiseApp : Application() {
    val dbHelper: PennywiseDbHelper by lazy { PennywiseDbHelper(this) }
    val repository: PennywiseRepository by lazy { PennywiseRepository(dbHelper) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val securityRepository: SecurityRepository by lazy { SecurityRepository(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        ReminderScheduler.scheduleNextDailyCheck(this, settingsRepository.settings.value)
        RecurringSyncScheduler.schedulePeriodicSync(this)
    }
}

val Context.graph: PennywiseApp
    get() = applicationContext as PennywiseApp
