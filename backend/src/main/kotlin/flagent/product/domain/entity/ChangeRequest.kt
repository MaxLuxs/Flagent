package flagent.product.domain.entity

/**
 * Change request: proposed changes to a flag, approval workflow.
 * Status: DRAFT -> PENDING -> APPROVED | REJECTED. Apply only when APPROVED.
 */
data class ChangeRequest(
    val id: Long = 0,
    val tenantId: Long?,
    val flagId: Int,
    val status: ChangeRequestStatus,
    val createdBy: String,
    val changesJson: String,
    val approvedBy: String? = null,
    val approvedAt: Long? = null,
    val createdAt: Long
)

enum class ChangeRequestStatus {
    DRAFT,
    PENDING,
    APPROVED,
    REJECTED
}
