package flagent.product.service

import flagent.product.domain.entity.BuiltInRoles
import flagent.product.domain.entity.CustomRole
import flagent.product.domain.entity.Permission
import flagent.product.domain.entity.Role
import flagent.product.domain.entity.TenantRole
import flagent.product.domain.repository.IRoleRepository
import flagent.product.domain.repository.ITenantRepository
import flagent.product.domain.value.TenantContext
import java.time.LocalDateTime

/**
 * RBAC service - resolves effective permissions for users.
 * Supports built-in roles (TenantRole) and custom roles (CustomRole).
 */
class RbacService(
    private val roleRepository: IRoleRepository? = null,
    private val tenantRepository: ITenantRepository? = null
) {

    /**
     * Get effective permissions for a tenant role.
     */
    fun getPermissionsForRole(tenantRole: TenantRole): Set<Permission> {
        return BuiltInRoles.fromTenantRole(tenantRole).permissions
    }

    /**
     * Get effective permissions for role (nullable when API key, no user).
     */
    fun getEffectivePermissions(tenantRole: TenantRole?): Set<Permission> {
        return when (tenantRole) {
            null -> BuiltInRoles.ADMIN.permissions // API key = full access
            else -> BuiltInRoles.fromTenantRole(tenantRole).permissions
        }
    }

    /**
     * Check if role has permission (sync - for API key or built-in roles).
     */
    fun hasPermission(tenantRole: TenantRole?, permission: Permission): Boolean {
        return getEffectivePermissions(tenantRole).contains(permission)
    }

    /**
     * Check if tenant context has permission. Uses custom role when customRoleId is set.
     */
    suspend fun hasPermission(context: TenantContext, permission: Permission): Boolean {
        if (context.role == null) return true  // API key = full access
        val customRoleId = context.customRoleId
        return if (customRoleId != null && roleRepository != null) {
            val perms = roleRepository.getPermissions(customRoleId)
            perms.contains(permission)
        } else {
            hasPermission(context.role, permission)
        }
    }

    /**
     * List all roles (built-in + custom for tenant).
     */
    suspend fun listRoles(tenantId: Long): List<Role> {
        val builtIn = BuiltInRoles.all()
        val custom = roleRepository?.listByTenant(tenantId)?.map { cr ->
            Role(key = cr.key, name = cr.name, permissions = cr.permissions, isBuiltIn = false)
        } ?: emptyList()
        return builtIn + custom
    }

    /**
     * List roles with optional id for custom roles (for API response).
     */
    suspend fun listRolesForApi(tenantId: Long): List<Pair<Role, Long?>> {
        val builtIn = BuiltInRoles.all().map { it to null as Long? }
        val custom = roleRepository?.listByTenant(tenantId)?.map { cr ->
            Role(key = cr.key, name = cr.name, permissions = cr.permissions, isBuiltIn = false) to cr.id
        } ?: emptyList()
        return builtIn + custom
    }

    /**
     * Create custom role.
     */
    suspend fun createCustomRole(tenantId: Long, key: String, name: String, permissions: Set<Permission>): CustomRole {
        val repo = roleRepository ?: throw IllegalStateException("Custom roles require RoleRepository")
        val existing = repo.findByKey(tenantId, key)
        if (existing != null) throw IllegalArgumentException("Role with key '$key' already exists")
        return repo.create(CustomRole(tenantId = tenantId, key = key, name = name, permissions = permissions, createdAt = LocalDateTime.now()))
    }

    /**
     * Assign role to user. roleKey = built-in (ADMIN, EDITOR, VIEWER), customRoleId = custom role.
     * Provide either roleKey or customRoleId; customRoleId takes precedence if both set.
     */
    suspend fun assignUserRole(tenantId: Long, userId: Long, roleKey: String?, customRoleId: Long?) {
        val repo = tenantRepository ?: throw IllegalStateException("Role assignment requires TenantRepository")
        val user = repo.findUserById(tenantId, userId) ?: throw IllegalArgumentException("User not found")
        val (tenantRole, customId) = when {
            customRoleId != null -> {
                roleRepository?.findById(tenantId, customRoleId) ?: throw IllegalArgumentException("Custom role not found")
                user.role to customRoleId
            }
            roleKey != null -> {
                val tr = when (roleKey.uppercase()) {
                    "ADMIN", "OWNER" -> TenantRole.ADMIN
                    "EDITOR", "MEMBER" -> TenantRole.MEMBER
                    "VIEWER" -> TenantRole.VIEWER
                    else -> throw IllegalArgumentException("Invalid roleKey: $roleKey. Use ADMIN, EDITOR, VIEWER")
                }
                tr to null
            }
            else -> user.role to user.customRoleId
        }
        repo.updateUserRoles(userId, tenantRole, customId)
    }
}
