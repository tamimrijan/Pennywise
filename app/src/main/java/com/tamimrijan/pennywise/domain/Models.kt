package com.tamimrijan.pennywise.domain

enum class TransactionType(val key: String, val label: String) {
    EXPENSE("EXPENSE", "Expense"),
    INCOME("INCOME", "Income");

    companion object {
        fun fromKey(key: String): TransactionType =
            entries.firstOrNull { it.key == key } ?: EXPENSE
    }
}

enum class ExpenseCategory(val key: String, val label: String) {
    FOOD("FOOD", "Food"),
    TRANSPORTATION("TRANSPORTATION", "Transportation"),
    SHOPPING("SHOPPING", "Shopping"),
    BILLS("BILLS", "Bills"),
    MOBILE_RECHARGE("MOBILE_RECHARGE", "Mobile & Internet"),
    EDUCATION("EDUCATION", "Education"),
    HEALTHCARE("HEALTHCARE", "Healthcare"),
    ENTERTAINMENT("ENTERTAINMENT", "Entertainment"),
    GROCERIES("GROCERIES", "Groceries"),
    OTHERS("OTHERS", "Others");

    companion object {
        fun fromKey(key: String): ExpenseCategory =
            entries.firstOrNull { it.key == key } ?: OTHERS
    }
}

enum class IncomeCategory(val key: String, val label: String) {
    SALARY("SALARY", "Salary"),
    BONUS("BONUS", "Bonus"),
    FREELANCE("FREELANCE", "Freelance"),
    BUSINESS("BUSINESS", "Business"),
    INVESTMENT("INVESTMENT", "Investment"),
    GIFT("GIFT", "Gift"),
    OTHERS("OTHERS", "Others");

    companion object {
        fun fromKey(key: String): IncomeCategory =
            entries.firstOrNull { it.key == key } ?: OTHERS
    }
}

enum class PaymentMethod(val key: String, val label: String, val shortLabel: String) {
    CASH("CASH", "Cash", "Cash"),
    BKASH("BKASH", "bKash", "bKash"),
    NAGAD("NAGAD", "Nagad", "Nagad"),
    ROCKET("ROCKET", "Rocket", "Rocket"),
    BANK_ACCOUNT("BANK_ACCOUNT", "Bank Account", "Bank"),
    CARD("CARD", "Debit/Credit Card", "Card"),
    MOBILE_RECHARGE("MOBILE_RECHARGE", "Mobile Recharge", "Recharge");

    companion object {
        fun fromKey(key: String): PaymentMethod =
            entries.firstOrNull { it.key == key } ?: CASH

        fun findBuiltIn(key: String): PaymentMethod? =
            entries.firstOrNull { it.key == key }
    }
}

data class CustomPaymentMethod(
    val id: Long = 0L,
    val name: String
) {
    val key: String get() = "CUSTOM:${name.trim()}"
}

object PaymentMethodRegistry {
    fun labelOf(key: String): String {
        PaymentMethod.findBuiltIn(key)?.let { return it.label }
        return key.removePrefix("CUSTOM:").ifBlank { "Cash" }
    }

    fun shortLabelOf(key: String): String {
        PaymentMethod.findBuiltIn(key)?.let { return it.shortLabel }
        val clean = key.removePrefix("CUSTOM:").ifBlank { "Cash" }
        return if (clean.length <= 12) clean else clean.take(11) + "…"
    }

    fun allOptions(customMethods: List<CustomPaymentMethod>): List<Pair<String, String>> {
        val builtIn = PaymentMethod.entries.map { it.key to it.label }
        val custom = customMethods.map { it.key to it.name }
        return builtIn + custom
    }
}

enum class DebtDirection(val key: String, val label: String) {
    LENT("LENT", "Lent"),
    BORROWED("BORROWED", "Borrowed");

    companion object {
        fun fromKey(key: String): DebtDirection =
            entries.firstOrNull { it.key == key } ?: LENT
    }
}

enum class DebtStatus(val label: String) {
    ACTIVE("Active"),
    PARTIAL("Partially Paid"),
    OVERDUE("Overdue"),
    SETTLED("Settled")
}

enum class RecurringFrequency(val key: String, val label: String) {
    DAILY("DAILY", "Daily"),
    WEEKLY("WEEKLY", "Weekly"),
    MONTHLY("MONTHLY", "Monthly"),
    YEARLY("YEARLY", "Yearly"),
    CUSTOM("CUSTOM", "Custom");

