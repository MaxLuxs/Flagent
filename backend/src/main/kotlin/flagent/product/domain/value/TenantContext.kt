package flagent.product.domain.value

import flagent.product.domain.entity.TenantPlan
import flagent.product.domain.entity.TenantRole

/**
 * TenantContext - holds tenant information for current request.
 */
data class TenantContext(
    val tenantId: Long,
    val tenantKey: String,
    val schemaName: String,
    val plan: TenantPlan,
    val environmentId: Long? = null,
    val userId: Long? = null,
    val userEmail: String? = null,
    val role: TenantRole? = null,
    val customRoleId: Long? = null
) {
    fun hasPlan(vararg plans: TenantPlan): Boolean = plans.contains(plan)
    fun hasRole(vararg roles: TenantRole): Boolean = role != null && roles.contains(role)
    fun canWrite(): Boolean = hasRole(TenantRole.OWNER, TenantRole.ADMIN, TenantRole.MEMBER)
    fun canRead(): Boolean = role != null
    fun canManageUsers(): Boolean = hasRole(TenantRole.OWNER, TenantRole.ADMIN)
    fun canManageBilling(): Boolean = hasRole(TenantRole.OWNER)
}
