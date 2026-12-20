package flagent.product.service

import flagent.api.CoreSegmentService
import flagent.product.domain.entity.*
import flagent.product.domain.repository.IMetricsRepository
import flagent.product.domain.repository.ISmartRolloutRepository
import flagent.product.domain.usecase.SmartRolloutUseCase

/**
 * SmartRolloutService - manages smart/automatic rollouts (enterprise).
 */
class SmartRolloutService(
    private val smartRolloutRepository: ISmartRolloutRepository,
    private val metricsRepository: IMetricsRepository,
    private val segmentService: CoreSegmentService?,
    private val slackNotificationService: SlackNotificationService? = null,
    private val smartRolloutUseCase: SmartRolloutUseCase = SmartRolloutUseCase()
) {
    suspend fun createConfig(config: SmartRolloutConfig): SmartRolloutConfig = smartRolloutRepository.saveConfig(config)
    suspend fun updateConfig(config: SmartRolloutConfig): SmartRolloutConfig = smartRolloutRepository.updateConfig(config)
    suspend fun getConfigById(id: Int, tenantId: String? = null): SmartRolloutConfig? = smartRolloutRepository.findConfigById(id, tenantId)
    suspend fun getConfigByFlagAndSegment(flagId: Int, segmentId: Int, tenantId: String? = null): SmartRolloutConfig? =
        smartRolloutRepository.findConfigByFlagAndSegment(flagId, segmentId, tenantId)
    suspend fun getConfigsByFlagId(flagId: Int, tenantId: String? = null): List<SmartRolloutConfig> =
        smartRolloutRepository.findConfigsByFlagId(flagId, tenantId)
    suspend fun deleteConfig(id: Int, tenantId: String? = null): Boolean = smartRolloutRepository.deleteConfig(id, tenantId)

    suspend fun executeRollout(configId: Int, hasAnomaly: Boolean = false, tenantId: String? = null): RolloutExecutionResult {
        val config = smartRolloutRepository.findConfigById(configId, tenantId)
            ?: return RolloutExecutionResult(configId = configId, success = false, error = "Config not found")
        val now = System.currentTimeMillis()
        val windowStart = now - 3600_000
        val successRateAgg = metricsRepository.getAggregation(config.flagId, MetricDataPoint.MetricType.SUCCESS_RATE, windowStart, now, tenantId = tenantId)
        val errorRateAgg = metricsRepository.getAggregation(config.flagId, MetricDataPoint.MetricType.ERROR_RATE, windowStart, now, tenantId = tenantId)
        val conversionRateAgg = config.conversionRateThreshold?.let {
            metricsRepository.getAggregation(config.flagId, MetricDataPoint.MetricType.CONVERSION_RATE, windowStart, now, tenantId = tenantId)
        }
        val crashRateAgg = metricsRepository.getAggregation(config.flagId, MetricDataPoint.MetricType.CRASH_RATE, windowStart, now, tenantId = tenantId)
        val decisionResult = smartRolloutUseCase.invoke(config, successRateAgg, errorRateAgg, conversionRateAgg, crashRateAgg, hasAnomaly)
        val updatedConfig = when (decisionResult.decision.action) {
            RolloutDecision.Action.INCREMENT -> executeIncrement(config, decisionResult)
            RolloutDecision.Action.ROLLBACK -> executeRollback(config, decisionResult)
            RolloutDecision.Action.COMPLETE -> executeComplete(config, decisionResult)
            else -> smartRolloutRepository.updateConfig(decisionResult.config)
        }
        val flagKey = metricsRepository.findByFlagId(config.flagId, System.currentTimeMillis() - 1000, System.currentTimeMillis(), tenantId = tenantId).firstOrNull()?.flagKey ?: "unknown"
        slackNotificationService?.sendRolloutNotification(updatedConfig, decisionResult.decision, flagKey)
        return RolloutExecutionResult(configId = configId, success = true, decision = decisionResult.decision, updatedConfig = updatedConfig, metricsSummary = decisionResult.metricsUsed)
    }

    private suspend fun executeIncrement(config: SmartRolloutConfig, decisionResult: SmartRolloutUseCase.DecisionResult): SmartRolloutConfig {
        val newPercent = decisionResult.decision.newRolloutPercent ?: config.currentRolloutPercent
        segmentService?.getSegment(config.segmentId)?.let { segmentService.updateSegmentRollout(config.segmentId, newPercent) }
        saveHistory(config, newPercent, decisionResult.decision.reason, decisionResult.metricsUsed)
        return smartRolloutRepository.updateConfig(decisionResult.config)
    }

    private suspend fun executeRollback(config: SmartRolloutConfig, decisionResult: SmartRolloutUseCase.DecisionResult): SmartRolloutConfig {
        val newPercent = decisionResult.decision.newRolloutPercent ?: config.currentRolloutPercent
        segmentService?.getSegment(config.segmentId)?.let { segmentService.updateSegmentRollout(config.segmentId, newPercent) }
        saveHistory(config, newPercent, decisionResult.decision.reason, decisionResult.metricsUsed)
        return smartRolloutRepository.updateConfig(decisionResult.config)
    }

    private suspend fun executeComplete(config: SmartRolloutConfig, decisionResult: SmartRolloutUseCase.DecisionResult): SmartRolloutConfig {
        saveHistory(config, config.currentRolloutPercent, decisionResult.decision.reason, decisionResult.metricsUsed)
        return smartRolloutRepository.updateConfig(decisionResult.config)
    }

    private suspend fun saveHistory(config: SmartRolloutConfig, newPercent: Int, reason: String, metricsSummary: SmartRolloutUseCase.MetricsSummary) {
        smartRolloutRepository.saveHistory(
            SmartRolloutHistory(
                rolloutConfigId = config.id, flagId = config.flagId, segmentId = config.segmentId,
                previousPercent = config.currentRolloutPercent, newPercent = newPercent, reason = reason,
                successRate = metricsSummary.successRate, errorRate = metricsSummary.errorRate, sampleSize = metricsSummary.sampleSize,
                timestamp = System.currentTimeMillis(), tenantId = config.tenantId
            )
        )
    }

    suspend fun executeAllRollouts(tenantId: String? = null): List<RolloutExecutionResult> =
        smartRolloutRepository.findActiveConfigs(tenantId).map { executeRollout(it.id, false, tenantId) }

    suspend fun getHistory(configId: Int, limit: Int = 100, tenantId: String? = null): List<SmartRolloutHistory> =
        smartRolloutRepository.findHistoryByConfigId(configId, limit, tenantId)

    suspend fun getHistoryByFlagId(flagId: Int, limit: Int = 100, tenantId: String? = null): List<SmartRolloutHistory> =
        smartRolloutRepository.findHistoryByFlagId(flagId, limit, tenantId)

    suspend fun cleanupOldHistory(olderThanMs: Long, tenantId: String? = null): Int =
        smartRolloutRepository.deleteHistoryOlderThan(olderThanMs, tenantId)
}

data class RolloutExecutionResult(
    val configId: Int,
    val success: Boolean,
    val decision: RolloutDecision? = null,
    val updatedConfig: SmartRolloutConfig? = null,
    val metricsSummary: SmartRolloutUseCase.MetricsSummary? = null,
    val error: String? = null
)
