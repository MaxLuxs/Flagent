package flagent.product.domain.entity

import java.time.LocalDateTime

/**
 * Custom role - tenant-scoped role with configurable permissions.
 */
data class CustomRole(
    val id: Long = 0,
    val tenantId: Long,
    val key: String,
    val name: String,
    val permissions: Set<Permission>,
    val createdAt: LocalDateTime = LocalDateTime.now()
) {
    fun hasPermission(permission: Permission): Boolean = permissions.contains(permission)
}
