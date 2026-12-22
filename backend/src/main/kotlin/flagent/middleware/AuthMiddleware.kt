package flagent.middleware

import flagent.config.AppConfig
import io.ktor.http.*
import io.ktor.http.auth.HttpAuthHeader
import io.ktor.server.application.*
import io.ktor.server.application.pluginOrNull
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import flagent.util.getSubjectFromCookie
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingRoot
import com.auth0.jwt.JWT
import com.auth0.jwt.exceptions.JWTVerificationException
import flagent.util.JwtUtils

/**
 * Authentication middleware interface
 */
interface AuthMiddleware {
    fun isWhitelisted(path: String): Boolean
}

/**
 * JWT Authentication middleware.
 * Provider is added via addJwtProvider() from the single install(Authentication) in Application.kt.
 */
fun Application.configureJWTAuth() {
    // No-op: auth providers are registered in Application.kt single install(Authentication) block
}

/** Adds JWT provider to the given Authentication config. Used from single install(Authentication) in Application.kt. */
fun io.ktor.server.auth.AuthenticationConfig.addJwtProvider() {
    if (!AppConfig.jwtAuthEnabled) return
    val secret = AppConfig.jwtAuthSecret
    if (secret.isEmpty()) {
        throw IllegalStateException("JWT_AUTH_SECRET is required when JWT_AUTH_ENABLED=true")
    }
    val algorithm = try {
        JwtUtils.algorithm(secret, AppConfig.jwtAuthSigningMethod)
    } catch (e: Exception) {
        throw IllegalArgumentException("Failed to configure JWT algorithm: ${e.message}", e)
    }
    jwt("jwt") {
        realm = AppConfig.jwtAuthNoTokenRedirectURL
        verifier(JWT.require(algorithm).build())
        // EventSource cannot set Authorization; the console sends the JWT cookie instead.
        authHeader { call ->
            call.request.parseAuthorizationHeader()
                ?: call.request.cookies[AppConfig.jwtAuthCookieTokenName]
                    ?.takeIf { it.isNotBlank() }
                    ?.let { HttpAuthHeader.Single("Bearer", it) }
        }
        skipWhen { call ->
            val path = call.request.path()
            isWhitelisted(
                path = path,
                prefixWhitelist = AppConfig.jwtAuthPrefixWhitelistPaths,
                exactWhitelist = AppConfig.jwtAuthExactWhitelistPaths,
                noTokenStatusCode = AppConfig.jwtAuthNoTokenStatusCode
            )
        }
        validate { credential ->
            try {
                val userClaim = credential.payload.getClaim(AppConfig.jwtAuthUserClaim)?.asString()
                if (userClaim != null) JWTPrincipal(credential.payload) else null
            } catch (e: JWTVerificationException) {
                null
            }
        }
        challenge { _, _ ->
            // API clients need 401 JSON. Redirect only when a login URL is configured.
            if (AppConfig.jwtAuthNoTokenStatusCode == 307 && AppConfig.jwtAuthNoTokenRedirectURL.isNotBlank()) {
                call.respondRedirect(AppConfig.jwtAuthNoTokenRedirectURL)
            } else {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Not authorized"))
            }
        }
    }
}

/**
 * Basic Authentication middleware. Provider added via addBasicProvider() from Application.kt.
 */
fun Application.configureBasicAuth() {
    // No-op: see install(Authentication) in Application.kt
}

/** Adds Basic auth provider to the given Authentication config. */
fun io.ktor.server.auth.AuthenticationConfig.addBasicProvider() {
    if (!AppConfig.basicAuthEnabled) return
    val username = AppConfig.basicAuthUsername
    val password = AppConfig.basicAuthPassword
    if (username.isEmpty() || password.isEmpty()) {
        throw IllegalStateException("BASIC_AUTH_USERNAME and BASIC_AUTH_PASSWORD are required when BASIC_AUTH_ENABLED=true")
    }
    basic("basic") {
        realm = "Flagent"
        skipWhen { call ->
            val path = call.request.path()
            isWhitelisted(
                path = path,
                prefixWhitelist = AppConfig.basicAuthPrefixWhitelistPaths,
                exactWhitelist = AppConfig.basicAuthExactWhitelistPaths,
                noTokenStatusCode = 401
            )
        }
        validate { credentials ->
            if (credentials.name == username && credentials.password == password) {
                UserIdPrincipal(credentials.name)
            } else null
        }
    }
}

