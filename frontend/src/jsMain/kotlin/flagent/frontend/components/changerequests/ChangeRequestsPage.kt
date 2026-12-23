package flagent.frontend.components.changerequests

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import flagent.frontend.api.ApiClient
import flagent.frontend.api.ChangeItemRequest
import flagent.frontend.api.ChangeRequestResponse
import flagent.frontend.components.common.EmptyState
import flagent.frontend.components.common.PageHeader
import flagent.frontend.components.common.Pagination
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.util.ErrorHandler
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.Color
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexWrap
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.backgroundColor
import org.jetbrains.compose.web.css.border
import org.jetbrains.compose.web.css.borderRadius
import org.jetbrains.compose.web.css.color
import org.jetbrains.compose.web.css.cursor
import org.jetbrains.compose.web.css.display
import org.jetbrains.compose.web.css.flexWrap
import org.jetbrains.compose.web.css.fontSize
import org.jetbrains.compose.web.css.gap
import org.jetbrains.compose.web.css.marginBottom
import org.jetbrains.compose.web.css.marginTop
import org.jetbrains.compose.web.css.padding
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.css.width
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun ChangeRequestsPage() {
    val themeMode = LocalThemeMode.current
    var items by remember { mutableStateOf<List<ChangeRequestResponse>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var flagId by remember { mutableStateOf("") }
    var enabledValue by remember { mutableStateOf("true") }
    var canWrite by remember { mutableStateOf(false) }
    var currentEmail by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf(1) }
    val pageSize = 50
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            loading = true
            error = null
            ErrorHandler.withErrorHandling(
                block = {
                    val me = ApiClient.getMe()
                    canWrite = me.permissions.contains("FLAGS_WRITE")
                    currentEmail = me.email
                    val response = ApiClient.getChangeRequests(
                        limit = pageSize,
                        offset = (page - 1) * pageSize
                    )
                    items = response.changeRequests
                    total = response.total
                },
                onError = { err -> error = ErrorHandler.getUserMessage(err) }
            )
            loading = false
        }
    }

    fun act(block: suspend () -> Unit) {
        scope.launch {
            error = null
            ErrorHandler.withErrorHandling(
                block = {
                    block()
                    val response = ApiClient.getChangeRequests(
                        limit = pageSize,
                        offset = (page - 1) * pageSize
                    )
                    items = response.changeRequests
                    total = response.total
                },
                onError = { err -> error = ErrorHandler.getUserMessage(err) }
            )
        }
    }

    LaunchedEffect(page) { reload() }

    Div {
        PageHeader(
            title = LocalizedStrings.changeRequestsTitle,
            subtitle = LocalizedStrings.changeRequestsSubtitle
        )
        if (canWrite) {
            Div({
                style {
                    display(DisplayStyle.Flex)
                    flexWrap(FlexWrap.Wrap)
                    gap(8.px)
                    marginBottom(16.px)
                }
            }) {
                Input(InputType.Text) {
                    value(flagId)
                    onInput { flagId = it.value }
                    attr("placeholder", LocalizedStrings.changeRequestsFlagId)
                    style {
                        padding(8.px, 10.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        border(1.px, LineStyle.Solid, FlagentTheme.inputBorder(themeMode))
                        backgroundColor(FlagentTheme.inputBg(themeMode))
                        color(FlagentTheme.text(themeMode))
                        width(120.px)
                    }
                }
                Select({
                    attr("value", enabledValue)
                    onChange { enabledValue = it.target.value }
                    style {
                        padding(8.px, 10.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        border(1.px, LineStyle.Solid, FlagentTheme.inputBorder(themeMode))
                        backgroundColor(FlagentTheme.inputBg(themeMode))
                        color(FlagentTheme.text(themeMode))
                    }
                }) {
                    Option("true") { Text(LocalizedStrings.changeRequestsEnable) }
                    Option("false") { Text(LocalizedStrings.changeRequestsDisable) }
                }
                Button({
                    style {
                        padding(8.px, 14.px)
                        backgroundColor(FlagentTheme.Primary)
                        color(Color.white)
                        border(0.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        cursor("pointer")
                    }
                    onClick {
                        val id = flagId.trim().toIntOrNull() ?: return@onClick
                        act {
                            ApiClient.createChangeRequest(
                                flagId = id,
                                changes = listOf(
                                    ChangeItemRequest(
                                        field = "enabled",
                                        value = JsonPrimitive(enabledValue == "true")
                                    )
                                )
                            )
                        }
                    }
                }) { Text(LocalizedStrings.changeRequestsCreate) }
            }
        }

        if (error != null) {
            Div({
                style {
                    padding(12.px)
                    backgroundColor(FlagentTheme.errorBg(themeMode))
                    color(FlagentTheme.errorText(themeMode))
                    borderRadius(FlagentTheme.RadiusControl)
                    marginBottom(12.px)
                }
            }) { Text(error!!) }
        }

        when {
            loading -> Div({ style { padding(20.px) } }) { Text(LocalizedStrings.loading) }
            items.isEmpty() -> EmptyState(
                icon = "rule",
                title = LocalizedStrings.changeRequestsEmpty,
                description = LocalizedStrings.changeRequestsSubtitle
            )
            else -> {
                items.forEach { cr ->
                    Div({
                        style {
                            padding(12.px, 16.px)
                            marginBottom(8.px)
                            backgroundColor(FlagentTheme.cardBg(themeMode))
                            borderRadius(8.px)
                            border(1.px, LineStyle.Solid, FlagentTheme.cardBorder(themeMode))
                        }
                    }) {
                        Span({ style { fontSize(14.px); color(FlagentTheme.text(themeMode)) } }) {
                            val statusLabel = if (cr.expired) LocalizedStrings.changeRequestsExpired else cr.status
                            Text("#${cr.id} · flag ${cr.flagId} · $statusLabel · ${cr.createdBy}")
                        }
                        Div({
                            style {
                                marginTop(6.px)
                                fontSize(13.px)
                                color(FlagentTheme.textLight(themeMode))
                            }
                        }) { Text(cr.changes) }
                        if (canWrite) {
                            Div({
                                style {
                                    display(DisplayStyle.Flex)
                                    gap(8.px)
                                    marginTop(8.px)
                                }
                            }) {
                                if (cr.status == "PENDING") {
                                    val ownRequest = currentEmail != null &&
                                        cr.createdBy.equals(currentEmail, ignoreCase = true)
                                    if (!ownRequest && !cr.expired) {
                                        ActionButton(LocalizedStrings.changeRequestsApprove) {
                                            act { ApiClient.approveChangeRequest(cr.id) }
                                        }
                                    }
                                    ActionButton(LocalizedStrings.changeRequestsReject) {
                                        act { ApiClient.rejectChangeRequest(cr.id) }
                                    }
                                }
                                if (cr.status == "APPROVED" && !cr.expired) {
                                    ActionButton(LocalizedStrings.changeRequestsApply) {
                                        act { ApiClient.applyChangeRequest(cr.id) }
                                    }
                                }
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
private fun ActionButton(label: String, onClick: () -> Unit) {
    Button({
        style {
            padding(6.px, 10.px)
            backgroundColor(FlagentTheme.Primary)
            color(Color.white)
            border(0.px)
            borderRadius(FlagentTheme.RadiusControl)
            cursor("pointer")
            fontSize(13.px)
        }
        onClick { onClick() }
    }) { Text(label) }
}
