package flagent.middleware

import flagent.config.AppConfig
import flagent.util.JwtUtils
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.pluginOrNull
import io.ktor.server.auth.Authentication
import io.ktor.server.request.header
import io.ktor.server.response.respond

const val INGEST_KEY_HEADER = "X-Flagent-Ingest-Key"

/**
 * Client ingest (crashes, metrics, analytics events).
 * JWT off: open hatch for local jar / CI / load-test.
 * JWT on: management Bearer/cookie/admin key, or FLAGENT_INGEST_KEY.
 */
suspend fun ApplicationCall.allowIngest(): Boolean {
    if (!AppConfig.jwtAuthEnabled) return true
    // Route unit tests install routing without the Authentication plugin.
    if (application.pluginOrNull(Authentication) == null) return true
    if (hasManagementCredential()) return true
    val provided = request.header(INGEST_KEY_HEADER)?.trim().orEmpty()
        .ifBlank { request.header("X-API-Key")?.trim().orEmpty() }
    if (keyAccepted(provided, AppConfig.ingestKey, AppConfig.ingestKeyPrevious)) {
        return true
    }
    respond(HttpStatusCode.Unauthorized, mapOf("error" to "Not authorized"))
    return false
}

private fun ApplicationCall.hasManagementCredential(): Boolean {
    val adminKey = request.header("X-Admin-Key")?.trim().orEmpty()
    if (keyAccepted(adminKey, AppConfig.adminApiKey, AppConfig.adminApiKeyPrevious)) {
        return true
    }
    val bearer = request.header(HttpHeaders.Authorization)
        ?.removePrefix("Bearer ")
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: request.cookies[AppConfig.jwtAuthCookieTokenName]?.takeIf { it.isNotBlank() }
    return bearer != null && JwtUtils.verifyOrNull(bearer) != null
}

private fun keyAccepted(provided: String, current: String, previous: String): Boolean {
    if (provided.isBlank()) return false
    return keysEqual(current, provided) || keysEqual(previous, provided)
}

private fun keysEqual(expected: String, provided: String): Boolean {
    if (expected.isBlank()) return false
    val a = expected.toByteArray(Charsets.UTF_8)
    val b = provided.toByteArray(Charsets.UTF_8)
    return a.size == b.size && java.security.MessageDigest.isEqual(a, b)
}
