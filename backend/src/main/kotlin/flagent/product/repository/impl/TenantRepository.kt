package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.*
import flagent.product.domain.repository.ITenantRepository
import flagent.product.repository.tables.Environments
import flagent.product.repository.tables.TenantApiKeys
import flagent.product.repository.tables.TenantUsage as TenantUsageTable
import flagent.product.repository.tables.TenantUsers
import flagent.product.repository.tables.Tenants
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * TenantRepository - implementation of tenant management repository in enterprise.
 */
class TenantRepository(
    private val context: EnterpriseBackendContext
) : ITenantRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        context.runTransactionSuspend { block() }

    override suspend fun create(tenant: Tenant): Tenant = dbQuery {
        val id = Tenants.insert {
            it[key] = tenant.key
            it[name] = tenant.name
            it[plan] = tenant.plan.name
            it[status] = tenant.status.name
            it[tenantSchemaName] = tenant.schemaName
            it[stripeCustomerId] = tenant.stripeCustomerId
            it[stripeSubscriptionId] = tenant.stripeSubscriptionId
            it[billingEmail] = tenant.billingEmail
            it[createdAt] = tenant.createdAt
            it[updatedAt] = tenant.updatedAt
            it[deletedAt] = tenant.deletedAt
        }[Tenants.id].value
        tenant.copy(id = id)
    }

    override suspend fun findById(id: Long): Tenant? = dbQuery {
        Tenants.selectAll().where { Tenants.id eq id }.map { it.toTenant() }.singleOrNull()
    }

    override suspend fun findByKey(key: String): Tenant? = dbQuery {
        Tenants.selectAll().where { Tenants.key eq key }.map { it.toTenant() }.singleOrNull()
    }

    override suspend fun findBySchemaName(schemaName: String): Tenant? = dbQuery {
        Tenants.selectAll().where { Tenants.tenantSchemaName eq schemaName }.map { it.toTenant() }.singleOrNull()
    }

    override suspend fun findByStripeCustomerId(stripeCustomerId: String): Tenant? = dbQuery {
        Tenants.selectAll().where { Tenants.stripeCustomerId eq stripeCustomerId }.map { it.toTenant() }.singleOrNull()
    }

    override suspend fun update(tenant: Tenant): Tenant = dbQuery {
        Tenants.update({ Tenants.id eq tenant.id }) {
            it[key] = tenant.key
            it[name] = tenant.name
            it[plan] = tenant.plan.name
            it[status] = tenant.status.name
            it[tenantSchemaName] = tenant.schemaName
            it[stripeCustomerId] = tenant.stripeCustomerId
            it[stripeSubscriptionId] = tenant.stripeSubscriptionId
            it[billingEmail] = tenant.billingEmail
            it[updatedAt] = LocalDateTime.now()
            it[deletedAt] = tenant.deletedAt
        }
        tenant.copy(updatedAt = LocalDateTime.now())
    }

    override suspend fun delete(id: Long) = dbQuery {
        Tenants.update({ Tenants.id eq id }) {
            it[status] = TenantStatus.CANCELLED.name
            it[deletedAt] = LocalDateTime.now()
            it[updatedAt] = LocalDateTime.now()
        }
        Unit
    }

    override suspend fun listAll(includeDeleted: Boolean): List<Tenant> = dbQuery {
        val query = if (includeDeleted) Tenants.selectAll() else Tenants.selectAll().where { Tenants.deletedAt.isNull() }
        query.map { it.toTenant() }
    }

    override suspend fun createEnvironment(environment: Environment): Environment = dbQuery {
        val id = Environments.insert {
            it[tenantId] = environment.tenantId
            it[key] = environment.key
            it[name] = environment.name
            it[frozen] = environment.frozen
            it[freezeReason] = environment.freezeReason
        }[Environments.id].value
        environment.copy(id = id)
    }

    override suspend fun findEnvironmentById(id: Long): Environment? = dbQuery {
        Environments.selectAll().where { Environments.id eq id }.map { it.toEnvironment() }.singleOrNull()
    }

    override suspend fun findDefaultEnvironmentByTenantId(tenantId: Long): Environment? = dbQuery {
        Environments.selectAll().where { (Environments.tenantId eq tenantId) and (Environments.key eq "default") }
            .map { it.toEnvironment() }.singleOrNull()
    }

    override suspend fun listEnvironments(tenantId: Long): List<Environment> = dbQuery {
        Environments.selectAll().where { Environments.tenantId eq tenantId }
            .map { it.toEnvironment() }
    }

    override suspend fun setEnvironmentFreeze(id: Long, frozen: Boolean, reason: String): Environment? = dbQuery {
        val updated = Environments.update({ Environments.id eq id }) {
            it[Environments.frozen] = frozen
            it[freezeReason] = reason
        }
        if (updated == 0) return@dbQuery null
        Environments.selectAll().where { Environments.id eq id }.map { it.toEnvironment() }.singleOrNull()
    }

    override suspend fun createApiKey(apiKey: TenantApiKey): TenantApiKey = dbQuery {
        val id = TenantApiKeys.insert {
            it[tenantId] = apiKey.tenantId
            it[environmentId] = apiKey.environmentId
            it[keyHash] = apiKey.keyHash
            it[name] = apiKey.name
            it[scopes] = Json.encodeToString(apiKey.scopes.map { s -> s.name })
            it[expiresAt] = apiKey.expiresAt
            it[createdAt] = apiKey.createdAt
            it[lastUsedAt] = apiKey.lastUsedAt
        }[TenantApiKeys.id].value
        apiKey.copy(id = id)
    }

    override suspend fun findApiKeyByHash(keyHash: String): TenantApiKey? = dbQuery {
        TenantApiKeys.selectAll().where { TenantApiKeys.keyHash eq keyHash }.map { it.toTenantApiKey() }.singleOrNull()
    }

    override suspend fun listApiKeys(tenantId: Long): List<TenantApiKey> = dbQuery {
        TenantApiKeys.selectAll().where { TenantApiKeys.tenantId eq tenantId }.map { it.toTenantApiKey() }
    }

    override suspend fun updateApiKeyLastUsed(apiKeyId: Long) = dbQuery {
        TenantApiKeys.update({ TenantApiKeys.id eq apiKeyId }) { it[lastUsedAt] = LocalDateTime.now() }
        Unit
    }

    override suspend fun deleteApiKey(apiKeyId: Long) = dbQuery {
        TenantApiKeys.deleteWhere { TenantApiKeys.id eq apiKeyId }
        Unit
    }

    override suspend fun addUser(user: TenantUser): TenantUser = dbQuery {
        val id = TenantUsers.insert {
            it[tenantId] = user.tenantId
            it[email] = user.email
            it[role] = user.role.name
            it[customRoleId] = user.customRoleId
            it[createdAt] = user.createdAt
        }[TenantUsers.id].value
        user.copy(id = id)
    }

    override suspend fun findUser(tenantId: Long, email: String): TenantUser? = dbQuery {
        TenantUsers.selectAll().where { (TenantUsers.tenantId eq tenantId) and (TenantUsers.email eq email) }
            .map { it.toTenantUser() }.singleOrNull()
    }

    override suspend fun findUserById(tenantId: Long, userId: Long): TenantUser? = dbQuery {
        TenantUsers.selectAll().where { (TenantUsers.tenantId eq tenantId) and (TenantUsers.id eq userId) }
            .map { it.toTenantUser() }.singleOrNull()
    }

    override suspend fun listUsers(tenantId: Long): List<TenantUser> = dbQuery {
        TenantUsers.selectAll().where { TenantUsers.tenantId eq tenantId }.map { it.toTenantUser() }
    }

    override suspend fun updateUserRole(userId: Long, role: TenantRole) = dbQuery {
        TenantUsers.update({ TenantUsers.id eq userId }) { it[TenantUsers.role] = role.name }
        Unit
    }

    override suspend fun updateUserRoles(userId: Long, role: TenantRole, customRoleId: Long?) = dbQuery {
        TenantUsers.update({ TenantUsers.id eq userId }) {
            it[TenantUsers.role] = role.name
            it[TenantUsers.customRoleId] = customRoleId
        }
        Unit
    }

    override suspend fun removeUser(userId: Long) = dbQuery {
        TenantUsers.deleteWhere { TenantUsers.id eq userId }
        Unit
    }

    override suspend fun incrementEvaluations(tenantId: Long, count: Long) = dbQuery {
        val today = LocalDate.now()
        val existing = TenantUsageTable.selectAll().where { (TenantUsageTable.tenantId eq tenantId) and (TenantUsageTable.periodStart eq today) }.singleOrNull()
        if (existing != null) {
            TenantUsageTable.update({ (TenantUsageTable.tenantId eq tenantId) and (TenantUsageTable.periodStart eq today) }) { stmt ->
                stmt[TenantUsageTable.evaluationsCount] = TenantUsageTable.evaluationsCount + count
            }
        } else {
            TenantUsageTable.insert { stmt ->
                stmt[TenantUsageTable.tenantId] = tenantId
                stmt[TenantUsageTable.periodStart] = today
                stmt[TenantUsageTable.periodEnd] = today
                stmt[TenantUsageTable.evaluationsCount] = count
                stmt[TenantUsageTable.flagsCount] = 0
                stmt[TenantUsageTable.apiCallsCount] = 0
                stmt[TenantUsageTable.createdAt] = LocalDateTime.now()
            }
        }
        Unit
    }

    override suspend fun incrementApiCalls(tenantId: Long, count: Long) = dbQuery {
        val today = LocalDate.now()
        val existing = TenantUsageTable.selectAll().where { (TenantUsageTable.tenantId eq tenantId) and (TenantUsageTable.periodStart eq today) }.singleOrNull()
        if (existing != null) {
            TenantUsageTable.update({ (TenantUsageTable.tenantId eq tenantId) and (TenantUsageTable.periodStart eq today) }) { stmt ->
                stmt[TenantUsageTable.apiCallsCount] = TenantUsageTable.apiCallsCount + count
            }
        } else {
            TenantUsageTable.insert { stmt ->
                stmt[TenantUsageTable.tenantId] = tenantId
                stmt[TenantUsageTable.periodStart] = today
                stmt[TenantUsageTable.periodEnd] = today
                stmt[TenantUsageTable.evaluationsCount] = 0
                stmt[TenantUsageTable.flagsCount] = 0
                stmt[TenantUsageTable.apiCallsCount] = count
                stmt[TenantUsageTable.createdAt] = LocalDateTime.now()
            }
        }
        Unit
    }

    override suspend fun updateFlagsCount(tenantId: Long, count: Int) = dbQuery {
        val today = LocalDate.now()
        val existing = TenantUsageTable.selectAll().where { (TenantUsageTable.tenantId eq tenantId) and (TenantUsageTable.periodStart eq today) }.singleOrNull()
        if (existing != null) {
            TenantUsageTable.update({ (TenantUsageTable.tenantId eq tenantId) and (TenantUsageTable.periodStart eq today) }) { stmt ->
                stmt[TenantUsageTable.flagsCount] = count
            }
        } else {
            TenantUsageTable.insert { stmt ->
                stmt[TenantUsageTable.tenantId] = tenantId
                stmt[TenantUsageTable.periodStart] = today
                stmt[TenantUsageTable.periodEnd] = today
                stmt[TenantUsageTable.evaluationsCount] = 0
                stmt[TenantUsageTable.flagsCount] = count
                stmt[TenantUsageTable.apiCallsCount] = 0
                stmt[TenantUsageTable.createdAt] = LocalDateTime.now()
            }
        }
        Unit
    }

    override suspend fun getUsage(tenantId: Long, periodStart: LocalDate, periodEnd: LocalDate): List<TenantUsage> = dbQuery {
        TenantUsageTable.selectAll().where {
            (TenantUsageTable.tenantId eq tenantId) and
                    (TenantUsageTable.periodStart greaterEq periodStart) and
                    (TenantUsageTable.periodEnd lessEq periodEnd)
        }.map { it.toTenantUsage() }
    }

    override suspend fun getTotalUsage(tenantId: Long): TenantUsage = dbQuery {
        val results = TenantUsageTable.selectAll().where { TenantUsageTable.tenantId eq tenantId }
        TenantUsage(
            id = 0,
            tenantId = tenantId,
            periodStart = LocalDate.now(),
            periodEnd = LocalDate.now(),
            evaluationsCount = results.sumOf { it[TenantUsageTable.evaluationsCount] },
            flagsCount = results.maxOfOrNull { it[TenantUsageTable.flagsCount] } ?: 0,
            apiCallsCount = results.sumOf { it[TenantUsageTable.apiCallsCount] },
            createdAt = LocalDateTime.now()
        )
    }

    private fun ResultRow.toTenant() = Tenant(
        id = this[Tenants.id].value,
        key = this[Tenants.key],
        name = this[Tenants.name],
        plan = TenantPlan.valueOf(this[Tenants.plan]),
        status = TenantStatus.valueOf(this[Tenants.status]),
        schemaName = this[Tenants.tenantSchemaName],
        stripeCustomerId = this[Tenants.stripeCustomerId],
        stripeSubscriptionId = this[Tenants.stripeSubscriptionId],
        billingEmail = this[Tenants.billingEmail],
        createdAt = this[Tenants.createdAt],
        updatedAt = this[Tenants.updatedAt],
        deletedAt = this[Tenants.deletedAt]
    )

    private fun ResultRow.toEnvironment() = Environment(
        id = this[Environments.id].value,
        tenantId = this[Environments.tenantId],
        key = this[Environments.key],
        name = this[Environments.name],
        frozen = this[Environments.frozen],
        freezeReason = this[Environments.freezeReason]
    )

    private fun ResultRow.toTenantApiKey() = TenantApiKey(
        id = this[TenantApiKeys.id].value,
        tenantId = this[TenantApiKeys.tenantId],
        environmentId = this[TenantApiKeys.environmentId],
        keyHash = this[TenantApiKeys.keyHash],
        name = this[TenantApiKeys.name],
        scopes = Json.decodeFromString<List<String>>(this[TenantApiKeys.scopes]).map { ApiKeyScope.valueOf(it) },
        expiresAt = this[TenantApiKeys.expiresAt],
        createdAt = this[TenantApiKeys.createdAt],
        lastUsedAt = this[TenantApiKeys.lastUsedAt]
    )

    private fun ResultRow.toTenantUser() = TenantUser(
        id = this[TenantUsers.id].value,
        tenantId = this[TenantUsers.tenantId],
        email = this[TenantUsers.email],
        role = TenantRole.valueOf(this[TenantUsers.role]),
        customRoleId = this[TenantUsers.customRoleId],
        createdAt = this[TenantUsers.createdAt]
    )

    private fun ResultRow.toTenantUsage() = TenantUsage(
        id = this[TenantUsageTable.id].value,
        tenantId = this[TenantUsageTable.tenantId],
        periodStart = this[TenantUsageTable.periodStart],
        periodEnd = this[TenantUsageTable.periodEnd],
        evaluationsCount = this[TenantUsageTable.evaluationsCount],
        flagsCount = this[TenantUsageTable.flagsCount],
        apiCallsCount = this[TenantUsageTable.apiCallsCount],
        createdAt = this[TenantUsageTable.createdAt]
    )
}
