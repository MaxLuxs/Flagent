package flagent.product.domain.repository

import flagent.product.domain.entity.SsoLoginAttempt
import flagent.product.domain.entity.SsoProvider
import flagent.product.domain.entity.SsoSession

/**
 * ISsoRepository - repository interface for SSO management.
 */
interface ISsoRepository {
    suspend fun createProvider(provider: SsoProvider): SsoProvider
    suspend fun findProviderById(providerId: Long): SsoProvider?
    suspend fun listProviders(tenantId: Long, includeDisabled: Boolean = false): List<SsoProvider>
    suspend fun updateProvider(provider: SsoProvider): SsoProvider
    suspend fun deleteProvider(providerId: Long)

    suspend fun createSession(session: SsoSession): SsoSession
    suspend fun findSessionByToken(sessionToken: String): SsoSession?
    suspend fun updateSession(session: SsoSession): SsoSession
    suspend fun deleteSession(sessionId: Long)
    suspend fun deleteUserSessions(userId: Long)
    suspend fun cleanupExpiredSessions(): Int

    suspend fun logLoginAttempt(attempt: SsoLoginAttempt): SsoLoginAttempt
    suspend fun getLoginAttempts(tenantId: Long, limit: Int = 100): List<SsoLoginAttempt>
    suspend fun getFailedAttempts(
        tenantId: Long,
        userEmail: String,
        minutesAgo: Int = 30
    ): List<SsoLoginAttempt>
}
