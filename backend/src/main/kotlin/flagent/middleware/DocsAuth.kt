package flagent.middleware

import flagent.config.AppConfig
import flagent.util.JwtUtils
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.application.pluginOrNull
import io.ktor.server.auth.Authentication
import io.ktor.server.request.header
import io.ktor.server.request.path
import io.ktor.server.response.respond

/**
 * /docs and /openapi stay public when JWT is off.
 * JWT on: management Bearer, access_token cookie, or X-Admin-Key.
 */
fun Application.configureDocsAuth() {
    intercept(ApplicationCallPipeline.Plugins) {
        if (!requiresDocsAuth(call.request.path())) return@intercept
        if (!call.allowDocs()) finish()
    }
}

internal fun requiresDocsAuth(path: String): Boolean {
    return path == "/docs" || path.startsWith("/docs/") ||
        path == "/openapi" || path.startsWith("/openapi/")
}

suspend fun ApplicationCall.allowDocs(): Boolean {
    if (!AppConfig.jwtAuthEnabled) return true
    if (application.pluginOrNull(Authentication) == null) return true
    if (hasDocsCredential()) return true
    respond(HttpStatusCode.Unauthorized, mapOf("error" to "Not authorized"))
    return false
}

private fun ApplicationCall.hasDocsCredential(): Boolean {
    val adminKey = request.header("X-Admin-Key")?.trim().orEmpty()
    if (adminKey.isNotBlank() && (keysEqual(AppConfig.adminApiKey, adminKey) || keysEqual(AppConfig.adminApiKeyPrevious, adminKey))) {
        return true
    }
    val bearer = request.header(HttpHeaders.Authorization)
        ?.removePrefix("Bearer ")
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: request.cookies[AppConfig.jwtAuthCookieTokenName]?.takeIf { it.isNotBlank() }
    return bearer != null && JwtUtils.verifyOrNull(bearer) != null
}

private fun keysEqual(expected: String, provided: String): Boolean {
    if (expected.isBlank()) return false
    val a = expected.toByteArray(Charsets.UTF_8)
    val b = provided.toByteArray(Charsets.UTF_8)
    return a.size == b.size && java.security.MessageDigest.isEqual(a, b)
}
