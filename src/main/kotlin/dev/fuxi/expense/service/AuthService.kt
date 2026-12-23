package dev.fuxi.expense.service

import dev.fuxi.expense.domain.DomainException
import dev.fuxi.expense.domain.User
import dev.fuxi.expense.domain.UserId
import dev.fuxi.expense.persistence.entity.CategoryEntity
import dev.fuxi.expense.persistence.entity.RefreshTokenEntity
import dev.fuxi.expense.persistence.entity.UserEntity
import dev.fuxi.expense.persistence.repository.CategoryRepository
import dev.fuxi.expense.persistence.repository.RefreshTokenRepository
import dev.fuxi.expense.persistence.repository.UserRepository
import dev.fuxi.expense.security.JwtProperties
import dev.fuxi.expense.security.JwtService
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val user: User,
)

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val categoryRepository: CategoryRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
    private val jwtProperties: JwtProperties,
) {
    @Transactional
    fun register(
        email: String,
        password: String,
        fullName: String,
    ): AuthTokens {
        val normalizedEmail = email.trim().lowercase()
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw DomainException.Conflict("Email '$normalizedEmail' is already registered.")
        }
        val userEntity =
            userRepository.save(
                UserEntity(
                    email = normalizedEmail,
                    passwordHash = passwordEncoder.encode(password),
                    fullName = fullName.trim(),
                ),
            )
        val defaultCategories =
            DEFAULT_CATEGORIES.map { name ->
                CategoryEntity(userId = userEntity.id, name = name, isDefault = true)
            }
        categoryRepository.saveAll(defaultCategories)

        return issueSession(userEntity, familyId = UUID.randomUUID())
    }

    @Transactional
    fun login(
        email: String,
        password: String,
    ): AuthTokens {
        val normalizedEmail = email.trim().lowercase()
        val userEntity =
            userRepository.findByEmailIgnoreCase(normalizedEmail)
                ?: throw DomainException.Unauthorized("Invalid email or password.")
        if (!passwordEncoder.matches(password, userEntity.passwordHash)) {
            throw DomainException.Unauthorized("Invalid email or password.")
        }
        return issueSession(userEntity, familyId = UUID.randomUUID())
    }

    @Transactional(noRollbackFor = [DomainException.Unauthorized::class])
    fun refresh(rawRefreshToken: String): AuthTokens {
        val tokenHash = jwtService.hashRefreshToken(rawRefreshToken)
        val existing =
            refreshTokenRepository.findByTokenHash(tokenHash)
                ?: throw DomainException.Unauthorized("Invalid refresh token.")

        val now = Instant.now()
        if (existing.revokedAt != null) {
            revokeFamily(existing.familyId, now)
            throw DomainException.Unauthorized("Refresh token reuse detected. Session revoked.")
        }
        if (existing.expiresAt.isBefore(now)) {
            throw DomainException.Unauthorized("Refresh token has expired.")
        }

        val userEntity =
            userRepository.findById(existing.userId).orElse(null)
                ?: throw DomainException.Unauthorized("User no longer exists.")

        val nextRawToken = jwtService.generateOpaqueRefreshToken()
        val nextEntity =
            refreshTokenRepository.save(
                RefreshTokenEntity(
                    userId = userEntity.id,
                    familyId = existing.familyId,
                    tokenHash = jwtService.hashRefreshToken(nextRawToken),
                    expiresAt = jwtService.refreshTokenExpiresAt(now),
                ),
            )
        existing.revokedAt = now
        existing.replacedById = nextEntity.id
        refreshTokenRepository.save(existing)

        val accessToken = jwtService.generateAccessToken(UserId(userEntity.id), userEntity.email, now)
        return AuthTokens(
            accessToken = accessToken,
            refreshToken = nextRawToken,
            expiresInSeconds = jwtProperties.accessTokenTtlMinutes * 60,
            user = userEntity.toDomain(),
        )
    }

    @Transactional
    fun logout(rawRefreshToken: String) {
        val tokenHash = jwtService.hashRefreshToken(rawRefreshToken)
        val existing = refreshTokenRepository.findByTokenHash(tokenHash) ?: return
        revokeFamily(existing.familyId, Instant.now())
    }

    private fun issueSession(
        userEntity: UserEntity,
        familyId: UUID,
    ): AuthTokens {
        val now = Instant.now()
        val rawRefresh = jwtService.generateOpaqueRefreshToken()
        refreshTokenRepository.save(
            RefreshTokenEntity(
                userId = userEntity.id,
                familyId = familyId,
                tokenHash = jwtService.hashRefreshToken(rawRefresh),
                expiresAt = jwtService.refreshTokenExpiresAt(now),
            ),
        )
        val accessToken = jwtService.generateAccessToken(UserId(userEntity.id), userEntity.email, now)
        return AuthTokens(
            accessToken = accessToken,
            refreshToken = rawRefresh,
            expiresInSeconds = jwtProperties.accessTokenTtlMinutes * 60,
            user = userEntity.toDomain(),
        )
    }

    private fun revokeFamily(
        familyId: UUID,
        now: Instant,
    ) {
        val activeTokens = refreshTokenRepository.findAllByFamilyIdAndRevokedAtIsNull(familyId)
        activeTokens.forEach { it.revokedAt = now }
        refreshTokenRepository.saveAll(activeTokens)
    }

    private fun UserEntity.toDomain(): User =
        User(
            id = UserId(id),
            email = email,
            fullName = fullName,
            createdAt = createdAt,
        )

    private companion object {
        val DEFAULT_CATEGORIES = listOf("Salary", "Food", "Housing", "Transport", "Health", "General")
    }
}
