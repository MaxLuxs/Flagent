package flagent.product.domain.usecase

import flagent.product.domain.entity.MetricDataPoint
import kotlinx.serialization.Serializable

/**
 * CollectMetricUseCase - validates and prepares metrics before storage.
 */
class CollectMetricUseCase {
    data class CollectionResult(
        val success: Boolean,
        val metric: MetricDataPoint?,
        val error: String?
    )

    fun invoke(metric: MetricDataPoint): CollectionResult {
        if (metric.flagId <= 0) return CollectionResult(false, null, "Invalid flag ID: ${metric.flagId}")
        if (metric.flagKey.isBlank()) return CollectionResult(false, null, "Flag key cannot be blank")
        if (!isValidMetricValue(metric)) return CollectionResult(false, null, "Invalid metric value: ${metric.metricValue} for type ${metric.metricType}")
        if (metric.timestamp <= 0) return CollectionResult(false, null, "Invalid timestamp: ${metric.timestamp}")
        val normalizedMetric = normalizeMetric(metric)
        return CollectionResult(true, normalizedMetric, null)
    }

    private fun isValidMetricValue(metric: MetricDataPoint): Boolean = when (metric.metricType) {
        MetricDataPoint.MetricType.SUCCESS_RATE, MetricDataPoint.MetricType.ERROR_RATE, MetricDataPoint.MetricType.CONVERSION_RATE, MetricDataPoint.MetricType.CRASH_RATE ->
            metric.metricValue in 0.0..100.0 // Allow both 0.0-1.0 and 0-100 ranges (will be normalized)
        MetricDataPoint.MetricType.LATENCY_MS, MetricDataPoint.MetricType.RESPONSE_TIME_MS ->
            metric.metricValue >= 0.0
        MetricDataPoint.MetricType.CUSTOM -> true
    }

    private fun normalizeMetric(metric: MetricDataPoint): MetricDataPoint {
        val normalizedValue = when (metric.metricType) {
            MetricDataPoint.MetricType.SUCCESS_RATE, MetricDataPoint.MetricType.ERROR_RATE, MetricDataPoint.MetricType.CONVERSION_RATE, MetricDataPoint.MetricType.CRASH_RATE ->
                if (metric.metricValue > 1.0 && metric.metricValue <= 100.0) metric.metricValue / 100.0 else metric.metricValue
            else -> metric.metricValue
        }
        return if (normalizedValue != metric.metricValue) metric.copy(metricValue = normalizedValue) else metric
    }

    fun invokeBatch(metrics: List<MetricDataPoint>): BatchCollectionResult {
        val results = metrics.map { invoke(it) }
        return BatchCollectionResult(
            successful = results.filter { it.success }.mapNotNull { it.metric },
            failed = results.filter { !it.success }.map { it.error ?: "Unknown error" },
            totalCount = metrics.size
        )
    }

    @Serializable
    data class BatchCollectionResult(
        val successful: List<MetricDataPoint>,
        val failed: List<String>,
        val totalCount: Int
    ) {
        val successCount: Int get() = successful.size
        val failureCount: Int get() = failed.size
        val successRate: Double get() = if (totalCount > 0) successCount.toDouble() / totalCount else 0.0
    }
}
