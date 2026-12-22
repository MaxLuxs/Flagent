package flagent.product.route

import flagent.api.constants.ApiConstants
import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.AnomalyAlert
import flagent.product.domain.entity.AnomalyDetectionConfig
import flagent.product.middleware.tenantContextOrNull
import flagent.product.service.AnomalyDetectionService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("AnomalyRoutes")

/**
 * Anomaly detection routes (enterprise).
 * Mounted under /api/v1.
 */
fun Route.configureAnomalyRoutes(anomalyDetectionService: AnomalyDetectionService) {
    route(ApiConstants.API_BASE_PATH) {
    withManagementAuth {
    route("/flags/{flagId}/anomaly") {
        post("/detect") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@post }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val report = anomalyDetectionService.detectAnomaliesForFlag(flagId, tenantId)
                call.respond(HttpStatusCode.OK, report)
            } catch (e: Exception) {
                logger.error("Detect anomalies failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Detect failed"))
            }
        }
        get("/alerts") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val resolved = call.request.queryParameters["resolved"]?.toBoolean()
                val severity = call.request.queryParameters["severity"]?.let { AnomalyAlert.Severity.valueOf(it) }
                val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
                val alerts = anomalyDetectionService.getAlertsForFlag(flagId, resolved, severity, limit, tenantId)
                call.respond(HttpStatusCode.OK, alerts)
            } catch (e: Exception) {
                logger.error("Get anomaly alerts failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get alerts failed"))
            }
        }
        post("/alerts/{alertId}/resolve") {
            try {
                val alertId = call.parameters["alertId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid alertId")); return@post }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val alert = anomalyDetectionService.resolveAlert(alertId, tenantId)
                if (alert != null) call.respond(HttpStatusCode.OK, alert)
                else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Alert not found"))
            } catch (e: Exception) {
                logger.error("Resolve anomaly alert failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Resolve failed"))
            }
        }
        get("/config") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val config = anomalyDetectionService.getConfig(flagId, tenantId)
                if (config != null) call.respond(HttpStatusCode.OK, config)
                else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Config not found"))
            } catch (e: Exception) {
                logger.error("Get anomaly config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get config failed"))
            }
        }
        put("/config") {
            try {
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val request = call.receive<AnomalyDetectionConfig>()
                val config = anomalyDetectionService.saveConfig(request.copy(tenantId = tenantId))
                call.respond(HttpStatusCode.OK, config)
            } catch (e: Exception) {
                logger.error("Save anomaly config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Save config failed"))
            }
        }
    }
    route("/anomaly") {
        get("/config/{flagId}") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val config = anomalyDetectionService.getConfig(flagId, tenantId)
                if (config != null) call.respond(HttpStatusCode.OK, config)
                else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Config not found"))
            } catch (e: Exception) {
                logger.error("Get anomaly config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get config failed"))
            }
        }
        post("/config") {
            try {
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val request = call.receive<AnomalyDetectionConfig>()
                val config = anomalyDetectionService.saveConfig(request.copy(tenantId = tenantId))
                call.respond(HttpStatusCode.OK, config)
            } catch (e: Exception) {
                logger.error("Save anomaly config failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Save config failed"))
            }
        }
        post("/detect/{flagId}") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@post }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val report = anomalyDetectionService.detectAnomaliesForFlag(flagId, tenantId)
                call.respond(HttpStatusCode.OK, report)
            } catch (e: Exception) {
                logger.error("Detect anomalies failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Detect failed"))
            }
        }
        get("/alerts") {
            try {
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val flagId = call.request.queryParameters["flagId"]?.toIntOrNull()
                val alerts = anomalyDetectionService.getUnresolvedAlerts(flagId, tenantId)
                call.respond(HttpStatusCode.OK, alerts)
            } catch (e: Exception) {
                logger.error("Get unresolved alerts failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get alerts failed"))
            }
        }
        get("/alerts/unresolved") {
            try {
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val flagId = call.request.queryParameters["flagId"]?.toIntOrNull()
                val alerts = anomalyDetectionService.getUnresolvedAlerts(flagId, tenantId)
                call.respond(HttpStatusCode.OK, alerts)
            } catch (e: Exception) {
                logger.error("Get unresolved alerts failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get alerts failed"))
            }
        }
        get("/alerts/{flagId}") {
            try {
                val flagId = call.parameters["flagId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val resolved = call.request.queryParameters["resolved"]?.toBoolean()
                val severity = call.request.queryParameters["severity"]?.let { AnomalyAlert.Severity.valueOf(it) }
                val limit = call.request.queryParameters["limit"]?.toIntOrNull() ?: 100
                val alerts = anomalyDetectionService.getAlertsForFlag(flagId, resolved, severity, limit, tenantId)
                call.respond(HttpStatusCode.OK, alerts)
            } catch (e: Exception) {
                logger.error("Get anomaly alerts failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get alerts failed"))
            }
        }
        post("/alerts/{alertId}/resolve") {
            try {
                val alertId = call.parameters["alertId"]?.toIntOrNull()
                    ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid alertId")); return@post }
                val tenantId = call.tenantContextOrNull()?.tenantKey
                val alert = anomalyDetectionService.resolveAlert(alertId, tenantId)
                if (alert != null) call.respond(HttpStatusCode.OK, alert)
                else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Alert not found"))
            } catch (e: Exception) {
                logger.error("Resolve anomaly alert failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Resolve failed"))
            }
        }
    }
    }
    }
}
