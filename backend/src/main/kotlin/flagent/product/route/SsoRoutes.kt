package flagent.product.route

import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.SsoProvider
import flagent.product.domain.entity.SsoProviderMetadata
import flagent.product.domain.entity.SsoProviderType
import flagent.product.domain.entity.TenantUser
import flagent.product.middleware.tenantContext
import flagent.product.service.SsoException
import flagent.product.service.SsoService
import flagent.product.service.dto.CreateSsoProviderRequest
import flagent.product.service.dto.ValidateTokenRequest
import flagent.product.service.dto.toDTO
import flagent.product.service.dto.toPublicDTO
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.origin
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.slf4j.LoggerFactory
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val logger = LoggerFactory.getLogger("SsoRoutes")

private val metadataJson = Json { ignoreUnknownKeys = true }

private suspend fun redirectToSsoCallback(call: ApplicationCall, sessionToken: String, user: TenantUser) {
    val o = call.request.origin
    val base = "${o.scheme}://${o.serverHost}:${o.serverPort}"
    val params = listOf(
        "sso_token" to URLEncoder.encode(sessionToken, StandardCharsets.UTF_8.name()),
        "user_id" to URLEncoder.encode(user.id.toString(), StandardCharsets.UTF_8.name()),
        "email" to URLEncoder.encode(user.email, StandardCharsets.UTF_8.name()),
        "tenant_id" to URLEncoder.encode(user.tenantId.toString(), StandardCharsets.UTF_8.name()),
        "name" to ""
    ).joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, StandardCharsets.UTF_8.name())}" }
    call.response.headers.append(HttpHeaders.Location, "$base/sso/callback?$params")
    call.respond(HttpStatusCode.Found)
}

private fun parseProviderMetadata(type: SsoProviderType, raw: String): SsoProviderMetadata {
    val obj = metadataJson.parseToJsonElement(raw).jsonObject
    return when (type) {
        SsoProviderType.OAUTH -> SsoProviderMetadata.OAuth(
            clientId = obj["clientId"]?.jsonPrimitive?.content ?: error("clientId required"),
            clientSecret = obj["clientSecret"]?.jsonPrimitive?.content ?: error("clientSecret required"),
            authorizationUrl = obj["authorizationUrl"]?.jsonPrimitive?.content ?: error("authorizationUrl required"),
            tokenUrl = obj["tokenUrl"]?.jsonPrimitive?.content ?: error("tokenUrl required"),
            userInfoUrl = obj["userInfoUrl"]?.jsonPrimitive?.content,
            scopes = obj["scopes"]?.jsonArray?.map { it.jsonPrimitive.content }
                ?: listOf("openid", "email", "profile")
        )
        SsoProviderType.OIDC -> SsoProviderMetadata.Oidc(
            issuer = obj["issuer"]?.jsonPrimitive?.content ?: error("issuer required"),
            clientId = obj["clientId"]?.jsonPrimitive?.content ?: error("clientId required"),
            clientSecret = obj["clientSecret"]?.jsonPrimitive?.content ?: error("clientSecret required"),
            discoveryUrl = obj["discoveryUrl"]?.jsonPrimitive?.content,
            scopes = obj["scopes"]?.jsonArray?.map { it.jsonPrimitive.content }
                ?: listOf("openid", "email", "profile")
        )
        else -> throw SsoException("Provider type $type is not enabled in the public build")
    }
}

/**
 * SSO routes for one self-hosted instance. SAML login/callback return 501.
 */
