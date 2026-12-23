package flagent.middleware

import flagent.config.AppConfig
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.request.path

/**
 * MCP, Prometheus, and pprof require the same credential as management routes when JWT is on.
 */
fun Application.configureOpsAuth() {
    intercept(ApplicationCallPipeline.Plugins) {
        val path = call.request.path()
        if (!requiresOpsAuth(path)) return@intercept
        if (!call.allowDocs()) finish()
    }
}

internal fun requiresOpsAuth(path: String): Boolean {
    val mcp = AppConfig.mcpPath.trimEnd('/')
    if (path == mcp || path.startsWith("$mcp/")) return true
    if (AppConfig.prometheusEnabled) {
        val metrics = AppConfig.prometheusPath.trimEnd('/')
        if (path == metrics || path.startsWith("$metrics/")) return true
    }
    return path == "/debug/pprof" || path.startsWith("/debug/pprof/")
}
