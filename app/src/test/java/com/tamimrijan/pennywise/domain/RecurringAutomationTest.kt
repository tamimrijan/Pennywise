package com.tamimrijan.pennywise.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tamimrijan.pennywise.data.PennywiseDbHelper
import com.tamimrijan.pennywise.data.PennywiseRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RecurringAutomationTest {

    private lateinit var db: PennywiseDbHelper
    private lateinit var repo: PennywiseRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.deleteDatabase("pennywise.db")
        db = PennywiseDbHelper(ctx)
        repo = PennywiseRepository(db)
    }

    @Test
    fun monthlySubscription_updatesAvailableCashReportsAndPreventsDuplicates() = runBlocking {
        // Opening salary: ৳9,000 on Jan 1, 2027
        val jan1 = LocalDate.of(2027, 1, 1)
        val jan9 = LocalDate.of(2027, 1, 9)
        val jan10 = LocalDate.of(2027, 1, 10)
        val feb10 = LocalDate.of(2027, 2, 10)

        repo.saveTransaction(
            Transaction(
                type = TransactionType.INCOME,
                amountMinor = 9_000_00L,
                categoryKey = IncomeCategory.SALARY.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                timestampMillis = MoneyFormat.toEpochMillis(jan1, 9, 0),
                description = "January Salary"
            )
        )

        // Create ৳330 ChatGPT Subscription due Jan 10, 2027
        val (ruleId, immediate) = repo.saveRecurringRule(
            RecurringRule(
                title = "ChatGPT Subscription",
                type = TransactionType.EXPENSE,
                amountMinor = 330_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.CARD,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = jan10.toEpochDay(),
                active = true,
                autoRecord = true
            ),
            todayEpochDay = jan9.toEpochDay()
        )
        assertTrue("Future recurring rule must not post before due date", immediate.isEmpty())

        // Before Jan 10: Available Cash must remain ৳9,000
        val beforeSnap = repo.snapshot.value
        val beforeDash = FinanceEngine.computeDashboardSummary(beforeSnap, jan9.toEpochDay(), YearMonth.of(2027, 1))
        assertEquals(9_000_00L, beforeDash.availableCashMinor)
        assertEquals(0L, beforeDash.monthlyExpenseMinor)

        // On Jan 10: materialize due recurring rules
        val generated = repo.materializeDueRecurring(jan10.toEpochDay())
        assertEquals(1, generated.size)
        assertEquals(330_00L, generated.first().amountMinor)
        assertEquals(RecurringEngine.occurrenceKey(ruleId, jan10.toEpochDay()), generated.first().recurringOccurrenceKey)

        // Re-running materialize repeatedly on Jan 10 must NEVER duplicate
        val secondPass = repo.materializeDueRecurring(jan10.toEpochDay())
        assertTrue(secondPass.isEmpty())

        // Even attempting a direct DB insert with the same occurrence_key is ignored by SQLite UNIQUE index
        val dupInsert = db.applyMaterializedRecurring(listOf(generated.first()), emptyList())
        assertTrue(dupInsert.isEmpty())

        val afterSnap = repo.snapshot.value
        val updatedRule = afterSnap.recurringRules.first { it.id == ruleId }
        assertEquals(feb10.toEpochDay(), updatedRule.nextDueEpochDay)

        // Verify Available Cash, Monthly Report, Yearly Report, Category & Payment Method stats
        val afterDash = FinanceEngine.computeDashboardSummary(afterSnap, jan10.toEpochDay(), YearMonth.of(2027, 1))
        assertEquals(8_670_00L, afterDash.availableCashMinor)
        assertEquals(330_00L, afterDash.monthlyExpenseMinor)

        val monthlyReport = FinanceEngine.computeMonthlyReport(afterSnap, YearMonth.of(2027, 1), jan10.toEpochDay(), "৳")
        assertEquals(330_00L, monthlyReport.totalExpenseMinor)
        assertEquals(330_00L, monthlyReport.categoryBreakdown.first { it.categoryKey == ExpenseCategory.BILLS.key }.amountMinor)
        assertEquals(330_00L, monthlyReport.paymentMethodStats.first { it.methodKey == PaymentMethod.CARD.key }.spentMinor)

        val yearlyReport = FinanceEngine.computeYearlyReport(afterSnap, 2027, jan10.toEpochDay(), "৳")
        assertEquals(330_00L, yearlyReport.totalExpenseMinor)
    }

    @Test
    fun missedDatesYearlyAndCustomSchedules_catchUpSafely() = runBlocking {
        val jan10 = LocalDate.of(2027, 1, 10)
        val mar15 = LocalDate.of(2027, 3, 15)
        val apr10 = LocalDate.of(2027, 4, 10)

        val (monthlyId, _) = repo.saveRecurringRule(
            RecurringRule(
                title = "Internet Bill",
                type = TransactionType.EXPENSE,
                amountMinor = 1_000_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.BKASH,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = jan10.toEpochDay(),
                autoRecord = true
            ),
            todayEpochDay = LocalDate.of(2027, 1, 1).toEpochDay()
        )

        val (yearlyId, _) = repo.saveRecurringRule(
            RecurringRule(
                title = "Domain Renewal",
                type = TransactionType.EXPENSE,
                amountMinor = 1_500_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.CARD,
                frequency = RecurringFrequency.YEARLY,
                nextDueEpochDay = jan10.toEpochDay(),
                autoRecord = true
            ),
            todayEpochDay = LocalDate.of(2027, 1, 1).toEpochDay()
        )

        val (customId, _) = repo.saveRecurringRule(
            RecurringRule(
                title = "Water Jar",
                type = TransactionType.EXPENSE,
                amountMinor = 100_00L,
                categoryKey = ExpenseCategory.GROCERIES.key,
                paymentMethod = PaymentMethod.CASH,
                frequency = RecurringFrequency.CUSTOM,
                customIntervalDays = 10,
                nextDueEpochDay = LocalDate.of(2027, 3, 1).toEpochDay(),
                autoRecord = true
            ),
            todayEpochDay = LocalDate.of(2027, 1, 1).toEpochDay()
        )

        // App reopens on Mar 15 after missing Jan 10, Feb 10, Mar 10 (monthly), Jan 10 (yearly), and Mar 1, Mar 11 (custom 10d)
        val generated = repo.materializeDueRecurring(mar15.toEpochDay())
        assertEquals(3 + 1 + 2, generated.size)

        val snap = repo.snapshot.value
        assertEquals(apr10.toEpochDay(), snap.recurringRules.first { it.id == monthlyId }.nextDueEpochDay)
        assertEquals(LocalDate.of(2028, 1, 10).toEpochDay(), snap.recurringRules.first { it.id == yearlyId }.nextDueEpochDay)
        assertEquals(LocalDate.of(2027, 3, 21).toEpochDay(), snap.recurringRules.first { it.id == customId }.nextDueEpochDay)
    }

    @Test
    fun manualConfirmationPauseSkipAndDelete_preserveAccountingIntegrity() = runBlocking {
        val dueDay = LocalDate.of(2027, 1, 10)
        val (ruleId, _) = repo.saveRecurringRule(
            RecurringRule(
                title = "Gym Membership",
                type = TransactionType.EXPENSE,
                amountMinor = 2_000_00L,
                categoryKey = ExpenseCategory.HEALTHCARE.key,
                paymentMethod = PaymentMethod.CASH,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = dueDay.toEpochDay(),
                active = true,
                autoRecord = false
            ),
            todayEpochDay = dueDay.toEpochDay()
        )

        // Manual-confirmation rule must NOT auto-record on due date
        val autoGenerated = repo.materializeDueRecurring(dueDay.toEpochDay())
        assertTrue(autoGenerated.isEmpty())
        assertEquals(1, RecurringEngine.pendingConfirmations(repo.snapshot.value.recurringRules, dueDay.toEpochDay()).size)

        // Confirming records the transaction once and moves nextDueEpochDay to Feb 10
        val confirmed = repo.confirmRecurringOccurrence(ruleId)
        assertNotNull(confirmed)
        assertEquals(2_000_00L, confirmed!!.amountMinor)
        assertEquals(LocalDate.of(2027, 2, 10).toEpochDay(), repo.snapshot.value.recurringRules.first { it.id == ruleId }.nextDueEpochDay)

        // Skipping moves Feb 10 -> Mar 10 without adding a transaction
        val skipped = repo.skipNextRecurringOccurrence(ruleId)
        assertEquals(LocalDate.of(2027, 3, 10).toEpochDay(), skipped!!.nextDueEpochDay)
        assertEquals(1, repo.snapshot.value.transactions.size)

        // Pausing prevents future auto-materialization even if switched to autoRecord
        repo.setRecurringRuleActive(ruleId, false)
        assertTrue(repo.materializeDueRecurring(LocalDate.of(2027, 5, 1).toEpochDay()).isEmpty())

        // Deleting the rule must NOT delete previously generated transactions
        repo.deleteRecurringRule(ruleId)
        assertTrue(repo.snapshot.value.recurringRules.isEmpty())
        assertEquals(1, repo.snapshot.value.transactions.size)
        assertEquals(2_000_00L, repo.snapshot.value.transactions.first().amountMinor)
    }
}
