package dev.fuxi.expense.service

import dev.fuxi.expense.domain.Account
import dev.fuxi.expense.domain.AccountId
import dev.fuxi.expense.domain.AccountType
import dev.fuxi.expense.domain.Currency
import dev.fuxi.expense.domain.DomainException
import dev.fuxi.expense.domain.UserId
import dev.fuxi.expense.persistence.entity.AccountEntity
import dev.fuxi.expense.persistence.repository.AccountRepository
import dev.fuxi.expense.persistence.repository.TransactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
class AccountService(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
) {
    fun list(userId: UserId): List<Account> = accountRepository.findAllByUserIdOrderByCreatedAtAsc(userId.value).map { it.toDomain() }

    fun get(
        userId: UserId,
        accountId: AccountId,
    ): Account = findOwned(userId, accountId).toDomain()

    @Transactional
    fun create(
        userId: UserId,
        name: String,
        type: AccountType,
        currency: Currency,
        openingBalance: BigDecimal,
    ): Account {
        val normalized = name.trim()
        if (accountRepository.existsByUserIdAndNameIgnoreCase(userId.value, normalized)) {
            throw DomainException.Conflict("Account '$normalized' already exists.")
        }
        val saved =
            accountRepository.save(
                AccountEntity(
                    userId = userId.value,
                    name = normalized,
                    type = type,
                    currency = currency,
                    openingBalance = openingBalance,
                    currentBalance = openingBalance,
                ),
            )
        return saved.toDomain()
    }

    @Transactional
    fun update(
        userId: UserId,
        accountId: AccountId,
        name: String,
        type: AccountType,
        currency: Currency,
    ): Account {
        val entity = findOwned(userId, accountId)
        val normalized = name.trim()
        if (!entity.name.equals(normalized, ignoreCase = true) &&
            accountRepository.existsByUserIdAndNameIgnoreCase(userId.value, normalized)
        ) {
            throw DomainException.Conflict("Account '$normalized' already exists.")
        }
        entity.name = normalized
        entity.type = type
        entity.currency = currency
        return accountRepository.save(entity).toDomain()
    }

    @Transactional
    fun delete(
        userId: UserId,
        accountId: AccountId,
    ) {
        val entity = findOwned(userId, accountId)
        if (transactionRepository.existsByUserIdAndAccountId(userId.value, accountId.value)) {
            throw DomainException.Conflict("Cannot delete account '${entity.name}' because it has transactions.")
        }
        accountRepository.delete(entity)
    }

    private fun findOwned(
        userId: UserId,
        accountId: AccountId,
    ): AccountEntity =
        accountRepository.findByIdAndUserId(accountId.value, userId.value)
            ?: throw DomainException.NotFound("Account '${accountId.value}' not found.")
}

fun AccountEntity.toDomain(): Account =
    Account(
        id = AccountId(id),
        userId = UserId(userId),
        name = name,
        type = type,
        currency = currency,
        openingBalance = openingBalance,
        currentBalance = currentBalance,
        createdAt = createdAt,
    )
