package com.flagent.sample.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flagent.sample.ui.theme.ConsoleCard
import com.flagent.sample.ui.theme.NavRow
import com.flagent.sample.ui.theme.SamplePalette
import com.flagent.sample.ui.theme.ScreenHeader
import com.flagent.sample.viewmodel.SettingsViewModel

@Composable
fun HomeScreen(
    onNavigateToEvaluation: () -> Unit,
    onNavigateToBatchEvaluation: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDebug: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val settings by settingsViewModel.settings.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            eyebrow = "FLAGENT  ·  v0.7",
            title = "SDK Sample",
            subtitle = "Evaluate flags, inspect cache, override variants on device."
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Cache", if (settings.cacheEnabled) "On" else "Off", Modifier.weight(1f))
            MetricTile("TTL", "${settings.cacheTtlMs / 1000}s", Modifier.weight(1f))
        }

        ConsoleCard {
            Text("BACKEND", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
            Text(
                settings.baseUrl,
                color = SamplePalette.Primary,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Emulator loopback is 10.0.2.2:18000. Start with ./gradlew :backend:run.",
                color = SamplePalette.Muted,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NavRow("Single evaluation", "One flag, one entity, enhanced client", onNavigateToEvaluation)
            NavRow("Batch evaluation", "Multiple keys across entities", onNavigateToBatchEvaluation)
            NavRow("Debug console", "Flags, overrides, cache, last evals", onNavigateToDebug)
            NavRow("Settings", "Base URL and cache", onNavigateToSettings)
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    ConsoleCard(modifier = modifier) {
        Text(label.uppercase(), color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
        Text(value, color = SamplePalette.Text, style = MaterialTheme.typography.headlineMedium)
    }
}
