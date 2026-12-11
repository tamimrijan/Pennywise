package com.tamimrijan.pennywise.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.domain.Budget
import com.tamimrijan.pennywise.domain.BudgetWarningLevel
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtStatus
import com.tamimrijan.pennywise.domain.FinanceEngine
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.RecurringEngine
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionType
import com.tamimrijan.pennywise.ui.PennywiseUiState
import com.tamimrijan.pennywise.ui.components.CategoryDonutChart
import com.tamimrijan.pennywise.ui.components.DailySpendingTrendChart
import com.tamimrijan.pennywise.ui.components.EmptyState
import com.tamimrijan.pennywise.ui.components.FloatingNavSpace
import com.tamimrijan.pennywise.ui.components.IconShape
import com.tamimrijan.pennywise.ui.components.IncomeExpenseBarChart
import com.tamimrijan.pennywise.ui.components.ListRow
import com.tamimrijan.pennywise.ui.components.MonthComparisonCard
import com.tamimrijan.pennywise.ui.components.NoticeCard
import com.tamimrijan.pennywise.ui.components.PageTitle
import com.tamimrijan.pennywise.ui.components.PennywiseIcons
import com.tamimrijan.pennywise.ui.components.Pill
import com.tamimrijan.pennywise.ui.components.PillTabs
import com.tamimrijan.pennywise.ui.components.ScreenPadding
import com.tamimrijan.pennywise.ui.components.SectionLabel
import com.tamimrijan.pennywise.ui.components.SegmentedGroup
import com.tamimrijan.pennywise.ui.components.StatTile
import com.tamimrijan.pennywise.ui.theme.LocalStatusColors
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ReportsScreen(
    state: PennywiseUiState,
    initialSubTab: Int = 0,
    onToggleYearly: (Boolean) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onAddBudget: () -> Unit,
    onEditBudget: (Budget) -> Unit,
    onAddTransactionOnDate: (Long) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onOpenPerson: (Long) -> Unit
) {
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0=Reports, 1=Calendar, 2=Budgets
    val cur = state.settings.currencySymbol
    val status = LocalStatusColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 8.dp,
            bottom = FloatingNavSpace
        )
    ) {
        item {
            PageTitle(
                title = when (subTab) {
                    1 -> "Calendar"
                    2 -> "Budgets"
                    else -> "Reports"
                },
                subtitle = when (subTab) {
                    1 -> "Repayments, bills & daily activity"
                    2 -> "Monthly spending limits"
                    else -> state.report.periodLabel
                },
                action = if (subTab == 2) {
                    {
                        Button(
                            onClick = onAddBudget,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Budget")
                        }
                    }
                } else null
            )
            PillTabs(
                tabs = listOf("Reports", "Calendar", "Budgets"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
            Spacer(Modifier.height(14.dp))
        }

        when (subTab) {
            0 -> {
                // Period switcher with fluid spring-sliding Monthly / Yearly PillTabs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PillTabs(
                            tabs = listOf("Monthly", "Yearly"),
                            selectedIndex = if (state.reportYearly) 1 else 0,
                            onSelect = { onToggleYearly(it == 1) },
                            compact = true,
                            modifier = Modifier.width(156.dp)
                        )

                        Spacer(Modifier.weight(1f))

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { onShiftPeriod(-1) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous period",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = state.report.periodLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { onShiftPeriod(1) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = "Next period",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // Income / Expense / Net summary
                item {
                    val rep = state.report
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Income",
                            value = MoneyFormat.format(rep.totalIncomeMinor, cur),
                            valueColor = status.positive,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Expenses",
                            value = MoneyFormat.format(rep.totalExpenseMinor, cur),
                            valueColor = status.negative,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    StatTile(
                        label = "Net cashflow",
                        value = MoneyFormat.format(rep.netMinor, cur, showSign = true),
                        sublabel = if (rep.totalIncomeMinor > 0L) "${rep.savingsRatePercent}% savings rate" else "No income recorded in period",
                        valueColor = if (rep.netMinor >= 0L) status.positive else status.negative,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // Interactive Bar Chart
                item {
                    IncomeExpenseBarChart(
                        points = state.report.chartPoints,
                        currencySymbol = cur
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // Daily Spending Trend (Monthly view)
                if (!state.reportYearly && state.report.dailyTrend.isNotEmpty()) {
                    item {
                        DailySpendingTrendChart(
                            points = state.report.dailyTrend,
                            averageDailyMinor = state.report.averageDailySpendMinor,
                            currencySymbol = cur
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // Month-to-Month Comparison (Monthly view)
                if (!state.reportYearly && state.report.monthComparison != null) {
                    item {
                        SectionLabel("Month-to-month comparison")
                        MonthComparisonCard(
                            comparison = state.report.monthComparison,
                            currencySymbol = cur
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }

                // Category Donut & Breakdown
                item {
                    SectionLabel("Spending by category")
                    CategoryDonutChart(
                        breakdown = state.report.categoryBreakdown,
                        totalExpenseMinor = state.report.totalExpenseMinor,
                        currencySymbol = cur
                    )
                    if (state.report.categoryBreakdown.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        SegmentedGroup {
                            state.report.categoryBreakdown.forEachIndexed { idx, cat ->
                                ListRow(
                                    title = cat.label,
                                    subtitle = "${cat.transactionCount} transaction${if (cat.transactionCount == 1) "" else "s"} • ${cat.sharePercent.toInt()}%",
                                    index = idx,
                                    count = state.report.categoryBreakdown.size,
                                    leading = {
                                        IconShape(
                                            polygon = PennywiseIcons.categoryPolygon(cat.categoryKey),
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Icon(
                                                imageVector = PennywiseIcons.categoryIcon(TransactionType.EXPENSE, cat.categoryKey),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    },
                                    trailing = {
                                        Text(
                                            text = MoneyFormat.format(cat.amountMinor, cur),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Payment Method Statistics
                item {
                    SectionLabel("Payment methods")
                    val methods = state.report.paymentMethodStats
                    if (methods.isEmpty()) {
                        Text(
                            text = "No payment method activity in ${state.report.periodLabel}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    } else {
                        SegmentedGroup {
                            methods.forEachIndexed { idx, stat ->
                                ListRow(
                                    title = stat.label,
                                    subtitle = "In ${MoneyFormat.format(stat.receivedMinor, cur)} • Out ${MoneyFormat.format(stat.spentMinor, cur)}",
                                    index = idx,
                                    count = methods.size,
                                    leading = {
                                        IconShape(
                                            polygon = MaterialShapes.Cookie6Sided,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Icon(
                                                imageVector = PennywiseIcons.paymentMethodIcon(stat.builtInMethod),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    },
                                    trailing = {
                                        Text(
                                            text = MoneyFormat.format(stat.netMinor, cur, showSign = true),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            color = if (stat.netMinor >= 0L) status.positive else status.negative
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Lending & Borrowing Summary
                item {
                    val rep = state.report
                    SectionLabel("Lending & borrowing summary")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Lent pending",
                            value = MoneyFormat.format(rep.lentPendingMinor, cur),
                            sublabel = "Repaid ${MoneyFormat.formatCompact(rep.lentRepaidMinor, cur)} / ${MoneyFormat.formatCompact(rep.totalLentMinor, cur)}",
                            valueColor = status.positive,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Borrowed pending",
                            value = MoneyFormat.format(rep.borrowedPendingMinor, cur),
                            sublabel = "Repaid ${MoneyFormat.formatCompact(rep.borrowedRepaidMinor, cur)} / ${MoneyFormat.formatCompact(rep.totalBorrowedMinor, cur)}",
                            valueColor = if (rep.borrowedPendingMinor > 0L) status.negative else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Financial Insights
                if (state.report.insights.isNotEmpty()) {
                    item {
                        SectionLabel("Financial insights")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.report.insights.forEach { insight ->
                                NoticeCard(
                                    title = insight.title,
                                    body = insight.detail,
                                    icon = if (insight.isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.Lightbulb,
                                    containerColor = if (insight.isWarning) status.warningContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = if (insight.isWarning) status.onWarningContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Individual transactions in this period
                if (state.report.periodTransactions.isNotEmpty()) {
                    item {
                        SectionLabel("Transactions in ${state.report.periodLabel} (${state.report.periodTransactions.size})")
                        SegmentedGroup {
                            state.report.periodTransactions.take(25).forEachIndexed { idx, tx ->
                                val showCount = minOf(state.report.periodTransactions.size, 25)
                                TransactionListRow(
                                    tx = tx,
                                    index = idx,
                                    count = showCount,
                                    currencySymbol = cur,
                                    onClick = { onEditTransaction(tx) }
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // Dedicated Calendar View
                item {
                    CalendarContent(
                        state = state,
                        onAddTransactionOnDate = onAddTransactionOnDate,
                        onEditTransaction = onEditTransaction,
                        onOpenPerson = onOpenPerson
                    )
                }
            }

            2 -> {
                // Budgets View
                item {
                    if (state.budgetStatuses.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.PieChart,
                            title = "No monthly budgets",
                            body = "",
                            polygon = MaterialShapes.Sunny,
                            action = {
                                FilledTonalButton(onClick = onAddBudget, shapes = ButtonDefaults.shapes()) {
                                    Text("Set budget")
                                }
                            }
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.budgetStatuses.forEach { bs ->
                                val barColor = when (bs.warningLevel) {
                                    BudgetWarningLevel.EXCEEDED -> status.negative
                                    BudgetWarningLevel.WARNING -> status.warning
                                    BudgetWarningLevel.OK -> status.positive
                                }
                                val pillColors = when (bs.warningLevel) {
                                    BudgetWarningLevel.EXCEEDED -> status.negativeContainer to status.onNegativeContainer
                                    BudgetWarningLevel.WARNING -> status.warningContainer to status.onWarningContainer
                                    BudgetWarningLevel.OK -> status.positiveContainer to status.onPositiveContainer
                                }
                                val pillLabel = when (bs.warningLevel) {
                                    BudgetWarningLevel.EXCEEDED -> "Exceeded"
                                    BudgetWarningLevel.WARNING -> "Near limit"
                                    BudgetWarningLevel.OK -> "On track"
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    onClick = { onEditBudget(bs.budget) }
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = bs.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Pill(
                                                text = pillLabel,
                                                containerColor = pillColors.first,
                                                contentColor = pillColors.second
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        LinearProgressIndicator(
                                            progress = { bs.progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(9.dp)
                                                .clip(CircleShape),
                                            color = barColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${MoneyFormat.format(bs.spentMinor, cur)} spent",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (bs.remainingMinor >= 0L) {
                                                    "${MoneyFormat.format(bs.remainingMinor, cur)} left of ${MoneyFormat.format(bs.budget.limitMinor, cur)}"
                                                } else {
                                                    "Over by ${MoneyFormat.format(-bs.remainingMinor, cur)}"
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                color = if (bs.remainingMinor < 0L) status.negative else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarContent(
    state: PennywiseUiState,
    onAddTransactionOnDate: (Long) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onOpenPerson: (Long) -> Unit
) {
    val cur = state.settings.currencySymbol
    val status = LocalStatusColors.current
    var currentMonth by remember { mutableStateOf(YearMonth.from(LocalDate.ofEpochDay(state.todayEpochDay))) }
    var selectedEpochDay by remember { mutableLongStateOf(state.todayEpochDay) }

    val allDebts = remember(state.snapshot, state.todayEpochDay) {
        FinanceEngine.computeAllDebtStates(state.snapshot, state.todayEpochDay)
            .filter { it.status != DebtStatus.SETTLED && it.record.dueDateEpochDay != null }
    }
    val debtsByDay = remember(allDebts) { allDebts.groupBy { it.record.dueDateEpochDay!! } }
    val recurringByDay = remember(state.snapshot.recurringRules, currentMonth) {
        RecurringEngine.projectRulesInMonth(state.snapshot.recurringRules, currentMonth.year, currentMonth.monthValue)
    }
    val txByDay = remember(state.snapshot.transactions) {
        state.snapshot.transactions.groupBy { MoneyFormat.toLocalDate(it.timestampMillis).toEpochDay() }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                }
                Text(
                    text = MoneyFormat.formatMonthYear(currentMonth),
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            val firstDay = currentMonth.atDay(1)
            val startOffset = firstDay.dayOfWeek.value % 7 // Sunday = 0
            val daysInMonth = currentMonth.lengthOfMonth()
            val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

            for (weekStart in 0 until totalCells step 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val dayNum = weekStart + col - startOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val epochDay = currentMonth.atDay(dayNum).toEpochDay()
                            val isSelected = epochDay == selectedEpochDay
                            val isToday = epochDay == state.todayEpochDay
                            val hasDebt = debtsByDay.containsKey(epochDay)
                            val hasRec = recurringByDay.containsKey(epochDay)
                            val dayList = txByDay[epochDay].orEmpty()
                            val hasIncome = dayList.any { it.type == TransactionType.INCOME }
                            val hasExpense = dayList.any { it.type == TransactionType.EXPENSE }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { selectedEpochDay = epochDay },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (hasDebt || hasRec || hasIncome || hasExpense) {
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (hasIncome) {
                                            Box(
                                                Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else status.positive)
                                            )
                                        }
                                        if (hasExpense) {
                                            Box(
                                                Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else status.negative)
                                            )
                                        }
                                        if (hasRec || hasDebt) {
                                            Box(
                                                Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else status.warning)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CalendarLegendDot("Income", status.positive)
                CalendarLegendDot("Expense", status.negative)
                CalendarLegendDot("Due / Recurring", status.warning)
            }
        }
    }

    val dayDebts = debtsByDay[selectedEpochDay].orEmpty()
    val dayRecurring = recurringByDay[selectedEpochDay].orEmpty()
    val dayTxs = txByDay[selectedEpochDay].orEmpty()
    val dayTotals = FinanceEngine.computeTransactionTotals(dayTxs)
    val dayIncome = dayTotals.incomeMinor
    val dayExpense = dayTotals.expenseMinor

    SectionLabel(
        text = MoneyFormat.formatRelativeDayHeader(selectedEpochDay, state.todayEpochDay),
        actionText = "+ Add",
        onActionClick = { onAddTransactionOnDate(selectedEpochDay) }
    )

    if (dayIncome > 0L || dayExpense > 0L) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTile(
                label = "Day income",
                value = MoneyFormat.format(dayIncome, cur),
                valueColor = status.positive,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "Day expenses",
                value = MoneyFormat.format(dayExpense, cur),
                valueColor = status.negative,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (dayDebts.isEmpty() && dayRecurring.isEmpty() && dayTxs.isEmpty()) {
        Text(
            text = "No scheduled repayments, recurring bills, or transactions on this date.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )
    } else {
        if (dayDebts.isNotEmpty()) {
            SegmentedGroup {
                dayDebts.forEachIndexed { idx, d ->
                    ListRow(
                        title = "${d.personName} (${if (d.record.direction == DebtDirection.LENT) "Repayment due" else "You owe"})",
                        subtitle = d.record.notes.ifBlank { d.record.paymentMethod.label },
                        index = idx,
                        count = dayDebts.size,
                        trailing = {
                            Text(
                                text = MoneyFormat.format(d.remainingMinor, cur),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (d.record.direction == DebtDirection.LENT) status.positive else status.negative
                            )
                        },
                        onClick = { onOpenPerson(d.record.personId) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (dayRecurring.isNotEmpty()) {
            SegmentedGroup {
                dayRecurring.forEachIndexed { idx, r ->
                    ListRow(
                        title = "${r.title} (${r.frequency.label})",
                        subtitle = "Scheduled recurring • ${r.paymentMethod.label}",
                        index = idx,
                        count = dayRecurring.size,
                        trailing = {
                            Text(
                                text = MoneyFormat.format(r.amountMinor, cur),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (r.type == TransactionType.INCOME) status.positive else status.negative
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (dayTxs.isNotEmpty()) {
            SegmentedGroup {
                dayTxs.forEachIndexed { idx, tx ->
                    TransactionListRow(
                        tx = tx,
                        index = idx,
                        count = dayTxs.size,
                        currencySymbol = cur,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
