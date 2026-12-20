package flagent.product.domain.repository

import flagent.product.domain.entity.ChangeRequest
import flagent.product.domain.entity.ChangeRequestStatus

interface IChangeRequestRepository {
    suspend fun save(cr: ChangeRequest): ChangeRequest
    suspend fun findById(id: Long, tenantId: Long?): ChangeRequest?
    suspend fun list(tenantId: Long?, status: ChangeRequestStatus?, flagId: Int?, limit: Int, offset: Int): Pair<List<ChangeRequest>, Int>
    suspend fun updateStatus(id: Long, tenantId: Long?, status: ChangeRequestStatus, approvedBy: String?, approvedAt: Long): Boolean
}
