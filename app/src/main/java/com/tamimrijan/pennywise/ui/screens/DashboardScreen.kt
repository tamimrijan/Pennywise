package com.tamimrijan.pennywise.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.tamimrijan.pennywise.domain.BudgetWarningLevel
import com.tamimrijan.pennywise.domain.DebtComputedState
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtStatus
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionType
import com.tamimrijan.pennywise.ui.PennywiseUiState
import com.tamimrijan.pennywise.ui.components.EmptyState
import com.tamimrijan.pennywise.ui.components.ExpressiveActionIcon
import com.tamimrijan.pennywise.ui.components.ExpressiveIconMotion
import com.tamimrijan.pennywise.ui.components.FloatingNavSpace
import com.tamimrijan.pennywise.ui.components.IconShape
import com.tamimrijan.pennywise.ui.components.ListRow
import com.tamimrijan.pennywise.ui.components.NoticeCard
import com.tamimrijan.pennywise.ui.components.PageTitle
import com.tamimrijan.pennywise.ui.components.PennywiseIcons
import com.tamimrijan.pennywise.ui.components.PennywiseLogo
import com.tamimrijan.pennywise.ui.components.Pill
import com.tamimrijan.pennywise.ui.components.ScreenPadding
import com.tamimrijan.pennywise.ui.components.SectionLabel
import com.tamimrijan.pennywise.ui.components.SegmentedGroup
import com.tamimrijan.pennywise.ui.components.StatTile
import com.tamimrijan.pennywise.ui.components.rememberAnimationsEnabled
import com.tamimrijan.pennywise.ui.theme.LocalStatusColors
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun DashboardScreen(
    state: PennywiseUiState,
    onShiftMonth: (Int) -> Unit = {},
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onLendMoney: () -> Unit,
    onBorrowMoney: () -> Unit,
    onViewTransactions: () -> Unit,
    onOpenLending: () -> Unit,
    onOpenPerson: (Long) -> Unit,
    onOpenReports: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCalendar: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onRecordRepayment: (DebtComputedState) -> Unit
) {
    val dash = state.dashboard
    val cur = state.settings.currencySymbol
    val status = LocalStatusColors.current
    val monthLabel = MoneyFormat.formatMonthYear(dash.month)
    val shortMonth = remember(dash.month) {
        dash.month.format(DateTimeFormatter.ofPattern("MMM", Locale.US))
    }
    val isHealthy = dash.totalBalanceMinor >= 0L && dash.overdueCount == 0
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 36
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddExpense,
                expanded = fabExpanded,
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Add Expense") },
                text = { Text("Add Expense", style = MaterialTheme.typography.titleSmall) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 78.dp)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = ScreenPadding,
                end = ScreenPadding,
                top = 8.dp,
                bottom = FloatingNavSpace + 76.dp
            )
        ) {
            item {
                PageTitle(
                    title = "Pennywise",
                    action = {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { onShiftMonth(-1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous month",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = monthLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { onShiftMonth(1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = "Next month",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }

            // Hero Available Cash & Net Balance Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Available cash",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                                Spacer(Modifier.height(4.dp))
                                val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                                AnimatedContent(
                                    targetState = MoneyFormat.format(dash.availableCashMinor, cur),
                                    transitionSpec = {
                                        fadeIn(fastEffects) togetherWith fadeOut(fastEffects)
                                    },
                                    label = "heroAvailableCash"
                                ) { displayCash ->
                                    Text(
                                        text = displayCash,
                                        style = MaterialTheme.typography.displayMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            PennywiseLogo(
                                size = 68.dp,
                                animateFlower = true,
                                interactive = true
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // Dedicated Net Balance strip (Available Cash - Payables + Receivables)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Net balance",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = MoneyFormat.format(dash.netBalanceMinor, cur),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                    color = if (dash.netBalanceMinor >= 0L) status.positive else status.negative,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = status.positive,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "$shortMonth income",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = MoneyFormat.format(dash.monthlyIncomeMinor, cur),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = status.positive,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = status.negative,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "$shortMonth expenses",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = MoneyFormat.format(dash.monthlyExpenseMinor, cur),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = status.negative,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

        // Quick Actions Strip
        item {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionChip("Expense", Icons.Rounded.Add, ExpressiveIconMotion.LIFT, onAddExpense)
                QuickActionChip("Income", Icons.Rounded.ArrowDownward, ExpressiveIconMotion.DROP, onAddIncome)
                QuickActionChip("Lend", Icons.Rounded.Handshake, ExpressiveIconMotion.PULSE, onLendMoney)
                QuickActionChip("Borrow", Icons.Rounded.ArrowUpward, ExpressiveIconMotion.LIFT, onBorrowMoney)
                QuickActionChip("Report", Icons.Rounded.Assessment, ExpressiveIconMotion.PULSE, onOpenReports)
                QuickActionChip("Budget", Icons.Rounded.PieChart, ExpressiveIconMotion.PULSE, onOpenBudgets)
                QuickActionChip("Calendar", Icons.Rounded.CalendarMonth, ExpressiveIconMotion.PULSE, onOpenCalendar)
                QuickActionChip("History", Icons.AutoMirrored.Rounded.ListAlt, ExpressiveIconMotion.PULSE, onViewTransactions)
            }
        }

        // Lending & Borrowing Overview Grid
        item {
            SectionLabel(
                text = "Lending & borrowing",
                actionText = "Manage",
                onActionClick = onOpenLending
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "Receivables",
                    value = MoneyFormat.format(dash.moneyYetToReceiveMinor, cur),
                    sublabel = "Others owe you",
                    valueColor = status.positive,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLending
                )
                StatTile(
                    label = "Payables",
                    value = MoneyFormat.format(dash.moneyYetToPayMinor, cur),
                    sublabel = "You owe",
                    valueColor = if (dash.moneyYetToPayMinor > 0L) status.negative else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLending
                )
            }
        }

        // Budget Alerts (only shown when warning/exceeded)
        if (dash.budgetAlerts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(14.dp))
                val topAlert = dash.budgetAlerts.first()
                val exceeded = topAlert.warningLevel == BudgetWarningLevel.EXCEEDED
                NoticeCard(
                    title = if (exceeded) "${topAlert.label} exceeded" else "${topAlert.label} nearly full",
                    body = "${MoneyFormat.format(topAlert.spentMinor, cur)} spent of ${MoneyFormat.format(topAlert.budget.limitMinor, cur)} monthly limit.",
                    icon = Icons.Rounded.WarningAmber,
                    containerColor = if (exceeded) status.negativeContainer else status.warningContainer,
                    contentColor = if (exceeded) status.onNegativeContainer else status.onWarningContainer
                )
            }
        }

        // Upcoming Payment Deadlines (only show when there are deadlines)
        if (dash.upcomingDeadlines.isNotEmpty()) {
            item {
                SectionLabel(
                    text = "Upcoming deadlines",
                    actionText = "All",
                    onActionClick = onOpenLending
                )
                SegmentedGroup {
                    dash.upcomingDeadlines.forEachIndexed { idx, debt ->
                        val dueBadge = when {
                            debt.status == DebtStatus.OVERDUE -> {
                                val overdue = -(debt.daysUntilDue ?: 0L)
                                "${overdue}d overdue"
                            }
                            debt.daysUntilDue == 0L -> "Due today"
                            debt.daysUntilDue == 1L -> "Tomorrow"
                            else -> "In ${debt.daysUntilDue}d"
                        }
                        val badgeBg = when {
                            debt.status == DebtStatus.OVERDUE -> status.negativeContainer
                            (debt.daysUntilDue ?: 99L) <= 3L -> status.warningContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        }
                        val badgeFg = when {
                            debt.status == DebtStatus.OVERDUE -> status.onNegativeContainer
                            (debt.daysUntilDue ?: 99L) <= 3L -> status.onWarningContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                        val directionNote = if (debt.record.direction == DebtDirection.LENT) {
                            "Owes you • Due ${debt.record.dueDateEpochDay?.let(MoneyFormat::formatMonthDay) ?: ""}"
                        } else {
                            "You owe • Due ${debt.record.dueDateEpochDay?.let(MoneyFormat::formatMonthDay) ?: ""}"
                        }

                        ListRow(
                            title = debt.personName,
                            subtitle = directionNote,
                            index = idx,
                            count = dash.upcomingDeadlines.size,
                            leading = {
                                IconShape(
                                    polygon = PennywiseIcons.personPolygon(debt.record.personId),
                                    containerColor = if (debt.record.direction == DebtDirection.LENT) {
                                        status.positiveContainer
                                    } else {
                                        status.negativeContainer
                                    }
                                ) {
                                    Text(
                                        text = initialsOf(debt.personName),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (debt.record.direction == DebtDirection.LENT) {
                                            status.onPositiveContainer
                                        } else {
                                            status.onNegativeContainer
                                        }
                                    )
                                }
                            },
                            trailing = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = MoneyFormat.format(debt.remainingMinor, cur),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = if (debt.record.direction == DebtDirection.LENT) status.positive else status.negative
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Pill(text = dueBadge, containerColor = badgeBg, contentColor = badgeFg)
                                }
                            },
                            onClick = { onOpenPerson(debt.record.personId) }
                        )
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionLabel(
                text = "Recent",
                actionText = if (state.snapshot.transactions.isNotEmpty()) "All" else null,
                onActionClick = onViewTransactions
            )
            val recent = state.snapshot.transactions.take(5)
            if (recent.isEmpty()) {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                    title = "No transactions yet",
                    body = "",
                    polygon = MaterialShapes.Cookie6Sided,
                    action = {
                        FilledTonalButton(
                            onClick = onAddExpense,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add expense")
                        }
                    }
                )
            } else {
                SegmentedGroup {
                    recent.forEachIndexed { idx, tx ->
                        TransactionListRow(
                            tx = tx,
                            index = idx,
                            count = recent.size,
                            currencySymbol = cur,
                            onClick = { onEditTransaction(tx) }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    motion: ExpressiveIconMotion = ExpressiveIconMotion.PULSE,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val animationsEnabled = rememberAnimationsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.95f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "quickActionScale"
    )
    FilledTonalButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier.scale(scale),
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        ExpressiveActionIcon(
            imageVector = icon,
            contentDescription = null,
            pressed = pressed,
            motion = motion,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TransactionListRow(
    tx: Transaction,
    index: Int,
    count: Int,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val status = LocalStatusColors.current
    val isIncome = tx.type == TransactionType.INCOME
    val amountColor = if (isIncome) status.positive else status.negative
    val signedAmount = if (isIncome) tx.amountMinor else -tx.amountMinor
    val subtitle = buildString {
        append(tx.paymentMethodLabel)
        append(" • ")
        append(MoneyFormat.formatTimestampTime(tx.timestampMillis))
        if (tx.description.isNotBlank()) {
            append(" • ")
            append(tx.description)
        }
    }

    ListRow(
        title = tx.categoryLabel,
        subtitle = subtitle,
        index = index,
        count = count,
        leading = {
            IconShape(
                polygon = PennywiseIcons.categoryPolygon(tx.categoryKey),
                containerColor = if (isIncome) status.positiveContainer else MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Icon(
                    imageVector = PennywiseIcons.categoryIcon(tx.type, tx.categoryKey),
                    contentDescription = null,
                    tint = if (isIncome) status.onPositiveContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailing = {
            Text(
                text = MoneyFormat.format(signedAmount, currencySymbol, showSign = true),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = amountColor
            )
        },
        onClick = onClick
    )
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}
