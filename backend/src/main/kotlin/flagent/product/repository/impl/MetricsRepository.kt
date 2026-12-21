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
import flagent.product.repository.tables.MetricAggBuckets
import flagent.product.repository.tables.MetricDataPoints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import mu.KotlinLogging
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.statements.StatementType
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private val logger = KotlinLogging.logger {}

/**
 * Metrics repository implementation (enterprise).
 *
 * Raw points stay in [MetricDataPoints]. Minute rollups live in [MetricAggBuckets].
 * Ingest only writes raw rows synchronously; bucket deltas are coalesced in-memory and
 * flushed by a single background writer so hot PK upserts do not serialize under k6.
 */
class MetricsRepository(
    private val context: EnterpriseBackendContext
) : IMetricsRepository {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val pendingBuckets = ConcurrentHashMap<BucketKey, AggState>()

    init {
        scope.launch {
            while (isActive) {
                delay(FLUSH_INTERVAL_MS)
                flushPendingBuckets()
            }
        }
    }

    private suspend fun <T> dbQuery(block: suspend () -> T): T = context.runTransactionSuspend { block() }

    override suspend fun save(metric: MetricDataPoint): MetricDataPoint {
        val saved = dbQuery {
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
        enqueueAggBuckets(listOf(metric))
        return saved
    }

    override suspend fun saveBatch(metrics: List<MetricDataPoint>): List<MetricDataPoint> {
        if (metrics.isEmpty()) return emptyList()
        val saved = dbQuery {
            val now = LocalDateTime.now()
            val rows = MetricDataPoints.batchInsert(metrics) { m ->
                this[MetricDataPoints.flagId] = m.flagId
                this[MetricDataPoints.flagKey] = m.flagKey
                this[MetricDataPoints.segmentId] = m.segmentId
                this[MetricDataPoints.variantId] = m.variantId
                this[MetricDataPoints.variantKey] = m.variantKey
                this[MetricDataPoints.metricType] = m.metricType.name
                this[MetricDataPoints.metricValue] = m.metricValue.toBigDecimal()
                this[MetricDataPoints.timestamp] = m.timestamp
                this[MetricDataPoints.entityId] = m.entityId
                this[MetricDataPoints.tenantId] = m.tenantId
                this[MetricDataPoints.createdAt] = now
            }
            metrics.mapIndexed { i, m -> m.copy(id = rows[i][MetricDataPoints.id].value) }
        }
        enqueueAggBuckets(metrics)
        return saved
    }

    override suspend fun findByFlagId(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType?,
        variantId: Int?,
        tenantId: String?,
        limit: Int?
    ): List<MetricDataPoint> = dbQuery {
        val cond = listOf(
            MetricDataPoints.flagId eq flagId,
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime
        ) + tenantFilter(tenantId) + variantFilter(variantId) +
            (metricType?.let { listOf(MetricDataPoints.metricType eq it.name) } ?: emptyList())
        val whereOp = cond.reduce { a, b -> a and b }
        val query = MetricDataPoints.selectAll().where { whereOp }
            .orderBy(MetricDataPoints.timestamp, SortOrder.DESC)
        (if (limit != null) query.limit(limit) else query).map { it.toMetricDataPoint() }
    }

    override suspend fun findByFlagKey(
        flagKey: String,
        startTime: Long,
        endTime: Long,
        metricType: MetricDataPoint.MetricType?,
        variantId: Int?,
        tenantId: String?,
        limit: Int?
    ): List<MetricDataPoint> = dbQuery {
        val cond = listOf(
            MetricDataPoints.flagKey eq flagKey,
            MetricDataPoints.timestamp greaterEq startTime,
            MetricDataPoints.timestamp lessEq endTime
        ) + tenantFilter(tenantId) + variantFilter(variantId) +
            (metricType?.let { listOf(MetricDataPoints.metricType eq it.name) } ?: emptyList())
        val whereOp = cond.reduce { a, b -> a and b }
        val query = MetricDataPoints.selectAll().where { whereOp }
            .orderBy(MetricDataPoints.timestamp, SortOrder.DESC)
        (if (limit != null) query.limit(limit) else query).map { it.toMetricDataPoint() }
    }

    override suspend fun getAggregation(
        flagId: Int,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        variantId: Int?,
        tenantId: String?
    ): MetricAggregation? {
        val pending = pendingTotals(flagId, metricType, windowStartMs, windowEndMs, variantId, tenantId)
        val fromDb = dbQuery {
            aggregateFromBuckets(flagId, metricType, windowStartMs, windowEndMs, variantId, tenantId)
        }
        val merged = mergeAggregations(fromDb, pending, flagId, metricType, windowStartMs, windowEndMs, variantId, tenantId)
        if (merged != null) return merged
        // Pre-rollup historical rows only; avoid under concurrent ingest (pending/buckets cover that path).
        return dbQuery {
            aggregateMetricsRaw(flagId, metricType, windowStartMs, windowEndMs, variantId, tenantId)
        }
    }

    override suspend fun getAggregations(
        flagIds: List<Int>,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        tenantId: String?
    ): List<MetricAggregation> {
        return flagIds.mapNotNull { flagId ->
            getAggregation(flagId, metricType, windowStartMs, windowEndMs, null, tenantId)
        }
    }

    override suspend fun deleteOlderThan(timestamp: Long, tenantId: String?): Int = dbQuery {
        val cond = listOf(MetricDataPoints.timestamp less timestamp) +
            (tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val count = MetricDataPoints.select(MetricDataPoints.id).where { whereOp }.count().toInt()
        MetricDataPoints.deleteWhere { whereOp }
        val tenantKey = tenantId ?: ""
        MetricAggBuckets.deleteWhere {
            (MetricAggBuckets.bucketStartMs less (timestamp - BUCKET_MS)) and
                (MetricAggBuckets.tenantKey eq tenantKey)
        }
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
        ) + tenantFilter(tenantId) + variantFilter(variantId) +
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

    private fun tenantFilter(tenantId: String?) =
        tenantId?.let { listOf(MetricDataPoints.tenantId eq it) } ?: listOf(MetricDataPoints.tenantId.isNull())

    private fun variantFilter(variantId: Int?) =
        variantId?.let { listOf(MetricDataPoints.variantId eq it) } ?: emptyList()

    private data class BucketKey(
        val flagId: Int,
        val metricType: String,
        val tenantKey: String,
        val variantKey: Int,
        val bucketStartMs: Long
    )

    private class AggState {
        @Volatile var flagKey: String = ""
        var cnt: Long = 0
        var sum: Double = 0.0
        var sumSq: Double = 0.0
        var minV: Double = Double.POSITIVE_INFINITY
        var maxV: Double = Double.NEGATIVE_INFINITY
    }

    private data class AggTotals(
        val cnt: Long,
        val sum: Double,
        val sumSq: Double,
        val minV: Double,
        val maxV: Double,
        val flagKey: String
    )

    private fun enqueueAggBuckets(points: List<MetricDataPoint>) {
        if (points.isEmpty()) return
        for (p in points) {
            val key = BucketKey(
                flagId = p.flagId,
                metricType = p.metricType.name,
                tenantKey = p.tenantId ?: "",
                variantKey = p.variantId ?: -1,
                bucketStartMs = (p.timestamp / BUCKET_MS) * BUCKET_MS
            )
            val value = p.metricValue
            pendingBuckets.compute(key) { _, existing ->
                val state = existing ?: AggState()
                synchronized(state) {
                    state.flagKey = p.flagKey
                    state.cnt += 1
                    state.sum += value
                    state.sumSq += value * value
                    if (value < state.minV) state.minV = value
                    if (value > state.maxV) state.maxV = value
                }
                state
            }
        }
    }

    private suspend fun flushPendingBuckets() {
        if (pendingBuckets.isEmpty()) return
        val snapshot = LinkedHashMap<BucketKey, AggState>()
        for (key in pendingBuckets.keys.toList()) {
            val state = pendingBuckets.remove(key) ?: continue
            snapshot[key] = state
        }
        if (snapshot.isEmpty()) return
        try {
            dbQuery { upsertAggStates(snapshot) }
        } catch (e: Exception) {
            logger.warn(e) { "metric_agg_buckets flush failed; re-queueing ${snapshot.size} keys" }
            snapshot.forEach { (key, state) ->
                pendingBuckets.compute(key) { _, existing ->
                    if (existing == null) state
                    else {
                        synchronized(existing) {
                            synchronized(state) {
                                existing.flagKey = state.flagKey.ifEmpty { existing.flagKey }
                                existing.cnt += state.cnt
                                existing.sum += state.sum
                                existing.sumSq += state.sumSq
                                if (state.minV < existing.minV) existing.minV = state.minV
                                if (state.maxV > existing.maxV) existing.maxV = state.maxV
                            }
                        }
                        existing
                    }
                }
            }
        }
    }

    private fun upsertAggStates(snapshot: Map<BucketKey, AggState>) {
        val sql = """
            INSERT INTO metric_agg_buckets
                (flag_id, metric_type, tenant_key, variant_key, bucket_start_ms, flag_key, cnt, sum_v, sum_sq, min_v, max_v)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (flag_id, metric_type, tenant_key, variant_key, bucket_start_ms)
            DO UPDATE SET
                cnt = metric_agg_buckets.cnt + excluded.cnt,
                sum_v = metric_agg_buckets.sum_v + excluded.sum_v,
                sum_sq = metric_agg_buckets.sum_sq + excluded.sum_sq,
                min_v = CASE WHEN metric_agg_buckets.min_v < excluded.min_v THEN metric_agg_buckets.min_v ELSE excluded.min_v END,
                max_v = CASE WHEN metric_agg_buckets.max_v > excluded.max_v THEN metric_agg_buckets.max_v ELSE excluded.max_v END,
                flag_key = excluded.flag_key
        """.trimIndent()
        val tx = TransactionManager.current()
        for ((key, state) in snapshot) {
            val (cnt, sum, sumSq, minV, maxV, flagKey) = synchronized(state) {
                AggTotals(state.cnt, state.sum, state.sumSq, state.minV, state.maxV, state.flagKey)
            }
            if (cnt <= 0L) continue
            tx.exec(
                sql,
                listOf(
                    IntegerColumnType() to key.flagId,
                    VarCharColumnType(50) to key.metricType,
                    VarCharColumnType(255) to key.tenantKey,
                    IntegerColumnType() to key.variantKey,
                    LongColumnType() to key.bucketStartMs,
                    VarCharColumnType(64) to flagKey,
                    LongColumnType() to cnt,
                    DoubleColumnType() to sum,
                    DoubleColumnType() to sumSq,
                    DoubleColumnType() to minV,
                    DoubleColumnType() to maxV
                ),
                StatementType.INSERT
            ) {}
        }
    }

    private fun pendingTotals(
        flagId: Int,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        variantId: Int?,
        tenantId: String?
    ): AggTotals? {
        val tenantKey = tenantId ?: ""
        val bucketFrom = (windowStartMs / BUCKET_MS) * BUCKET_MS
        var cnt = 0L
        var sum = 0.0
        var sumSq = 0.0
        var minV = Double.POSITIVE_INFINITY
        var maxV = Double.NEGATIVE_INFINITY
        var flagKey = ""
        for ((key, state) in pendingBuckets) {
            if (key.flagId != flagId) continue
            if (key.metricType != metricType.name) continue
            if (key.tenantKey != tenantKey) continue
            if (variantId != null && key.variantKey != variantId) continue
            if (key.bucketStartMs < bucketFrom || key.bucketStartMs > windowEndMs) continue
            synchronized(state) {
                cnt += state.cnt
                sum += state.sum
                sumSq += state.sumSq
                if (state.minV < minV) minV = state.minV
                if (state.maxV > maxV) maxV = state.maxV
                if (flagKey.isEmpty()) flagKey = state.flagKey
            }
        }
        if (cnt <= 0L) return null
        return AggTotals(cnt, sum, sumSq, minV, maxV, flagKey)
    }

    private fun mergeAggregations(
        fromDb: MetricAggregation?,
        pending: AggTotals?,
        flagId: Int,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        variantId: Int?,
        tenantId: String?
    ): MetricAggregation? {
        if (fromDb == null && pending == null) return null
        val dbCnt = fromDb?.count?.toLong() ?: 0L
        val dbSum = (fromDb?.avgValue ?: 0.0) * dbCnt
        val dbSumSq = if (fromDb != null) {
            // rebuild second moment from avg/stdDev: E[x^2] = var + avg^2
            val avg = fromDb.avgValue
            val std = fromDb.stdDev
            (std * std + avg * avg) * dbCnt
        } else 0.0
        val cnt = dbCnt + (pending?.cnt ?: 0L)
        if (cnt <= 0L) return null
        val sum = dbSum + (pending?.sum ?: 0.0)
        val sumSq = dbSumSq + (pending?.sumSq ?: 0.0)
        val avg = sum / cnt
        val variance = (sumSq / cnt - avg * avg).coerceAtLeast(0.0)
        val minV = listOfNotNull(fromDb?.minValue, pending?.minV).minOrNull() ?: 0.0
        val maxV = listOfNotNull(fromDb?.maxValue, pending?.maxV).maxOrNull() ?: 0.0
        return MetricAggregation(
            flagId = flagId,
            flagKey = fromDb?.flagKey?.takeIf { it.isNotEmpty() } ?: pending?.flagKey.orEmpty(),
            variantId = variantId,
            variantKey = null,
            metricType = metricType,
            avgValue = avg,
            minValue = minV,
            maxValue = maxV,
            stdDev = sqrt(variance),
            count = cnt.toInt(),
            windowStartMs = windowStartMs,
            windowEndMs = windowEndMs,
            tenantId = tenantId
        )
    }

    private fun aggregateFromBuckets(
        flagId: Int,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        variantId: Int?,
        tenantId: String?
    ): MetricAggregation? {
        val tenantKey = tenantId ?: ""
        val bucketFrom = (windowStartMs / BUCKET_MS) * BUCKET_MS
        val sql = buildString {
            append(
                """
                SELECT COALESCE(SUM(cnt), 0) AS cnt,
                       COALESCE(SUM(sum_v), 0) AS sum_v,
                       COALESCE(SUM(sum_sq), 0) AS sum_sq,
                       MIN(min_v) AS min_v,
                       MAX(max_v) AS max_v,
                       MIN(flag_key) AS flag_key
                FROM metric_agg_buckets
                WHERE flag_id = ? AND metric_type = ? AND tenant_key = ?
                  AND bucket_start_ms >= ? AND bucket_start_ms <= ?
                """.trimIndent()
            )
            if (variantId != null) append(" AND variant_key = ?")
        }
        val args = mutableListOf<Pair<IColumnType<*>, Any?>>(
            IntegerColumnType() to flagId,
            VarCharColumnType(50) to metricType.name,
            VarCharColumnType(255) to tenantKey,
            LongColumnType() to bucketFrom,
            LongColumnType() to windowEndMs
        )
        if (variantId != null) args += IntegerColumnType() to variantId
        return TransactionManager.current().exec(sql, args, StatementType.SELECT) { rs ->
            if (!rs.next()) return@exec null
            val count = rs.getLong("cnt")
            if (count <= 0L) return@exec null
            val sum = rs.getDouble("sum_v")
            val sumSq = rs.getDouble("sum_sq")
            val avg = sum / count
            val variance = (sumSq / count - avg * avg).coerceAtLeast(0.0)
            MetricAggregation(
                flagId = flagId,
                flagKey = rs.getString("flag_key") ?: "",
                variantId = variantId,
                variantKey = null,
                metricType = metricType,
                avgValue = avg,
                minValue = rs.getDouble("min_v"),
                maxValue = rs.getDouble("max_v"),
                stdDev = sqrt(variance),
                count = count.toInt(),
                windowStartMs = windowStartMs,
                windowEndMs = windowEndMs,
                tenantId = tenantId
            )
        }
    }

    private fun aggregateMetricsRaw(
        flagId: Int,
        metricType: MetricDataPoint.MetricType,
        windowStartMs: Long,
        windowEndMs: Long,
        variantId: Int?,
        tenantId: String?
    ): MetricAggregation? {
        val sql = buildString {
            append(
                """
                SELECT COUNT(*) AS cnt,
                       AVG(metric_value) AS avg_v,
                       MIN(metric_value) AS min_v,
                       MAX(metric_value) AS max_v,
                       AVG(metric_value * metric_value) AS avg_sq,
                       MIN(flag_key) AS flag_key
                FROM metric_data_points
                WHERE flag_id = ? AND metric_type = ? AND "timestamp" >= ? AND "timestamp" <= ?
                """.trimIndent()
            )
            if (tenantId != null) append(" AND tenant_id = ?") else append(" AND tenant_id IS NULL")
            if (variantId != null) append(" AND variant_id = ?")
        }
        val args = mutableListOf<Pair<IColumnType<*>, Any?>>(
            IntegerColumnType() to flagId,
            VarCharColumnType(50) to metricType.name,
            LongColumnType() to windowStartMs,
            LongColumnType() to windowEndMs
        )
        if (tenantId != null) args += VarCharColumnType(255) to tenantId
        if (variantId != null) args += IntegerColumnType() to variantId
        return TransactionManager.current().exec(sql, args, StatementType.SELECT) { rs ->
            if (!rs.next()) return@exec null
            val count = rs.getInt("cnt")
            if (count <= 0) return@exec null
            val avg = rs.getDouble("avg_v")
            val avgSq = rs.getDouble("avg_sq")
            val variance = (avgSq - avg * avg).coerceAtLeast(0.0)
            MetricAggregation(
                flagId = flagId,
                flagKey = rs.getString("flag_key") ?: "",
                variantId = variantId,
                variantKey = null,
                metricType = metricType,
                avgValue = avg,
                minValue = rs.getDouble("min_v"),
                maxValue = rs.getDouble("max_v"),
                stdDev = sqrt(variance),
                count = count,
                windowStartMs = windowStartMs,
                windowEndMs = windowEndMs,
                tenantId = tenantId
            )
        }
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

    companion object {
        const val BUCKET_MS = 60_000L
        private const val FLUSH_INTERVAL_MS = 250L
    }
}
