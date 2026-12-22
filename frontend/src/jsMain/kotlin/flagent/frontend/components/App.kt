package flagent.frontend.components

import androidx.compose.runtime.*
import flagent.frontend.components.auth.LoginForm
import flagent.frontend.components.common.EmptyState
import flagent.frontend.components.common.NotificationToast
import flagent.frontend.components.landing.BlogPage
import flagent.frontend.components.landing.LandingBackgroundShapes
import flagent.frontend.components.landing.MarketingLanding
import flagent.frontend.components.landing.PricingPage
import flagent.frontend.config.AppConfig
import flagent.frontend.navigation.Route
import flagent.frontend.navigation.Router
import flagent.frontend.state.BackendOnboardingState
import flagent.frontend.state.GlobalState
import flagent.frontend.state.LocalGlobalState
import flagent.frontend.state.LocalThemeMode
import flagent.frontend.state.ThemeMode
import flagent.frontend.state.ThemeState
import flagent.frontend.state.User
import flagent.frontend.theme.FlagentTheme
import flagent.frontend.util.AppLogger
import flagent.frontend.util.ErrorHandler
import flagent.frontend.viewmodel.AuthViewModel
import flagent.frontend.viewmodel.TenantViewModel
import flagent.frontend.api.ApiClient
import kotlinx.browser.localStorage
import kotlinx.browser.sessionStorage
import kotlinx.browser.window
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.*

private const val AUTH_TOKEN_KEY = "auth_token"
private const val AUTH_RETURN_URL_KEY = "auth_return_url"
private const val API_KEY_STORAGE_KEY = "api_key"

/**
 * Main App component
 */
