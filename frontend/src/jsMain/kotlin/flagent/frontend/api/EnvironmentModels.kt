package flagent.frontend.api

import kotlinx.serialization.Serializable

@Serializable
data class EnvironmentResponse(
    val id: Long,
    val key: String,
    val name: String
)

@Serializable
data class CreateEnvironmentRequest(
    val key: String,
    val name: String
)
