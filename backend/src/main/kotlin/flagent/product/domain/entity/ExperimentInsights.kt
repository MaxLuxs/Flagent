package flagent.product.domain.entity

import kotlinx.serialization.Serializable

/**
 * Per-variant conversion stats for A/B experiment insights.
 */
@Serializable
data class VariantConversionStats(
    val variantId: Int,
    val variantKey: String?,
    val sampleSize: Int,
    val conversions: Int,
    val conversionRate: Double,
    val confidenceIntervalLow: Double,
    val confidenceIntervalHigh: Double
)

/**
 * A/B experiment insights: conversion by variant, significance, recommendation.
 */
@Serializable
data class ExperimentInsights(
    val flagId: Int,
    val flagKey: String,
    val variantStats: List<VariantConversionStats>,
    val winnerVariantId: Int?,
    val pValue: Double?,
    val isSignificant: Boolean,
    val recommendation: String,
    val windowStartMs: Long,
    val windowEndMs: Long
)
