package flagent.product.domain.entity

/**
 * Environment entity - dev/staging/prod per tenant.
 * API key maps to (tenant, environment); evaluation returns flags for that environment.
 */
data class Environment(
    val id: Long = 0,
    val tenantId: Long,
    val key: String,
    val name: String,
    val frozen: Boolean = false,
    val freezeReason: String? = null
)
