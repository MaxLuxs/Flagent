package com.flagent.sample.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.flagent.debug.ui.FlagRow
import com.flagent.debug.ui.FlagentDebugUI
import com.flagent.enhanced.config.FlagentConfig
import com.flagent.sample.di.AppModule
import com.flagent.sample.viewmodel.SettingsViewModel
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

@Composable
fun DebugScreen(
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val settings by settingsViewModel.settings.collectAsState()

    val manager = AppModule.getFlagentManager(
        settings.baseUrl,
        FlagentConfig(
            enableCache = settings.cacheEnabled,
            cacheTtlMs = settings.cacheTtlMs
        )
    )

    val exportApi = remember(settings.baseUrl) { AppModule.getExportApi(settings.baseUrl) }
    val flagsProvider: (suspend () -> List<FlagRow>) = {
        try {
            snapshotFlags(exportApi.getExportEvalCacheJSON().body())
        } catch (_: Exception) {
            emptyList()
        }
    }

    Scaffold { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            FlagentDebugUI.DebugScreen(manager = manager, flagsProvider = flagsProvider)
        }
    }
}

private fun snapshotFlags(snapshot: JsonObject): List<FlagRow> {
    val flags = snapshot["flags"] as? JsonArray ?: return emptyList()
    return flags.mapNotNull { element ->
        val flag = element as? JsonObject ?: return@mapNotNull null
        val key = flag["key"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        FlagRow(
            key = key,
            id = flag["id"]?.jsonPrimitive?.longOrNull ?: 0L,
            enabled = flag["enabled"]?.jsonPrimitive?.booleanOrNull ?: false,
            variantKeys = flag["variants"]?.jsonArray?.mapNotNull { variant ->
                variant.jsonObject["key"]?.jsonPrimitive?.contentOrNull
            } ?: emptyList(),
            description = flag["description"]?.jsonPrimitive?.contentOrNull,
            tags = flag["tags"]?.jsonArray?.mapNotNull { tag ->
                tag.jsonObject["value"]?.jsonPrimitive?.contentOrNull
            } ?: emptyList()
        )
    }
}
