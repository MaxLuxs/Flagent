package flagent.product.domain.entity

/**
 * Instance: Application + Environment (e.g. iOS App + Production).
 * API keys can be bound to Instance.
 */
data class Instance(
    val id: Long = 0,
    val applicationId: Long,
    val environmentId: Long,
    val name: String
)