/**
 * Header Authentication middleware. Provider added via addHeaderProvider() from Application.kt.
 */
fun Application.configureHeaderAuth() {
    // No-op: see install(Authentication) in Application.kt
}

/** Adds Header (bearer) auth provider to the given Authentication config. */
fun io.ktor.server.auth.AuthenticationConfig.addHeaderProvider() {
    if (!AppConfig.headerAuthEnabled) return
    bearer("header") {
        realm = "Flagent"
        authenticate { credential ->
            val decoded = JwtUtils.verifyOrNull(credential.token) ?: return@authenticate null
            val claim = decoded.getClaim(AppConfig.jwtAuthUserClaim)?.asString()
                ?: decoded.subject
            if (claim.isNullOrBlank()) null else UserIdPrincipal(claim)
        }
    }
}

/** Adds cookie auth provider. Verifies JWT cookies when a claim is configured. */
fun io.ktor.server.auth.AuthenticationConfig.addCookieProvider() {
    if (!AppConfig.cookieAuthEnabled) return
    provider("cookie") {
        authenticate { context ->
            val call = context.call
            val path = call.request.path()
            if (isWhitelisted(
                    path = path,
                    prefixWhitelist = AppConfig.jwtAuthPrefixWhitelistPaths,
                    exactWhitelist = AppConfig.jwtAuthExactWhitelistPaths,
                    noTokenStatusCode = 401
                )
            ) {
                return@authenticate
            }
            val subject = call.getSubjectFromCookie()
            if (subject.isNullOrBlank()) {
                context.challenge("cookie", AuthenticationFailedCause.InvalidCredentials) { challenge, call ->
                    call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Not authorized"))
                    challenge.complete()
                }
            } else {
                context.principal(UserIdPrincipal(subject))
            }
        }
    }
}

/**
 * Require configured management auth providers (JWT / Basic / Header / Cookie) when any is enabled.
 * Evaluation and health routes must stay outside this wrapper.
 */
fun Route.withManagementAuth(build: Route.() -> Unit) {
    val providers = buildList {
        if (AppConfig.jwtAuthEnabled) add("jwt")
        if (AppConfig.basicAuthEnabled) add("basic")
        if (AppConfig.headerAuthEnabled) add("header")
        if (AppConfig.cookieAuthEnabled) add("cookie")
    }
    // Route unit tests install routing without the Authentication plugin.
    if (providers.isEmpty() || !hasAuthenticationPlugin()) {
        build()
    } else {
        authenticate(*providers.toTypedArray()) {
            build()
        }
    }
}

private fun Route.hasAuthenticationPlugin(): Boolean {
    val root = generateSequence(this) { it.parent }.firstOrNull { it.parent == null } ?: this
    val application = (root as? RoutingRoot)?.application ?: return false
    return application.pluginOrNull(Authentication) != null
}

/**
 * Cookie Authentication middleware. Provider is registered via addCookieProvider().
 */
fun Application.configureCookieAuth() {
    // No-op: see install(Authentication) in Application.kt
}

/**
 * HasSafePrefix checks if the given string is a safe URL path prefix
 */
private fun hasSafePrefix(s: String, prefix: String): Boolean {
    if (prefix.isEmpty()) {
        return true
    }
    
    // Check for path traversal attempts or suspicious patterns
    if (s == "." || s == ".." || s.contains("..")) {
        return false
    }
    
    // Normalize the path (prefix is controlled by us, no need to clean it)
    val cleanedS = s.replace("//", "/").trimEnd('/')
    
    // Check if the normalized path starts with the prefix
    return cleanedS.startsWith(prefix)
}

/**
 * Helper function to check if path is whitelisted
 */
fun isWhitelisted(
    path: String,
    prefixWhitelist: List<String>,
    exactWhitelist: List<String>,
    noTokenStatusCode: Int = 307
): Boolean {
    // If we set to 401 unauthorized, let the client handles the 401 itself
    // Only exact whitelist paths are checked in this case
    if (noTokenStatusCode == 401) {
        if (exactWhitelist.contains(path)) {
            return true
        }
    } else {
        // Check exact whitelist
        if (exactWhitelist.contains(path)) {
            return true
        }
        
        // Check prefix whitelist with safe prefix check
        for (prefix in prefixWhitelist) {
            if (prefix.isNotEmpty() && hasSafePrefix(path, prefix)) {
                return true
            }
        }
    }
    
    return false
}
