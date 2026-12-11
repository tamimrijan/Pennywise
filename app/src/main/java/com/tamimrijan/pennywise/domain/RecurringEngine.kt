package com.tamimrijan.pennywise.domain

import java.time.LocalDate
import java.time.ZoneId

data class RecurringMaterializationResult(
    val generatedTransactions: List<Transaction>,
    val updatedRules: List<RecurringRule>,
    val pendingConfirmationRules: List<RecurringRule> = emptyList()
)

object RecurringEngine {
    private const val MAX_CATCHUP_OCCURRENCES = 24

    fun occurrenceKey(ruleId: Long, dueEpochDay: Long): String = "rec:$ruleId:$dueEpochDay"

    fun nextOccurrence(
        epochDay: Long,
        frequency: RecurringFrequency,
        customIntervalDays: Int = 14
    ): Long {
        val date = LocalDate.ofEpochDay(epochDay)
        val next = when (frequency) {
            RecurringFrequency.DAILY -> date.plusDays(1)
            RecurringFrequency.WEEKLY -> date.plusWeeks(1)
            RecurringFrequency.MONTHLY -> date.plusMonths(1)
            RecurringFrequency.YEARLY -> date.plusYears(1)
            RecurringFrequency.CUSTOM -> date.plusDays(customIntervalDays.coerceAtLeast(1).toLong())
        }
        return next.toEpochDay()
    }

    fun buildTransactionForOccurrence(
        rule: RecurringRule,
        dueEpochDay: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Transaction {
        val dueDate = LocalDate.ofEpochDay(dueEpochDay)
        return Transaction(
            type = rule.type,
            amountMinor = rule.amountMinor,
            categoryKey = rule.categoryKey,
            paymentMethod = rule.paymentMethod,
            timestampMillis = MoneyFormat.toEpochMillis(dueDate, hour = 9, minute = 0, zoneId = zoneId),
            description = if (rule.notes.isNotBlank()) "${rule.title} - ${rule.notes}" else rule.title,
            recurringRuleId = if (rule.id > 0L) rule.id else null,
            paymentMethodKey = rule.paymentMethodKey,
            recurringOccurrenceKey = if (rule.id > 0L) occurrenceKey(rule.id, dueEpochDay) else null
        )
    }

    /**
     * Evaluates active recurring rules whose nextDueEpochDay <= todayEpochDay:
     * - Auto-record rules generate genuine transactions with unique occurrence keys and advance nextDueEpochDay.
     * - Manual-confirmation rules are returned in [RecurringMaterializationResult.pendingConfirmationRules]
     *   without modifying Available Cash until the user confirms them.
     * - Already-posted occurrences (matched by [Transaction.recurringOccurrenceKey]) are never duplicated.
     * - Catches up missed dates safely (capped at 24 occurrences per pass).
     */
    fun materializeDueRules(
        rules: List<RecurringRule>,
        todayEpochDay: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        existingTransactions: List<Transaction> = emptyList()
    ): RecurringMaterializationResult {
        val existingKeys = existingTransactions.mapNotNull { it.recurringOccurrenceKey }.toHashSet()
        val generated = mutableListOf<Transaction>()
        val updated = mutableListOf<RecurringRule>()
        val pending = mutableListOf<RecurringRule>()

        for (rule in rules) {
            if (!rule.active || rule.nextDueEpochDay > todayEpochDay) continue
            if (!rule.autoRecord) {
                pending.add(rule)
                continue
            }

            var due = rule.nextDueEpochDay
            var count = 0
            while (due <= todayEpochDay && count < MAX_CATCHUP_OCCURRENCES) {
                val key = if (rule.id > 0L) occurrenceKey(rule.id, due) else null
                if (key == null || existingKeys.add(key)) {
                    generated.add(buildTransactionForOccurrence(rule, due, zoneId))
                }
                due = nextOccurrence(due, rule.frequency, rule.customIntervalDays)
                count++
            }
            updated.add(rule.copy(nextDueEpochDay = due))
        }

        return RecurringMaterializationResult(
            generatedTransactions = generated,
            updatedRules = updated,
            pendingConfirmationRules = pending.sortedBy { it.nextDueEpochDay }
        )
    }

    /**
     * Active rules that require user confirmation and have reached or passed their due date.
     */
    fun pendingConfirmations(
        rules: List<RecurringRule>,
        todayEpochDay: Long
    ): List<RecurringRule> = rules
        .filter { it.active && !it.autoRecord && it.nextDueEpochDay <= todayEpochDay }
        .sortedBy { it.nextDueEpochDay }

    /**
     * Records one occurrence for a rule (used when confirming a manual-confirmation rule or posting early)
     * and advances its nextDueEpochDay by one cycle. Deduplicates via occurrence key.
     */
    fun confirmSingleOccurrence(
        rule: RecurringRule,
        existingTransactions: List<Transaction> = emptyList(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): RecurringMaterializationResult {
        val due = rule.nextDueEpochDay
        val key = if (rule.id > 0L) occurrenceKey(rule.id, due) else null
        val alreadyExists = key != null && existingTransactions.any { it.recurringOccurrenceKey == key }
        val generated = if (alreadyExists) {
            emptyList()
        } else {
            listOf(buildTransactionForOccurrence(rule, due, zoneId))
        }
        val nextDue = nextOccurrence(due, rule.frequency, rule.customIntervalDays)
        return RecurringMaterializationResult(
            generatedTransactions = generated,
            updatedRules = listOf(rule.copy(nextDueEpochDay = nextDue))
        )
    }

    /**
     * Skips the next scheduled occurrence without recording any transaction.
     */
    fun skipNextOccurrence(rule: RecurringRule): RecurringRule {
        val nextDue = nextOccurrence(rule.nextDueEpochDay, rule.frequency, rule.customIntervalDays)
        return rule.copy(nextDueEpochDay = nextDue)
    }

    /**
     * Returns all active recurring rules projected to fall on dates within the given month (for Calendar view).
     */
    fun projectRulesInMonth(
        rules: List<RecurringRule>,
        year: Int,
        month: Int
    ): Map<Long, List<RecurringRule>> {
        val monthStart = LocalDate.of(year, month, 1).toEpochDay()
        val monthEnd = LocalDate.of(year, month, LocalDate.of(year, month, 1).lengthOfMonth()).toEpochDay()
        val result = mutableMapOf<Long, MutableList<RecurringRule>>()

        for (rule in rules) {
            if (!rule.active) continue
            var cursor = rule.nextDueEpochDay
            var guard = 0
            while (cursor <= monthEnd && guard < 64) {
                if (cursor >= monthStart) {
                    result.getOrPut(cursor) { mutableListOf() }.add(rule)
                }
                cursor = nextOccurrence(cursor, rule.frequency, rule.customIntervalDays)
                guard++
            }
        }
        return result
    }
}
