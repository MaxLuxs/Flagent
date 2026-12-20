package flagent.product.domain.entity

/**
 * Role with permissions. Built-in roles (ADMIN, EDITOR, VIEWER) have fixed permission sets.
 * CUSTOM roles (future) will be stored in DB with configurable permissions.
 */
data class Role(
    val key: String,
    val name: String,
    val permissions: Set<Permission>,
    val isBuiltIn: Boolean = true
) {
    fun hasPermission(permission: Permission): Boolean = permissions.contains(permission)
}

object BuiltInRoles {
    val ADMIN = Role(
        key = "ADMIN",
        name = "Admin",
        permissions = Permission.entries.toSet(),
        isBuiltIn = true
    )

    val EDITOR = Role(
        key = "EDITOR",
        name = "Editor",
        permissions = setOf(
            Permission.FLAGS_READ, Permission.FLAGS_WRITE, Permission.FLAGS_DELETE,
            Permission.SEGMENTS_READ, Permission.SEGMENTS_WRITE,
            Permission.METRICS_READ
        ),
        isBuiltIn = true
    )

    val VIEWER = Role(
        key = "VIEWER",
        name = "Viewer",
        permissions = setOf(
            Permission.FLAGS_READ, Permission.SEGMENTS_READ, Permission.METRICS_READ
        ),
        isBuiltIn = true
    )

    fun fromTenantRole(tenantRole: TenantRole): Role = when (tenantRole) {
        TenantRole.OWNER, TenantRole.ADMIN -> ADMIN
        TenantRole.MEMBER -> EDITOR
        TenantRole.VIEWER -> VIEWER
    }

    fun all(): List<Role> = listOf(ADMIN, EDITOR, VIEWER)
}
