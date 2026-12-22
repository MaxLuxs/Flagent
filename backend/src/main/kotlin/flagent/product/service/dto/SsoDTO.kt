package flagent.product.service.dto

import flagent.product.domain.entity.*
import kotlinx.serialization.Serializable

@Serializable
data class CreateSsoProviderRequest(
    val name: String,
    val type: String,
    val enabled: Boolean? = true,
    val metadata: String
)

@Serializable
data class UpdateSsoProviderRequest(
    val name: String? = null,
    val enabled: Boolean? = null,
    val metadata: String? = null
)

@Serializable
data class SsoProviderDTO(
    val id: Long,
    val tenantId: Long,
    val name: String,
    val type: String,
    val enabled: Boolean,
    val metadata: String,
    val createdAt: String,
    val updatedAt: String
)

/** Login page list: no tenant, metadata, clientId, issuer, or secret. */
@Serializable
data class SsoProviderPublicDTO(
    val id: Long,
    val name: String,
    val type: String,
    val enabled: Boolean
)

@Serializable
data class SsoSessionDTO(
    val id: Long,
    val tenantId: Long,
    val userId: Long,
    val providerId: Long,
    val sessionToken: String,
    val expiresAt: String,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val createdAt: String,
    val lastActivityAt: String
)

@Serializable
data class ValidateTokenRequest(
    val sessionToken: String
)

@Serializable
data class SsoLoginAttemptDTO(
    val id: Long,
    val tenantId: Long,
    val providerId: Long,
    val userEmail: String? = null,
    val success: Boolean,
    val failureReason: String? = null,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val createdAt: String
)

fun SsoProvider.toDTO() = SsoProviderDTO(
    id = id, tenantId = tenantId, name = name, type = type.name, enabled = enabled,
    metadata = serializeMetadataForDTO(metadata), createdAt = createdAt.toString(), updatedAt = updatedAt.toString()
)

fun SsoProvider.toPublicDTO() = SsoProviderPublicDTO(
    id = id, name = name, type = type.name, enabled = enabled
)

fun SsoSession.toDTO() = SsoSessionDTO(
    id = id, tenantId = tenantId, userId = userId, providerId = providerId,
    sessionToken = sessionToken.take(20) + "...", expiresAt = expiresAt.toString(),
    ipAddress = ipAddress, userAgent = userAgent, createdAt = createdAt.toString(), lastActivityAt = lastActivityAt.toString()
)

fun SsoLoginAttempt.toDTO() = SsoLoginAttemptDTO(
    id = id, tenantId = tenantId, providerId = providerId, userEmail = userEmail,
    success = success, failureReason = failureReason, ipAddress = ipAddress, userAgent = userAgent,
    createdAt = createdAt.toString()
)

private fun serializeMetadataForDTO(metadata: SsoProviderMetadata): String {
    return when (metadata) {
        is SsoProviderMetadata.Saml -> """{"entityId":"${metadata.entityId}","ssoUrl":"${metadata.ssoUrl}","certificate":"***REDACTED***"}"""
        is SsoProviderMetadata.OAuth -> """{"clientId":"${metadata.clientId}","clientSecret":"***REDACTED***"}"""
        is SsoProviderMetadata.Oidc -> """{"issuer":"${metadata.issuer}","clientId":"${metadata.clientId}","clientSecret":"***REDACTED***"}"""
        is SsoProviderMetadata.MagicLink -> """{"type":"magic_link"}"""
    }
}
