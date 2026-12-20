package flagent.product.service

import flagent.product.config.EnterpriseConfig
import flagent.product.domain.entity.*
import flagent.product.domain.repository.ISsoRepository
import flagent.product.domain.repository.ITenantRepository
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import io.ktor.client.*
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import org.slf4j.LoggerFactory
import java.security.Key
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.*
import javax.crypto.SecretKey

/**
 * SsoService - OAuth/OIDC authentication for one self-hosted instance.
 * SAML is not enabled in the public build: assertion parse is regex-based and
 * the signature check only looks for a Signature element.
 */
class SsoService(
    private val ssoRepository: ISsoRepository,
    private val tenantRepository: ITenantRepository,
    private val httpClient: HttpClient = HttpClient(CIO),
    private val jwtSigningKey: SecretKey = Keys.hmacShaKeyFor(
        (EnterpriseConfig.ssoJwtSecret.let { if (it.length >= 32) it else it.padEnd(32, '0') }).toByteArray()
    )
) {
    private val logger = LoggerFactory.getLogger(SsoService::class.java)

    companion object {
        private const val JWT_EXPIRATION_HOURS = 8L
        private const val REFRESH_TOKEN_EXPIRATION_DAYS = 30L
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_MINUTES = 15
    }

    suspend fun handleSamlResponse(
        providerId: Long,
        samlResponse: String,
        ipAddress: String? = null,
        userAgent: String? = null
    ): SsoAuthResult {
        throw SsoException("SAML is not enabled in the public build")
    }

    suspend fun oauthMetadata(provider: SsoProvider): SsoProviderMetadata.OAuth {
        return when (val metadata = provider.metadata) {
            is SsoProviderMetadata.OAuth -> metadata
            is SsoProviderMetadata.Oidc -> discoverOidc(metadata)
            else -> throw SsoException("Provider is not OAuth/OIDC: ${provider.type}")
        }
    }

    private suspend fun discoverOidc(metadata: SsoProviderMetadata.Oidc): SsoProviderMetadata.OAuth = withContext(Dispatchers.IO) {
        val discoveryUrl = metadata.discoveryUrl?.takeIf { it.isNotBlank() }
            ?: "${metadata.issuer.trimEnd('/')}/.well-known/openid-configuration"
        val response = httpClient.get(discoveryUrl)
        if (!response.status.isSuccess()) {
            throw SsoException("OIDC discovery failed: ${response.status}")
        }
        val json = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val authorizationUrl = json["authorization_endpoint"]?.jsonPrimitive?.content
            ?: throw SsoException("OIDC discovery missing authorization_endpoint")
        val tokenUrl = json["token_endpoint"]?.jsonPrimitive?.content
            ?: throw SsoException("OIDC discovery missing token_endpoint")
        val userInfoUrl = json["userinfo_endpoint"]?.jsonPrimitive?.content
        SsoProviderMetadata.OAuth(
            clientId = metadata.clientId,
            clientSecret = metadata.clientSecret,
            authorizationUrl = authorizationUrl,
            tokenUrl = tokenUrl,
            userInfoUrl = userInfoUrl,
            scopes = metadata.scopes
        )
    }

    suspend fun handleOAuthCallback(
        providerId: Long,
        code: String,
        redirectUri: String? = null,
        ipAddress: String? = null,
        userAgent: String? = null
    ): SsoAuthResult {
        val provider = ssoRepository.findProviderById(providerId) ?: throw SsoException("Provider not found: $providerId")
        if (!provider.enabled) throw SsoException("Provider is disabled: ${provider.name}")
        if (provider.type != SsoProviderType.OAUTH && provider.type != SsoProviderType.OIDC) {
            throw SsoException("Provider is not OAuth/OIDC: ${provider.type}")
        }
        val metadata = oauthMetadata(provider)
        try {
            val accessToken = exchangeOAuthCode(code, metadata, redirectUri)
            val userInfo = fetchOAuthUserInfo(accessToken, metadata)
            val userEmail = userInfo["email"]?.toString() ?: throw SsoException("Email not found in OAuth response")
            checkAccountLockout(provider.tenantId, userEmail)
            val user = provisionUser(
                provider.tenantId,
                userEmail,
                userInfo["given_name"]?.toString() ?: userInfo["first_name"]?.toString(),
                userInfo["family_name"]?.toString() ?: userInfo["last_name"]?.toString()
            )
            val session = createSession(provider.tenantId, user.id, providerId, ipAddress, userAgent)
            logAttempt(provider.tenantId, providerId, userEmail, true, null, ipAddress, userAgent)
            return SsoAuthResult.Success(session = session, user = user)
        } catch (e: Exception) {
            logAttempt(provider.tenantId, providerId, null, false, e.message, ipAddress, userAgent)
            throw SsoException("OAuth authentication failed: ${e.message}", e)
        }
    }

    private suspend fun exchangeOAuthCode(code: String, metadata: SsoProviderMetadata.OAuth, redirectUri: String? = null): String = withContext(Dispatchers.IO) {
        val formParams = mutableListOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "client_id" to metadata.clientId,
            "client_secret" to metadata.clientSecret
        )
        redirectUri?.takeIf { it.isNotBlank() }?.let { formParams.add("redirect_uri" to it) }
        val response = httpClient.post(metadata.tokenUrl) {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(formParams.formUrlEncode())
        }
        if (!response.status.isSuccess()) {
            val body = response.bodyAsText()
            logger.warn("OAuth token exchange failed: status=${response.status}, body=$body")
            throw SsoException("OAuth token exchange failed: ${response.status}")
        }
        val tokenJson = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        tokenJson["access_token"]?.jsonPrimitive?.content
            ?: throw SsoException("OAuth token response missing access_token")
    }

    private suspend fun fetchOAuthUserInfo(accessToken: String, metadata: SsoProviderMetadata.OAuth): Map<String, Any> = withContext(Dispatchers.IO) {
        val userInfoUrl = metadata.userInfoUrl ?: throw SsoException("UserInfo URL not configured")
        val response = httpClient.get(userInfoUrl) { header(HttpHeaders.Authorization, "Bearer $accessToken") }
        if (response.status != HttpStatusCode.OK) throw SsoException("UserInfo fetch failed: ${response.status}")
        val json = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        json.entries.associate { (key, value) ->
            key to (when (value) { is JsonPrimitive -> value.contentOrNull ?: value.toString(); else -> value.toString() })
        }
    }

    private suspend fun createSession(
        tenantId: Long,
        userId: Long,
        providerId: Long,
        ipAddress: String?,
        userAgent: String?
    ): SsoSession {
        val now = LocalDateTime.now()
        val expiresAt = now.plusHours(JWT_EXPIRATION_HOURS)
        val refreshExpiresAt = now.plusDays(REFRESH_TOKEN_EXPIRATION_DAYS)
        val jwtToken = generateJwtToken(tenantId, userId, expiresAt)
        val refreshToken = UUID.randomUUID().toString()
        return ssoRepository.createSession(
            SsoSession(
                tenantId = tenantId, userId = userId, providerId = providerId,
                sessionToken = jwtToken, refreshToken = refreshToken,
                expiresAt = expiresAt, refreshExpiresAt = refreshExpiresAt,
                ipAddress = ipAddress, userAgent = userAgent
            )
        )
    }

    private fun generateJwtToken(tenantId: Long, userId: Long, expiresAt: LocalDateTime): String {
        val expiryDate = Date.from(expiresAt.atZone(ZoneId.systemDefault()).toInstant())
        return Jwts.builder()
            .subject(userId.toString())
            .claim("tenant_id", tenantId)
            .issuedAt(Date())
            .expiration(expiryDate)
            .signWith(jwtSigningKey)
            .compact()
    }

    suspend fun validateToken(token: String): SsoSession? {
        return try {
            Jwts.parser().verifyWith(jwtSigningKey).build().parseSignedClaims(token).payload
            val session = ssoRepository.findSessionByToken(token) ?: return null
            if (session.isExpired()) return null
            ssoRepository.updateSession(session.copy(lastActivityAt = LocalDateTime.now()))
            session
        } catch (_: Exception) {
            null
        }
    }

    suspend fun logout(sessionToken: String) {
        ssoRepository.findSessionByToken(sessionToken)?.let {
            ssoRepository.deleteSession(it.id)
            logger.info("User logged out: userId=${it.userId}")
        }
    }

    suspend fun logoutAllDevices(userId: Long) {
        ssoRepository.deleteUserSessions(userId)
    }

    private suspend fun provisionUser(tenantId: Long, email: String, firstName: String?, lastName: String?): TenantUser {
        tenantRepository.findUser(tenantId, email)?.let { return it }
        return tenantRepository.addUser(TenantUser(tenantId = tenantId, email = email, role = TenantRole.MEMBER))
    }

    private suspend fun checkAccountLockout(tenantId: Long, userEmail: String) {
        val failedAttempts = ssoRepository.getFailedAttempts(tenantId, userEmail, LOCKOUT_MINUTES)
        if (failedAttempts.size >= MAX_FAILED_ATTEMPTS)
            throw SsoException("Account locked due to too many failed login attempts. Try again in $LOCKOUT_MINUTES minutes.")
    }

    private suspend fun logAttempt(
        tenantId: Long,
        providerId: Long,
        userEmail: String?,
        success: Boolean,
        failureReason: String?,
        ipAddress: String?,
        userAgent: String?
    ) {
        ssoRepository.logLoginAttempt(
            SsoLoginAttempt(
                tenantId = tenantId, providerId = providerId, userEmail = userEmail,
                success = success, failureReason = failureReason, ipAddress = ipAddress, userAgent = userAgent
            )
        )
    }

    suspend fun createProvider(provider: SsoProvider): SsoProvider {
        if (provider.type == SsoProviderType.SAML || provider.type == SsoProviderType.MAGIC_LINK) {
            throw SsoException("Provider type ${provider.type} is not enabled in the public build")
        }
        return ssoRepository.createProvider(provider)
    }
    suspend fun listProviders(tenantId: Long): List<SsoProvider> = ssoRepository.listProviders(tenantId, includeDisabled = true)
    suspend fun getProvider(providerId: Long): SsoProvider? = ssoRepository.findProviderById(providerId)
    suspend fun updateProvider(provider: SsoProvider): SsoProvider = ssoRepository.updateProvider(provider)
    suspend fun deleteProvider(providerId: Long) = ssoRepository.deleteProvider(providerId)
}

data class SamlAssertion(val xml: String, val attributes: Map<String, String>)

sealed class SsoAuthResult {
    data class Success(val session: SsoSession, val user: TenantUser) : SsoAuthResult()
    data class Failure(val reason: String) : SsoAuthResult()
}

class SsoException(message: String, cause: Throwable? = null) : Exception(message, cause)
