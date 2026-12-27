package flagent.product.middleware

import flagent.api.RequestRoleElement
import flagent.config.AppConfig
import flagent.product.InstanceScope
import flagent.product.config.EnterpriseConfig
import flagent.product.domain.entity.TenantRole
import flagent.product.domain.repository.ITenantRepository
import flagent.product.domain.value.TenantContext
import flagent.util.JwtUtils
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import io.ktor.http.HttpHeaders
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.util.AttributeKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import javax.crypto.SecretKey

val TenantContextKey = AttributeKey<TenantContext>("TenantContext")

private val logger = LoggerFactory.getLogger("InstanceContextMiddleware")

/**
 * Attaches the self-hosted instance context.
 * Admin login JWT (FLAGENT_JWT_AUTH_SECRET), SSO JWT, and X-Admin-Key fill user/role.
 * Missing credentials leave role=null; RBAC denies that when JWT management auth is on.
 */
class InstanceContextMiddleware(
    private val tenantRepository: ITenantRepository
) {
    fun configure(application: Application) {
        application.intercept(ApplicationCallPipeline.Plugins) {
            val adminKey = call.request.headers["X-Admin-Key"]?.trim()?.takeIf { it.isNotBlank() }
            val bearer = call.request.headers[HttpHeaders.Authorization]
                ?.removePrefix("Bearer ")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: if (call.request.headers[HttpHeaders.Cookie] != null) {
                    call.request.cookies[AppConfig.jwtAuthCookieTokenName]?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            val ctx = when {
                isAdminApiKey(adminKey) -> InstanceScope.context(
                    userEmail = "admin-api-key",
                    role = TenantRole.OWNER
                )
                bearer.isNullOrBlank() -> InstanceScope.context()
                else -> withContext(Dispatchers.IO) { resolve(bearer) }
            }
            call.attributes.put(TenantContextKey, ctx)
            withContext(RequestRoleElement(ctx.role?.name)) {
                proceed()
            }
        }
    }

    private fun isAdminApiKey(header: String?): Boolean {
        if (header.isNullOrBlank()) return false
        return header == AppConfig.adminApiKey && AppConfig.adminApiKey.isNotBlank() ||
            header == AppConfig.adminApiKeyPrevious && AppConfig.adminApiKeyPrevious.isNotBlank()
    }

    private suspend fun resolve(bearer: String): TenantContext {
        resolveAdminJwt(bearer)?.let { return it }
        resolveSsoJwt(bearer)?.let { return it }
        return InstanceScope.context()
    }

    private suspend fun resolveAdminJwt(bearer: String): TenantContext? {
        val decoded = JwtUtils.verifyOrNull(bearer) ?: return null
        val admin = decoded.getClaim("admin")?.asBoolean() == true
        if (!admin) return null
        val email = decoded.subject?.takeIf { it.isNotBlank() }
            ?: decoded.getClaim(AppConfig.jwtAuthUserClaim)?.asString()?.takeIf { it.isNotBlank() }
        if (email == null) {
            return InstanceScope.context(role = TenantRole.OWNER)
        }
        val user = tenantRepository.findUser(InstanceScope.tenantId, email)
        return if (user == null) {
            InstanceScope.context(userEmail = email, role = TenantRole.OWNER)
        } else {
            InstanceScope.context(
                userId = user.id,
                userEmail = user.email,
                role = user.role,
                customRoleId = user.customRoleId
            )
        }
    }

    private suspend fun resolveSsoJwt(bearer: String): TenantContext? {
        return try {
            val secret = EnterpriseConfig.ssoJwtSecret.let { if (it.length >= 32) it else it.padEnd(32, '0') }
            val key: SecretKey = Keys.hmacShaKeyFor(secret.toByteArray(Charsets.UTF_8))
            val payload = Jwts.parser().verifyWith(key).build().parseSignedClaims(bearer).payload
            val userId = payload.subject?.toLongOrNull() ?: return null
            val user = tenantRepository.findUserById(InstanceScope.tenantId, userId)
            if (user == null) {
                InstanceScope.context(userId = userId)
            } else {
                InstanceScope.context(
                    userId = user.id,
                    userEmail = user.email,
                    role = user.role,
                    customRoleId = user.customRoleId
                )
            }
        } catch (e: Exception) {
            logger.debug("SSO token ignored for instance context: ${e.message}")
            null
        }
    }
}

fun ApplicationCall.tenantContext(): TenantContext {
    return attributes.getOrNull(TenantContextKey) ?: InstanceScope.context()
}

fun ApplicationCall.tenantContextOrNull(): TenantContext? =
    attributes.getOrNull(TenantContextKey) ?: InstanceScope.context()
