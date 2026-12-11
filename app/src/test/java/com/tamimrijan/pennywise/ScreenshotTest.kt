package com.tamimrijan.pennywise

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.tamimrijan.pennywise.data.SampleData
import com.tamimrijan.pennywise.domain.FinanceEngine
import com.tamimrijan.pennywise.domain.Settings
import com.tamimrijan.pennywise.domain.ThemeMode
import com.tamimrijan.pennywise.domain.TransactionFilter
import com.tamimrijan.pennywise.ui.PennywiseRoot
import com.tamimrijan.pennywise.ui.PennywiseUiState
import com.tamimrijan.pennywise.ui.Tab
import com.tamimrijan.pennywise.ui.theme.PennywiseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

abstract class BaseScreenshotTest(
    private val themeMode: ThemeMode,
    private val suffix: String
) {
    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(): PennywiseUiState {
        val today = LocalDate.of(2026, 12, 10)
        val todayDay = today.toEpochDay()
        val snapshot = SampleData.build(today)
        val settings = Settings(themeMode = themeMode, currencySymbol = "৳")
        val filtered = FinanceEngine.filterAndSortTransactions(snapshot.transactions, TransactionFilter(), todayDay)
        return PennywiseUiState(
            snapshot = snapshot,
            settings = settings,
            todayEpochDay = todayDay,
            dashboardMonth = YearMonth.from(today),
            dashboard = FinanceEngine.computeDashboardSummary(snapshot, todayDay, YearMonth.from(today)),
            personSummaries = FinanceEngine.computePersonSummaries(snapshot, todayDay),
            filteredTransactions = filtered,
            filteredTotals = FinanceEngine.computeTransactionTotals(filtered),
            budgetStatuses = FinanceEngine.computeBudgetStatuses(snapshot.transactions, snapshot.budgets, YearMonth.from(today)),
            reportMonth = YearMonth.from(today),
            reportYear = today.year,
            report = FinanceEngine.computeMonthlyReport(snapshot, YearMonth.from(today), todayDay, "৳")
        )
    }

    private fun captureTab(tab: Tab, name: String, settingsTab: Int = 0) {
        val outDir = File("../docs/screenshots")
        outDir.mkdirs()
        val state = sampleState()
        composeRule.setContent {
            PennywiseTheme(themeMode = themeMode, dynamicColor = false) {
                PennywiseRoot(
                    state = state,
                    snackbarHostState = SnackbarHostState(),
                    hasNotificationPermission = true,
                    initialTab = tab,
                    initialSettingsTab = settingsTab,
                    onUpdateFilter = {},
                    onResetFilter = {},
                    onToggleYearly = {},
                    onShiftPeriod = {},
                    onSaveTransaction = {},
                    onDeleteTransaction = {},
                    onSavePerson = {},
                    onDeletePerson = {},
                    onSaveDebtWithPerson = { _, _, _, _ -> },
                    onDeleteDebt = {},
                    onRecordRepayment = {},
                    onDeleteRepayment = {},
                    onSaveRecurringRule = {},
                    onDeleteRecurringRule = {},
                    onSaveBudget = { _, _ -> },
                    onDeleteBudget = {},
                    onUpdateSettings = {},
                    onRequestNotificationPermission = {},
                    onSendTestNotification = {},
                    onExportBackup = {},
                    onImportBackup = {},
                    onClearAllData = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "${name}_${suffix}.png"))
    }

    @Test
    fun captureDashboard() = captureTab(Tab.HOME, "01_dashboard")

    @Test
    fun captureLedger() = captureTab(Tab.LEDGER, "02_ledger")

    @Test
    fun captureLending() = captureTab(Tab.LENDING, "03_lending")

    @Test
    fun captureReports() = captureTab(Tab.REPORTS, "04_reports")

    @Test
    fun captureSettings() = captureTab(Tab.SETTINGS, "05_settings", settingsTab = 0)

    @Test
    fun captureAbout() = captureTab(Tab.SETTINGS, "06_about", settingsTab = 3)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class LightScreenshotTest : BaseScreenshotTest(ThemeMode.LIGHT, "light")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class DarkScreenshotTest : BaseScreenshotTest(ThemeMode.DARK, "dark")
