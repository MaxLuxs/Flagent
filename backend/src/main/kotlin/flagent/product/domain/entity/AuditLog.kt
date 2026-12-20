package flagent.product.domain.entity

/**
 * Audit log entry - who changed what and when.
 */
data class AuditLog(
    val id: Long = 0,
    val tenantId: Long?,
    val timestamp: Long,
    val actor: String,
    val action: String,
    val resource: String,
    val detailsJson: String? = null
)
