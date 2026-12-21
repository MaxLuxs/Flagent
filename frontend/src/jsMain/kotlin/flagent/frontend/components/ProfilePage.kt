package flagent.frontend.components

import androidx.compose.runtime.Composable
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.viewmodel.AuthViewModel
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

@Composable
fun ProfilePage(authViewModel: AuthViewModel) {
    val themeMode = LocalThemeMode.current
    val user = authViewModel.currentUser
    Div({
        style {
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            gap(12.px)
            padding(8.px)
        }
    }) {
        H2({
            style {
                fontSize(22.px)
                fontWeight(600)
                marginBottom(8.px)
                color(FlagentTheme.text(themeMode))
            }
        }) { Text(LocalizedStrings.profileTitle) }
        ProfileRow(LocalizedStrings.profileEmail, user?.email ?: "—")
        ProfileRow(LocalizedStrings.profileName, user?.name?.takeIf { it.isNotBlank() } ?: "—")
        ProfileRow(LocalizedStrings.profileAuthMethod, LocalizedStrings.profileAdminPassword)
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    val themeMode = LocalThemeMode.current
    Div({
        style {
            padding(14.px, 16.px)
            backgroundColor(FlagentTheme.cardBg(themeMode))
            property("border", "1px solid ${FlagentTheme.cardBorder(themeMode)}")
            borderRadius(FlagentTheme.RadiusCard)
        }
    }) {
        Span({
            style {
                display(DisplayStyle.Block)
                fontSize(12.px)
                color(FlagentTheme.textLight(themeMode))
                marginBottom(4.px)
            }
        }) { Text(label) }
        Span({
            style {
                fontSize(15.px)
                color(FlagentTheme.text(themeMode))
            }
        }) { Text(value) }
    }
}
