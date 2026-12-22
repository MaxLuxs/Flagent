package flagent.product

import flagent.product.domain.entity.ChangeRequest
import flagent.product.domain.entity.ChangeRequestStatus
import flagent.product.domain.repository.IChangeRequestRepository
import flagent.product.service.ChangeRequestExpiredException
import flagent.product.service.ChangeRequestNotifier
import flagent.product.service.ChangeRequestService
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChangeRequestServiceTest {

    @Test
    fun `pending create notifies and expired request cannot be approved or applied`() = runBlocking {
        val repo = MemoryChangeRequests()
        var notified = 0L
        var clock = 1_000L
        val service = ChangeRequestService(
            repository = repo,
            coreDependencies = null,
            notifier = ChangeRequestNotifier { notified = it.id },
            ttlMs = 100,
            now = { clock }
        )

        val created = service.create(1, 7, "author@local", """[{"field":"enabled","value":true}]""")
        assertEquals(created.id, notified)
        assertFalse(service.isExpired(created))

        clock = 1_200L
        assertTrue(service.isExpired(created))
        assertFailsWith<ChangeRequestExpiredException> {
            service.approve(created.id, 1, "reviewer@local")
        }

        repo.updateStatus(created.id, 1, ChangeRequestStatus.APPROVED, "reviewer@local", clock)
        val applied = service.apply(created.id, 1)
        assertTrue(applied.isFailure)
        assertTrue(applied.exceptionOrNull() is ChangeRequestExpiredException)
    }

    @Test
    fun `draft create does not notify`() = runBlocking {
        var notified = false
        val service = ChangeRequestService(
            repository = MemoryChangeRequests(),
            coreDependencies = null,
            notifier = ChangeRequestNotifier { notified = true },
            ttlMs = 100,
            now = { 1_000L }
        )
        service.create(1, 7, "author@local", "[]", ChangeRequestStatus.DRAFT)
        assertFalse(notified)
    }
}

private class MemoryChangeRequests : IChangeRequestRepository {
    private val rows = mutableMapOf<Long, ChangeRequest>()
    private var nextId = 1L

    override suspend fun save(cr: ChangeRequest): ChangeRequest {
        val saved = cr.copy(id = nextId++)
        rows[saved.id] = saved
        return saved
    }

    override suspend fun findById(id: Long, tenantId: Long?): ChangeRequest? =
        rows[id]?.takeIf { tenantId == null || it.tenantId == tenantId }

    override suspend fun list(
        tenantId: Long?,
        status: ChangeRequestStatus?,
        flagId: Int?,
        limit: Int,
        offset: Int
    ): Pair<List<ChangeRequest>, Int> {
        val filtered = rows.values.filter {
            (tenantId == null || it.tenantId == tenantId) &&
                (status == null || it.status == status) &&
                (flagId == null || it.flagId == flagId)
        }
        return filtered.drop(offset).take(limit) to filtered.size
    }

    override suspend fun updateStatus(
        id: Long,
        tenantId: Long?,
        status: ChangeRequestStatus,
        approvedBy: String?,
        approvedAt: Long
    ): Boolean {
        val current = findById(id, tenantId) ?: return false
        rows[id] = current.copy(status = status, approvedBy = approvedBy, approvedAt = approvedAt)
        return true
    }
}
