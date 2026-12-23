package dev.fuxi.expense.persistence.entity

import dev.fuxi.expense.domain.AccountType
import dev.fuxi.expense.domain.Currency
import dev.fuxi.expense.domain.TransactionType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "users")
class UserEntity(
    @Id
    val id: UUID = UUID.randomUUID(),
    @Column(nullable = false, unique = true)
    val email: String,
    @Column(name = "password_hash", nullable = false)
    val passwordHash: String,
    @Column(name = "full_name", nullable = false)
    val fullName: String,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean = this === other || (other is UserEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

@Entity
@Table(name = "refresh_tokens")
class RefreshTokenEntity(
    @Id
    val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Column(name = "family_id", nullable = false)
    val familyId: UUID,
    @Column(name = "token_hash", nullable = false, unique = true)
    val tokenHash: String,
    @Column(name = "expires_at", nullable = false)
    val expiresAt: Instant,
    @Column(name = "revoked_at")
    var revokedAt: Instant? = null,
    @Column(name = "replaced_by_id")
    var replacedById: UUID? = null,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean = this === other || (other is RefreshTokenEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

@Entity
@Table(name = "accounts")
class AccountEntity(
    @Id
    val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Column(nullable = false)
    var name: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var type: AccountType,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var currency: Currency,
    @Column(name = "opening_balance", nullable = false, precision = 19, scale = 4)
    val openingBalance: BigDecimal,
    @Column(name = "current_balance", nullable = false, precision = 19, scale = 4)
    var currentBalance: BigDecimal,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean = this === other || (other is AccountEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

@Entity
@Table(name = "categories")
class CategoryEntity(
    @Id
    val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Column(nullable = false)
    var name: String,
    @Column(name = "is_default", nullable = false)
    val isDefault: Boolean = false,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean = this === other || (other is CategoryEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

@Entity
@Table(name = "transactions")
class TransactionEntity(
    @Id
    val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Column(name = "account_id", nullable = false)
    val accountId: UUID,
    @Column(name = "category_id", nullable = false)
    val categoryId: UUID,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val type: TransactionType,
    @Column(nullable = false, precision = 19, scale = 4)
    val amount: BigDecimal,
    @Column(nullable = false)
    val description: String,
    @Column(name = "occurred_on", nullable = false)
    val occurredOn: LocalDate,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean = this === other || (other is TransactionEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}

@Entity
@Table(name = "monthly_goals")
class MonthlyGoalEntity(
    @Id
    val id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false)
    val userId: UUID,
    @Column(name = "category_id", nullable = false)
    val categoryId: UUID,
    @Column(name = "goal_month", nullable = false, length = 7)
    val goalMonth: String,
    @Column(name = "limit_amount", nullable = false, precision = 19, scale = 4)
    var limitAmount: BigDecimal,
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean = this === other || (other is MonthlyGoalEntity && id == other.id)

    override fun hashCode(): Int = id.hashCode()
}
