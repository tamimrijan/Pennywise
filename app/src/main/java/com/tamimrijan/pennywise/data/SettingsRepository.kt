package com.tamimrijan.pennywise.data

import android.content.Context
import androidx.core.content.edit
import com.tamimrijan.pennywise.domain.PaymentMethod
import com.tamimrijan.pennywise.domain.Settings
import com.tamimrijan.pennywise.domain.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    @Synchronized
    fun update(transform: (Settings) -> Settings): Settings {
        val next = transform(_settings.value)
        save(next)
        _settings.value = next
        return next
    }

    @Synchronized
    fun replace(next: Settings) {
        save(next)
        _settings.value = next
    }

    private fun load(): Settings {
        val daysCsv = prefs.getString(KEY_DEFAULT_REMINDER_DAYS, "3,1") ?: "3,1"
        val days = daysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(3, 1) }
        return Settings(
            currencySymbol = prefs.getString(KEY_CURRENCY, "৳") ?: "৳",
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key) ?: ThemeMode.SYSTEM.key),
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, false),
            defaultPaymentMethod = PaymentMethod.fromKey(
                prefs.getString(KEY_DEFAULT_METHOD, PaymentMethod.CASH.key) ?: PaymentMethod.CASH.key
            ),
            remindersEnabled = prefs.getBoolean(KEY_REMINDERS_ENABLED, true),
            defaultReminderDays = days,
            customReminderDays = prefs.getInt(KEY_CUSTOM_REMINDER_DAYS, 5),
            overdueRemindersEnabled = prefs.getBoolean(KEY_OVERDUE_REMINDERS, true),
            budgetAlertsEnabled = prefs.getBoolean(KEY_BUDGET_ALERTS, true),
            recurringRemindersEnabled = prefs.getBoolean(KEY_RECURRING_REMINDERS, true),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 9),
            reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
            lastExpenseCategoryKey = prefs.getString(KEY_LAST_EXPENSE_CAT, com.tamimrijan.pennywise.domain.ExpenseCategory.FOOD.key)
                ?: com.tamimrijan.pennywise.domain.ExpenseCategory.FOOD.key,
            lastIncomeCategoryKey = prefs.getString(KEY_LAST_INCOME_CAT, com.tamimrijan.pennywise.domain.IncomeCategory.SALARY.key)
                ?: com.tamimrijan.pennywise.domain.IncomeCategory.SALARY.key,
            lastPaymentMethodKey = prefs.getString(KEY_LAST_METHOD_KEY, PaymentMethod.CASH.key)
                ?: PaymentMethod.CASH.key
        )
    }

    private fun save(s: Settings) {
        prefs.edit(commit = true) {
            putString(KEY_CURRENCY, s.currencySymbol)
            putString(KEY_THEME_MODE, s.themeMode.key)
            putBoolean(KEY_DYNAMIC_COLOR, s.dynamicColor)
            putString(KEY_DEFAULT_METHOD, s.defaultPaymentMethod.key)
            putBoolean(KEY_REMINDERS_ENABLED, s.remindersEnabled)
            putString(KEY_DEFAULT_REMINDER_DAYS, s.defaultReminderDays.distinct().sortedDescending().joinToString(","))
            putInt(KEY_CUSTOM_REMINDER_DAYS, s.customReminderDays)
            putBoolean(KEY_OVERDUE_REMINDERS, s.overdueRemindersEnabled)
            putBoolean(KEY_BUDGET_ALERTS, s.budgetAlertsEnabled)
            putBoolean(KEY_RECURRING_REMINDERS, s.recurringRemindersEnabled)
            putInt(KEY_REMINDER_HOUR, s.reminderHour)
            putInt(KEY_REMINDER_MINUTE, s.reminderMinute)
            putBoolean(KEY_ONBOARDING_COMPLETED, s.onboardingCompleted)
            putString(KEY_LAST_EXPENSE_CAT, s.lastExpenseCategoryKey)
            putString(KEY_LAST_INCOME_CAT, s.lastIncomeCategoryKey)
            putString(KEY_LAST_METHOD_KEY, s.lastPaymentMethodKey)
        }
    }

    companion object {
        private const val PREFS_NAME = "pennywise_settings"
        private const val KEY_CURRENCY = "currency_symbol"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_DEFAULT_METHOD = "default_payment_method"
        private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
        private const val KEY_DEFAULT_REMINDER_DAYS = "default_reminder_days"
        private const val KEY_CUSTOM_REMINDER_DAYS = "custom_reminder_days"
        private const val KEY_OVERDUE_REMINDERS = "overdue_reminders_enabled"
        private const val KEY_BUDGET_ALERTS = "budget_alerts_enabled"
        private const val KEY_RECURRING_REMINDERS = "recurring_reminders_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_LAST_EXPENSE_CAT = "last_expense_cat"
        private const val KEY_LAST_INCOME_CAT = "last_income_cat"
        private const val KEY_LAST_METHOD_KEY = "last_method_key"
    }
}
