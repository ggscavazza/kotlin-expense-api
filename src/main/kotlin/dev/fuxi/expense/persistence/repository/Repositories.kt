package dev.fuxi.expense.persistence.repository

import dev.fuxi.expense.persistence.entity.AccountEntity
import dev.fuxi.expense.persistence.entity.CategoryEntity
import dev.fuxi.expense.persistence.entity.MonthlyGoalEntity
import dev.fuxi.expense.persistence.entity.RefreshTokenEntity
import dev.fuxi.expense.persistence.entity.TransactionEntity
import dev.fuxi.expense.persistence.entity.UserEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import java.time.LocalDate
import java.util.UUID

interface UserRepository : JpaRepository<UserEntity, UUID> {
    fun findByEmailIgnoreCase(email: String): UserEntity?

    fun existsByEmailIgnoreCase(email: String): Boolean
}

interface RefreshTokenRepository : JpaRepository<RefreshTokenEntity, UUID> {
    fun findByTokenHash(tokenHash: String): RefreshTokenEntity?

    fun findAllByFamilyIdAndRevokedAtIsNull(familyId: UUID): List<RefreshTokenEntity>
}

interface AccountRepository : JpaRepository<AccountEntity, UUID> {
    fun findAllByUserIdOrderByCreatedAtAsc(userId: UUID): List<AccountEntity>

    fun findByIdAndUserId(
        id: UUID,
        userId: UUID,
    ): AccountEntity?

    fun existsByUserIdAndNameIgnoreCase(
        userId: UUID,
        name: String,
    ): Boolean
}

interface CategoryRepository : JpaRepository<CategoryEntity, UUID> {
    fun findAllByUserIdOrderByNameAsc(userId: UUID): List<CategoryEntity>

    fun findByIdAndUserId(
        id: UUID,
        userId: UUID,
    ): CategoryEntity?

    fun existsByUserIdAndNameIgnoreCase(
        userId: UUID,
        name: String,
    ): Boolean
}

interface TransactionRepository :
    JpaRepository<TransactionEntity, UUID>,
    JpaSpecificationExecutor<TransactionEntity> {
    fun findByIdAndUserId(
        id: UUID,
        userId: UUID,
    ): TransactionEntity?

    fun existsByUserIdAndAccountId(
        userId: UUID,
        accountId: UUID,
    ): Boolean

    fun existsByUserIdAndCategoryId(
        userId: UUID,
        categoryId: UUID,
    ): Boolean

    fun findAllByUserIdAndOccurredOnBetween(
        userId: UUID,
        start: LocalDate,
        end: LocalDate,
    ): List<TransactionEntity>
}

interface MonthlyGoalRepository : JpaRepository<MonthlyGoalEntity, UUID> {
    fun findByUserIdAndCategoryIdAndGoalMonth(
        userId: UUID,
        categoryId: UUID,
        goalMonth: String,
    ): MonthlyGoalEntity?

    fun findAllByUserIdAndGoalMonth(
        userId: UUID,
        goalMonth: String,
    ): List<MonthlyGoalEntity>
}
