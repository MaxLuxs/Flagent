package flagent.product.domain.repository

import flagent.product.domain.entity.SmartRolloutConfig
import flagent.product.domain.entity.SmartRolloutHistory

interface ISmartRolloutRepository {
    suspend fun saveConfig(config: SmartRolloutConfig): SmartRolloutConfig
    suspend fun findConfigById(id: Int, tenantId: String? = null): SmartRolloutConfig?
    suspend fun findConfigByFlagAndSegment(
        flagId: Int,
        segmentId: Int,
        tenantId: String? = null
    ): SmartRolloutConfig?
    suspend fun findConfigsByFlagId(
        flagId: Int,
        tenantId: String? = null
    ): List<SmartRolloutConfig>
    suspend fun findActiveConfigs(tenantId: String? = null): List<SmartRolloutConfig>
    suspend fun findEnabledConfigs(tenantId: String? = null): List<SmartRolloutConfig>
    suspend fun updateConfig(config: SmartRolloutConfig): SmartRolloutConfig
    suspend fun deleteConfig(id: Int, tenantId: String? = null): Boolean

    suspend fun saveHistory(history: SmartRolloutHistory): SmartRolloutHistory
    suspend fun findHistoryByConfigId(
        rolloutConfigId: Int,
        limit: Int = 100,
        tenantId: String? = null
    ): List<SmartRolloutHistory>
    suspend fun findHistoryByFlagId(
        flagId: Int,
        limit: Int = 100,
        tenantId: String? = null
    ): List<SmartRolloutHistory>
    suspend fun deleteHistoryOlderThan(timestamp: Long, tenantId: String? = null): Int
}
