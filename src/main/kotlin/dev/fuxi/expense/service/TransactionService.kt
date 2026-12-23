package dev.fuxi.expense.service

import dev.fuxi.expense.domain.AccountId
import dev.fuxi.expense.domain.CategoryId
import dev.fuxi.expense.domain.DomainException
import dev.fuxi.expense.domain.Transaction
import dev.fuxi.expense.domain.TransactionId
import dev.fuxi.expense.domain.TransactionType
import dev.fuxi.expense.domain.UserId
import dev.fuxi.expense.persistence.entity.TransactionEntity
import dev.fuxi.expense.persistence.repository.AccountRepository
import dev.fuxi.expense.persistence.repository.CategoryRepository
import dev.fuxi.expense.persistence.repository.TransactionRepository
import jakarta.persistence.criteria.Predicate
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate

@Service
class TransactionService(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
) {
    @Transactional
    fun create(
        userId: UserId,
        accountId: AccountId,
        categoryId: CategoryId,
        type: TransactionType,
        amount: BigDecimal,
        description: String,
        occurredOn: LocalDate,
    ): Transaction {
        if (amount <= BigDecimal.ZERO) {
            throw DomainException.Validation("Transaction amount must be strictly greater than zero.")
        }
        val account =
            accountRepository.findByIdAndUserId(accountId.value, userId.value)
                ?: throw DomainException.NotFound("Account '${accountId.value}' not found.")
        categoryRepository.findByIdAndUserId(categoryId.value, userId.value)
            ?: throw DomainException.NotFound("Category '${categoryId.value}' not found.")

        val delta = if (type == TransactionType.INCOME) amount else amount.negate()
        account.currentBalance = account.currentBalance + delta
        accountRepository.save(account)

        val saved =
            transactionRepository.save(
                TransactionEntity(
                    userId = userId.value,
                    accountId = accountId.value,
                    categoryId = categoryId.value,
                    type = type,
                    amount = amount,
                    description = description.trim(),
                    occurredOn = occurredOn,
                ),
            )
        return saved.toDomain()
    }

    fun list(
        userId: UserId,
        accountId: AccountId?,
        categoryId: CategoryId?,
        type: TransactionType?,
        from: LocalDate?,
        to: LocalDate?,
        pageable: Pageable,
    ): Page<Transaction> {
        val spec =
            Specification<TransactionEntity> { root, _, cb ->
                val predicates = mutableListOf<Predicate>()
                predicates.add(cb.equal(root.get<Any>("userId"), userId.value))
                accountId?.let { predicates.add(cb.equal(root.get<Any>("accountId"), it.value)) }
                categoryId?.let { predicates.add(cb.equal(root.get<Any>("categoryId"), it.value)) }
                type?.let { predicates.add(cb.equal(root.get<TransactionType>("type"), it)) }
                from?.let { predicates.add(cb.greaterThanOrEqualTo(root.get("occurredOn"), it)) }
                to?.let { predicates.add(cb.lessThanOrEqualTo(root.get("occurredOn"), it)) }
                cb.and(*predicates.toTypedArray())
            }
        return transactionRepository.findAll(spec, pageable).map { it.toDomain() }
    }

    @Transactional
    fun delete(
        userId: UserId,
        transactionId: TransactionId,
    ) {
        val entity =
            transactionRepository.findByIdAndUserId(transactionId.value, userId.value)
                ?: throw DomainException.NotFound("Transaction '${transactionId.value}' not found.")
        val account =
            accountRepository.findByIdAndUserId(entity.accountId, userId.value)
                ?: throw DomainException.NotFound("Account '${entity.accountId}' not found.")

        val reversal = if (entity.type == TransactionType.INCOME) entity.amount.negate() else entity.amount
        account.currentBalance = account.currentBalance + reversal
        accountRepository.save(account)
        transactionRepository.delete(entity)
    }
}

fun TransactionEntity.toDomain(): Transaction =
    Transaction(
        id = TransactionId(id),
        userId = UserId(userId),
        accountId = AccountId(accountId),
        categoryId = CategoryId(categoryId),
        type = type,
        amount = amount,
        description = description,
        occurredOn = occurredOn,
        createdAt = createdAt,
    )
