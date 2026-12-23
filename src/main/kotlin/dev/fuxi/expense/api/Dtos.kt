package dev.fuxi.expense.api

import dev.fuxi.expense.domain.Account
import dev.fuxi.expense.domain.AccountType
import dev.fuxi.expense.domain.Category
import dev.fuxi.expense.domain.CategoryGoalProgress
import dev.fuxi.expense.domain.Currency
import dev.fuxi.expense.domain.FinancialSummary
import dev.fuxi.expense.domain.MonthlyGoal
import dev.fuxi.expense.domain.Transaction
import dev.fuxi.expense.domain.TransactionType
import dev.fuxi.expense.service.AuthTokens
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class RegisterRequest(
    @field:Email @field:NotBlank val email: String,
    @field:Size(min = 8, max = 72) val password: String,
    @field:NotBlank @field:Size(max = 120) val fullName: String,
)

data class LoginRequest(
    @field:Email @field:NotBlank val email: String,
    @field:NotBlank val password: String,
)

data class RefreshRequest(
    @field:NotBlank val refreshToken: String,
)

data class UserResponse(
    val id: UUID,
    val email: String,
    val fullName: String,
)

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresInSeconds: Long,
    val user: UserResponse,
)

fun AuthTokens.toResponse(): AuthResponse =
    AuthResponse(
        accessToken = accessToken,
        refreshToken = refreshToken,
        tokenType = "Bearer",
        expiresInSeconds = expiresInSeconds,
        user = UserResponse(user.id.value, user.email, user.fullName),
    )

data class AccountRequest(
    @field:NotBlank @field:Size(max = 100) val name: String,
    val type: AccountType,
    val currency: Currency,
    val openingBalance: BigDecimal = BigDecimal.ZERO,
)

data class AccountResponse(
    val id: UUID,
    val name: String,
    val type: AccountType,
    val currency: Currency,
    val openingBalance: BigDecimal,
    val currentBalance: BigDecimal,
)

fun Account.toResponse(): AccountResponse = AccountResponse(id.value, name, type, currency, openingBalance, currentBalance)

data class CategoryRequest(
    @field:NotBlank @field:Size(max = 80) val name: String,
)

data class CategoryResponse(
    val id: UUID,
    val name: String,
    val isDefault: Boolean,
)

fun Category.toResponse(): CategoryResponse = CategoryResponse(id.value, name, isDefault)

data class TransactionRequest(
    val accountId: UUID,
    val categoryId: UUID,
    val type: TransactionType,
    @field:DecimalMin(value = "0.0", inclusive = false) val amount: BigDecimal,
    @field:NotBlank @field:Size(max = 255) val description: String,
    val occurredOn: LocalDate,
)

data class TransactionResponse(
    val id: UUID,
    val accountId: UUID,
    val categoryId: UUID,
    val type: TransactionType,
    val amount: BigDecimal,
    val description: String,
    val occurredOn: LocalDate,
)

fun Transaction.toResponse(): TransactionResponse =
    TransactionResponse(id.value, accountId.value, categoryId.value, type, amount, description, occurredOn)

data class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

data class GoalRequest(
    val categoryId: UUID,
    @field:NotBlank val month: String,
    @field:DecimalMin(value = "0.0", inclusive = false) val limitAmount: BigDecimal,
)

data class GoalResponse(
    val id: UUID,
    val categoryId: UUID,
    val month: String,
    val limitAmount: BigDecimal,
)

fun MonthlyGoal.toResponse(): GoalResponse = GoalResponse(id.value, categoryId.value, goalMonth.toString(), limitAmount)

data class GoalProgressResponse(
    val categoryId: UUID,
    val categoryName: String,
    val limit: BigDecimal,
    val spent: BigDecimal,
    val remaining: BigDecimal,
    val percentUsed: BigDecimal,
    val exceeded: Boolean,
)

fun CategoryGoalProgress.toResponse(): GoalProgressResponse =
    GoalProgressResponse(
        categoryId.value,
        categoryName,
        limitAmount,
        spentAmount,
        remainingAmount,
        percentUsed,
        exceeded,
    )

data class SummaryResponse(
    val month: String,
    val totalIncome: BigDecimal,
    val totalExpenses: BigDecimal,
    val netCashFlow: BigDecimal,
    val accounts: List<AccountResponse>,
    val goals: List<GoalProgressResponse>,
)

fun FinancialSummary.toResponse(): SummaryResponse =
    SummaryResponse(
        month = month.toString(),
        totalIncome = totalIncome,
        totalExpenses = totalExpenses,
        netCashFlow = netCashFlow,
        accounts = accounts.map { it.toResponse() },
        goals = goalProgress.map { it.toResponse() },
    )
