package flagent.product.domain.entity

import java.time.LocalDateTime

/**
 * Tenant entity - represents a SaaS tenant.
 *
 * Schema-per-tenant approach:
 * - Each tenant has a dedicated database schema
 * - Strong isolation between tenants
 * - Scalable and secure
 */
data class Tenant(
    val id: Long = 0,
    val key: String,
    val name: String,
    val plan: TenantPlan,
    val status: TenantStatus,
    val schemaName: String,
    val stripeCustomerId: String? = null,
    val stripeSubscriptionId: String? = null,
    val billingEmail: String? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val deletedAt: LocalDateTime? = null
)

/**
 * Tenant plan tiers.
 */
enum class TenantPlan {
    STARTER,
    GROWTH,
    SCALE,
    ENTERPRISE
}

/**
 * Tenant status.
 */
enum class TenantStatus {
    ACTIVE,
    SUSPENDED,
    CANCELLED,
    DELETED
}
