package com.flagent.sample.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flagent.client.models.EvaluationEntity
import com.flagent.sample.ui.theme.ConsoleCard
import com.flagent.sample.ui.theme.ConsoleField
import com.flagent.sample.ui.theme.PrimaryAction
import com.flagent.sample.ui.theme.SamplePalette
import com.flagent.sample.ui.theme.ScreenHeader
import com.flagent.sample.ui.theme.SecondaryAction
import com.flagent.sample.viewmodel.BatchEvaluationState
import com.flagent.sample.viewmodel.BatchEvaluationViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

@Composable
fun BatchEvaluationScreen(
    baseUrl: String,
    modifier: Modifier = Modifier,
    viewModel: BatchEvaluationViewModel = viewModel()
) {
    viewModel.initialize(baseUrl)

    val state by viewModel.state.collectAsState()

    var flagKeysText by remember { mutableStateOf("new_android_ui,new_checkout_flow,payments_v2") }
    var entity1Id by remember { mutableStateOf("user1") }
    var entity1Type by remember { mutableStateOf("user") }
    var entity1Context by remember { mutableStateOf("{\"region\": \"US\"}") }
    var entity2Id by remember { mutableStateOf("user2") }
    var entity2Type by remember { mutableStateOf("user") }
    var entity2Context by remember { mutableStateOf("{\"region\": \"EU\"}") }

    fun runBatch() {
        val flagKeys = flagKeysText.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val entities = mutableListOf<EvaluationEntity>()
        if (entity1Id.isNotBlank()) {
            entities.add(
                EvaluationEntity(
                    entityID = entity1Id,
                    entityType = entity1Type.ifBlank { "user" },
                    entityContext = parseEntityContext(entity1Context)
                )
            )
        }
        if (entity2Id.isNotBlank()) {
            entities.add(
                EvaluationEntity(
                    entityID = entity2Id,
                    entityType = entity2Type.ifBlank { "user" },
                    entityContext = parseEntityContext(entity2Context)
                )
            )
        }
        viewModel.evaluateBatch(flagKeys = flagKeys, entities = entities)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            eyebrow = "DEBUG CONSOLE",
            title = "Batch",
            subtitle = "Evaluate several keys for two entities."
        )

        ConsoleCard {
            ConsoleField(flagKeysText, { flagKeysText = it }, "Flag keys", mono = true)
        }
        ConsoleCard {
            Text("ENTITY 1", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
            ConsoleField(entity1Id, { entity1Id = it }, "Entity ID", mono = true)
            ConsoleField(entity1Type, { entity1Type = it }, "Entity type")
            ConsoleField(entity1Context, { entity1Context = it }, "Context JSON", singleLine = false, minLines = 2, mono = true)
        }
        ConsoleCard {
            Text("ENTITY 2", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
            ConsoleField(entity2Id, { entity2Id = it }, "Entity ID", mono = true)
            ConsoleField(entity2Type, { entity2Type = it }, "Entity type")
            ConsoleField(entity2Context, { entity2Context = it }, "Context JSON", singleLine = false, minLines = 2, mono = true)
        }

        PrimaryAction(
            label = if (state is BatchEvaluationState.Loading) "Evaluating…" else "Evaluate batch",
            enabled = state !is BatchEvaluationState.Loading,
            onClick = { runBatch() }
        )
        if (state is BatchEvaluationState.Loading) {
            CircularProgressIndicator(color = SamplePalette.Primary)
        }

        when (val currentState = state) {
            is BatchEvaluationState.Success -> {
                Text(
                    "Results  ${currentState.results.size}",
                    color = SamplePalette.Muted,
                    style = MaterialTheme.typography.labelSmall
                )
                currentState.results.forEachIndexed { index, result ->
                    ConsoleCard {
                        Text("RESULT ${index + 1}", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
                        result.flagKey?.let {
                            Text(it, color = SamplePalette.Primary, fontFamily = FontFamily.Monospace)
                        }
                        result.evalContext?.entityID?.let {
                            Text("entity  $it", color = SamplePalette.Muted, fontFamily = FontFamily.Monospace)
                        }
                        result.variantKey?.let {
                            Text(it, color = SamplePalette.Success, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            is BatchEvaluationState.Error -> {
                ConsoleCard {
                    Text("ERROR", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    Text(currentState.message, color = MaterialTheme.colorScheme.onErrorContainer)
                }
                SecondaryAction("Retry", onClick = { runBatch() })
            }
            else -> {}
        }
    }
}

private fun parseEntityContext(jsonString: String): kotlinx.serialization.json.JsonObject? {
    return try {
        if (jsonString.isBlank()) return null
        Json.parseToJsonElement(jsonString).jsonObject
    } catch (e: Exception) {
        null
    }
}
