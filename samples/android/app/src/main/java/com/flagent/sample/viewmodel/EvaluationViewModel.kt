package com.flagent.sample.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flagent.client.models.EvalResult
import com.flagent.enhanced.config.FlagentConfig
import com.flagent.enhanced.entry.Flagent
import com.flagent.enhanced.entry.FlagentClient
import com.flagent.sample.SampleActiveFlags
import com.flagent.openfeature.AttributeValue
import com.flagent.openfeature.DefaultOpenFeatureClient
import com.flagent.openfeature.EvaluationContext as OfEvaluationContext
import com.flagent.openfeature.FlagentOpenFeatureConfig
import com.flagent.openfeature.FlagentOpenFeatureProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FlagEvalStatus {
    Enabled,
    Disabled,
    NotFound
}

sealed class EvaluationState {
    object Idle : EvaluationState()
    object Loading : EvaluationState()
    data class Success(
        val result: EvalResult,
        val status: FlagEvalStatus,
        val fromCache: Boolean = false
    ) : EvaluationState()
    data class Error(val message: String, val throwable: Throwable? = null) : EvaluationState()
    data class OpenFeatureSuccess(
        val enabled: Boolean,
        val maxItems: Int,
        val discount: Double
    ) : EvaluationState()
}

class EvaluationViewModel : ViewModel() {
    private val _state = MutableStateFlow<EvaluationState>(EvaluationState.Idle)
    val state: StateFlow<EvaluationState> = _state.asStateFlow()

    private var currentBaseUrl: String = ""
    private var client: FlagentClient? = null
    private var openFeatureClient: DefaultOpenFeatureClient? = null

    fun initialize(baseUrl: String) {
        if (currentBaseUrl != baseUrl) {
            currentBaseUrl = baseUrl
            client = Flagent.builder()
                .baseUrl(baseUrl)
                .cache(true, FlagentConfig().cacheTtlMs)
                .build()
            openFeatureClient = DefaultOpenFeatureClient(
                FlagentOpenFeatureProvider(
                    FlagentOpenFeatureConfig(baseUrl = baseUrl) { }
                )
            )
        }
    }

    fun evaluateOpenFeatureLike(
        flagKey: String,
        entityID: String,
        entityType: String? = null,
        entityContext: Map<String, Any>? = null
    ) {
        val ofClient = openFeatureClient
        if (ofClient == null) {
            _state.value = EvaluationState.Error("OpenFeature client not initialized. Please configure base URL in settings.")
            return
        }

        viewModelScope.launch {
            _state.value = EvaluationState.Loading
            try {
                val ctx = OfEvaluationContext(
                    targetingKey = entityID,
                    attributes = (entityContext ?: emptyMap()).mapValues { (_, v) ->
                        when (v) {
                            is Boolean -> AttributeValue.BooleanValue(v)
                            is Int -> AttributeValue.IntValue(v)
                            is Long -> AttributeValue.IntValue(v.toInt())
                            is Double -> AttributeValue.DoubleValue(v)
                            is Float -> AttributeValue.DoubleValue(v.toDouble())
                            else -> AttributeValue.StringValue(v.toString())
                        }
                    }
                )

                val enabled = ofClient.getBooleanValue(
                    key = flagKey,
                    defaultValue = false,
                    context = ctx
                )
                val maxItems = ofClient.getIntValue(
                    key = "cart_max_items",
                    defaultValue = 20,
                    context = ctx
                )
                val discount = ofClient.getDoubleValue(
                    key = "discount_rate",
                    defaultValue = 0.0,
                    context = ctx
                )

                _state.value = EvaluationState.OpenFeatureSuccess(
                    enabled = enabled,
                    maxItems = maxItems,
                    discount = discount
                )
            } catch (e: Exception) {
                _state.value = EvaluationState.Error(
                    message = e.message ?: "Unknown error occurred (openfeature)",
                    throwable = e
                )
            }
        }
    }

    fun evaluateEnhanced(
        flagKey: String? = null,
        flagID: Long? = null,
        entityID: String? = null,
        entityType: String? = null,
        entityContext: Map<String, Any>? = null,
        enableDebug: Boolean = false
    ) {
        val flagent = client
        if (flagent == null) {
            _state.value = EvaluationState.Error("Client not initialized. Please configure base URL in settings.")
            return
        }

        viewModelScope.launch {
            _state.value = EvaluationState.Loading
            try {
                val result = flagent.evaluate(
                    flagKey = flagKey,
                    flagID = flagID,
                    entityID = entityID,
                    entityType = entityType,
                    entityContext = entityContext,
                    enableDebug = enableDebug
                )
                val key = result.flagKey ?: flagKey
                if (!key.isNullOrBlank() && result.variantKey != null) {
                    SampleActiveFlags.keys = (SampleActiveFlags.keys + key).distinct()
                }
                _state.value = EvaluationState.Success(
                    result = result,
                    status = classify(result),
                    fromCache = false
                )
            } catch (e: Exception) {
                _state.value = EvaluationState.Error(
                    message = e.message ?: "Unknown error occurred",
                    throwable = e
                )
            }
        }
    }

    fun resetState() {
        _state.value = EvaluationState.Idle
    }

    companion object {
        fun classify(result: EvalResult): FlagEvalStatus {
            if (result.variantKey != null) return FlagEvalStatus.Enabled
            val missing = (result.flagID == null || result.flagID == 0L) ||
                result.evalDebugLog?.msg?.contains("not found", ignoreCase = true) == true
            return if (missing) FlagEvalStatus.NotFound else FlagEvalStatus.Disabled
        }
    }
}
