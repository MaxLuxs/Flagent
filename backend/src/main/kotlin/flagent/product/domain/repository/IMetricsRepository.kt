package flagent.product.domain.repository

import flagent.product.domain.entity.MetricAggregation
import flagent.product.domain.entity.MetricDataPoint
import flagent.product.domain.entity.MetricsOverviewResponse
import flagent.product.domain.entity.MetricOverviewRecord
import flagent.product.domain.entity.VariantConversionStats

interface IMetricsRepository {
    suspend fun save(metric: MetricDataPoint): MetricDataPoint
    suspend fun saveBatch(metrics: List<MetricDataPoint>): List<MetricDataPoint>
    suspend fun findByFlagId(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType? = null,
        variantId: Int? = null,
        tenantId: String? = null,
        limit: Int? = null
    ): List<MetricDataPoint>
    suspend fun findByFlagKey(
        flagKey: String,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType? = null,
        variantId: Int? = null,
        tenantId: String? = null,
        limit: Int? = null
    ): List<MetricDataPoint>
    suspend fun getAggregation(
        flagId: Int,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        variantId: Int? = null,
        tenantId: String? = null
    ): MetricAggregation?
    suspend fun getAggregations(
        flagIds: List<Int>,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        tenantId: String? = null
    ): List<MetricAggregation>
    suspend fun deleteOlderThan(timestamp: Long, tenantId: String? = null): Int
    suspend fun countByFlagId(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType? = null,
        variantId: Int? = null,
        tenantId: String? = null
    ): Int
    suspend fun findMetricsInTimeRange(
        startTime: Long,
        endTime: Long,
        tenantId: String? = null
    ): List<MetricOverviewRecord>

    suspend fun getOverview(
        startTime: Long,
        endTime: Long,
        tenantId: String? = null,
        topLimit: Int = 10,
        timeBucketMs: Long = 3600_000
    ): MetricsOverviewResponse

    suspend fun getConversionStatsByVariant(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        tenantId: String?
    ): Pair<String, List<VariantConversionStats>>
}
