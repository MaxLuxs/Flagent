package flagent.product.route

import flagent.api.constants.ApiConstants
import flagent.middleware.withManagementAuth
import flagent.product.middleware.tenantContextOrNull
import flagent.product.service.AuditLogService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

@kotlinx.serialization.Serializable
data class AuditLogEntryResponse(
    val id: Long,
    val timestamp: Long,
    val actor: String,
    val action: String,
    val resource: String,
    val details: JsonObject = kotlinx.serialization.json.buildJsonObject { }
)

@kotlinx.serialization.Serializable
data class AuditLogsResponse(val logs: List<AuditLogEntryResponse>, val total: Int)

fun Routing.configureAuditLogRoutes(auditLogService: AuditLogService) {
    route(ApiConstants.API_BASE_PATH) {
      withManagementAuth {
        get("/audit-logs") {
            val tenantContext = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@get
            }
            val resource = call.request.queryParameters["resource"]
            val action = call.request.queryParameters["action"]
            val actor = call.request.queryParameters["actor"]
            val start = call.request.queryParameters["start"]?.toLongOrNull()
            val end = call.request.queryParameters["end"]?.toLongOrNull()
            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 50
            val offset = call.request.queryParameters["offset"]?.toIntOrNull() ?: 0
            val (logs, total) = auditLogService.query(
                tenantId = tenantContext.tenantId,
                resource = resource,
                action = action,
                actor = actor,
                startMs = start,
                endMs = end,
                limit = limit.coerceIn(1, 200),
                offset = offset
            )
            val entries = logs.map {
                val details = it.detailsJson?.let { json ->
                    try { Json.parseToJsonElement(json).jsonObject } catch (_: Exception) { kotlinx.serialization.json.buildJsonObject { } }
                } ?: kotlinx.serialization.json.buildJsonObject { }
                AuditLogEntryResponse(
                    id = it.id,
                    timestamp = it.timestamp,
                    actor = it.actor,
                    action = it.action,
                    resource = it.resource,
                    details = details
                )
            }
            call.respond(AuditLogsResponse(entries, total))
        }
      }
    }
}
