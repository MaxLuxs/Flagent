package flagent.util

import flagent.config.AppConfig
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.header

/**
 * Get subject (user) from request.
 * Only one auth method is checked (JWT, header, or cookie).
 * Returns empty string if not found.
 */
fun ApplicationCall.getSubject(): String {
    // Try JWT auth user claim
    if (AppConfig.jwtAuthEnabled) {
        return getSubjectFromJWT() ?: ""
    }

    // Try header auth
    if (AppConfig.headerAuthEnabled) {
        return request.header(AppConfig.headerAuthUserField) ?: ""
    }

    // Try cookie auth
    if (AppConfig.cookieAuthEnabled) {
        return getSubjectFromCookie() ?: ""
    }

    return ""
}

/**
 * Extract subject from JWT token
 */
private fun ApplicationCall.getSubjectFromJWT(): String? {
    val principal = principal<JWTPrincipal>()
    if (principal == null) {
        return null // Token not found in context
    }

    // Principal is only set if token is valid
    val claim = principal.payload.getClaim(AppConfig.jwtAuthUserClaim)?.asString()
    return claim
}

/**
 * Extract subject from cookie. When a JWT claim is configured, unsigned or plain
 * cookie values are rejected.
 */
fun ApplicationCall.getSubjectFromCookie(): String? {
    val cookie = request.cookies[AppConfig.cookieAuthUserField] ?: return null

    if (AppConfig.cookieAuthUserFieldJWTClaim.isNotEmpty()) {
        val decodedJWT = JwtUtils.verifyOrNull(cookie) ?: return null
        return decodedJWT.getClaim(AppConfig.cookieAuthUserFieldJWTClaim)?.asString()
            ?.takeIf { it.isNotBlank() }
    }

    return cookie.takeIf { it.isNotBlank() }
}
