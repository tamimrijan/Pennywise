package com.tamimrijan.pennywise.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min

enum class SortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    HIGHEST("Highest"),
    LOWEST("Lowest")
}

enum class DateRangePreset(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    THIS_WEEK("7 Days"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year")
}

enum class BudgetWarningLevel {
    OK,
    WARNING,
    EXCEEDED
}

data class TransactionFilter(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryKey: String? = null,
    val paymentMethodKey: String? = null,
    val dateRange: DateRangePreset = DateRangePreset.ALL,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val minAmountMinor: Long? = null,
    val maxAmountMinor: Long? = null
)

data class DebtComputedState(
    val record: DebtRecord,
    val personName: String,
    val repayments: List<DebtRepayment>,
    val paidMinor: Long,
    val remainingMinor: Long,
    val progress: Float,
    val status: DebtStatus,
    val daysUntilDue: Long?
)

data class PersonSummary(
    val person: Person,
    val debts: List<DebtComputedState>,
    val totalLentMinor: Long,
    val lentRemainingMinor: Long,
    val totalBorrowedMinor: Long,
    val borrowedRemainingMinor: Long,
    val netBalanceMinor: Long, // positive = they owe you, negative = you owe them
    val overdueCount: Int,
    val nextDueEpochDay: Long?
)

data class BudgetStatus(
    val budget: Budget,
    val label: String,
    val spentMinor: Long,
    val remainingMinor: Long,
    val progress: Float,
    val warningLevel: BudgetWarningLevel
)

data class LifetimeCashflow(
    val lifetimeIncomeMinor: Long,
    val lifetimeExpenseMinor: Long,
    val totalLentPrincipalMinor: Long,
    val totalLentRepaidMinor: Long,
    val totalBorrowedPrincipalMinor: Long,
    val totalBorrowedRepaidMinor: Long,
    val outstandingReceivablesMinor: Long,
    val outstandingPayablesMinor: Long,
    val availableCashBalanceMinor: Long,
    val netBalanceMinor: Long
)

data class TransactionTotals(
    val incomeMinor: Long,
    val expenseMinor: Long,
    val netMinor: Long
)

data class DashboardSummary(
    val month: YearMonth,
    val lifetime: LifetimeCashflow,
    val availableCashMinor: Long,
    val netBalanceMinor: Long,
    val totalBalanceMinor: Long,
    val monthlyIncomeMinor: Long,
    val monthlyExpenseMinor: Long,
    val monthlyNetMinor: Long,
    val savingsRatePercent: Int,
    val totalLentMinor: Long,
    val totalBorrowedMinor: Long,
    val moneyYetToReceiveMinor: Long,
    val moneyYetToPayMinor: Long,
    val upcomingDeadlines: List<DebtComputedState>,
    val overdueCount: Int,
    val budgetAlerts: List<BudgetStatus>
)

data class CategoryBreakdown(
    val categoryKey: String,
    val label: String,
    val amountMinor: Long,
    val sharePercent: Float,
    val transactionCount: Int
)

data class PaymentMethodStat(
    val methodKey: String,
    val label: String,
    val builtInMethod: PaymentMethod?,
    val spentMinor: Long,
    val receivedMinor: Long,
    val netMinor: Long,
    val transactionCount: Int
)

data class PeriodBarPoint(
    val label: String,
    val incomeMinor: Long,
    val expenseMinor: Long
)

data class DailySpendPoint(
    val dayOfMonth: Int,
    val expenseMinor: Long,
    val incomeMinor: Long
)

data class MonthComparison(
    val previousLabel: String,
    val prevIncomeMinor: Long,
    val prevExpenseMinor: Long,
    val incomeDeltaMinor: Long,
    val expenseDeltaMinor: Long,
    val expenseDeltaPercent: Int?,
    val sixMonthHistory: List<PeriodBarPoint>
)

data class FinancialInsight(
    val title: String,
    val detail: String,
    val isWarning: Boolean = false
)

data class FinancialReport(
    val periodLabel: String,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val netMinor: Long,
    val savingsRatePercent: Int,
    val categoryBreakdown: List<CategoryBreakdown>,
    val paymentMethodStats: List<PaymentMethodStat>,
    val chartPoints: List<PeriodBarPoint>,
    val dailyTrend: List<DailySpendPoint>,
    val averageDailySpendMinor: Long,
    val monthComparison: MonthComparison?,
    val periodTransactions: List<Transaction>,
    val totalLentMinor: Long,
    val lentRepaidMinor: Long,
    val lentPendingMinor: Long,
    val totalBorrowedMinor: Long,
    val borrowedRepaidMinor: Long,
    val borrowedPendingMinor: Long,
    val insights: List<FinancialInsight>
)

data class BudgetAlertNotification(
    val budgetId: Long,
    val label: String,
    val warningLevel: BudgetWarningLevel,
    val spentMinor: Long,
    val limitMinor: Long,
    val title: String,
    val body: String
)

object FinanceEngine {

    fun computeDebtState(
        record: DebtRecord,
        personName: String,
        repayments: List<DebtRepayment>,
        todayEpochDay: Long
    ): DebtComputedState {
        val sortedRepayments = repayments.sortedByDescending { it.dateEpochDay }
        val paidMinor = sortedRepayments.sumOf { it.amountMinor }
        val remainingMinor = max(0L, record.principalMinor - paidMinor)
        val progress = if (record.principalMinor > 0L) {
            (paidMinor.toFloat() / record.principalMinor.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
        val daysUntilDue = record.dueDateEpochDay?.let { it - todayEpochDay }
        val status = when {
            remainingMinor <= 0L -> DebtStatus.SETTLED
            daysUntilDue != null && daysUntilDue < 0L -> DebtStatus.OVERDUE
            paidMinor > 0L -> DebtStatus.PARTIAL
            else -> DebtStatus.ACTIVE
        }
        return DebtComputedState(
            record = record,
            personName = personName,
            repayments = sortedRepayments,
            paidMinor = paidMinor,
            remainingMinor = remainingMinor,
            progress = progress,
            status = status,
            daysUntilDue = daysUntilDue
        )
    }

    fun computeAllDebtStates(
        snapshot: FinanceSnapshot,
        todayEpochDay: Long
    ): List<DebtComputedState> {
        val personNames = snapshot.people.associate { it.id to it.name }
        val repaymentsByDebt = snapshot.repayments.groupBy { it.debtId }
        return snapshot.debts.map { debt ->
            computeDebtState(
                record = debt,
                personName = personNames[debt.personId] ?: "Unknown",
                repayments = repaymentsByDebt[debt.id].orEmpty(),
                todayEpochDay = todayEpochDay
            )
        }
    }

    fun computePersonSummaries(
        snapshot: FinanceSnapshot,
        todayEpochDay: Long
    ): List<PersonSummary> {
        val allStates = computeAllDebtStates(snapshot, todayEpochDay)
        val statesByPerson = allStates.groupBy { it.record.personId }
        return snapshot.people.map { person ->
            val personDebts = statesByPerson[person.id].orEmpty()
                .sortedWith(
                    compareBy<DebtComputedState> { it.status == DebtStatus.SETTLED }
                        .thenBy { it.record.dueDateEpochDay ?: Long.MAX_VALUE }
                        .thenByDescending { it.record.dateEpochDay }
                )
            val lent = personDebts.filter { it.record.direction == DebtDirection.LENT }
            val borrowed = personDebts.filter { it.record.direction == DebtDirection.BORROWED }
            val totalLent = lent.sumOf { it.record.principalMinor }
            val lentRemaining = lent.sumOf { it.remainingMinor }
            val totalBorrowed = borrowed.sumOf { it.record.principalMinor }
            val borrowedRemaining = borrowed.sumOf { it.remainingMinor }
            val overdueCount = personDebts.count { it.status == DebtStatus.OVERDUE }
            val nextDue = personDebts
                .filter { it.status != DebtStatus.SETTLED && it.record.dueDateEpochDay != null }
                .minOfOrNull { it.record.dueDateEpochDay!! }

            PersonSummary(
                person = person,
                debts = personDebts,
                totalLentMinor = totalLent,
                lentRemainingMinor = lentRemaining,
                totalBorrowedMinor = totalBorrowed,
                borrowedRemainingMinor = borrowedRemaining,
                netBalanceMinor = lentRemaining - borrowedRemaining,
                overdueCount = overdueCount,
                nextDueEpochDay = nextDue
            )
        }.sortedWith(
            compareByDescending<PersonSummary> { it.overdueCount > 0 }
                .thenByDescending { it.lentRemainingMinor + it.borrowedRemainingMinor }
                .thenBy { it.person.name.lowercase() }
        )
    }

    fun computeBudgetStatuses(
        transactions: List<Transaction>,
        budgets: List<Budget>,
        month: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<BudgetStatus> {
        val monthExpenses = transactions.filter { tx ->
            tx.type == TransactionType.EXPENSE &&
                YearMonth.from(MoneyFormat.toLocalDate(tx.timestampMillis, zoneId)) == month
        }
        val totalExpense = monthExpenses.sumOf { it.amountMinor }
        val byCategory = monthExpenses.groupBy { it.categoryKey }
            .mapValues { (_, list) -> list.sumOf { it.amountMinor } }

        return budgets.map { budget ->
            val spent = if (budget.categoryKey == null) {
                totalExpense
            } else {
                byCategory[budget.categoryKey] ?: 0L
            }
            val label = if (budget.categoryKey == null) {
                "Overall Monthly Budget"
            } else {
                ExpenseCategory.fromKey(budget.categoryKey).label
            }
            val ratio = if (budget.limitMinor > 0L) {
                spent.toFloat() / budget.limitMinor.toFloat()
            } else {
                0f
            }
            val warning = when {
                ratio >= 1.0f -> BudgetWarningLevel.EXCEEDED
                ratio >= 0.8f -> BudgetWarningLevel.WARNING
                else -> BudgetWarningLevel.OK
            }
            BudgetStatus(
                budget = budget,
                label = label,
                spentMinor = spent,
                remainingMinor = budget.limitMinor - spent,
                progress = ratio.coerceIn(0f, 1f),
                warningLevel = warning
            )
        }.sortedWith(
            compareBy<BudgetStatus> { it.budget.categoryKey != null }
                .thenByDescending { it.progress }
        )
    }

    /**
     * Detects budgets that crossed into WARNING (>=80%) or EXCEEDED (>=100%) after a new or edited transaction.
     */
    fun detectNewBudgetAlerts(
        beforeTransactions: List<Transaction>,
        afterTransactions: List<Transaction>,
        budgets: List<Budget>,
        month: YearMonth,
        currencySymbol: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<BudgetAlertNotification> {
        if (budgets.isEmpty()) return emptyList()
        val beforeMap = computeBudgetStatuses(beforeTransactions, budgets, month, zoneId)
            .associateBy { it.budget.id }
        val afterList = computeBudgetStatuses(afterTransactions, budgets, month, zoneId)

        val alerts = mutableListOf<BudgetAlertNotification>()
        for (after in afterList) {
            if (after.warningLevel == BudgetWarningLevel.OK) continue
            val prevLevel = beforeMap[after.budget.id]?.warningLevel ?: BudgetWarningLevel.OK
            val escalated = (after.warningLevel == BudgetWarningLevel.EXCEEDED && prevLevel != BudgetWarningLevel.EXCEEDED) ||
                (after.warningLevel == BudgetWarningLevel.WARNING && prevLevel == BudgetWarningLevel.OK)
            if (escalated) {
                val spentStr = MoneyFormat.format(after.spentMinor, currencySymbol)
                val limitStr = MoneyFormat.format(after.budget.limitMinor, currencySymbol)
                val (title, body) = if (after.warningLevel == BudgetWarningLevel.EXCEEDED) {
                    "${after.label} exceeded" to
                        "You've spent $spentStr, which is over your $limitStr monthly limit."
                } else {
                    "${after.label} approaching limit" to
                        "You've used ${(after.progress * 100).toInt()}% ($spentStr of $limitStr) for this month."
                }
                alerts.add(
                    BudgetAlertNotification(
                        budgetId = after.budget.id,
                        label = after.label,
                        warningLevel = after.warningLevel,
                        spentMinor = after.spentMinor,
                        limitMinor = after.budget.limitMinor,
                        title = title,
                        body = body
                    )
                )
            }
        }
        return alerts
    }

    /**
     * Single source of truth for lifetime cashflow across all transactions, lending, borrowing, and repayments.
     *
     * Available Cash Balance =
     *   (Lifetime Income + Money Borrowed + Repayments Received on Lent Money)
     *   - (Lifetime Expenses + Money Lent + Repayments Paid on Borrowed Money)
     *
     * Borrowed money is never counted as earned income, and lent money is never counted as an expense.
     */
    fun computeLifetimeCashflow(
        snapshot: FinanceSnapshot,
        todayEpochDay: Long
    ): LifetimeCashflow {
        var lifetimeIncome = 0L
        var lifetimeExpense = 0L
        for (tx in snapshot.transactions) {
            when (tx.type) {
                TransactionType.INCOME -> lifetimeIncome += tx.amountMinor
                TransactionType.EXPENSE -> lifetimeExpense += tx.amountMinor
            }
        }

        val debtStates = computeAllDebtStates(snapshot, todayEpochDay)
        val lentStates = debtStates.filter { it.record.direction == DebtDirection.LENT }
        val borrowedStates = debtStates.filter { it.record.direction == DebtDirection.BORROWED }

        val totalLentPrincipal = lentStates.sumOf { it.record.principalMinor }
        val totalLentRepaid = lentStates.sumOf { it.paidMinor }
        val totalBorrowedPrincipal = borrowedStates.sumOf { it.record.principalMinor }
        val totalBorrowedRepaid = borrowedStates.sumOf { it.paidMinor }

        val outstandingReceivables = lentStates.sumOf { it.remainingMinor }
        val outstandingPayables = borrowedStates.sumOf { it.remainingMinor }

        val cashInflows = lifetimeIncome + totalBorrowedPrincipal + totalLentRepaid
        val cashOutflows = lifetimeExpense + totalLentPrincipal + totalBorrowedRepaid
        val availableCash = cashInflows - cashOutflows
        val netBalance = availableCash - outstandingPayables + outstandingReceivables

        return LifetimeCashflow(
            lifetimeIncomeMinor = lifetimeIncome,
            lifetimeExpenseMinor = lifetimeExpense,
            totalLentPrincipalMinor = totalLentPrincipal,
            totalLentRepaidMinor = totalLentRepaid,
            totalBorrowedPrincipalMinor = totalBorrowedPrincipal,
            totalBorrowedRepaidMinor = totalBorrowedRepaid,
            outstandingReceivablesMinor = outstandingReceivables,
            outstandingPayablesMinor = outstandingPayables,
            availableCashBalanceMinor = availableCash,
            netBalanceMinor = netBalance
        )
    }

    /**
     * Computes income, expense, and net totals for any list of transactions (e.g. filtered Ledger or a calendar day).
     */
    fun computeTransactionTotals(transactions: List<Transaction>): TransactionTotals {
        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> income += tx.amountMinor
                TransactionType.EXPENSE -> expense += tx.amountMinor
            }
        }
        return TransactionTotals(
            incomeMinor = income,
            expenseMinor = expense,
            netMinor = income - expense
        )
    }

    /**
     * Computes income, expense, and net totals strictly for the given calendar [month].
     */
    fun computeMonthTotals(
        transactions: List<Transaction>,
        month: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TransactionTotals {
        val monthTxs = transactions.filter {
            YearMonth.from(MoneyFormat.toLocalDate(it.timestampMillis, zoneId)) == month
        }
        return computeTransactionTotals(monthTxs)
    }

    fun computeDashboardSummary(
        snapshot: FinanceSnapshot,
        todayEpochDay: Long,
        selectedMonth: YearMonth = YearMonth.from(LocalDate.ofEpochDay(todayEpochDay)),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DashboardSummary {
        val lifetime = computeLifetimeCashflow(snapshot, todayEpochDay)
        val monthTotals = computeMonthTotals(snapshot.transactions, selectedMonth, zoneId)
        val debtStates = computeAllDebtStates(snapshot, todayEpochDay)

        val savingsRate = if (monthTotals.incomeMinor > 0L) {
            (((monthTotals.incomeMinor - monthTotals.expenseMinor).toDouble() / monthTotals.incomeMinor.toDouble()) * 100.0)
                .toInt()
                .coerceIn(-999, 100)
        } else {
            0
        }

        val upcoming = debtStates
            .filter { it.status != DebtStatus.SETTLED && it.record.dueDateEpochDay != null }
            .sortedBy { it.record.dueDateEpochDay }
            .take(5)

        val overdueCount = debtStates.count { it.status == DebtStatus.OVERDUE }
        val budgetAlerts = computeBudgetStatuses(snapshot.transactions, snapshot.budgets, selectedMonth, zoneId)
            .filter { it.warningLevel != BudgetWarningLevel.OK }

        return DashboardSummary(
            month = selectedMonth,
            lifetime = lifetime,
            availableCashMinor = lifetime.availableCashBalanceMinor,
            netBalanceMinor = lifetime.netBalanceMinor,
            totalBalanceMinor = lifetime.availableCashBalanceMinor,
            monthlyIncomeMinor = monthTotals.incomeMinor,
            monthlyExpenseMinor = monthTotals.expenseMinor,
            monthlyNetMinor = monthTotals.netMinor,
            savingsRatePercent = savingsRate,
            totalLentMinor = lifetime.totalLentPrincipalMinor,
            totalBorrowedMinor = lifetime.totalBorrowedPrincipalMinor,
            moneyYetToReceiveMinor = lifetime.outstandingReceivablesMinor,
            moneyYetToPayMinor = lifetime.outstandingPayablesMinor,
            upcomingDeadlines = upcoming,
            overdueCount = overdueCount,
            budgetAlerts = budgetAlerts
        )
    }

    fun filterAndSortTransactions(
        transactions: List<Transaction>,
        filter: TransactionFilter,
        todayEpochDay: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<Transaction> {
        val today = LocalDate.ofEpochDay(todayEpochDay)
        val query = filter.query.trim().lowercase()

        val filtered = transactions.filter { tx ->
            if (filter.type != null && tx.type != filter.type) return@filter false
            if (filter.categoryKey != null && tx.categoryKey != filter.categoryKey) return@filter false
            if (filter.paymentMethodKey != null && tx.paymentMethodKey != filter.paymentMethodKey) return@filter false
            if (filter.minAmountMinor != null && tx.amountMinor < filter.minAmountMinor) return@filter false
            if (filter.maxAmountMinor != null && tx.amountMinor > filter.maxAmountMinor) return@filter false

            val txDate = MoneyFormat.toLocalDate(tx.timestampMillis, zoneId)
            val inRange = when (filter.dateRange) {
                DateRangePreset.ALL -> true
                DateRangePreset.TODAY -> txDate == today
                DateRangePreset.THIS_WEEK -> !txDate.isBefore(today.minusDays(6)) && !txDate.isAfter(today)
                DateRangePreset.THIS_MONTH -> txDate.year == today.year && txDate.monthValue == today.monthValue
                DateRangePreset.THIS_YEAR -> txDate.year == today.year
            }
            if (!inRange) return@filter false

            if (query.isNotEmpty()) {
                val cleanNumeric = query.replace(",", "")
                val wholeAmount = (tx.amountMinor / 100L).toString()
                val formattedAmount = MoneyFormat.format(tx.amountMinor, "").lowercase()
                val matches = tx.description.lowercase().contains(query) ||
                    tx.categoryLabel.lowercase().contains(query) ||
                    tx.paymentMethodLabel.lowercase().contains(query) ||
                    tx.type.label.lowercase().contains(query) ||
                    wholeAmount.contains(cleanNumeric) ||
                    formattedAmount.contains(query)
                if (!matches) return@filter false
            }
            true
        }

        return when (filter.sortOrder) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.timestampMillis }
            SortOrder.OLDEST -> filtered.sortedBy { it.timestampMillis }
            SortOrder.HIGHEST -> filtered.sortedByDescending { it.amountMinor }
            SortOrder.LOWEST -> filtered.sortedBy { it.amountMinor }
        }
    }

    fun computeMonthlyReport(
        snapshot: FinanceSnapshot,
        month: YearMonth,
        todayEpochDay: Long,
        currencySymbol: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FinancialReport {
        val monthTxs = snapshot.transactions.filter {
            YearMonth.from(MoneyFormat.toLocalDate(it.timestampMillis, zoneId)) == month
        }.sortedByDescending { it.timestampMillis }

        val prevMonth = month.minusMonths(1)
        val prevTxs = snapshot.transactions.filter {
            YearMonth.from(MoneyFormat.toLocalDate(it.timestampMillis, zoneId)) == prevMonth
        }
        val prevIncome = prevTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
        val prevExpense = prevTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }

        val daysInMonth = month.lengthOfMonth()
        val weekRanges = listOf(1..7, 8..14, 15..21, 22..daysInMonth)
        val chartPoints = weekRanges.mapIndexed { idx, range ->
            val bucket = monthTxs.filter {
                MoneyFormat.toLocalDate(it.timestampMillis, zoneId).dayOfMonth in range
            }
            PeriodBarPoint(
                label = "W${idx + 1}",
                incomeMinor = bucket.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
                expenseMinor = bucket.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
            )
        }

        // Daily spending trend across the calendar month
        val byDay = monthTxs.groupBy { MoneyFormat.toLocalDate(it.timestampMillis, zoneId).dayOfMonth }
        val dailyTrend = (1..daysInMonth).map { day ->
            val dayList = byDay[day].orEmpty()
            DailySpendPoint(
                dayOfMonth = day,
                expenseMinor = dayList.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor },
                incomeMinor = dayList.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
            )
        }

        val today = LocalDate.ofEpochDay(todayEpochDay)
        val elapsedDays = when {
            YearMonth.from(today) == month -> today.dayOfMonth.coerceAtLeast(1)
            else -> daysInMonth
        }
        val monthExpense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
        val monthIncome = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
        val avgDaily = monthExpense / elapsedDays.toLong()

        // 6-month historical comparison
        val monthShortLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val sixMonthHistory = (5 downTo 0).map { offset ->
            val ym = month.minusMonths(offset.toLong())
            val bucket = snapshot.transactions.filter {
                YearMonth.from(MoneyFormat.toLocalDate(it.timestampMillis, zoneId)) == ym
            }
            PeriodBarPoint(
                label = monthShortLabels[ym.monthValue - 1],
                incomeMinor = bucket.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
                expenseMinor = bucket.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
            )
        }

        val expenseDeltaPct = if (prevExpense > 0L) {
            (((monthExpense - prevExpense).toDouble() / prevExpense.toDouble()) * 100.0).toInt()
        } else null

        val comparison = MonthComparison(
            previousLabel = MoneyFormat.formatMonthYear(prevMonth),
            prevIncomeMinor = prevIncome,
            prevExpenseMinor = prevExpense,
            incomeDeltaMinor = monthIncome - prevIncome,
            expenseDeltaMinor = monthExpense - prevExpense,
            expenseDeltaPercent = expenseDeltaPct,
            sixMonthHistory = sixMonthHistory
        )

        return buildReport(
            periodLabel = MoneyFormat.formatMonthYear(month),
            periodTxs = monthTxs,
            prevPeriodExpenseMinor = prevExpense,
            chartPoints = chartPoints,
            dailyTrend = dailyTrend,
            averageDailySpendMinor = avgDaily,
            monthComparison = comparison,
            snapshot = snapshot,
            todayEpochDay = todayEpochDay,
            currencySymbol = currencySymbol
        )
    }

    fun computeYearlyReport(
        snapshot: FinanceSnapshot,
        year: Int,
        todayEpochDay: Long,
        currencySymbol: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FinancialReport {
        val yearTxs = snapshot.transactions.filter {
            MoneyFormat.toLocalDate(it.timestampMillis, zoneId).year == year
        }.sortedByDescending { it.timestampMillis }

        val prevExpense = snapshot.transactions
            .filter {
                it.type == TransactionType.EXPENSE &&
                    MoneyFormat.toLocalDate(it.timestampMillis, zoneId).year == year - 1
            }
            .sumOf { it.amountMinor }

        val monthLabels = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
        val chartPoints = (1..12).map { m ->
            val bucket = yearTxs.filter {
                MoneyFormat.toLocalDate(it.timestampMillis, zoneId).monthValue == m
            }
            PeriodBarPoint(
                label = monthLabels[m - 1],
                incomeMinor = bucket.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
                expenseMinor = bucket.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
            )
        }

        val totalExpense = yearTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }

        return buildReport(
            periodLabel = year.toString(),
            periodTxs = yearTxs,
            prevPeriodExpenseMinor = prevExpense,
            chartPoints = chartPoints,
            dailyTrend = emptyList(),
            averageDailySpendMinor = totalExpense / 365L,
            monthComparison = null,
            snapshot = snapshot,
            todayEpochDay = todayEpochDay,
            currencySymbol = currencySymbol
        )
    }

    private fun buildReport(
        periodLabel: String,
        periodTxs: List<Transaction>,
        prevPeriodExpenseMinor: Long,
        chartPoints: List<PeriodBarPoint>,
        dailyTrend: List<DailySpendPoint>,
        averageDailySpendMinor: Long,
        monthComparison: MonthComparison?,
        snapshot: FinanceSnapshot,
        todayEpochDay: Long,
        currencySymbol: String
    ): FinancialReport {
        val income = periodTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
        val expense = periodTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
        val net = income - expense
        val savingsRate = if (income > 0L) {
            (((income - expense).toDouble() / income.toDouble()) * 100.0).toInt().coerceIn(-999, 100)
        } else {
            0
        }

        val expenseTxs = periodTxs.filter { it.type == TransactionType.EXPENSE }
        val categoryBreakdown = expenseTxs
            .groupBy { it.categoryKey }
            .map { (key, list) ->
                val sum = list.sumOf { it.amountMinor }
                val share = if (expense > 0L) (sum.toFloat() / expense.toFloat()) * 100f else 0f
                CategoryBreakdown(
                    categoryKey = key,
                    label = ExpenseCategory.fromKey(key).label,
                    amountMinor = sum,
                    sharePercent = share,
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.amountMinor }

        val methodStats = periodTxs
            .groupBy { it.paymentMethodKey }
            .map { (key, list) ->
                val spent = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
                val received = list.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
                PaymentMethodStat(
                    methodKey = key,
                    label = PaymentMethodRegistry.labelOf(key),
                    builtInMethod = PaymentMethod.findBuiltIn(key),
                    spentMinor = spent,
                    receivedMinor = received,
                    netMinor = received - spent,
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.spentMinor + it.receivedMinor }

        val debtStates = computeAllDebtStates(snapshot, todayEpochDay)
        val lent = debtStates.filter { it.record.direction == DebtDirection.LENT }
        val borrowed = debtStates.filter { it.record.direction == DebtDirection.BORROWED }
        val totalLent = lent.sumOf { it.record.principalMinor }
        val lentRepaid = lent.sumOf { min(it.paidMinor, it.record.principalMinor) }
        val lentPending = lent.sumOf { it.remainingMinor }
        val totalBorrowed = borrowed.sumOf { it.record.principalMinor }
        val borrowedRepaid = borrowed.sumOf { min(it.paidMinor, it.record.principalMinor) }
        val borrowedPending = borrowed.sumOf { it.remainingMinor }

        val insights = buildList {
            val topCat = categoryBreakdown.firstOrNull()
            if (topCat != null) {
                add(
                    FinancialInsight(
                        title = "Top spending: ${topCat.label}",
                        detail = "${MoneyFormat.format(topCat.amountMinor, currencySymbol)} (${topCat.sharePercent.toInt()}% of spending across ${topCat.transactionCount} entries).",
                        isWarning = topCat.sharePercent >= 45f
                    )
                )
            }
            if (prevPeriodExpenseMinor > 0L && expense > 0L) {
                val deltaPct = (((expense - prevPeriodExpenseMinor).toDouble() / prevPeriodExpenseMinor.toDouble()) * 100.0).toInt()
                if (deltaPct >= 10) {
                    add(
                        FinancialInsight(
                            title = "Spending up $deltaPct%",
                            detail = "You spent ${MoneyFormat.format(expense - prevPeriodExpenseMinor, currencySymbol)} more than the previous period.",
                            isWarning = true
                        )
                    )
                } else if (deltaPct <= -10) {
                    add(
                        FinancialInsight(
                            title = "Spending down ${-deltaPct}%",
                            detail = "Nice control. You trimmed ${MoneyFormat.format(prevPeriodExpenseMinor - expense, currencySymbol)} compared to the previous period.",
                            isWarning = false
                        )
                    )
                }
            }
            if (income > 0L) {
                if (savingsRate >= 20) {
                    add(
                        FinancialInsight(
                            title = "Healthy savings rate ($savingsRate%)",
                            detail = "You kept ${MoneyFormat.format(net, currencySymbol)} after expenses in $periodLabel.",
                            isWarning = false
                        )
                    )
                } else if (net < 0L) {
                    add(
                        FinancialInsight(
                            title = "Expenses exceeded income",
                            detail = "Outflows beat income by ${MoneyFormat.format(-net, currencySymbol)} in $periodLabel.",
                            isWarning = true
                        )
                    )
                }
            }
            val overdueCount = debtStates.count { it.status == DebtStatus.OVERDUE }
            if (overdueCount > 0) {
                add(
                    FinancialInsight(
                        title = "$overdueCount overdue repayment${if (overdueCount == 1) "" else "s"}",
                        detail = "Check the Lending tab to follow up or record partial repayments.",
                        isWarning = true
                    )
                )
            }
        }

        return FinancialReport(
            periodLabel = periodLabel,
            totalIncomeMinor = income,
            totalExpenseMinor = expense,
            netMinor = net,
            savingsRatePercent = savingsRate,
            categoryBreakdown = categoryBreakdown,
            paymentMethodStats = methodStats,
            chartPoints = chartPoints,
            dailyTrend = dailyTrend,
            averageDailySpendMinor = averageDailySpendMinor,
            monthComparison = monthComparison,
            periodTransactions = periodTxs,
            totalLentMinor = totalLent,
            lentRepaidMinor = lentRepaid,
            lentPendingMinor = lentPending,
            totalBorrowedMinor = totalBorrowed,
            borrowedRepaidMinor = borrowedRepaid,
            borrowedPendingMinor = borrowedPending,
            insights = insights
        )
    }
}
