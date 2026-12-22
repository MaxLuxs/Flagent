package flagent.product.domain.repository

import flagent.product.domain.entity.*
import java.time.LocalDate

/**
 * ITenantRepository - repository interface for tenant management.
 */
interface ITenantRepository {
    suspend fun create(tenant: Tenant): Tenant
    suspend fun findById(id: Long): Tenant?
    suspend fun findByKey(key: String): Tenant?
    suspend fun findBySchemaName(schemaName: String): Tenant?
    suspend fun findByStripeCustomerId(stripeCustomerId: String): Tenant?
    suspend fun update(tenant: Tenant): Tenant
    suspend fun delete(id: Long)
    suspend fun listAll(includeDeleted: Boolean = false): List<Tenant>

    suspend fun createEnvironment(environment: Environment): Environment
    suspend fun findEnvironmentById(id: Long): Environment?
    suspend fun findDefaultEnvironmentByTenantId(tenantId: Long): Environment?
    suspend fun listEnvironments(tenantId: Long): List<Environment>
    suspend fun setEnvironmentFreeze(id: Long, frozen: Boolean, reason: String): Environment?

    suspend fun createApiKey(apiKey: TenantApiKey): TenantApiKey
    suspend fun findApiKeyByHash(keyHash: String): TenantApiKey?
    suspend fun listApiKeys(tenantId: Long): List<TenantApiKey>
    suspend fun updateApiKeyLastUsed(apiKeyId: Long)
    suspend fun deleteApiKey(apiKeyId: Long)

    suspend fun addUser(user: TenantUser): TenantUser
    suspend fun findUser(tenantId: Long, email: String): TenantUser?
    suspend fun findUserById(tenantId: Long, userId: Long): TenantUser?
    suspend fun listUsers(tenantId: Long): List<TenantUser>
    suspend fun updateUserRole(userId: Long, role: TenantRole)
    suspend fun updateUserRoles(userId: Long, role: TenantRole, customRoleId: Long?)
    suspend fun removeUser(userId: Long)

    suspend fun incrementEvaluations(tenantId: Long, count: Long = 1)
    suspend fun incrementApiCalls(tenantId: Long, count: Long = 1)
    suspend fun updateFlagsCount(tenantId: Long, count: Int)
    suspend fun getUsage(
        tenantId: Long,
        periodStart: LocalDate,
        periodEnd: LocalDate
    ): List<TenantUsage>
    suspend fun getTotalUsage(tenantId: Long): TenantUsage
}
