package flagent.product.domain.entity

import java.time.LocalDateTime

/**
 * TenantApiKey entity - API keys for tenant access.
 */
data class TenantApiKey(
    val id: Long = 0,
    val tenantId: Long,
    val environmentId: Long? = null,
    val keyHash: String,
    val name: String,
    val scopes: List<ApiKeyScope> = emptyList(),
    val expiresAt: LocalDateTime? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val lastUsedAt: LocalDateTime? = null
)

/**
 * API key scopes for fine-grained access control.
 */
enum class ApiKeyScope {
    FLAGS_READ,
    FLAGS_WRITE,
    EVALUATE,
    ANALYTICS_READ,
    ADMIN
}

fun TenantApiKey.hasScope(scope: ApiKeyScope): Boolean {
    return scopes.contains(scope) || scopes.contains(ApiKeyScope.ADMIN)
}

fun TenantApiKey.isExpired(): Boolean {
    return expiresAt?.isBefore(LocalDateTime.now()) == true
}
