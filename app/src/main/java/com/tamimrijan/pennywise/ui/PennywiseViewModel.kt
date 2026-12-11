package com.tamimrijan.pennywise.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tamimrijan.pennywise.domain.BackupCodec
import com.tamimrijan.pennywise.domain.BudgetStatus
import com.tamimrijan.pennywise.domain.DashboardSummary
import com.tamimrijan.pennywise.domain.DebtRecord
import com.tamimrijan.pennywise.domain.DebtRepayment
import com.tamimrijan.pennywise.domain.FinanceEngine
import com.tamimrijan.pennywise.domain.FinanceSnapshot
import com.tamimrijan.pennywise.domain.FinancialReport
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.PersonSummary
import com.tamimrijan.pennywise.domain.PinVerifyOutcome
import com.tamimrijan.pennywise.domain.RecurringEngine
import com.tamimrijan.pennywise.domain.RecurringRule
import com.tamimrijan.pennywise.domain.SecurityConfig
import com.tamimrijan.pennywise.domain.SecurityEngine
import com.tamimrijan.pennywise.domain.Settings
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionFilter
import com.tamimrijan.pennywise.domain.TransactionTotals
import com.tamimrijan.pennywise.graph
import com.tamimrijan.pennywise.reminders.ReminderScheduler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class PennywiseUiState(
    val snapshot: FinanceSnapshot = FinanceSnapshot(),
    val settings: Settings = Settings(),
    val todayEpochDay: Long = LocalDate.now().toEpochDay(),
    val dashboardMonth: YearMonth = YearMonth.now(),
    val dashboard: DashboardSummary = FinanceEngine.computeDashboardSummary(FinanceSnapshot(), LocalDate.now().toEpochDay()),
    val personSummaries: List<PersonSummary> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val filteredTotals: TransactionTotals = TransactionTotals(0L, 0L, 0L),
    val filter: TransactionFilter = TransactionFilter(),
    val budgetStatuses: List<BudgetStatus> = emptyList(),
    val pendingRecurringConfirmations: List<RecurringRule> = emptyList(),
    val reportYearly: Boolean = false,
    val reportMonth: YearMonth = YearMonth.now(),
    val reportYear: Int = LocalDate.now().year,
    val report: FinancialReport = FinanceEngine.computeMonthlyReport(
        FinanceSnapshot(),
        YearMonth.now(),
        LocalDate.now().toEpochDay(),
        "৳"
    )
)

class PennywiseViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.graph
    private val repo = app.repository
    private val settingsRepo = app.settingsRepository
    private val securityRepo = app.securityRepository

    val securityConfig: StateFlow<SecurityConfig> = securityRepo.config

    // Lives in ViewModel so screen rotation keeps session unlocked while cold start always starts locked
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked
    private val _needsLegacyPinMigration = MutableStateFlow(false)
    val needsLegacyPinMigration: StateFlow<Boolean> = _needsLegacyPinMigration

    private val _filter = MutableStateFlow(TransactionFilter())
    private val _dashboardMonth = MutableStateFlow(YearMonth.now())
    private val _reportYearly = MutableStateFlow(false)
    private val _reportMonth = MutableStateFlow(YearMonth.now())
    private val _reportYear = MutableStateFlow(LocalDate.now().year)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val uiState: StateFlow<PennywiseUiState> = combine(
        repo.snapshot,
        settingsRepo.settings,
        combine(_filter, _dashboardMonth) { f, dm -> f to dm },
        combine(_reportYearly, _reportMonth, _reportYear) { yearly, month, year ->
            Triple(yearly, month, year)
        }
    ) { snapshot, settings, (filter, dashMonth), (yearly, month, year) ->
        val today = LocalDate.now()
        val todayDay = today.toEpochDay()
        val currentMonth = YearMonth.from(today)

        val dashboard = FinanceEngine.computeDashboardSummary(snapshot, todayDay, dashMonth)
        val people = FinanceEngine.computePersonSummaries(snapshot, todayDay)
        val filtered = FinanceEngine.filterAndSortTransactions(snapshot.transactions, filter, todayDay)
        val filteredTotals = FinanceEngine.computeTransactionTotals(filtered)
        val budgets = FinanceEngine.computeBudgetStatuses(snapshot.transactions, snapshot.budgets, currentMonth)
        val pendingRecurring = RecurringEngine.pendingConfirmations(snapshot.recurringRules, todayDay)
        val report = if (yearly) {
            FinanceEngine.computeYearlyReport(snapshot, year, todayDay, settings.currencySymbol)
        } else {
            FinanceEngine.computeMonthlyReport(snapshot, month, todayDay, settings.currencySymbol)
        }

        PennywiseUiState(
            snapshot = snapshot,
            settings = settings,
            todayEpochDay = todayDay,
            dashboardMonth = dashMonth,
            dashboard = dashboard,
            personSummaries = people,
            filteredTransactions = filtered,
            filteredTotals = filteredTotals,
            filter = filter,
            budgetStatuses = budgets,
            pendingRecurringConfirmations = pendingRecurring,
            reportYearly = yearly,
            reportMonth = month,
            reportYear = year,
            report = report
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PennywiseUiState()
    )

    init {
        syncDueRecurring(notifyWhenInserted = true)
    }

    fun syncDueRecurring(notifyWhenInserted: Boolean = false) {
        viewModelScope.launch {
            val inserted = repo.materializeDueRecurring()
            if (inserted.isNotEmpty()) {
                val settings = settingsRepo.settings.value
                ReminderScheduler.postRecurringRecordedNotifications(app, inserted, settings)
                if (notifyWhenInserted) {
                    _messages.trySend(
                        "Recorded ${inserted.size} scheduled recurring transaction${if (inserted.size == 1) "" else "s"}."
                    )
                }
            }
        }
    }

    fun updateFilter(transform: (TransactionFilter) -> TransactionFilter) {
        _filter.value = transform(_filter.value)
    }

    fun resetFilter() {
        _filter.value = TransactionFilter()
    }

    fun shiftDashboardMonth(delta: Int) {
        _dashboardMonth.value = _dashboardMonth.value.plusMonths(delta.toLong())
    }

    fun setReportYearly(yearly: Boolean) {
        _reportYearly.value = yearly
    }

    fun shiftReportPeriod(delta: Int) {
        if (_reportYearly.value) {
            _reportYear.value += delta
        } else {
            _reportMonth.value = _reportMonth.value.plusMonths(delta.toLong())
        }
    }

    fun saveTransaction(tx: Transaction) {
        viewModelScope.launch {
            val beforeSnapshot = repo.snapshot.value
            val settings = settingsRepo.settings.value
            repo.saveTransaction(tx)
            val afterSnapshot = repo.snapshot.value

            // Remember recent category & payment method for instant Quick Add next time
            settingsRepo.update { s ->
                when (tx.type) {
                    com.tamimrijan.pennywise.domain.TransactionType.EXPENSE ->
                        s.copy(lastExpenseCategoryKey = tx.categoryKey, lastPaymentMethodKey = tx.paymentMethodKey)
                    com.tamimrijan.pennywise.domain.TransactionType.INCOME ->
                        s.copy(lastIncomeCategoryKey = tx.categoryKey, lastPaymentMethodKey = tx.paymentMethodKey)
                }
            }

            if (tx.type == com.tamimrijan.pennywise.domain.TransactionType.EXPENSE && settings.budgetAlertsEnabled) {
                val txMonth = YearMonth.from(com.tamimrijan.pennywise.domain.MoneyFormat.toLocalDate(tx.timestampMillis))
                val alerts = FinanceEngine.detectNewBudgetAlerts(
                    beforeTransactions = beforeSnapshot.transactions,
                    afterTransactions = afterSnapshot.transactions,
                    budgets = afterSnapshot.budgets,
                    month = txMonth,
                    currencySymbol = settings.currencySymbol
                )
                alerts.forEach { alert ->
                    ReminderScheduler.postBudgetAlert(app, alert)
                }
                if (alerts.isNotEmpty()) {
                    _messages.trySend(alerts.first().title)
                    return@launch
                }
            }
            _messages.trySend(if (tx.id > 0L) "Transaction updated" else "${tx.type.label} saved")
        }
    }

    fun addCustomPaymentMethod(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repo.addCustomPaymentMethod(clean)
            _messages.trySend("Added payment method: $clean")
        }
    }

    fun deleteCustomPaymentMethod(id: Long) {
        viewModelScope.launch {
            repo.deleteCustomPaymentMethod(id)
            _messages.trySend("Custom payment method removed")
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repo.deleteTransaction(id)
            _messages.trySend("Transaction deleted")
        }
    }

    fun savePerson(person: Person) {
        viewModelScope.launch {
            repo.savePerson(person)
            _messages.trySend(if (person.id > 0L) "Contact updated" else "Person added")
        }
    }

    fun deletePerson(id: Long) {
        viewModelScope.launch {
            repo.deletePerson(id)
            _messages.trySend("Person and related records removed")
        }
    }

    fun saveDebtWithOptionalNewPerson(
        existingPersonId: Long?,
        newPersonName: String,
        newPersonPhone: String,
        debt: DebtRecord
    ) {
        viewModelScope.launch {
            val personId = existingPersonId ?: repo.savePerson(
                Person(name = newPersonName.trim(), phone = newPersonPhone.trim())
            )
            repo.saveDebt(debt.copy(personId = personId))
            ReminderScheduler.scheduleNextDailyCheck(app, settingsRepo.settings.value)
            _messages.trySend(if (debt.id > 0L) "Record updated" else "${debt.direction.label} record saved")
        }
    }

    fun deleteDebt(id: Long) {
        viewModelScope.launch {
            repo.deleteDebt(id)
            _messages.trySend("Lending record deleted")
        }
    }

    fun recordRepayment(repayment: DebtRepayment) {
        viewModelScope.launch {
            repo.addRepayment(repayment)
            _messages.trySend("Repayment recorded")
        }
    }

    fun deleteRepayment(id: Long) {
        viewModelScope.launch {
            repo.deleteRepayment(id)
            _messages.trySend("Repayment removed")
        }
    }

    fun saveRecurringRule(rule: RecurringRule) {
        viewModelScope.launch {
            val (_, inserted) = repo.saveRecurringRule(rule)
            if (inserted.isNotEmpty()) {
                _messages.trySend(
                    "${rule.title} saved and recorded (${inserted.size} due occurrence${if (inserted.size == 1) "" else "s"})."
                )
            } else {
                _messages.trySend(if (rule.id > 0L) "Recurring rule updated" else "Recurring rule saved")
            }
        }
    }

    fun deleteRecurringRule(id: Long) {
        viewModelScope.launch {
            repo.deleteRecurringRule(id)
            _messages.trySend("Recurring rule deleted. Past transactions were kept.")
        }
    }

    fun confirmRecurringOccurrence(ruleId: Long) {
        viewModelScope.launch {
            val recorded = repo.confirmRecurringOccurrence(ruleId)
            if (recorded != null) {
                _messages.trySend("Recorded ${recorded.description.ifBlank { recorded.categoryLabel }}")
            } else {
                _messages.trySend("Occurrence already recorded; moved to next date.")
            }
        }
    }

    fun skipNextRecurringOccurrence(ruleId: Long) {
        viewModelScope.launch {
            val updated = repo.skipNextRecurringOccurrence(ruleId)
            if (updated != null) {
                _messages.trySend("Skipped next occurrence of ${updated.title}")
            }
        }
    }

    fun setRecurringRuleActive(ruleId: Long, active: Boolean) {
        viewModelScope.launch {
            repo.setRecurringRuleActive(ruleId, active)
            if (active) {
                repo.materializeDueRecurring()
            }
            _messages.trySend(if (active) "Recurring rule resumed" else "Recurring rule paused")
        }
    }

    fun saveBudget(categoryKey: String?, limitMinor: Long) {
        viewModelScope.launch {
            repo.saveBudget(categoryKey, limitMinor)
            _messages.trySend("Budget saved")
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repo.deleteBudget(id)
            _messages.trySend("Budget removed")
        }
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        val next = settingsRepo.update(transform)
        ReminderScheduler.scheduleNextDailyCheck(app, next)
    }

    fun buildBackupJson(): String {
        return BackupCodec.encode(
            snapshot = repo.snapshot.value,
            settings = settingsRepo.settings.value,
            exportedAtMillis = System.currentTimeMillis()
        )
    }

    fun restoreFromBackupJson(json: String) {
        val result = BackupCodec.decode(json)
        result.onSuccess { decoded ->
            restoreDecodedBackup(decoded)
        }.onFailure { err ->
            _messages.trySend("Oops, that backup couldn't be read: ${err.message ?: "invalid file"}")
        }
    }

    fun restoreDecodedBackup(decoded: BackupCodec.DecodedBackup) {
        viewModelScope.launch {
            runCatching {
                repo.replaceAll(decoded.snapshot)
                decoded.settings?.let {
                    val preservedOnboarding = it.copy(onboardingCompleted = true)
                    settingsRepo.replace(preservedOnboarding)
                    ReminderScheduler.scheduleNextDailyCheck(app, preservedOnboarding)
                }
                com.tamimrijan.pennywise.reminders.RecurringSyncScheduler.schedulePeriodicSync(app)
            }.onSuccess {
                _messages.trySend("Backup restored successfully")
            }.onFailure { err ->
                _messages.trySend("Restore failed: ${err.message ?: "existing data was kept safe"}")
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAll()
            _messages.trySend("All local data cleared")
        }
    }

    fun sendTestReminder() {
        if (!ReminderScheduler.hasNotificationPermission(app)) {
            _messages.trySend("Turn on notifications first so reminders can appear.")
            return
        }
        ReminderScheduler.postTestNotification(app)
        _messages.trySend("Test reminder sent")
    }

    fun notifyMessage(text: String) {
        _messages.trySend(text)
    }

    fun setNewPin(pin: String, enableBiometric: Boolean? = null) {
        securityRepo.setNewPin(pin)
        if (enableBiometric != null) {
            securityRepo.setBiometricEnabled(enableBiometric)
        }
        _needsLegacyPinMigration.value = false
    }

    fun markUnlocked() {
        _isUnlocked.value = true
        if (securityConfig.value.pinConfigured && securityConfig.value.pinLength != SecurityEngine.PIN_LENGTH) {
            _needsLegacyPinMigration.value = true
        }
    }

    fun lockSession() {
        _isUnlocked.value = false
    }

    fun verifyPin(pin: String): PinVerifyOutcome = securityRepo.verifyPin(pin)

    fun onBiometricUnlockSuccess() {
        securityRepo.resetLockoutOnBiometricSuccess()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        securityRepo.setBiometricEnabled(enabled)
        _messages.trySend(if (enabled) "Fingerprint unlock enabled" else "Fingerprint unlock disabled. App PIN stays active.")
    }

    fun setLockTimeoutSeconds(seconds: Int) {
        securityRepo.setLockTimeoutSeconds(seconds)
    }
}
