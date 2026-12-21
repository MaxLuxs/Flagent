package com.flagent.sample.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flagent.client.models.EvalResult
import com.flagent.client.models.EvaluationEntity
import com.flagent.enhanced.entry.Flagent
import com.flagent.enhanced.entry.FlagentClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class BatchEvaluationState {
    data object Idle : BatchEvaluationState()
    data object Loading : BatchEvaluationState()
    data class Success(val results: List<EvalResult>) : BatchEvaluationState()
    data class Error(val message: String) : BatchEvaluationState()
}

class BatchEvaluationViewModel : ViewModel() {
    private val _state = MutableStateFlow<BatchEvaluationState>(BatchEvaluationState.Idle)
    val state: StateFlow<BatchEvaluationState> = _state.asStateFlow()

    private var currentBaseUrl: String = ""
    private var client: FlagentClient? = null

    fun initialize(baseUrl: String) {
        if (currentBaseUrl != baseUrl) {
            currentBaseUrl = baseUrl
            client = Flagent.builder()
                .baseUrl(baseUrl)
                .cache(true)
                .build()
        }
    }

    fun evaluateBatch(
        flagKeys: List<String>,
        entities: List<EvaluationEntity>
    ) {
        val flagent = client
        if (flagent == null) {
            _state.value = BatchEvaluationState.Error("Client not initialized. Configure base URL in settings.")
            return
        }
        viewModelScope.launch {
            _state.value = BatchEvaluationState.Loading
            try {
                val results = flagent.evaluateBatch(
                    flagKeys = flagKeys,
                    entities = entities,
                    enableDebug = false
                )
                _state.value = BatchEvaluationState.Success(results)
            } catch (e: Exception) {
                _state.value = BatchEvaluationState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