@Composable
fun App() {
    val globalState = remember { GlobalState() }
    val authViewModel = remember { AuthViewModel() }
    val tenantViewModel = if (AppConfig.Features.enableMultiTenancy) remember { TenantViewModel() } else null

    // CRITICAL: Initialize router synchronously before reading route, otherwise auth redirect
    // runs with default Route.Home and overwrites URL (e.g. /experiments -> /dashboard)
    remember { Router.initialize(); Unit }

    val requiresAuth = AppConfig.requiresAuth
    val route = Router.currentRoute

    // Redirect enterprise-only routes when edition is open-source; allow /tenants and /login when backend needs tenant (401 tenant message)
    LaunchedEffect(route) {
        when (route) {
            is Route.FlagMetrics -> if (!AppConfig.Features.enableMetrics) Router.navigateTo(Route.Analytics)
            is Route.FlagRollout -> if (!AppConfig.Features.enableSmartRollout) Router.navigateTo(Route.Home)
            is Route.Tenants -> if (!AppConfig.Features.enableMultiTenancy && !BackendOnboardingState.allowTenantsAndLogin) Router.navigateTo(Route.Home)
            is Route.SignupVerify, is Route.SignupGoogleVerify -> if (!AppConfig.isSaaS) Router.navigateTo(Route.Home)
            else -> {}
        }
    }

    // Tenant-first onboarding: when logged in but no tenant (no api_key), redirect from "app" routes to /tenants?create=1
    val allowTenantsAndLogin = BackendOnboardingState.allowTenantsAndLogin
    LaunchedEffect(route, allowTenantsAndLogin) {
        val routeNeedsTenant = route is Route.Dashboard || route is Route.FlagsList || route is Route.Experiments ||
            route is Route.Segments || route is Route.Analytics || route is Route.CreateFlag || route is Route.FlagDetail || route is Route.DebugConsole ||
            route is Route.FlagHistory || route is Route.FlagMetrics || route is Route.FlagRollout || route is Route.FlagAnomalies ||
            route is Route.Alerts || route is Route.Crash || route is Route.ChangeRequests || route is Route.Environments || route is Route.Projects || route is Route.ProjectDetail || route is Route.ApplicationDetail
        if (!routeNeedsTenant) return@LaunchedEffect
        val token = localStorage.getItem(AUTH_TOKEN_KEY)?.takeIf { it.isNotBlank() }
        val apiKeyFromStorage = localStorage.getItem(API_KEY_STORAGE_KEY)?.takeIf { it.isNotBlank() }
        val apiKeyFromEnv = (js("window.ENV_API_KEY") as? String)?.takeIf { it.isNotBlank() }
        val hasNoApiKey = apiKeyFromStorage == null && apiKeyFromEnv == null
        val shouldRedirect = token != null && (AppConfig.Features.enableMultiTenancy || allowTenantsAndLogin) && hasNoApiKey
        if (shouldRedirect) Router.navigateTo(Route.Tenants)
    }

    // Redirect authenticated users from landing (/) to dashboard (only when NOT showMarketingLanding)
    val showMarketingLanding = AppConfig.showMarketingLanding
    LaunchedEffect(requiresAuth, route, showMarketingLanding) {
        if (route is Route.Home && requiresAuth && !showMarketingLanding) {
            val token = localStorage.getItem(AUTH_TOKEN_KEY)
            if (token != null) {
                Router.navigateTo(Route.Dashboard)
                return@LaunchedEffect
            }
        }
        if (!requiresAuth) return@LaunchedEffect
        if (route is Route.Login || route is Route.SignupVerify || route is Route.SignupGoogleVerify || route is Route.SsoCallback) return@LaunchedEffect
        // When showMarketingLanding: Home, Pricing, Blog are public - no redirect
        if (showMarketingLanding && (route is Route.Home || route is Route.Pricing || route is Route.Blog)) return@LaunchedEffect
        val token = localStorage.getItem(AUTH_TOKEN_KEY)
        if (token != null) return@LaunchedEffect
        val returnPath = when (val r = route) {
            is Route.Home -> Route.Home.PATH
            is Route.Pricing -> Route.Pricing.PATH
            is Route.Blog -> Route.Blog.PATH
            is Route.FlagsList -> Route.FlagsList.PATH
            is Route.Dashboard -> Route.Dashboard.PATH
            is Route.Experiments -> Route.Experiments.PATH
            is Route.Segments -> Route.Segments.PATH
            is Route.Analytics -> Route.Analytics.PATH
            is Route.CreateFlag -> Route.CreateFlag.PATH
            is Route.FlagDetail -> r.path()
            is Route.DebugConsole -> r.path()
            is Route.FlagHistory -> r.path()
            is Route.FlagMetrics -> r.path()
            is Route.FlagRollout -> r.path()
            is Route.FlagAnomalies -> r.path()
            is Route.Alerts -> Route.Alerts.PATH
            is Route.Crash -> Route.Crash.PATH
            is Route.Settings -> Route.Settings.PATH
            is Route.Profile -> Route.Profile.PATH
            is Route.Tenants -> Route.Tenants.PATH
            is Route.ChangeRequests -> Route.ChangeRequests.PATH
            is Route.Environments -> Route.Environments.PATH
            is Route.Projects -> Route.Projects.PATH
            is Route.ProjectDetail -> route.path()
            is Route.ApplicationDetail -> route.path()
            is Route.Login -> Route.Home.PATH
            is Route.SignupVerify -> Route.SignupVerify.PATH
            is Route.SignupGoogleVerify -> Route.SignupGoogleVerify.PATH
            is Route.SsoCallback -> Route.SsoCallback.PATH
        }
        sessionStorage.setItem(AUTH_RETURN_URL_KEY, returnPath)
        Router.navigateTo(Route.Login)
    }

    LaunchedEffect(Unit) {
        ThemeState.applyToDocument(ThemeState.current.value)
    }
    CompositionLocalProvider(
        LocalThemeMode provides ThemeState.current.value,
        LocalGlobalState provides globalState
    ) {
        when (route) {
            is Route.Login -> {
                LoginForm(
                    viewModel = authViewModel,
                    onSuccess = {
                        val returnUrl = sessionStorage.getItem(AUTH_RETURN_URL_KEY) ?: Route.Dashboard.PATH
                        sessionStorage.removeItem(AUTH_RETURN_URL_KEY)
                        Router.navigateToPath(returnUrl)
                    }
                )
            }
            is Route.SignupVerify -> {
                if (AppConfig.isSaaS) SignupVerifyPage(authViewModel = authViewModel)
            }
            is Route.SignupGoogleVerify -> {
                if (AppConfig.isSaaS) GoogleSignupVerifyPage(authViewModel = authViewModel)
            }
            is Route.SsoCallback -> {
                SsoCallbackPage(authViewModel = authViewModel)
            }
            is Route.Home -> if (showMarketingLanding) {
                MarketingLanding()
            } else {
                AppShell(globalState, authViewModel, tenantViewModel, route)
            }
            is Route.Pricing -> if (showMarketingLanding) {
                PricingPage()
            } else {
                LaunchedEffect(Unit) { Router.navigateTo(Route.Home) }
                AppShell(globalState, authViewModel, tenantViewModel, Route.Home)
            }
            is Route.Blog -> if (showMarketingLanding) {
                BlogPage()
            } else {
                LaunchedEffect(Unit) { Router.navigateTo(Route.Home) }
                AppShell(globalState, authViewModel, tenantViewModel, Route.Home)
            }
            else -> AppShell(globalState, authViewModel, tenantViewModel, route)
        }
    }
}

