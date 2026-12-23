package flagent.frontend.components

import androidx.compose.runtime.*
import flagent.frontend.api.ApiClient
import flagent.frontend.components.tenants.TenantSwitcher
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent
import flagent.frontend.config.AppConfig
import flagent.frontend.i18n.LocalizedStrings
import flagent.frontend.navigation.Route
import flagent.frontend.navigation.Router
import flagent.frontend.navigation.isFlagDetailRoute
import flagent.frontend.components.Icon
import flagent.frontend.state.BackendOnboardingState
import flagent.frontend.state.LocalGlobalState
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.state.SidebarState
import flagent.frontend.state.ThemeMode
import flagent.frontend.state.ThemeState
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.viewmodel.AnomalyViewModel
import flagent.frontend.viewmodel.AuthViewModel
import flagent.frontend.viewmodel.TenantViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

/**
 * Shell layout: top navbar (logo, tenant, user) + left sidebar + main content.
 * Unleash-style layout with compact navigation.
 */
@Composable
fun ShellLayout(
    authViewModel: AuthViewModel? = null,
    tenantViewModel: TenantViewModel? = null,
    content: @Composable (TenantViewModel?) -> Unit
) {
    val themeMode = LocalThemeMode.current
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
                delay(30000)
            }
        }
    }

    val commandBarOpen = remember { mutableStateOf(false) }
    val isNarrow = remember { mutableStateOf(window.innerWidth <= 768) }
    val sidebarOpen = remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val onResize: (Event) -> Unit = {
            val narrow = window.innerWidth <= 768
            isNarrow.value = narrow
            if (!narrow) sidebarOpen.value = false
        }
        window.addEventListener("resize", onResize)
        onDispose { window.removeEventListener("resize", onResize) }
    }
    DisposableEffect(Unit) {
        val handler: (KeyboardEvent) -> Unit = { event ->
            if ((event.key == "k" || event.key == "K") && (event.metaKey || event.ctrlKey)) {
                event.preventDefault()
                commandBarOpen.value = true
            }
        }
        val wrappedHandler: (Event) -> Unit = { handler(it.unsafeCast<KeyboardEvent>()) }
        document.addEventListener("keydown", wrappedHandler)
        onDispose { document.removeEventListener("keydown", wrappedHandler) }
    }

    CommandBar(isOpen = commandBarOpen.value, onClose = { commandBarOpen.value = false })

    val useHeroBackground = AppConfig.showMarketingLanding

    Div(attrs = {
        style {
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            height(100.vh)
            property("max-height", "100vh")
            overflow("hidden")
            if (!useHeroBackground) {
                backgroundColor(FlagentTheme.contentBg(themeMode))
            }
        }
    }) {
        Div(attrs = {
            style {
                flexShrink(0)
            }
        }) {
            TopNavbar(
                authViewModel = authViewModel,
                tenantViewModel = tenantViewModel,
                anomalyViewModel = anomalyViewModel,
                onOpenCommandBar = { commandBarOpen.value = true },
                showNavToggle = isNarrow.value,
                onToggleSidebar = { sidebarOpen.value = !sidebarOpen.value }
            )
        }
        Div({
            style {
                display(DisplayStyle.Flex)
                flex(1)
                property("min-height", "0")
                property("min-width", "0")
                position(Position.Relative)
            }
        }) {
            if (isNarrow.value && sidebarOpen.value) {
                Div({
                    classes("app-sidebar-backdrop")
                    onClick { sidebarOpen.value = false }
                })
            }
            Sidebar(
                anomalyViewModel = anomalyViewModel,
                authViewModel = authViewModel,
                visible = !isNarrow.value || sidebarOpen.value,
                collapsed = !isNarrow.value && SidebarState.collapsed.value,
                onToggleCollapsed = { SidebarState.toggle() },
                onNavigate = { sidebarOpen.value = false }
            )
            Div(attrs = {
                style {
                    flex(1)
                    display(DisplayStyle.Flex)
                    flexDirection(FlexDirection.Column)
                    property("min-height", "0")
                    property("min-width", "0")
                    property("width", "100%")
                }
            }) {
                Div(attrs = {
                    classes("app-content-area")
                    style {
                        flex(1)
                        overflow("auto")
                        padding(12.px)
                        property("box-sizing", "border-box")
                        if (!useHeroBackground) {
                            backgroundColor(FlagentTheme.contentBg(themeMode))
                        }
                    }
                }) {
                    Div({
                        style {
                            property("width", "100%")
                            property("box-sizing", "border-box")
                        }
                    }) {
                        content(tenantViewModel)
                    }
                }
                ShellFooter()
            }
        }
    }
}