    companion object {
        fun fromKey(key: String): RecurringFrequency =
            entries.firstOrNull { it.key == key } ?: MONTHLY
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class Transaction(
    val id: Long = 0L,
    val type: TransactionType,
    val amountMinor: Long,
    val categoryKey: String,
    val paymentMethod: PaymentMethod,
    val timestampMillis: Long,
    val description: String = "",
    val recurringRuleId: Long? = null,
    val paymentMethodKey: String = paymentMethod.key,
    val recurringOccurrenceKey: String? = null
) {
    val categoryLabel: String
        get() = when (type) {
            TransactionType.EXPENSE -> ExpenseCategory.fromKey(categoryKey).label
            TransactionType.INCOME -> IncomeCategory.fromKey(categoryKey).label
        }

    val paymentMethodLabel: String
        get() = PaymentMethodRegistry.labelOf(paymentMethodKey)

    val paymentMethodShortLabel: String
        get() = PaymentMethodRegistry.shortLabelOf(paymentMethodKey)
}

data class Person(
    val id: Long = 0L,
    val name: String,
    val phone: String = "",
    val notes: String = "",
    val createdAtMillis: Long = 0L
)

data class DebtRecord(
    val id: Long = 0L,
    val personId: Long,
    val direction: DebtDirection,
    val principalMinor: Long,
    val paymentMethod: PaymentMethod,
    val dateEpochDay: Long,
    val dueDateEpochDay: Long?,
    val reminderDaysBefore: List<Int> = listOf(3, 1),
    val notes: String = "",
    val createdAtMillis: Long = 0L,
    val paymentMethodKey: String = paymentMethod.key
) {
    val paymentMethodLabel: String
        get() = PaymentMethodRegistry.labelOf(paymentMethodKey)
}

data class DebtRepayment(
    val id: Long = 0L,
    val debtId: Long,
    val amountMinor: Long,
    val paymentMethod: PaymentMethod,
    val dateEpochDay: Long,
    val note: String = "",
    val createdAtMillis: Long = 0L,
    val paymentMethodKey: String = paymentMethod.key
) {
    val paymentMethodShortLabel: String
        get() = PaymentMethodRegistry.shortLabelOf(paymentMethodKey)
}

data class RecurringRule(
    val id: Long = 0L,
    val title: String,
    val type: TransactionType,
    val amountMinor: Long,
    val categoryKey: String,
    val paymentMethod: PaymentMethod,
    val frequency: RecurringFrequency,
    val nextDueEpochDay: Long,
    val active: Boolean = true,
    val notes: String = "",
    val reminderDaysBefore: Int = 1,
    val paymentMethodKey: String = paymentMethod.key,
    val customIntervalDays: Int = 14,
    val autoRecord: Boolean = true
) {
    val paymentMethodLabel: String
        get() = PaymentMethodRegistry.labelOf(paymentMethodKey)

    val scheduleLabel: String
        get() = if (frequency == RecurringFrequency.CUSTOM) {
            val days = customIntervalDays.coerceAtLeast(1)
            if (days == 1) "Every day" else "Every $days days"
        } else {
            frequency.label
        }
}

data class Budget(
    val id: Long = 0L,
    val categoryKey: String?, // null = overall monthly budget
    val limitMinor: Long
)

data class Settings(
    val currencySymbol: String = "৳",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val defaultPaymentMethod: PaymentMethod = PaymentMethod.CASH,
    val remindersEnabled: Boolean = true,
    val defaultReminderDays: List<Int> = listOf(3, 1),
    val customReminderDays: Int = 5,
    val overdueRemindersEnabled: Boolean = true,
    val budgetAlertsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val onboardingCompleted: Boolean = false,
    val lastExpenseCategoryKey: String = ExpenseCategory.FOOD.key,
    val lastIncomeCategoryKey: String = IncomeCategory.SALARY.key,
    val lastPaymentMethodKey: String = PaymentMethod.CASH.key
)

data class FinanceSnapshot(
    val transactions: List<Transaction> = emptyList(),
    val people: List<Person> = emptyList(),
    val debts: List<DebtRecord> = emptyList(),
    val repayments: List<DebtRepayment> = emptyList(),
    val recurringRules: List<RecurringRule> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val customPaymentMethods: List<CustomPaymentMethod> = emptyList()
)
