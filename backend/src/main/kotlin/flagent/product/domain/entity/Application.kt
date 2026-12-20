package flagent.product.domain.entity

/**
 * Application: logical app within a project (iOS, Android, Web, Backend).
 */
data class Application(
    val id: Long = 0,
    val projectId: Long,
    val name: String,
    val key: String,
    val platform: String = "web" // ios, android, web, backend
)
