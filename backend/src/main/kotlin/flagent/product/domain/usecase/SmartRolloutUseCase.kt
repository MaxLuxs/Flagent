package flagent.product.domain.usecase

import flagent.product.domain.entity.MetricAggregation
import flagent.product.domain.entity.MetricDataPoint
import flagent.product.domain.entity.RolloutDecision
import flagent.product.domain.entity.SmartRolloutConfig

/**
 * SmartRolloutUseCase - makes decisions for smart/automatic rollouts.
 */
class SmartRolloutUseCase {
    data class DecisionResult(
        val decision: RolloutDecision,
        val config: SmartRolloutConfig,
        val metricsUsed: MetricsSummary
    )

    data class MetricsSummary(
        val successRate: Double?,
        val errorRate: Double?,
        val conversionRate: Double?,
        val crashRate: Double?,
        val latencyMs: Double?,
        val sampleSize: Int,
        val timeSinceLastIncrementMs: Long?
    )

    fun invoke(
        config: SmartRolloutConfig,
        successRateAgg: MetricAggregation?,
        errorRateAgg: MetricAggregation?,
        conversionRateAgg: MetricAggregation? = null,
        crashRateAgg: MetricAggregation? = null,
        hasAnomaly: Boolean = false
    ): DecisionResult {
        val now = System.currentTimeMillis()
        val successRate = successRateAgg?.avgValue
        val errorRate = errorRateAgg?.avgValue
        val conversionRate = conversionRateAgg?.avgValue
        val crashRate = crashRateAgg?.avgValue
        val sampleSize = maxOf(successRateAgg?.count ?: 0, errorRateAgg?.count ?: 0, conversionRateAgg?.count ?: 0, crashRateAgg?.count ?: 0)
        val timeSinceLastIncrement = config.lastIncrementAt?.let { now - it }
        val metricsSummary = MetricsSummary(successRate, errorRate, conversionRate, crashRate, null, sampleSize, timeSinceLastIncrement)

        if (!config.enabled) return DecisionResult(
            RolloutDecision(RolloutDecision.Action.PAUSE, "Smart rollout is disabled", config.currentRolloutPercent),
            config, metricsSummary
        )
        if (config.status == SmartRolloutConfig.RolloutStatus.COMPLETED) return DecisionResult(
            RolloutDecision(RolloutDecision.Action.COMPLETE, "Rollout already completed", config.currentRolloutPercent),
            config, metricsSummary
        )
        if (hasAnomaly) return handleAnomaly(config, metricsSummary)
        if (successRate != null && errorRate != null && config.shouldRollback(successRate, errorRate, crashRate))
            return rollback(config, metricsSummary, "Metrics below threshold")
        if (successRate != null && errorRate != null && timeSinceLastIncrement != null &&
            config.canIncrement(sampleSize, successRate, errorRate, timeSinceLastIncrement, crashRate))
            return increment(config, metricsSummary)
        if (config.currentRolloutPercent >= config.targetRolloutPercent) return complete(config, metricsSummary)
        return pause(config, metricsSummary, determineWaitReason(config, metricsSummary))
    }

    private fun handleAnomaly(config: SmartRolloutConfig, metricsSummary: MetricsSummary): DecisionResult {
        return if (config.rollbackOnAnomaly) rollback(config, metricsSummary, "Anomaly detected, rolling back")
        else if (config.pauseOnAnomaly) pause(config, metricsSummary, "Anomaly detected, pausing rollout")
        else pause(config, metricsSummary, "Anomaly detected, monitoring")
    }

