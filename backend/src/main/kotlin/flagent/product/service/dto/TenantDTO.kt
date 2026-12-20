package flagent.product.service.dto

import flagent.product.domain.entity.*
import kotlinx.serialization.Serializable

@Serializable
data class CreateTenantRequest(
    val key: String,
    val name: String,
    val plan: String,
    val ownerEmail: String
)

@Serializable
data class CreateTenantResponse(
    val tenant: TenantDTO,
    val ownerUser: TenantUserDTO,
    val apiKey: String
)

@Serializable
data class TenantDTO(
    val id: Long,
    val key: String,
    val name: String,
    val plan: String,
    val status: String,
    val schemaName: String,
    val createdAt: String,
    val updatedAt: String,
    val deletedAt: String? = null
)

@Serializable
data class TenantUserDTO(
    val id: Long,
    val tenantId: Long,
    val email: String,
    val role: String,
    val customRoleId: Long? = null,
    val createdAt: String
)

@Serializable
data class TenantApiKeyDTO(
    val id: Long,
    val tenantId: Long,
    val environmentId: Long? = null,
    val name: String,
    val keyHash: String,
    val scopes: List<String>,
    val expiresAt: String? = null,
    val createdAt: String,
    val lastUsedAt: String? = null
)

@Serializable
data class CreateApiKeyRequest(
    val name: String,
    val scopes: List<String>,
    val environmentId: Long? = null,
    val expiresAt: String? = null
)

@Serializable
data class CreateApiKeyResponse(
    val apiKey: String,
    val apiKeyInfo: TenantApiKeyDTO
)

@Serializable
data class AddUserRequest(
    val email: String,
    val role: String
)

@Serializable
data class UpdateTenantPlanRequest(
    val plan: String
)

@Serializable
data class TenantUsageDTO(
    val tenantId: Long,
    val periodStart: String,
    val periodEnd: String,
    val evaluationsCount: Long,
    val flagsCount: Int,
    val apiCallsCount: Long
)

fun Tenant.toDTO() = TenantDTO(
    id = id, key = key, name = name, plan = plan.name, status = status.name,
    schemaName = schemaName, createdAt = createdAt.toString(), updatedAt = updatedAt.toString(), deletedAt = deletedAt?.toString()
)

fun TenantUser.toDTO() = TenantUserDTO(
    id = id, tenantId = tenantId, email = email, role = role.name, customRoleId = customRoleId, createdAt = createdAt.toString()
)

fun TenantApiKey.toDTO() = TenantApiKeyDTO(
    id = id, tenantId = tenantId, environmentId = environmentId, name = name, keyHash = keyHash.take(10) + "...",
    scopes = scopes.map { it.name }, expiresAt = expiresAt?.toString(), createdAt = createdAt.toString(), lastUsedAt = lastUsedAt?.toString()
)

fun TenantUsage.toDTO() = TenantUsageDTO(
    tenantId = tenantId, periodStart = periodStart.toString(), periodEnd = periodEnd.toString(),
    evaluationsCount = evaluationsCount, flagsCount = flagsCount, apiCallsCount = apiCallsCount
)
