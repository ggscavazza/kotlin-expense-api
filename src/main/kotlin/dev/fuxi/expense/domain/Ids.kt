package dev.fuxi.expense.domain

import java.util.UUID

@JvmInline
value class UserId(
    val value: UUID,
)

@JvmInline
value class AccountId(
    val value: UUID,
)

@JvmInline
value class CategoryId(
    val value: UUID,
)

@JvmInline
value class TransactionId(
    val value: UUID,
)

@JvmInline
value class MonthlyGoalId(
    val value: UUID,
)
