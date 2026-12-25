package com.flagent.debug.ui

import androidx.compose.runtime.Composable
import com.flagent.enhanced.manager.FlagentManager
import com.flagent.enhanced.manager.IOfflineFlagentManager

/**
 * Main entry point for Flagent Debug UI.
 * Provides a Composable debug screen for evaluation, cache actions, flags list, and local overrides.
 */
object FlagentDebugUI {
    /**
     * Debug screen with server-side [FlagentManager]: evaluation form, result display,
     * local overrides, cache actions, last evaluations. Optional [flagsProvider] for flags list.
     *
     * @param manager FlagentManager for evaluate and cache
     * @param flagsProvider Optional. When provided, loads and shows all flags (e.g. from the public
     *        eval-cache snapshot or OfflineFlagentManager.getFlagsList() mapped to [FlagRow])
     * @param applySafeInsets When true, pads for system bars and IME. Set false when the host
     *        Scaffold already applies those insets.
     */
    @Composable
    fun DebugScreen(
        manager: FlagentManager,
        flagsProvider: (suspend () -> List<FlagRow>)? = null,
        applySafeInsets: Boolean = true
    ) {
        FlagentDebugTheme {
            FlagentDebugScreen(
                evaluateManager = FlagentManagerAdapter(manager),
                flagsProvider = flagsProvider,
                applySafeInsets = applySafeInsets
            )
        }
    }

    /**
     * Debug screen with [IOfflineFlagentManager]: uses offline evaluate and shows flags from
     * [IOfflineFlagentManager.getFlagsList]. No separate [flagsProvider] needed.
     */
    @Composable
    fun DebugScreen(
        offlineManager: IOfflineFlagentManager,
        applySafeInsets: Boolean = true
    ) {
        FlagentDebugTheme {
            FlagentDebugScreen(
                evaluateManager = OfflineFlagentManagerAdapter(offlineManager),
                flagsProvider = { offlineManager.getFlagsListAsFlagRows() },
                applySafeInsets = applySafeInsets
            )
        }
    }
}