fun Route.ssoRoutes(ssoService: SsoService) {
    get("/sso/login/{providerId}") {
        try {
            val providerId = call.parameters["providerId"]?.toLongOrNull()
                ?: run {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid providerId"))
                    return@get
                }
            val provider = ssoService.getProvider(providerId)
                ?: run {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "SSO provider not found"))
                    return@get
                }

            when (provider.type) {
                SsoProviderType.OAUTH, SsoProviderType.OIDC -> {
                    val metadata = ssoService.oauthMetadata(provider)
                    val originInfo = call.request.origin
                    val callbackUrl =
                        "${originInfo.scheme}://${originInfo.serverHost}:${originInfo.serverPort}/sso/oauth/callback?providerId=$providerId"
                    val scope = metadata.scopes.joinToString(" ")
                    val encodedRedirect = URLEncoder.encode(callbackUrl, StandardCharsets.UTF_8.name())
                    val encodedScope = URLEncoder.encode(scope, StandardCharsets.UTF_8.name())
                    val encodedClientId = URLEncoder.encode(metadata.clientId, StandardCharsets.UTF_8.name())

                    val separator = if (metadata.authorizationUrl.contains("?")) "&" else "?"
                    val redirectTo = buildString {
                        append(metadata.authorizationUrl)
                        append(separator)
                        append("response_type=code")
                        append("&client_id=").append(encodedClientId)
                        append("&redirect_uri=").append(encodedRedirect)
                        append("&scope=").append(encodedScope)
                    }
                    call.response.headers.append(HttpHeaders.Location, redirectTo)
                    call.respond(HttpStatusCode.Found)
                }

                SsoProviderType.SAML -> {
                    call.respond(
                        HttpStatusCode.NotImplemented,
                        mapOf("error" to "SAML is not enabled in the public build")
                    )
                }

                else -> {
                    call.respond(
                        HttpStatusCode.NotImplemented,
                        mapOf("error" to "SSO login is not supported for provider type ${provider.type}")
                    )
                }
            }
        } catch (e: Exception) {
            logger.error("SSO login start failed", e)
            call.respond(
                HttpStatusCode.InternalServerError,
                mapOf("error" to (e.message ?: "SSO login failed"))
            )
        }
    }

    post("/sso/saml/callback") {
        call.respond(
            HttpStatusCode.NotImplemented,
            mapOf("error" to "SAML is not enabled in the public build")
        )
    }

    get("/sso/oauth/callback") {
        try {
            val providerId = call.request.queryParameters["providerId"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing providerId")); return@get }
            val code = call.request.queryParameters["code"]
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Missing code")); return@get }
            val o = call.request.origin
            val redirectUri = "${o.scheme}://${o.serverHost}:${o.serverPort}/sso/oauth/callback?providerId=$providerId"
            val ip = call.request.origin.remoteHost
            val userAgent = call.request.headers["User-Agent"]
            val result = ssoService.handleOAuthCallback(providerId, code, redirectUri = redirectUri, ipAddress = ip, userAgent = userAgent)
            when (result) {
                is flagent.product.service.SsoAuthResult.Success ->
                    redirectToSsoCallback(call, result.session.sessionToken, result.user)
                is flagent.product.service.SsoAuthResult.Failure ->
                    call.respond(HttpStatusCode.Unauthorized, mapOf("error" to result.reason))
            }
        } catch (e: SsoException) {
            call.respond(HttpStatusCode.Unauthorized, mapOf("error" to (e.message ?: "SSO failed")))
        } catch (e: Exception) {
            logger.error("OAuth callback failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "OAuth callback failed"))
        }
    }

    post("/sso/validate") {
        try {
            val body = call.receive<ValidateTokenRequest>()
            val session = ssoService.validateToken(body.sessionToken)
            if (session != null)
                call.respond(HttpStatusCode.OK, session.toDTO())
            else
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Invalid or expired token"))
        } catch (e: Exception) {
            logger.error("Validate token failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Validate failed"))
        }
    }

    post("/sso/logout") {
        try {
            val body = call.receive<ValidateTokenRequest>()
            ssoService.logout(body.sessionToken)
            call.respond(HttpStatusCode.NoContent)
        } catch (e: Exception) {
            logger.error("Logout failed", e)
            call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Logout failed"))
        }
    }

    suspend fun ApplicationCall.respondProviders(publicList: Boolean = false) {
        val tenantContext = tenantContext()
        val providers = ssoService.listProviders(tenantContext.tenantId)
        if (publicList) {
            respond(HttpStatusCode.OK, providers.map { it.toPublicDTO() })
        } else {
            respond(HttpStatusCode.OK, providers.map { it.toDTO() })
        }
    }

    suspend fun ApplicationCall.createProviderFromBody() {
        val tenantContext = tenantContext()
        val request = receive<CreateSsoProviderRequest>()
        val type = try {
            SsoProviderType.valueOf(request.type.uppercase())
        } catch (_: IllegalArgumentException) {
            respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid provider type"))
            return
        }
        if (type == SsoProviderType.SAML || type == SsoProviderType.MAGIC_LINK) {
            respond(
                HttpStatusCode.NotImplemented,
                mapOf("error" to "Provider type $type is not enabled in the public build")
            )
            return
        }
        val metadata = try {
            parseProviderMetadata(type, request.metadata)
        } catch (e: Exception) {
            respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Invalid metadata")))
            return
        }
        val created = ssoService.createProvider(
            SsoProvider(
                tenantId = tenantContext.tenantId,
                name = request.name,
                type = type,
                enabled = request.enabled ?: true,
                metadata = metadata
            )
        )
        respond(HttpStatusCode.Created, created.toDTO())
    }

    route("/tenants/me/sso/providers") {
        withManagementAuth {
            get {
                try {
                    call.respondProviders()
                } catch (e: Exception) {
                    logger.error("List SSO providers failed", e)
                    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "List providers failed"))
                }
            }
            post {
                try {
                    call.createProviderFromBody()
                } catch (e: SsoException) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Create failed")))
                } catch (e: Exception) {
                    logger.error("Create SSO provider failed", e)
                    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Create provider failed"))
                }
            }
        }
    }

    route("/sso/providers") {
        get {
            try {
                call.respondProviders(publicList = true)
            } catch (e: Exception) {
                logger.error("List SSO providers failed", e)
                call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "List providers failed"))
            }
        }
        withManagementAuth {
            post {
                try {
                    call.createProviderFromBody()
                } catch (e: SsoException) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Create failed")))
                } catch (e: Exception) {
                    logger.error("Create SSO provider failed", e)
                    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Create provider failed"))
                }
            }
        }
    }
}
