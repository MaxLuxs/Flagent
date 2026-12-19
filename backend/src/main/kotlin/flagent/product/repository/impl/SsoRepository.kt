package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.*
import flagent.product.domain.repository.ISsoRepository
import flagent.product.repository.tables.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import java.time.LocalDateTime

/**
 * SsoRepository - implementation of SSO repository in enterprise.
 */
class SsoRepository(
    private val context: EnterpriseBackendContext
) : ISsoRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        context.runTransactionSuspend { block() }

    override suspend fun createProvider(provider: SsoProvider): SsoProvider = dbQuery {
        val id = SsoProviders.insert { stmt ->
            stmt[SsoProviders.tenantId] = provider.tenantId
            stmt[SsoProviders.name] = provider.name
            stmt[SsoProviders.type] = provider.type.name
            stmt[SsoProviders.enabled] = provider.enabled
            stmt[SsoProviders.metadata] = serializeMetadata(provider.metadata)
            stmt[SsoProviders.createdAt] = provider.createdAt
            stmt[SsoProviders.updatedAt] = provider.updatedAt
        }[SsoProviders.id].value
        provider.copy(id = id)
    }

    override suspend fun findProviderById(providerId: Long): SsoProvider? = dbQuery {
        SsoProviders.selectAll().where { SsoProviders.id eq providerId }.map { it.toSsoProvider() }.singleOrNull()
    }

    override suspend fun listProviders(tenantId: Long, includeDisabled: Boolean): List<SsoProvider> = dbQuery {
        val query = if (includeDisabled) {
            SsoProviders.selectAll().where { SsoProviders.tenantId eq tenantId }
        } else {
            SsoProviders.selectAll().where { (SsoProviders.tenantId eq tenantId) and (SsoProviders.enabled eq true) }
        }
        query.map { it.toSsoProvider() }
    }

    override suspend fun updateProvider(provider: SsoProvider): SsoProvider = dbQuery {
        SsoProviders.update({ SsoProviders.id eq provider.id }) { stmt ->
            stmt[SsoProviders.name] = provider.name
            stmt[SsoProviders.type] = provider.type.name
            stmt[SsoProviders.enabled] = provider.enabled
            stmt[SsoProviders.metadata] = serializeMetadata(provider.metadata)
            stmt[SsoProviders.updatedAt] = LocalDateTime.now()
        }
        provider.copy(updatedAt = LocalDateTime.now())
    }

    override suspend fun deleteProvider(providerId: Long) = dbQuery {
        SsoProviders.deleteWhere { SsoProviders.id eq providerId }
        Unit
    }

    override suspend fun createSession(session: SsoSession): SsoSession = dbQuery {
        val id = SsoSessions.insert { stmt ->
            stmt[SsoSessions.tenantId] = session.tenantId
            stmt[SsoSessions.userId] = session.userId
            stmt[SsoSessions.providerId] = session.providerId
            stmt[SsoSessions.sessionToken] = session.sessionToken
            stmt[SsoSessions.refreshToken] = session.refreshToken
            stmt[SsoSessions.expiresAt] = session.expiresAt
            stmt[SsoSessions.refreshExpiresAt] = session.refreshExpiresAt
            stmt[SsoSessions.ipAddress] = session.ipAddress
            stmt[SsoSessions.userAgent] = session.userAgent
            stmt[SsoSessions.createdAt] = session.createdAt
            stmt[SsoSessions.lastActivityAt] = session.lastActivityAt
        }[SsoSessions.id].value
        session.copy(id = id)
    }

    override suspend fun findSessionByToken(sessionToken: String): SsoSession? = dbQuery {
        SsoSessions.selectAll().where { SsoSessions.sessionToken eq sessionToken }.map { it.toSsoSession() }.singleOrNull()
    }

    override suspend fun updateSession(session: SsoSession): SsoSession = dbQuery {
        SsoSessions.update({ SsoSessions.id eq session.id }) { stmt ->
            stmt[SsoSessions.refreshToken] = session.refreshToken
            stmt[SsoSessions.expiresAt] = session.expiresAt
            stmt[SsoSessions.refreshExpiresAt] = session.refreshExpiresAt
            stmt[SsoSessions.lastActivityAt] = LocalDateTime.now()
        }
        session.copy(lastActivityAt = LocalDateTime.now())
    }

    override suspend fun deleteSession(sessionId: Long) = dbQuery {
        SsoSessions.deleteWhere { SsoSessions.id eq sessionId }
        Unit
    }

    override suspend fun deleteUserSessions(userId: Long) = dbQuery {
        SsoSessions.deleteWhere { SsoSessions.userId eq userId }
        Unit
    }

    override suspend fun cleanupExpiredSessions(): Int = dbQuery {
        SsoSessions.deleteWhere { SsoSessions.expiresAt less LocalDateTime.now() }
    }

    override suspend fun logLoginAttempt(attempt: SsoLoginAttempt): SsoLoginAttempt = dbQuery {
        val id = SsoLoginAttempts.insert { stmt ->
            stmt[SsoLoginAttempts.tenantId] = attempt.tenantId
            stmt[SsoLoginAttempts.providerId] = attempt.providerId
            stmt[SsoLoginAttempts.userEmail] = attempt.userEmail
            stmt[SsoLoginAttempts.success] = attempt.success
            stmt[SsoLoginAttempts.failureReason] = attempt.failureReason
            stmt[SsoLoginAttempts.ipAddress] = attempt.ipAddress
            stmt[SsoLoginAttempts.userAgent] = attempt.userAgent
            stmt[SsoLoginAttempts.createdAt] = attempt.createdAt
        }[SsoLoginAttempts.id].value
        attempt.copy(id = id)
    }

    override suspend fun getLoginAttempts(tenantId: Long, limit: Int): List<SsoLoginAttempt> = dbQuery {
        SsoLoginAttempts.selectAll().where { SsoLoginAttempts.tenantId eq tenantId }
            .orderBy(SsoLoginAttempts.createdAt, SortOrder.DESC)
            .limit(limit)
            .map { it.toSsoLoginAttempt() }
    }

    override suspend fun getFailedAttempts(tenantId: Long, userEmail: String, minutesAgo: Int): List<SsoLoginAttempt> = dbQuery {
        val since = LocalDateTime.now().minusMinutes(minutesAgo.toLong())
        SsoLoginAttempts.selectAll().where {
            (SsoLoginAttempts.tenantId eq tenantId) and
                    (SsoLoginAttempts.userEmail eq userEmail) and
                    (SsoLoginAttempts.success eq false) and
                    (SsoLoginAttempts.createdAt greaterEq since)
        }.orderBy(SsoLoginAttempts.createdAt, SortOrder.DESC).map { it.toSsoLoginAttempt() }
    }

    private fun ResultRow.toSsoProvider() = SsoProvider(
        id = this[SsoProviders.id].value,
        tenantId = this[SsoProviders.tenantId],
        name = this[SsoProviders.name],
        type = SsoProviderType.valueOf(this[SsoProviders.type]),
        enabled = this[SsoProviders.enabled],
        metadata = deserializeMetadata(this[SsoProviders.metadata], this[SsoProviders.type]),
        createdAt = this[SsoProviders.createdAt],
        updatedAt = this[SsoProviders.updatedAt]
    )

    private fun ResultRow.toSsoSession() = SsoSession(
        id = this[SsoSessions.id].value,
        tenantId = this[SsoSessions.tenantId],
        userId = this[SsoSessions.userId],
        providerId = this[SsoSessions.providerId],
        sessionToken = this[SsoSessions.sessionToken],
        refreshToken = this[SsoSessions.refreshToken],
        expiresAt = this[SsoSessions.expiresAt],
        refreshExpiresAt = this[SsoSessions.refreshExpiresAt],
        ipAddress = this[SsoSessions.ipAddress],
        userAgent = this[SsoSessions.userAgent],
        createdAt = this[SsoSessions.createdAt],
        lastActivityAt = this[SsoSessions.lastActivityAt]
    )

    private fun ResultRow.toSsoLoginAttempt() = SsoLoginAttempt(
        id = this[SsoLoginAttempts.id].value,
        tenantId = this[SsoLoginAttempts.tenantId],
        providerId = this[SsoLoginAttempts.providerId],
        userEmail = this[SsoLoginAttempts.userEmail],
        success = this[SsoLoginAttempts.success],
        failureReason = this[SsoLoginAttempts.failureReason],
        ipAddress = this[SsoLoginAttempts.ipAddress],
        userAgent = this[SsoLoginAttempts.userAgent],
        createdAt = this[SsoLoginAttempts.createdAt]
    )

    private fun serializeMetadata(metadata: SsoProviderMetadata): String = when (metadata) {
        is SsoProviderMetadata.Saml -> Json.encodeToString(metadata)
        is SsoProviderMetadata.OAuth -> Json.encodeToString(metadata)
        is SsoProviderMetadata.Oidc -> Json.encodeToString(metadata)
        is SsoProviderMetadata.MagicLink -> Json.encodeToString(metadata)
    }

    private fun deserializeMetadata(json: String, type: String): SsoProviderMetadata = when (SsoProviderType.valueOf(type)) {
        SsoProviderType.SAML -> Json.decodeFromString<SsoProviderMetadata.Saml>(json)
        SsoProviderType.OAUTH -> Json.decodeFromString<SsoProviderMetadata.OAuth>(json)
        SsoProviderType.OIDC -> Json.decodeFromString<SsoProviderMetadata.Oidc>(json)
        SsoProviderType.MAGIC_LINK -> Json.decodeFromString<SsoProviderMetadata.MagicLink>(json)
    }
}
