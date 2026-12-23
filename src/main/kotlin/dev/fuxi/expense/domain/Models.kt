package dev.fuxi.expense.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

data class User(
    val id: UserId,
    val email: String,
    val fullName: String,
    val createdAt: Instant,
)

data class Account(
    val id: AccountId,
    val userId: UserId,
    val name: String,
    val type: AccountType,
    val currency: Currency,
    val openingBalance: BigDecimal,
    val currentBalance: BigDecimal,
    val createdAt: Instant,
)

data class Category(
    val id: CategoryId,
    val userId: UserId,
    val name: String,
    val isDefault: Boolean,
    val createdAt: Instant,
)

data class Transaction(
    val id: TransactionId,
    val userId: UserId,
    val accountId: AccountId,
    val categoryId: CategoryId,
    val type: TransactionType,
    val amount: BigDecimal,
    val description: String,
    val occurredOn: LocalDate,
    val createdAt: Instant,
)

data class MonthlyGoal(
    val id: MonthlyGoalId,
    val userId: UserId,
    val categoryId: CategoryId,
    val goalMonth: YearMonth,
    val limitAmount: BigDecimal,
    val createdAt: Instant,
)

data class CategoryGoalProgress(
    val categoryId: CategoryId,
    val categoryName: String,
    val limitAmount: BigDecimal,
    val spentAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val percentUsed: BigDecimal,
    val exceeded: Boolean,
)

data class FinancialSummary(
    val month: YearMonth,
    val totalIncome: BigDecimal,
    val totalExpenses: BigDecimal,
    val netCashFlow: BigDecimal,
    val accounts: List<Account>,
    val goalProgress: List<CategoryGoalProgress>,
)
