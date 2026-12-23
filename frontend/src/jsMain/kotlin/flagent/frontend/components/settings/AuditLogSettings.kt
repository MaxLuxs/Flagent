package flagent.frontend.components.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import flagent.frontend.api.ApiClient
import flagent.frontend.api.AuditLogEntryResponse
import flagent.frontend.components.common.Pagination
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.state.ThemeMode
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.util.ErrorHandler
import flagent.frontend.util.triggerDownloadFromString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.placeholder
import org.jetbrains.compose.web.css.AlignItems
import org.jetbrains.compose.web.css.Color
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexWrap
import org.jetbrains.compose.web.css.alignItems
import org.jetbrains.compose.web.css.backgroundColor
import org.jetbrains.compose.web.css.border
import org.jetbrains.compose.web.css.borderRadius
import org.jetbrains.compose.web.css.color
import org.jetbrains.compose.web.css.cursor
import org.jetbrains.compose.web.css.display
import org.jetbrains.compose.web.css.flexWrap
import org.jetbrains.compose.web.css.fontSize
import org.jetbrains.compose.web.css.fontWeight
import org.jetbrains.compose.web.css.gap
import org.jetbrains.compose.web.css.marginBottom
import org.jetbrains.compose.web.css.marginTop
import org.jetbrains.compose.web.css.padding
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.css.textAlign
import org.jetbrains.compose.web.css.width
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr
import kotlin.js.Date

@Composable
fun AuditLogSettings(themeMode: ThemeMode) {
    var logs by remember { mutableStateOf<List<AuditLogEntryResponse>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var actor by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }
    var resource by remember { mutableStateOf("") }
    var startLocal by remember { mutableStateOf("") }
    var endLocal by remember { mutableStateOf("") }
    var page by remember { mutableStateOf(1) }
    val pageSize = 50
    val scope = remember { CoroutineScope(Dispatchers.Main) }

    fun load() {
        scope.launch {
            loading = true
            error = null
            ErrorHandler.withErrorHandling(
                block = {
                    val response = ApiClient.getAuditLogs(
                        resource = resource,
                        action = action,
                        actor = actor,
                        startMs = datetimeLocalToEpochMs(startLocal),
                        endMs = datetimeLocalToEpochMs(endLocal),
                        limit = pageSize,
                        offset = (page - 1) * pageSize
                    )
                    logs = response.logs
                    total = response.total
                },
                onError = { err -> error = ErrorHandler.getUserMessage(err) }
            )
            loading = false
        }
    }

    fun downloadExport(format: String) {
        scope.launch {
            error = null
            ErrorHandler.withErrorHandling(
                block = {
                    val body = ApiClient.exportAuditLogs(
                        format = format,
                        resource = resource,
                        action = action,
                        actor = actor,
                        startMs = datetimeLocalToEpochMs(startLocal),
                        endMs = datetimeLocalToEpochMs(endLocal)
                    )
                    triggerDownloadFromString(
                        body,
                        "audit-logs.$format",
                        if (format == "csv") "text/csv;charset=utf-8" else "application/json"
                    )
                },
                onError = { err -> error = ErrorHandler.getUserMessage(err) }
            )
        }
    }

    LaunchedEffect(page) { load() }

    Div({
        style {
            backgroundColor(FlagentTheme.cardBg(themeMode))
            borderRadius(8.px)
            padding(20.px)
            property("box-shadow", FlagentTheme.ShadowCard)
        }
    }) {
        H2({
            style {
                fontSize(20.px)
                fontWeight("600")
                marginBottom(8.px)
                color(FlagentTheme.text(themeMode))
            }
        }) { Text(LocalizedStrings.auditLogsTab) }
        P({
            style {
                color(FlagentTheme.textLight(themeMode))
                marginBottom(16.px)
                fontSize(14.px)
            }
        }) { Text(LocalizedStrings.auditLogsDescription) }

        Div({
            style {
                display(DisplayStyle.Flex)
                flexWrap(FlexWrap.Wrap)
                gap(8.px)
                marginBottom(16.px)
                alignItems(AlignItems.FlexEnd)
            }
        }) {
            FilterField(themeMode, LocalizedStrings.auditActor, actor, LocalizedStrings.auditActor) { actor = it }
            FilterField(themeMode, LocalizedStrings.auditAction, action, LocalizedStrings.auditAction) { action = it }
            FilterField(themeMode, LocalizedStrings.auditResource, resource, LocalizedStrings.auditResource) { resource = it }
            DateField(themeMode, LocalizedStrings.auditStart, startLocal) { startLocal = it }
            DateField(themeMode, LocalizedStrings.auditEnd, endLocal) { endLocal = it }
            Button({
                style {
                    padding(8.px, 14.px)
                    backgroundColor(FlagentTheme.Primary)
                    color(Color.white)
                    border(0.px)
                    borderRadius(FlagentTheme.RadiusControl)
                    cursor("pointer")
                    fontSize(13.px)
                    fontWeight("500")
                }
                onClick {
                    if (page == 1) load() else page = 1
                }
            }) { Text(LocalizedStrings.auditApplyFilters) }
            Button({
                style {
                    padding(8.px, 14.px)
                    backgroundColor(FlagentTheme.inputBg(themeMode))
                    color(FlagentTheme.text(themeMode))
                    border(1.px, org.jetbrains.compose.web.css.LineStyle.Solid, FlagentTheme.inputBorder(themeMode))
                    borderRadius(FlagentTheme.RadiusControl)
                    cursor("pointer")
                    fontSize(13.px)
                }
                onClick { downloadExport("json") }
            }) { Text(LocalizedStrings.auditExportJson) }
            Button({
                style {
                    padding(8.px, 14.px)
                    backgroundColor(FlagentTheme.inputBg(themeMode))
                    color(FlagentTheme.text(themeMode))
                    border(1.px, org.jetbrains.compose.web.css.LineStyle.Solid, FlagentTheme.inputBorder(themeMode))
                    borderRadius(FlagentTheme.RadiusControl)
                    cursor("pointer")
                    fontSize(13.px)
                }
                onClick { downloadExport("csv") }
            }) { Text(LocalizedStrings.auditExportCsv) }
        }

        if (error != null) {
            Div({
                style {
                    padding(12.px)
                    backgroundColor(FlagentTheme.errorBg(themeMode))
                    borderRadius(FlagentTheme.RadiusControl)
                    color(FlagentTheme.errorText(themeMode))
                    marginBottom(12.px)
                }
            }) { Text(error!!) }
        }

        when {
            loading -> Div({
                style {
                    padding(20.px)
                    textAlign("center")
                    color(FlagentTheme.textLight(themeMode))
                }
            }) { Text(LocalizedStrings.loading) }
            logs.isEmpty() -> Div({
                style {
                    padding(20.px)
                    backgroundColor(FlagentTheme.inputBg(themeMode))
                    borderRadius(FlagentTheme.RadiusControl)
                    textAlign("center")
                    color(FlagentTheme.textLight(themeMode))
                }
            }) { Text(LocalizedStrings.auditLogsEmpty) }
            else -> {
                Span({
                    style {
                        display(DisplayStyle.Block)
                        fontSize(13.px)
                        color(FlagentTheme.textLight(themeMode))
                        marginBottom(8.px)
                    }
                }) { Text(LocalizedStrings.auditLogsCount(logs.size, total)) }
                Table({
                    style {
                        width(100.percent)
                        property("border-collapse", "collapse")
                        fontSize(13.px)
                    }
                }) {
                    Thead {
                        Tr {
                            HeaderCell(themeMode, LocalizedStrings.auditTime)
                            HeaderCell(themeMode, LocalizedStrings.auditActor)
                            HeaderCell(themeMode, LocalizedStrings.auditAction)
                            HeaderCell(themeMode, LocalizedStrings.auditResource)
                            HeaderCell(themeMode, LocalizedStrings.auditDetails)
                        }
                    }
                    Tbody {
                        logs.forEach { entry ->
                            Tr({
                                style {
                                    property("border-top", "1px solid ${FlagentTheme.cardBorder(themeMode)}")
                                }
                            }) {
                                BodyCell(themeMode, formatTimestamp(entry.timestamp))
                                BodyCell(themeMode, entry.actor)
                                BodyCell(themeMode, entry.action)
                                BodyCell(themeMode, entry.resource)
                                BodyCell(themeMode, entry.details.toString())
                            }
                        }
                    }
                }
                Pagination(
                    currentPage = page,
                    totalPages = ((total + pageSize - 1) / pageSize).coerceAtLeast(1),
                    onPageChange = { page = it }
                )
            }
        }
    }
}