@Composable
private fun AppShell(
    globalState: GlobalState,
    authViewModel: AuthViewModel,
    tenantViewModel: TenantViewModel?,
    route: Route
) {
    val themeMode = LocalThemeMode.current
    Div(attrs = {
        style {
            property("font-family", "'DM Sans', -apple-system, BlinkMacSystemFont, 'Segoe UI', Helvetica, Arial, sans-serif")
            minHeight(100.vh)
            if (AppConfig.showMarketingLanding) {
                property("background", FlagentTheme.heroGradient(themeMode))
                if (themeMode == ThemeMode.Dark) {
                    property("background-size", "400% 400%")
                    property("animation", "morphGradient 20s ease infinite")
                }
            } else {
                backgroundColor(FlagentTheme.contentBg(themeMode))
            }
        }
    }) {
        if (AppConfig.showMarketingLanding) {
            LandingBackgroundShapes(themeMode)
        }
        NotificationToast(
            notifications = globalState.notifications,
            onDismiss = { id -> globalState.removeNotification(id) }
        )
        ShellLayout(authViewModel = authViewModel, tenantViewModel = tenantViewModel) { vm ->
            when (route) {
                is Route.FlagDetail, is Route.CreateFlag, is Route.DebugConsole, is Route.FlagHistory, is Route.FlagMetrics,
                is Route.FlagRollout, is Route.FlagAnomalies -> Breadcrumbs()
                else -> {}
            }
            when (val r = Router.currentRoute) {
                is Route.Home -> LandingPage()
                is Route.FlagsList -> FlagsList()
                is Route.Dashboard -> Dashboard(tenantViewModel = vm)
                is Route.Experiments -> flagent.frontend.components.experiments.ExperimentsPage()
                is Route.Segments -> flagent.frontend.components.segments.SegmentsPage()
                is Route.Analytics -> flagent.frontend.components.analytics.AnalyticsPage()
                is Route.FlagDetail -> FlagEditor(r.flagId)
                is Route.CreateFlag -> FlagEditor(null)
                is Route.DebugConsole -> DebugConsole(r.flagKey)
                is Route.FlagHistory -> FlagEditor(r.flagId)
                is Route.FlagMetrics -> FlagEditor(r.flagId)
                is Route.FlagRollout -> FlagEditor(r.flagId)
                is Route.FlagAnomalies -> FlagEditor(r.flagId)
                is Route.Alerts -> if (AppConfig.Features.enableAnomalyDetection) {
                    flagent.frontend.components.alerts.AlertsPage()
                } else {
                    EmptyState(
                        icon = "notifications",
                        title = "Alerts are off",
                        description = "Enable ENV_FEATURE_ANOMALY_DETECTION to use anomaly alerts."
                    )
                }
                is Route.Crash -> if (AppConfig.Features.enableCrashAnalytics) {
                    flagent.frontend.components.metrics.CrashDashboard()
                } else {
                    EmptyState(
                        icon = "report",
                        title = "Crash analytics is off",
                        description = "Enable ENV_FEATURE_CRASH_ANALYTICS to view crash reports."
                    )
                }
                is Route.Settings -> flagent.frontend.components.settings.SettingsPage()
                is Route.Profile -> ProfilePage(authViewModel)
                is Route.Tenants -> flagent.frontend.components.tenants.TenantsList(tenantViewModel = vm)
                is Route.ChangeRequests -> flagent.frontend.components.changerequests.ChangeRequestsPage()
                is Route.Environments -> flagent.frontend.components.environments.EnvironmentsPage()
                is Route.Projects, is Route.ProjectDetail, is Route.ApplicationDetail -> if (AppConfig.Features.enableProjects) {
                    flagent.frontend.components.projects.ProjectsPage()
                } else {
                    EmptyState(
                        icon = "folder",
                        title = "Projects are off",
                        description = "Enable ENV_FEATURE_PROJECTS to organize flags by product or team."
                    )
                }
                is Route.Login, is Route.SignupVerify, is Route.SignupGoogleVerify, is Route.SsoCallback, is Route.Pricing, is Route.Blog -> {}
            }
        }
    }
}