    private fun increment(config: SmartRolloutConfig, metricsSummary: MetricsSummary): DecisionResult {
        val newPercent = config.nextRolloutPercent()
        return DecisionResult(
            RolloutDecision(
                RolloutDecision.Action.INCREMENT,
                "Metrics meet thresholds: success=${String.format("%.2f%%", (metricsSummary.successRate ?: 0.0) * 100)}, error=${String.format("%.2f%%", (metricsSummary.errorRate ?: 0.0) * 100)}, samples=${metricsSummary.sampleSize}",
                newPercent,
                calculateConfidence(config, metricsSummary)
            ),
            config.copy(
                currentRolloutPercent = newPercent,
                lastIncrementAt = System.currentTimeMillis(),
                status = if (newPercent >= config.targetRolloutPercent) SmartRolloutConfig.RolloutStatus.COMPLETED else SmartRolloutConfig.RolloutStatus.IN_PROGRESS
            ),
            metricsSummary
        )
    }

    private fun pause(config: SmartRolloutConfig, metricsSummary: MetricsSummary, reason: String): DecisionResult {
        return DecisionResult(
            RolloutDecision(RolloutDecision.Action.PAUSE, reason, config.currentRolloutPercent),
            config.copy(status = SmartRolloutConfig.RolloutStatus.PAUSED),
            metricsSummary
        )
    }

    private fun rollback(config: SmartRolloutConfig, metricsSummary: MetricsSummary, reason: String): DecisionResult {
        val newPercent = maxOf(0, config.currentRolloutPercent - config.incrementPercent)
        return DecisionResult(
            RolloutDecision(RolloutDecision.Action.ROLLBACK, reason, newPercent, 1.0),
            config.copy(currentRolloutPercent = newPercent, status = SmartRolloutConfig.RolloutStatus.FAILED),
            metricsSummary
        )
    }

    private fun complete(config: SmartRolloutConfig, metricsSummary: MetricsSummary): DecisionResult {
        return DecisionResult(
            RolloutDecision(RolloutDecision.Action.COMPLETE, "Rollout reached target: ${config.currentRolloutPercent}%", config.currentRolloutPercent, 1.0),
            config.copy(status = SmartRolloutConfig.RolloutStatus.COMPLETED, completedAt = System.currentTimeMillis()),
            metricsSummary
        )
    }

    private fun determineWaitReason(config: SmartRolloutConfig, metricsSummary: MetricsSummary): String {
        val reasons = mutableListOf<String>()
        if (metricsSummary.sampleSize < config.minSampleSize) reasons.add("insufficient samples: ${metricsSummary.sampleSize} < ${config.minSampleSize}")
        metricsSummary.timeSinceLastIncrementMs?.let { if (it < config.incrementIntervalMs) reasons.add("waiting for interval: ${(config.incrementIntervalMs - it) / 60000}min remaining") }
        metricsSummary.successRate?.let { if (it < config.successRateThreshold) reasons.add("low success rate: ${String.format("%.2f%%", it * 100)}") }
        metricsSummary.errorRate?.let { if (it > config.errorRateThreshold) reasons.add("high error rate: ${String.format("%.2f%%", it * 100)}") }
        metricsSummary.crashRate?.let { if (it > config.crashRateThreshold) reasons.add("high crash rate: ${String.format("%.2f%%", it * 100)}") }
        return if (reasons.isEmpty()) "Waiting for optimal conditions" else "Waiting: ${reasons.joinToString(", ")}"
    }

    private fun calculateConfidence(config: SmartRolloutConfig, metricsSummary: MetricsSummary): Double {
        val sampleRatio = metricsSummary.sampleSize.toDouble() / (config.minSampleSize * 2.0)
        val sampleConfidence = minOf(1.0, sampleRatio)
        val successRate = metricsSummary.successRate ?: 0.0
        val errorRate = metricsSummary.errorRate ?: 1.0
        val successMargin = (successRate - config.successRateThreshold) / config.successRateThreshold
        val errorMargin = (config.errorRateThreshold - errorRate) / config.errorRateThreshold
        val metricsConfidence = (successMargin + errorMargin) / 2.0
        return (sampleConfidence * 0.5 + metricsConfidence * 0.5).coerceIn(0.0, 1.0)
    }
}
