package flagent.product.route

import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.SmartRolloutConfig
import flagent.product.middleware.tenantContextOrNull
import flagent.product.service.SmartRolloutService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("SmartRolloutRoutes")

/**
 * Smart rollout routes (enterprise).
 */
fun Route.configureSmartRolloutRoutes(smartRolloutService: SmartRolloutService) {
    route("/flags/{flagId}/smart-rollout") {
      withManagementAuth {
        get("/configs") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val configs = smartRolloutService.getConfigsByFlagId(flagId, tenantId)
                call.respond(HttpStatusCode.OK, configs)
            } catch (e: Exception) {
                logger.error("Get smart rollout configs failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get configs failed"))
            }
        }
        post("/configs") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@post }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val request = call.receive<SmartRolloutConfig>()
                val config = smartRolloutService.createConfig(request.copy(flagId = flagId, tenantId = tenantId))
                call.respond(HttpStatusCode.Created, config)
            } catch (e: Exception) {
                logger.error("Create smart rollout config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Create config failed"))
            }
        }
        get("/configs/{configId}") {
            try {
                val configId = call.parameters["configId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid configId")); return@get }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val config = smartRolloutService.getConfigById(configId, tenantId)
                    ?: run { call.respond(HttpStatusCode.NotFound, mapOf("error" to "Config not found")); return@get }
                call.respond(HttpStatusCode.OK, config)
            } catch (e: Exception) {
                logger.error("Get smart rollout config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get config failed"))
            }
        }
        put("/configs/{configId}") {
            try {
                val configId = call.parameters["configId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid configId")); return@put }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val request = call.receive<SmartRolloutConfig>()
                val config = smartRolloutService.updateConfig(request.copy(id = configId, tenantId = tenantId))
                call.respond(HttpStatusCode.OK, config)
            } catch (e: Exception) {
                logger.error("Update smart rollout config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Update config failed"))
            }
        }
        delete("/configs/{configId}") {
            try {
                val configId = call.parameters["configId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid configId")); return@delete }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val deleted = smartRolloutService.deleteConfig(configId, tenantId)
                if (deleted) call.respond(HttpStatusCode.NoContent) else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Config not found"))
            } catch (e: Exception) {
                logger.error("Delete smart rollout config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Delete config failed"))
            }
        }
        post("/configs/{configId}/execute") {
            try {
                val configId = call.parameters["configId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid configId")); return@post }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val hasAnomaly = call.request.queryParameters["hasAnomaly"]?.toBoolean() ?: false
                val result = smartRolloutService.executeRollout(configId, hasAnomaly, tenantId)
                call.respond(HttpStatusCode.OK, result)
            } catch (e: Exception) {
                logger.error("Execute smart rollout failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Execute failed"))
            }
        }
        get("/configs/{configId}/history") {
            try {
                val configId = call.parameters["configId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid configId")); return@get }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
                val history = smartRolloutService.getHistory(configId, limit, tenantId)
                call.respond(HttpStatusCode.OK, history)
            } catch (e: Exception) {
                logger.error("Get smart rollout history failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get history failed"))
            }
        }
      }
    }
}
