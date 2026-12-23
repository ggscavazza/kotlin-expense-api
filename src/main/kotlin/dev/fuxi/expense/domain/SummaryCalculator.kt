package dev.fuxi.expense.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

fun computeFinancialSummary(
    month: YearMonth,
    accounts: List<Account>,
    transactions: List<Transaction>,
    goals: List<MonthlyGoal>,
    categoriesById: Map<CategoryId, Category>,
): FinancialSummary {
    val income =
        transactions
            .filter { it.type == TransactionType.INCOME }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }
    val expenses =
        transactions
            .filter { it.type == TransactionType.EXPENSE }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount }

    val spentByCategory =
        transactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, tx -> acc + tx.amount } }

    val goalProgress =
        goals.map { goal ->
            val spent = spentByCategory[goal.categoryId] ?: BigDecimal.ZERO
            val remaining = goal.limitAmount - spent
            val percentUsed =
                spent
                    .multiply(BigDecimal("100"))
                    .divide(goal.limitAmount, 2, RoundingMode.HALF_UP)
            CategoryGoalProgress(
                categoryId = goal.categoryId,
                categoryName = categoriesById[goal.categoryId]?.name ?: "Unknown",
                limitAmount = goal.limitAmount,
                spentAmount = spent,
                remainingAmount = remaining,
                percentUsed = percentUsed,
                exceeded = spent > goal.limitAmount,
            )
        }

    return FinancialSummary(
        month = month,
        totalIncome = income,
        totalExpenses = expenses,
        netCashFlow = income - expenses,
        accounts = accounts,
        goalProgress = goalProgress,
    )
}
