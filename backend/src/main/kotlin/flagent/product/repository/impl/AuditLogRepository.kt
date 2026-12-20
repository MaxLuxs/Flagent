package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.AuditLog
import flagent.product.domain.repository.IAuditLogRepository
import flagent.product.repository.tables.AuditLogs
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*

class AuditLogRepository(
    private val context: EnterpriseBackendContext
) : IAuditLogRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        context.runTransactionSuspend { block() }

    override suspend fun save(log: AuditLog): AuditLog = dbQuery {
        val id = AuditLogs.insert {
            it[tenantId] = log.tenantId
            it[timestamp] = log.timestamp
            it[actor] = log.actor
            it[action] = log.action
            it[resource] = log.resource
            it[detailsJson] = log.detailsJson
        }[AuditLogs.id].value
        log.copy(id = id)
    }

    override suspend fun query(
        tenantId: Long?,
        resource: String?,
        action: String?,
        actor: String?,
        startMs: Long?,
        endMs: Long?,
        limit: Int,
        offset: Int
    ): Pair<List<AuditLog>, Int> = dbQuery {
        val cond = buildList {
            tenantId?.let { add(AuditLogs.tenantId eq it) }
            resource?.let { add(AuditLogs.resource like "%$it%") }
            action?.let { add(AuditLogs.action eq it) }
            actor?.let { add(AuditLogs.actor like "%$it%") }
            startMs?.let { add(AuditLogs.timestamp greaterEq it) }
            endMs?.let { add(AuditLogs.timestamp lessEq it) }
        }
        val whereOp = cond.reduceOrNull { a, b -> a and b }
        val query = if (whereOp != null) {
            AuditLogs.selectAll().where { whereOp }
        } else {
            AuditLogs.selectAll()
        }
        val total = query.count().toInt()
        val list = query.orderBy(AuditLogs.timestamp, SortOrder.DESC).limit(limit).offset(offset.toLong()).map { it.toAuditLog() }
        list to total
    }
}

private fun ResultRow.toAuditLog(): AuditLog = AuditLog(
    id = this[AuditLogs.id].value,
    tenantId = this[AuditLogs.tenantId],
    timestamp = this[AuditLogs.timestamp],
    actor = this[AuditLogs.actor],
    action = this[AuditLogs.action],
    resource = this[AuditLogs.resource],
    detailsJson = this[AuditLogs.detailsJson]
)
