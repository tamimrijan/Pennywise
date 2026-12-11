package com.tamimrijan.pennywise.domain

import com.tamimrijan.pennywise.data.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class RecurringAndBackupTest {

    @Test
    fun recurringEngineMaterializesDueRulesAndAdvancesNextDate() {
        val start = LocalDate.of(2026, 10, 1)
        val today = LocalDate.of(2026, 12, 10)
        val rule = RecurringRule(
            id = 5L,
            title = "Apartment Rent",
            type = TransactionType.EXPENSE,
            amountMinor = 14_000_00L,
            categoryKey = ExpenseCategory.BILLS.key,
            paymentMethod = PaymentMethod.BANK_ACCOUNT,
            frequency = RecurringFrequency.MONTHLY,
            nextDueEpochDay = start.toEpochDay(),
            active = true
        )

        val res = RecurringEngine.materializeDueRules(listOf(rule), today.toEpochDay(), ZoneOffset.UTC)
        assertEquals(3, res.generatedTransactions.size) // Oct 1, Nov 1, Dec 1
        assertEquals(1, res.updatedRules.size)
        assertEquals(LocalDate.of(2027, 1, 1).toEpochDay(), res.updatedRules.first().nextDueEpochDay)
    }

    @Test
    fun backupCodecRoundTripPreservesSnapshotAndSettings() {
        val originalSnapshot = SampleData.build(LocalDate.of(2026, 12, 10))
        val originalSettings = Settings(
            currencySymbol = "৳",
            themeMode = ThemeMode.DARK,
            dynamicColor = false,
            defaultPaymentMethod = PaymentMethod.BKASH,
            remindersEnabled = true,
            defaultReminderDays = listOf(7, 3, 1),
            customReminderDays = 5,
            overdueRemindersEnabled = true,
            reminderHour = 9,
            reminderMinute = 30
        )

        val json = BackupCodec.encode(originalSnapshot, originalSettings, 1_796_900_000_000L)
        val decoded = BackupCodec.decode(json).getOrThrow()

        assertEquals(originalSnapshot.transactions.size, decoded.snapshot.transactions.size)
        assertEquals(originalSnapshot.people.size, decoded.snapshot.people.size)
        assertEquals(originalSnapshot.debts.size, decoded.snapshot.debts.size)
        assertEquals(originalSnapshot.repayments.size, decoded.snapshot.repayments.size)
        assertEquals(originalSnapshot.recurringRules.size, decoded.snapshot.recurringRules.size)
        assertEquals(originalSnapshot.budgets.size, decoded.snapshot.budgets.size)
        assertEquals(originalSettings, decoded.settings)
    }

    @Test
    fun moneyFormatHandlesGroupingDecimalsAndParsing() {
        assertEquals("৳65,000", MoneyFormat.format(65_000_00L, "৳"))
        assertEquals("-৳1,250.50", MoneyFormat.format(-1_250_50L, "৳"))
        assertEquals("+৳500", MoneyFormat.format(500_00L, "৳", showSign = true))
        assertEquals(123456L, MoneyFormat.parseToMinor("1,234.56"))
        assertTrue(MoneyFormat.parseToMinor("-10") == null)
    }

    @Test
    fun datePickerUtcMillisRoundTripsExactEpochDay() {
        val dates = listOf(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 3),
            LocalDate.of(2027, 2, 28),
            LocalDate.of(2028, 2, 29)
        )
        dates.forEach { d ->
            val epochDay = d.toEpochDay()
            val utcMillis = MoneyFormat.epochDayToUtcPickerMillis(epochDay)
            assertEquals(epochDay, MoneyFormat.utcPickerMillisToEpochDay(utcMillis))
        }
    }
}
