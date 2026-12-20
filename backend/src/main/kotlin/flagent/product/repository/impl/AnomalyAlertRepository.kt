package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.AnomalyAlert
import flagent.product.domain.entity.AnomalyDetectionConfig
import flagent.product.domain.entity.MetricDataPoint
import flagent.product.domain.repository.IAnomalyAlertRepository
import flagent.product.repository.tables.AnomalyAlerts
import flagent.product.repository.tables.AnomalyDetectionConfigs
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import java.time.LocalDateTime

/**
 * Anomaly alert and detection config repository implementation (enterprise).
 */
class AnomalyAlertRepository(
    private val context: EnterpriseBackendContext
) : IAnomalyAlertRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T = context.runTransactionSuspend { block() }

    override suspend fun saveAlert(alert: AnomalyAlert): AnomalyAlert = dbQuery {
        val now = LocalDateTime.now()
        val id = AnomalyAlerts.insert {
            it[flagId] = alert.flagId
            it[flagKey] = alert.flagKey
            it[variantId] = alert.variantId
            it[variantKey] = alert.variantKey
            it[anomalyType] = alert.anomalyType.name
            it[severity] = alert.severity.name
            it[detectedAt] = alert.detectedAt
            it[metricType] = alert.metricType.name
            it[metricValue] = alert.metricValue.toBigDecimal()
            it[expectedValue] = alert.expectedValue.toBigDecimal()
            it[zScore] = alert.zScore.toBigDecimal()
            it[message] = alert.message
            it[actionTaken] = alert.actionTaken?.name
            it[actionTakenAt] = alert.actionTakenAt
            it[resolved] = alert.resolved
            it[resolvedAt] = alert.resolvedAt
            it[tenantId] = alert.tenantId
            it[createdAt] = now
            it[updatedAt] = now
        }[AnomalyAlerts.id].value
        alert.copy(id = id)
    }

    override suspend fun findAlertById(id: Int, tenantId: String?): AnomalyAlert? = dbQuery {
        val cond = listOf(AnomalyAlerts.id eq id) +
            (tenantId?.let { listOf(AnomalyAlerts.tenantId eq it) } ?: listOf(AnomalyAlerts.tenantId.isNull()))
        AnomalyAlerts.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toAlert() }.singleOrNull()
    }

    override suspend fun findAlertsByFlagId(
        flagId: Int,
        resolved: Boolean?,
        severity: AnomalyAlert.Severity?,
        limit: Int,
        tenantId: String?
    ): List<AnomalyAlert> = dbQuery {
        val cond = listOf(AnomalyAlerts.flagId eq flagId) +
            (resolved?.let { listOf(AnomalyAlerts.resolved eq it) } ?: emptyList()) +
            (severity?.let { listOf(AnomalyAlerts.severity eq it.name) } ?: emptyList()) +
            (tenantId?.let { listOf(AnomalyAlerts.tenantId eq it) } ?: listOf(AnomalyAlerts.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        AnomalyAlerts.selectAll()
            .where { whereOp }
            .orderBy(AnomalyAlerts.detectedAt, SortOrder.DESC)
            .limit(limit)
            .map { it.toAlert() }
    }

    override suspend fun findUnresolvedAlerts(flagId: Int?, tenantId: String?): List<AnomalyAlert> = dbQuery {
        val cond = listOf(AnomalyAlerts.resolved eq false) +
            (flagId?.let { listOf(AnomalyAlerts.flagId eq it) } ?: emptyList()) +
            (tenantId?.let { listOf(AnomalyAlerts.tenantId eq it) } ?: listOf(AnomalyAlerts.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        AnomalyAlerts.selectAll()
            .where { whereOp }
            .orderBy(AnomalyAlerts.detectedAt, SortOrder.DESC)
            .map { it.toAlert() }
    }

    override suspend fun updateAlert(alert: AnomalyAlert): AnomalyAlert = dbQuery {
        val now = LocalDateTime.now()
        AnomalyAlerts.update({ AnomalyAlerts.id eq alert.id }) {
            it[actionTaken] = alert.actionTaken?.name
            it[actionTakenAt] = alert.actionTakenAt
            it[resolved] = alert.resolved
            it[resolvedAt] = alert.resolvedAt
            it[updatedAt] = now
        }
        alert
    }

    override suspend fun markResolved(alertId: Int, tenantId: String?): AnomalyAlert? = dbQuery {
        val cond = listOf(AnomalyAlerts.id eq alertId) +
            (tenantId?.let { listOf(AnomalyAlerts.tenantId eq it) } ?: listOf(AnomalyAlerts.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val row = AnomalyAlerts.selectAll().where { whereOp }.singleOrNull() ?: return@dbQuery null
        val alert = row.toAlert()
        val now = LocalDateTime.now()
        val resolvedAtMs = System.currentTimeMillis()
        AnomalyAlerts.update({ whereOp }) {
            it[AnomalyAlerts.resolved] = true
            it[AnomalyAlerts.resolvedAt] = resolvedAtMs
            it[AnomalyAlerts.updatedAt] = now
        }
        alert.copy(resolved = true, resolvedAt = resolvedAtMs)
    }

    override suspend fun deleteOlderThan(timestamp: Long, tenantId: String?): Int = dbQuery {
        val cond = listOf(AnomalyAlerts.detectedAt less timestamp) +
            (tenantId?.let { listOf(AnomalyAlerts.tenantId eq it) } ?: listOf(AnomalyAlerts.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val count = AnomalyAlerts.select(AnomalyAlerts.id).where { whereOp }.count().toInt()
        AnomalyAlerts.deleteWhere { whereOp }
        count
    }

    override suspend fun saveConfig(config: AnomalyDetectionConfig): AnomalyDetectionConfig = dbQuery {
        val existing = AnomalyDetectionConfigs.selectAll().where { AnomalyDetectionConfigs.flagId eq config.flagId }.singleOrNull()
        val now = LocalDateTime.now()
        if (existing != null) {
            AnomalyDetectionConfigs.update({ AnomalyDetectionConfigs.flagId eq config.flagId }) {
                it[enabled] = config.enabled
                it[zScoreThreshold] = config.zScoreThreshold.toBigDecimal()
                it[errorRateThreshold] = config.errorRateThreshold.toBigDecimal()
                it[successRateThreshold] = config.successRateThreshold.toBigDecimal()
                it[latencyThresholdMs] = config.latencyThresholdMs.toBigDecimal()
                it[conversionRateThreshold] = config.conversionRateThreshold.toBigDecimal()
                it[minSampleSize] = config.minSampleSize
                it[windowSizeMs] = config.windowSizeMs
                it[autoKillSwitch] = config.autoKillSwitch
                it[autoRollback] = config.autoRollback
                it[tenantId] = config.tenantId
                it[updatedAt] = now
            }
        } else {
            AnomalyDetectionConfigs.insert {
                it[flagId] = config.flagId
                it[enabled] = config.enabled
                it[zScoreThreshold] = config.zScoreThreshold.toBigDecimal()
                it[errorRateThreshold] = config.errorRateThreshold.toBigDecimal()
                it[successRateThreshold] = config.successRateThreshold.toBigDecimal()
                it[latencyThresholdMs] = config.latencyThresholdMs.toBigDecimal()
                it[conversionRateThreshold] = config.conversionRateThreshold.toBigDecimal()
                it[minSampleSize] = config.minSampleSize
                it[windowSizeMs] = config.windowSizeMs
                it[autoKillSwitch] = config.autoKillSwitch
                it[autoRollback] = config.autoRollback
                it[tenantId] = config.tenantId
                it[createdAt] = now
                it[updatedAt] = now
            }
        }
        config
    }

    override suspend fun findConfigByFlagId(flagId: Int, tenantId: String?): AnomalyDetectionConfig? = dbQuery {
        val cond = listOf(AnomalyDetectionConfigs.flagId eq flagId) +
            (tenantId?.let { listOf(AnomalyDetectionConfigs.tenantId eq it) } ?: listOf(AnomalyDetectionConfigs.tenantId.isNull()))
        AnomalyDetectionConfigs.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toConfig() }.singleOrNull()
    }

    override suspend fun findEnabledConfigs(tenantId: String?): List<AnomalyDetectionConfig> = dbQuery {
        val cond = listOf(AnomalyDetectionConfigs.enabled eq true) +
            (tenantId?.let { listOf(AnomalyDetectionConfigs.tenantId eq it) } ?: listOf(AnomalyDetectionConfigs.tenantId.isNull()))
        AnomalyDetectionConfigs.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toConfig() }
    }

    override suspend fun updateConfig(config: AnomalyDetectionConfig): AnomalyDetectionConfig = dbQuery {
        val now = LocalDateTime.now()
        AnomalyDetectionConfigs.update({ AnomalyDetectionConfigs.flagId eq config.flagId }) {
            it[enabled] = config.enabled
            it[zScoreThreshold] = config.zScoreThreshold.toBigDecimal()
            it[errorRateThreshold] = config.errorRateThreshold.toBigDecimal()
            it[successRateThreshold] = config.successRateThreshold.toBigDecimal()
            it[latencyThresholdMs] = config.latencyThresholdMs.toBigDecimal()
            it[conversionRateThreshold] = config.conversionRateThreshold.toBigDecimal()
            it[minSampleSize] = config.minSampleSize
            it[windowSizeMs] = config.windowSizeMs
            it[autoKillSwitch] = config.autoKillSwitch
            it[autoRollback] = config.autoRollback
            it[tenantId] = config.tenantId
            it[updatedAt] = now
        }
        config
    }

    override suspend fun deleteConfig(flagId: Int, tenantId: String?): Boolean = dbQuery {
        val cond = listOf(AnomalyDetectionConfigs.flagId eq flagId) +
            (tenantId?.let { listOf(AnomalyDetectionConfigs.tenantId eq it) } ?: listOf(AnomalyDetectionConfigs.tenantId.isNull()))
        AnomalyDetectionConfigs.deleteWhere { cond.reduce { a, b -> a and b } } > 0
    }

    private fun ResultRow.toAlert() = AnomalyAlert(
        id = this[AnomalyAlerts.id].value,
        flagId = this[AnomalyAlerts.flagId],
        flagKey = this[AnomalyAlerts.flagKey],
        variantId = this[AnomalyAlerts.variantId],
        variantKey = this[AnomalyAlerts.variantKey],
        anomalyType = AnomalyAlert.AnomalyType.valueOf(this[AnomalyAlerts.anomalyType]),
        severity = AnomalyAlert.Severity.valueOf(this[AnomalyAlerts.severity]),
        detectedAt = this[AnomalyAlerts.detectedAt],
        metricType = MetricDataPoint.MetricType.valueOf(this[AnomalyAlerts.metricType]),
        metricValue = this[AnomalyAlerts.metricValue].toDouble(),
        expectedValue = this[AnomalyAlerts.expectedValue].toDouble(),
        zScore = this[AnomalyAlerts.zScore].toDouble(),
        message = this[AnomalyAlerts.message],
        actionTaken = this[AnomalyAlerts.actionTaken]?.let { AnomalyAlert.ActionTaken.valueOf(it) },
        actionTakenAt = this[AnomalyAlerts.actionTakenAt],
        resolved = this[AnomalyAlerts.resolved],
        resolvedAt = this[AnomalyAlerts.resolvedAt],
        tenantId = this[AnomalyAlerts.tenantId]
    )

    private fun ResultRow.toConfig() = AnomalyDetectionConfig(
        flagId = this[AnomalyDetectionConfigs.flagId],
        enabled = this[AnomalyDetectionConfigs.enabled],
        zScoreThreshold = this[AnomalyDetectionConfigs.zScoreThreshold].toDouble(),
        errorRateThreshold = this[AnomalyDetectionConfigs.errorRateThreshold].toDouble(),
        successRateThreshold = this[AnomalyDetectionConfigs.successRateThreshold].toDouble(),
        latencyThresholdMs = this[AnomalyDetectionConfigs.latencyThresholdMs].toDouble(),
        conversionRateThreshold = this[AnomalyDetectionConfigs.conversionRateThreshold].toDouble(),
        minSampleSize = this[AnomalyDetectionConfigs.minSampleSize],
        windowSizeMs = this[AnomalyDetectionConfigs.windowSizeMs],
        autoKillSwitch = this[AnomalyDetectionConfigs.autoKillSwitch],
        autoRollback = this[AnomalyDetectionConfigs.autoRollback],
        tenantId = this[AnomalyDetectionConfigs.tenantId]
    )
}
