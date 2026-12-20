package flagent.product.domain.entity

import kotlinx.serialization.Serializable

/**
 * MetricDataPoint - represents a single metric data point for a flag evaluation.
 */
@Serializable
data class MetricDataPoint(
    val id: Long = 0,
    val flagId: Int,
    val flagKey: String,
    val segmentId: Int?,
    val variantId: Int?,
    val variantKey: String?,
    val metricType: MetricType,
    val metricValue: Double,
    val timestamp: Long,
    val entityId: String?,
    val tenantId: String? = null
) {
    @Serializable
    enum class MetricType {
        SUCCESS_RATE,
        ERROR_RATE,
        CONVERSION_RATE,
        LATENCY_MS,
        RESPONSE_TIME_MS,
        CRASH_RATE,
        CUSTOM
    }

    fun isCritical(threshold: Double): Boolean {
        return when (metricType) {
            MetricType.ERROR_RATE, MetricType.CRASH_RATE -> metricValue > threshold
            MetricType.SUCCESS_RATE -> metricValue < threshold
            MetricType.LATENCY_MS, MetricType.RESPONSE_TIME_MS -> metricValue > threshold
            MetricType.CONVERSION_RATE -> metricValue < threshold
            MetricType.CUSTOM -> false
        }
    }
}

/**
 * MetricAggregation - aggregated metrics for a time window.
 */
@Serializable
data class MetricAggregation(
    val flagId: Int,
    val flagKey: String,
    val variantId: Int?,
    val variantKey: String?,
    val metricType: MetricDataPoint.MetricType,
    val avgValue: Double,
    val minValue: Double,
    val maxValue: Double,
    val stdDev: Double,
    val count: Int,
    val windowStartMs: Long,
    val windowEndMs: Long,
    val tenantId: String? = null
) {
    fun zScore(value: Double): Double {
        return if (stdDev > 0) (value - avgValue) / stdDev else 0.0
    }

    fun isAnomaly(value: Double, threshold: Double = 3.0): Boolean {
        return kotlin.math.abs(zScore(value)) > threshold
    }
}

/**
 * Minimal metric record for global overview aggregation.
 */
data class MetricOverviewRecord(
    val timestamp: Long,
    val flagId: Int,
    val flagKey: String
)

/**
 * Response for GET /api/v1/metrics/overview - global metrics aggregation.
 */
@Serializable
data class MetricsOverviewResponse(
    val totalEvaluations: Long,
    val uniqueFlags: Int,
    val topFlags: List<TopFlagEntry>,
    val timeSeries: List<TimeSeriesEntry>
)

@Serializable
data class TopFlagEntry(
    val flagId: Int,
    val flagKey: String,
    val evaluationCount: Long
)

@Serializable
data class TimeSeriesEntry(
    val timestamp: Long,
    val count: Long
)
