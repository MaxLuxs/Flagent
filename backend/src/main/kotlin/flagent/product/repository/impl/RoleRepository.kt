package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.CustomRole
import flagent.product.domain.entity.Permission
import flagent.product.domain.repository.IRoleRepository
import flagent.product.repository.tables.CustomRolePermissions
import flagent.product.repository.tables.CustomRoles
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import java.time.LocalDateTime

class RoleRepository(
    private val context: EnterpriseBackendContext
) : IRoleRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        context.runTransactionSuspend { block() }

    override suspend fun create(role: CustomRole): CustomRole = dbQuery {
        val id = CustomRoles.insert {
            it[tenantId] = role.tenantId
            it[key] = role.key
            it[name] = role.name
            it[createdAt] = role.createdAt
        }[CustomRoles.id].value
        role.permissions.forEach { perm ->
            CustomRolePermissions.insert {
                it[roleId] = id
                it[permission] = perm.name
            }
        }
        role.copy(id = id)
    }

    override suspend fun findById(tenantId: Long, roleId: Long): CustomRole? = dbQuery {
        val row = CustomRoles.selectAll()
            .where { (CustomRoles.id eq roleId) and (CustomRoles.tenantId eq tenantId) }
            .singleOrNull() ?: return@dbQuery null
        val perms = CustomRolePermissions.selectAll()
            .where { CustomRolePermissions.roleId eq roleId }
            .map { r -> Permission.valueOf(r[CustomRolePermissions.permission]) }
            .toSet()
        CustomRole(
            id = row[CustomRoles.id].value,
            tenantId = row[CustomRoles.tenantId],
            key = row[CustomRoles.key],
            name = row[CustomRoles.name],
            permissions = perms,
            createdAt = row[CustomRoles.createdAt]
        )
    }

    override suspend fun findByKey(tenantId: Long, key: String): CustomRole? = dbQuery {
        val row = CustomRoles.selectAll()
            .where { (CustomRoles.tenantId eq tenantId) and (CustomRoles.key eq key) }
            .singleOrNull() ?: return@dbQuery null
        val roleId = row[CustomRoles.id].value
        val perms = CustomRolePermissions.selectAll()
            .where { CustomRolePermissions.roleId eq roleId }
            .map { r -> Permission.valueOf(r[CustomRolePermissions.permission]) }
            .toSet()
        CustomRole(
            id = roleId,
            tenantId = row[CustomRoles.tenantId],
            key = row[CustomRoles.key],
            name = row[CustomRoles.name],
            permissions = perms,
            createdAt = row[CustomRoles.createdAt]
        )
    }

    override suspend fun listByTenant(tenantId: Long): List<CustomRole> = dbQuery {
        val rows = CustomRoles.selectAll().where { CustomRoles.tenantId eq tenantId }
        rows.map { row ->
            val roleId = row[CustomRoles.id].value
            val perms = CustomRolePermissions.selectAll()
                .where { CustomRolePermissions.roleId eq roleId }
                .map { r -> Permission.valueOf(r[CustomRolePermissions.permission]) }
                .toSet()
            CustomRole(
                id = roleId,
                tenantId = row[CustomRoles.tenantId],
                key = row[CustomRoles.key],
                name = row[CustomRoles.name],
                permissions = perms,
                createdAt = row[CustomRoles.createdAt]
            )
        }
    }

    override suspend fun update(role: CustomRole): CustomRole = dbQuery {
        CustomRoles.update({ (CustomRoles.id eq role.id) and (CustomRoles.tenantId eq role.tenantId) }) {
            it[key] = role.key
            it[name] = role.name
        }
        CustomRolePermissions.deleteWhere { CustomRolePermissions.roleId eq role.id }
        role.permissions.forEach { perm ->
            CustomRolePermissions.insert {
                it[roleId] = role.id
                it[permission] = perm.name
            }
        }
        role
    }

    override suspend fun delete(tenantId: Long, roleId: Long) = dbQuery {
        CustomRolePermissions.deleteWhere { CustomRolePermissions.roleId eq roleId }
        CustomRoles.deleteWhere { (CustomRoles.id eq roleId) and (CustomRoles.tenantId eq tenantId) }
        Unit
    }

    override suspend fun getPermissions(roleId: Long): Set<Permission> = dbQuery {
        CustomRolePermissions.selectAll()
            .where { CustomRolePermissions.roleId eq roleId }
            .map { r -> Permission.valueOf(r[CustomRolePermissions.permission]) }
            .toSet()
    }
}
