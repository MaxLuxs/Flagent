package flagent.frontend.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ChangeItemRequest(
    val field: String,
    val value: JsonElement? = null,
    val segmentId: Int? = null
)

@Serializable
data class CreateChangeRequestRequest(
    val flagId: Int,
    val changes: List<ChangeItemRequest> = emptyList(),
    val status: String? = "PENDING"
)

@Serializable
data class ChangeRequestResponse(
    val id: Long,
    val tenantId: Long? = null,
    val flagId: Int,
    val status: String,
    val createdBy: String,
    val changes: String,
    val approvedBy: String? = null,
    val approvedAt: Long? = null,
    val createdAt: Long,
    val expired: Boolean = false
)

@Serializable
data class ChangeRequestsListResponse(
    val changeRequests: List<ChangeRequestResponse>,
    val total: Int
)
