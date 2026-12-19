package flagent.product.domain.entity

/**
 * Project: container for product/team (Enterprise).
 * Tenant may have multiple projects.
 */
data class Project(
    val id: Long = 0,
    val tenantId: Long,
    val name: String,
    val key: String
)
