package flagent.product.domain.entity

import kotlinx.serialization.Serializable
import java.time.LocalDateTime

/**
 * SsoProvider entity - SSO/SAML configuration for tenant.
 */
data class SsoProvider(
    val id: Long = 0,
    val tenantId: Long,
    val name: String,
    val type: SsoProviderType,
    val enabled: Boolean = true,
    val metadata: SsoProviderMetadata,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now()
)

enum class SsoProviderType {
    SAML,
    OAUTH,
    OIDC,
    MAGIC_LINK
}

@Serializable
sealed class SsoProviderMetadata {
    @Serializable
    data class Saml(
        val entityId: String,
        val ssoUrl: String,
        val sloUrl: String? = null,
        val certificate: String,
        val signRequests: Boolean = true,
        val wantAssertionsSigned: Boolean = true,
        val attributeMappings: Map<String, String> = mapOf(
            "email" to "http://schemas.xmlsoap.org/ws/2005/05/identity/claims/emailaddress",
            "firstName" to "http://schemas.xmlsoap.org/ws/2005/05/identity/claims/givenname",
            "lastName" to "http://schemas.xmlsoap.org/ws/2005/05/identity/claims/surname"
        )
    ) : SsoProviderMetadata()

    @Serializable
    data class OAuth(
        val clientId: String,
        val clientSecret: String,
        val authorizationUrl: String,
        val tokenUrl: String,
        val userInfoUrl: String? = null,
        val scopes: List<String> = listOf("openid", "email", "profile")
    ) : SsoProviderMetadata()

    @Serializable
    data class Oidc(
        val issuer: String,
        val clientId: String,
        val clientSecret: String,
        val discoveryUrl: String? = null,
        val scopes: List<String> = listOf("openid", "email", "profile")
    ) : SsoProviderMetadata()

    /**
     * Magic-link provider metadata. Configuration is implicit; no external IdP.
     */
    @Serializable
    object MagicLink : SsoProviderMetadata()
}

data class SsoConnection(
    val id: Long = 0,
    val tenantId: Long,
    val providerId: Long,
    val userId: Long,
    val userEmail: String,
    val sessionToken: String,
    val expiresAt: LocalDateTime,
    val createdAt: LocalDateTime = LocalDateTime.now()
)

fun SsoProvider.isEnterprise(): Boolean {
    return type == SsoProviderType.SAML || type == SsoProviderType.OIDC
}

fun SsoProvider.displayName(): String {
    return when (type) {
        SsoProviderType.SAML -> "SAML 2.0 ($name)"
        SsoProviderType.OAUTH -> "OAuth 2.0 ($name)"
        SsoProviderType.OIDC -> "OpenID Connect ($name)"
        SsoProviderType.MAGIC_LINK -> "Magic Link ($name)"
    }
}
