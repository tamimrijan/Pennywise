package com.tamimrijan.pennywise.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class FinanceEngineTest {

    private val today = LocalDate.of(2026, 12, 10)
    private val todayDay = today.toEpochDay()

    @Test
    fun partialRepaymentsAutomaticallyUpdateRemainingBalanceAndStatus() {
        val debt = DebtRecord(
            id = 1L,
            personId = 10L,
            direction = DebtDirection.LENT,
            principalMinor = 10_000_00L,
            paymentMethod = PaymentMethod.BKASH,
            dateEpochDay = todayDay - 10,
            dueDateEpochDay = todayDay + 5
        )

        val initial = FinanceEngine.computeDebtState(debt, "Rahim", emptyList(), todayDay)
        assertEquals(10_000_00L, initial.remainingMinor)
        assertEquals(DebtStatus.ACTIVE, initial.status)

        val partial = FinanceEngine.computeDebtState(
            debt,
            "Rahim",
            listOf(DebtRepayment(1L, 1L, 3_500_00L, PaymentMethod.BKASH, todayDay - 2)),
            todayDay
        )
        assertEquals(3_500_00L, partial.paidMinor)
        assertEquals(6_500_00L, partial.remainingMinor)
        assertEquals(DebtStatus.PARTIAL, partial.status)
        assertEquals(0.35f, partial.progress, 0.001f)

        val settled = FinanceEngine.computeDebtState(
            debt,
            "Rahim",
            listOf(
                DebtRepayment(1L, 1L, 3_500_00L, PaymentMethod.BKASH, todayDay - 2),
                DebtRepayment(2L, 1L, 6_500_00L, PaymentMethod.CASH, todayDay)
            ),
            todayDay
        )
        assertEquals(0L, settled.remainingMinor)
        assertEquals(DebtStatus.SETTLED, settled.status)
        assertEquals(1.0f, settled.progress, 0.001f)
    }

    @Test
    fun overdueDebtIsFlaggedWhenDueDatePassedWithRemainingBalance() {
        val debt = DebtRecord(
            id = 2L,
            personId = 10L,
            direction = DebtDirection.LENT,
            principalMinor = 5_000_00L,
            paymentMethod = PaymentMethod.NAGAD,
            dateEpochDay = todayDay - 15,
            dueDateEpochDay = todayDay - 2
        )
        val state = FinanceEngine.computeDebtState(debt, "Nadia", emptyList(), todayDay)
        assertEquals(DebtStatus.OVERDUE, state.status)
        assertEquals(-2L, state.daysUntilDue)
    }

    @Test
    fun dashboardSummaryComputesExactBalanceIncomeExpenseAndReceivables() {
        val snapshot = FinanceSnapshot(
            transactions = listOf(
                Transaction(1L, TransactionType.INCOME, 50_000_00L, IncomeCategory.SALARY.key, PaymentMethod.BANK_ACCOUNT, MoneyFormat.toEpochMillis(today, 9, 0, ZoneOffset.UTC)),
                Transaction(2L, TransactionType.EXPENSE, 12_000_00L, ExpenseCategory.BILLS.key, PaymentMethod.BANK_ACCOUNT, MoneyFormat.toEpochMillis(today, 10, 0, ZoneOffset.UTC)),
                Transaction(3L, TransactionType.EXPENSE, 3_000_00L, ExpenseCategory.FOOD.key, PaymentMethod.BKASH, MoneyFormat.toEpochMillis(today, 12, 0, ZoneOffset.UTC))
            ),
            people = listOf(Person(1L, "Rahim"), Person(2L, "Tanvir")),
            debts = listOf(
                DebtRecord(1L, 1L, DebtDirection.LENT, 10_000_00L, PaymentMethod.BKASH, todayDay - 5, todayDay + 3),
                DebtRecord(2L, 2L, DebtDirection.BORROWED, 4_000_00L, PaymentMethod.CASH, todayDay - 3, todayDay + 7)
            ),
            repayments = listOf(
                DebtRepayment(1L, 1L, 2_000_00L, PaymentMethod.BKASH, todayDay - 1)
            ),
            budgets = listOf(
                Budget(1L, null, 18_000_00L), // 15,000 / 18,000 = 83% -> WARNING
                Budget(2L, ExpenseCategory.FOOD.key, 2_500_00L) // 3,000 / 2,500 = 120% -> EXCEEDED
            )
        )

        val summary = FinanceEngine.computeDashboardSummary(snapshot, todayDay, zoneId = ZoneOffset.UTC)
        assertEquals(50_000_00L, summary.monthlyIncomeMinor)
        assertEquals(15_000_00L, summary.monthlyExpenseMinor)
        assertEquals(35_000_00L, summary.monthlyNetMinor)
        assertEquals(70, summary.savingsRatePercent)
        assertEquals(8_000_00L, summary.moneyYetToReceiveMinor)
        assertEquals(4_000_00L, summary.moneyYetToPayMinor)
        // 50,000 - 15,000 - 8,000 (still lent out) + 4,000 (still borrowed) = 31,000
        assertEquals(31_000_00L, summary.totalBalanceMinor)
        assertEquals(2, summary.budgetAlerts.size)
        assertTrue(summary.budgetAlerts.any { it.warningLevel == BudgetWarningLevel.EXCEEDED })
        assertTrue(summary.budgetAlerts.any { it.warningLevel == BudgetWarningLevel.WARNING })
    }

    @Test
    fun monthlyReportProducesCategoryBreakdownAndPaymentMethodStats() {
        val snapshot = FinanceSnapshot(
            transactions = listOf(
                Transaction(1L, TransactionType.INCOME, 60_000_00L, IncomeCategory.SALARY.key, PaymentMethod.BANK_ACCOUNT, MoneyFormat.toEpochMillis(today, 9, 0, ZoneOffset.UTC)),
                Transaction(2L, TransactionType.EXPENSE, 6_000_00L, ExpenseCategory.FOOD.key, PaymentMethod.BKASH, MoneyFormat.toEpochMillis(today, 12, 0, ZoneOffset.UTC)),
                Transaction(3L, TransactionType.EXPENSE, 4_000_00L, ExpenseCategory.TRANSPORTATION.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(today, 14, 0, ZoneOffset.UTC))
            )
        )

        val report = FinanceEngine.computeMonthlyReport(snapshot, YearMonth.of(2026, 12), todayDay, "৳", ZoneOffset.UTC)
        assertEquals(60_000_00L, report.totalIncomeMinor)
        assertEquals(10_000_00L, report.totalExpenseMinor)
        assertEquals(2, report.categoryBreakdown.size)
        assertEquals(ExpenseCategory.FOOD.key, report.categoryBreakdown.first().categoryKey)
        assertEquals(60f, report.categoryBreakdown.first().sharePercent, 0.1f)
        assertEquals(3, report.paymentMethodStats.size)
    }

    @Test
    fun filterAndSortTransactionsHandlesQueryMethodAndSortOrder() {
        val txs = listOf(
            Transaction(1L, TransactionType.EXPENSE, 500_00L, ExpenseCategory.FOOD.key, PaymentMethod.BKASH, MoneyFormat.toEpochMillis(today, 12, 0, ZoneOffset.UTC), "Biryani lunch"),
            Transaction(2L, TransactionType.EXPENSE, 1_500_00L, ExpenseCategory.SHOPPING.key, PaymentMethod.NAGAD, MoneyFormat.toEpochMillis(today, 15, 0, ZoneOffset.UTC), "Headphones"),
            Transaction(3L, TransactionType.INCOME, 60_000_00L, IncomeCategory.SALARY.key, PaymentMethod.BANK_ACCOUNT, MoneyFormat.toEpochMillis(today, 9, 0, ZoneOffset.UTC), "Monthly salary")
        )

        val byQuery = FinanceEngine.filterAndSortTransactions(
            txs,
            TransactionFilter(query = "biryani"),
            todayDay,
            ZoneOffset.UTC
        )
        assertEquals(1, byQuery.size)
        assertEquals(1L, byQuery.first().id)

        val byAmount = FinanceEngine.filterAndSortTransactions(
            txs,
            TransactionFilter(query = "1500"),
            todayDay,
            ZoneOffset.UTC
        )
        assertEquals(1, byAmount.size)
        assertEquals(2L, byAmount.first().id)

        val byAmountRange = FinanceEngine.filterAndSortTransactions(
            txs,
            TransactionFilter(minAmountMinor = 600_00L, maxAmountMinor = 2_000_00L),
            todayDay,
            ZoneOffset.UTC
        )
        assertEquals(1, byAmountRange.size)
        assertEquals(2L, byAmountRange.first().id)

        val highestFirst = FinanceEngine.filterAndSortTransactions(
            txs,
            TransactionFilter(type = TransactionType.EXPENSE, sortOrder = SortOrder.HIGHEST),
            todayDay,
            ZoneOffset.UTC
        )
        assertEquals(listOf(2L, 1L), highestFirst.map { it.id })
    }

    @Test
    fun nineThousandMonthlyScenarioComputesExactTotalsAndPreservesPreviousMonth() {
        val dec = YearMonth.of(2026, 12)
        val nov = YearMonth.of(2026, 11)
        val snapshot = FinanceSnapshot(
            transactions = listOf(
                // December: ৳9,000 income, ৳6,000 expenses -> ৳3,000 remaining
                Transaction(1L, TransactionType.INCOME, 9_000_00L, IncomeCategory.SALARY.key, PaymentMethod.BANK_ACCOUNT, MoneyFormat.toEpochMillis(dec.atDay(1), 9, 0, ZoneOffset.UTC), "Monthly salary"),
                Transaction(2L, TransactionType.EXPENSE, 2_000_00L, ExpenseCategory.FOOD.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(dec.atDay(3), 13, 0, ZoneOffset.UTC), "Meals"),
                Transaction(3L, TransactionType.EXPENSE, 1_500_00L, ExpenseCategory.TRANSPORTATION.key, PaymentMethod.BKASH, MoneyFormat.toEpochMillis(dec.atDay(4), 9, 30, ZoneOffset.UTC), "Commute"),
                Transaction(4L, TransactionType.EXPENSE, 1_000_00L, ExpenseCategory.SHOPPING.key, PaymentMethod.NAGAD, MoneyFormat.toEpochMillis(dec.atDay(5), 18, 0, ZoneOffset.UTC), "Clothes"),
                Transaction(5L, TransactionType.EXPENSE, 500_00L, ExpenseCategory.MOBILE_RECHARGE.key, PaymentMethod.MOBILE_RECHARGE, MoneyFormat.toEpochMillis(dec.atDay(6), 11, 0, ZoneOffset.UTC), "Data pack"),
                Transaction(6L, TransactionType.EXPENSE, 1_000_00L, ExpenseCategory.OTHERS.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(dec.atDay(8), 16, 0, ZoneOffset.UTC), "Misc", paymentMethodKey = "CUSTOM:Upay"),
                // November historical data
                Transaction(7L, TransactionType.INCOME, 9_000_00L, IncomeCategory.SALARY.key, PaymentMethod.BANK_ACCOUNT, MoneyFormat.toEpochMillis(nov.atDay(1), 9, 0, ZoneOffset.UTC), "Nov salary"),
                Transaction(8L, TransactionType.EXPENSE, 5_000_00L, ExpenseCategory.FOOD.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(nov.atDay(10), 12, 0, ZoneOffset.UTC), "Nov food")
            ),
            customPaymentMethods = listOf(CustomPaymentMethod(1L, "Upay"))
        )

        val decReport = FinanceEngine.computeMonthlyReport(snapshot, dec, todayDay, "৳", ZoneOffset.UTC)
        assertEquals(9_000_00L, decReport.totalIncomeMinor)
        assertEquals(6_000_00L, decReport.totalExpenseMinor)
        assertEquals(3_000_00L, decReport.netMinor)
        assertEquals(6, decReport.periodTransactions.size)
        assertEquals(31, decReport.dailyTrend.size)
        assertTrue(decReport.paymentMethodStats.any { it.label == "Upay" && it.spentMinor == 1_000_00L })
        assertEquals(1_000_00L, decReport.monthComparison?.expenseDeltaMinor)
        assertEquals(20, decReport.monthComparison?.expenseDeltaPercent)

        val novReport = FinanceEngine.computeMonthlyReport(snapshot, nov, todayDay, "৳", ZoneOffset.UTC)
        assertEquals(9_000_00L, novReport.totalIncomeMinor)
        assertEquals(5_000_00L, novReport.totalExpenseMinor)
        assertEquals(4_000_00L, novReport.netMinor)
    }

    @Test
    fun detectNewBudgetAlertsFiresOn80PercentWarningAnd100PercentExceeded() {
        val month = YearMonth.of(2026, 12)
        val budgets = listOf(Budget(1L, ExpenseCategory.FOOD.key, 2_000_00L))
        val before = listOf(
            Transaction(1L, TransactionType.EXPENSE, 1_400_00L, ExpenseCategory.FOOD.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(today, 12, 0, ZoneOffset.UTC))
        )
        val afterWarning = before + Transaction(2L, TransactionType.EXPENSE, 300_00L, ExpenseCategory.FOOD.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(today, 19, 0, ZoneOffset.UTC))

        val warnAlerts = FinanceEngine.detectNewBudgetAlerts(before, afterWarning, budgets, month, "৳", ZoneOffset.UTC)
        assertEquals(1, warnAlerts.size)
        assertEquals(BudgetWarningLevel.WARNING, warnAlerts.first().warningLevel)

        val afterExceeded = afterWarning + Transaction(3L, TransactionType.EXPENSE, 400_00L, ExpenseCategory.FOOD.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(today, 21, 0, ZoneOffset.UTC))
        val excAlerts = FinanceEngine.detectNewBudgetAlerts(afterWarning, afterExceeded, budgets, month, "৳", ZoneOffset.UTC)
        assertEquals(1, excAlerts.size)
        assertEquals(BudgetWarningLevel.EXCEEDED, excAlerts.first().warningLevel)
    }

    @Test
    fun fullFinancialAuditAcrossNovemberAndDecemberPreservesLifetimeBalance() {
        val nov = YearMonth.of(2026, 11)
        val dec = YearMonth.of(2026, 12)
        val nov18 = LocalDate.of(2026, 11, 18)
        val dec10 = LocalDate.of(2026, 12, 10)
        val dec10Day = dec10.toEpochDay()

        val snapshot = FinanceSnapshot(
            transactions = listOf(
                // Nov 18 salary: +9,000
                Transaction(1L, TransactionType.INCOME, 9_000_00L, IncomeCategory.SALARY.key, PaymentMethod.BANK_ACCOUNT, MoneyFormat.toEpochMillis(nov18, 10, 0, ZoneOffset.UTC), "November salary"),
                // Nov expenses: -1,200 (800 + 400)
                Transaction(2L, TransactionType.EXPENSE, 800_00L, ExpenseCategory.FOOD.key, PaymentMethod.CASH, MoneyFormat.toEpochMillis(LocalDate.of(2026, 11, 20), 13, 0, ZoneOffset.UTC), "Lunch"),
                Transaction(3L, TransactionType.EXPENSE, 400_00L, ExpenseCategory.TRANSPORTATION.key, PaymentMethod.BKASH, MoneyFormat.toEpochMillis(LocalDate.of(2026, 11, 25), 9, 0, ZoneOffset.UTC), "Bus"),
                // Dec expenses (NO Dec income): -500
                Transaction(4L, TransactionType.EXPENSE, 500_00L, ExpenseCategory.MOBILE_RECHARGE.key, PaymentMethod.NAGAD, MoneyFormat.toEpochMillis(LocalDate.of(2026, 12, 2), 11, 0, ZoneOffset.UTC), "Internet")
            ),
            people = listOf(
                Person(1L, "Rahim"),
                Person(2L, "Nadia"),
                Person(3L, "Tanvir"),
                Person(4L, "Sadia")
            ),
            debts = listOf(
                // Lent 2,000 to Rahim, 500 repaid -> 1,500 receivable
                DebtRecord(1L, 1L, DebtDirection.LENT, 2_000_00L, PaymentMethod.BKASH, nov18.toEpochDay(), dec10Day + 5),
                // Lent 1,000 to Nadia, 1,000 repaid -> 0 receivable (settled)
                DebtRecord(2L, 2L, DebtDirection.LENT, 1_000_00L, PaymentMethod.CASH, nov18.toEpochDay(), dec10Day - 1),
                // Borrowed 3,000 from Tanvir, 1,000 repaid -> 2,000 payable
                DebtRecord(3L, 3L, DebtDirection.BORROWED, 3_000_00L, PaymentMethod.BANK_ACCOUNT, nov18.toEpochDay(), dec10Day + 7),
                // Borrowed 1,500 from Sadia, 1,500 repaid -> 0 payable (settled)
                DebtRecord(4L, 4L, DebtDirection.BORROWED, 1_500_00L, PaymentMethod.ROCKET, nov18.toEpochDay(), dec10Day - 2)
            ),
            repayments = listOf(
                DebtRepayment(1L, 1L, 500_00L, PaymentMethod.BKASH, dec10Day - 3),
                DebtRepayment(2L, 2L, 1_000_00L, PaymentMethod.CASH, dec10Day - 2),
                DebtRepayment(3L, 3L, 1_000_00L, PaymentMethod.BANK_ACCOUNT, dec10Day - 1),
                DebtRepayment(4L, 4L, 1_500_00L, PaymentMethod.ROCKET, dec10Day - 2)
            )
        )

        // Expected cashflows:
        // Inflows: 9,000 (income) + 3,000 (borrowed Tanvir) + 1,500 (borrowed Sadia) + 500 (repaid Rahim) + 1,000 (repaid Nadia) = 15,000
        // Outflows: 1,700 (expenses) + 2,000 (lent Rahim) + 1,000 (lent Nadia) + 1,000 (repaid Tanvir) + 1,500 (repaid Sadia) = 7,200
        // Available Cash = 15,000 - 7,200 = 7,800
        val novDash = FinanceEngine.computeDashboardSummary(snapshot, dec10Day, nov, ZoneOffset.UTC)
        val decDash = FinanceEngine.computeDashboardSummary(snapshot, dec10Day, dec, ZoneOffset.UTC)

        // Lifetime balance NEVER changes when switching months
        assertEquals(7_800_00L, novDash.totalBalanceMinor)
        assertEquals(7_800_00L, decDash.totalBalanceMinor)

        // Monthly income & expenses strictly follow selected calendar month
        assertEquals(9_000_00L, novDash.monthlyIncomeMinor)
        assertEquals(1_200_00L, novDash.monthlyExpenseMinor)
        assertEquals(0L, decDash.monthlyIncomeMinor)
        assertEquals(500_00L, decDash.monthlyExpenseMinor)

        // Outstanding receivables & payables exclude fully settled loans
        assertEquals(1_500_00L, decDash.moneyYetToReceiveMinor)
        assertEquals(2_000_00L, decDash.moneyYetToPayMinor)

        // Reports match Dashboard exactly
        val novReport = FinanceEngine.computeMonthlyReport(snapshot, nov, dec10Day, "৳", ZoneOffset.UTC)
        val decReport = FinanceEngine.computeMonthlyReport(snapshot, dec, dec10Day, "৳", ZoneOffset.UTC)
        val yearReport = FinanceEngine.computeYearlyReport(snapshot, 2026, dec10Day, "৳", ZoneOffset.UTC)

        assertEquals(novDash.monthlyIncomeMinor, novReport.totalIncomeMinor)
        assertEquals(novDash.monthlyExpenseMinor, novReport.totalExpenseMinor)
        assertEquals(decDash.monthlyIncomeMinor, decReport.totalIncomeMinor)
        assertEquals(decDash.monthlyExpenseMinor, decReport.totalExpenseMinor)
        assertEquals(9_000_00L, yearReport.totalIncomeMinor)
        assertEquals(1_700_00L, yearReport.totalExpenseMinor)
        assertEquals(1_500_00L, yearReport.lentPendingMinor)
        assertEquals(2_000_00L, yearReport.borrowedPendingMinor)
        // Net Balance = Available Cash (7,800) - Payables (2,000) + Receivables (1,500) = 7,300 (= 9,000 income - 1,700 expense)
        assertEquals(7_300_00L, novDash.netBalanceMinor)
        assertEquals(7_300_00L, decDash.netBalanceMinor)
    }

    @Test
    fun salary9000PlusBorrowed3000SeparatesAvailableCashAndNetBalance() {
        val nov = YearMonth.of(2026, 11)
        val dec = YearMonth.of(2026, 12)
        val nov18 = LocalDate.of(2026, 11, 18)
        val nov18Day = nov18.toEpochDay()

        val snapshot = FinanceSnapshot(
            transactions = listOf(
                Transaction(
                    id = 1L,
                    type = TransactionType.INCOME,
                    amountMinor = 9_000_00L,
                    categoryKey = IncomeCategory.SALARY.key,
                    paymentMethod = PaymentMethod.BANK_ACCOUNT,
                    timestampMillis = MoneyFormat.toEpochMillis(nov18, 10, 0, ZoneOffset.UTC),
                    description = "Salary"
                )
            ),
            people = listOf(Person(1L, "Friend")),
            debts = listOf(
                DebtRecord(
                    id = 1L,
                    personId = 1L,
                    direction = DebtDirection.BORROWED,
                    principalMinor = 3_000_00L,
                    paymentMethod = PaymentMethod.CASH,
                    dateEpochDay = nov18Day,
                    dueDateEpochDay = nov18Day + 20
                )
            )
        )

        val novDash = FinanceEngine.computeDashboardSummary(snapshot, nov18Day, nov, ZoneOffset.UTC)
        assertEquals(9_000_00L, novDash.monthlyIncomeMinor)
        assertEquals(9_000_00L, novDash.lifetime.lifetimeIncomeMinor)
        assertEquals(3_000_00L, novDash.totalBorrowedMinor)
        assertEquals(12_000_00L, novDash.availableCashMinor)
        assertEquals(3_000_00L, novDash.moneyYetToPayMinor)
        assertEquals(0L, novDash.moneyYetToReceiveMinor)
        assertEquals(9_000_00L, novDash.netBalanceMinor)

        // Switching to December keeps lifetime Available Cash (12,000) & Net Balance (9,000), while Dec income is 0
        val decDash = FinanceEngine.computeDashboardSummary(snapshot, LocalDate.of(2026, 12, 10).toEpochDay(), dec, ZoneOffset.UTC)
        assertEquals(0L, decDash.monthlyIncomeMinor)
        assertEquals(12_000_00L, decDash.availableCashMinor)
        assertEquals(9_000_00L, decDash.netBalanceMinor)
    }
}
