package com.tamimrijan.pennywise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.domain.Budget
import com.tamimrijan.pennywise.domain.DebtComputedState
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtRecord
import com.tamimrijan.pennywise.domain.DebtRepayment
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.RecurringRule
import com.tamimrijan.pennywise.domain.SecurityConfig
import com.tamimrijan.pennywise.domain.Settings
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionFilter
import com.tamimrijan.pennywise.domain.TransactionType
import com.tamimrijan.pennywise.ui.components.FloatingNav
import com.tamimrijan.pennywise.ui.components.FloatingNavItem
import com.tamimrijan.pennywise.ui.components.MaxContentWidth
import com.tamimrijan.pennywise.ui.screens.BudgetEditorSheet
import com.tamimrijan.pennywise.ui.screens.DashboardScreen
import com.tamimrijan.pennywise.ui.screens.DebtEditorSheet
import com.tamimrijan.pennywise.ui.screens.LedgerScreen
import com.tamimrijan.pennywise.ui.screens.LendingScreen
import com.tamimrijan.pennywise.ui.screens.PersonDetailScreen
import com.tamimrijan.pennywise.ui.screens.PersonEditorSheet
import com.tamimrijan.pennywise.ui.screens.RecurringRuleSheet
import com.tamimrijan.pennywise.ui.screens.RepaymentSheet
import com.tamimrijan.pennywise.ui.screens.ReportsScreen
import com.tamimrijan.pennywise.ui.screens.SettingsScreen
import com.tamimrijan.pennywise.ui.screens.TransactionEditorSheet

enum class Tab {
    HOME,
    LEDGER,
    LENDING,
    REPORTS,
    SETTINGS
}

sealed interface Overlay {
    data class PersonProfile(val personId: Long) : Overlay
}

private sealed interface ActiveSheet {
    data class TransactionEditor(
        val initialType: TransactionType,
        val editing: Transaction? = null,
        val initialEpochDay: Long? = null
    ) : ActiveSheet
    data class DebtEditor(
        val initialDirection: DebtDirection,
        val preselectedPersonId: Long? = null,
        val editing: DebtRecord? = null
    ) : ActiveSheet
    data class Repayment(val debt: DebtComputedState) : ActiveSheet
    data class PersonEditor(val editing: Person? = null) : ActiveSheet
    data class RecurringEditor(val editing: RecurringRule? = null) : ActiveSheet
    data class BudgetEditor(val editing: Budget? = null) : ActiveSheet
}

