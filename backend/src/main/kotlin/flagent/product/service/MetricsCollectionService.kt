package flagent.product.service

import flagent.product.domain.entity.MetricDataPoint
import flagent.product.domain.entity.MetricsOverviewResponse
import flagent.product.domain.repository.IMetricsRepository
import flagent.product.domain.usecase.CollectMetricUseCase

/**
 * MetricsCollectionService - collects and stores metrics for flags (enterprise).
 */
class MetricsCollectionService(
    private val metricsRepository: IMetricsRepository,
    private val collectMetricUseCase: CollectMetricUseCase = CollectMetricUseCase()
) {
    suspend fun collectMetric(metric: MetricDataPoint): Result<MetricDataPoint> {
        val result = collectMetricUseCase.invoke(metric)
        return if (result.success && result.metric != null) {
            try { Result.success(metricsRepository.save(result.metric)) } catch (e: Exception) { Result.failure(e) }
        } else Result.failure(Exception(result.error ?: "Unknown error"))
    }

    suspend fun collectMetricsBatch(metrics: List<MetricDataPoint>): CollectMetricUseCase.BatchCollectionResult {
        val validationResult = collectMetricUseCase.invokeBatch(metrics)
        return try {
            val saved = if (validationResult.successful.isNotEmpty()) metricsRepository.saveBatch(validationResult.successful) else emptyList()
            CollectMetricUseCase.BatchCollectionResult(successful = saved, failed = validationResult.failed, totalCount = metrics.size)
        } catch (e: Exception) {
            CollectMetricUseCase.BatchCollectionResult(successful = emptyList(), failed = validationResult.failed + listOf("Database error: ${e.message}"), totalCount = metrics.size)
        }
    }

    suspend fun getMetricsByFlagId(flagId: Int, startTime: Long, endTime: Long, metricType: MetricDataPoint.MetricType? = null, variantId: Int? = null, tenantId: String? = null, limit: Int? = null): List<MetricDataPoint> =
        metricsRepository.findByFlagId(flagId, startTime, endTime, metricType, variantId, tenantId, limit)

    suspend fun getMetricsByFlagKey(flagKey: String, startTime: Long, endTime: Long, metricType: MetricDataPoint.MetricType? = null, variantId: Int? = null, tenantId: String? = null, limit: Int? = null): List<MetricDataPoint> =
        metricsRepository.findByFlagKey(flagKey, startTime, endTime, metricType, variantId, tenantId, limit)

    suspend fun getAggregation(flagId: Int, metricType: MetricDataPoint.MetricType, windowStartMs: Long, windowEndMs: Long, variantId: Int? = null, tenantId: String? = null) =
        metricsRepository.getAggregation(flagId, metricType, windowStartMs, windowEndMs, variantId, tenantId)

    suspend fun cleanupOldMetrics(olderThanMs: Long, tenantId: String? = null): Int =
        metricsRepository.deleteOlderThan(olderThanMs, tenantId)

    suspend fun getOverview(startTime: Long, endTime: Long, tenantId: String?, topLimit: Int = 10, timeBucketMs: Long = 3600_000): MetricsOverviewResponse =
        metricsRepository.getOverview(startTime, endTime, tenantId, topLimit, timeBucketMs)
}
