package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.SmartRolloutConfig
import flagent.product.domain.entity.SmartRolloutHistory
import flagent.product.domain.repository.ISmartRolloutRepository
import flagent.product.repository.tables.SmartRolloutConfigs
import flagent.product.repository.tables.SmartRolloutHistory as SmartRolloutHistoryTable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * Smart rollout repository implementation (enterprise).
 */
class SmartRolloutRepository(
    private val context: EnterpriseBackendContext
) : ISmartRolloutRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T = context.runTransactionSuspend { block() }

    override suspend fun saveConfig(config: SmartRolloutConfig): SmartRolloutConfig = dbQuery {
        val now = LocalDateTime.now()
        val id = SmartRolloutConfigs.insert {
            it[flagId] = config.flagId
            it[segmentId] = config.segmentId
            it[enabled] = config.enabled
            it[targetRolloutPercent] = config.targetRolloutPercent
            it[currentRolloutPercent] = config.currentRolloutPercent
            it[incrementPercent] = config.incrementPercent
            it[incrementIntervalMs] = config.incrementIntervalMs
            it[successRateThreshold] = config.successRateThreshold.toBigDecimal()
            it[errorRateThreshold] = config.errorRateThreshold.toBigDecimal()
            it[crashRateThreshold] = config.crashRateThreshold.toBigDecimal()
            it[conversionRateThreshold] = config.conversionRateThreshold?.toBigDecimal()
            it[minSampleSize] = config.minSampleSize
            it[autoRollback] = config.autoRollback
            it[rollbackOnAnomaly] = config.rollbackOnAnomaly
            it[pauseOnAnomaly] = config.pauseOnAnomaly
            it[notifyOnIncrement] = config.notifyOnIncrement
            it[lastIncrementAt] = config.lastIncrementAt
            it[completedAt] = config.completedAt
            it[status] = config.status.name
            it[tenantId] = config.tenantId
            it[createdAt] = now
            it[updatedAt] = now
        }[SmartRolloutConfigs.id].value
        config.copy(id = id)
    }

    override suspend fun findConfigById(id: Int, tenantId: String?): SmartRolloutConfig? = dbQuery {
        val cond = listOf(SmartRolloutConfigs.id eq id) +
            (tenantId?.let { listOf(SmartRolloutConfigs.tenantId eq it) } ?: listOf(SmartRolloutConfigs.tenantId.isNull()))
        SmartRolloutConfigs.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toConfig() }.singleOrNull()
    }

    override suspend fun findConfigByFlagAndSegment(flagId: Int, segmentId: Int, tenantId: String?): SmartRolloutConfig? = dbQuery {
        val cond = listOf(
            SmartRolloutConfigs.flagId eq flagId,
            SmartRolloutConfigs.segmentId eq segmentId
        ) + (tenantId?.let { listOf(SmartRolloutConfigs.tenantId eq it) } ?: listOf(SmartRolloutConfigs.tenantId.isNull()))
        SmartRolloutConfigs.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toConfig() }.singleOrNull()
    }

    override suspend fun findConfigsByFlagId(flagId: Int, tenantId: String?): List<SmartRolloutConfig> = dbQuery {
        val cond = listOf(SmartRolloutConfigs.flagId eq flagId) +
            (tenantId?.let { listOf(SmartRolloutConfigs.tenantId eq it) } ?: listOf(SmartRolloutConfigs.tenantId.isNull()))
        SmartRolloutConfigs.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toConfig() }
    }

    override suspend fun findActiveConfigs(tenantId: String?): List<SmartRolloutConfig> = dbQuery {
        val cond = listOf(
            SmartRolloutConfigs.enabled eq true,
            SmartRolloutConfigs.status eq SmartRolloutConfig.RolloutStatus.IN_PROGRESS.name
        ) + (tenantId?.let { listOf(SmartRolloutConfigs.tenantId eq it) } ?: listOf(SmartRolloutConfigs.tenantId.isNull()))
        SmartRolloutConfigs.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toConfig() }
    }

    override suspend fun findEnabledConfigs(tenantId: String?): List<SmartRolloutConfig> = dbQuery {
        val cond = listOf(SmartRolloutConfigs.enabled eq true) +
            (tenantId?.let { listOf(SmartRolloutConfigs.tenantId eq it) } ?: listOf(SmartRolloutConfigs.tenantId.isNull()))
        SmartRolloutConfigs.selectAll().where { cond.reduce { a, b -> a and b } }.map { it.toConfig() }
    }

    override suspend fun updateConfig(config: SmartRolloutConfig): SmartRolloutConfig = dbQuery {
        val now = LocalDateTime.now()
        SmartRolloutConfigs.update({ SmartRolloutConfigs.id eq config.id }) {
            it[enabled] = config.enabled
            it[targetRolloutPercent] = config.targetRolloutPercent
            it[currentRolloutPercent] = config.currentRolloutPercent
            it[incrementPercent] = config.incrementPercent
            it[incrementIntervalMs] = config.incrementIntervalMs
            it[successRateThreshold] = config.successRateThreshold.toBigDecimal()
            it[errorRateThreshold] = config.errorRateThreshold.toBigDecimal()
            it[crashRateThreshold] = config.crashRateThreshold.toBigDecimal()
            it[conversionRateThreshold] = config.conversionRateThreshold?.toBigDecimal()
            it[minSampleSize] = config.minSampleSize
            it[autoRollback] = config.autoRollback
            it[rollbackOnAnomaly] = config.rollbackOnAnomaly
            it[pauseOnAnomaly] = config.pauseOnAnomaly
            it[notifyOnIncrement] = config.notifyOnIncrement
            it[lastIncrementAt] = config.lastIncrementAt
            it[completedAt] = config.completedAt
            it[status] = config.status.name
            it[updatedAt] = now
        }
        config.copy(updatedAt = now.toInstant(ZoneOffset.UTC).toEpochMilli())
    }

    override suspend fun deleteConfig(id: Int, tenantId: String?): Boolean = dbQuery {
        val cond = listOf(SmartRolloutConfigs.id eq id) +
            (tenantId?.let { listOf(SmartRolloutConfigs.tenantId eq it) } ?: listOf(SmartRolloutConfigs.tenantId.isNull()))
        SmartRolloutConfigs.deleteWhere { cond.reduce { a, b -> a and b } } > 0
    }

    override suspend fun saveHistory(history: SmartRolloutHistory): SmartRolloutHistory = dbQuery {
        val id = SmartRolloutHistoryTable.insert {
            it[rolloutConfigId] = history.rolloutConfigId
            it[flagId] = history.flagId
            it[segmentId] = history.segmentId
            it[previousPercent] = history.previousPercent
            it[newPercent] = history.newPercent
            it[reason] = history.reason
            it[successRate] = history.successRate?.toBigDecimal()
            it[errorRate] = history.errorRate?.toBigDecimal()
            it[sampleSize] = history.sampleSize
            it[timestamp] = history.timestamp
            it[tenantId] = history.tenantId
            it[createdAt] = LocalDateTime.now()
        }[SmartRolloutHistoryTable.id].value
        history.copy(id = id)
    }

    override suspend fun findHistoryByConfigId(rolloutConfigId: Int, limit: Int, tenantId: String?): List<SmartRolloutHistory> = dbQuery {
        val cond = listOf(SmartRolloutHistoryTable.rolloutConfigId eq rolloutConfigId) +
            (tenantId?.let { listOf(SmartRolloutHistoryTable.tenantId eq it) } ?: listOf(SmartRolloutHistoryTable.tenantId.isNull()))
        SmartRolloutHistoryTable.selectAll()
            .where { cond.reduce { a, b -> a and b } }
            .orderBy(SmartRolloutHistoryTable.timestamp, SortOrder.DESC)
            .limit(limit)
            .map { it.toHistory() }
    }

    override suspend fun findHistoryByFlagId(flagId: Int, limit: Int, tenantId: String?): List<SmartRolloutHistory> = dbQuery {
        val cond = listOf(SmartRolloutHistoryTable.flagId eq flagId) +
            (tenantId?.let { listOf(SmartRolloutHistoryTable.tenantId eq it) } ?: listOf(SmartRolloutHistoryTable.tenantId.isNull()))
        SmartRolloutHistoryTable.selectAll()
            .where { cond.reduce { a, b -> a and b } }
            .orderBy(SmartRolloutHistoryTable.timestamp, SortOrder.DESC)
            .limit(limit)
            .map { it.toHistory() }
    }

    override suspend fun deleteHistoryOlderThan(timestamp: Long, tenantId: String?): Int = dbQuery {
        val cond = listOf(SmartRolloutHistoryTable.timestamp less timestamp) +
            (tenantId?.let { listOf(SmartRolloutHistoryTable.tenantId eq it) } ?: listOf(SmartRolloutHistoryTable.tenantId.isNull()))
        val whereOp = cond.reduce { a, b -> a and b }
        val count = SmartRolloutHistoryTable.select(SmartRolloutHistoryTable.id).where { whereOp }.count().toInt()
        SmartRolloutHistoryTable.deleteWhere { whereOp }
        count
    }

    private fun ResultRow.toConfig() = SmartRolloutConfig(
        id = this[SmartRolloutConfigs.id].value,
        flagId = this[SmartRolloutConfigs.flagId],
        segmentId = this[SmartRolloutConfigs.segmentId],
        enabled = this[SmartRolloutConfigs.enabled],
        targetRolloutPercent = this[SmartRolloutConfigs.targetRolloutPercent],
        currentRolloutPercent = this[SmartRolloutConfigs.currentRolloutPercent],
        incrementPercent = this[SmartRolloutConfigs.incrementPercent],
        incrementIntervalMs = this[SmartRolloutConfigs.incrementIntervalMs],
        successRateThreshold = this[SmartRolloutConfigs.successRateThreshold].toDouble(),
        errorRateThreshold = this[SmartRolloutConfigs.errorRateThreshold].toDouble(),
        crashRateThreshold = this[SmartRolloutConfigs.crashRateThreshold].toDouble(),
        conversionRateThreshold = this[SmartRolloutConfigs.conversionRateThreshold]?.toDouble(),
        minSampleSize = this[SmartRolloutConfigs.minSampleSize],
        autoRollback = this[SmartRolloutConfigs.autoRollback],
        rollbackOnAnomaly = this[SmartRolloutConfigs.rollbackOnAnomaly],
        pauseOnAnomaly = this[SmartRolloutConfigs.pauseOnAnomaly],
        notifyOnIncrement = this[SmartRolloutConfigs.notifyOnIncrement],
        createdAt = this[SmartRolloutConfigs.createdAt].toInstant(ZoneOffset.UTC).toEpochMilli(),
        updatedAt = (this[SmartRolloutConfigs.updatedAt] ?: this[SmartRolloutConfigs.createdAt]).toInstant(ZoneOffset.UTC).toEpochMilli(),
        lastIncrementAt = this[SmartRolloutConfigs.lastIncrementAt],
        completedAt = this[SmartRolloutConfigs.completedAt],
        status = SmartRolloutConfig.RolloutStatus.valueOf(this[SmartRolloutConfigs.status]),
        tenantId = this[SmartRolloutConfigs.tenantId]
    )

    private fun ResultRow.toHistory() = SmartRolloutHistory(
        id = this[SmartRolloutHistoryTable.id].value,
        rolloutConfigId = this[SmartRolloutHistoryTable.rolloutConfigId],
        flagId = this[SmartRolloutHistoryTable.flagId],
        segmentId = this[SmartRolloutHistoryTable.segmentId],
        previousPercent = this[SmartRolloutHistoryTable.previousPercent],
        newPercent = this[SmartRolloutHistoryTable.newPercent],
        reason = this[SmartRolloutHistoryTable.reason],
        successRate = this[SmartRolloutHistoryTable.successRate]?.toDouble(),
        errorRate = this[SmartRolloutHistoryTable.errorRate]?.toDouble(),
        sampleSize = this[SmartRolloutHistoryTable.sampleSize],
        timestamp = this[SmartRolloutHistoryTable.timestamp],
        tenantId = this[SmartRolloutHistoryTable.tenantId]
    )
}