@Composable
fun PennywiseRoot(
    state: PennywiseUiState,
    snackbarHostState: SnackbarHostState,
    hasNotificationPermission: Boolean,
    initialTab: Tab = Tab.HOME,
    initialSettingsTab: Int = 0,
    onShiftDashboardMonth: (Int) -> Unit = {},
    onUpdateFilter: ((TransactionFilter) -> TransactionFilter) -> Unit,
    onResetFilter: () -> Unit,
    onToggleYearly: (Boolean) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onSaveTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onSavePerson: (Person) -> Unit,
    onDeletePerson: (Long) -> Unit,
    onSaveDebtWithPerson: (Long?, String, String, DebtRecord) -> Unit,
    onDeleteDebt: (Long) -> Unit,
    onRecordRepayment: (DebtRepayment) -> Unit,
    onDeleteRepayment: (Long) -> Unit,
    onSaveRecurringRule: (RecurringRule) -> Unit,
    onDeleteRecurringRule: (Long) -> Unit,
    onConfirmRecurringOccurrence: (Long) -> Unit = {},
    onSkipRecurringOccurrence: (Long) -> Unit = {},
    onToggleRecurringActive: (Long, Boolean) -> Unit = { _, _ -> },
    onSaveBudget: (String?, Long) -> Unit,
    onDeleteBudget: (Long) -> Unit,
    onAddCustomPaymentMethod: (String) -> Unit = {},
    onDeleteCustomPaymentMethod: (Long) -> Unit = {},
    onUpdateSettings: ((Settings) -> Settings) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearAllData: () -> Unit,
    securityConfig: SecurityConfig = SecurityConfig(),
    biometricAvailable: Boolean = false,
    onToggleBiometric: (Boolean) -> Unit = {},
    onChangeAppPin: () -> Unit = {},
    onUpdateLockTimeout: (Int) -> Unit = {},
    onLockNow: () -> Unit = {},
    onNotifyMessage: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(initialTab) }
    var reportsSubTab by remember { mutableIntStateOf(0) }
    val overlays = remember { mutableStateListOf<Overlay>() }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }

    val navItems = remember {
        listOf(
            FloatingNavItem(Tab.HOME, "Home", Icons.Outlined.Home, Icons.Rounded.Home),
            FloatingNavItem(Tab.LEDGER, "Ledger", Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Rounded.ReceiptLong),
            FloatingNavItem(Tab.LENDING, "Lending", Icons.Outlined.Handshake, Icons.Rounded.Handshake),
            FloatingNavItem(Tab.REPORTS, "Reports", Icons.Outlined.Assessment, Icons.Rounded.Assessment),
            FloatingNavItem(Tab.SETTINGS, "Settings", Icons.Outlined.Settings, Icons.Rounded.Settings)
        )
    }

    BackHandler(enabled = overlays.isNotEmpty() || selectedTab != Tab.HOME) {
        if (overlays.isNotEmpty()) {
            overlays.removeAt(overlays.lastIndex)
        } else {
            selectedTab = Tab.HOME
        }
    }

    val topOverlay = overlays.lastOrNull()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = MaxContentWidth)
                    .fillMaxSize()
            ) {
            if (topOverlay != null) {
                when (topOverlay) {
                    is Overlay.PersonProfile -> {
                        val summary = state.personSummaries.firstOrNull { it.person.id == topOverlay.personId }
                        if (summary != null) {
                            PersonDetailScreen(
                                summary = summary,
                                currencySymbol = state.settings.currencySymbol,
                                onBack = { overlays.removeAt(overlays.lastIndex) },
                                onEditPerson = { activeSheet = ActiveSheet.PersonEditor(it) },
                                onDeletePerson = onDeletePerson,
                                onAddDebtForPerson = { dir ->
                                    activeSheet = ActiveSheet.DebtEditor(dir, preselectedPersonId = summary.person.id)
                                },
                                onEditDebt = { debt ->
                                    activeSheet = ActiveSheet.DebtEditor(
                                        initialDirection = debt.record.direction,
                                        preselectedPersonId = debt.record.personId,
                                        editing = debt.record
                                    )
                                },
                                onRecordRepayment = { debt -> activeSheet = ActiveSheet.Repayment(debt) },
                                onDeleteDebt = onDeleteDebt,
                                onDeleteRepayment = onDeleteRepayment
                            )
                        } else {
                            overlays.removeAt(overlays.lastIndex)
                        }
                    }
                }
            } else {
                val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
                    },
                    label = "tabTransition"
                ) { tab ->
                    when (tab) {
                        Tab.HOME -> DashboardScreen(
                            state = state,
                            onShiftMonth = onShiftDashboardMonth,
                            onAddExpense = { activeSheet = ActiveSheet.TransactionEditor(TransactionType.EXPENSE) },
                            onAddIncome = { activeSheet = ActiveSheet.TransactionEditor(TransactionType.INCOME) },
                            onLendMoney = { activeSheet = ActiveSheet.DebtEditor(DebtDirection.LENT) },
                            onBorrowMoney = { activeSheet = ActiveSheet.DebtEditor(DebtDirection.BORROWED) },
                            onViewTransactions = { selectedTab = Tab.LEDGER },
                            onOpenLending = { selectedTab = Tab.LENDING },
                            onOpenPerson = { id -> overlays.add(Overlay.PersonProfile(id)) },
                            onOpenReports = {
                                reportsSubTab = 0
                                selectedTab = Tab.REPORTS
                            },
                            onOpenBudgets = {
                                reportsSubTab = 2
                                selectedTab = Tab.REPORTS
                            },
                            onOpenCalendar = {
                                reportsSubTab = 1
                                selectedTab = Tab.REPORTS
                            },
                            onEditTransaction = { tx -> activeSheet = ActiveSheet.TransactionEditor(tx.type, tx) },
                            onRecordRepayment = { debt -> activeSheet = ActiveSheet.Repayment(debt) }
                        )

                        Tab.LEDGER -> LedgerScreen(
                            state = state,
                            onUpdateFilter = onUpdateFilter,
                            onResetFilter = onResetFilter,
                            onAddTransaction = { type -> activeSheet = ActiveSheet.TransactionEditor(type) },
                            onEditTransaction = { tx -> activeSheet = ActiveSheet.TransactionEditor(tx.type, tx) },
                            onAddRecurring = { activeSheet = ActiveSheet.RecurringEditor(null) },
                            onEditRecurring = { rule -> activeSheet = ActiveSheet.RecurringEditor(rule) },
                            onConfirmRecurringOccurrence = onConfirmRecurringOccurrence,
                            onSkipRecurringOccurrence = onSkipRecurringOccurrence,
                            onToggleRecurringActive = onToggleRecurringActive
                        )

                        Tab.LENDING -> LendingScreen(
                            state = state,
                            onAddDebt = { dir -> activeSheet = ActiveSheet.DebtEditor(dir) },
                            onOpenPerson = { id -> overlays.add(Overlay.PersonProfile(id)) }
                        )

                        Tab.REPORTS -> ReportsScreen(
                            state = state,
                            initialSubTab = reportsSubTab,
                            onToggleYearly = onToggleYearly,
                            onShiftPeriod = onShiftPeriod,
                            onAddBudget = { activeSheet = ActiveSheet.BudgetEditor(null) },
                            onEditBudget = { b -> activeSheet = ActiveSheet.BudgetEditor(b) },
                            onAddTransactionOnDate = { epochDay ->
                                activeSheet = ActiveSheet.TransactionEditor(
                                    initialType = TransactionType.EXPENSE,
                                    initialEpochDay = epochDay
                                )
                            },
                            onEditTransaction = { tx -> activeSheet = ActiveSheet.TransactionEditor(tx.type, tx) },
                            onOpenPerson = { id -> overlays.add(Overlay.PersonProfile(id)) }
                        )

                        Tab.SETTINGS -> SettingsScreen(
                            settings = state.settings,
                            customPaymentMethods = state.snapshot.customPaymentMethods,
                            hasNotificationPermission = hasNotificationPermission,
                            initialTab = initialSettingsTab,
                            securityConfig = securityConfig,
                            biometricAvailable = biometricAvailable,
                            onUpdateSettings = onUpdateSettings,
                            onAddCustomPaymentMethod = onAddCustomPaymentMethod,
                            onDeleteCustomPaymentMethod = onDeleteCustomPaymentMethod,
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onSendTestNotification = onSendTestNotification,
                            onExportBackup = onExportBackup,
                            onImportBackup = onImportBackup,
                            onClearAllData = onClearAllData,
                            onToggleBiometric = onToggleBiometric,
                            onChangeAppPin = onChangeAppPin,
                            onUpdateLockTimeout = onUpdateLockTimeout,
                            onLockNow = onLockNow,
                            onNotifyMessage = onNotifyMessage
                        )
                    }
                }
            }

            if (topOverlay == null) {
                FloatingNav(
                    items = navItems,
                    selected = selectedTab,
                    onSelect = { tab ->
                        if (tab != Tab.REPORTS) reportsSubTab = 0
                        selectedTab = tab
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (topOverlay == null) 104.dp else 16.dp)
            )
        }
        }
    }

    when (val sheet = activeSheet) {
        is ActiveSheet.TransactionEditor -> TransactionEditorSheet(
            initialType = sheet.initialType,
            editing = sheet.editing,
            settings = state.settings,
            customPaymentMethods = state.snapshot.customPaymentMethods,
            initialEpochDay = sheet.initialEpochDay,
            onAddCustomPaymentMethod = onAddCustomPaymentMethod,
            onDismiss = { activeSheet = null },
            onSave = onSaveTransaction,
            onDelete = onDeleteTransaction
        )

        is ActiveSheet.DebtEditor -> DebtEditorSheet(
            initialDirection = sheet.initialDirection,
            people = state.snapshot.people,
            preselectedPersonId = sheet.preselectedPersonId,
            editing = sheet.editing,
            settings = state.settings,
            onDismiss = { activeSheet = null },
            onSave = onSaveDebtWithPerson
        )

        is ActiveSheet.Repayment -> RepaymentSheet(
            debt = sheet.debt,
            settings = state.settings,
            onDismiss = { activeSheet = null },
            onSave = onRecordRepayment
        )

        is ActiveSheet.PersonEditor -> PersonEditorSheet(
            editing = sheet.editing,
            onDismiss = { activeSheet = null },
            onSave = onSavePerson
        )

        is ActiveSheet.RecurringEditor -> RecurringRuleSheet(
            editing = sheet.editing,
            settings = state.settings,
            customPaymentMethods = state.snapshot.customPaymentMethods,
            onDismiss = { activeSheet = null },
            onSave = onSaveRecurringRule,
            onDelete = onDeleteRecurringRule
        )

        is ActiveSheet.BudgetEditor -> BudgetEditorSheet(
            editing = sheet.editing,
            settings = state.settings,
            onDismiss = { activeSheet = null },
            onSave = onSaveBudget,
            onDelete = onDeleteBudget
        )

        null -> Unit
    }
}
