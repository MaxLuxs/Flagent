package com.flagent.sample.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flagent.sample.ui.theme.ConsoleCard
import com.flagent.sample.ui.theme.ConsoleField
import com.flagent.sample.ui.theme.PrimaryAction
import com.flagent.sample.ui.theme.SamplePalette
import com.flagent.sample.ui.theme.ScreenHeader
import com.flagent.sample.ui.theme.SecondaryAction
import com.flagent.sample.viewmodel.EvaluationState
import com.flagent.sample.viewmodel.EvaluationViewModel
import com.flagent.sample.viewmodel.FlagEvalStatus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

@Composable
fun EvaluationScreen(
    baseUrl: String,
    modifier: Modifier = Modifier,
    viewModel: EvaluationViewModel = viewModel()
) {
    viewModel.initialize(baseUrl)
    val state by viewModel.state.collectAsState()

    var flagKey by remember { mutableStateOf("new_android_ui") }
    var entityID by remember { mutableStateOf("user1") }
    var entityType by remember { mutableStateOf("user") }
    var entityContextJson by remember { mutableStateOf("{\"region\": \"US\", \"tier\": \"premium\"}") }
    var openFeatureFlagKey by remember { mutableStateOf("new_android_ui") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            eyebrow = "DEBUG CONSOLE",
            title = "Evaluation",
            subtitle = baseUrl
        )

        ConsoleCard {
            Text("REQUEST", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
            ConsoleField(flagKey, { flagKey = it }, "Flag key", mono = true)
            ConsoleField(entityID, { entityID = it }, "Entity ID", mono = true)
            ConsoleField(entityType, { entityType = it }, "Entity type")
            ConsoleField(
                entityContextJson,
                { entityContextJson = it },
                "Entity context (JSON, optional)",
                singleLine = false,
                minLines = 2,
                mono = true
            )
            PrimaryAction(
                label = if (state is EvaluationState.Loading) "Evaluating…" else "Evaluate",
                enabled = state !is EvaluationState.Loading
            ) {
                viewModel.evaluateEnhanced(
                    flagKey = flagKey.takeIf { it.isNotBlank() },
                    entityID = entityID.takeIf { it.isNotBlank() },
                    entityType = entityType.ifBlank { "user" },
                    entityContext = parseContextMapOrNull(entityContextJson)
                )
            }
            if (state is EvaluationState.Loading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SamplePalette.Primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Calling backend", color = SamplePalette.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
            SecondaryAction("Evaluate unknown key", enabled = state !is EvaluationState.Loading) {
                viewModel.evaluateEnhanced(
                    flagKey = "missing_flagent_sample_key",
                    entityID = entityID.takeIf { it.isNotBlank() },
                    entityType = entityType.ifBlank { "user" }
                )
            }
        }

        ConsoleCard {
            Text("OPENFEATURE", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
            Text(
                "Boolean evaluation through kotlin-openfeature.",
                color = SamplePalette.Muted,
                style = MaterialTheme.typography.bodySmall
            )
            ConsoleField(openFeatureFlagKey, { openFeatureFlagKey = it }, "Feature flag key", mono = true)
            SecondaryAction("Evaluate OpenFeature", enabled = state !is EvaluationState.Loading) {
                viewModel.evaluateOpenFeatureLike(
                    flagKey = openFeatureFlagKey.ifBlank { "new_android_ui" },
                    entityID = entityID.ifBlank { "user1" },
                    entityType = entityType.ifBlank { "user" },
                    entityContext = parseContextMapOrNull(entityContextJson)
                )
            }
        }

        when (val s = state) {
            is EvaluationState.Success -> ConsoleCard {
                Text("RESPONSE", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
                ResultKv("Flag", s.result.flagKey ?: "—")
                Text(
                    when (s.status) {
                        FlagEvalStatus.Enabled -> "Enabled · ${s.result.variantKey}"
                        FlagEvalStatus.Disabled -> "Disabled"
                        FlagEvalStatus.NotFound -> "Not found"
                    },
                    color = when (s.status) {
                        FlagEvalStatus.Enabled -> SamplePalette.Success
                        FlagEvalStatus.Disabled -> SamplePalette.Muted
                        FlagEvalStatus.NotFound -> MaterialTheme.colorScheme.error
                    },
                    fontWeight = FontWeight.SemiBold
                )
                s.result.segmentID?.let { ResultKv("Segment", it.toString()) }
                if (s.fromCache) Text("from cache", color = SamplePalette.Muted, style = MaterialTheme.typography.bodySmall)
            }
            is EvaluationState.OpenFeatureSuccess -> ConsoleCard {
                Text("OPENFEATURE", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
                ResultKv("Enabled", s.enabled.toString())
                ResultKv("Max items", s.maxItems.toString())
                ResultKv("Discount", s.discount.toString())
            }
            is EvaluationState.Error -> ConsoleCard {
                Text("ERROR", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                Text(s.message, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(
                    "Backend must be running and the flag must exist.",
                    color = SamplePalette.Muted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            else -> {}
        }
    }
}

@Composable
private fun ResultKv(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = SamplePalette.Muted, style = MaterialTheme.typography.bodySmall)
        Text(value, color = SamplePalette.Text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun parseContextMapOrNull(json: String): Map<String, Any>? {
    if (json.isBlank()) return null
    return try {
        val element = Json.parseToJsonElement(json)
        (element as? JsonObject)?.mapValues { (_, v) ->
            when (v) {
                is JsonPrimitive -> when {
                    v.content == "true" || v.content == "false" -> v.content.toBooleanStrictOrNull() ?: v.content
                    v.content.toLongOrNull() != null -> v.content.toLong()
                    v.content.toDoubleOrNull() != null -> v.content.toDouble()
                    else -> v.content
                }
                else -> v.toString()
            }
        }
    } catch (e: Exception) {
        null
    }
}
