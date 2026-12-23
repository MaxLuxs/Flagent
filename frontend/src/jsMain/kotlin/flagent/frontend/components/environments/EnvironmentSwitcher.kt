package flagent.frontend.components.environments

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import flagent.frontend.api.ApiClient
import flagent.frontend.api.EnvironmentResponse
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.state.SelectedEnvironment
import flagent.frontend.state.ThemeMode
import flagent.frontend.theme.FlagentTheme
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

@Composable
fun EnvironmentSwitcher() {
    var environments by remember { mutableStateOf<List<EnvironmentResponse>>(emptyList()) }
    LaunchedEffect(Unit) {
        environments = runCatching { ApiClient.getEnvironments() }.getOrDefault(emptyList())
    }
    val selected = SelectedEnvironment.id
    val themeMode = LocalThemeMode.current
    val dark = themeMode == ThemeMode.Dark
    Select({
        classes("env-switcher")
        attr("aria-label", LocalizedStrings.environmentsNav)
        attr("value", selected?.toString() ?: "")
        onChange {
            SelectedEnvironment.select(it.target.value.takeIf { v -> v.isNotBlank() }?.toLongOrNull())
        }
        style {
            padding(6.px, 10.px)
            borderRadius(FlagentTheme.RadiusControl)
            border(1.px)
            property("border-style", "solid")
            property("border-color", if (dark) "rgba(255,255,255,0.16)" else FlagentTheme.cardBorder(themeMode).toString())
            backgroundColor(if (dark) FlagentTheme.Overlay else FlagentTheme.inputBg(themeMode))
            color(if (dark) Color.white else FlagentTheme.text(themeMode))
            fontSize(13.px)
            property("max-width", "160px")
        }
    }) {
        Option(value = "") { Text(LocalizedStrings.environmentsAll) }
        environments.forEach { env ->
            Option(value = env.id.toString()) { Text(env.name) }
        }
    }
}
