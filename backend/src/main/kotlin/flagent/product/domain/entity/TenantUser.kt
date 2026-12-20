package flagent.product.domain.entity

import java.time.LocalDateTime

/**
 * TenantUser entity - represents a user within a tenant.
 */
data class TenantUser(
    val id: Long = 0,
    val tenantId: Long,
    val email: String,
    val role: TenantRole,
    val customRoleId: Long? = null,
    val createdAt: LocalDateTime = LocalDateTime.now()
)

/**
 * User roles within a tenant.
 */
enum class TenantRole {
    OWNER,
    ADMIN,
    MEMBER,
    VIEWER
}
