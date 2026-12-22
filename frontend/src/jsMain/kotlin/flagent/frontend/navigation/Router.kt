package flagent.frontend.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.browser.window

/** Returns the active tab name for flag sub-routes, or "Config" for FlagDetail. */
internal fun Route.flagTabName(): String = when (this) {
    is Route.FlagDetail -> "Config"
    is Route.FlagHistory -> "History"
    is Route.FlagMetrics -> "Metrics"
    is Route.FlagRollout -> "Rollout"
    is Route.FlagAnomalies -> "Anomalies"
    else -> "Config"
}

/** Returns true if route is a flag detail route (FlagDetail or any flag sub-route). */
internal fun Route.isFlagDetailRoute(): Boolean = when (this) {
    is Route.FlagDetail, is Route.FlagHistory, is Route.FlagMetrics,
    is Route.FlagRollout, is Route.FlagAnomalies -> true
    else -> false
}

/**
 * Router for Compose for Web with URL-based navigation
 */
sealed class Route {
    object Home : Route() {
        const val PATH = "/"
    }

    object FlagsList : Route() {
        const val PATH = "/flags"
    }
    
    object Dashboard : Route() {
        const val PATH = "/dashboard"
    }

    object Experiments : Route() {
        const val PATH = "/experiments"
    }

    object Segments : Route() {
        const val PATH = "/segments"
    }

    object Analytics : Route() {
        const val PATH = "/analytics"
    }

    data class FlagDetail(val flagId: Int) : Route() {
        fun path() = "/flags/$flagId"
    }

    object CreateFlag : Route() {
        const val PATH = "/flags/new"
    }

    data class DebugConsole(val flagKey: String? = null) : Route() {
        fun path() = if (flagKey != null && flagKey.isNotBlank()) "/debug?flagKey=$flagKey" else "/debug"
    }

    data class FlagHistory(val flagId: Int) : Route() {
        fun path() = "/flags/$flagId/history"
    }
    
    data class FlagMetrics(val flagId: Int, val metricType: String? = null) : Route() {
        fun path(): String {
            val base = "/flags/$flagId/metrics"
            return if (metricType != null) "$base?metric=$metricType" else base
        }
    }
    
    data class FlagRollout(val flagId: Int) : Route() {
        fun path() = "/flags/$flagId/rollout"
    }
    
    data class FlagAnomalies(val flagId: Int) : Route() {
        fun path() = "/flags/$flagId/anomalies"
    }
    
    object Alerts : Route() {
        const val PATH = "/alerts"
    }

    object Crash : Route() {
        const val PATH = "/crash"
    }
    
    object Settings : Route() {
        const val PATH = "/settings"
    }
    
    object Tenants : Route() {
        const val PATH = "/tenants"
    }

    object ChangeRequests : Route() {
        const val PATH = "/change-requests"
    }

    object Environments : Route() {
        const val PATH = "/environments"
    }

    object Projects : Route() {
        const val PATH = "/projects"
    }

    data class ProjectDetail(val projectId: Long) : Route() {
        fun path() = "/projects/$projectId"
    }

    data class ApplicationDetail(val projectId: Long, val appId: Long) : Route() {
        fun path() = "/projects/$projectId/applications/$appId"
    }

    object Login : Route() {
        const val PATH = "/login"
    }

    object Profile : Route() {
        const val PATH = "/profile"
    }

    object SignupVerify : Route() {
        const val PATH = "/signup/verify"
    }

    object SignupGoogleVerify : Route() {
        const val PATH = "/signup/google/callback"
    }

    object SsoCallback : Route() {
        const val PATH = "/sso/callback"
    }

    object Pricing : Route() {
        const val PATH = "/pricing"
    }

    object Blog : Route() {
        const val PATH = "/blog"
    }
}

object Router {
    var currentRoute by mutableStateOf<Route>(Route.Home)
        private set

    private val history = mutableListOf<Route>()
    private var initialized = false

    fun initialize() {
        if (!initialized) {
            initialized = true
            // Initialize from URL
            parseRouteFromUrl()

            // Listen to browser navigation (back/forward)
            window.addEventListener("popstate", { parseRouteFromUrl() })
        }
    }

    fun navigateTo(route: Route, addToHistory: Boolean = true) {
        currentRoute = route

        if (addToHistory) {
            history.add(route)
            window.history.pushState(null, "", route.path())
        } else {
            window.history.replaceState(null, "", route.path())
        }
    }

    fun navigateBack() {
        if (history.size > 1) {
            history.removeLast()
            val previousRoute = history.lastOrNull() ?: Route.Home
            currentRoute = previousRoute
            window.history.back()
        } else {
            navigateTo(Route.Home)
        }
    }

    fun navigateToPath(path: String) {
        val route = parseRouteFromPath(path)
        navigateTo(route)
    }

    /** Navigate to /tenants with ?create=1 so TenantsList opens Create Tenant modal. */
    fun navigateToTenantsWithCreate() {
        currentRoute = Route.Tenants
        history.add(Route.Tenants)
        window.history.pushState(null, "", "${Route.Tenants.PATH}?create=1")
    }

    private fun parseRouteFromUrl() {
        val path = window.location.pathname
        val search = window.location.search
        val route = parseRouteFromPath(path, search)
        currentRoute = route
        if (route !in history) {
            history.add(route)
        }
    }

