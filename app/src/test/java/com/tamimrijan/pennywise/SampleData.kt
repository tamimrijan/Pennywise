package com.tamimrijan.pennywise.data

import com.tamimrijan.pennywise.domain.Budget
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtRecord
import com.tamimrijan.pennywise.domain.DebtRepayment
import com.tamimrijan.pennywise.domain.ExpenseCategory
import com.tamimrijan.pennywise.domain.FinanceSnapshot
import com.tamimrijan.pennywise.domain.IncomeCategory
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.PaymentMethod
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.RecurringFrequency
import com.tamimrijan.pennywise.domain.RecurringRule
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionType
import java.time.LocalDate

object SampleData {
    fun build(today: LocalDate = LocalDate.now()): FinanceSnapshot {
        val todayDay = today.toEpochDay()
        val now = MoneyFormat.toEpochMillis(today, 10, 30)

        val people = listOf(
            Person(1L, "Rahim Uddin", "+880 1711-223344", "Office colleague", now - 20 * 86_400_000L),
            Person(2L, "Nadia Karim", "+880 1819-556677", "University friend", now - 15 * 86_400_000L),
            Person(3L, "Tanvir Hasan", "+880 1912-889900", "Flatmate", now - 10 * 86_400_000L),
            Person(4L, "Sadia Akter", "+880 1614-334455", "Cousin", now - 5 * 86_400_000L)
        )

        val debts = listOf(
            DebtRecord(
                id = 1L,
                personId = 1L,
                direction = DebtDirection.LENT,
                principalMinor = 15_000_00L,
                paymentMethod = PaymentMethod.BKASH,
                dateEpochDay = todayDay - 18,
                dueDateEpochDay = todayDay + 3,
                reminderDaysBefore = listOf(3, 1),
                notes = "Medical bill help",
                createdAtMillis = now - 18 * 86_400_000L
            ),
            DebtRecord(
                id = 2L,
                personId = 2L,
                direction = DebtDirection.LENT,
                principalMinor = 6_000_00L,
                paymentMethod = PaymentMethod.NAGAD,
                dateEpochDay = todayDay - 25,
                dueDateEpochDay = todayDay - 2,
                reminderDaysBefore = listOf(3, 1),
                notes = "Concert tickets split",
                createdAtMillis = now - 25 * 86_400_000L
            ),
            DebtRecord(
                id = 3L,
                personId = 3L,
                direction = DebtDirection.BORROWED,
                principalMinor = 8_500_00L,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                dateEpochDay = todayDay - 9,
                dueDateEpochDay = todayDay + 5,
                reminderDaysBefore = listOf(3, 1),
                notes = "Shared apartment utility deposit",
                createdAtMillis = now - 9 * 86_400_000L
            ),
            DebtRecord(
                id = 4L,
                personId = 4L,
                direction = DebtDirection.LENT,
                principalMinor = 4_000_00L,
                paymentMethod = PaymentMethod.CASH,
                dateEpochDay = todayDay - 30,
                dueDateEpochDay = todayDay - 10,
                reminderDaysBefore = listOf(3, 1),
                notes = "Books and stationery",
                createdAtMillis = now - 30 * 86_400_000L
            )
        )

        val repayments = listOf(
            DebtRepayment(
                id = 1L,
                debtId = 1L,
                amountMinor = 5_000_00L,
                paymentMethod = PaymentMethod.BKASH,
                dateEpochDay = todayDay - 6,
                note = "First partial repayment",
                createdAtMillis = now - 6 * 86_400_000L
            ),
            DebtRepayment(
                id = 2L,
                debtId = 3L,
                amountMinor = 2_500_00L,
                paymentMethod = PaymentMethod.CASH,
                dateEpochDay = todayDay - 2,
                note = "Paid partial in cash",
                createdAtMillis = now - 2 * 86_400_000L
            ),
            DebtRepayment(
                id = 3L,
                debtId = 4L,
                amountMinor = 4_000_00L,
                paymentMethod = PaymentMethod.ROCKET,
                dateEpochDay = todayDay - 11,
                note = "Settled in full",
                createdAtMillis = now - 11 * 86_400_000L
            )
        )

        val transactions = listOf(
            Transaction(
                id = 1L,
                type = TransactionType.INCOME,
                amountMinor = 65_000_00L,
                categoryKey = IncomeCategory.SALARY.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                timestampMillis = MoneyFormat.toEpochMillis(today.withDayOfMonth(1), 10, 0),
                description = "Monthly salary"
            ),
            Transaction(
                id = 2L,
                type = TransactionType.INCOME,
                amountMinor = 12_500_00L,
                categoryKey = IncomeCategory.FREELANCE.key,
                paymentMethod = PaymentMethod.BKASH,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusDays(4), 15, 20),
                description = "UI design sprint"
            ),
            Transaction(
                id = 3L,
                type = TransactionType.EXPENSE,
                amountMinor = 14_000_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                timestampMillis = MoneyFormat.toEpochMillis(today.withDayOfMonth(2), 11, 15),
                description = "House rent & electricity"
            ),
            Transaction(
                id = 4L,
                type = TransactionType.EXPENSE,
                amountMinor = 4_850_00L,
                categoryKey = ExpenseCategory.GROCERIES.key,
                paymentMethod = PaymentMethod.CARD,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusDays(2), 18, 40),
                description = "Weekly supermarket run"
            ),
            Transaction(
                id = 5L,
                type = TransactionType.EXPENSE,
                amountMinor = 920_00L,
                categoryKey = ExpenseCategory.FOOD.key,
                paymentMethod = PaymentMethod.BKASH,
                timestampMillis = MoneyFormat.toEpochMillis(today, 13, 10),
                description = "Lunch with team"
            ),
            Transaction(
                id = 6L,
                type = TransactionType.EXPENSE,
                amountMinor = 650_00L,
                categoryKey = ExpenseCategory.TRANSPORTATION.key,
                paymentMethod = PaymentMethod.CASH,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusDays(1), 9, 25),
                description = "CNG & metro pass"
            ),
            Transaction(
                id = 7L,
                type = TransactionType.EXPENSE,
                amountMinor = 3_200_00L,
                categoryKey = ExpenseCategory.SHOPPING.key,
                paymentMethod = PaymentMethod.NAGAD,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusDays(5), 19, 0),
                description = "Running shoes"
            ),
            Transaction(
                id = 8L,
                type = TransactionType.EXPENSE,
                amountMinor = 499_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.MOBILE_RECHARGE,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusDays(3), 12, 0),
                description = "Monthly mobile data pack"
            ),
            Transaction(
                id = 9L,
                type = TransactionType.EXPENSE,
                amountMinor = 1_800_00L,
                categoryKey = ExpenseCategory.HEALTHCARE.key,
                paymentMethod = PaymentMethod.CARD,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusDays(6), 16, 30),
                description = "Pharmacy & vitamins"
            ),
            Transaction(
                id = 10L,
                type = TransactionType.EXPENSE,
                amountMinor = 1_200_00L,
                categoryKey = ExpenseCategory.ENTERTAINMENT.key,
                paymentMethod = PaymentMethod.ROCKET,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusDays(7), 20, 15),
                description = "Movie night"
            ),
            // Previous month entries for rich Month-to-Month comparison
            Transaction(
                id = 11L,
                type = TransactionType.INCOME,
                amountMinor = 65_000_00L,
                categoryKey = IncomeCategory.SALARY.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusMonths(1).withDayOfMonth(1), 10, 0),
                description = "Previous month salary"
            ),
            Transaction(
                id = 12L,
                type = TransactionType.EXPENSE,
                amountMinor = 14_000_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusMonths(1).withDayOfMonth(3), 11, 0),
                description = "Rent & utilities"
            ),
            Transaction(
                id = 13L,
                type = TransactionType.EXPENSE,
                amountMinor = 6_400_00L,
                categoryKey = ExpenseCategory.FOOD.key,
                paymentMethod = PaymentMethod.BKASH,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusMonths(1).withDayOfMonth(12), 13, 30),
                description = "Dining & daily meals"
            ),
            Transaction(
                id = 14L,
                type = TransactionType.EXPENSE,
                amountMinor = 4_200_00L,
                categoryKey = ExpenseCategory.GROCERIES.key,
                paymentMethod = PaymentMethod.CARD,
                timestampMillis = MoneyFormat.toEpochMillis(today.minusMonths(1).withDayOfMonth(18), 18, 0),
                description = "Monthly groceries"
            )
        )

        val recurring = listOf(
            RecurringRule(
                id = 1L,
                title = "Monthly Salary",
                type = TransactionType.INCOME,
                amountMinor = 65_000_00L,
                categoryKey = IncomeCategory.SALARY.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = today.plusMonths(1).withDayOfMonth(1).toEpochDay(),
                active = true,
                notes = "Main payroll"
            ),
            RecurringRule(
                id = 2L,
                title = "Apartment Rent",
                type = TransactionType.EXPENSE,
                amountMinor = 14_000_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.BANK_ACCOUNT,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = today.plusDays(4).toEpochDay(),
                active = true,
                notes = "Auto-transfer to landlord"
            ),
            RecurringRule(
                id = 3L,
                title = "Fiber Internet",
                type = TransactionType.EXPENSE,
                amountMinor = 1_200_00L,
                categoryKey = ExpenseCategory.BILLS.key,
                paymentMethod = PaymentMethod.BKASH,
                frequency = RecurringFrequency.MONTHLY,
                nextDueEpochDay = today.plusDays(6).toEpochDay(),
                active = true,
                notes = "Home broadband"
            )
        )

        val budgets = listOf(
            Budget(1L, null, 35_000_00L),
            Budget(2L, ExpenseCategory.FOOD.key, 6_000_00L),
            Budget(3L, ExpenseCategory.GROCERIES.key, 5_500_00L),
            Budget(4L, ExpenseCategory.SHOPPING.key, 3_500_00L)
        )

        return FinanceSnapshot(
            transactions = transactions,
            people = people,
            debts = debts,
            repayments = repayments,
            recurringRules = recurring,
            budgets = budgets
        )
    }
}
