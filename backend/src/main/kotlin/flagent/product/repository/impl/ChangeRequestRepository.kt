package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.ChangeRequest
import flagent.product.domain.entity.ChangeRequestStatus
import flagent.product.domain.repository.IChangeRequestRepository
import flagent.product.repository.tables.ChangeRequests
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*

class ChangeRequestRepository(
    private val context: EnterpriseBackendContext
) : IChangeRequestRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        context.runTransactionSuspend { block() }

    override suspend fun save(cr: ChangeRequest): ChangeRequest = dbQuery {
        val id = ChangeRequests.insert {
            it[tenantId] = cr.tenantId
            it[flagId] = cr.flagId
            it[status] = cr.status.name
            it[createdBy] = cr.createdBy
            it[changesJson] = cr.changesJson
            it[approvedBy] = cr.approvedBy
            it[approvedAt] = cr.approvedAt
            it[createdAt] = cr.createdAt
        }[ChangeRequests.id].value
        cr.copy(id = id)
    }

    override suspend fun findById(id: Long, tenantId: Long?): ChangeRequest? = dbQuery {
        val cond = listOfNotNull(
            (ChangeRequests.id eq id),
            tenantId?.let { ChangeRequests.tenantId eq it }
        ).reduceOrNull { a, b -> a and b } ?: (ChangeRequests.id eq id)
        ChangeRequests.selectAll().where { cond }.limit(1).map { it.toChangeRequest() }.firstOrNull()
    }

    override suspend fun list(tenantId: Long?, status: ChangeRequestStatus?, flagId: Int?, limit: Int, offset: Int): Pair<List<ChangeRequest>, Int> = dbQuery {
        val cond = buildList {
            tenantId?.let { add(ChangeRequests.tenantId eq it) }
            status?.let { add(ChangeRequests.status eq it.name) }
            flagId?.let { add(ChangeRequests.flagId eq it) }
        }
        val whereOp = cond.reduceOrNull { a, b -> a and b }
        val query = if (whereOp != null) {
            ChangeRequests.selectAll().where { whereOp }
        } else {
            ChangeRequests.selectAll()
        }
        val total = query.count().toInt()
        val list = query.orderBy(ChangeRequests.createdAt, SortOrder.DESC).limit(limit).offset(offset.toLong()).map { it.toChangeRequest() }
        list to total
    }

    override suspend fun updateStatus(id: Long, tenantId: Long?, status: ChangeRequestStatus, approvedBy: String?, approvedAt: Long): Boolean = dbQuery {
        val cond = listOfNotNull(
            (ChangeRequests.id eq id),
            tenantId?.let { ChangeRequests.tenantId eq it }
        ).reduceOrNull { a, b -> a and b } ?: (ChangeRequests.id eq id)
        val updated = ChangeRequests.update({ cond }) {
            it[ChangeRequests.status] = status.name
            it[ChangeRequests.approvedBy] = approvedBy
            it[ChangeRequests.approvedAt] = approvedAt
        }
        updated > 0
    }
}

private fun ResultRow.toChangeRequest(): ChangeRequest = ChangeRequest(
    id = this[ChangeRequests.id].value,
    tenantId = this[ChangeRequests.tenantId],
    flagId = this[ChangeRequests.flagId],
    status = ChangeRequestStatus.valueOf(this[ChangeRequests.status]),
    createdBy = this[ChangeRequests.createdBy],
    changesJson = this[ChangeRequests.changesJson],
    approvedBy = this[ChangeRequests.approvedBy],
    approvedAt = this[ChangeRequests.approvedAt],
    createdAt = this[ChangeRequests.createdAt]
)