@Composable
private fun FilterField(
    themeMode: ThemeMode,
    label: String,
    value: String,
    placeholderText: String,
    onValue: (String) -> Unit
) {
    Div {
        Div({
            style {
                fontSize(12.px)
                color(FlagentTheme.textLight(themeMode))
                marginBottom(4.px)
            }
        }) { Text(label) }
        Input(InputType.Text) {
            value(value)
            placeholder(placeholderText)
            onInput { onValue(it.value) }
            style {
                padding(8.px, 10.px)
                borderRadius(FlagentTheme.RadiusControl)
                border(1.px, org.jetbrains.compose.web.css.LineStyle.Solid, FlagentTheme.inputBorder(themeMode))
                backgroundColor(FlagentTheme.inputBg(themeMode))
                color(FlagentTheme.text(themeMode))
                fontSize(13.px)
                width(140.px)
            }
        }
    }
}

@Composable
private fun DateField(
    themeMode: ThemeMode,
    label: String,
    value: String,
    onValue: (String) -> Unit
) {
    Div {
        Div({
            style {
                fontSize(12.px)
                color(FlagentTheme.textLight(themeMode))
                marginBottom(4.px)
            }
        }) { Text(label) }
        Input(InputType.DateTimeLocal) {
            value(value)
            onInput { onValue(it.value) }
            style {
                padding(8.px, 10.px)
                borderRadius(FlagentTheme.RadiusControl)
                border(1.px, org.jetbrains.compose.web.css.LineStyle.Solid, FlagentTheme.inputBorder(themeMode))
                backgroundColor(FlagentTheme.inputBg(themeMode))
                color(FlagentTheme.text(themeMode))
                fontSize(13.px)
            }
        }
    }
}

@Composable
private fun HeaderCell(themeMode: ThemeMode, label: String) {
    Th({
        style {
            textAlign("left")
            padding(8.px)
            color(FlagentTheme.textLight(themeMode))
            fontWeight("600")
        }
    }) { Text(label) }
}

@Composable
private fun BodyCell(themeMode: ThemeMode, value: String) {
    Td({
        style {
            padding(8.px)
            color(FlagentTheme.text(themeMode))
            property("vertical-align", "top")
            property("word-break", "break-word")
        }
    }) { Text(value) }
}

private fun datetimeLocalToEpochMs(value: String): Long? {
    if (value.isBlank()) return null
    val parsed = Date.parse(value)
    return if (parsed.isNaN()) null else parsed.toLong()
}

private fun formatTimestamp(timestamp: Long): String =
    Date(timestamp).toISOString()
