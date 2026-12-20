package flagent.product.domain.entity

import kotlinx.serialization.Serializable

/**
 * SmartRolloutConfig - configuration for smart/automatic rollouts.
 */
@Serializable
data class SmartRolloutConfig(
    val id: Int = 0,
    val flagId: Int,
    val segmentId: Int,
    val enabled: Boolean = true,
    val targetRolloutPercent: Int = 100,
    val currentRolloutPercent: Int = 0,
    val incrementPercent: Int = 10,
    val incrementIntervalMs: Long = 3600_000,
    val successRateThreshold: Double = 0.95,
    val errorRateThreshold: Double = 0.05,
    val crashRateThreshold: Double = 0.01,
    val conversionRateThreshold: Double? = null,
    val minSampleSize: Int = 100,
    val autoRollback: Boolean = true,
    val rollbackOnAnomaly: Boolean = true,
    val pauseOnAnomaly: Boolean = true,
    val notifyOnIncrement: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastIncrementAt: Long? = null,
    val completedAt: Long? = null,
    val status: RolloutStatus = RolloutStatus.PENDING,
    val tenantId: String? = null
) {
    @Serializable
    enum class RolloutStatus {
        PENDING,
        IN_PROGRESS,
        PAUSED,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    fun canIncrement(
        currentSampleSize: Int,
        currentSuccessRate: Double,
        currentErrorRate: Double,
        timeSinceLastIncrementMs: Long,
        currentCrashRate: Double? = null
    ): Boolean {
        if (!enabled) return false
        if (status == RolloutStatus.COMPLETED) return false
        if (status == RolloutStatus.PAUSED || status == RolloutStatus.FAILED) return false
        if (currentSampleSize < minSampleSize) return false
        if (lastIncrementAt != null && timeSinceLastIncrementMs < incrementIntervalMs) return false
        if (currentSuccessRate < successRateThreshold) return false
        if (currentErrorRate > errorRateThreshold) return false
        if (currentCrashRate != null && currentCrashRate > crashRateThreshold) return false
        if (currentRolloutPercent >= targetRolloutPercent) return false
        return true
    }

    fun nextRolloutPercent(): Int {
        return minOf(currentRolloutPercent + incrementPercent, targetRolloutPercent)
    }

    fun shouldRollback(
        currentSuccessRate: Double,
        currentErrorRate: Double,
        currentCrashRate: Double? = null
    ): Boolean {
        if (!autoRollback) return false
        if (currentSuccessRate < successRateThreshold * 0.9) return true
        if (currentErrorRate > errorRateThreshold * 1.5) return true
        if (currentCrashRate != null && currentCrashRate > crashRateThreshold) return true
        return false
    }
}

/**
 * SmartRolloutHistory - history of smart rollout changes.
 */
@Serializable
data class SmartRolloutHistory(
    val id: Int = 0,
    val rolloutConfigId: Int,
    val flagId: Int,
    val segmentId: Int,
    val previousPercent: Int,
    val newPercent: Int,
    val reason: String,
    val successRate: Double?,
    val errorRate: Double?,
    val sampleSize: Int?,
    val timestamp: Long = System.currentTimeMillis(),
    val tenantId: String? = null
)

/**
 * RolloutDecision - decision made by smart rollout engine.
 */
@Serializable
data class RolloutDecision(
    val action: Action,
    val reason: String,
    val newRolloutPercent: Int? = null,
    val confidence: Double = 1.0
) {
    @Serializable
    enum class Action {
        INCREMENT,
        PAUSE,
        ROLLBACK,
        COMPLETE,
        FAIL
    }
}
