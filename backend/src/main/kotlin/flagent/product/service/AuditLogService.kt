package flagent.product.service

import flagent.product.domain.entity.AuditLog
import flagent.product.domain.repository.IAuditLogRepository
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuditLogService(
    private val repository: IAuditLogRepository
) {
    suspend fun log(tenantId: Long?, actor: String, action: String, resource: String, details: Map<String, Any?>?) {
        val detailsJson = details?.let { d ->
            buildJsonObject { d.forEach { (k, v) -> put(k, v?.toString()) } }.toString()
        }
        repository.save(
            AuditLog(
                tenantId = tenantId,
                timestamp = System.currentTimeMillis(),
                actor = actor.ifBlank { "api-key" },
                action = action,
                resource = resource,
                detailsJson = detailsJson
            )
        )
    }

    suspend fun query(
        tenantId: Long?,
        resource: String?,
        action: String?,
        actor: String?,
        startMs: Long?,
        endMs: Long?,
        limit: Int = 50,
        offset: Int = 0
    ): Pair<List<AuditLog>, Int> =
        repository.query(tenantId, resource, action, actor, startMs, endMs, limit, offset)
}
