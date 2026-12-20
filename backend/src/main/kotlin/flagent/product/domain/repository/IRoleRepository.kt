package flagent.product.domain.repository

import flagent.product.domain.entity.CustomRole
import flagent.product.domain.entity.Permission

interface IRoleRepository {
    suspend fun create(role: CustomRole): CustomRole
    suspend fun findById(tenantId: Long, roleId: Long): CustomRole?
    suspend fun findByKey(tenantId: Long, key: String): CustomRole?
    suspend fun listByTenant(tenantId: Long): List<CustomRole>
    suspend fun update(role: CustomRole): CustomRole
    suspend fun delete(tenantId: Long, roleId: Long)
    suspend fun getPermissions(roleId: Long): Set<Permission>
}
