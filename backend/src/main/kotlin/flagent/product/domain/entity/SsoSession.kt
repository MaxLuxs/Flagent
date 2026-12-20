package flagent.product.domain.entity

import java.time.LocalDateTime

/**
 * SsoSession entity - represents active SSO session.
 */
data class SsoSession(
    val id: Long = 0,
    val tenantId: Long,
    val userId: Long,
    val providerId: Long,
    val sessionToken: String,
    val refreshToken: String? = null,
    val expiresAt: LocalDateTime,
    val refreshExpiresAt: LocalDateTime? = null,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val lastActivityAt: LocalDateTime = LocalDateTime.now()
)

data class SsoLoginAttempt(
    val id: Long = 0,
    val tenantId: Long,
    val providerId: Long,
    val userEmail: String? = null,
    val success: Boolean,
    val failureReason: String? = null,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val createdAt: LocalDateTime = LocalDateTime.now()
)

fun SsoSession.isExpired(): Boolean {
    return expiresAt.isBefore(LocalDateTime.now())
}

fun SsoSession.isRefreshExpired(): Boolean {
    return refreshExpiresAt?.isBefore(LocalDateTime.now()) ?: true
}

fun SsoSession.needsRefresh(thresholdMinutes: Long = 5): Boolean {
    return expiresAt.isBefore(LocalDateTime.now().plusMinutes(thresholdMinutes))
}
