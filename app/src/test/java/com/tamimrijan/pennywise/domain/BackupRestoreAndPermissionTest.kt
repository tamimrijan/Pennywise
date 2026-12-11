package com.tamimrijan.pennywise.domain

import android.Manifest
import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import androidx.test.core.app.ApplicationProvider
import com.tamimrijan.pennywise.MainActivity
import com.tamimrijan.pennywise.data.PennywiseDbHelper
import com.tamimrijan.pennywise.data.PennywiseRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupRestoreAndPermissionTest {

    private lateinit var db: PennywiseDbHelper
    private lateinit var repo: PennywiseRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.deleteDatabase("pennywise.db")
        db = PennywiseDbHelper(ctx)
        repo = PennywiseRepository(db)
    }

    @Test
    fun mainActivity_fragmentActivitySupportsActivityResultLaunchersWithout16BitCrash() {
        val controller = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity::class.java)
        val activity = controller.get()

        // Regression test for androidx.fragment:1.2.5 vs activity:1.12.0 requestCode > 0xFFFF crash:
        // register before STARTED, then launch once RESUMED
        val permLauncher = activity.registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { _ -> }
        val docLauncher = activity.registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { _ -> }

        controller.setup()
        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        docLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))

        controller.pause().stop().destroy()
    }

    @Test
    fun backupExportAndAtomicRestore_preservesAllDataAndPreventsRecurringDuplicates() = runBlocking {
        val jan1 = LocalDate.of(2027, 1, 1)
        val jan10 = LocalDate.of(2027, 1, 10)

        repo.addCustomPaymentMethod("Upay")
        repo.saveTransaction(
            Transaction(
                type = TransactionType.INCOME,
                amountMinor = 9_000_00L,
                categoryKey = IncomeCategory.SALARY.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                timestampMillis = MoneyFormat.toEpochMillis(jan1, 9, 0),
                description = "Salary"
            )
        )
        val personId = repo.savePerson(Person(name = "Hasan", phone = "01700000000"))
        val debtId = repo.saveDebt(
            DebtRecord(
                personId = personId,
                direction = DebtDirection.LENT,
                principalMinor = 1_500_00L,
                paymentMethod = PaymentMethod.BKASH,
                dateEpochDay = jan1.toEpochDay(),
                dueDateEpochDay = jan10.toEpochDay()
            )
        )
        repo.addRepayment(
            DebtRepayment(
                debtId = debtId,
                amountMinor = 500_00L,
                paymentMethod = PaymentMethod.CASH,
                dateEpochDay = jan10.toEpochDay(),
                note = "Partial"
            )
        )
        repo.saveRecurringRule(
            RecurringRule(
                title = "ChatGPT Subscription",
                type = TransactionType.EXPENSE,
                amountMinor = 330_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.CARD,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = jan10.toEpochDay(),
                autoRecord = true
            ),
            todayEpochDay = jan10.toEpochDay()
        )
        repo.saveBudget(null, 5_000_00L)

        val originalSnapshot = repo.snapshot.value
        val originalSettings = Settings(currencySymbol = "৳", onboardingCompleted = true)
        val json = BackupCodec.encode(originalSnapshot, originalSettings, System.currentTimeMillis())

        // Wipe DB and restore atomically from JSON
        repo.clearAll()
        assertTrue(repo.snapshot.value.transactions.isEmpty())

        val decoded = BackupCodec.decode(json).getOrThrow()
        repo.replaceAll(decoded.snapshot)

        val restored = repo.snapshot.value
        assertEquals(originalSnapshot.transactions.size, restored.transactions.size)
        assertEquals(1, restored.people.size)
        assertEquals(1, restored.debts.size)
        assertEquals(1, restored.repayments.size)
        assertEquals(1, restored.recurringRules.size)
        assertEquals(1, restored.budgets.size)
        assertEquals(1, restored.customPaymentMethods.size)

        // Running recurring materialization after restore must NOT create duplicates
        val dupRun = repo.materializeDueRecurring(jan10.toEpochDay())
        assertTrue(dupRun.isEmpty())
        assertEquals(originalSnapshot.transactions.size, repo.snapshot.value.transactions.size)
    }

    @Test
    fun corruptedOrInvalidBackup_failsValidationWithoutTouchingExistingData() = runBlocking {
        repo.saveTransaction(
            Transaction(
                type = TransactionType.EXPENSE,
                amountMinor = 250_00L,
                categoryKey = ExpenseCategory.FOOD.key,
                paymentMethod = PaymentMethod.CASH,
                timestampMillis = System.currentTimeMillis(),
                description = "Lunch"
            )
        )

        assertTrue(BackupCodec.decode("{not valid json").isFailure)
        assertTrue(BackupCodec.decode("{\"schemaVersion\": 99, \"transactions\": []}").isFailure)
        assertTrue(BackupCodec.decode("{\"schemaVersion\": 3}").isFailure)
        // Broken foreign key: debt references missing personId 999
        val brokenFk = """
            {
              "schemaVersion": 3,
              "transactions": [],
              "people": [],
              "debts": [{"id":1,"personId":999,"direction":"LENT","principalMinor":10000,"paymentMethod":"CASH","dateEpochDay":20000,"dueDateEpochDay":null,"reminderDaysBefore":[1],"notes":"","createdAtMillis":1}]
            }
        """.trimIndent()
        assertTrue(BackupCodec.decode(brokenFk).isFailure)

        // Existing data must remain completely untouched
        assertEquals(1, repo.snapshot.value.transactions.size)
        assertEquals(250_00L, repo.snapshot.value.transactions.first().amountMinor)
    }
}
