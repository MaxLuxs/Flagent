package flagent.product.service

import flagent.api.CoreDependencies
import flagent.api.EnvironmentFreezeGate
import flagent.api.EnvironmentFrozenException
import flagent.api.FlagInfo
import flagent.product.domain.entity.ChangeRequest
import flagent.product.domain.entity.ChangeRequestStatus
import flagent.product.domain.repository.IChangeRequestRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Change request approval workflow (Enterprise).
 * Create -> PENDING -> Approve/Reject. Apply only when APPROVED.
 */
class ChangeRequestService(
    private val repository: IChangeRequestRepository,
    private val coreDependencies: CoreDependencies?,
    private val notifier: ChangeRequestNotifier? = null,
    private val ttlMs: Long = flagent.product.config.EnterpriseConfig.changeRequestTtlHours * 3_600_000L,
    private val now: () -> Long = { System.currentTimeMillis() }
) {

    suspend fun create(tenantId: Long?, flagId: Int, createdBy: String, changesJson: String, status: ChangeRequestStatus = ChangeRequestStatus.PENDING): ChangeRequest {
        val cr = ChangeRequest(
            tenantId = tenantId,
            flagId = flagId,
            status = status,
            createdBy = createdBy,
            changesJson = changesJson,
            createdAt = now()
        )
        val saved = repository.save(cr)
        if (saved.status == ChangeRequestStatus.PENDING) {
            notifier?.onPending(saved)
        }
        return saved
    }

    fun isExpired(cr: ChangeRequest): Boolean {
        if (cr.status != ChangeRequestStatus.PENDING && cr.status != ChangeRequestStatus.APPROVED) return false
        return now() - cr.createdAt > ttlMs
    }

    suspend fun findById(id: Long, tenantId: Long?): ChangeRequest? =
        repository.findById(id, tenantId)

    suspend fun list(tenantId: Long?, status: ChangeRequestStatus?, flagId: Int?, limit: Int = 50, offset: Int = 0): Pair<List<ChangeRequest>, Int> =
        repository.list(tenantId, status, flagId, limit, offset)

    suspend fun approve(id: Long, tenantId: Long?, approvedBy: String): ChangeRequest? {
        val cr = repository.findById(id, tenantId) ?: return null
        if (cr.status != ChangeRequestStatus.PENDING) return null
        if (isExpired(cr)) throw ChangeRequestExpiredException()
        if (isSelfApproval(cr.createdBy, approvedBy)) {
            throw SelfApprovalException()
        }
        val ok = repository.updateStatus(id, tenantId, ChangeRequestStatus.APPROVED, approvedBy, System.currentTimeMillis())
        return if (ok) cr.copy(status = ChangeRequestStatus.APPROVED, approvedBy = approvedBy, approvedAt = System.currentTimeMillis()) else null
    }

    suspend fun reject(id: Long, tenantId: Long?, approvedBy: String): ChangeRequest? {
        val cr = repository.findById(id, tenantId) ?: return null
        if (cr.status != ChangeRequestStatus.PENDING) return null
        val ok = repository.updateStatus(id, tenantId, ChangeRequestStatus.REJECTED, approvedBy, System.currentTimeMillis())
        return if (ok) cr.copy(status = ChangeRequestStatus.REJECTED, approvedBy = approvedBy, approvedAt = System.currentTimeMillis()) else null
    }

    /**
     * Apply approved changes to the flag (core backend). Only when status == APPROVED.
     */
    suspend fun apply(id: Long, tenantId: Long?): Result<Unit> {
        val cr = repository.findById(id, tenantId) ?: return Result.failure(IllegalArgumentException("Change request not found"))
        if (cr.status != ChangeRequestStatus.APPROVED) return Result.failure(IllegalArgumentException("Change request must be approved to apply"))
        if (isExpired(cr)) return Result.failure(ChangeRequestExpiredException())
        val deps = coreDependencies ?: return Result.failure(IllegalArgumentException("Core dependencies not available"))
        val flagRepo = deps.getFlagRepository() ?: return Result.failure(IllegalArgumentException("Flag repository not available"))
        val flag = flagRepo.findById(cr.flagId) ?: return Result.failure(IllegalArgumentException("Flag ${cr.flagId} not found"))
        if (EnvironmentFreezeGate.blocksMutation(flag.environmentId)) {
            return Result.failure(EnvironmentFrozenException())
        }
        val segmentService = deps.getSegmentService()
        val changes = parseChanges(cr.changesJson)
        for (change in changes) {
            when (change.field) {
                "enabled" -> {
                    val flag = flagRepo.findById(cr.flagId) ?: return Result.failure(IllegalArgumentException("Flag ${cr.flagId} not found"))
                    val value = change.valueBool == true || change.valueStr == "true"
                    flagRepo.update(FlagInfo(flag.id, flag.key, value))
                }
                "segmentRollout", "segment.rolloutPercent" -> {
                    val segmentId = change.segmentId ?: return Result.failure(IllegalArgumentException("segmentId required for segment rollout change"))
                    val value = change.valueInt ?: change.valueStr?.toIntOrNull()
                        ?: return Result.failure(IllegalArgumentException("Invalid rollout value"))
                    segmentService?.updateSegmentRollout(segmentId, value.coerceIn(0, 100))
                        ?: return Result.failure(IllegalArgumentException("Segment service not available"))
                }
                else -> return Result.failure(IllegalArgumentException("Unknown field: ${change.field}"))
            }
        }
        return Result.success(Unit)
    }

    private fun parseChanges(json: String): List<ParsedChange> {
        return try {
            val arr = Json.parseToJsonElement(json).jsonArray
            arr.map { el ->
                val obj = el.jsonObject
                val valueEl = obj["value"]
                ParsedChange(
                    field = obj["field"]?.jsonPrimitive?.content ?: "",
                    valueStr = valueEl?.jsonPrimitive?.content,
                    valueBool = valueEl?.jsonPrimitive?.content?.let { it == "true" },
                    valueInt = valueEl?.jsonPrimitive?.content?.toIntOrNull(),
                    segmentId = obj["segmentId"]?.jsonPrimitive?.content?.toIntOrNull()
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun isSelfApproval(createdBy: String, approvedBy: String): Boolean {
        if (approvedBy == "api" || createdBy == "api") return false
        return createdBy.equals(approvedBy, ignoreCase = true)
    }
}

class SelfApprovalException : IllegalArgumentException("Cannot approve own change request")

class ChangeRequestExpiredException : IllegalArgumentException("Change request expired")

fun interface ChangeRequestNotifier {
    fun onPending(cr: ChangeRequest)
}

private data class ParsedChange(
    val field: String,
    val valueStr: String?,
    val valueBool: Boolean?,
    val valueInt: Int?,
    val segmentId: Int?
)
