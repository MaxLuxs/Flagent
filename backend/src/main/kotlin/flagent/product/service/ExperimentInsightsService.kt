package flagent.product.service

import flagent.product.domain.entity.ExperimentInsights
import flagent.product.domain.entity.VariantConversionStats
import flagent.product.domain.repository.IMetricsRepository
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * A/B experiment insights: conversion stats, significance (two-proportion z-test), recommendation.
 */
class ExperimentInsightsService(
    private val metricsRepository: IMetricsRepository
) {
    companion object {
        private const val MIN_SAMPLE_SIZE = 30
        private const val Z_CRITICAL_95 = 1.96
    }

    suspend fun getExperimentInsights(
        flagId: Int,
        startTime: Long,
        endTime: Long,
        tenantId: String?
    ): ExperimentInsights {
        val (flagKey, variantStats) = metricsRepository.getConversionStatsByVariant(
            flagId, startTime, endTime, tenantId
        )
        if (variantStats.size < 2) {
            return ExperimentInsights(
                flagId = flagId,
                flagKey = flagKey,
                variantStats = variantStats,
                winnerVariantId = variantStats.maxByOrNull { it.conversionRate }?.variantId,
                pValue = null,
                isSignificant = false,
                recommendation = if (variantStats.isEmpty()) "No conversion data" else "Need at least 2 variants for comparison",
                windowStartMs = startTime,
                windowEndMs = endTime
            )
        }
        val sorted = variantStats.sortedByDescending { it.conversionRate }
        val best = sorted.first()
        val control = sorted.last()
        val (pValue, isSignificant) = twoProportionZTest(
            best.conversions, best.sampleSize,
            control.conversions, control.sampleSize
        )
        val hasEnoughData = variantStats.all { it.sampleSize >= MIN_SAMPLE_SIZE }
        val recommendation = when {
            !hasEnoughData -> "Need more data (min $MIN_SAMPLE_SIZE per variant)"
            isSignificant -> "Declare winner: ${best.variantKey ?: "variant ${best.variantId}"}"
            else -> "Continue experiment (not significant yet)"
        }
        return ExperimentInsights(
            flagId = flagId,
            flagKey = flagKey,
            variantStats = variantStats,
            winnerVariantId = if (isSignificant) best.variantId else null,
            pValue = pValue,
            isSignificant = isSignificant,
            recommendation = recommendation,
            windowStartMs = startTime,
            windowEndMs = endTime
        )
    }

    private fun twoProportionZTest(
        x1: Int, n1: Int,
        x2: Int, n2: Int
    ): Pair<Double, Boolean> {
        if (n1 <= 0 || n2 <= 0) return 1.0 to false
        val p1 = x1.toDouble() / n1
        val p2 = x2.toDouble() / n2
        val pPooled = (x1 + x2).toDouble() / (n1 + n2)
        val se = sqrt(pPooled * (1 - pPooled) * (1.0 / n1 + 1.0 / n2))
        if (se <= 0) return 1.0 to false
        val z = (p1 - p2) / se
        val pValue = 2 * (1 - normalCdf(abs(z)))
        return pValue to (pValue < 0.05)
    }

    private fun normalCdf(z: Double): Double {
        if (z <= 0) return 0.5
        val t = 1 / (1 + 0.2316419 * z)
        val d = doubleArrayOf(
            0.31938153, -0.356563782, 1.781477937, -1.821255978, 1.330274429
        )
        var sum = d[0]
        for (i in 1..4) sum = sum * t + d[i]
        val p = 1 - 0.3989422804014327 * kotlin.math.exp(-z * z / 2) * sum * t
        return minOf(1.0, maxOf(0.0, p))
    }
}
