package flagent.product.route

import flagent.api.AuditLoggerRegistry
import flagent.api.constants.ApiConstants
import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.Environment
import flagent.product.domain.repository.ITenantRepository
import flagent.product.middleware.tenantContext
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import kotlinx.serialization.Serializable

@Serializable
data class EnvironmentResponse(
    val id: Long,
    val key: String,
    val name: String,
    val frozen: Boolean = false,
    val freezeReason: String? = null
)

@Serializable
data class CreateEnvironmentRequest(val key: String, val name: String)

@Serializable
data class FreezeEnvironmentRequest(val frozen: Boolean, val reason: String)

fun Route.configureEnvironmentRoutes(tenantRepository: ITenantRepository) {
    route(ApiConstants.API_BASE_PATH) {
      withManagementAuth {
        get("/environments") {
            val ctx = call.tenantContext()
            val list = tenantRepository.listEnvironments(ctx.tenantId)
            call.respond(list.map { it.toResponse() })
        }
        post("/environments") {
            val ctx = call.tenantContext()
            val req = call.receive<CreateEnvironmentRequest>()
            if (req.key.isBlank() || req.name.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "key and name are required"))
                return@post
            }
            val existing = tenantRepository.listEnvironments(ctx.tenantId).firstOrNull { it.key == req.key }
            if (existing != null) {
                call.respond(HttpStatusCode.Conflict, mapOf("error" to "Environment key already exists"))
                return@post
            }
            val created = tenantRepository.createEnvironment(
                Environment(tenantId = ctx.tenantId, key = req.key.trim(), name = req.name.trim())
            )
            call.respond(HttpStatusCode.Created, created.toResponse())
        }
        put("/environments/{id}/freeze") {
            val ctx = call.tenantContext()
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid environment id"))
                return@put
            }
            val req = call.receive<FreezeEnvironmentRequest>()
            val reason = req.reason.trim()
            if (reason.isEmpty()) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "reason is required"))
                return@put
            }
            val existing = tenantRepository.findEnvironmentById(id)
            if (existing == null || existing.tenantId != ctx.tenantId) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Environment not found"))
                return@put
            }
            val updated = tenantRepository.setEnvironmentFreeze(id, req.frozen, reason)
                ?: run {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Environment not found"))
                    return@put
                }
            AuditLoggerRegistry.logger?.log(
                call,
                if (req.frozen) "environment.frozen" else "environment.unfrozen",
                "environment:${updated.key}",
                mapOf("id" to updated.id, "reason" to reason)
            )
            call.respond(updated.toResponse())
        }
      }
    }
}

private fun Environment.toResponse() = EnvironmentResponse(id, key, name, frozen, freezeReason)
