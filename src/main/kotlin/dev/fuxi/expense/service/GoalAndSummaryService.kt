package dev.fuxi.expense.service

import dev.fuxi.expense.domain.CategoryId
import dev.fuxi.expense.domain.DomainException
import dev.fuxi.expense.domain.FinancialSummary
import dev.fuxi.expense.domain.MonthlyGoal
import dev.fuxi.expense.domain.MonthlyGoalId
import dev.fuxi.expense.domain.UserId
import dev.fuxi.expense.domain.computeFinancialSummary
import dev.fuxi.expense.persistence.entity.MonthlyGoalEntity
import dev.fuxi.expense.persistence.repository.AccountRepository
import dev.fuxi.expense.persistence.repository.CategoryRepository
import dev.fuxi.expense.persistence.repository.MonthlyGoalRepository
import dev.fuxi.expense.persistence.repository.TransactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.YearMonth

@Service
class GoalAndSummaryService(
    private val goalRepository: MonthlyGoalRepository,
    private val categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
) {
    @Transactional
    fun upsertGoal(
        userId: UserId,
        categoryId: CategoryId,
        month: YearMonth,
        limitAmount: BigDecimal,
    ): MonthlyGoal {
        if (limitAmount <= BigDecimal.ZERO) {
            throw DomainException.Validation("Goal limit must be strictly greater than zero.")
        }
        categoryRepository.findByIdAndUserId(categoryId.value, userId.value)
            ?: throw DomainException.NotFound("Category '${categoryId.value}' not found.")

        val monthKey = month.toString()
        val existing = goalRepository.findByUserIdAndCategoryIdAndGoalMonth(userId.value, categoryId.value, monthKey)
        val saved =
            if (existing != null) {
                existing.limitAmount = limitAmount
                goalRepository.save(existing)
            } else {
                goalRepository.save(
                    MonthlyGoalEntity(
                        userId = userId.value,
                        categoryId = categoryId.value,
                        goalMonth = monthKey,
                        limitAmount = limitAmount,
                    ),
                )
            }
        return saved.toDomain()
    }

    fun listGoals(
        userId: UserId,
        month: YearMonth,
    ): List<MonthlyGoal> = goalRepository.findAllByUserIdAndGoalMonth(userId.value, month.toString()).map { it.toDomain() }

    fun getSummary(
        userId: UserId,
        month: YearMonth,
    ): FinancialSummary {
        val accounts = accountRepository.findAllByUserIdOrderByCreatedAtAsc(userId.value).map { it.toDomain() }
        val transactions =
            transactionRepository
                .findAllByUserIdAndOccurredOnBetween(userId.value, month.atDay(1), month.atEndOfMonth())
                .map { it.toDomain() }
        val goals = goalRepository.findAllByUserIdAndGoalMonth(userId.value, month.toString()).map { it.toDomain() }
        val categoriesById =
            categoryRepository
                .findAllByUserIdOrderByNameAsc(userId.value)
                .map { it.toDomain() }
                .associateBy { it.id }

        return computeFinancialSummary(
            month = month,
            accounts = accounts,
            transactions = transactions,
            goals = goals,
            categoriesById = categoriesById,
        )
    }
}

private fun MonthlyGoalEntity.toDomain(): MonthlyGoal =
    MonthlyGoal(
        id = MonthlyGoalId(id),
        userId = UserId(userId),
        categoryId = CategoryId(categoryId),
        goalMonth = YearMonth.parse(goalMonth),
        limitAmount = limitAmount,
        createdAt = createdAt,
    )
