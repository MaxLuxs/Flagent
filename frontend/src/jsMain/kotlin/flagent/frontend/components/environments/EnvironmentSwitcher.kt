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
import flagent.frontend.state.SelectedEnvironment
import flagent.frontend.theme.FlagentTheme
import org.jetbrains.compose.web.css.Color
import org.jetbrains.compose.web.css.backgroundColor
import org.jetbrains.compose.web.css.border
import org.jetbrains.compose.web.css.borderRadius
import org.jetbrains.compose.web.css.color
import org.jetbrains.compose.web.css.fontSize
import org.jetbrains.compose.web.css.padding
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Option
import org.jetbrains.compose.web.dom.Select
import org.jetbrains.compose.web.dom.Text

@Composable
fun EnvironmentSwitcher() {
    var environments by remember { mutableStateOf<List<EnvironmentResponse>>(emptyList()) }
    LaunchedEffect(Unit) {
        environments = runCatching { ApiClient.getEnvironments() }.getOrDefault(emptyList())
    }
    val selected = SelectedEnvironment.id
    Select({
        attr("aria-label", LocalizedStrings.environmentsNav)
        attr("value", selected?.toString() ?: "")
        onChange {
            SelectedEnvironment.select(it.target.value.takeIf { v -> v.isNotBlank() }?.toLongOrNull())
        }
        style {
            padding(6.px, 10.px)
            borderRadius(FlagentTheme.RadiusControl)
            border(0.px)
            backgroundColor(FlagentTheme.Overlay)
            color(Color.white)
            fontSize(13.px)
            property("max-width", "180px")
        }
    }) {
        Option(value = "") { Text(LocalizedStrings.environmentsAll) }
        environments.forEach { env ->
            Option(value = env.id.toString()) { Text(env.name) }
        }
    }
}
