package flagent.product.service

import flagent.api.CoreFlagRepository
import flagent.product.domain.entity.AnomalyAlert
import flagent.product.domain.entity.AnomalyDetectionConfig
import flagent.product.domain.entity.MetricDataPoint
import flagent.product.domain.repository.IAnomalyAlertRepository
import flagent.product.domain.repository.IMetricsRepository
import flagent.product.domain.usecase.DetectAnomalyUseCase
import kotlinx.serialization.Serializable

/**
 * AnomalyDetectionService - detects anomalies and manages alerts (enterprise).
 */
class AnomalyDetectionService(
    private val anomalyAlertRepository: IAnomalyAlertRepository,
    private val metricsRepository: IMetricsRepository,
    private val flagRepository: CoreFlagRepository?,
    private val slackNotificationService: SlackNotificationService? = null,
    private val detectAnomalyUseCase: DetectAnomalyUseCase = DetectAnomalyUseCase()
) {
    suspend fun detectAnomaliesForFlag(flagId: Int, tenantId: String? = null): DetectionReport {
        val config = anomalyAlertRepository.findConfigByFlagId(flagId, tenantId)
            ?: return DetectionReport(flagId = flagId, anomaliesDetected = emptyList(), skipped = true, skipReason = "No anomaly detection config found")
        val now = System.currentTimeMillis()
        val windowStart = now - config.windowSizeMs
        val anomalies = mutableListOf<AnomalyAlert>()
        for (metricType in listOf(
            MetricDataPoint.MetricType.SUCCESS_RATE,
            MetricDataPoint.MetricType.ERROR_RATE,
            MetricDataPoint.MetricType.LATENCY_MS,
            MetricDataPoint.MetricType.CONVERSION_RATE,
            MetricDataPoint.MetricType.CRASH_RATE
        )) {
            val aggregation = metricsRepository.getAggregation(flagId, metricType, windowStart, now, tenantId = tenantId) ?: continue
            val recentMetrics = metricsRepository.findByFlagId(flagId, windowStart, now, metricType, tenantId = tenantId)
            val result = detectAnomalyUseCase.invoke(config, aggregation, recentMetrics)
            if (result.isAnomaly && result.alert != null) {
                val savedAlert = anomalyAlertRepository.saveAlert(result.alert)
                anomalies.add(savedAlert)
                slackNotificationService?.sendAnomalyAlert(savedAlert)
                if (savedAlert.requiresAction()) takeAction(savedAlert, config)
            }
        }
        return DetectionReport(flagId = flagId, anomaliesDetected = anomalies, skipped = false)
    }

    suspend fun detectAnomaliesForAll(tenantId: String? = null): List<DetectionReport> =
        anomalyAlertRepository.findEnabledConfigs(tenantId).map { detectAnomaliesForFlag(it.flagId, tenantId) }

    private suspend fun takeAction(alert: AnomalyAlert, config: AnomalyDetectionConfig) {
        val action = alert.recommendedAction()
        when (action) {
            AnomalyAlert.ActionTaken.FLAG_DISABLED -> {
                if (config.autoKillSwitch) {
                    flagRepository?.findById(alert.flagId)?.let { flag ->
                        flagRepository.update(flag.copy(enabled = false))
                    }
                }
            }
            else -> {}
        }
        anomalyAlertRepository.updateAlert(alert.copy(actionTaken = action, actionTakenAt = System.currentTimeMillis()))
    }

    suspend fun getAlertsForFlag(flagId: Int, resolved: Boolean? = null, severity: AnomalyAlert.Severity? = null, limit: Int = 100, tenantId: String? = null): List<AnomalyAlert> =
        anomalyAlertRepository.findAlertsByFlagId(flagId, resolved, severity, limit, tenantId)

    suspend fun getUnresolvedAlerts(flagId: Int? = null, tenantId: String? = null): List<AnomalyAlert> =
        anomalyAlertRepository.findUnresolvedAlerts(flagId, tenantId)

    suspend fun resolveAlert(alertId: Int, tenantId: String? = null): AnomalyAlert? =
        anomalyAlertRepository.markResolved(alertId, tenantId)

    suspend fun saveConfig(config: AnomalyDetectionConfig): AnomalyDetectionConfig {
        val existing = anomalyAlertRepository.findConfigByFlagId(config.flagId, config.tenantId)
        return if (existing != null) anomalyAlertRepository.updateConfig(config) else anomalyAlertRepository.saveConfig(config)
    }

    suspend fun getConfig(flagId: Int, tenantId: String? = null): AnomalyDetectionConfig? =
        anomalyAlertRepository.findConfigByFlagId(flagId, tenantId)

    suspend fun deleteConfig(flagId: Int, tenantId: String? = null): Boolean =
        anomalyAlertRepository.deleteConfig(flagId, tenantId)

    suspend fun cleanupOldAlerts(olderThanMs: Long, tenantId: String? = null): Int =
        anomalyAlertRepository.deleteOlderThan(olderThanMs, tenantId)
}

@Serializable
data class DetectionReport(
    val flagId: Int,
    val anomaliesDetected: List<AnomalyAlert>,
    val skipped: Boolean = false,
    val skipReason: String? = null
) {
    val anomalyCount: Int get() = anomaliesDetected.size
    val hasAnomalies: Boolean get() = anomaliesDetected.isNotEmpty()
    val criticalAnomalies: List<AnomalyAlert> get() = anomaliesDetected.filter { it.severity == AnomalyAlert.Severity.CRITICAL }
}
