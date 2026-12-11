package com.tamimrijan.pennywise.domain

/**
 * Pure Kotlin JSON backup serializer/deserializer with zero Android or reflection dependencies.
 * Backward compatible with schema v1 backups while persisting custom payment methods and v2 settings.
 */
object BackupCodec {
    const val SCHEMA_VERSION = 3

    fun encode(snapshot: FinanceSnapshot, settings: Settings, exportedAtMillis: Long): String {
        val sb = StringBuilder(4096)
        sb.append("{\n")
        sb.append("  \"schemaVersion\": $SCHEMA_VERSION,\n")
        sb.append("  \"exportedAtMillis\": $exportedAtMillis,\n")
        sb.append("  \"settings\": {\n")
        sb.append("    \"currencySymbol\": ${q(settings.currencySymbol)},\n")
        sb.append("    \"themeMode\": ${q(settings.themeMode.key)},\n")
        sb.append("    \"dynamicColor\": ${settings.dynamicColor},\n")
        sb.append("    \"defaultPaymentMethod\": ${q(settings.defaultPaymentMethod.key)},\n")
        sb.append("    \"remindersEnabled\": ${settings.remindersEnabled},\n")
        sb.append("    \"defaultReminderDays\": [${settings.defaultReminderDays.joinToString(",")}],\n")
        sb.append("    \"customReminderDays\": ${settings.customReminderDays},\n")
        sb.append("    \"overdueRemindersEnabled\": ${settings.overdueRemindersEnabled},\n")
        sb.append("    \"budgetAlertsEnabled\": ${settings.budgetAlertsEnabled},\n")
        sb.append("    \"recurringRemindersEnabled\": ${settings.recurringRemindersEnabled},\n")
        sb.append("    \"reminderHour\": ${settings.reminderHour},\n")
        sb.append("    \"reminderMinute\": ${settings.reminderMinute}\n")
        sb.append("  },\n")

        sb.append("  \"customPaymentMethods\": [\n")
        snapshot.customPaymentMethods.forEachIndexed { idx, cm ->
            sb.append("    {\"id\":${cm.id},\"name\":${q(cm.name)}}")
            if (idx < snapshot.customPaymentMethods.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")

        sb.append("  \"transactions\": [\n")
        snapshot.transactions.forEachIndexed { idx, tx ->
            val occKey = if (tx.recurringOccurrenceKey != null) q(tx.recurringOccurrenceKey) else "null"
            sb.append("    {\"id\":${tx.id},\"type\":${q(tx.type.key)},\"amountMinor\":${tx.amountMinor},\"categoryKey\":${q(tx.categoryKey)},\"paymentMethod\":${q(tx.paymentMethodKey)},\"timestampMillis\":${tx.timestampMillis},\"description\":${q(tx.description)},\"recurringRuleId\":${tx.recurringRuleId ?: "null"},\"recurringOccurrenceKey\":$occKey}")
            if (idx < snapshot.transactions.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")

        sb.append("  \"people\": [\n")
        snapshot.people.forEachIndexed { idx, p ->
            sb.append("    {\"id\":${p.id},\"name\":${q(p.name)},\"phone\":${q(p.phone)},\"notes\":${q(p.notes)},\"createdAtMillis\":${p.createdAtMillis}}")
            if (idx < snapshot.people.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")

        sb.append("  \"debts\": [\n")
        snapshot.debts.forEachIndexed { idx, d ->
            sb.append("    {\"id\":${d.id},\"personId\":${d.personId},\"direction\":${q(d.direction.key)},\"principalMinor\":${d.principalMinor},\"paymentMethod\":${q(d.paymentMethodKey)},\"dateEpochDay\":${d.dateEpochDay},\"dueDateEpochDay\":${d.dueDateEpochDay ?: "null"},\"reminderDaysBefore\":[${d.reminderDaysBefore.joinToString(",")}],\"notes\":${q(d.notes)},\"createdAtMillis\":${d.createdAtMillis}}")
            if (idx < snapshot.debts.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")

        sb.append("  \"repayments\": [\n")
        snapshot.repayments.forEachIndexed { idx, r ->
            sb.append("    {\"id\":${r.id},\"debtId\":${r.debtId},\"amountMinor\":${r.amountMinor},\"paymentMethod\":${q(r.paymentMethodKey)},\"dateEpochDay\":${r.dateEpochDay},\"note\":${q(r.note)},\"createdAtMillis\":${r.createdAtMillis}}")
            if (idx < snapshot.repayments.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")

        sb.append("  \"recurringRules\": [\n")
        snapshot.recurringRules.forEachIndexed { idx, r ->
            sb.append("    {\"id\":${r.id},\"title\":${q(r.title)},\"type\":${q(r.type.key)},\"amountMinor\":${r.amountMinor},\"categoryKey\":${q(r.categoryKey)},\"paymentMethod\":${q(r.paymentMethodKey)},\"frequency\":${q(r.frequency.key)},\"nextDueEpochDay\":${r.nextDueEpochDay},\"active\":${r.active},\"notes\":${q(r.notes)},\"reminderDaysBefore\":${r.reminderDaysBefore},\"customIntervalDays\":${r.customIntervalDays},\"autoRecord\":${r.autoRecord}}")
            if (idx < snapshot.recurringRules.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")

        sb.append("  \"budgets\": [\n")
        snapshot.budgets.forEachIndexed { idx, b ->
            val cat = if (b.categoryKey == null) "null" else q(b.categoryKey)
            sb.append("    {\"id\":${b.id},\"categoryKey\":$cat,\"limitMinor\":${b.limitMinor}}")
            if (idx < snapshot.budgets.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ]\n")
        sb.append("}")
        return sb.toString()
    }

    data class DecodedBackup(
        val snapshot: FinanceSnapshot,
        val settings: Settings?
    )

    fun decode(json: String): Result<DecodedBackup> = runCatching {
        val root = JsonParser(json).parseObject()
        val version = (root["schemaVersion"] as? Number)?.toInt()
            ?: error("Missing schemaVersion in backup file.")
        if (version < 1) {
            error("Invalid backup schema version ($version).")
        }
        if (version > SCHEMA_VERSION) {
            error("Backup file was created by a newer Pennywise version (schema v$version).")
        }
        val hasKnownSection = listOf("transactions", "people", "debts", "recurringRules", "budgets").any {
            root[it] is List<*>
        }
        if (!hasKnownSection) {
            error("This file doesn't look like a Pennywise backup.")
        }

        val settingsObj = root["settings"] as? Map<*, *>
        val settings = settingsObj?.let { s ->
            Settings(
                currencySymbol = s.str("currencySymbol") ?: "৳",
                themeMode = ThemeMode.fromKey(s.str("themeMode") ?: "SYSTEM"),
                dynamicColor = s.bool("dynamicColor") ?: false,
                defaultPaymentMethod = PaymentMethod.fromKey(s.str("defaultPaymentMethod") ?: "CASH"),
                remindersEnabled = s.bool("remindersEnabled") ?: true,
                defaultReminderDays = s.intList("defaultReminderDays").ifEmpty { listOf(3, 1) },
                customReminderDays = s.int("customReminderDays") ?: 5,
                overdueRemindersEnabled = s.bool("overdueRemindersEnabled") ?: true,
                budgetAlertsEnabled = s.bool("budgetAlertsEnabled") ?: true,
                recurringRemindersEnabled = s.bool("recurringRemindersEnabled") ?: true,
                reminderHour = s.int("reminderHour") ?: 9,
                reminderMinute = s.int("reminderMinute") ?: 0
            )
        }

        val customMethods = root.objList("customPaymentMethods").map { o ->
            CustomPaymentMethod(
                id = o.long("id") ?: 0L,
                name = o.str("name") ?: "Custom"
            )
        }

        val transactions = root.objList("transactions").map { o ->
            val pmKey = o.str("paymentMethod") ?: "CASH"
            Transaction(
                id = o.long("id") ?: 0L,
                type = TransactionType.fromKey(o.str("type") ?: "EXPENSE"),
                amountMinor = o.long("amountMinor") ?: 0L,
                categoryKey = o.str("categoryKey") ?: "OTHERS",
                paymentMethod = PaymentMethod.fromKey(pmKey),
                timestampMillis = o.long("timestampMillis") ?: 0L,
                description = o.str("description") ?: "",
                recurringRuleId = o.long("recurringRuleId"),
                paymentMethodKey = pmKey,
                recurringOccurrenceKey = o.str("recurringOccurrenceKey")
            )
        }

        val people = root.objList("people").map { o ->
            Person(
                id = o.long("id") ?: 0L,
                name = o.str("name") ?: "Unknown",
                phone = o.str("phone") ?: "",
                notes = o.str("notes") ?: "",
                createdAtMillis = o.long("createdAtMillis") ?: 0L
            )
        }

        val debts = root.objList("debts").map { o ->
            val pmKey = o.str("paymentMethod") ?: "CASH"
            DebtRecord(
                id = o.long("id") ?: 0L,
                personId = o.long("personId") ?: 0L,
                direction = DebtDirection.fromKey(o.str("direction") ?: "LENT"),
                principalMinor = o.long("principalMinor") ?: 0L,
                paymentMethod = PaymentMethod.fromKey(pmKey),
                dateEpochDay = o.long("dateEpochDay") ?: 0L,
                dueDateEpochDay = o.long("dueDateEpochDay"),
                reminderDaysBefore = o.intList("reminderDaysBefore"),
                notes = o.str("notes") ?: "",
                createdAtMillis = o.long("createdAtMillis") ?: 0L,
                paymentMethodKey = pmKey
            )
        }

        val repayments = root.objList("repayments").map { o ->
            val pmKey = o.str("paymentMethod") ?: "CASH"
            DebtRepayment(
                id = o.long("id") ?: 0L,
                debtId = o.long("debtId") ?: 0L,
                amountMinor = o.long("amountMinor") ?: 0L,
                paymentMethod = PaymentMethod.fromKey(pmKey),
                dateEpochDay = o.long("dateEpochDay") ?: 0L,
                note = o.str("note") ?: "",
                createdAtMillis = o.long("createdAtMillis") ?: 0L,
                paymentMethodKey = pmKey
            )
        }

        val recurringRules = root.objList("recurringRules").map { o ->
            val pmKey = o.str("paymentMethod") ?: "CASH"
            RecurringRule(
                id = o.long("id") ?: 0L,
                title = o.str("title") ?: "",
                type = TransactionType.fromKey(o.str("type") ?: "EXPENSE"),
                amountMinor = o.long("amountMinor") ?: 0L,
                categoryKey = o.str("categoryKey") ?: "OTHERS",
                paymentMethod = PaymentMethod.fromKey(pmKey),
                frequency = RecurringFrequency.fromKey(o.str("frequency") ?: "MONTHLY"),
                nextDueEpochDay = o.long("nextDueEpochDay") ?: 0L,
                active = o.bool("active") ?: true,
                notes = o.str("notes") ?: "",
                reminderDaysBefore = o.int("reminderDaysBefore") ?: 1,
                paymentMethodKey = pmKey,
                customIntervalDays = (o.int("customIntervalDays") ?: 14).coerceAtLeast(1),
                autoRecord = o.bool("autoRecord") ?: true
            )
        }

        val budgets = root.objList("budgets").map { o ->
            Budget(
                id = o.long("id") ?: 0L,
                categoryKey = o.str("categoryKey"),
                limitMinor = o.long("limitMinor") ?: 0L
            )
        }

        val peopleIds = people.map { it.id }.toSet()
        val debtIds = debts.map { it.id }.toSet()
        val ruleIds = recurringRules.map { it.id }.toSet()

        require(transactions.all { it.amountMinor >= 0L }) { "Backup contains a negative transaction amount." }
        require(debts.all { it.principalMinor >= 0L }) { "Backup contains a negative lending/borrowing amount." }
        require(repayments.all { it.amountMinor >= 0L }) { "Backup contains a negative repayment amount." }
        require(recurringRules.all { it.amountMinor >= 0L }) { "Backup contains a negative recurring amount." }
        require(budgets.all { it.limitMinor >= 0L }) { "Backup contains a negative budget limit." }
        require(debts.all { it.personId in peopleIds }) { "Backup has a lending/borrowing record referencing a missing person." }
        require(repayments.all { it.debtId in debtIds }) { "Backup has a repayment referencing a missing lending record." }

        val sanitizedTransactions = transactions.map { tx ->
            if (tx.recurringRuleId != null && tx.recurringRuleId !in ruleIds) {
                tx.copy(recurringRuleId = null)
            } else {
                tx
            }
        }

        DecodedBackup(
            snapshot = FinanceSnapshot(
                transactions = sanitizedTransactions,
                people = people,
                debts = debts,
                repayments = repayments,
                recurringRules = recurringRules,
                budgets = budgets,
                customPaymentMethods = customMethods
            ),
            settings = settings
        )
    }

    private fun q(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c.code < 0x20) {
                    sb.append(String.format("\\u%04x", c.code))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun Map<*, *>.str(key: String): String? = this[key] as? String
    private fun Map<*, *>.long(key: String): Long? = (this[key] as? Number)?.toLong()
    private fun Map<*, *>.int(key: String): Int? = (this[key] as? Number)?.toInt()
    private fun Map<*, *>.bool(key: String): Boolean? = this[key] as? Boolean
    private fun Map<*, *>.intList(key: String): List<Int> =
        (this[key] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
    private fun Map<*, *>.objList(key: String): List<Map<*, *>> =
        (this[key] as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()

    private class JsonParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWs()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                skipWs()
                val value = parseValue()
                map[key] = value
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Expected ',' or '}' at position $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWs()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                skipWs()
                list.add(parseValue())
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Expected ',' or ']' at position $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWs()
            return when (val c = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> {
                    expectWord("true")
                    true
                }
                'f' -> {
                    expectWord("false")
                    false
                }
                'n' -> {
                    expectWord("null")
                    null
                }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '$c' at position $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) error("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isDouble = false
            if (pos < src.length && src[pos] == '.') {
                isDouble = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isDouble = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isDouble) token.toDouble() else token.toLong()
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) {
                error("Expected '$ch' at position $pos")
            }
            pos++
        }

        private fun expectWord(word: String) {
            if (!src.startsWith(word, pos)) error("Expected '$word' at position $pos")
            pos += word.length
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
