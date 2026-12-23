package dev.fuxi.expense.security

import dev.fuxi.expense.domain.UserId
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

@Service
class JwtService(
    private val properties: JwtProperties,
) {
    private val secretKey: SecretKey by lazy {
        val digest = MessageDigest.getInstance("SHA-256").digest(properties.secret.toByteArray(StandardCharsets.UTF_8))
        Keys.hmacShaKeyFor(digest)
    }

    private val secureRandom = SecureRandom()

    fun generateAccessToken(
        userId: UserId,
        email: String,
        now: Instant = Instant.now(),
    ): String {
        val expiresAt = now.plus(properties.accessTokenTtlMinutes, ChronoUnit.MINUTES)
        return Jwts
            .builder()
            .subject(userId.value.toString())
            .claim("email", email)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))
            .signWith(secretKey)
            .compact()
    }

    fun parseAccessToken(token: String): UserPrincipal? =
        try {
            val claims =
                Jwts
                    .parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .payload
            val subject = claims.subject ?: return null
            val email = claims.get("email", String::class.java) ?: return null
            UserPrincipal(UserId(UUID.fromString(subject)), email)
        } catch (_: JwtException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    fun generateOpaqueRefreshToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun hashRefreshToken(rawToken: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(rawToken.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun refreshTokenExpiresAt(now: Instant = Instant.now()): Instant = now.plus(properties.refreshTokenTtlDays, ChronoUnit.DAYS)
}
