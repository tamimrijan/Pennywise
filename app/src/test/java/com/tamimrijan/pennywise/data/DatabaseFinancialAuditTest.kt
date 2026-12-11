package com.tamimrijan.pennywise.data

import androidx.test.core.app.ApplicationProvider
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtRecord
import com.tamimrijan.pennywise.domain.DebtRepayment
import com.tamimrijan.pennywise.domain.ExpenseCategory
import com.tamimrijan.pennywise.domain.FinanceEngine
import com.tamimrijan.pennywise.domain.IncomeCategory
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.PaymentMethod
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34])
class DatabaseFinancialAuditTest {

    @Test
    fun sqliteCrudUpdatesDashboardAndReportsConsistently() = runBlocking {
        val db = PennywiseDbHelper(ApplicationProvider.getApplicationContext())
        db.clearAll()
        val repo = PennywiseRepository(db)

        val nov18 = LocalDate.of(2026, 11, 18)
        val dec10 = LocalDate.of(2026, 12, 10)
        val dec10Day = dec10.toEpochDay()

        val salaryId = repo.saveTransaction(
            Transaction(
                type = TransactionType.INCOME,
                amountMinor = 9_000_00L,
                categoryKey = IncomeCategory.SALARY.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                timestampMillis = MoneyFormat.toEpochMillis(nov18, 9, 30),
                description = "November salary"
            )
        )
        val foodId = repo.saveTransaction(
            Transaction(
                type = TransactionType.EXPENSE,
                amountMinor = 1_500_00L,
                categoryKey = ExpenseCategory.FOOD.key,
                paymentMethod = PaymentMethod.BKASH,
                timestampMillis = MoneyFormat.toEpochMillis(dec10, 13, 0),
                description = "Team lunch"
            )
        )
        val personId = repo.savePerson(Person(name = "Rahim"))
        val debtId = repo.saveDebt(
            DebtRecord(
                personId = personId,
                direction = DebtDirection.BORROWED,
                principalMinor = 3_000_00L,
                paymentMethod = PaymentMethod.CASH,
                dateEpochDay = dec10Day,
                dueDateEpochDay = dec10Day + 10
            )
        )
        repo.addRepayment(
            DebtRepayment(
                debtId = debtId,
                amountMinor = 1_000_00L,
                paymentMethod = PaymentMethod.CASH,
                dateEpochDay = dec10Day
            )
        )

        val snap1 = repo.snapshot.value
        val decDash = FinanceEngine.computeDashboardSummary(snap1, dec10Day, YearMonth.of(2026, 12))
        val novDash = FinanceEngine.computeDashboardSummary(snap1, dec10Day, YearMonth.of(2026, 11))

        // Lifetime Available Cash: 9,000 - 1,500 + 3,000 - 1,000 = 9,500
        // Lifetime Net Balance: 9,500 - 2,000 (payables) + 0 (receivables) = 7,500 (= 9,000 income - 1,500 expense)
        assertEquals(9_500_00L, decDash.availableCashMinor)
        assertEquals(9_500_00L, novDash.availableCashMinor)
        assertEquals(7_500_00L, decDash.netBalanceMinor)
        assertEquals(7_500_00L, novDash.netBalanceMinor)
        assertEquals(9_000_00L, novDash.monthlyIncomeMinor)
        assertEquals(0L, decDash.monthlyIncomeMinor)
        assertEquals(1_500_00L, decDash.monthlyExpenseMinor)
        assertEquals(2_000_00L, decDash.moneyYetToPayMinor)

        // Edit salary to 10,000 and delete food expense -> Available Cash 12,000, Net Balance 10,000
        repo.saveTransaction(
            snap1.transactions.first { it.id == salaryId }.copy(amountMinor = 10_000_00L)
        )
        repo.deleteTransaction(foodId)

        val snap2 = repo.snapshot.value
        val afterDash = FinanceEngine.computeDashboardSummary(snap2, dec10Day, YearMonth.of(2026, 12))
        assertEquals(12_000_00L, afterDash.availableCashMinor)
        assertEquals(10_000_00L, afterDash.netBalanceMinor)
        assertEquals(0L, afterDash.monthlyExpenseMinor)

        db.close()
    }
}
