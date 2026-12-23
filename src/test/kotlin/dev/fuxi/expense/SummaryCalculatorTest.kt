package dev.fuxi.expense

import dev.fuxi.expense.domain.Account
import dev.fuxi.expense.domain.AccountId
import dev.fuxi.expense.domain.AccountType
import dev.fuxi.expense.domain.Category
import dev.fuxi.expense.domain.CategoryId
import dev.fuxi.expense.domain.Currency
import dev.fuxi.expense.domain.MonthlyGoal
import dev.fuxi.expense.domain.MonthlyGoalId
import dev.fuxi.expense.domain.Transaction
import dev.fuxi.expense.domain.TransactionId
import dev.fuxi.expense.domain.TransactionType
import dev.fuxi.expense.domain.UserId
import dev.fuxi.expense.domain.computeFinancialSummary
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class SummaryCalculatorTest {
    private val userId = UserId(UUID.randomUUID())
    private val accountId = AccountId(UUID.randomUUID())
    private val food = Category(CategoryId(UUID.randomUUID()), userId, "Food", true, Instant.EPOCH)
    private val transport = Category(CategoryId(UUID.randomUUID()), userId, "Transport", true, Instant.EPOCH)
    private val salary = Category(CategoryId(UUID.randomUUID()), userId, "Salary", true, Instant.EPOCH)
    private val month = YearMonth.of(2026, 12)

    private fun tx(
        category: Category,
        type: TransactionType,
        amount: String,
    ) = Transaction(
        TransactionId(UUID.randomUUID()),
        userId,
        accountId,
        category.id,
        type,
        BigDecimal(amount),
        "test",
        LocalDate.of(2026, 12, 10),
        Instant.EPOCH,
    )

    private fun goal(
        category: Category,
        limit: String,
    ) = MonthlyGoal(MonthlyGoalId(UUID.randomUUID()), userId, category.id, month, BigDecimal(limit), Instant.EPOCH)

    private val account =
        Account(accountId, userId, "Main", AccountType.CHECKING, Currency.BRL, BigDecimal("0"), BigDecimal("0"), Instant.EPOCH)

    @Test
    fun `computes exact income, expenses, and net cash flow without floating point drift`() {
        val summary =
            computeFinancialSummary(
                month = month,
                accounts = listOf(account),
                transactions =
                    listOf(
                        tx(salary, TransactionType.INCOME, "0.10"),
                        tx(salary, TransactionType.INCOME, "0.20"),
                        tx(food, TransactionType.EXPENSE, "0.05"),
                    ),
                goals = emptyList(),
                categoriesById = emptyMap(),
            )

        assertEquals(0, BigDecimal("0.30").compareTo(summary.totalIncome))
        assertEquals(0, BigDecimal("0.05").compareTo(summary.totalExpenses))
        assertEquals(0, BigDecimal("0.25").compareTo(summary.netCashFlow))
    }

    @Test
    fun `reports goal progress, remaining amount, percentage, and exceeded flag per category`() {
        val categories = listOf(food, transport).associateBy { it.id }
        val summary =
            computeFinancialSummary(
                month = month,
                accounts = listOf(account),
                transactions =
                    listOf(
                        tx(food, TransactionType.EXPENSE, "300.00"),
                        tx(food, TransactionType.EXPENSE, "250.00"),
                        tx(transport, TransactionType.EXPENSE, "50.00"),
                    ),
                goals = listOf(goal(food, "500.00"), goal(transport, "200.00")),
                categoriesById = categories,
            )

        val foodProgress = summary.goalProgress.single { it.categoryId == food.id }
        assertEquals("Food", foodProgress.categoryName)
        assertEquals(0, BigDecimal("550.00").compareTo(foodProgress.spentAmount))
        assertEquals(0, BigDecimal("-50.00").compareTo(foodProgress.remainingAmount))
        assertEquals(0, BigDecimal("110.00").compareTo(foodProgress.percentUsed))
        assertTrue(foodProgress.exceeded)

        val transportProgress = summary.goalProgress.single { it.categoryId == transport.id }
        assertEquals(0, BigDecimal("25.00").compareTo(transportProgress.percentUsed))
        assertFalse(transportProgress.exceeded)
    }

    @Test
    fun `goal with no spending reports zero usage`() {
        val summary =
            computeFinancialSummary(
                month = month,
                accounts = emptyList(),
                transactions = emptyList(),
                goals = listOf(goal(food, "100.00")),
                categoriesById = mapOf(food.id to food),
            )

        val progress = summary.goalProgress.single()
        assertEquals(0, BigDecimal.ZERO.compareTo(progress.spentAmount))
        assertEquals(0, BigDecimal("100.00").compareTo(progress.remainingAmount))
        assertEquals(0, BigDecimal.ZERO.compareTo(progress.percentUsed))
        assertFalse(progress.exceeded)
    }
}
