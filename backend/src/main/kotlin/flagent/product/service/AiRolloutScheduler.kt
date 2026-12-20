package flagent.product.service

import flagent.product.domain.entity.RolloutDecision
import kotlinx.coroutines.*
import org.slf4j.LoggerFactory

/**
 * AiRolloutScheduler - background job for periodic anomaly detection and smart rollout execution (enterprise).
 */
class AiRolloutScheduler(
    private val anomalyDetectionService: AnomalyDetectionService,
    private val smartRolloutService: SmartRolloutService,
    private val metricsCollectionService: MetricsCollectionService,
    private val anomalyDetectionIntervalMs: Long = 300_000,
    private val smartRolloutIntervalMs: Long = 600_000,
    private val cleanupIntervalMs: Long = 86400_000
) {
    private val logger = LoggerFactory.getLogger(this::class.java)
    private var anomalyDetectionJob: Job? = null
    private var smartRolloutJob: Job? = null
    private var cleanupJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun start() {
        logger.info("Starting AI Rollout Scheduler...")
        anomalyDetectionJob = scope.launch {
            while (isActive) {
                try { runAnomalyDetection() } catch (e: Exception) { logger.error("Error in anomaly detection job", e) }
                delay(anomalyDetectionIntervalMs)
            }
        }
        smartRolloutJob = scope.launch {
            while (isActive) {
                try { runSmartRollouts() } catch (e: Exception) { logger.error("Error in smart rollout job", e) }
                delay(smartRolloutIntervalMs)
            }
        }
        cleanupJob = scope.launch {
            while (isActive) {
                try { runCleanup() } catch (e: Exception) { logger.error("Error in cleanup job", e) }
                delay(cleanupIntervalMs)
            }
        }
        logger.info("AI Rollout Scheduler started successfully")
    }

    fun stop() {
        logger.info("Stopping AI Rollout Scheduler...")
        anomalyDetectionJob?.cancel()
        smartRolloutJob?.cancel()
        cleanupJob?.cancel()
        scope.cancel()
    }

    private suspend fun runAnomalyDetection() {
        val reports = anomalyDetectionService.detectAnomaliesForAll()
        logger.info("Anomaly detection completed: ${reports.size} flags checked, ${reports.sumOf { it.anomalyCount }} total anomalies")
    }

    private suspend fun runSmartRollouts() {
        val results = smartRolloutService.executeAllRollouts()
        logger.info("Smart rollouts completed: ${results.count { it.success }}/${results.size} successful")
    }

    private suspend fun runCleanup() {
        val now = System.currentTimeMillis()
        val cutoffTime = now - (30 * 24 * 3600 * 1000L)
        val metricsDeleted = metricsCollectionService.cleanupOldMetrics(cutoffTime)
        val alertsDeleted = anomalyDetectionService.cleanupOldAlerts(cutoffTime)
        val historyDeleted = smartRolloutService.cleanupOldHistory(cutoffTime)
        logger.info("Cleanup completed: deleted $metricsDeleted metrics, $alertsDeleted alerts, $historyDeleted history")
    }
}
