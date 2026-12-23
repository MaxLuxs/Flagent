package flagent.middleware

import flagent.api.constants.ApiConstants
import flagent.config.AppConfig
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.plugins.origin
import io.ktor.server.request.path
import io.ktor.server.response.respond

/**
 * Optional admin IP allowlist. Evaluation, health, and client ingest stay reachable.
 */
fun Application.configureAdminIpAllowlist() {
    if (AppConfig.adminIpAllowlist.isEmpty()) return
    intercept(ApplicationCallPipeline.Plugins) {
        val path = call.request.path()
        if (isPublicWhenAllowlisted(path)) return@intercept
        val remote = call.request.origin.remoteHost
        if (AppConfig.adminIpAllowlist.any { ipAllowed(remote, it) }) return@intercept
        call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Admin API is not allowed from this address"))
        finish()
    }
}

internal fun isPublicWhenAllowlisted(path: String): Boolean {
    val base = ApiConstants.API_BASE_PATH
    if (path == "$base/evaluation" || path.startsWith("$base/evaluation/")) return true
    if (path == "$base/health" || path == "$base/live" || path == "$base/ready") return true
    if (path == "$base/crashes" || path.startsWith("$base/crashes/")) return true
    if (path == "$base/metrics" || path == "$base/metrics/single") return true
    if (path == "$base/analytics/events" || path.startsWith("$base/analytics/events")) return true
    if (path == "$base/integrations/github/webhook") return true
    if (path == "/static" || path.startsWith("/static/")) return true
    if (path.isEmpty() || path == "/" || path.startsWith("/assets") || path.endsWith(".js") || path.endsWith(".css")) return true
    return false
}

internal fun ipAllowed(remote: String, rule: String): Boolean {
    val host = remote.substringBefore('%').removePrefix("::ffff:")
    if (!rule.contains('/')) return host == rule
    val parts = rule.split('/')
    if (parts.size != 2) return false
    val prefix = parts[1].toIntOrNull() ?: return false
    val remoteBits = ipv4ToInt(host) ?: return false
    val networkBits = ipv4ToInt(parts[0]) ?: return false
    if (prefix !in 0..32) return false
    val mask = if (prefix == 0) 0 else (-1 shl (32 - prefix))
    return (remoteBits and mask) == (networkBits and mask)
}

private fun ipv4ToInt(value: String): Int? {
    val octets = value.split('.')
    if (octets.size != 4) return null
    var result = 0
    for (octet in octets) {
        val n = octet.toIntOrNull() ?: return null
        if (n !in 0..255) return null
        result = (result shl 8) or n
    }
    return result
}
