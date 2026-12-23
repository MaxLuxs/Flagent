package com.flagent.annotations

/**
 * Selects a class implementation from a boolean flag.
 *
 * Each flag key needs one class with [enabled] true and one with [enabled] false.
 * Both classes must share a supertype with a public no-arg constructor.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS)
annotation class FeatureFlag(
    val value: String,
    val enabled: Boolean = true
)
