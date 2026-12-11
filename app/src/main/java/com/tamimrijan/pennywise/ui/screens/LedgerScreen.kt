package com.tamimrijan.pennywise.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.domain.CustomPaymentMethod
import com.tamimrijan.pennywise.domain.DateRangePreset
import com.tamimrijan.pennywise.domain.ExpenseCategory
import com.tamimrijan.pennywise.domain.IncomeCategory
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.PaymentMethodRegistry
import com.tamimrijan.pennywise.domain.RecurringRule
import com.tamimrijan.pennywise.domain.SortOrder
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionFilter
import com.tamimrijan.pennywise.domain.TransactionType
import com.tamimrijan.pennywise.ui.PennywiseUiState
import com.tamimrijan.pennywise.ui.components.EmptyState
import com.tamimrijan.pennywise.ui.components.FloatingNavSpace
import com.tamimrijan.pennywise.ui.components.IconShape
import com.tamimrijan.pennywise.ui.components.ListRow
import com.tamimrijan.pennywise.ui.components.PageTitle
import com.tamimrijan.pennywise.ui.components.PennywiseIcons
import com.tamimrijan.pennywise.ui.components.Pill
import com.tamimrijan.pennywise.ui.components.PillTabs
import com.tamimrijan.pennywise.ui.components.ScreenPadding
import com.tamimrijan.pennywise.ui.components.SectionLabel
import com.tamimrijan.pennywise.ui.components.SegmentedGroup
import com.tamimrijan.pennywise.ui.components.StatTile
import com.tamimrijan.pennywise.ui.theme.LocalStatusColors

