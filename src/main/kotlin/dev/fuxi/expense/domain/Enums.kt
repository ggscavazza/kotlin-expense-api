package dev.fuxi.expense.domain

enum class Currency {
    BRL,
    EUR,
    GBP,
    USD,
}

enum class AccountType {
    CHECKING,
    SAVINGS,
    CREDIT_CARD,
    CASH,
}

enum class TransactionType {
    INCOME,
    EXPENSE,
}
