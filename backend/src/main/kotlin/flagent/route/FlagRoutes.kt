package flagent.route

import flagent.api.AuditLoggerRegistry
import flagent.api.ProdWriteDeniedException
import flagent.api.constants.ApiConstants
import flagent.api.model.BatchFlagEnabledRequest
import flagent.api.model.CreateFlagRequest
import flagent.api.model.PutFlagRequest
import flagent.api.model.KillFlagRequest
import flagent.api.model.SetFlagEnabledRequest
import flagent.route.mapper.ResponseMappers.mapFlagToResponse
import flagent.service.FlagService
import flagent.service.command.CreateFlagCommand
import flagent.middleware.withManagementAuth
import flagent.api.ProdDirectToggleException
import flagent.service.command.PutFlagCommand
import flagent.util.getSubject
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import mu.KotlinLogging

private val log = KotlinLogging.logger {}

/**
 * Flag CRUD API endpoints
 */
fun Routing.configureFlagRoutes(flagService: FlagService) {
    withManagementAuth {
    route(ApiConstants.API_BASE_PATH) {
        route("/flags") {
            get {
                val limit = call.request.queryParameters["limit"]?.toIntOrNull()
                val offset = call.request.queryParameters["offset"]?.toIntOrNull() ?: 0
                val enabled = call.request.queryParameters["enabled"]?.toBoolean()
                val description = call.request.queryParameters["description"]
                val key = call.request.queryParameters["key"]
                val descriptionLike = call.request.queryParameters["descriptionLike"]
                val preload = call.request.queryParameters["preload"]?.toBoolean() ?: false
                val deleted = call.request.queryParameters["deleted"]?.toBoolean()
                    ?: call.request.queryParameters["includeArchived"]?.toBoolean() ?: false
                val tags = call.request.queryParameters["tags"]
                val environmentId = call.request.queryParameters["environmentId"]?.toLongOrNull()
                val projectId = call.request.queryParameters["projectId"]?.toLongOrNull()

                val total = flagService.countFlags(
                    enabled = enabled,
                    description = description,
                    key = key,
                    descriptionLike = descriptionLike,
                    deleted = deleted,
                    tags = tags,
                    environmentId = environmentId,
                    projectId = projectId
                )
                val flags = flagService.findFlags(
                    limit = limit,
                    offset = offset,
                    enabled = enabled,
                    description = description,
                    key = key,
                    descriptionLike = descriptionLike,
                    preload = preload,
                    deleted = deleted,
                    tags = tags,
                    environmentId = environmentId,
                    projectId = projectId
                )
                call.response.headers.append("X-Total-Count", total.toString())
                call.respond(flags.map { mapFlagToResponse(it) })
            }

            route("/batch/enabled") {
                put {
                    val request = call.receive<BatchFlagEnabledRequest>()
                    val updatedBy = call.getSubject()
                    if (request.ids.isEmpty()) {
                        return@put call.respond(
                            HttpStatusCode.BadRequest,
                            mapOf("error" to "ids cannot be empty")
                        )
                    }
                    val updated = try {
                        flagService.batchSetEnabled(request.ids, request.enabled, updatedBy)
                    } catch (e: ProdWriteDeniedException) {
                        return@put call.respond(
                            HttpStatusCode.Forbidden,
                            mapOf("error" to (e.message ?: "Editors cannot write flags in the prod environment"))
                        )
                    } catch (e: ProdDirectToggleException) {
                        AuditLoggerRegistry.logger?.log(
                            call,
                            "flag.enable_blocked",
                            "flag:batch",
                            mapOf("ids" to request.ids.joinToString(","))
                        )
                        return@put call.respond(
                            HttpStatusCode.Conflict,
                            mapOf("error" to (e.message ?: "Prod enable/disable requires an approved change request"))
                        )
                    }
                    request.ids.forEach { id ->
                        AuditLoggerRegistry.logger?.log(
                            call,
                            if (request.enabled) "flag.enabled" else "flag.disabled",
                            "flag:$id",
                            mapOf("id" to id)
                        )
                    }
                    call.respond(updated.map { mapFlagToResponse(it) })
                }
            }

            post {
                val request = call.receive<CreateFlagRequest>()
                val updatedBy = call.getSubject()

                try {
                    val command = CreateFlagCommand(
                        key = request.key,
                        description = request.description,
                        template = request.template,
                        environmentId = request.environmentId,
                        projectId = request.projectId,
                        dependsOn = request.dependsOn
                    )
                    val flag = flagService.createFlag(command, updatedBy)
                    AuditLoggerRegistry.logger?.log(
                        call,
                        "flag.created",
                        "flag:${flag.key}",
                        mapOf("id" to flag.id, "key" to flag.key)
                    )
                    call.respond(HttpStatusCode.OK, mapFlagToResponse(flag))
                } catch (e: ProdWriteDeniedException) {
                    call.respond(
                        HttpStatusCode.Forbidden,
                        mapOf("error" to (e.message ?: "Editors cannot write flags in the prod environment"))
                    )
                } catch (e: IllegalArgumentException) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        mapOf("error" to (e.message ?: "Invalid request"))
                    )
                } catch (e: Exception) {
                    if (isDuplicateFlagKey(e)) {
                        call.respond(
                            HttpStatusCode.Conflict,
                            mapOf("error" to "Flag key already exists")
                        )
                    } else {
                        log.warn(e) { "Flag creation failed: ${e.message}" }
                        call.respond(
                            HttpStatusCode.InternalServerError,
                            mapOf("error" to (e.message ?: "Internal server error"))
                        )
                    }
                }
            }

            route("/{flagId}") {
                get {
                    val flagId = call.parameters["flagId"]?.toIntOrNull()
                        ?: return@get call.respond(HttpStatusCode.BadRequest, "Invalid flag ID")

                    val flag = flagService.getFlag(flagId)
                        ?: return@get call.respond(HttpStatusCode.NotFound, "Flag not found")

                    call.respond(mapFlagToResponse(flag))
                }

                put {
                    val flagId = call.parameters["flagId"]?.toIntOrNull()
                        ?: return@put call.respond(HttpStatusCode.BadRequest, "Invalid flag ID")

                    val request = call.receive<PutFlagRequest>()
                    val existingFlag = flagService.getFlag(flagId)
                        ?: return@put call.respond(HttpStatusCode.NotFound, "Flag not found")

                    val updatedBy = call.getSubject()

                    val command = PutFlagCommand(
                        description = request.description,
                        key = request.key,
                        dataRecordsEnabled = request.dataRecordsEnabled,
                        entityType = request.entityType,
                        notes = request.notes,
                        environmentId = request.environmentId,
                        projectId = request.projectId,
                        dependsOn = request.dependsOn
                    )
                    val updatedFlag = try {
                        flagService.updateFlag(flagId, command, updatedBy)
                    } catch (e: ProdWriteDeniedException) {
                        return@put call.respond(
                            HttpStatusCode.Forbidden,
                            mapOf("error" to (e.message ?: "Editors cannot write flags in the prod environment"))
                        )
                    }
                    AuditLoggerRegistry.logger?.log(
                        call,
                        "flag.updated",
                        "flag:${updatedFlag.key}",
                        mapOf("id" to flagId)
                    )
                    call.respond(mapFlagToResponse(updatedFlag))
                }

                delete {
                    val flagId = call.parameters["flagId"]?.toIntOrNull()
                        ?: return@delete call.respond(HttpStatusCode.BadRequest, "Invalid flag ID")

                    val deleted = flagService.getFlag(flagId)
                    try {
                        flagService.deleteFlag(flagId)
                    } catch (e: ProdWriteDeniedException) {
                        return@delete call.respond(
                            HttpStatusCode.Forbidden,
                            mapOf("error" to (e.message ?: "Editors cannot write flags in the prod environment"))
                        )
                    }
                    AuditLoggerRegistry.logger?.log(
                        call,
                        "flag.deleted",
                        "flag:${deleted?.key ?: flagId}",
                        mapOf("id" to flagId)
                    )
                    call.respond(HttpStatusCode.OK)
                }
            }

            route("/{flagId}/enabled") {
                put {
                    val flagId = call.parameters["flagId"]?.toIntOrNull()
                        ?: return@put call.respond(HttpStatusCode.BadRequest, "Invalid flag ID")

                    val request = call.receive<SetFlagEnabledRequest>()
                    val updatedBy = call.getSubject()

                    val flag = try {
                        flagService.setFlagEnabled(flagId, request.enabled, updatedBy)
                    } catch (e: ProdWriteDeniedException) {
                        return@put call.respond(
                            HttpStatusCode.Forbidden,
                            mapOf("error" to (e.message ?: "Editors cannot write flags in the prod environment"))
                        )
                    } catch (e: ProdDirectToggleException) {
                        AuditLoggerRegistry.logger?.log(
                            call,
                            "flag.enable_blocked",
                            "flag:$flagId",
                            mapOf("id" to flagId)
                        )
                        return@put call.respond(
                            HttpStatusCode.Conflict,
                            mapOf("error" to (e.message ?: "Prod enable/disable requires an approved change request"))
                        )
                    } ?: return@put call.respond(HttpStatusCode.NotFound, "Flag not found")
                    AuditLoggerRegistry.logger?.log(
                        call,
                        if (request.enabled) "flag.enabled" else "flag.disabled",
                        "flag:${flag.key}",
                        mapOf("id" to flagId)
                    )
                    call.respond(mapFlagToResponse(flag))
                }
            }

            route("/{flagId}/kill") {
                post {
                    val flagId = call.parameters["flagId"]?.toIntOrNull()
                        ?: return@post call.respond(HttpStatusCode.BadRequest, "Invalid flag ID")
                    val request = call.receive<KillFlagRequest>()
                    val reason = request.reason.trim()
                    if (reason.isEmpty()) {
                        return@post call.respond(
                            HttpStatusCode.BadRequest,
                            mapOf("error" to "reason is required")
                        )
                    }
                    val updatedBy = call.getSubject()
                    val flag = flagService.killFlag(flagId, updatedBy)
                        ?: return@post call.respond(HttpStatusCode.NotFound, "Flag not found")
                    AuditLoggerRegistry.logger?.log(
                        call,
                        "flag.killed",
                        "flag:${flag.key}",
                        mapOf("id" to flagId, "reason" to reason)
                    )
                    call.respond(mapFlagToResponse(flag))
                }
            }

            route("/{flagId}/restore") {
                put {
                    val flagId = call.parameters["flagId"]?.toIntOrNull()
                        ?: return@put call.respond(HttpStatusCode.BadRequest, "Invalid flag ID")

                    val flag = try {
                        flagService.restoreFlag(flagId)
                    } catch (e: ProdWriteDeniedException) {
                        return@put call.respond(
                            HttpStatusCode.Forbidden,
                            mapOf("error" to (e.message ?: "Editors cannot write flags in the prod environment"))
                        )
                    } ?: return@put call.respond(HttpStatusCode.NotFound, "Flag not found")

                    call.respond(mapFlagToResponse(flag))
                }
            }

            route("/{flagId}/permanent") {
                delete {
                    val flagId = call.parameters["flagId"]?.toIntOrNull()
                        ?: return@delete call.respond(HttpStatusCode.BadRequest, "Invalid flag ID")

                    val flag = flagService.getFlagIncludeDeleted(flagId)
                        ?: return@delete call.respond(HttpStatusCode.NotFound, "Flag not found")
                    try {
                        flagService.permanentDeleteFlag(flagId)
                    } catch (e: ProdWriteDeniedException) {
                        return@delete call.respond(
                            HttpStatusCode.Forbidden,
                            mapOf("error" to (e.message ?: "Editors cannot write flags in the prod environment"))
                        )
                    }
                    AuditLoggerRegistry.logger?.log(
                        call,
                        "flag.permanently_deleted",
                        "flag:${flag.key}",
                        mapOf("id" to flagId)
                    )
                    call.respond(HttpStatusCode.OK)
                }
            }
        }
    }
    }
}

private fun isDuplicateFlagKey(error: Throwable): Boolean {
    var current: Throwable? = error
    while (current != null) {
        val message = current.message.orEmpty()
        if (message.contains("idx_flag_key") ||
            message.contains("duplicate key") ||
            message.contains("UNIQUE constraint failed")
        ) {
            return true
        }
        current = current.cause
    }
    return false
}

// Mappers are now centralized in flagent.route.mapper.ResponseMappers
