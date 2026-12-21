package flagent.product.middleware

import flagent.product.InstanceScope
import flagent.product.config.EnterpriseConfig
import flagent.product.domain.repository.ITenantRepository
import flagent.product.domain.value.TenantContext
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
 * Always attaches the single self-hosted instance context.
 * Optional SSO JWT fills user/role. Missing credentials do not 401.
 */
class InstanceContextMiddleware(
    private val tenantRepository: ITenantRepository
) {
    fun configure(application: Application) {
        application.intercept(ApplicationCallPipeline.Plugins) {
            val bearer = call.request.headers[HttpHeaders.Authorization]
                ?.removePrefix("Bearer ")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            val ctx = if (bearer.isNullOrBlank()) {
                InstanceScope.context()
            } else {
                withContext(Dispatchers.IO) { resolve(bearer) }
            }
            call.attributes.put(TenantContextKey, ctx)
        }
    }

    private suspend fun resolve(bearer: String?): TenantContext {
        if (bearer.isNullOrBlank()) return InstanceScope.context()
        return try {
            val secret = EnterpriseConfig.ssoJwtSecret.let { if (it.length >= 32) it else it.padEnd(32, '0') }
            val key: SecretKey = Keys.hmacShaKeyFor(secret.toByteArray(Charsets.UTF_8))
            val payload = Jwts.parser().verifyWith(key).build().parseSignedClaims(bearer).payload
            val userId = payload.subject?.toLongOrNull()
            if (userId == null) return InstanceScope.context()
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
            InstanceScope.context()
        }
    }
}

fun ApplicationCall.tenantContext(): TenantContext {
    return attributes.getOrNull(TenantContextKey) ?: InstanceScope.context()
}

fun ApplicationCall.tenantContextOrNull(): TenantContext? =
    attributes.getOrNull(TenantContextKey) ?: InstanceScope.context()
