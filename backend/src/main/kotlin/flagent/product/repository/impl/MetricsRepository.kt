package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.MetricAggregation
import flagent.product.domain.entity.MetricDataPoint
import flagent.product.domain.entity.MetricOverviewRecord
import flagent.product.domain.entity.MetricsOverviewResponse
import flagent.product.domain.entity.TimeSeriesEntry
import flagent.product.domain.entity.TopFlagEntry
import flagent.product.domain.entity.VariantConversionStats
import flagent.product.domain.repository.IMetricsRepository
import flagent.product.repository.tables.MetricDataPoints
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import java.time.LocalDateTime
import kotlin.math.sqrt
import kotlin.math.min
import kotlin.math.max

/**
 * Metrics repository implementation (enterprise).
 */
class MetricsRepository(
    private val context: EnterpriseBackendContext
) : IMetricsRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T = context.runTransactionSuspend { block() }

    override suspend fun save(metric: MetricDataPoint): MetricDataPoint = dbQuery {
        val id = MetricDataPoints.insert {
            it[flagId] = metric.flagId
            it[flagKey] = metric.flagKey
            it[segmentId] = metric.segmentId
            it[variantId] = metric.variantId
            it[variantKey] = metric.variantKey
            it[MetricDataPoints.metricType] = metric.metricType.name
            it[MetricDataPoints.metricValue] = metric.metricValue.toBigDecimal()
            it[timestamp] = metric.timestamp
            it[entityId] = metric.entityId
            it[tenantId] = metric.tenantId
            it[createdAt] = LocalDateTime.now()
        }[MetricDataPoints.id].value
        metric.copy(id = id)
    }

    override suspend fun saveBatch(metrics: List<MetricDataPoint>): List<MetricDataPoint> = dbQuery {
        metrics.map { m ->
            val id = MetricDataPoints.insert {
                it[flagId] = m.flagId
                it[flagKey] = m.flagKey
                it[segmentId] = m.segmentId
                it[variantId] = m.variantId
                it[variantKey] = m.variantKey
                it[MetricDataPoints.metricType] = m.metricType.name
                it[MetricDataPoints.metricValue] = m.metricValue.toBigDecimal()
                it[timestamp] = m.timestamp
                it[entityId] = m.entityId
                it[tenantId] = m.tenantId
                it[createdAt] = LocalDateTime.now()
            }[MetricDataPoints.id].value
            m.copy(id = id)
        }
    }

    override suspend fun findByFlagId(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType?,
        variantId: Int?,
        tenantId: String?
    ): List<MetricDataPoint> = dbQuery {
        val cond = listOf(
            MetricDataPoints.flagId eq flagId,
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime
        ) + (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull())) +
            (variantId?.let { listOf(MetricDataPoints.variantId eq it) } ?: listOf(MetricDataPoints.variantId.isNull())) +
            (metricType?.let { listOf(MetricDataPoints.metricType eq it.name) } ?: emptyList())
        val whereOp = cond.reduce { a, b -> a and b }
        MetricDataPoints.selectAll().where { whereOp }.map { it.toMetricDataPoint() }
    }

    override suspend fun findByFlagKey(
        flagKey: String,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType?,
        variantId: Int?,
        tenantId: String?
    ): List<MetricDataPoint> = dbQuery {
        val cond = listOf(
            MetricDataPoints.flagKey eq flagKey,
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime
        ) + (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull())) +
            (variantId?.let { listOf(MetricDataPoints.variantId eq it) } ?: listOf(MetricDataPoints.variantId.isNull())) +
            (metricType?.let { listOf(MetricDataPoints.metricType eq it.name) } ?: emptyList())
        val whereOp = cond.reduce { a, b -> a and b }
        MetricDataPoints.selectAll().where { whereOp }.map { it.toMetricDataPoint() }
    }

    override suspend fun getAggregation(
        flagId: Int,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        variantId: Int?,
        tenantId: String?
    ): MetricAggregation? = dbQuery {
        val cond = listOf(
            MetricDataPoints.flagId eq flagId,
            MetricDataPoints.metricType eq metricType.name,
            MetricDataPoints.timestamp greaterEq windowStartMs,
            MetricDataPoints.timestamp lessEq windowEndMs
        ) + (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull())) +
            (variantId?.let { listOf(MetricDataPoints.variantId eq it) } ?: listOf(MetricDataPoints.variantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val rows = MetricDataPoints.select(MetricDataPoints.metricValue, MetricDataPoints.flagKey).where { whereOp }.toList()
        if (rows.isEmpty()) return@dbQuery null
        val values = rows.map { it[MetricDataPoints.metricValue].toDouble() }
        val avg = values.average()
        val min = values.minOrNull() ?: 0.0
        val max = values.maxOrNull() ?: 0.0
        val variance = values.map { (it - avg).let { d -> d * d } }.average()
        val stdDev = sqrt(variance)
        val flagKey = rows.firstOrNull()?.get(MetricDataPoints.flagKey) ?: ""
        MetricAggregation(
            flagId = flagId,
            flagKey = flagKey,
            variantId = variantId,
            variantKey = null,
            metricType = metricType,
            avgValue = avg,
            minValue = min,
            maxValue = max,
            stdDev = stdDev,
            count = values.size,
            windowStartMs = windowStartMs,
            windowEndMs = windowEndMs,
            tenantId = tenantId
        )
    }

    override suspend fun getAggregations(
        flagIds: List<Int>,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        tenantId: String?
    ): List<MetricAggregation> = dbQuery {
        flagIds.mapNotNull { flagId -> getAggregation(flagId, metricType, windowStartMs, windowEndMs, null, tenantId) }
    }

    override suspend fun deleteOlderThan(timestamp: Long, tenantId: String?): Int = dbQuery {
        val cond = listOf(MetricDataPoints.timestamp less timestamp) +
            (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val count = MetricDataPoints.select(MetricDataPoints.id).where { whereOp }.count().toInt()
        MetricDataPoints.deleteWhere { whereOp }
        count
    }

    override suspend fun countByFlagId(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType?,
        variantId: Int?,
        tenantId: String?
    ): Int = dbQuery {
        val cond = listOf(
            MetricDataPoints.flagId eq flagId,
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime
        ) + (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull())) +
            (variantId?.let { listOf(MetricDataPoints.variantId eq it) } ?: listOf(MetricDataPoints.variantId.isNull())) +
            (metricType?.let { listOf(MetricDataPoints.metricType eq it.name) } ?: emptyList())
        val whereOp = cond.reduce { a, b -> a and b }
        MetricDataPoints.selectAll().where { whereOp }.count().toInt()
    }

    override suspend fun findMetricsInTimeRange(
        startTime: Long,
        endTime: Long,
        tenantId: String?
    ): List<MetricOverviewRecord> = dbQuery {
        val cond = listOf(
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime
        ) + (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        MetricDataPoints.select(MetricDataPoints.timestamp, MetricDataPoints.flagId, MetricDataPoints.flagKey)
            .where { whereOp }
            .map { MetricOverviewRecord(it[MetricDataPoints.timestamp], it[MetricDataPoints.flagId], it[MetricDataPoints.flagKey]) }
            .distinctBy { it.timestamp to it.flagId to it.flagKey }
    }

    override suspend fun getOverview(
        startTime: Long,
        endTime: Long,
        tenantId: String?,
        topLimit: Int,
        timeBucketMs: Long
    ): MetricsOverviewResponse = dbQuery {
        val cond = listOf(
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime
        ) + (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val rows = MetricDataPoints.select(MetricDataPoints.timestamp, MetricDataPoints.flagId, MetricDataPoints.flagKey)
            .where { whereOp }
            .map { Triple(it[MetricDataPoints.timestamp], it[MetricDataPoints.flagId], it[MetricDataPoints.flagKey]) }
        val totalEvaluations = rows.size.toLong()
        val uniqueFlags = rows.map { it.second }.toSet().size
        val topFlags = rows.groupBy { it.second to it.third }
            .mapValues { it.value.size.toLong() }
            .toList()
            .sortedByDescending { it.second }
            .take(topLimit)
            .map { TopFlagEntry(flagId = it.first.first, flagKey = it.first.second, evaluationCount = it.second) }
        val timeSeries = rows.groupBy { (it.first / timeBucketMs) * timeBucketMs }
            .map { TimeSeriesEntry(timestamp = it.key, count = it.value.size.toLong()) }
            .sortedBy { it.timestamp }
        MetricsOverviewResponse(
            totalEvaluations = totalEvaluations,
            uniqueFlags = uniqueFlags,
            topFlags = topFlags,
            timeSeries = timeSeries
        )
    }

    override suspend fun getConversionStatsByVariant(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        tenantId: String?
    ): Pair<String, List<VariantConversionStats>> = dbQuery {
        val cond = listOf(
            MetricDataPoints.flagId eq flagId,
            MetricDataPoints.metricType eq MetricDataPoint.MetricType.CONVERSION_RATE.name,
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime,
            MetricDataPoints.variantId.isNotNull()
        ) + (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val rows = MetricDataPoints.select(
            MetricDataPoints.variantId,
            MetricDataPoints.variantKey,
            MetricDataPoints.flagKey,
            MetricDataPoints.metricValue
        ).where { whereOp }.toList()
        if (rows.isEmpty()) return@dbQuery "" to emptyList()
        val flagKey = rows.firstOrNull()?.get(MetricDataPoints.flagKey) ?: ""
        val byVariant = rows.groupBy { it[MetricDataPoints.variantId]!! }
        val stats = byVariant.map { (vid, group) ->
            val vkey = group.firstOrNull()?.get(MetricDataPoints.variantKey)
            val n = group.size
            val sumVal = group.sumOf { it[MetricDataPoints.metricValue].toDouble() }
            val conversions = sumVal.toInt().coerceIn(0, n)
            val p = if (n > 0) conversions.toDouble() / n else 0.0
            val (ciLow, ciHigh) = wilsonScoreInterval(conversions, n)
            VariantConversionStats(
                variantId = vid,
                variantKey = vkey,
                sampleSize = n,
                conversions = conversions,
                conversionRate = p,
                confidenceIntervalLow = ciLow,
                confidenceIntervalHigh = ciHigh
            )
        }.sortedBy { it.variantId }
        flagKey to stats
    }

    private fun wilsonScoreInterval(successes: Int, n: Int): Pair<Double, Double> {
        if (n <= 0) return 0.0 to 0.0
        val z = 1.96
        val p = successes.toDouble() / n
        val denom = 1 + z * z / n
        val center = (p + z * z / (2 * n)) / denom
        val margin = z * sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / denom
        return (max(0.0, center - margin)) to min(1.0, center + margin)
    }

    private fun ResultRow.toMetricDataPoint() = MetricDataPoint(
        id = this[MetricDataPoints.id].value,
        flagId = this[MetricDataPoints.flagId],
        flagKey = this[MetricDataPoints.flagKey],
        segmentId = this[MetricDataPoints.segmentId],
        variantId = this[MetricDataPoints.variantId],
        variantKey = this[MetricDataPoints.variantKey],
        metricType = MetricDataPoint.MetricType.valueOf(this[MetricDataPoints.metricType]),
        metricValue = this[MetricDataPoints.metricValue].toDouble(),
        timestamp = this[MetricDataPoints.timestamp],
        entityId = this[MetricDataPoints.entityId],
        tenantId = this[MetricDataPoints.tenantId]
    )
}
