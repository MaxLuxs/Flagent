package com.flagent.debug.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flagent.client.models.EvalResult
import kotlinx.coroutines.launch

private const val LAST_EVALS_MAX = 10
private const val NO_TAG_KEY = "\u0000"

private enum class DebugTab { Flags, Evaluate, Cache }
private enum class FlagFilter { All, On, Off, Overrides }
private enum class FlagsGroupBy { None, ByTag, ByKeyPrefix }

private sealed class FlagsListEntry {
    data class Group(val name: String) : FlagsListEntry()
    data class Flag(val row: FlagRow) : FlagsListEntry()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FlagentDebugScreen(
    evaluateManager: DebugEvaluateManager,
    flagsProvider: (suspend () -> List<FlagRow>)? = null,
    applySafeInsets: Boolean = true
) {
    var flagKey by remember { mutableStateOf("") }
    var flagIDText by remember { mutableStateOf("") }
    var entityID by remember { mutableStateOf("user") }
    var entityType by remember { mutableStateOf("user") }
    var enableDebug by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<EvalResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var cacheMessage by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    var evaluating by remember { mutableStateOf(false) }
    val lastEvals = remember { mutableStateListOf<EvalResult>() }
    val flagsList = remember { mutableStateListOf<FlagRow>() }
    val overrides = remember { mutableStateMapOf<String, String>() }
    var flagsLoading by remember { mutableStateOf(false) }
    var flagsSearchQuery by remember { mutableStateOf("") }
    var flagsSortAscending by remember { mutableStateOf(true) }
    var flagsGroupBy by remember { mutableStateOf(FlagsGroupBy.None) }
    var flagFilter by remember { mutableStateOf(FlagFilter.All) }
    var tab by remember { mutableStateOf(if (flagsProvider != null) DebugTab.Flags else DebugTab.Evaluate) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    fun loadFlags() {
        val provider = flagsProvider ?: return
        scope.launch {
            flagsLoading = true
            try {
                flagsList.clear()
                flagsList.addAll(provider())
            } catch (_: Exception) {
            } finally {
                flagsLoading = false
            }
        }
    }

    fun evaluateNow(keyOverride: String? = null) {
        error = null
        result = null
        copied = false
        evaluating = true
        val key = keyOverride ?: flagKey.ifBlank { null }
        if (key != null) flagKey = key
        val overrideVariant = key?.let { overrides[it] }
        scope.launch {
            try {
                val r = if (overrideVariant != null) {
                    EvalResult(flagKey = key, variantKey = overrideVariant)
                } else {
                    evaluateManager.evaluate(
                        flagKey = key,
                        flagID = flagIDText.toLongOrNull(),
                        entityID = entityID.ifBlank { null },
                        entityType = entityType.ifBlank { null },
                        entityContext = null,
                        enableDebug = enableDebug
                    )
                }
                result = r
                lastEvals.add(0, r)
                if (lastEvals.size > LAST_EVALS_MAX) lastEvals.removeAt(lastEvals.lastIndex)
            } catch (e: Exception) {
                error = e.message ?: "Evaluation failed"
            } finally {
                evaluating = false
            }
        }
    }

    LaunchedEffect(flagsProvider) {
        if (flagsProvider != null) loadFlags()
    }

    val insetsModifier = if (applySafeInsets) {
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    } else {
        Modifier
    }

    Surface(modifier = Modifier.fillMaxSize(), color = FlagentConsole.Canvas) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(insetsModifier)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(FlagentConsole.Sidebar, FlagentConsole.Canvas)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ConsoleHeader(
                    eyebrow = "FLAGENT  ·  SDK",
                    title = "Flagent Debug",
                    subtitle = result?.let { "${it.flagKey ?: "flag"}  →  ${it.variantKey ?: "—"}" }
                        ?: "Evaluate, override, inspect cache."
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DebugTab.entries.forEach { item ->
                        val selected = tab == item
                        val bg by animateColorAsState(
                            if (selected) FlagentConsole.PrimarySoft else Color.Transparent,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "tab-bg"
                        )
                        val fg by animateColorAsState(
                            if (selected) FlagentConsole.Primary else FlagentConsole.TextMuted,
                            animationSpec = tween(220),
                            label = "tab-fg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable { tab = item }
                                .padding(vertical = 9.dp)
                                .testTag("tab-${item.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(item.name, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 18 }) togetherWith fadeOut(tween(140))
                },
                label = "debug-tab"
            ) { current ->
                when (current) {
                    DebugTab.Flags -> FlagsPane(
                        flagsProvider = flagsProvider,
                        flagsList = flagsList,
                        flagsLoading = flagsLoading,
                        query = flagsSearchQuery,
                        onQuery = { flagsSearchQuery = it },
                        filter = flagFilter,
                        onFilter = { flagFilter = it },
                        sortAscending = flagsSortAscending,
                        onSort = { flagsSortAscending = it },
                        groupBy = flagsGroupBy,
                        onGroup = { flagsGroupBy = it },
                        overrides = overrides,
                        onRefresh = { loadFlags() },
                        onClearOverrides = { overrides.clear() },
                        onEvaluate = { key ->
                            tab = DebugTab.Evaluate
                            evaluateNow(key)
                        },
                        onOverride = { key, variant ->
                            overrides[key] = variant
                            flagKey = key
                            evaluateNow(key)
                        },
                        onClear = { key -> overrides.remove(key) }
                    )
                    DebugTab.Evaluate -> EvaluatePane(
                        flagKey = flagKey,
                        onFlagKey = { flagKey = it },
                        flagIDText = flagIDText,
                        onFlagID = { flagIDText = it },
                        entityID = entityID,
                        onEntityID = { entityID = it },
                        entityType = entityType,
                        onEntityType = { entityType = it },
                        enableDebug = enableDebug,
                        onEnableDebug = { enableDebug = it },
                        evaluating = evaluating,
                        suggestions = flagsList.map { it.key }.filter {
                            val q = flagKey.trim().lowercase()
                            q.isNotEmpty() && it.lowercase().contains(q) && it.lowercase() != q
                        }.take(6),
                        error = error,
                        result = result,
                        copied = copied,
                        lastEvals = lastEvals,
                        onEvaluate = { evaluateNow() },
                        onCopy = { r ->
                            clipboard.setText(
                                AnnotatedString("flag=${r.flagKey ?: "—"} variant=${r.variantKey ?: "—"} segment=${r.segmentID ?: "—"}")
                            )
                            copied = true
                        },
                        onReplay = { key -> evaluateNow(key) }
                    )
                    DebugTab.Cache -> CachePane(
                        flagsCount = flagsList.size,
                        overrides = overrides,
                        evalCount = lastEvals.size,
                        entity = "$entityType/$entityID",
                        cacheMessage = cacheMessage,
                        onClearCache = {
                            cacheMessage = null
                            scope.launch {
                                evaluateManager.clearCache()
                                cacheMessage = "Cache cleared"
                            }
                        },
                        onEvict = {
                            cacheMessage = null
                            scope.launch {
                                evaluateManager.evictExpired()
                                cacheMessage = "Evict expired done"
                            }
                        },
                        onClearOverrides = { overrides.clear() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlagsPane(
    flagsProvider: (suspend () -> List<FlagRow>)?,
    flagsList: List<FlagRow>,
    flagsLoading: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    filter: FlagFilter,
    onFilter: (FlagFilter) -> Unit,
    sortAscending: Boolean,
    onSort: (Boolean) -> Unit,
    groupBy: FlagsGroupBy,
    onGroup: (FlagsGroupBy) -> Unit,
    overrides: Map<String, String>,
    onRefresh: () -> Unit,
    onClearOverrides: () -> Unit,
    onEvaluate: (String) -> Unit,
    onOverride: (String, String) -> Unit,
    onClear: (String) -> Unit
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ConsolePanel(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("flags-card")
                .animateContentSize(spring(stiffness = 380f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Flags", style = MaterialTheme.typography.titleMedium, color = FlagentConsole.Text)
                    Text(
                        when {
                            flagsProvider == null -> "no flags provider"
                            flagsList.isEmpty() -> "snapshot"
                            else -> "${flagsList.size} in eval cache"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GhostAction(
                        label = if (flagsLoading) "…" else "Refresh",
                        modifier = Modifier.testTag("refresh-flags-button"),
                        onClick = onRefresh
                    )
                    if (overrides.isNotEmpty()) {
                        TextButton(onClick = onClearOverrides) {
                            Text("Clear all", color = FlagentConsole.Primary)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (flagsProvider == null) {
                Text("Pass flagsProvider to browse the eval cache.", style = MaterialTheme.typography.bodySmall)
            } else if (flagsLoading && flagsList.isEmpty()) {
                LoadingPulse()
            } else if (flagsList.isEmpty()) {
                Text(
                    "No flags. Check the backend URL and that the eval-cache snapshot is reachable.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                val q = query.trim().lowercase()
                val filtered = flagsList.filter { row ->
                    val matchesQuery = q.isEmpty() ||
                        row.key.lowercase().contains(q) ||
                        (row.description?.lowercase()?.contains(q) == true) ||
                        row.tags.any { it.lowercase().contains(q) }
                    val matchesFilter = when (filter) {
                        FlagFilter.All -> true
                        FlagFilter.On -> row.enabled
                        FlagFilter.Off -> !row.enabled
                        FlagFilter.Overrides -> overrides[row.key] != null
                    }
                    matchesQuery && matchesFilter
                }
                val sorted = if (sortAscending) filtered.sortedBy { it.key } else filtered.sortedByDescending { it.key }
                val entries = when (groupBy) {
                    FlagsGroupBy.None -> sorted.map { FlagsListEntry.Flag(it) }
                    FlagsGroupBy.ByTag -> sorted
                        .groupBy { it.tags.firstOrNull() ?: NO_TAG_KEY }
                        .toList()
                        .sortedBy { (k, _) -> if (k == NO_TAG_KEY) "zzz" else k }
                        .flatMap { (k, list) ->
                            listOf(FlagsListEntry.Group(if (k == NO_TAG_KEY) "No tag" else k)) +
                                list.map { FlagsListEntry.Flag(it) }
                        }
                    FlagsGroupBy.ByKeyPrefix -> sorted
                        .groupBy { it.key.split("_", ".").firstOrNull()?.ifEmpty { "other" } ?: "other" }
                        .toList()
                        .sortedBy { it.first }
                        .flatMap { (prefix, list) ->
                            listOf(FlagsListEntry.Group(prefix)) + list.map { FlagsListEntry.Flag(it) }
                        }
                }

                ConsoleField(
                    value = query,
                    onValueChange = onQuery,
                    label = "Search by key, description, tag",
                    modifier = Modifier.testTag("flags-search")
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SegmentChip("All", filter == FlagFilter.All, Modifier.testTag("filter-all")) { onFilter(FlagFilter.All) }
                    SegmentChip("On", filter == FlagFilter.On, Modifier.testTag("filter-on")) { onFilter(FlagFilter.On) }
                    SegmentChip("Off", filter == FlagFilter.Off, Modifier.testTag("filter-off")) { onFilter(FlagFilter.Off) }
                    SegmentChip("Overrides", filter == FlagFilter.Overrides, Modifier.testTag("filter-overrides")) {
                        onFilter(FlagFilter.Overrides)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SegmentChip("A–Z", sortAscending, Modifier.testTag("sort-asc")) { onSort(true) }
                    SegmentChip("Z–A", !sortAscending, Modifier.testTag("sort-desc")) { onSort(false) }
                    SegmentChip("None", groupBy == FlagsGroupBy.None, Modifier.testTag("group-none")) { onGroup(FlagsGroupBy.None) }
                    SegmentChip("By tag", groupBy == FlagsGroupBy.ByTag, Modifier.testTag("group-tag")) { onGroup(FlagsGroupBy.ByTag) }
                    SegmentChip("By prefix", groupBy == FlagsGroupBy.ByKeyPrefix, Modifier.testTag("group-prefix")) {
                        onGroup(FlagsGroupBy.ByKeyPrefix)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (entries.none { it is FlagsListEntry.Flag }) {
                    Text("No flags match this search or filter.", style = MaterialTheme.typography.bodySmall)
                } else {
                    entries.forEach { entry ->
                        FlagListEntry(
                            entry = entry,
                            overrides = overrides,
                            onEvaluate = onEvaluate,
                            onOverride = onOverride,
                            onClear = onClear
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EvaluatePane(
    flagKey: String,
    onFlagKey: (String) -> Unit,
    flagIDText: String,
    onFlagID: (String) -> Unit,
    entityID: String,
    onEntityID: (String) -> Unit,
    entityType: String,
    onEntityType: (String) -> Unit,
    enableDebug: Boolean,
    onEnableDebug: (Boolean) -> Unit,
    evaluating: Boolean,
    suggestions: List<String>,
    error: String?,
    result: EvalResult?,
    copied: Boolean,
    lastEvals: List<EvalResult>,
    onEvaluate: () -> Unit,
    onCopy: (EvalResult) -> Unit,
    onReplay: (String) -> Unit
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ConsolePanel(modifier = Modifier.fillMaxWidth()) {
            Text("Evaluate", style = MaterialTheme.typography.titleMedium, color = FlagentConsole.Text)
            Spacer(modifier = Modifier.height(10.dp))
            ConsoleField(flagKey, onFlagKey, "Flag key", Modifier.testTag("eval-flag-key"), mono = true)
            AnimatedVisibility(visible = suggestions.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestions.forEach { key ->
                        SegmentChip(key, false) { onReplay(key) }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            ConsoleField(flagIDText, onFlagID, "Flag ID (optional)", Modifier.testTag("eval-flag-id"))
            Spacer(modifier = Modifier.height(12.dp))
            Text("ENTITY", style = MaterialTheme.typography.labelSmall, color = FlagentConsole.TextFaint)
            Spacer(modifier = Modifier.height(6.dp))
            ConsoleField(entityID, onEntityID, "Entity ID", mono = true)
            Spacer(modifier = Modifier.height(8.dp))
            ConsoleField(entityType, onEntityType, "Entity type")
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = enableDebug,
                    onCheckedChange = onEnableDebug,
                    colors = CheckboxDefaults.colors(
                        checkedColor = FlagentConsole.Primary,
                        uncheckedColor = FlagentConsole.TextFaint,
                        checkmarkColor = Color.White
                    )
                )
                Text("Enable debug log", color = FlagentConsole.TextMuted, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = onEvaluate,
                enabled = !evaluating,
                modifier = Modifier.fillMaxWidth().testTag("evaluate-button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FlagentConsole.Primary, contentColor = Color.White)
            ) {
                Text(if (evaluating) "Evaluating…" else "Evaluate", fontWeight = FontWeight.SemiBold)
            }
        }

        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut()
        ) {
            error?.let { msg ->
                ConsolePanel(
                    modifier = Modifier.fillMaxWidth(),
                    border = FlagentConsole.Danger.copy(alpha = 0.35f),
                    background = FlagentConsole.DangerSoft
                ) {
                    Text(msg, color = Color(0xFFFECACA), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        AnimatedVisibility(
            visible = result != null,
            enter = fadeIn(tween(240)) + slideInVertically(tween(280)) { it / 8 },
            exit = fadeOut()
        ) {
            result?.let { r ->
                ConsolePanel(modifier = Modifier.fillMaxWidth().testTag("result-card")) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Result", style = MaterialTheme.typography.titleMedium, color = FlagentConsole.Text)
                        TextButton(onClick = { onCopy(r) }) {
                            Text(if (copied) "Copied" else "Copy", color = FlagentConsole.Primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ResultLine("Flag", r.flagKey ?: "—")
                    ResultLine("Variant", r.variantKey ?: "—")
                    ResultLine("Segment", r.segmentID?.toString() ?: "—")
                    r.variantAttachment?.let { ResultLine("Attachment", it.toString()) }
                    if (enableDebug && r.evalDebugLog != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(FlagentConsole.CodeBg)
                                .padding(10.dp)
                        ) {
                            Column {
                                Text(
                                    r.evalDebugLog?.msg ?: "",
                                    color = FlagentConsole.CodeText,
                                    fontFamily = FlagentConsole.Mono,
                                    fontSize = 11.sp
                                )
                                r.evalDebugLog?.segmentDebugLogs?.forEach { seg ->
                                    Text(
                                        "segment ${seg.segmentID}: ${seg.msg ?: ""}",
                                        color = FlagentConsole.CodeText,
                                        fontFamily = FlagentConsole.Mono,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = lastEvals.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut()) {
            ConsolePanel(modifier = Modifier.fillMaxWidth()) {
                Text("Last evaluations", style = MaterialTheme.typography.titleMedium, color = FlagentConsole.Text)
                Spacer(modifier = Modifier.height(8.dp))
                lastEvals.take(8).forEachIndexed { index, r ->
                    Text(
                        "${index + 1}   ${r.flagKey ?: "id=${r.flagID}"}   →   ${r.variantKey ?: "—"}",
                        color = FlagentConsole.CodeText,
                        fontFamily = FlagentConsole.Mono,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { r.flagKey?.let(onReplay) }
                            .padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CachePane(
    flagsCount: Int,
    overrides: Map<String, String>,
    evalCount: Int,
    entity: String,
    cacheMessage: String?,
    onClearCache: () -> Unit,
    onEvict: () -> Unit,
    onClearOverrides: () -> Unit
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ConsolePanel(modifier = Modifier.fillMaxWidth()) {
            Text("Cache", style = MaterialTheme.typography.titleMedium, color = FlagentConsole.Text)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Clears in-memory evaluation results. Overrides stay until you clear them.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.testTag("clear-cache-button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, FlagentConsole.HairlineStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FlagentConsole.Text)
                ) { Text("Clear cache") }
                OutlinedButton(
                    onClick = onEvict,
                    modifier = Modifier.testTag("evict-expired-button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, FlagentConsole.HairlineStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FlagentConsole.Text)
                ) { Text("Evict expired") }
            }
            AnimatedVisibility(visible = cacheMessage != null, enter = fadeIn(), exit = fadeOut()) {
                cacheMessage?.let {
                    Text(it, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        ConsolePanel(modifier = Modifier.fillMaxWidth()) {
            Text("Session", style = MaterialTheme.typography.titleMedium, color = FlagentConsole.Text)
            Spacer(modifier = Modifier.height(8.dp))
            ResultLine("Flags", flagsCount.toString())
            ResultLine("Overrides", overrides.size.toString())
            ResultLine("Evaluations", evalCount.toString())
            ResultLine("Entity", entity)
            if (overrides.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                overrides.toList().sortedBy { it.first }.forEach { (key, variant) ->
                    ResultLine(key, variant)
                }
                TextButton(onClick = onClearOverrides) {
                    Text("Clear all overrides", color = FlagentConsole.Primary)
                }
            }
        }
    }
}

@Composable
private fun LoadingPulse() {
    val pulse = rememberInfiniteTransition(label = "load")
    val alpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "load-alpha"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.alpha(alpha)) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(FlagentConsole.PanelRaised)
            )
        }
        Text("Loading snapshot…", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ConsoleHeader(eyebrow: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(eyebrow, color = FlagentConsole.Primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("debug-title"))
        AnimatedContent(targetState = subtitle, label = "subtitle") { text ->
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ConsolePanel(
    modifier: Modifier = Modifier,
    border: Color = FlagentConsole.Hairline,
    background: Color = FlagentConsole.Panel,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) { content() }
}

@Composable
private fun ConsoleField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = if (mono) FlagentConsole.Mono else FontFamily.Default,
            color = FlagentConsole.Text
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FlagentConsole.Primary,
            unfocusedBorderColor = FlagentConsole.HairlineStrong,
            focusedLabelColor = FlagentConsole.Primary,
            unfocusedLabelColor = FlagentConsole.TextFaint,
            cursorColor = FlagentConsole.Primary,
            focusedTextColor = FlagentConsole.Text,
            unfocusedTextColor = FlagentConsole.Text,
            focusedContainerColor = FlagentConsole.PanelRaised,
            unfocusedContainerColor = FlagentConsole.PanelRaised
        )
    )
}

@Composable
private fun GhostAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(label, color = FlagentConsole.Primary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SegmentChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) FlagentConsole.PrimarySoft else Color.Transparent, tween(180), label = "chip-bg")
    val fg by animateColorAsState(if (selected) FlagentConsole.Primary else FlagentConsole.TextMuted, tween(180), label = "chip-fg")
    val stroke by animateColorAsState(
        if (selected) FlagentConsole.Primary.copy(alpha = 0.45f) else FlagentConsole.HairlineStrong,
        tween(180),
        label = "chip-stroke"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, stroke, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = FlagentConsole.TextMuted, style = MaterialTheme.typography.bodySmall)
        Text(value, color = FlagentConsole.Text, fontWeight = FontWeight.Medium, fontFamily = FlagentConsole.Mono, fontSize = 13.sp)
    }
}

@Composable
private fun FlagListEntry(
    entry: FlagsListEntry,
    overrides: Map<String, String>,
    onEvaluate: (String) -> Unit,
    onOverride: (String, String) -> Unit,
    onClear: (String) -> Unit
) {
    when (entry) {
        is FlagsListEntry.Group -> Text(
            entry.name.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = FlagentConsole.Primary,
            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp).testTag("group-${entry.name}")
        )
        is FlagsListEntry.Flag -> FlagRowItem(
            flagRow = entry.row,
            overrideValue = overrides[entry.row.key],
            onEvaluate = { onEvaluate(entry.row.key) },
            onSetOverride = { v -> onOverride(entry.row.key, v) },
            onClearOverride = { onClear(entry.row.key) },
            modifier = Modifier.testTag("flag-row-${entry.row.key}")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlagRowItem(
    flagRow: FlagRow,
    overrideValue: String?,
    onEvaluate: () -> Unit,
    onSetOverride: (String) -> Unit,
    onClearOverride: () -> Unit,
    modifier: Modifier = Modifier
) {
    var optionsExpanded by remember { mutableStateOf(false) }
    val options = listOf("disabled") + flagRow.variantKeys
    val dot by animateColorAsState(
        if (flagRow.enabled) FlagentConsole.Success else FlagentConsole.Danger,
        tween(220),
        label = "dot"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = 420f))
            .padding(vertical = 10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dot))
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEvaluate)
            ) {
                Text(
                    flagRow.key,
                    color = FlagentConsole.Primary,
                    fontFamily = FlagentConsole.Mono,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
                flagRow.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
                val variantLabel = when {
                    flagRow.variantKeys.isEmpty() -> "no variants"
                    flagRow.variantKeys.size == 1 && flagRow.variantKeys[0] in setOf("on", "off") -> null
                    else -> flagRow.variantKeys.joinToString("  ·  ")
                }
                if (variantLabel != null) {
                    Text(variantLabel, color = FlagentConsole.TextFaint, fontFamily = FlagentConsole.Mono, fontSize = 11.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    text = overrideValue ?: if (flagRow.enabled) "on" else "off",
                    tone = when {
                        overrideValue != null -> PillTone.Override
                        flagRow.enabled -> PillTone.On
                        else -> PillTone.Off
                    }
                )
                Row {
                    TextButton(
                        onClick = { optionsExpanded = !optionsExpanded },
                        modifier = Modifier.testTag("override-${flagRow.key}")
                    ) {
                        Text(if (overrideValue != null) "Change" else "Override", color = FlagentConsole.Primary, fontSize = 12.sp)
                    }
                    if (overrideValue != null) {
                        TextButton(onClick = onClearOverride, modifier = Modifier.testTag("clear-override-${flagRow.key}")) {
                            Text("Clear", color = FlagentConsole.TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = optionsExpanded,
            enter = fadeIn(tween(160)) + expandVertically(tween(220)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { opt ->
                    SegmentChip(
                        label = opt,
                        selected = overrideValue == opt,
                        modifier = Modifier.testTag("override-option-$opt"),
                        onClick = {
                            onSetOverride(opt)
                            optionsExpanded = false
                        }
                    )
                }
            }
        }
        Box(modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(1.dp).background(FlagentConsole.Hairline))
    }
}

private enum class PillTone { On, Off, Override }

@Composable
private fun StatusPill(text: String, tone: PillTone) {
    val bg by animateColorAsState(
        when (tone) {
            PillTone.On -> FlagentConsole.SuccessSoft
            PillTone.Off -> FlagentConsole.DangerSoft
            PillTone.Override -> FlagentConsole.PrimarySoft
        },
        tween(200),
        label = "pill-bg"
    )
    val fg by animateColorAsState(
        when (tone) {
            PillTone.On -> FlagentConsole.Success
            PillTone.Off -> Color(0xFFFCA5A5)
            PillTone.Override -> FlagentConsole.Primary
        },
        tween(200),
        label = "pill-fg"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = FlagentConsole.Mono)
    }
}