@Composable
private fun TopNavbar(
    authViewModel: AuthViewModel?,
    tenantViewModel: TenantViewModel?,
    anomalyViewModel: AnomalyViewModel?,
    onOpenCommandBar: () -> Unit = {},
    showNavToggle: Boolean = false,
    onToggleSidebar: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val themeMode = LocalThemeMode.current
    val version = remember { mutableStateOf("v0.7.0") }
    LaunchedEffect(Unit) {
        try {
            val info = ApiClient.getInfo()
            version.value = "v${info.version}"
        } catch (_: Exception) { /* fallback to default */ }
    }
    Div(attrs = {
        classes("app-navbar")
        style {
            property("background", "linear-gradient(135deg, rgba(14,165,233,0.25) 0%, rgba(15,23,42,0.85) 50%, rgba(15,23,42,0.9) 100%)")
            property("backdrop-filter", "blur(16px)")
            property("-webkit-backdrop-filter", "blur(16px)")
            property("border-bottom", "1px solid rgba(255,255,255,0.06)")
            property("box-shadow", "0 1px 0 rgba(255,255,255,0.04) inset")
            color(Color.white)
            padding(14.px, 20.px)
            property("font-family", "'DM Sans', -apple-system, BlinkMacSystemFont, sans-serif")
        }
    }) {
        Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                justifyContent(JustifyContent.SpaceBetween)
                alignItems(AlignItems.Center)
                property("width", "100%")
                gap(12.px)
            }
        }) {
            if (showNavToggle) {
                Button({
                    classes("app-nav-toggle")
                    onClick { onToggleSidebar() }
                    attr("aria-label", "Menu")
                    style {
                        padding(8.px, 10.px)
                        backgroundColor(Color.transparent)
                        color(Color.white)
                        border(0.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        cursor("pointer")
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                    }
                }) {
                    Icon("menu", size = 22.px, color = Color.white)
                }
            }
            A(href = Route.Home.PATH, attrs = {
                style {
                    textDecoration("none")
                    color(Color.white)
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(10.px)
                    property("transition", "opacity 0.2s ease")
                }
                onClick { e -> e.preventDefault(); Router.navigateTo(Route.Home) }
                onMouseEnter { (it.currentTarget as org.w3c.dom.HTMLElement).style.opacity = "0.9" }
                onMouseLeave { (it.currentTarget as org.w3c.dom.HTMLElement).style.opacity = "1" }
            }) {
                FlagentMark(40)
                Span(attrs = {
                    classes("app-nav-brand-text")
                    style { fontWeight("600"); fontSize(18.px) }
                }) { Text("Flagent") }
                Span(attrs = {
                    classes("app-nav-version")
                    style {
                        fontSize(11.px)
                        opacity(0.9)
                        padding(3.px, 8.px)
                        property("background", "rgba(255,255,255,0.12)")
                        borderRadius(FlagentTheme.RadiusPill)
                        fontWeight("500")
                    }
                }) { Text(version.value) }
            }
            Div(attrs = {
                classes("app-navbar-links")
                style {
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    gap(4.px)
                }
            }) {
                if (AppConfig.Features.enableMultiTenancy && tenantViewModel != null) {
                    TenantSwitcher(viewModel = tenantViewModel)
                }
                flagent.frontend.components.environments.EnvironmentSwitcher()
                Button({
                    onClick { onOpenCommandBar() }
                    style {
                        padding(8.px, 12.px)
                        backgroundColor(Color.transparent)
                        color(Color("rgba(255,255,255,0.85)"))
                        border(0.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        cursor("pointer")
                        fontSize(13.px)
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(6.px)
                        property("transition", "all 0.2s ease")
                    }
                    onMouseEnter {
                        val el = it.currentTarget as org.w3c.dom.HTMLElement
                        el.style.backgroundColor = "rgba(255,255,255,0.1)"
                        el.style.color = "white"
                    }
                    onMouseLeave {
                        val el = it.currentTarget as org.w3c.dom.HTMLElement
                        el.style.backgroundColor = "transparent"
                        el.style.color = "rgba(255,255,255,0.85)"
                    }
                }) {
                    Icon("search", size = 18.px)
                    Span(attrs = {
                        classes("app-nav-cmd-label")
                        style { opacity(0.9) }
                    }) { Text("⌘K") }
                }
                NavbarLink(AppConfig.docsUrl, "menu_book", flagent.frontend.i18n.LocalizedStrings.docs, external = true)
                A(href = AppConfig.blogUrl, attrs = {
                    classes("app-nav-secondary")
                    attr("target", "_blank")
                    attr("rel", "noopener noreferrer")
                    style {
                        textDecoration("none")
                        color(Color("rgba(255,255,255,0.85)"))
                        fontSize(13.px)
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        gap(6.px)
                        padding(8.px, 12.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        property("transition", "all 0.2s ease")
                    }
                    onMouseEnter {
                        val el = it.currentTarget as org.w3c.dom.HTMLElement
                        el.style.backgroundColor = "rgba(255,255,255,0.1)"
                        el.style.color = "white"
                    }
                    onMouseLeave {
                        val el = it.currentTarget as org.w3c.dom.HTMLElement
                        el.style.backgroundColor = "transparent"
                        el.style.color = "rgba(255,255,255,0.85)"
                    }
                }) { Text(flagent.frontend.i18n.LocalizedStrings.blog) }
                NavbarLink(AppConfig.githubUrl, "code", flagent.frontend.i18n.LocalizedStrings.github, external = true)
                Button({
                    onClick { ThemeState.toggle() }
                    style {
                        padding(8.px, 12.px)
                        backgroundColor(Color.transparent)
                        color(Color("rgba(255,255,255,0.9)"))
                        border(0.px)
                        borderRadius(FlagentTheme.RadiusControl)
                        cursor("pointer")
                        fontSize(18.px)
                        display(DisplayStyle.Flex)
                        alignItems(AlignItems.Center)
                        property("transition", "all 0.2s ease")
                    }
                    onMouseEnter { (it.currentTarget as org.w3c.dom.HTMLElement).style.backgroundColor = "rgba(255,255,255,0.1)" }
                    onMouseLeave { (it.currentTarget as org.w3c.dom.HTMLElement).style.backgroundColor = "transparent" }
                }) {
                    Icon(if (themeMode == ThemeMode.Dark) "light_mode" else "dark_mode", size = 20.px)
                }
                if ((AppConfig.requiresAuth || BackendOnboardingState.allowTenantsAndLogin) && authViewModel != null) {
                    if (authViewModel.isAuthenticated) {
                        Button({
                            classes("app-nav-user")
                            onClick { Router.navigateTo(Route.Profile) }
                            style {
                                color(Color("rgba(255,255,255,0.9)"))
                                fontSize(13.px)
                                padding(6.px, 10.px)
                                backgroundColor(Color.transparent)
                                border(0.px)
                                cursor("pointer")
                            }
                        }) {
                            Text(authViewModel.currentUser?.name ?: authViewModel.currentUser?.email ?: flagent.frontend.i18n.LocalizedStrings.userFallback)
                        }
                        Button({
                            classes("app-nav-logout")
                            onClick {
                                scope.launch {
                                    runCatching { flagent.frontend.api.ApiClient.ssoLogout() }
                                    authViewModel.logout()
                                    Router.navigateTo(Route.Login)
                                }
                            }
                            style {
                                padding(8.px, 16.px)
                                backgroundColor(Color.transparent)
                                color(Color.white)
                                border(1.px, LineStyle.Solid, Color("rgba(255,255,255,0.4)"))
                                borderRadius(FlagentTheme.RadiusControl)
                                cursor("pointer")
                                fontSize(13.px)
                                fontWeight("600")
                                property("flex-shrink", "0")
                                property("white-space", "nowrap")
                                property("transition", "all 0.2s ease")
                            }
                            onMouseEnter {
                                val el = it.currentTarget as org.w3c.dom.HTMLElement
                                el.style.backgroundColor = "rgba(255,255,255,0.1)"
                                el.style.borderColor = "rgba(255,255,255,0.6)"
                            }
                            onMouseLeave {
                                val el = it.currentTarget as org.w3c.dom.HTMLElement
                                el.style.backgroundColor = "transparent"
                                el.style.borderColor = "rgba(255,255,255,0.4)"
                            }
                        }) { Text(flagent.frontend.i18n.LocalizedStrings.logoutButton) }
                    } else {
                        A(href = Route.Login.PATH, attrs = {
                            style {
                                textDecoration("none")
                                color(Color.white)
                                fontSize(13.px)
                                display(DisplayStyle.Flex)
                                alignItems(AlignItems.Center)
                                gap(6.px)
                                padding(8.px, 12.px)
                                borderRadius(FlagentTheme.RadiusControl)
                                property("transition", "all 0.2s ease")
                            }
                            onClick { e -> e.preventDefault(); Router.navigateTo(Route.Login) }
                            onMouseEnter { (it.currentTarget as org.w3c.dom.HTMLElement).style.backgroundColor = "rgba(255,255,255,0.1)" }
                            onMouseLeave { (it.currentTarget as org.w3c.dom.HTMLElement).style.backgroundColor = "transparent" }
                        }) {
                            Icon("login", size = 18.px)
                            Text(flagent.frontend.i18n.LocalizedStrings.loginButton)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShellFooter() {
    val themeMode = LocalThemeMode.current
    val version = remember { mutableStateOf("v0.7.0") }
    LaunchedEffect(Unit) {
        try {
            val info = ApiClient.getInfo()
            version.value = "v${info.version}"
        } catch (_: Exception) { /* fallback */ }
    }
    val borderColor = if (themeMode == ThemeMode.Dark) "rgba(255,255,255,0.06)" else "rgba(0,0,0,0.08)"
    val textColor = if (themeMode == ThemeMode.Dark) FlagentTheme.WorkspaceTextMuted else FlagentTheme.TextLight
    val linkColor = if (themeMode == ThemeMode.Dark) "rgba(255,255,255,0.65)" else "rgba(0,0,0,0.6)"
    Div(attrs = {
        style {
            padding(12.px, 20.px)
            property("border-top", "1px solid $borderColor")
            display(DisplayStyle.Flex)
            justifyContent(JustifyContent.SpaceBetween)
            alignItems(AlignItems.Center)
            property("flex-wrap", "wrap")
            gap(12.px)
            fontSize(12.px)
            property("font-family", "'DM Sans', -apple-system, BlinkMacSystemFont, sans-serif")
        }
    }) {
        Span(attrs = { style { color(textColor) } }) { Text("Flagent ${version.value}") }
        Div(attrs = {
            style {
                display(DisplayStyle.Flex)
                alignItems(AlignItems.Center)
                gap(16.px)
            }
        }) {
            A(href = AppConfig.docsUrl, attrs = {
                attr("target", "_blank")
                attr("rel", "noopener noreferrer")
                style {
                    color(Color(linkColor))
                    textDecoration("none")
                    property("transition", "color 0.15s")
                }
                onMouseEnter { (it.currentTarget as org.w3c.dom.HTMLElement).style.color = FlagentTheme.Primary.toString() }
                onMouseLeave { (it.currentTarget as org.w3c.dom.HTMLElement).style.color = linkColor }
            }) { Text(flagent.frontend.i18n.LocalizedStrings.docs) }
            A(href = AppConfig.githubUrl, attrs = {
                attr("target", "_blank")
                attr("rel", "noopener noreferrer")
                style {
                    color(Color(linkColor))
                    textDecoration("none")
                    property("transition", "color 0.15s")
                }
                onMouseEnter { (it.currentTarget as org.w3c.dom.HTMLElement).style.color = FlagentTheme.Primary.toString() }
                onMouseLeave { (it.currentTarget as org.w3c.dom.HTMLElement).style.color = linkColor }
            }) { Text(flagent.frontend.i18n.LocalizedStrings.github) }
            Span(attrs = { style { color(textColor) } }) {
                Text("© ${js("new Date().getFullYear()") as Int} Flagent")
            }
        }
    }
}

@Composable
private fun NavbarLink(url: String, icon: String, label: String, external: Boolean = false) {
    A(href = url, attrs = {
        classes("app-nav-secondary")
        if (external) {
            attr("target", "_blank")
            attr("rel", "noopener noreferrer")
        }
        style {
            textDecoration("none")
            color(Color("rgba(255,255,255,0.85)"))
            fontSize(13.px)
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            gap(6.px)
            padding(8.px, 12.px)
            borderRadius(FlagentTheme.RadiusControl)
            property("transition", "all 0.2s ease")
        }
        onMouseEnter {
            val el = it.currentTarget as org.w3c.dom.HTMLElement
            el.style.backgroundColor = "rgba(255,255,255,0.1)"
            el.style.color = "white"
        }
        onMouseLeave {
            val el = it.currentTarget as org.w3c.dom.HTMLElement
            el.style.backgroundColor = "transparent"
            el.style.color = "rgba(255,255,255,0.85)"
        }
    }) {
        Icon(icon, size = 18.px)
        Text(label)
    }
}

@Composable
private fun Sidebar(
    anomalyViewModel: AnomalyViewModel?,
    authViewModel: AuthViewModel?,
    visible: Boolean,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onNavigate: () -> Unit
) {
    val route = Router.currentRoute
    val themeMode = LocalThemeMode.current
    Div(attrs = {
        classes("app-sidebar")
        if (visible) classes("app-sidebar-open")
        if (collapsed) classes("app-sidebar-collapsed")
        style {
            width(if (collapsed) 72.px else 220.px)
            flexShrink(0)
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            height(100.percent)
            property("min-height", "0")
            property("align-self", "stretch")
            property("overflow", "hidden")
            backgroundColor(FlagentTheme.sidebarBg(themeMode))
            property("border-right", "1px solid ${FlagentTheme.cardBorder(themeMode)}")
            padding(8.px, 0.px)
            property("backdrop-filter", "blur(8px)")
            property("transition", "width 0.18s ease")
            property("box-sizing", "border-box")
        }
    }) {
        val flagsActive = route is Route.FlagsList || route is Route.CreateFlag || route.isFlagDetailRoute()
        Div({
            style {
                flex(1)
                property("min-height", "0")
                property("overflow-y", "auto")
                property("overflow-x", "hidden")
            }
        }) {
        SidebarSectionLabel(themeMode, LocalizedStrings.sidebarCore, collapsed)
        SidebarLink(themeMode, LocalizedStrings.dashboardNav, "dashboard", Route.Dashboard.PATH, route is Route.Dashboard, collapsed, onNavigate)
        SidebarLink(themeMode, LocalizedStrings.flagsNav, "flag", Route.FlagsList.PATH, flagsActive, collapsed, onNavigate)
        SidebarLink(themeMode, LocalizedStrings.segments, "segment", Route.Segments.PATH, route is Route.Segments, collapsed, onNavigate)
        SidebarLink(themeMode, LocalizedStrings.debugConsole, "terminal", "/debug", route is Route.DebugConsole, collapsed, onNavigate)
        SidebarLink(themeMode, LocalizedStrings.changeRequestsNav, "rule", Route.ChangeRequests.PATH, route is Route.ChangeRequests, collapsed, onNavigate)
        SidebarLink(themeMode, LocalizedStrings.environmentsNav, "layers", Route.Environments.PATH, route is Route.Environments, collapsed, onNavigate)
        if (AppConfig.Features.enableProjects) {
            SidebarLink(themeMode, LocalizedStrings.projectsNav, "folder", Route.Projects.PATH, route is Route.Projects || route is Route.ProjectDetail || route is Route.ApplicationDetail, collapsed, onNavigate)
        }
        SidebarSectionLabel(themeMode, LocalizedStrings.sidebarObserve, collapsed)
        SidebarLink(themeMode, LocalizedStrings.experimentsNav, "science", Route.Experiments.PATH, route is Route.Experiments, collapsed, onNavigate)
        SidebarLink(themeMode, LocalizedStrings.analyticsNav, "analytics", Route.Analytics.PATH, route is Route.Analytics, collapsed, onNavigate)
        if (AppConfig.Features.enableCrashAnalytics) {
            SidebarLink(themeMode, LocalizedStrings.crashNav, "report", Route.Crash.PATH, route is Route.Crash, collapsed, onNavigate)
        }
        if (AppConfig.Features.enableAnomalyDetection && anomalyViewModel != null) {
            Div({ style { position(Position.Relative) } }) {
                SidebarLink(themeMode, LocalizedStrings.alertsNav, "notifications", Route.Alerts.PATH, route is Route.Alerts, collapsed, onNavigate)
                if (anomalyViewModel.alerts.isNotEmpty()) {
                    Span({
                        style {
                            position(Position.Absolute)
                            property("top", "8px")
                            property("right", if (collapsed) "8px" else "12px")
                            backgroundColor(FlagentTheme.Error)
                            color(Color.white)
                            fontSize(10.px)
                            fontWeight("bold")
                            padding(2.px, 5.px)
                            borderRadius(FlagentTheme.RadiusControl)
                            minWidth(16.px)
                            textAlign("center")
                        }
                    }) { Text(anomalyViewModel.alerts.size.toString()) }
                }
            }
        }
        }
        Div(attrs = {
            style {
                property("border-top", "1px solid ${FlagentTheme.cardBorder(themeMode)}")
                marginTop(8.px)
                paddingTop(8.px)
            }
        }) {
            SidebarLink(themeMode, LocalizedStrings.settingsNav, "settings", Route.Settings.PATH, route is Route.Settings, collapsed, onNavigate)
            SidebarLink(themeMode, LocalizedStrings.profileNav, "person", Route.Profile.PATH, route is Route.Profile, collapsed, onNavigate)
            if (AppConfig.Features.enableMultiTenancy) {
                SidebarLink(themeMode, LocalizedStrings.tenantsNav, "business", Route.Tenants.PATH, route is Route.Tenants, collapsed, onNavigate)
            }
            val userLabel = authViewModel?.currentUser?.email ?: authViewModel?.currentUser?.name
            if (!collapsed && !userLabel.isNullOrBlank()) {
                Span({
                    style {
                        display(DisplayStyle.Block)
                        paddingTop(4.px)
                        paddingLeft(16.px)
                        paddingRight(16.px)
                        paddingBottom(8.px)
                        fontSize(11.px)
                        color(FlagentTheme.textLight(themeMode))
                        property("overflow", "hidden")
                        property("text-overflow", "ellipsis")
                        property("white-space", "nowrap")
                    }
                }) { Text(userLabel) }
            }
            Button({
                classes("app-sidebar-collapse")
                attr("aria-label", if (collapsed) LocalizedStrings.sidebarExpand else LocalizedStrings.sidebarCollapse)
                attr("title", if (collapsed) LocalizedStrings.sidebarExpand else LocalizedStrings.sidebarCollapse)
                onClick { onToggleCollapsed() }
                style {
                    display(DisplayStyle.Flex)
                    alignItems(AlignItems.Center)
                    justifyContent(if (collapsed) JustifyContent.Center else JustifyContent.FlexStart)
                    gap(10.px)
                    width(100.percent)
                    padding(10.px, if (collapsed) 0.px else 16.px)
                    backgroundColor(Color.transparent)
                    color(FlagentTheme.textLight(themeMode))
                    border(0.px)
                    cursor("pointer")
                    fontSize(13.px)
                }
            }) {
                Icon(if (collapsed) "chevron_right" else "chevron_left", size = 20.px, color = FlagentTheme.textLight(themeMode))
                if (!collapsed) Text(LocalizedStrings.sidebarCollapse)
            }
        }
    }
}

@Composable
private fun SidebarSectionLabel(themeMode: ThemeMode, label: String, collapsed: Boolean) {
    if (collapsed) return
    Span({
        style {
            display(DisplayStyle.Block)
            padding(10.px, 16.px, 4.px)
            fontSize(11.px)
            fontWeight("600")
            property("letter-spacing", "0.04em")
            property("text-transform", "uppercase")
            color(FlagentTheme.textLight(themeMode))
            opacity(0.7)
        }
    }) { Text(label) }
}

@Composable
private fun SidebarLink(
    themeMode: ThemeMode,
    label: String,
    icon: String,
    path: String,
    isActive: Boolean,
    collapsed: Boolean,
    onNavigate: () -> Unit
) {
    A(href = path, attrs = {
        attr("title", label)
        attr("aria-label", label)
        style {
            display(DisplayStyle.Flex)
            alignItems(AlignItems.Center)
            justifyContent(if (collapsed) JustifyContent.Center else JustifyContent.FlexStart)
            gap(10.px)
            padding(10.px, if (collapsed) 0.px else 16.px)
            textDecoration("none")
            color(if (isActive) FlagentTheme.Primary else FlagentTheme.textLight(themeMode))
            fontWeight(if (isActive) "600" else "500")
            fontSize(14.px)
            property("border-left", if (isActive) "3px solid ${FlagentTheme.Primary}" else "3px solid transparent")
            property("background", if (isActive) "rgba(14, 165, 233, 0.15)" else "transparent")
            property("transition", "all 0.15s")
        }
        onMouseEnter {
            val el = it.currentTarget as org.w3c.dom.HTMLElement
            if (!isActive) el.style.backgroundColor = if (themeMode == ThemeMode.Dark) "rgba(255,255,255,0.06)" else "rgba(15,23,42,0.06)"
        }
        onMouseLeave {
            val el = it.currentTarget as org.w3c.dom.HTMLElement
            if (!isActive) el.style.backgroundColor = "transparent"
        }
        onClick { e ->
            e.preventDefault()
            Router.navigateToPath(path)
            onNavigate()
        }
    }) {
        Icon(icon, size = 20.px, color = if (isActive) FlagentTheme.Primary else FlagentTheme.textLight(themeMode))
        if (!collapsed) Text(label)
    }
}
