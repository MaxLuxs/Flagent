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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.flagent.sample.ui.theme.ConsoleCard
import com.flagent.sample.ui.theme.ConsoleField
import com.flagent.sample.ui.theme.SamplePalette
import com.flagent.sample.ui.theme.ScreenHeader
import com.flagent.sample.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            eyebrow = "FLAGENT  ·  SDK",
            title = "Settings",
            subtitle = "Point the sample at a running backend."
        )
        ConsoleCard {
            Text("BACKEND", color = SamplePalette.Faint, style = MaterialTheme.typography.labelSmall)
            Text(
                "Emulator: 10.0.2.2:18000. Start with ./gradlew :backend:run.",
                color = SamplePalette.Muted,
                style = MaterialTheme.typography.bodySmall
            )
            ConsoleField(
                value = settings.baseUrl,
                onValueChange = { viewModel.updateBaseUrl(it) },
                label = "Base URL",
                mono = true
            )
        }
        ConsoleCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cache", color = SamplePalette.Text, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "TTL ${settings.cacheTtlMs / 1000}s",
                        color = SamplePalette.Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = settings.cacheEnabled,
                    onCheckedChange = { viewModel.updateCache(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SamplePalette.Text,
                        checkedTrackColor = SamplePalette.Primary,
                        uncheckedThumbColor = SamplePalette.Muted,
                        uncheckedTrackColor = SamplePalette.Raised
                    )
                )
            }
        }
    }
}
