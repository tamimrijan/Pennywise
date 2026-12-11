package com.tamimrijan.pennywise.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.tamimrijan.pennywise.domain.Budget
import com.tamimrijan.pennywise.domain.CustomPaymentMethod
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtRecord
import com.tamimrijan.pennywise.domain.DebtRepayment
import com.tamimrijan.pennywise.domain.FinanceSnapshot
import com.tamimrijan.pennywise.domain.PaymentMethod
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.RecurringFrequency
import com.tamimrijan.pennywise.domain.RecurringRule
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionType

class PennywiseDbHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE people (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                created_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE recurring_rules (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                type TEXT NOT NULL,
                amount_minor INTEGER NOT NULL,
                category_key TEXT NOT NULL,
                payment_method TEXT NOT NULL,
                frequency TEXT NOT NULL,
                next_due_epoch_day INTEGER NOT NULL,
                active INTEGER NOT NULL DEFAULT 1,
                notes TEXT NOT NULL DEFAULT '',
                reminder_days_before INTEGER NOT NULL DEFAULT 1,
                custom_interval_days INTEGER NOT NULL DEFAULT 14,
                auto_record INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                type TEXT NOT NULL,
                amount_minor INTEGER NOT NULL,
                category_key TEXT NOT NULL,
                payment_method TEXT NOT NULL,
                timestamp_millis INTEGER NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                recurring_rule_id INTEGER REFERENCES recurring_rules(id) ON DELETE SET NULL,
                occurrence_key TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tx_timestamp ON transactions(timestamp_millis DESC)")
        db.execSQL("CREATE INDEX idx_tx_type ON transactions(type)")
        db.execSQL("CREATE UNIQUE INDEX idx_tx_occurrence_key ON transactions(occurrence_key) WHERE occurrence_key IS NOT NULL")

        db.execSQL(
            """
            CREATE TABLE debt_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                person_id INTEGER NOT NULL REFERENCES people(id) ON DELETE CASCADE,
                direction TEXT NOT NULL,
                principal_minor INTEGER NOT NULL,
                payment_method TEXT NOT NULL,
                date_epoch_day INTEGER NOT NULL,
                due_date_epoch_day INTEGER,
                reminder_days_csv TEXT NOT NULL DEFAULT '3,1',
                notes TEXT NOT NULL DEFAULT '',
                created_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_debt_person ON debt_records(person_id)")

        db.execSQL(
            """
            CREATE TABLE debt_repayments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                debt_id INTEGER NOT NULL REFERENCES debt_records(id) ON DELETE CASCADE,
                amount_minor INTEGER NOT NULL,
                payment_method TEXT NOT NULL,
                date_epoch_day INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_repay_debt ON debt_repayments(debt_id)")

        db.execSQL(
            """
            CREATE TABLE budgets (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category_key TEXT UNIQUE,
                limit_minor INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE custom_payment_methods (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS custom_payment_methods (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL UNIQUE
                )
                """.trimIndent()
            )
            db.execSQL(
                "ALTER TABLE recurring_rules ADD COLUMN reminder_days_before INTEGER NOT NULL DEFAULT 1"
            )
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE recurring_rules ADD COLUMN custom_interval_days INTEGER NOT NULL DEFAULT 14")
            db.execSQL("ALTER TABLE recurring_rules ADD COLUMN auto_record INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE transactions ADD COLUMN occurrence_key TEXT")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_tx_occurrence_key ON transactions(occurrence_key) WHERE occurrence_key IS NOT NULL")
        }
    }

    fun readSnapshot(): FinanceSnapshot {
        val db = readableDatabase
        return FinanceSnapshot(
            transactions = readTransactions(db),
            people = readPeople(db),
            debts = readDebts(db),
            repayments = readRepayments(db),
            recurringRules = readRecurringRules(db),
            budgets = readBudgets(db),
            customPaymentMethods = readCustomPaymentMethods(db)
        )
    }

    fun upsertTransaction(tx: Transaction): Long = writableDatabase.inTx { db ->
        val values = ContentValues().apply {
            put("type", tx.type.key)
            put("amount_minor", tx.amountMinor)
            put("category_key", tx.categoryKey)
            put("payment_method", tx.paymentMethodKey)
            put("timestamp_millis", tx.timestampMillis)
            put("description", tx.description)
            if (tx.recurringRuleId != null) put("recurring_rule_id", tx.recurringRuleId) else putNull("recurring_rule_id")
            if (tx.recurringOccurrenceKey != null) put("occurrence_key", tx.recurringOccurrenceKey) else putNull("occurrence_key")
        }
        if (tx.id > 0L) {
            db.update("transactions", values, "id = ?", arrayOf(tx.id.toString()))
            tx.id
        } else {
            db.insertOrThrow("transactions", null, values)
        }
    }

    fun deleteTransaction(id: Long) {
        writableDatabase.inTx { db ->
            db.delete("transactions", "id = ?", arrayOf(id.toString()))
        }
    }

    fun upsertPerson(person: Person): Long = writableDatabase.inTx { db ->
        val values = ContentValues().apply {
            put("name", person.name.trim())
            put("phone", person.phone.trim())
            put("notes", person.notes.trim())
            put("created_at_millis", if (person.createdAtMillis > 0L) person.createdAtMillis else System.currentTimeMillis())
        }
        if (person.id > 0L) {
            db.update("people", values, "id = ?", arrayOf(person.id.toString()))
            person.id
        } else {
            db.insertOrThrow("people", null, values)
        }
    }

    fun deletePerson(id: Long) {
        writableDatabase.inTx { db ->
            db.delete("people", "id = ?", arrayOf(id.toString()))
        }
    }

    fun upsertDebt(debt: DebtRecord): Long = writableDatabase.inTx { db ->
        val values = ContentValues().apply {
            put("person_id", debt.personId)
            put("direction", debt.direction.key)
            put("principal_minor", debt.principalMinor)
            put("payment_method", debt.paymentMethodKey)
            put("date_epoch_day", debt.dateEpochDay)
            if (debt.dueDateEpochDay != null) put("due_date_epoch_day", debt.dueDateEpochDay) else putNull("due_date_epoch_day")
            put("reminder_days_csv", debt.reminderDaysBefore.distinct().sortedDescending().joinToString(","))
            put("notes", debt.notes.trim())
            put("created_at_millis", if (debt.createdAtMillis > 0L) debt.createdAtMillis else System.currentTimeMillis())
        }
        if (debt.id > 0L) {
            db.update("debt_records", values, "id = ?", arrayOf(debt.id.toString()))
            debt.id
        } else {
            db.insertOrThrow("debt_records", null, values)
        }
    }

    fun deleteDebt(id: Long) {
        writableDatabase.inTx { db ->
            db.delete("debt_records", "id = ?", arrayOf(id.toString()))
        }
    }

    fun insertRepayment(repayment: DebtRepayment): Long = writableDatabase.inTx { db ->
        val values = ContentValues().apply {
            put("debt_id", repayment.debtId)
            put("amount_minor", repayment.amountMinor)
            put("payment_method", repayment.paymentMethodKey)
            put("date_epoch_day", repayment.dateEpochDay)
            put("note", repayment.note.trim())
            put("created_at_millis", if (repayment.createdAtMillis > 0L) repayment.createdAtMillis else System.currentTimeMillis())
        }
        db.insertOrThrow("debt_repayments", null, values)
    }

    fun deleteRepayment(id: Long) {
        writableDatabase.inTx { db ->
            db.delete("debt_repayments", "id = ?", arrayOf(id.toString()))
        }
    }

    fun upsertRecurringRule(rule: RecurringRule): Long = writableDatabase.inTx { db ->
        val values = ContentValues().apply {
            put("title", rule.title.trim())
            put("type", rule.type.key)
            put("amount_minor", rule.amountMinor)
            put("category_key", rule.categoryKey)
            put("payment_method", rule.paymentMethodKey)
            put("frequency", rule.frequency.key)
            put("next_due_epoch_day", rule.nextDueEpochDay)
            put("active", if (rule.active) 1 else 0)
            put("notes", rule.notes.trim())
            put("reminder_days_before", rule.reminderDaysBefore)
            put("custom_interval_days", rule.customIntervalDays.coerceAtLeast(1))
            put("auto_record", if (rule.autoRecord) 1 else 0)
        }
        if (rule.id > 0L) {
            db.update("recurring_rules", values, "id = ?", arrayOf(rule.id.toString()))
            rule.id
        } else {
            db.insertOrThrow("recurring_rules", null, values)
        }
    }

    fun deleteRecurringRule(id: Long) {
        writableDatabase.inTx { db ->
            db.delete("recurring_rules", "id = ?", arrayOf(id.toString()))
        }
    }

    fun applyMaterializedRecurring(
        transactions: List<Transaction>,
        updatedRules: List<RecurringRule>
    ): List<Transaction> {
        if (transactions.isEmpty() && updatedRules.isEmpty()) return emptyList()
        val inserted = mutableListOf<Transaction>()
        writableDatabase.inTx { db ->
            for (tx in transactions) {
                val values = ContentValues().apply {
                    put("type", tx.type.key)
                    put("amount_minor", tx.amountMinor)
                    put("category_key", tx.categoryKey)
                    put("payment_method", tx.paymentMethodKey)
                    put("timestamp_millis", tx.timestampMillis)
                    put("description", tx.description)
                    if (tx.recurringRuleId != null) put("recurring_rule_id", tx.recurringRuleId) else putNull("recurring_rule_id")
                    if (tx.recurringOccurrenceKey != null) put("occurrence_key", tx.recurringOccurrenceKey) else putNull("occurrence_key")
                }
                val rowId = db.insertWithOnConflict(
                    "transactions",
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_IGNORE
                )
                if (rowId != -1L) {
                    inserted.add(tx.copy(id = rowId))
                }
            }
            for (rule in updatedRules) {
                val values = ContentValues().apply {
                    put("next_due_epoch_day", rule.nextDueEpochDay)
                }
                db.update("recurring_rules", values, "id = ?", arrayOf(rule.id.toString()))
            }
        }
        return inserted
    }

    fun upsertBudget(categoryKey: String?, limitMinor: Long) {
        writableDatabase.inTx { db ->
            val values = ContentValues().apply {
                if (categoryKey != null) put("category_key", categoryKey) else putNull("category_key")
                put("limit_minor", limitMinor)
            }
            val updated = if (categoryKey == null) {
                db.update("budgets", values, "category_key IS NULL", null)
            } else {
                db.update("budgets", values, "category_key = ?", arrayOf(categoryKey))
            }
            if (updated == 0) {
                db.insertOrThrow("budgets", null, values)
            }
        }
    }

    fun deleteBudget(id: Long) {
        writableDatabase.inTx { db ->
            db.delete("budgets", "id = ?", arrayOf(id.toString()))
        }
    }

    fun insertCustomPaymentMethod(name: String): Long = writableDatabase.inTx { db ->
        val values = ContentValues().apply { put("name", name.trim()) }
        db.insertWithOnConflict("custom_payment_methods", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun deleteCustomPaymentMethod(id: Long) {
        writableDatabase.inTx { db ->
            db.delete("custom_payment_methods", "id = ?", arrayOf(id.toString()))
        }
    }

    fun replaceAll(snapshot: FinanceSnapshot) {
        writableDatabase.inTx { db ->
            db.delete("debt_repayments", null, null)
            db.delete("debt_records", null, null)
            db.delete("transactions", null, null)
            db.delete("recurring_rules", null, null)
            db.delete("people", null, null)
            db.delete("budgets", null, null)
            db.delete("custom_payment_methods", null, null)

            for (cm in snapshot.customPaymentMethods) {
                val values = ContentValues().apply {
                    if (cm.id > 0L) put("id", cm.id)
                    put("name", cm.name)
                }
                db.insertWithOnConflict("custom_payment_methods", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
            for (p in snapshot.people) {
                val values = ContentValues().apply {
                    if (p.id > 0L) put("id", p.id)
                    put("name", p.name)
                    put("phone", p.phone)
                    put("notes", p.notes)
                    put("created_at_millis", p.createdAtMillis)
                }
                db.insertOrThrow("people", null, values)
            }
            for (r in snapshot.recurringRules) {
                val values = ContentValues().apply {
                    if (r.id > 0L) put("id", r.id)
                    put("title", r.title)
                    put("type", r.type.key)
                    put("amount_minor", r.amountMinor)
                    put("category_key", r.categoryKey)
                    put("payment_method", r.paymentMethodKey)
                    put("frequency", r.frequency.key)
                    put("next_due_epoch_day", r.nextDueEpochDay)
                    put("active", if (r.active) 1 else 0)
                    put("notes", r.notes)
                    put("reminder_days_before", r.reminderDaysBefore)
                    put("custom_interval_days", r.customIntervalDays.coerceAtLeast(1))
                    put("auto_record", if (r.autoRecord) 1 else 0)
                }
                db.insertOrThrow("recurring_rules", null, values)
            }
            for (tx in snapshot.transactions) {
                val values = ContentValues().apply {
                    if (tx.id > 0L) put("id", tx.id)
                    put("type", tx.type.key)
                    put("amount_minor", tx.amountMinor)
                    put("category_key", tx.categoryKey)
                    put("payment_method", tx.paymentMethodKey)
                    put("timestamp_millis", tx.timestampMillis)
                    put("description", tx.description)
                    if (tx.recurringRuleId != null) put("recurring_rule_id", tx.recurringRuleId) else putNull("recurring_rule_id")
                    if (tx.recurringOccurrenceKey != null) put("occurrence_key", tx.recurringOccurrenceKey) else putNull("occurrence_key")
                }
                db.insertWithOnConflict("transactions", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
            for (d in snapshot.debts) {
                val values = ContentValues().apply {
                    if (d.id > 0L) put("id", d.id)
                    put("person_id", d.personId)
                    put("direction", d.direction.key)
                    put("principal_minor", d.principalMinor)
                    put("payment_method", d.paymentMethodKey)
                    put("date_epoch_day", d.dateEpochDay)
                    if (d.dueDateEpochDay != null) put("due_date_epoch_day", d.dueDateEpochDay) else putNull("due_date_epoch_day")
                    put("reminder_days_csv", d.reminderDaysBefore.joinToString(","))
                    put("notes", d.notes)
                    put("created_at_millis", d.createdAtMillis)
                }
                db.insertOrThrow("debt_records", null, values)
            }
            for (rep in snapshot.repayments) {
                val values = ContentValues().apply {
                    if (rep.id > 0L) put("id", rep.id)
                    put("debt_id", rep.debtId)
                    put("amount_minor", rep.amountMinor)
                    put("payment_method", rep.paymentMethodKey)
                    put("date_epoch_day", rep.dateEpochDay)
                    put("note", rep.note)
                    put("created_at_millis", rep.createdAtMillis)
                }
                db.insertOrThrow("debt_repayments", null, values)
            }
            for (b in snapshot.budgets) {
                val values = ContentValues().apply {
                    if (b.id > 0L) put("id", b.id)
                    if (b.categoryKey != null) put("category_key", b.categoryKey) else putNull("category_key")
                    put("limit_minor", b.limitMinor)
                }
                db.insertOrThrow("budgets", null, values)
            }
        }
    }

    fun clearAll() {
        replaceAll(FinanceSnapshot())
    }

    private fun readTransactions(db: SQLiteDatabase): List<Transaction> {
        val list = mutableListOf<Transaction>()
        db.rawQuery(
            "SELECT id, type, amount_minor, category_key, payment_method, timestamp_millis, description, recurring_rule_id, occurrence_key FROM transactions ORDER BY timestamp_millis DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val pmKey = c.getString(4)
                list.add(
                    Transaction(
                        id = c.getLong(0),
                        type = TransactionType.fromKey(c.getString(1)),
                        amountMinor = c.getLong(2),
                        categoryKey = c.getString(3),
                        paymentMethod = PaymentMethod.fromKey(pmKey),
                        timestampMillis = c.getLong(5),
                        description = c.getString(6),
                        recurringRuleId = if (c.isNull(7)) null else c.getLong(7),
                        paymentMethodKey = pmKey,
                        recurringOccurrenceKey = if (c.isNull(8)) null else c.getString(8)
                    )
                )
            }
        }
        return list
    }

    private fun readPeople(db: SQLiteDatabase): List<Person> {
        val list = mutableListOf<Person>()
        db.rawQuery(
            "SELECT id, name, phone, notes, created_at_millis FROM people ORDER BY name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Person(
                        id = c.getLong(0),
                        name = c.getString(1),
                        phone = c.getString(2),
                        notes = c.getString(3),
                        createdAtMillis = c.getLong(4)
                    )
                )
            }
        }
        return list
    }

    private fun readDebts(db: SQLiteDatabase): List<DebtRecord> {
        val list = mutableListOf<DebtRecord>()
        db.rawQuery(
            "SELECT id, person_id, direction, principal_minor, payment_method, date_epoch_day, due_date_epoch_day, reminder_days_csv, notes, created_at_millis FROM debt_records ORDER BY date_epoch_day DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val pmKey = c.getString(4)
                val csv = c.getString(7) ?: ""
                val days = csv.split(",").mapNotNull { it.trim().toIntOrNull() }
                list.add(
                    DebtRecord(
                        id = c.getLong(0),
                        personId = c.getLong(1),
                        direction = DebtDirection.fromKey(c.getString(2)),
                        principalMinor = c.getLong(3),
                        paymentMethod = PaymentMethod.fromKey(pmKey),
                        dateEpochDay = c.getLong(5),
                        dueDateEpochDay = if (c.isNull(6)) null else c.getLong(6),
                        reminderDaysBefore = days,
                        notes = c.getString(8),
                        createdAtMillis = c.getLong(9),
                        paymentMethodKey = pmKey
                    )
                )
            }
        }
        return list
    }

    private fun readRepayments(db: SQLiteDatabase): List<DebtRepayment> {
        val list = mutableListOf<DebtRepayment>()
        db.rawQuery(
            "SELECT id, debt_id, amount_minor, payment_method, date_epoch_day, note, created_at_millis FROM debt_repayments ORDER BY date_epoch_day DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val pmKey = c.getString(3)
                list.add(
                    DebtRepayment(
                        id = c.getLong(0),
                        debtId = c.getLong(1),
                        amountMinor = c.getLong(2),
                        paymentMethod = PaymentMethod.fromKey(pmKey),
                        dateEpochDay = c.getLong(4),
                        note = c.getString(5),
                        createdAtMillis = c.getLong(6),
                        paymentMethodKey = pmKey
                    )
                )
            }
        }
        return list
    }

    private fun readRecurringRules(db: SQLiteDatabase): List<RecurringRule> {
        val list = mutableListOf<RecurringRule>()
        db.rawQuery(
            "SELECT id, title, type, amount_minor, category_key, payment_method, frequency, next_due_epoch_day, active, notes, reminder_days_before, custom_interval_days, auto_record FROM recurring_rules ORDER BY next_due_epoch_day ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val pmKey = c.getString(5)
                list.add(
                    RecurringRule(
                        id = c.getLong(0),
                        title = c.getString(1),
                        type = TransactionType.fromKey(c.getString(2)),
                        amountMinor = c.getLong(3),
                        categoryKey = c.getString(4),
                        paymentMethod = PaymentMethod.fromKey(pmKey),
                        frequency = RecurringFrequency.fromKey(c.getString(6)),
                        nextDueEpochDay = c.getLong(7),
                        active = c.getInt(8) != 0,
                        notes = c.getString(9),
                        reminderDaysBefore = c.getInt(10),
                        paymentMethodKey = pmKey,
                        customIntervalDays = c.getInt(11).coerceAtLeast(1),
                        autoRecord = c.getInt(12) != 0
                    )
                )
            }
        }
        return list
    }

    private fun readBudgets(db: SQLiteDatabase): List<Budget> {
        val list = mutableListOf<Budget>()
        db.rawQuery("SELECT id, category_key, limit_minor FROM budgets ORDER BY id ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Budget(
                        id = c.getLong(0),
                        categoryKey = if (c.isNull(1)) null else c.getString(1),
                        limitMinor = c.getLong(2)
                    )
                )
            }
        }
        return list
    }

    private fun readCustomPaymentMethods(db: SQLiteDatabase): List<CustomPaymentMethod> {
        val list = mutableListOf<CustomPaymentMethod>()
        db.rawQuery("SELECT id, name FROM custom_payment_methods ORDER BY name COLLATE NOCASE ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(CustomPaymentMethod(id = c.getLong(0), name = c.getString(1)))
            }
        }
        return list
    }

    private inline fun <T> SQLiteDatabase.inTx(block: (SQLiteDatabase) -> T): T {
        beginTransaction()
        return try {
            val result = block(this)
            setTransactionSuccessful()
            result
        } finally {
            endTransaction()
        }
    }

    companion object {
        private const val DB_NAME = "pennywise.db"
        private const val DB_VERSION = 3
    }
}
