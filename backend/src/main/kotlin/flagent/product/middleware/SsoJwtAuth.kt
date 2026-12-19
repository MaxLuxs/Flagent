package flagent.product.middleware

import flagent.product.config.EnterpriseConfig
import io.ktor.server.auth.*
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.slf4j.LoggerFactory
import javax.crypto.SecretKey

private val logger = LoggerFactory.getLogger("SsoJwtAuth")

/**
 * Adds bearer auth "jwt-auth" for SSO session tokens to the shared Authentication plugin.
 * Called from EnterprisePlugin.configureAuthentication (core installs Authentication once).
 */
fun AuthenticationConfig.addSsoJwtBearer() {
    val secret = EnterpriseConfig.ssoJwtSecret.let { if (it.length >= 32) it else it.padEnd(32, '0') }
    val key: SecretKey = Keys.hmacShaKeyFor(secret.toByteArray(Charsets.UTF_8))
    bearer("jwt-auth") {
        authenticate { credential ->
            try {
                val body = Jwts.parser().verifyWith(key).build().parseSignedClaims(credential.token).payload
                val tenantIdObj = body["tenant_id"] ?: return@authenticate null
                val tenantId = when (tenantIdObj) { is Number -> tenantIdObj.toLong(); else -> return@authenticate null }
                UserPrincipal(tenantId)
            } catch (e: Exception) {
                logger.debug("jwt-auth validation failed: ${e.message}")
                null
            }
        }
    }
}
