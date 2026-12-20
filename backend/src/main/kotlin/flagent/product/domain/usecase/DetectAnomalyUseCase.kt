package flagent.product.domain.usecase

import flagent.product.domain.entity.AnomalyAlert
import flagent.product.domain.entity.AnomalyDetectionConfig
import flagent.product.domain.entity.MetricAggregation
import flagent.product.domain.entity.MetricDataPoint
import kotlin.math.abs

/**
 * DetectAnomalyUseCase - detects anomalies in flag metrics.
 */
class DetectAnomalyUseCase {
    data class DetectionResult(
        val isAnomaly: Boolean,
        val alert: AnomalyAlert?,
        val reason: String
    )

    fun invoke(
        config: AnomalyDetectionConfig,
        aggregation: MetricAggregation,
        recentMetrics: List<MetricDataPoint>
    ): DetectionResult {
        if (!config.enabled) {
            return DetectionResult(false, null, "Anomaly detection is disabled for this flag")
        }
        if (aggregation.count < config.minSampleSize) {
            return DetectionResult(false, null, "Insufficient sample size: ${aggregation.count} < ${config.minSampleSize}")
        }
        detectZScoreAnomaly(config, aggregation)?.let { return it }
        detectThresholdAnomaly(config, aggregation)?.let { return it }
        return DetectionResult(false, null, "No anomaly detected")
    }

    private fun detectZScoreAnomaly(
        config: AnomalyDetectionConfig,
        aggregation: MetricAggregation
    ): DetectionResult? {
        val zScore = abs(aggregation.zScore(aggregation.avgValue))
        if (zScore <= config.zScoreThreshold) return null
        val severity = when {
            zScore > config.zScoreThreshold * 2.0 -> AnomalyAlert.Severity.CRITICAL
            zScore > config.zScoreThreshold * 1.5 -> AnomalyAlert.Severity.HIGH
            zScore > config.zScoreThreshold * 1.2 -> AnomalyAlert.Severity.MEDIUM
            else -> AnomalyAlert.Severity.LOW
        }
        val alert = AnomalyAlert(
            flagId = aggregation.flagId,
            flagKey = aggregation.flagKey,
            variantId = aggregation.variantId,
            variantKey = aggregation.variantKey,
            anomalyType = AnomalyAlert.AnomalyType.STATISTICAL_OUTLIER,
            severity = severity,
            detectedAt = System.currentTimeMillis(),
            metricType = aggregation.metricType,
            metricValue = aggregation.avgValue,
            expectedValue = aggregation.avgValue,
            zScore = zScore,
            message = "Statistical outlier: Z-score ${String.format("%.2f", zScore)} exceeds threshold ${config.zScoreThreshold}",
            tenantId = aggregation.tenantId
        )
        return DetectionResult(true, alert, "Z-score ${String.format("%.2f", zScore)} > ${config.zScoreThreshold}")
    }

    private fun detectThresholdAnomaly(
        config: AnomalyDetectionConfig,
        aggregation: MetricAggregation
    ): DetectionResult? {
        val avgValue = aggregation.avgValue
        return when (aggregation.metricType) {
            MetricDataPoint.MetricType.ERROR_RATE -> if (avgValue > config.errorRateThreshold)
                createThresholdAlert(config, aggregation, AnomalyAlert.AnomalyType.HIGH_ERROR_RATE, config.errorRateThreshold,
                    "High error rate: ${String.format("%.2f%%", avgValue * 100)} > ${String.format("%.2f%%", config.errorRateThreshold * 100)}") else null
            MetricDataPoint.MetricType.SUCCESS_RATE -> if (avgValue < config.successRateThreshold)
                createThresholdAlert(config, aggregation, AnomalyAlert.AnomalyType.LOW_SUCCESS_RATE, config.successRateThreshold,
                    "Low success rate: ${String.format("%.2f%%", avgValue * 100)} < ${String.format("%.2f%%", config.successRateThreshold * 100)}") else null
            MetricDataPoint.MetricType.LATENCY_MS, MetricDataPoint.MetricType.RESPONSE_TIME_MS -> if (avgValue > config.latencyThresholdMs)
                createThresholdAlert(config, aggregation, AnomalyAlert.AnomalyType.HIGH_LATENCY, config.latencyThresholdMs,
                    "High latency: ${String.format("%.2f", avgValue)}ms > ${config.latencyThresholdMs}ms") else null
            MetricDataPoint.MetricType.CONVERSION_RATE -> if (avgValue < config.conversionRateThreshold)
                createThresholdAlert(config, aggregation, AnomalyAlert.AnomalyType.LOW_CONVERSION_RATE, config.conversionRateThreshold,
                    "Low conversion rate: ${String.format("%.2f%%", avgValue * 100)} < ${String.format("%.2f%%", config.conversionRateThreshold * 100)}") else null
            MetricDataPoint.MetricType.CRASH_RATE -> if (avgValue > config.crashRateThreshold)
                createThresholdAlert(config, aggregation, AnomalyAlert.AnomalyType.HIGH_CRASH_RATE, config.crashRateThreshold,
                    "High crash rate: ${String.format("%.2f%%", avgValue * 100)} > ${String.format("%.2f%%", config.crashRateThreshold * 100)}") else null
            MetricDataPoint.MetricType.CUSTOM -> null
        }
    }

    private fun createThresholdAlert(
        config: AnomalyDetectionConfig,
        aggregation: MetricAggregation,
        anomalyType: AnomalyAlert.AnomalyType,
        threshold: Double,
        message: String
    ): DetectionResult {
        val ratio = when (aggregation.metricType) {
            MetricDataPoint.MetricType.ERROR_RATE, MetricDataPoint.MetricType.CRASH_RATE, MetricDataPoint.MetricType.LATENCY_MS, MetricDataPoint.MetricType.RESPONSE_TIME_MS ->
                aggregation.avgValue / threshold
            MetricDataPoint.MetricType.SUCCESS_RATE, MetricDataPoint.MetricType.CONVERSION_RATE ->
                threshold / aggregation.avgValue
            MetricDataPoint.MetricType.CUSTOM -> 1.0
        }
        val severity = when {
            ratio > 3.0 -> AnomalyAlert.Severity.CRITICAL
            ratio > 2.0 -> AnomalyAlert.Severity.HIGH
            ratio > 1.5 -> AnomalyAlert.Severity.MEDIUM
            else -> AnomalyAlert.Severity.LOW
        }
        val alert = AnomalyAlert(
            flagId = aggregation.flagId,
            flagKey = aggregation.flagKey,
            variantId = aggregation.variantId,
            variantKey = aggregation.variantKey,
            anomalyType = anomalyType,
            severity = severity,
            detectedAt = System.currentTimeMillis(),
            metricType = aggregation.metricType,
            metricValue = aggregation.avgValue,
            expectedValue = threshold,
            zScore = 0.0,
            message = message,
            tenantId = aggregation.tenantId
        )
        return DetectionResult(true, alert, message)
    }
}