@Composable
private fun SignupVerifyPage(authViewModel: AuthViewModel) {
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val search = window.location.search
        val token = kotlin.runCatching {
            val params = org.w3c.dom.url.URLSearchParams(search)
            params.get("token") ?: ""
        }.getOrDefault("")

        if (token.isBlank()) {
            error = "Missing token"
            isLoading = false
            return@LaunchedEffect
        }

        try {
            val response = ApiClient.verifySignup(token)
            val user = User(
                id = response.user.id.toString(),
                email = response.user.email,
                name = null
            )
            authViewModel.setAuthenticated(response.sessionToken, user)
            Router.navigateTo(Route.Dashboard)
        } catch (e: Throwable) {
            val appError = ErrorHandler.handle(e)
            error = ErrorHandler.getUserMessage(appError)
        } finally {
            isLoading = false
        }
    }

    Div(attrs = {
        style {
            minHeight(100.vh)
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
            padding(24.px)
        }
    }) {
        H2 { Text("Completing signup...") }
        if (isLoading) {
            P { Text("Verifying your magic link, please wait.") }
        } else if (error != null) {
            P(attrs = {
                style {
                    color(FlagentTheme.Error)
                }
            }) {
                Text(error!!)
            }
            Button(attrs = {
                style {
                    marginTop(16.px)
                }
                onClick { Router.navigateTo(Route.Login) }
            }) {
                Text("Back to login")
            }
        } else {
            P { Text("Redirecting to your dashboard...") }
        }
    }
}

@Composable
private fun SsoCallbackPage(authViewModel: AuthViewModel) {
    var done by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (done) return@LaunchedEffect
        val search = window.location.search
        val params = org.w3c.dom.url.URLSearchParams(search)
        val ssoToken = params.get("sso_token")?.trim().orEmpty()
        val userId = params.get("user_id")?.trim().orEmpty()
        val email = params.get("email")?.trim().orEmpty()
        val tenantId = params.get("tenant_id")?.trim().orEmpty()
        val name = params.get("name")?.trim()

        if (ssoToken.isBlank() || userId.isBlank() || email.isBlank()) {
            error = "Missing sign-in data. Please try logging in again."
            return@LaunchedEffect
        }

        val user = User(id = userId, email = email, name = name.takeIf { !it.isNullOrBlank() })
        authViewModel.setAuthenticated(ssoToken, user)
        if (tenantId.isNotBlank()) {
            localStorage.setItem("current_tenant", tenantId)
        }
        window.history.replaceState(null, "", Route.SsoCallback.PATH)
        done = true
        Router.navigateTo(Route.Dashboard)
    }

    Div(attrs = {
        style {
            minHeight(100.vh)
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
            padding(24.px)
        }
    }) {
        if (error != null) {
            H2 { Text("Sign-in problem") }
            P(attrs = {
                style { color(FlagentTheme.Error) }
            }) { Text(error!!) }
            Button(attrs = {
                style { marginTop(16.px) }
                onClick { Router.navigateTo(Route.Login) }
            }) { Text("Back to login") }
        } else {
            H2 { Text("Completing sign-in...") }
            P { Text("Redirecting to your dashboard.") }
        }
    }
}

@Composable
private fun GoogleSignupVerifyPage(authViewModel: AuthViewModel) {
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val search = window.location.search
        val (code, state) = kotlin.runCatching {
            val params = org.w3c.dom.url.URLSearchParams(search)
            val codeVal = params.get("code") ?: ""
            val stateVal = params.get("state")
            codeVal to stateVal
        }.getOrDefault("" to null)

        if (code.isBlank()) {
            error = "Missing code"
            isLoading = false
            return@LaunchedEffect
        }

        try {
            val response = ApiClient.completeGoogleSignup(code, state)
            val user = User(
                id = response.user.id.toString(),
                email = response.user.email,
                name = null
            )
            authViewModel.setAuthenticated(response.sessionToken, user)
            Router.navigateTo(Route.Dashboard)
        } catch (e: Throwable) {
            val appError = ErrorHandler.handle(e)
            error = ErrorHandler.getUserMessage(appError)
        } finally {
            isLoading = false
        }
    }

    Div(attrs = {
        style {
            minHeight(100.vh)
            display(DisplayStyle.Flex)
            flexDirection(FlexDirection.Column)
            alignItems(AlignItems.Center)
            justifyContent(JustifyContent.Center)
            padding(24.px)
        }
    }) {
        H2 { Text("Completing Google sign-in...") }
        if (isLoading) {
            P { Text("Verifying your Google login, please wait.") }
        } else if (error != null) {
            P(attrs = {
                style {
                    color(FlagentTheme.Error)
                }
            }) {
                Text(error!!)
            }
            Button(attrs = {
                style {
                    marginTop(16.px)
                }
                onClick { Router.navigateTo(Route.Login) }
            }) {
                Text("Back to login")
            }
        } else {
            P { Text("Redirecting to your dashboard...") }
        }
    }
}

