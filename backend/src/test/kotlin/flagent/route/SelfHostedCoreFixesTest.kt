package flagent.route

import flagent.application.module
import flagent.config.AppConfig
import flagent.middleware.addBasicProvider
import flagent.middleware.addHeaderProvider
import flagent.middleware.addJwtProvider
import flagent.repository.Database
import flagent.repository.impl.FlagRepository
import flagent.service.EvaluationService
import flagent.service.FlagService
import flagent.test.bodyJsonObject
import flagent.test.createAuthenticatedClient
import flagent.test.intOrNull
import flagent.test.requireSuccess
import flagent.test.stringOrNull
import flagent.util.JwtUtils
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SelfHostedCoreFixesTest {

    @Test
    fun `disabled flag evaluates as not enabled and enable refreshes cache immediately`() = testApplication {
        application { module() }
        val client = createAuthenticatedClient()

        val created = client.post("/api/v1/flags") {
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("description", "kill-switch")
                    put("key", "kill_switch_${System.currentTimeMillis()}")
                    put("template", "simple_boolean_flag")
                }.toString()
            )
        }.requireSuccess().bodyJsonObject()
        val flagId = created.intOrNull("id") ?: error("Missing id")

        val disabledEval = client.post("/api/v1/evaluation") {
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("flagID", flagId)
                    put("entityID", "u1")
                    put("enableDebug", true)
                }.toString()
            )
        }
        assertEquals(HttpStatusCode.OK, disabledEval.status)
        val disabledBody = disabledEval.bodyJsonObject()
        val disabledMessage = disabledBody["evalDebugLog"]?.toString().orEmpty()
        assertTrue(
            disabledMessage.contains("not enabled"),
            "Disabled flag should evaluate as not enabled, got: $disabledBody"
        )
        assertTrue(
            !disabledMessage.contains("not found"),
            "Disabled flag must not be reported as not found, got: $disabledBody"
        )

        val enable = client.put("/api/v1/flags/$flagId/enabled") {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("enabled", true) }.toString())
        }
        assertEquals(HttpStatusCode.OK, enable.status)

        val enabledEval = client.post("/api/v1/evaluation") {
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("flagID", flagId)
                    put("entityID", "u1")
                    put("enableDebug", true)
                }.toString()
            )
        }
        assertEquals(HttpStatusCode.OK, enabledEval.status)
        val enabledBody = enabledEval.bodyJsonObject()
        assertEquals("on", enabledBody.stringOrNull("variantKey"), "Immediate evaluation after enable failed: $enabledBody")
    }

    @Test
    fun `unknown api path returns json 404`() = testApplication {
        application { module() }
        val response = client.get("/api/v1/does-not-exist")
        val body = response.bodyAsText()
        assertEquals(HttpStatusCode.NotFound, response.status)
        assertTrue(body.contains("Not found") || body.contains("error"), "Expected JSON 404, got: $body")
        assertTrue(!body.contains("<html", ignoreCase = true), "Unknown API path returned HTML: $body")
    }

    @Test
    fun `management api rejects missing token when jwt is enabled`() = testApplication {
        Database.close()
        Database.init()
        mockkObject(AppConfig)
        try {
            every { AppConfig.jwtAuthEnabled } returns true
            every { AppConfig.jwtAuthSecret } returns "test-secret-at-least-32-characters!!"
            every { AppConfig.jwtAuthSigningMethod } returns "HS256"
            every { AppConfig.jwtAuthUserClaim } returns "sub"
            every { AppConfig.jwtAuthNoTokenRedirectURL } returns ""
            every { AppConfig.jwtAuthNoTokenStatusCode } returns 307
            every { AppConfig.jwtAuthPrefixWhitelistPaths } returns listOf(
                "/api/v1/health",
                "/api/v1/evaluation"
            )
            every { AppConfig.jwtAuthExactWhitelistPaths } returns listOf("", "/")
            every { AppConfig.basicAuthEnabled } returns false
            every { AppConfig.headerAuthEnabled } returns false
            every { AppConfig.cookieAuthEnabled } returns false

            val flagService = FlagService(FlagRepository())
            val evaluationService = mockk<EvaluationService>(relaxed = true)

            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                install(Authentication) {
                    addJwtProvider()
                    addBasicProvider()
                    addHeaderProvider()
                }
                routing {
                    configureHealthRoutes()
                    configureEvaluationRoutes(evaluationService)
                    configureFlagRoutes(flagService)
                }
            }

            val missing = client.get("/api/v1/flags")
            assertEquals(HttpStatusCode.Unauthorized, missing.status)

            val health = client.get("/api/v1/health")
            assertEquals(HttpStatusCode.OK, health.status)

            val evaluation = client.post("/api/v1/evaluation") {
                contentType(ContentType.Application.Json)
                setBody("""{"flagKey":"any","entityID":"u1"}""")
            }
            assertTrue(
                evaluation.status.value in 200..499 && evaluation.status != HttpStatusCode.Unauthorized,
                "Evaluation should stay reachable without a token, got ${evaluation.status}"
            )

            val token = JwtUtils.createAdminToken(
                email = "admin@local",
                secret = "test-secret-at-least-32-characters!!",
                userClaim = "sub"
            )
            val authorized = client.get("/api/v1/flags") {
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            assertEquals(HttpStatusCode.OK, authorized.status)
        } finally {
            unmockkObject(AppConfig)
            Database.close()
        }
    }
}
