package flagent.product.route

import flagent.api.constants.ApiConstants
import flagent.middleware.allowIngest
import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.MetricDataPoint
import flagent.product.middleware.tenantContextOrNull
import flagent.product.service.ExperimentInsightsService
import flagent.product.service.MetricsCollectionService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("MetricsRoutes")

/** Response for GET /flags/{flagId}/aggregation - matches frontend MetricAggregationResponse. */
@Serializable
private data class AggregationRouteResponse(
    val flagId: Int,
    val metricType: String,
    val count: Int,
    val sum: Double,
    val avg: Double,
    val min: Double,
    val max: Double,
    val windowStart: Long,
    val windowEnd: Long
)

/**
 * Metrics collection routes (enterprise).
 * All routes are under /api/v1.
 */
fun Route.configureMetricsRoutes(
    metricsCollectionService: MetricsCollectionService,
    experimentInsightsService: ExperimentInsightsService
) {
    route(ApiConstants.API_BASE_PATH) {
    post("/metrics") {
        if (!call.allowIngest()) return@post
        try {
            val tenantId = call.tenantContextOrNull()?.tenantKey
            val body = call.receive<List<MetricDataPoint>>()
            val result = metricsCollectionService.collectMetricsBatch(body.map { it.copy(tenantId = tenantId) })
            call.respond(HttpStatusCode.OK, result)
        } catch (e: Exception) {
            logger.error("Collect metrics batch failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Collect failed"))
        }
    }
    post("/metrics/single") {
        if (!call.allowIngest()) return@post
        try {
            val tenantId = call.tenantContextOrNull()?.tenantKey
            val body = call.receive<MetricDataPoint>()
            val result = metricsCollectionService.collectMetric(body.copy(tenantId = tenantId))
            result.fold(
                onSuccess = { call.respond(HttpStatusCode.Created, it) },
                onFailure = { call.respond(HttpStatusCode.BadRequest, mapOf("error" to (it.message ?: "Collect failed"))) }
            )
        } catch (e: Exception) {
            logger.error("Collect metric failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Collect failed"))
        }
    }
    withManagementAuth {
    get("/flags/{flagId}/metrics") {
        try {
            val flagId = call.parameters["flagId"]?.toIntOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
            val startTime = call.request.queryParameters["start"]?.toLongOrNull() ?: call.request.queryParameters["start_time"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing start or start_time")); return@get }
            val endTime = call.request.queryParameters["end"]?.toLongOrNull() ?: call.request.queryParameters["end_time"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing end or end_time")); return@get }
            val metricType = (call.request.queryParameters["type"] ?: call.request.queryParameters["metric_type"])?.let { typeStr ->
                try {
                    when (typeStr.uppercase()) {
                        "LATENCY" -> MetricDataPoint.MetricType.LATENCY_MS
                        else -> MetricDataPoint.MetricType.valueOf(typeStr)
                    }
                } catch (e: IllegalArgumentException) { null }
            }
            val tenantId = call.tenantContextOrNull()?.tenantKey
            val variantId = call.request.queryParameters["variantId"]?.toIntOrNull() ?: call.request.queryParameters["variant_id"]?.toIntOrNull()
            val limit = call.request.queryParameters["limit"]?.toIntOrNull()?.coerceIn(1, 10_000) ?: 1_000
            val metrics = metricsCollectionService.getMetricsByFlagId(flagId, startTime, endTime, metricType, variantId, tenantId, limit)
            call.respond(HttpStatusCode.OK, metrics)
        } catch (e: Exception) {
            logger.error("Get metrics failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get metrics failed"))
        }
    }
    get("/flags/{flagId}/experiment-insights") {
        try {
            val flagId = call.parameters["flagId"]?.toIntOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
            val startTime = call.request.queryParameters["start"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing start")); return@get }
            val endTime = call.request.queryParameters["end"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing end")); return@get }
            val tenantId = call.tenantContextOrNull()?.tenantKey
            val insights = experimentInsightsService.getExperimentInsights(flagId, startTime, endTime, tenantId)
            call.respond(HttpStatusCode.OK, insights)
        } catch (e: Exception) {
            logger.error("Get experiment insights failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get experiment insights failed"))
        }
    }
    get("/flags/{flagId}/aggregation") {
        try {
            val flagId = call.parameters["flagId"]?.toIntOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid flagId")); return@get }
            val metricTypeStr = call.request.queryParameters["metric_type"] ?: call.request.queryParameters["type"]
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing metric_type or type")); return@get }
            val metricType = try {
                when (metricTypeStr.uppercase()) {
                    "LATENCY" -> MetricDataPoint.MetricType.LATENCY_MS
                    else -> MetricDataPoint.MetricType.valueOf(metricTypeStr)
                }
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid metric_type: $metricTypeStr"))
                return@get
            }
            val windowStart = call.request.queryParameters["window_start"]?.toLongOrNull() ?: call.request.queryParameters["start"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing window_start or start")); return@get }
            val windowEnd = call.request.queryParameters["window_end"]?.toLongOrNull() ?: call.request.queryParameters["end"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing window_end or end")); return@get }
            val variantId = call.request.queryParameters["variant_id"]?.toIntOrNull() ?: call.request.queryParameters["variantId"]?.toIntOrNull()
            val tenantId = call.tenantContextOrNull()?.tenantKey

            val agg = metricsCollectionService.getAggregation(flagId, metricType, windowStart, windowEnd, variantId, tenantId)
                ?: run {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "No aggregation data for flag"))
                    return@get
                }
            val response = AggregationRouteResponse(
                flagId = agg.flagId,
                metricType = agg.metricType.name,
                count = agg.count,
                sum = agg.avgValue * agg.count,
                avg = agg.avgValue,
                min = agg.minValue,
                max = agg.maxValue,
                windowStart = agg.windowStartMs,
                windowEnd = agg.windowEndMs
            )
            call.respond(HttpStatusCode.OK, response)
        } catch (e: Exception) {
            logger.error("Get aggregation failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Get aggregation failed"))
        }
    }
    }
    }
}
