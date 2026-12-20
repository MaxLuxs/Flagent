package flagent.product.domain.repository

import flagent.product.domain.entity.AuditLog

interface IAuditLogRepository {
    suspend fun save(log: AuditLog): AuditLog
    suspend fun query(
        tenantId: Long?,
        resource: String?,
        action: String?,
        actor: String?,
        startMs: Long?,
        endMs: Long?,
        limit: Int,
        offset: Int
    ): Pair<List<AuditLog>, Int>
}