    private fun parseRouteFromPath(path: String, search: String = ""): Route {
        val p = path.trimEnd('/').ifEmpty { "/" }
        return when {
            p == Route.Home.PATH -> Route.Home
            p == Route.FlagsList.PATH -> Route.FlagsList
            p == Route.Dashboard.PATH -> Route.Dashboard
            p == Route.Experiments.PATH -> Route.Experiments
            p == Route.Segments.PATH -> Route.Segments
            p == Route.Analytics.PATH -> Route.Analytics
            p == Route.CreateFlag.PATH -> Route.CreateFlag
            p == Route.Alerts.PATH -> Route.Alerts
            p == Route.Crash.PATH -> Route.Crash
            p == Route.Settings.PATH -> Route.Settings
            p == Route.Tenants.PATH -> Route.Tenants
            p == Route.ChangeRequests.PATH -> Route.ChangeRequests
            p == Route.Environments.PATH -> Route.Environments
            p == Route.Projects.PATH -> Route.Projects
            p.startsWith("/projects/") && !p.contains("/applications/") -> {
                val id = p.removePrefix("/projects/").trimEnd('/').toLongOrNull()
                if (id != null) Route.ProjectDetail(id) else Route.Projects
            }
            p.contains("/projects/") && p.contains("/applications/") -> {
                val parts = p.removePrefix("/projects/").split("/")
                val projectId = parts.getOrNull(0)?.toLongOrNull()
                val appId = parts.getOrNull(2)?.toLongOrNull()
                if (projectId != null && appId != null) Route.ApplicationDetail(projectId, appId) else Route.Projects
            }
            p == Route.Login.PATH -> Route.Login
            p == Route.Profile.PATH -> Route.Profile
            p == Route.SignupVerify.PATH -> Route.SignupVerify
            p == Route.SignupGoogleVerify.PATH -> Route.SignupGoogleVerify
            p == Route.SsoCallback.PATH -> Route.SsoCallback
            p == Route.Pricing.PATH -> Route.Pricing
            p == Route.Blog.PATH -> Route.Blog

            p.startsWith("/flags/") && p.endsWith("/history") -> {
                val flagId = p.removePrefix("/flags/").removeSuffix("/history").toIntOrNull()
                if (flagId != null) Route.FlagHistory(flagId) else Route.FlagsList
            }
            
            p.startsWith("/flags/") && p.endsWith("/metrics") -> {
                val flagId = p.removePrefix("/flags/").removeSuffix("/metrics").toIntOrNull()
                if (flagId != null) {
                    val metricType = search.removePrefix("?").split("&")
                        .mapNotNull { param ->
                            val (k, v) = param.split("=", limit = 2).let { it[0] to it.getOrNull(1) }
                            if (k == "metric" && v != null) v else null
                        }.firstOrNull()
                    Route.FlagMetrics(flagId, metricType)
                } else Route.FlagsList
            }
            
            p.startsWith("/flags/") && p.endsWith("/rollout") -> {
                val flagId = p.removePrefix("/flags/").removeSuffix("/rollout").toIntOrNull()
                if (flagId != null) Route.FlagRollout(flagId) else Route.FlagsList
            }
            
            p.startsWith("/flags/") && p.endsWith("/anomalies") -> {
                val flagId = p.removePrefix("/flags/").removeSuffix("/anomalies").toIntOrNull()
                if (flagId != null) Route.FlagAnomalies(flagId) else Route.FlagsList
            }

            p.startsWith("/flags/") -> {
                val flagId = p.removePrefix("/flags/").toIntOrNull()
                if (flagId != null) Route.FlagDetail(flagId) else Route.FlagsList
            }

            p == "/debug" -> {
                val flagKey = search.removePrefix("?flagKey=").takeIf { it.isNotBlank() }
                Route.DebugConsole(flagKey)
            }

            else -> Route.Home
        }
    }

    fun Route.path(): String {
        return when (this) {
            is Route.Home -> Route.Home.PATH
            is Route.FlagsList -> Route.FlagsList.PATH
            is Route.Dashboard -> Route.Dashboard.PATH
            is Route.Experiments -> Route.Experiments.PATH
            is Route.Segments -> Route.Segments.PATH
            is Route.Analytics -> Route.Analytics.PATH
            is Route.CreateFlag -> Route.CreateFlag.PATH
            is Route.FlagDetail -> this.path()
            is Route.DebugConsole -> this.path()
            is Route.FlagHistory -> this.path()
            is Route.FlagMetrics -> this.path()
            is Route.FlagRollout -> this.path()
            is Route.FlagAnomalies -> this.path()
            is Route.Alerts -> Route.Alerts.PATH
            is Route.Crash -> Route.Crash.PATH
            is Route.Settings -> Route.Settings.PATH
            is Route.Tenants -> Route.Tenants.PATH
            is Route.ChangeRequests -> Route.ChangeRequests.PATH
            is Route.Environments -> Route.Environments.PATH
            is Route.Projects -> Route.Projects.PATH
            is Route.ProjectDetail -> this.path()
            is Route.ApplicationDetail -> this.path()
            is Route.Login -> Route.Login.PATH
            is Route.Profile -> Route.Profile.PATH
            is Route.SignupVerify -> Route.SignupVerify.PATH
            is Route.SignupGoogleVerify -> Route.SignupGoogleVerify.PATH
            is Route.SsoCallback -> Route.SsoCallback.PATH
            is Route.Pricing -> Route.Pricing.PATH
            is Route.Blog -> Route.Blog.PATH
        }
    }
}
