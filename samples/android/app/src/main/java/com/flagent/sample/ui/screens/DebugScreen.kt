package com.flagent.sample.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

@Composable
fun DebugScreen(
    settingsViewModel: SettingsViewModel = viewModel(),
    modifier: Modifier = Modifier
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
    val flagsProvider: suspend () -> List<FlagRow> = {
        try {
            val body = exportApi.getExportEvalCacheJSON().body()
            val flags = body["flags"] as? JsonArray ?: JsonArray(emptyList())
            flags.mapNotNull { el ->
                val obj = el.jsonObject
                val key = obj["key"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val tags = obj["tags"]?.jsonArray?.mapNotNull { tag ->
                    runCatching { tag.jsonPrimitive.contentOrNull }.getOrNull()
                        ?: tag.jsonObject["value"]?.jsonPrimitive?.contentOrNull
                } ?: emptyList()
                FlagRow(
                    key = key,
                    id = obj["id"]?.jsonPrimitive?.longOrNull ?: 0L,
                    enabled = obj["enabled"]?.jsonPrimitive?.booleanOrNull ?: false,
                    variantKeys = obj["variants"]?.jsonArray?.mapNotNull {
                        it.jsonObject["key"]?.jsonPrimitive?.contentOrNull
                    } ?: emptyList(),
                    description = obj["description"]?.jsonPrimitive?.contentOrNull,
                    tags = tags
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        FlagentDebugUI.DebugScreen(
            manager = manager,
            flagsProvider = flagsProvider,
            applySafeInsets = false
        )
    }
}
