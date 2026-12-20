package flagent.product.domain.repository

import flagent.product.domain.entity.AnomalyAlert
import flagent.product.domain.entity.AnomalyDetectionConfig

interface IAnomalyAlertRepository {
    suspend fun saveAlert(alert: AnomalyAlert): AnomalyAlert
    suspend fun findAlertById(id: Int, tenantId: String? = null): AnomalyAlert?
    suspend fun findAlertsByFlagId(
        flagId: Int,
        resolved: Boolean? = null,
        severity: AnomalyAlert.Severity? = null,
        limit: Int = 100,
        tenantId: String? = null
    ): List<AnomalyAlert>
    suspend fun findUnresolvedAlerts(
        flagId: Int? = null,
        tenantId: String? = null
    ): List<AnomalyAlert>
    suspend fun updateAlert(alert: AnomalyAlert): AnomalyAlert
    suspend fun markResolved(alertId: Int, tenantId: String? = null): AnomalyAlert?
    suspend fun deleteOlderThan(timestamp: Long, tenantId: String? = null): Int

    suspend fun saveConfig(config: AnomalyDetectionConfig): AnomalyDetectionConfig
    suspend fun findConfigByFlagId(flagId: Int, tenantId: String? = null): AnomalyDetectionConfig?
    suspend fun findEnabledConfigs(tenantId: String? = null): List<AnomalyDetectionConfig>
    suspend fun updateConfig(config: AnomalyDetectionConfig): AnomalyDetectionConfig
    suspend fun deleteConfig(flagId: Int, tenantId: String? = null): Boolean
}
