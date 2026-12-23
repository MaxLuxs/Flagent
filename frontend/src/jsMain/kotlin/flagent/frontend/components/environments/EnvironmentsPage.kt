package flagent.frontend.components.environments

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import flagent.frontend.api.ApiClient
import flagent.frontend.api.EnvironmentResponse
import flagent.frontend.components.Icon
import flagent.frontend.components.common.EmptyState
import flagent.frontend.components.common.PageHeader
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.state.SelectedEnvironment
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.util.ErrorHandler
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.AlignItems
import org.jetbrains.compose.web.css.Color
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.alignItems
import org.jetbrains.compose.web.css.backgroundColor
import org.jetbrains.compose.web.css.border
import org.jetbrains.compose.web.css.borderRadius
import org.jetbrains.compose.web.css.color
import org.jetbrains.compose.web.css.cursor
import org.jetbrains.compose.web.css.display
import org.jetbrains.compose.web.css.fontSize
import org.jetbrains.compose.web.css.gap
import org.jetbrains.compose.web.css.marginBottom
import org.jetbrains.compose.web.css.marginLeft
import org.jetbrains.compose.web.css.marginTop
import org.jetbrains.compose.web.css.maxWidth
import org.jetbrains.compose.web.css.padding
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.css.textAlign
import org.jetbrains.compose.web.css.width
import org.jetbrains.compose.web.dom.Br
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun EnvironmentsPage() {
    val themeMode = LocalThemeMode.current
    var environments by remember { mutableStateOf<List<EnvironmentResponse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var createKey by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            isLoading = true
            error = null
            ErrorHandler.withErrorHandling(
                block = { environments = ApiClient.getEnvironments() },
                onError = { err -> error = ErrorHandler.getUserMessage(err) }
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    Div({ style { padding(0.px) } }) {
        PageHeader(
            title = LocalizedStrings.environmentsTitle,
            subtitle = LocalizedStrings.environmentsSubtitle
        )
        if (isLoading) {
            Div({ style { textAlign("center"); padding(40.px) } }) { Text(LocalizedStrings.loading) }
        } else if (error != null) {
            EmptyState(
                icon = "layers",
                title = LocalizedStrings.environmentsUnavailable,
                description = error
            )
        } else {
            Button({
                style {
                    padding(10.px, 16.px)
                    backgroundColor(FlagentTheme.Primary)
                    color(Color.white)
                    border(0.px)
                    borderRadius(FlagentTheme.RadiusControl)
                    cursor("pointer")
                    fontSize(14.px)
                }
                onClick { showCreate = true; createName = ""; createKey = "" }
            }) {
                Icon("add", size = 18.px, color = FlagentTheme.Background)
                Text(" ${LocalizedStrings.environmentsCreate}")
            }
            if (showCreate) {
                Div({
                    style {
                        marginTop(16.px)
                        padding(16.px)
                        backgroundColor(FlagentTheme.cardBg(themeMode))
                        borderRadius(8.px)
                        border(1.px, LineStyle.Solid, FlagentTheme.cardBorder(themeMode))
                    }
                }) {
                    Text(LocalizedStrings.environmentsName); Br()
                    Input(InputType.Text, {
                        value(createName)
                        onInput { createName = it.value }
                        style { width(100.percent); maxWidth(300.px); padding(8.px); marginBottom(8.px) }
                    })
                    Br()
                    Text(LocalizedStrings.environmentsKey); Br()
                    Input(InputType.Text, {
                        value(createKey)
                        onInput { createKey = it.value }
                        style { width(100.percent); maxWidth(300.px); padding(8.px); marginBottom(8.px) }
                    })
                    Br()
                    Button({
                        onClick {
                            val name = createName.trim()
                            val key = createKey.trim().ifBlank { name.lowercase().replace(" ", "_") }
                            if (name.isBlank() || key.isBlank()) return@onClick
                            scope.launch {
                                ErrorHandler.withErrorHandling(
                                    block = {
                                        val created = ApiClient.createEnvironment(key, name)
                                        environments = ApiClient.getEnvironments()
                                        SelectedEnvironment.select(created.id)
                                        showCreate = false
                                    },
                                    onError = { err -> error = ErrorHandler.getUserMessage(err) }
                                )
                            }
                        }
                    }) { Text(LocalizedStrings.environmentsCreate) }
                }
            }
            Div({ style { marginTop(16.px); maxWidth(720.px) } }) {
                environments.forEach { env ->
                    val selected = SelectedEnvironment.id == env.id
                    Div({
                        style {
                            display(DisplayStyle.Flex)
                            alignItems(AlignItems.Center)
                            gap(10.px)
                            padding(12.px, 16.px)
                            marginBottom(8.px)
                            backgroundColor(FlagentTheme.cardBg(themeMode))
                            borderRadius(FlagentTheme.RadiusControl)
                            border(1.px, LineStyle.Solid, if (selected) FlagentTheme.Primary else FlagentTheme.cardBorder(themeMode))
                            cursor("pointer")
                        }
                        onClick { SelectedEnvironment.select(env.id) }
                    }) {
                        Icon("layers", size = 18.px, color = if (selected) FlagentTheme.Primary else FlagentTheme.textLight(themeMode))
                        Span({ style { fontSize(15.px); color(FlagentTheme.text(themeMode)) } }) {
                            Text(env.name)
                        }
                        Span({ style { fontSize(13.px); color(FlagentTheme.textLight(themeMode)) } }) {
                            Text(env.key)
                        }
                        if (selected) {
                            Span({ style { fontSize(12.px); color(FlagentTheme.Primary); marginLeft(8.px) } }) {
                                Text(LocalizedStrings.environmentsSelected)
                            }
                        }
                    }
                }
            }
        }
    }
}
