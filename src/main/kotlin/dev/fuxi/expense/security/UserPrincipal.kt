package dev.fuxi.expense.security

import dev.fuxi.expense.domain.UserId

data class UserPrincipal(
    val userId: UserId,
    val email: String,
)
