package flagent.frontend.components

import androidx.compose.runtime.*
import flagent.frontend.api.ApiClient
import flagent.frontend.components.Icon
import flagent.frontend.components.tenants.TenantSwitcher
import flagent.frontend.config.AppConfig
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.navigation.Route
import flagent.frontend.navigation.Router
import flagent.frontend.state.BackendOnboardingState
import flagent.frontend.state.LocalGlobalState
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.viewmodel.AnomalyViewModel
import flagent.frontend.viewmodel.AuthViewModel
import flagent.frontend.viewmodel.TenantViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.ATarget
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

/**
 * Navbar component - top navigation bar
 */
@Composable
fun Navbar(authViewModel: AuthViewModel? = null, tenantViewModel: TenantViewModel? = null) {
    val scope = rememberCoroutineScope()
    val globalState = LocalGlobalState.current
    val anomalyViewModel = if (AppConfig.Features.enableAnomalyDetection) {
        remember { AnomalyViewModel() }
    } else null

    LaunchedEffect(tenantViewModel) {
        tenantViewModel?.loadTenants()
    }
    LaunchedEffect(tenantViewModel?.currentTenant) {
        tenantViewModel?.currentTenant?.let { globalState.currentTenant = it }
    }
    LaunchedEffect(Unit) {
        if (anomalyViewModel != null) {
            while (true) {
                anomalyViewModel.loadUnresolvedAlerts()
                delay(30000) // Refresh every 30 seconds
            }
        }
    }
    Div({
        style {
            property("background", "rgba(15, 23, 42, 0.7)")
            property("backdrop-filter", "blur(12px)")
            property("-webkit-backdrop-filter", "blur(12px)")
            property("border-bottom", "1px solid rgba(255,255,255,0.06)")
            color(Color.white)
            padding(18.px, 20.px)
            property("transition", "background 0.2s ease")
        }
    }) {
        Div({
            style {
                display(DisplayStyle.Flex)
                justifyContent(JustifyContent.SpaceBetween)
                alignItems(AlignItems.Center)
                property("width", "100%")
                property("flex-wrap", "wrap")
                gap(10.px)
            }
        }) {
            Div({
                style {
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(12.px)
                }
            }) {
                A(href = "/", attrs = {
                    style {
                        textDecoration("none")
                        color(Color.white)
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(8.px)
                        property("transition", "opacity 0.2s")
                    }
                    onMouseEnter {
                        (it.target as org.w3c.dom.HTMLElement).style.opacity = "0.9"
                    }
                    onMouseLeave {
                        (it.target as org.w3c.dom.HTMLElement).style.opacity = "1.0"
                    }
                }) {
                    FlagentMark(36)
                    H3({
                        style {
                            margin(0.px)
                            fontWeight("bold")
                            color(Color.white)
                            fontSize(22.px)
                        }
                    }) {
                        Text("Flagent")
                    }
                }
                Span({
                    style {
                        fontSize(11.px)
                        color(Color.white)
                        opacity(0.85)
                        padding(4.px, 8.px)
                        property("background-color", "rgba(255, 255, 255, 0.2)")
                        borderRadius(FlagentTheme.RadiusPill)
                        fontWeight("500")
                    }
                }) {
                    Text("v0.7.0")
                }
            }
            Div({
                style {
                    display(DisplayStyle.Flex)
                    gap(15.px)
                    alignItems(AlignItems.Center)
                }
            }) {
                NavLink(LocalizedStrings.dashboardNav, "dashboard", Route.Dashboard.PATH)
                NavLink(LocalizedStrings.flagsNav, "flag", Route.FlagsList.PATH)
                NavLink(LocalizedStrings.experimentsNav, "science", Route.Experiments.PATH)
                NavLink(LocalizedStrings.segments, "segment", Route.Segments.PATH)
                NavLink(LocalizedStrings.analyticsNav, "analytics", Route.Analytics.PATH)
                NavLink(LocalizedStrings.environmentsNav, "layers", Route.Environments.PATH)
                flagent.frontend.components.environments.EnvironmentSwitcher()
                if (AppConfig.Features.enableProjects) {
                    NavLink("Projects", "folder", Route.Projects.PATH)
                }
                if (AppConfig.Features.enableCrashAnalytics) {
                    NavLink(LocalizedStrings.crashNav, "bug_report", Route.Crash.PATH)
                }
                // Alerts with badge
                if (AppConfig.Features.enableAnomalyDetection && anomalyViewModel != null) {
                    Div({
                        style {
                            position(Position.Relative)
                        }
                    }) {
                        A(href = Route.Alerts.PATH, attrs = {
                            style {
                                textDecoration("none")
                                color(Color.white)
                                fontWeight("600")
                                fontSize(14.px)
                                display(DisplayStyle.Flex)
                                alignItems(AlignItems.Center)
                                gap(6.px)
                                padding(8.px, 12.px)
                                borderRadius(FlagentTheme.RadiusControl)
                                property("transition", "background-color 0.2s")
                            }
                            onMouseEnter {
                                (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "rgba(255, 255, 255, 0.15)"
                            }
                            onMouseLeave {
                                (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "transparent"
                            }
                            onClick { e ->
                                e.preventDefault()
                                Router.navigateTo(Route.Alerts)
                            }
                        }) {
                            Icon("notifications", size = 18.px, color = FlagentTheme.Background)
                            Text(LocalizedStrings.alertsNav)
                        }
                        
                        // Badge with count
                        if (anomalyViewModel.alerts.isNotEmpty()) {
                            Span({
                                style {
                                    position(Position.Absolute)
                                    property("top", "-4px")
                                    property("right", "-4px")
                                    backgroundColor(FlagentTheme.Error)
                                    color(Color.white)
                                    fontSize(11.px)
                                    fontWeight("bold")
                                    padding(2.px, 6.px)
                                    borderRadius(FlagentTheme.RadiusControl)
                                    minWidth(18.px)
                                    textAlign("center")
                                }
                            }) {
                                Text(anomalyViewModel.alerts.size.toString())
                            }
                        }
                    }
                }

                if (AppConfig.Features.enableMultiTenancy && tenantViewModel != null) {
                    TenantSwitcher(viewModel = tenantViewModel)
                }

                NavLink(LocalizedStrings.settingsNav, "settings", Route.Settings.PATH)

                if ((AppConfig.requiresAuth || BackendOnboardingState.allowTenantsAndLogin) && authViewModel != null) {
                    if (authViewModel.isAuthenticated) {
                        Span({
                            style {
                                color(Color.white)
                                fontSize(14.px)
                                padding(0.px, 8.px)
                            }
                        }) {
                            Text(authViewModel.currentUser?.name ?: authViewModel.currentUser?.email ?: LocalizedStrings.userFallback)
                        }
                        Button({
                            onClick {
                                scope.launch {
                                    runCatching { ApiClient.ssoLogout() }
                                    authViewModel.logout()
                                    Router.navigateTo(Route.Login)
                                }
                            }
                            style {
                                padding(8.px, 12.px)
                                backgroundColor(Color("transparent"))
                                color(Color.white)
                                border(1.px, LineStyle.Solid, FlagentTheme.Background)
                                borderRadius(FlagentTheme.RadiusControl)
                                cursor("pointer")
                                fontSize(14.px)
                                fontWeight("600")
                            }
                        }) {
                            Text(LocalizedStrings.logoutButton)
                        }
                    } else {
                        A(href = Route.Login.PATH, attrs = {
                            style {
                                textDecoration("none")
                                color(Color.white)
                                fontWeight("600")
                                fontSize(14.px)
                                display(DisplayStyle.Flex)
                                alignItems(AlignItems.Center)
                                gap(6.px)
                                padding(8.px, 12.px)
                                borderRadius(FlagentTheme.RadiusControl)
                                property("transition", "background-color 0.2s")
                            }
                            onMouseEnter {
                                (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "rgba(255, 255, 255, 0.15)"
                            }
                            onMouseLeave {
                                (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "transparent"
                            }
                            onClick { e ->
                                e.preventDefault()
                                Router.navigateTo(Route.Login)
                            }
                        }) {
                            Icon("login", size = 18.px, color = FlagentTheme.Background)
                            Text(LocalizedStrings.loginButton)
                        }
                    }
                }
                
                A(href = "/docs", attrs = {
                    attr("target", "_blank")
                    style {
                        textDecoration("none")
                        color(Color.white)
                        fontWeight("600")
                        fontSize(14.px)
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(6.px)
                        padding(8.px, 12.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        property("transition", "background-color 0.2s")
                    }
                    onMouseEnter {
                        (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "rgba(255, 255, 255, 0.15)"
                    }
                    onMouseLeave {
                        (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "transparent"
                    }
                }) {
                    Icon(
                        name = "menu_book",
                        size = 18.px,
                        color = FlagentTheme.Background
                    )
                    Text(flagent.frontend.i18n.LocalizedStrings.docs)
                }
            }
        }
    }
}

@Composable
private fun NavLink(label: String, icon: String, path: String) {
    A(href = path, attrs = {
        style {
            textDecoration("none")
            color(Color.white)
            fontWeight("600")
            fontSize(14.px)
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            gap(6.px)
            padding(8.px, 12.px)
            borderRadius(FlagentTheme.RadiusControl)
            property("transition", "background-color 0.2s")
        }
        onMouseEnter {
            (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "rgba(255, 255, 255, 0.15)"
        }
        onMouseLeave {
            (it.target as org.w3c.dom.HTMLElement).style.backgroundColor = "transparent"
        }
        onClick { e ->
            e.preventDefault()
            Router.navigateToPath(path)
        }
    }) {
        Icon(icon, size = 18.px, color = FlagentTheme.Background)
        Text(label)
    }
}
