package com.tamimrijan.pennywise.domain

import java.time.LocalDateTime
import java.time.ZoneId

data class DueReminder(
    val debtId: Long,
    val personName: String,
    val direction: DebtDirection,
    val remainingMinor: Long,
    val dueDateEpochDay: Long,
    val daysUntilDue: Long,
    val isOverdue: Boolean,
    val title: String,
    val body: String
)

data class RecurringDueReminder(
    val ruleId: Long,
    val title: String,
    val body: String,
    val daysUntilDue: Long
)

object ReminderEngine {

    /**
     * Evaluates all active debts against [todayEpochDay] and returns reminders that should fire today.
     * Example: if due date is Dec 3 and reminderDaysBefore includes 3, this triggers on Nov 30.
     */
    fun evaluateDueReminders(
        snapshot: FinanceSnapshot,
        settings: Settings,
        todayEpochDay: Long
    ): List<DueReminder> {
        if (!settings.remindersEnabled) return emptyList()

        val states = FinanceEngine.computeAllDebtStates(snapshot, todayEpochDay)
        val results = mutableListOf<DueReminder>()

        for (state in states) {
            if (state.status == DebtStatus.SETTLED) continue
            val dueDay = state.record.dueDateEpochDay ?: continue
            val daysUntil = dueDay - todayEpochDay
            val dueText = MoneyFormat.formatMonthDay(dueDay)
            val amountText = MoneyFormat.format(state.remainingMinor, settings.currencySymbol)

            val offsets = state.record.reminderDaysBefore.ifEmpty { settings.defaultReminderDays }
            val shouldNotifyUpcoming = daysUntil >= 0L && (daysUntil.toInt() in offsets || daysUntil == 0L)
            val shouldNotifyOverdue = daysUntil < 0L && settings.overdueRemindersEnabled

            if (shouldNotifyUpcoming) {
                val whenText = when (daysUntil) {
                    0L -> "due today ($dueText)"
                    1L -> "due tomorrow ($dueText)"
                    else -> "due in $daysUntil days ($dueText)"
                }
                val (title, body) = when (state.record.direction) {
                    DebtDirection.LENT ->
                        "Repayment approaching: ${state.personName}" to
                            "${state.personName} owes you $amountText, $whenText."
                    DebtDirection.BORROWED ->
                        "Payment due soon: ${state.personName}" to
                            "You owe ${state.personName} $amountText, $whenText."
                }
                results.add(
                    DueReminder(
                        debtId = state.record.id,
                        personName = state.personName,
                        direction = state.record.direction,
                        remainingMinor = state.remainingMinor,
                        dueDateEpochDay = dueDay,
                        daysUntilDue = daysUntil,
                        isOverdue = false,
                        title = title,
                        body = body
                    )
                )
            } else if (shouldNotifyOverdue) {
                val overdueDays = -daysUntil
                val dayWord = if (overdueDays == 1L) "day" else "days"
                val (title, body) = when (state.record.direction) {
                    DebtDirection.LENT ->
                        "Overdue repayment: ${state.personName}" to
                            "${state.personName} owes you $amountText ($overdueDays $dayWord overdue, due $dueText)."
                    DebtDirection.BORROWED ->
                        "Overdue payment: ${state.personName}" to
                            "You owe ${state.personName} $amountText ($overdueDays $dayWord overdue, due $dueText)."
                }
                results.add(
                    DueReminder(
                        debtId = state.record.id,
                        personName = state.personName,
                        direction = state.record.direction,
                        remainingMinor = state.remainingMinor,
                        dueDateEpochDay = dueDay,
                        daysUntilDue = daysUntil,
                        isOverdue = true,
                        title = title,
                        body = body
                    )
                )
            }
        }

        return results.sortedBy { it.daysUntilDue }
    }

    /**
     * Evaluates active recurring rules whose nextDueEpochDay is today or within [rule.reminderDaysBefore].
     */
    fun evaluateRecurringReminders(
        rules: List<RecurringRule>,
        settings: Settings,
        todayEpochDay: Long
    ): List<RecurringDueReminder> {
        if (!settings.remindersEnabled || !settings.recurringRemindersEnabled) return emptyList()
        val results = mutableListOf<RecurringDueReminder>()
        for (rule in rules) {
            if (!rule.active) continue
            val daysUntil = rule.nextDueEpochDay - todayEpochDay
            if (daysUntil == 0L || (rule.reminderDaysBefore > 0 && daysUntil == rule.reminderDaysBefore.toLong())) {
                val amountStr = MoneyFormat.format(rule.amountMinor, settings.currencySymbol)
                val whenStr = when (daysUntil) {
                    0L -> "scheduled today"
                    1L -> "scheduled tomorrow"
                    else -> "scheduled in $daysUntil days"
                }
                val kind = if (rule.type == TransactionType.INCOME) "Recurring income" else "Recurring bill"
                results.add(
                    RecurringDueReminder(
                        ruleId = rule.id,
                        title = "$kind: ${rule.title}",
                        body = "$amountStr via ${rule.paymentMethodLabel} is $whenStr.",
                        daysUntilDue = daysUntil
                    )
                )
            }
        }
        return results.sortedBy { it.daysUntilDue }
    }

    /**
     * Computes the next daily reminder trigger timestamp in epoch millis.
     */
    fun nextDailyTriggerMillis(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val nowZdt = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val todayTarget = LocalDateTime.of(
            nowZdt.toLocalDate(),
            java.time.LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        ).atZone(zoneId)
        val nextTarget = if (todayTarget.toInstant().toEpochMilli() > nowMillis) {
            todayTarget
        } else {
            todayTarget.plusDays(1)
        }
        return nextTarget.toInstant().toEpochMilli()
    }
}
