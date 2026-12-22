package flagent.product.route

import flagent.api.constants.ApiConstants
import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.ChangeRequestStatus
import flagent.product.middleware.tenantContextOrNull
import flagent.api.EnvironmentFrozenException
import flagent.product.service.ChangeRequestExpiredException
import flagent.product.service.ChangeRequestService
import flagent.product.service.SelfApprovalException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

@Serializable
data class CreateChangeRequestRequest(
    val flagId: Int,
    val changes: List<ChangeItemRequest> = emptyList(),
    val status: String? = "PENDING"
)

@Serializable
data class ChangeItemRequest(
    val field: String,
    val value: kotlinx.serialization.json.JsonElement? = null,
    val segmentId: Int? = null
)

@Serializable
data class ChangeRequestResponse(
    val id: Long,
    val tenantId: Long?,
    val flagId: Int,
    val status: String,
    val createdBy: String,
    val changes: String,
    val approvedBy: String?,
    val approvedAt: Long?,
    val createdAt: Long,
    val expired: Boolean = false
)

@Serializable
data class ChangeRequestsListResponse(
    val changeRequests: List<ChangeRequestResponse>,
    val total: Int
)

fun Routing.configureChangeRequestRoutes(changeRequestService: ChangeRequestService) {
    route(ApiConstants.API_BASE_PATH) {
      withManagementAuth {
        get("/change-requests") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@get
            }
            val status = call.request.queryParameters["status"]?.let { runCatching { ChangeRequestStatus.valueOf(it) }.getOrNull() }
            val flagId = call.request.queryParameters["flagId"]?.toIntOrNull()
            val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 50
            val offset = call.request.queryParameters["offset"]?.toIntOrNull() ?: 0
            val (list, total) = changeRequestService.list(ctx.tenantId, status, flagId, limit.coerceIn(1, 200), offset)
            call.respond(ChangeRequestsListResponse(
                changeRequests = list.map { toResponse(it, changeRequestService.isExpired(it)) },
                total = total
            ))
        }
        post("/change-requests") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@post
            }
            val req = call.receive<CreateChangeRequestRequest>()
            val status = req.status?.let { runCatching { ChangeRequestStatus.valueOf(it) }.getOrNull() } ?: ChangeRequestStatus.PENDING
            val createdBy = ctx.userEmail ?: "api"
            val changesJson = kotlinx.serialization.json.Json.encodeToString(ListSerializer(ChangeItemRequest.serializer()), req.changes)
            val cr = changeRequestService.create(ctx.tenantId, req.flagId, createdBy, changesJson, status)
            call.respond(HttpStatusCode.OK, toResponse(cr, changeRequestService.isExpired(cr)))
        }
        get("/change-requests/{id}") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@get
            }
            val id = call.parameters["id"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid id"))
                return@get
            }
            val cr = changeRequestService.findById(id, ctx.tenantId) ?: run {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Change request not found"))
                return@get
            }
            call.respond(toResponse(cr, changeRequestService.isExpired(cr)))
        }
        post("/change-requests/{id}/approve") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@post
            }
            val id = call.parameters["id"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid id"))
                return@post
            }
            val approvedBy = ctx.userEmail ?: "api"
            val updated = try {
                changeRequestService.approve(id, ctx.tenantId, approvedBy)
            } catch (e: SelfApprovalException) {
                call.respond(HttpStatusCode.Conflict, mapOf("error" to (e.message ?: "Cannot approve own change request")))
                return@post
            } catch (e: ChangeRequestExpiredException) {
                call.respond(HttpStatusCode.Conflict, mapOf("error" to (e.message ?: "Change request expired")))
                return@post
            }
            if (updated == null) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Change request not found or not pending"))
                return@post
            }
            call.respond(HttpStatusCode.OK, toResponse(updated, changeRequestService.isExpired(updated)))
        }
        post("/change-requests/{id}/reject") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@post
            }
            val id = call.parameters["id"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid id"))
                return@post
            }
            val approvedBy = ctx.userEmail ?: "api"
            val updated = changeRequestService.reject(id, ctx.tenantId, approvedBy)
            if (updated == null) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Change request not found or not pending"))
                return@post
            }
            call.respond(HttpStatusCode.OK, toResponse(updated, changeRequestService.isExpired(updated)))
        }
        post("/change-requests/{id}/apply") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@post
            }
            val id = call.parameters["id"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid id"))
                return@post
            }
            val result = changeRequestService.apply(id, ctx.tenantId)
            result.fold(
                onSuccess = { call.respond(HttpStatusCode.OK, mapOf("message" to "Changes applied")) },
                onFailure = { e ->
                    if (e is EnvironmentFrozenException || e is ChangeRequestExpiredException) {
                        call.respond(HttpStatusCode.Conflict, mapOf("error" to (e.message ?: "Apply failed")))
                    } else {
                        call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Apply failed")))
                    }
                }
            )
        }
      }
    }
}

private fun toResponse(cr: flagent.product.domain.entity.ChangeRequest, expired: Boolean): ChangeRequestResponse =
    ChangeRequestResponse(
        id = cr.id,
        tenantId = cr.tenantId,
        flagId = cr.flagId,
        status = cr.status.name,
        createdBy = cr.createdBy,
        changes = cr.changesJson,
        approvedBy = cr.approvedBy,
        approvedAt = cr.approvedAt,
        createdAt = cr.createdAt,
        expired = expired
    )
