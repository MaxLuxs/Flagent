package flagent.product.domain.entity

import kotlinx.serialization.Serializable

/**
 * AnomalyAlert - represents an anomaly detection alert for a flag.
 */
@Serializable
data class AnomalyAlert(
    val id: Int = 0,
    val flagId: Int,
    val flagKey: String,
    val variantId: Int?,
    val variantKey: String?,
    val anomalyType: AnomalyType,
    val severity: Severity,
    val detectedAt: Long,
    val metricType: MetricDataPoint.MetricType,
    val metricValue: Double,
    val expectedValue: Double,
    val zScore: Double,
    val message: String,
    val actionTaken: ActionTaken? = null,
    val actionTakenAt: Long? = null,
    val resolved: Boolean = false,
    val resolvedAt: Long? = null,
    val tenantId: String? = null
) {
    @Serializable
    enum class AnomalyType {
        HIGH_ERROR_RATE,
        LOW_SUCCESS_RATE,
        HIGH_LATENCY,
        LOW_CONVERSION_RATE,
        HIGH_CRASH_RATE,
        STATISTICAL_OUTLIER,
        THRESHOLD_EXCEEDED
    }

    @Serializable
    enum class Severity {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    @Serializable
    enum class ActionTaken {
        NONE,
        ALERT_SENT,
        ROLLOUT_PAUSED,
        ROLLOUT_DECREASED,
        FLAG_DISABLED,
        VARIANT_DISABLED
    }

    fun requiresAction(): Boolean {
        return severity == Severity.HIGH || severity == Severity.CRITICAL
    }

    fun recommendedAction(): ActionTaken {
        return when (severity) {
            Severity.LOW -> ActionTaken.ALERT_SENT
            Severity.MEDIUM -> ActionTaken.ROLLOUT_PAUSED
            Severity.HIGH -> ActionTaken.ROLLOUT_DECREASED
            Severity.CRITICAL -> when (anomalyType) {
                AnomalyType.HIGH_ERROR_RATE, AnomalyType.LOW_SUCCESS_RATE, AnomalyType.HIGH_CRASH_RATE -> ActionTaken.FLAG_DISABLED
                else -> ActionTaken.ROLLOUT_PAUSED
            }
        }
    }
}

/**
 * AnomalyDetectionConfig - configuration for anomaly detection.
 */
@Serializable
data class AnomalyDetectionConfig(
    val flagId: Int,
    val enabled: Boolean = true,
    val zScoreThreshold: Double = 3.0,
    val errorRateThreshold: Double = 0.1,
    val successRateThreshold: Double = 0.8,
    val latencyThresholdMs: Double = 1000.0,
    val conversionRateThreshold: Double = 0.05,
    val crashRateThreshold: Double = 0.01,
    val minSampleSize: Int = 100,
    val windowSizeMs: Long = 300_000,
    val autoKillSwitch: Boolean = false,
    val autoRollback: Boolean = false,
    val tenantId: String? = null
)
