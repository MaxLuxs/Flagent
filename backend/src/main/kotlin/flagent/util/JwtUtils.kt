package flagent.util

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.interfaces.DecodedJWT
import flagent.config.AppConfig
import java.security.KeyFactory
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.Date

/**
 * Utility for creating admin JWT tokens (used by POST /auth/login).
 * Same secret and claim names as AuthMiddleware so enterprise AdminAuth can verify.
 */
object JwtUtils {

    private const val ADMIN_CLAIM = "admin"
    private const val DEFAULT_TTL_SECONDS = 86400L // 24 hours

    /**
     * Create a JWT with sub=email and admin=true for admin login.
     * Uses FLAGENT_JWT_AUTH_SECRET and HS256 to match core JWT auth.
     */
    fun createAdminToken(
        email: String,
        secret: String = AppConfig.jwtAuthSecret,
        userClaim: String = AppConfig.jwtAuthUserClaim,
        ttlSeconds: Long = DEFAULT_TTL_SECONDS
    ): String {
        if (secret.isEmpty()) throw IllegalStateException("JWT secret is required to create admin token")
        val algorithm = Algorithm.HMAC256(secret)
        val expiresAt = Date(System.currentTimeMillis() + ttlSeconds * 1000)
        return JWT.create()
            .withSubject(email)
            .withClaim(userClaim, email)
            .withClaim(ADMIN_CLAIM, true)
            .withExpiresAt(expiresAt)
            .sign(algorithm)
    }

    /**
     * Algorithm matching FLAGENT_JWT_AUTH_SIGNING_METHOD / FLAGENT_JWT_AUTH_SECRET.
     */
    fun algorithm(
        secret: String = AppConfig.jwtAuthSecret,
        signingMethod: String = AppConfig.jwtAuthSigningMethod
    ): Algorithm {
        if (secret.isEmpty()) throw IllegalStateException("JWT secret is required")
        return when (signingMethod) {
            "HS256" -> Algorithm.HMAC256(secret)
            "HS512" -> Algorithm.HMAC512(secret)
            "RS256" -> {
                val publicKeyPEM = secret
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replace("-----BEGIN RSA PUBLIC KEY-----", "")
                    .replace("-----END RSA PUBLIC KEY-----", "")
                    .replace("\\s".toRegex(), "")
                    .replace("\n", "")
                    .replace("\r", "")
                    .replace(" ", "")
                val decoded = Base64.getDecoder().decode(publicKeyPEM)
                val keySpec = X509EncodedKeySpec(decoded)
                val keyFactory = KeyFactory.getInstance("RSA")
                val publicKey = keyFactory.generatePublic(keySpec) as RSAPublicKey
                Algorithm.RSA256(publicKey, null)
            }
            else -> throw IllegalArgumentException("Unsupported JWT signing method: $signingMethod")
        }
    }

    /**
     * Verify a JWT and return the decoded token, or null if secret is missing or verification fails.
     */
    fun verifyOrNull(token: String): DecodedJWT? {
        val secret = AppConfig.jwtAuthSecret
        if (secret.isEmpty() || token.isBlank()) return null
        return try {
            JWT.require(algorithm(secret, AppConfig.jwtAuthSigningMethod)).build().verify(token)
        } catch (_: Exception) {
            null
        }
    }
}
