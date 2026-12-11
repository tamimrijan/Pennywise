package com.tamimrijan.pennywise.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.domain.DebtComputedState
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtStatus
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.PersonSummary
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
fun LendingScreen(
    state: PennywiseUiState,
    onAddDebt: (DebtDirection) -> Unit,
    onOpenPerson: (Long) -> Unit
) {
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Lent, 2=Borrowed, 3=Settled
    val cur = state.settings.currencySymbol
    val status = LocalStatusColors.current

    val people = remember(state.personSummaries, filterTab) {
        when (filterTab) {
            1 -> state.personSummaries.filter { it.lentRemainingMinor > 0L }
            2 -> state.personSummaries.filter { it.borrowedRemainingMinor > 0L }
            3 -> state.personSummaries.filter { it.lentRemainingMinor == 0L && it.borrowedRemainingMinor == 0L }
            else -> state.personSummaries
        }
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
                title = "Lending",
                subtitle = "Money lent & borrowed",
                action = {
                    Button(
                        onClick = { onAddDebt(if (filterTab == 2) DebtDirection.BORROWED else DebtDirection.LENT) },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Record")
                    }
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "Owed to you",
                    value = MoneyFormat.format(state.dashboard.moneyYetToReceiveMinor, cur),
                    sublabel = if (state.dashboard.overdueCount > 0) "${state.dashboard.overdueCount} overdue" else "Active receivables",
                    valueColor = status.positive,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "You owe",
                    value = MoneyFormat.format(state.dashboard.moneyYetToPayMinor, cur),
                    sublabel = "Remaining payable",
                    valueColor = if (state.dashboard.moneyYetToPayMinor > 0L) status.negative else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            PillTabs(
                tabs = listOf("All", "Lent", "Borrowed", "Settled"),
                selectedIndex = filterTab,
                onSelect = { filterTab = it }
            )
            Spacer(Modifier.height(8.dp))
        }

        if (people.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Handshake,
                    title = "No records yet",
                    body = "",
                    polygon = MaterialShapes.Cookie9Sided,
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { onAddDebt(DebtDirection.LENT) }, shapes = ButtonDefaults.shapes()) {
                                Text("Lend")
                            }
                            OutlinedButton(onClick = { onAddDebt(DebtDirection.BORROWED) }, shapes = ButtonDefaults.shapes()) {
                                Text("Borrow")
                            }
                        }
                    }
                )
            }
        } else {
            item {
                SectionLabel("People (${people.size})")
                SegmentedGroup {
                    people.forEachIndexed { idx, summary ->
                        val isSettled = summary.lentRemainingMinor == 0L && summary.borrowedRemainingMinor == 0L
                        val netPositive = summary.netBalanceMinor >= 0L
                        val sub = buildString {
                            if (isSettled) {
                                append("All settled")
                            } else {
                                if (summary.lentRemainingMinor > 0L) {
                                    append("Owes you ${MoneyFormat.format(summary.lentRemainingMinor, cur)}")
                                }
                                if (summary.borrowedRemainingMinor > 0L) {
                                    if (isNotEmpty()) append(" • ")
                                    append("You owe ${MoneyFormat.format(summary.borrowedRemainingMinor, cur)}")
                                }
                                summary.nextDueEpochDay?.let {
                                    append(" • Due ${MoneyFormat.formatMonthDay(it)}")
                                }
                            }
                        }

                        ListRow(
                            title = summary.person.name,
                            subtitle = sub,
                            index = idx,
                            count = people.size,
                            leading = {
                                IconShape(
                                    polygon = PennywiseIcons.personPolygon(summary.person.id),
                                    containerColor = when {
                                        isSettled -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        netPositive -> status.positiveContainer
                                        else -> status.negativeContainer
                                    }
                                ) {
                                    Text(
                                        text = initialsOf(summary.person.name),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = when {
                                            isSettled -> MaterialTheme.colorScheme.onSurfaceVariant
                                            netPositive -> status.onPositiveContainer
                                            else -> status.onNegativeContainer
                                        }
                                    )
                                }
                            },
                            trailing = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isSettled) "Settled" else MoneyFormat.format(
                                            kotlin.math.abs(summary.netBalanceMinor),
                                            cur
                                        ),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = when {
                                            isSettled -> MaterialTheme.colorScheme.onSurfaceVariant
                                            netPositive -> status.positive
                                            else -> status.negative
                                        }
                                    )
                                    if (summary.overdueCount > 0) {
                                        Spacer(Modifier.height(4.dp))
                                        Pill(
                                            text = "Overdue",
                                            containerColor = status.negativeContainer,
                                            contentColor = status.onNegativeContainer
                                        )
                                    }
                                }
                            },
                            onClick = { onOpenPerson(summary.person.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersonDetailScreen(
    summary: PersonSummary,
    currencySymbol: String,
    onBack: () -> Unit,
    onEditPerson: (Person) -> Unit,
    onDeletePerson: (Long) -> Unit,
    onAddDebtForPerson: (DebtDirection) -> Unit,
    onEditDebt: (DebtComputedState) -> Unit,
    onRecordRepayment: (DebtComputedState) -> Unit,
    onDeleteDebt: (Long) -> Unit,
    onDeleteRepayment: (Long) -> Unit
) {
    val status = LocalStatusColors.current
    var confirmDeletePerson by remember { mutableStateOf(false) }
    var pendingDeleteDebt by remember { mutableStateOf<DebtComputedState?>(null) }

    val activeDebts = remember(summary.debts) {
        summary.debts
            .filter { it.status != DebtStatus.SETTLED }
            .sortedByDescending { it.record.dateEpochDay }
    }
    val settledDebts = remember(summary.debts) {
        summary.debts
            .filter { it.status == DebtStatus.SETTLED }
            .sortedByDescending { it.record.dateEpochDay }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 8.dp,
            bottom = 32.dp
        )
    ) {
        // Minimal Top Toolbar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = summary.person.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onEditPerson(summary.person) }) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit contact",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { confirmDeletePerson = true }) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete person",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Compact Profile & Outstanding Balance Hero Card
        item {
            val isReceivable = summary.netBalanceMinor > 0L
            val isPayable = summary.netBalanceMinor < 0L
            val absNet = kotlin.math.abs(summary.netBalanceMinor)
            val directionLabel = when {
                isReceivable -> "Owes you"
                isPayable -> "You owe"
                else -> "All settled"
            }
            val balanceColor = when {
                isReceivable -> status.positive
                isPayable -> status.negative
                else -> MaterialTheme.colorScheme.onSurface
            }
            val badgeContainer = when {
                isReceivable -> status.positiveContainer
                isPayable -> status.negativeContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val badgeContent = when {
                isReceivable -> status.onPositiveContainer
                isPayable -> status.onNegativeContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconShape(
                            polygon = PennywiseIcons.personPolygon(summary.person.id),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            size = 48.dp
                        ) {
                            Text(
                                text = initialsOf(summary.person.name),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (summary.person.phone.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Phone,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = summary.person.phone,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = summary.person.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (summary.person.notes.isNotBlank()) {
                                Text(
                                    text = summary.person.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Pill(
                            text = directionLabel,
                            containerColor = badgeContainer,
                            contentColor = badgeContent
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = "Outstanding balance",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = MoneyFormat.format(absNet, currencySymbol),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = balanceColor
                    )

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onAddDebtForPerson(DebtDirection.LENT) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Rounded.NorthEast, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lend")
                        }
                        OutlinedButton(
                            onClick = { onAddDebtForPerson(DebtDirection.BORROWED) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Icon(Icons.Rounded.SouthWest, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Borrow")
                        }
                    }
                }
            }
        }

        if (summary.debts.isEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                EmptyState(
                    icon = Icons.Rounded.Handshake,
                    title = "No records yet",
                    body = "",
                    polygon = MaterialShapes.Sunny
                )
            }
        } else {
            if (activeDebts.isNotEmpty()) {
                item {
                    SectionLabel("Active (${activeDebts.size})")
                }
                activeDebts.forEach { debt ->
                    item(key = "debt_active_${debt.record.id}") {
                        DebtHistoryCard(
                            debt = debt,
                            currencySymbol = currencySymbol,
                            onRecordRepayment = { onRecordRepayment(debt) },
                            onEdit = { onEditDebt(debt) },
                            onRequestDelete = { pendingDeleteDebt = debt },
                            onDeleteRepayment = onDeleteRepayment
                        )
                    }
                }
            }

            if (settledDebts.isNotEmpty()) {
                item {
                    SectionLabel("Settled (${settledDebts.size})")
                }
                settledDebts.forEach { debt ->
                    item(key = "debt_settled_${debt.record.id}") {
                        DebtHistoryCard(
                            debt = debt,
                            currencySymbol = currencySymbol,
                            onRecordRepayment = { onRecordRepayment(debt) },
                            onEdit = { onEditDebt(debt) },
                            onRequestDelete = { pendingDeleteDebt = debt },
                            onDeleteRepayment = onDeleteRepayment
                        )
                    }
                }
            }
        }
    }

    if (confirmDeletePerson) {
        AlertDialog(
            onDismissRequest = { confirmDeletePerson = false },
            title = { Text("Delete ${summary.person.name}?") },
            text = { Text("This removes ${summary.person.name} and all associated lending and borrowing records.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeletePerson = false
                        onDeletePerson(summary.person.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeletePerson = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingDeleteDebt?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDebt = null },
            title = { Text("Delete record?") },
            text = {
                val kind = if (target.record.direction == DebtDirection.LENT) "lent" else "borrowed"
                Text(
                    "Remove the ${MoneyFormat.format(target.record.principalMinor, currencySymbol)} $kind record and its repayment history?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.record.id
                        pendingDeleteDebt = null
                        onDeleteDebt(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDebt = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DebtHistoryCard(
    debt: DebtComputedState,
    currencySymbol: String,
    onRecordRepayment: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onDeleteRepayment: (Long) -> Unit
) {
    val status = LocalStatusColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    val isLent = debt.record.direction == DebtDirection.LENT
    val isSettled = debt.status == DebtStatus.SETTLED
    val isOverdue = debt.status == DebtStatus.OVERDUE

    val animatedProgress by animateFloatAsState(
        targetValue = debt.progress.coerceIn(0f, 1f),
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "repayProgress"
    )

    val statusColors = when (debt.status) {
        DebtStatus.SETTLED -> status.positiveContainer to status.onPositiveContainer
        DebtStatus.OVERDUE -> status.warningContainer to status.onWarningContainer
        DebtStatus.PARTIAL -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        DebtStatus.ACTIVE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = MaterialTheme.shapes.large,
        color = if (isSettled) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Type + Amount + Status + Contextual 3-dot menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isLent) "Lent" else "Borrowed",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isLent) status.positive else status.negative
                        )
                        Pill(
                            text = debt.status.label,
                            containerColor = statusColors.first,
                            contentColor = statusColors.second
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = MoneyFormat.format(debt.record.principalMinor, currencySymbol),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Record options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit record") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete record", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestDelete()
                            }
                        )
                    }
                }
            }

            // Compact Metadata Line: Date & Payment Method
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${MoneyFormat.formatDate(debt.record.dateEpochDay)} • ${debt.record.paymentMethodLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Deadline & Reminder Schedule
            if (debt.record.dueDateEpochDay != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (isOverdue) status.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val remText = if (debt.record.reminderDaysBefore.isNotEmpty() && !isSettled) {
                        " • Remind ${debt.record.reminderDaysBefore.joinToString(", ") { "${it}d" }} before"
                    } else ""
                    val duePrefix = if (isOverdue) "Overdue since" else "Due"
                    Text(
                        text = "$duePrefix ${MoneyFormat.formatDate(debt.record.dueDateEpochDay)}$remText",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) status.warning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (debt.record.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = debt.record.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Progress Bar & Repaid/Remaining Figures
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = when {
                    isSettled -> status.positive
                    isOverdue -> status.warning
                    else -> MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Paid ${MoneyFormat.format(debt.paidMinor, currencySymbol)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isSettled) "Settled" else "Remaining ${MoneyFormat.format(debt.remainingMinor, currencySymbol)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (isSettled) status.positive else MaterialTheme.colorScheme.onSurface
                )
            }

            // Repayment History
            if (debt.repayments.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Repayments (${debt.repayments.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                debt.repayments.forEach { rep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = status.positive
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${MoneyFormat.format(rep.amountMinor, currencySymbol)} • ${rep.paymentMethodShortLabel}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append(MoneyFormat.formatDate(rep.dateEpochDay))
                                    if (rep.note.isNotBlank()) append(" • ${rep.note}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteRepayment(rep.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove repayment",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Single Clean Primary Action: Repay
            if (debt.remainingMinor > 0L) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onRecordRepayment,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Repay")
                }
            }
        }
    }
}
