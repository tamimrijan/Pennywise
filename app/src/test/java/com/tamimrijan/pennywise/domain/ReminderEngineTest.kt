package com.tamimrijan.pennywise.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderEngineTest {

    @Test
    fun firesThreeDaysBeforeDecember3OnNovember30() {
        val dueDate = LocalDate.of(2026, 12, 3)
        val nov30 = LocalDate.of(2026, 11, 30)

        val snapshot = FinanceSnapshot(
            people = listOf(Person(1L, "Rahim")),
            debts = listOf(
                DebtRecord(
                    id = 10L,
                    personId = 1L,
                    direction = DebtDirection.LENT,
                    principalMinor = 2_500_00L,
                    paymentMethod = PaymentMethod.BKASH,
                    dateEpochDay = LocalDate.of(2026, 11, 15).toEpochDay(),
                    dueDateEpochDay = dueDate.toEpochDay(),
                    reminderDaysBefore = listOf(3, 1)
                )
            )
        )

        val reminders = ReminderEngine.evaluateDueReminders(
            snapshot = snapshot,
            settings = Settings(currencySymbol = "৳", remindersEnabled = true),
            todayEpochDay = nov30.toEpochDay()
        )

        assertEquals(1, reminders.size)
        val r = reminders.first()
        assertFalse(r.isOverdue)
        assertEquals(3L, r.daysUntilDue)
        assertTrue(r.body.contains("Rahim owes you ৳2,500"))
        assertTrue(r.body.contains("due in 3 days"))
    }

    @Test
    fun triggersOverdueReminderAfterDeadlineAndSilencesWhenSettled() {
        val dueDate = LocalDate.of(2026, 12, 3)
        val dec5 = LocalDate.of(2026, 12, 5)

        val baseSnapshot = FinanceSnapshot(
            people = listOf(Person(1L, "Nadia")),
            debts = listOf(
                DebtRecord(
                    id = 11L,
                    personId = 1L,
                    direction = DebtDirection.LENT,
                    principalMinor = 4_000_00L,
                    paymentMethod = PaymentMethod.CASH,
                    dateEpochDay = LocalDate.of(2026, 11, 20).toEpochDay(),
                    dueDateEpochDay = dueDate.toEpochDay(),
                    reminderDaysBefore = listOf(3, 1)
                )
            )
        )

        val overdue = ReminderEngine.evaluateDueReminders(baseSnapshot, Settings(), dec5.toEpochDay())
        assertEquals(1, overdue.size)
        assertTrue(overdue.first().isOverdue)
        assertTrue(overdue.first().body.contains("2 days overdue"))

        val settledSnapshot = baseSnapshot.copy(
            repayments = listOf(
                DebtRepayment(1L, 11L, 4_000_00L, PaymentMethod.CASH, dec5.toEpochDay())
            )
        )
        val afterSettle = ReminderEngine.evaluateDueReminders(settledSnapshot, Settings(), dec5.toEpochDay())
        assertTrue(afterSettle.isEmpty())
    }

    @Test
    fun recurringRemindersFireBeforeScheduledDueDate() {
        val dueDay = LocalDate.of(2026, 12, 15).toEpochDay()
        val rules = listOf(
            RecurringRule(
                id = 20L,
                title = "Fiber Internet",
                type = TransactionType.EXPENSE,
                amountMinor = 1_200_00L,
                categoryKey = ExpenseCategory.MOBILE_RECHARGE.key,
                paymentMethod = PaymentMethod.BKASH,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = dueDay,
                active = true,
                reminderDaysBefore = 1
            )
        )
        val dec14 = LocalDate.of(2026, 12, 14).toEpochDay()
        val alerts = ReminderEngine.evaluateRecurringReminders(rules, Settings(), dec14)
        assertEquals(1, alerts.size)
        assertTrue(alerts.first().body.contains("scheduled tomorrow"))
    }
}
