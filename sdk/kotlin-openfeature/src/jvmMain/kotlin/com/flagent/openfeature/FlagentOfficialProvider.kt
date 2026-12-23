package com.flagent.openfeature

import dev.openfeature.kotlin.sdk.EvaluationContext as OfficialContext
import dev.openfeature.kotlin.sdk.FeatureProvider
import dev.openfeature.kotlin.sdk.Hook
import dev.openfeature.kotlin.sdk.ProviderEvaluation
import dev.openfeature.kotlin.sdk.ProviderMetadata
import dev.openfeature.kotlin.sdk.Reason
import dev.openfeature.kotlin.sdk.Value
import dev.openfeature.kotlin.sdk.exceptions.ErrorCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Official OpenFeature Kotlin provider. Evaluates flags with Flagent `/evaluation`.
 */
class FlagentOfficialProvider(
    config: FlagentOpenFeatureConfig
) : FeatureProvider {

    private val inner = FlagentOpenFeatureProvider(config)

    override val hooks: List<Hook<*>> = emptyList()

    override val metadata: ProviderMetadata = object : ProviderMetadata {
        override val name: String = "Flagent"
    }

    override suspend fun initialize(initialContext: OfficialContext?) {}

    override fun shutdown() {}

    override suspend fun onContextSet(oldContext: OfficialContext?, newContext: OfficialContext) {}

    override fun getBooleanEvaluation(
        key: String,
        defaultValue: Boolean,
        context: OfficialContext?
    ): ProviderEvaluation<Boolean> = runBlocking {
        inner.resolveBoolean(key, defaultValue, context.toFlagent()).toOfficial(defaultValue)
    }

    override fun getStringEvaluation(
        key: String,
        defaultValue: String,
        context: OfficialContext?
    ): ProviderEvaluation<String> = runBlocking {
        inner.resolveString(key, defaultValue, context.toFlagent()).toOfficial(defaultValue)
    }

    override fun getIntegerEvaluation(
        key: String,
        defaultValue: Int,
        context: OfficialContext?
    ): ProviderEvaluation<Int> = runBlocking {
        inner.resolveInt(key, defaultValue, context.toFlagent()).toOfficial(defaultValue)
    }

    override fun getLongEvaluation(
        key: String,
        defaultValue: Long,
        context: OfficialContext?
    ): ProviderEvaluation<Long> = runBlocking {
        val details = inner.resolveInt(key, defaultValue.toInt(), context.toFlagent())
        details.toOfficial(defaultValue.toInt()).let { evaluation ->
            ProviderEvaluation(
                value = evaluation.value.toLong(),
                variant = evaluation.variant,
                reason = evaluation.reason,
                errorCode = evaluation.errorCode,
                errorMessage = evaluation.errorMessage
            )
        }
    }

    override fun getDoubleEvaluation(
        key: String,
        defaultValue: Double,
        context: OfficialContext?
    ): ProviderEvaluation<Double> = runBlocking {
        inner.resolveDouble(key, defaultValue, context.toFlagent()).toOfficial(defaultValue)
    }

    override fun getObjectEvaluation(
        key: String,
        defaultValue: Value,
        context: OfficialContext?
    ): ProviderEvaluation<Value> = runBlocking {
        val fallback = defaultValue.toJsonObject()
        val details = inner.resolveObject(key, fallback, context.toFlagent())
        val evaluation = details.toOfficial(fallback)
        ProviderEvaluation(
            value = evaluation.value.toOpenFeatureValue(),
            variant = evaluation.variant,
            reason = evaluation.reason,
            errorCode = evaluation.errorCode,
            errorMessage = evaluation.errorMessage
        )
    }
}

private fun OfficialContext?.toFlagent(): EvaluationContext? {
    if (this == null) return null
    val attributes = asMap().mapNotNull { (name, value) ->
        value.toAttribute()?.let { name to it }
    }.toMap()
    val targeting = getTargetingKey().ifBlank { null }
    return EvaluationContext(targetingKey = targeting, attributes = attributes)
}

private fun Value.toAttribute(): AttributeValue? = when (this) {
    is Value.String -> AttributeValue.StringValue(string)
    is Value.Boolean -> AttributeValue.BooleanValue(boolean)
    is Value.Integer -> AttributeValue.IntValue(integer)
    is Value.Long -> AttributeValue.IntValue(long.toInt())
    is Value.Double -> AttributeValue.DoubleValue(double)
    else -> null
}

private fun <T> FlagEvaluationDetails<T>.toOfficial(defaultValue: T): ProviderEvaluation<T> {
    if (reason == ResolutionReason.ERROR) {
        return ProviderEvaluation(
            value = defaultValue,
            variant = variant,
            reason = Reason.ERROR.name,
            errorCode = ErrorCode.GENERAL,
            errorMessage = errorCode
        )
    }
    val officialReason = when (reason) {
        ResolutionReason.TARGETING_MATCH -> Reason.TARGETING_MATCH
        ResolutionReason.DEFAULT -> Reason.DEFAULT
        ResolutionReason.UNKNOWN -> Reason.UNKNOWN
        ResolutionReason.ERROR -> Reason.ERROR
    }
    return ProviderEvaluation(
        value = value,
        variant = variant,
        reason = officialReason.name
    )
}

private fun Value.toJsonObject(): JsonObject = when (this) {
    is Value.Structure -> buildJsonObject {
        structure.forEach { (key, value) ->
            when (value) {
                is Value.String -> put(key, value.string)
                is Value.Boolean -> put(key, value.boolean)
                is Value.Integer -> put(key, value.integer)
                is Value.Long -> put(key, value.long)
                is Value.Double -> put(key, value.double)
                else -> put(key, value.toString())
            }
        }
    }
    else -> buildJsonObject { }
}

private fun JsonObject.toOpenFeatureValue(): Value {
    val structure = entries.associate { (key, element) ->
        key to Value.String(element.toString())
    }
    return Value.Structure(structure)
}