@Composable
fun LedgerScreen(
    state: PennywiseUiState,
    onUpdateFilter: ((TransactionFilter) -> TransactionFilter) -> Unit,
    onResetFilter: () -> Unit,
    onAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onAddRecurring: () -> Unit,
    onEditRecurring: (RecurringRule) -> Unit,
    onConfirmRecurringOccurrence: (Long) -> Unit = {},
    onSkipRecurringOccurrence: (Long) -> Unit = {},
    onToggleRecurringActive: (Long, Boolean) -> Unit = { _, _ -> }
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0=All, 1=Expenses, 2=Income, 3=Recurring
    var showFilterSheet by remember { mutableStateOf(false) }
    val cur = state.settings.currencySymbol
    val status = LocalStatusColors.current

    val activeFilterCount = remember(state.filter) {
        var c = 0
        if (state.filter.categoryKey != null) c++
        if (state.filter.paymentMethodKey != null) c++
        if (state.filter.dateRange != DateRangePreset.ALL) c++
        if (state.filter.sortOrder != SortOrder.NEWEST) c++
        if (state.filter.minAmountMinor != null || state.filter.maxAmountMinor != null) c++
        c
    }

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
                title = "Ledger",
                action = {
                    Button(
                        onClick = {
                            when (modeTab) {
                                2 -> onAddTransaction(TransactionType.INCOME)
                                3 -> onAddRecurring()
                                else -> onAddTransaction(TransactionType.EXPENSE)
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (modeTab == 3) "Rule" else "Add")
                    }
                }
            )
        }

        item {
            PillTabs(
                tabs = listOf("All", "Expenses", "Income", "Recurring"),
                selectedIndex = modeTab,
                onSelect = { idx ->
                    modeTab = idx
                    val nextType = when (idx) {
                        1 -> TransactionType.EXPENSE
                        2 -> TransactionType.INCOME
                        else -> null
                    }
                    onUpdateFilter { it.copy(type = nextType, categoryKey = null) }
                }
            )
            Spacer(Modifier.height(14.dp))
        }

        if (modeTab == 3) {
            item {
                val rules = state.snapshot.recurringRules
                val pendingConfirmations = state.pendingRecurringConfirmations
                if (rules.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Repeat,
                        title = "No recurring rules",
                        body = "",
                        polygon = MaterialShapes.Sunny,
                        action = {
                            FilledTonalButton(onClick = onAddRecurring, shapes = ButtonDefaults.shapes()) {
                                Text("Add rule")
                            }
                        }
                    )
                } else {
                    if (pendingConfirmations.isNotEmpty()) {
                        SectionLabel("Due to confirm (${pendingConfirmations.size})")
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            pendingConfirmations.forEach { rule ->
                                val isIncome = rule.type == TransactionType.INCOME
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    color = status.warningContainer
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = rule.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = status.onWarningContainer
                                                )
                                                Text(
                                                    text = "Due ${MoneyFormat.formatDate(rule.nextDueEpochDay)} • ${rule.paymentMethodLabel}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = status.onWarningContainer.copy(alpha = 0.85f)
                                                )
                                            }
                                            Text(
                                                text = MoneyFormat.format(
                                                    if (isIncome) rule.amountMinor else -rule.amountMinor,
                                                    cur,
                                                    showSign = true
                                                ),
                                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                color = status.onWarningContainer
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onConfirmRecurringOccurrence(rule.id) },
                                                shapes = ButtonDefaults.shapes()
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Record now")
                                            }
                                            OutlinedButton(
                                                onClick = { onSkipRecurringOccurrence(rule.id) },
                                                shapes = ButtonDefaults.shapes()
                                            ) {
                                                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Skip")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    SectionLabel("Upcoming scheduled (${rules.size})")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rules.forEach { rule ->
                            val isIncome = rule.type == TransactionType.INCOME
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                onClick = { onEditRecurring(rule) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconShape(
                                            polygon = PennywiseIcons.categoryPolygon(rule.categoryKey),
                                            containerColor = if (isIncome) status.positiveContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Icon(
                                                imageVector = PennywiseIcons.categoryIcon(rule.type, rule.categoryKey),
                                                contentDescription = null,
                                                tint = if (isIncome) status.onPositiveContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rule.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${rule.scheduleLabel} • ${rule.paymentMethodLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Next: ${MoneyFormat.formatDate(rule.nextDueEpochDay)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = MoneyFormat.format(
                                                    if (isIncome) rule.amountMinor else -rule.amountMinor,
                                                    cur,
                                                    showSign = true
                                                ),
                                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                color = if (isIncome) status.positive else status.negative
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Pill(
                                                    text = if (rule.autoRecord) "Auto" else "Ask",
                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Pill(
                                                    text = if (rule.active) "Active" else "Paused",
                                                    containerColor = if (rule.active) status.positiveContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    contentColor = if (rule.active) status.onPositiveContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { onToggleRecurringActive(rule.id, !rule.active) }) {
                                            Icon(
                                                imageVector = if (rule.active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (rule.active) "Pause" else "Resume")
                                        }
                                        if (rule.active) {
                                            TextButton(onClick = { onSkipRecurringOccurrence(rule.id) }) {
                                                Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Skip next")
                                            }
                                            TextButton(onClick = { onConfirmRecurringOccurrence(rule.id) }) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Record now")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Scheduled rules only update Available Cash once an occurrence is recorded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Compact Material 3 Expressive Search & Filter Bar
            item {
                ExpressiveSearchRow(
                    query = state.filter.query,
                    onQueryChange = { q -> onUpdateFilter { it.copy(query = q) } },
                    activeFilterCount = activeFilterCount,
                    onOpenFilters = { showFilterSheet = true }
                )
                if (activeFilterCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            onClick = {
                                onResetFilter()
                                modeTab = 0
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear filters",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Clear filters ($activeFilterCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Filtered totals strip (centralized via FinanceEngine)
            item {
                val rangeLabel = state.filter.dateRange.label
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "Income ($rangeLabel)",
                        value = MoneyFormat.format(state.filteredTotals.incomeMinor, cur),
                        valueColor = status.positive,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Expenses ($rangeLabel)",
                        value = MoneyFormat.format(state.filteredTotals.expenseMinor, cur),
                        valueColor = status.negative,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Grouped Transaction List
            if (state.filteredTransactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = if (activeFilterCount > 0 || state.filter.query.isNotBlank()) {
                            "No matching transactions"
                        } else {
                            "No transactions yet"
                        },
                        body = "",
                        polygon = MaterialShapes.Cookie6Sided,
                        action = if (activeFilterCount > 0 || state.filter.query.isNotBlank()) {
                            {
                                OutlinedButton(onClick = onResetFilter, shapes = ButtonDefaults.shapes()) {
                                    Text("Reset filters")
                                }
                            }
                        } else null
                    )
                }
            } else {
                val grouped = state.filteredTransactions.groupBy {
                    MoneyFormat.toLocalDate(it.timestampMillis).toEpochDay()
                }
                grouped.forEach { (epochDay, dayTxs) ->
                    item(key = "day_$epochDay") {
                        SectionLabel(MoneyFormat.formatRelativeDayHeader(epochDay, state.todayEpochDay))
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
        }
    }

    if (showFilterSheet) {
        TransactionFilterSheet(
            current = state.filter,
            currencySymbol = cur,
            customPaymentMethods = state.snapshot.customPaymentMethods,
            onDismiss = { showFilterSheet = false },
            onApply = { next ->
                modeTab = when (next.type) {
                    TransactionType.EXPENSE -> 1
                    TransactionType.INCOME -> 2
                    null -> 0
                }
                onUpdateFilter { next }
                showFilterSheet = false
            },
            onReset = {
                onResetFilter()
                modeTab = 0
                showFilterSheet = false
            }
        )
    }
}

@Composable
private fun ExpressiveSearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    activeFilterCount: Int,
    onOpenFilters: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    val containerBg by animateColorAsState(
        targetValue = if (focused) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "searchBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "searchBorder"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (focused) 1.5.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "searchBorderWidth"
    )
    val iconTint by animateColorAsState(
        targetValue = if (focused || query.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "searchIconTint"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = CircleShape,
            color = containerBg,
            border = if (borderWidth > 0.dp) BorderStroke(borderWidth, borderColor) else null
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search transactions",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused }
                    )
                }

                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                        scaleOut(MaterialTheme.motionScheme.fastSpatialSpec())
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { onQueryChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Matching compact pill filter button
        val filterBg by animateColorAsState(
            targetValue = if (activeFilterCount > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "filterBtnBg"
        )
        val filterFg by animateColorAsState(
            targetValue = if (activeFilterCount > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "filterBtnFg"
        )
        Surface(
            modifier = Modifier.height(50.dp),
            shape = CircleShape,
            color = filterBg,
            onClick = onOpenFilters
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Filter transactions",
                    tint = filterFg,
                    modifier = Modifier.size(20.dp)
                )
                if (activeFilterCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = activeFilterCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = filterFg
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionFilterSheet(
    current: TransactionFilter,
    currencySymbol: String,
    customPaymentMethods: List<CustomPaymentMethod>,
    onDismiss: () -> Unit,
    onApply: (TransactionFilter) -> Unit,
    onReset: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember(current) { mutableStateOf(current.type) }
    var dateRange by remember(current) { mutableStateOf(current.dateRange) }
    var sortOrder by remember(current) { mutableStateOf(current.sortOrder) }
    var paymentMethodKey by remember(current) { mutableStateOf(current.paymentMethodKey) }
    var categoryKey by remember(current) { mutableStateOf(current.categoryKey) }
    var minText by remember(current) { mutableStateOf(current.minAmountMinor?.let(::formatFilterMinor) ?: "") }
    var maxText by remember(current) { mutableStateOf(current.maxAmountMinor?.let(::formatFilterMinor) ?: "") }
    val allMethods = remember(customPaymentMethods) { PaymentMethodRegistry.allOptions(customPaymentMethods) }

    val draftMinMinor = MoneyFormat.parseToMinor(minText)
    val draftMaxMinor = MoneyFormat.parseToMinor(maxText)
    val draftActiveCount = remember(type, dateRange, sortOrder, paymentMethodKey, categoryKey, draftMinMinor, draftMaxMinor) {
        var count = 0
        if (type != null) count++
        if (dateRange != DateRangePreset.ALL) count++
        if (sortOrder != SortOrder.NEWEST) count++
        if (paymentMethodKey != null) count++
        if (categoryKey != null) count++
        if (draftMinMinor != null || draftMaxMinor != null) count++
        count
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filter & sort",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (draftActiveCount > 0) {
                    Pill(
                        text = "$draftActiveCount active",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close filters",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Scrollable Filter Sections
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Transaction Type
                FilterSection(label = "Type") {
                    PillTabs(
                        tabs = listOf("All", "Expense", "Income"),
                        selectedIndex = when (type) {
                            null -> 0
                            TransactionType.EXPENSE -> 1
                            TransactionType.INCOME -> 2
                        },
                        onSelect = { idx ->
                            val next = when (idx) {
                                1 -> TransactionType.EXPENSE
                                2 -> TransactionType.INCOME
                                else -> null
                            }
                            if (next != type) {
                                type = next
                                categoryKey = null
                            }
                        }
                    )
                }

                // Date Range (compact single-row horizontal selector)
                FilterSection(label = "Date range") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateRangePreset.entries.forEach { preset ->
                            FilterPill(
                                label = preset.label,
                                selected = dateRange == preset,
                                onClick = { dateRange = preset }
                            )
                        }
                    }
                }

                // Amount Range
                FilterSection(label = "Amount range") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = sanitizeDecimalInput(it) },
                            label = { Text("Min") },
                            prefix = { Text(currencySymbol) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = { maxText = sanitizeDecimalInput(it) },
                            label = { Text("Max") },
                            prefix = { Text(currencySymbol) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Sort Order (clean expressive segmented selector)
                FilterSection(label = "Sort by") {
                    PillTabs(
                        tabs = SortOrder.entries.map { it.label },
                        selectedIndex = SortOrder.entries.indexOf(sortOrder).coerceAtLeast(0),
                        onSelect = { idx -> sortOrder = SortOrder.entries[idx] }
                    )
                }

                // Payment Methods
                FilterSection(label = "Payment method") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = "All",
                            selected = paymentMethodKey == null,
                            onClick = { paymentMethodKey = null }
                        )
                        allMethods.forEach { (key, label) ->
                            FilterPill(
                                label = label,
                                selected = paymentMethodKey == key,
                                onClick = { paymentMethodKey = if (paymentMethodKey == key) null else key }
                            )
                        }
                    }
                }

                // Categories
                FilterSection(label = "Category") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = "All",
                            selected = categoryKey == null,
                            onClick = { categoryKey = null }
                        )
                        val categories = if (type == TransactionType.INCOME) {
                            IncomeCategory.entries.map { it.key to it.label }
                        } else {
                            ExpenseCategory.entries.map { it.key to it.label }
                        }
                        categories.forEach { (key, label) ->
                            FilterPill(
                                label = label,
                                selected = categoryKey == key,
                                onClick = { categoryKey = if (categoryKey == key) null else key }
                            )
                        }
                    }
                }
            }

            // Persistent Bottom Action Area (respects navigation insets, never overlaps content)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    enabled = draftActiveCount > 0 || current != TransactionFilter(query = current.query),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Reset")
                }
                Button(
                    onClick = {
                        onApply(
                            current.copy(
                                type = type,
                                dateRange = dateRange,
                                sortOrder = sortOrder,
                                paymentMethodKey = paymentMethodKey,
                                categoryKey = categoryKey,
                                minAmountMinor = draftMinMinor,
                                maxAmountMinor = draftMaxMinor
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(if (draftActiveCount > 0) "Apply ($draftActiveCount)" else "Apply filters")
                }
            }
        }
    }
}

@Composable
private fun FilterSection(
    label: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        content()
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "filterPillFg"
    )
    Surface(
        shape = CircleShape,
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (selected) 10.dp else 13.dp,
                end = 13.dp,
                top = 7.dp,
                bottom = 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    var dotSeen = false
    return buildString {
        for (c in raw) {
            if (c.isDigit()) {
                append(c)
            } else if (c == '.' && !dotSeen) {
                dotSeen = true
                append(c)
            }
        }
    }
}

private fun formatFilterMinor(minor: Long): String {
    val whole = minor / 100L
    val frac = kotlin.math.abs(minor % 100L)
    return if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
}
