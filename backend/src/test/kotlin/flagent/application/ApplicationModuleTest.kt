package flagent.application

import flagent.config.AppConfig
import flagent.middleware.configureErrorHandling
import flagent.test.PostgresTestcontainerExtension
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@ExtendWith(PostgresTestcontainerExtension::class)
class ApplicationModuleTest {

    @Test
    fun `module wires health route and database without errors`() = testApplication {
        // Use test DB from PostgresTestcontainerExtension; skip AppConfig.db* overrides.
        mockkObject(AppConfig)
        every { AppConfig.host } returns "0.0.0.0"
        every { AppConfig.port } returns 0
        every { AppConfig.workerPoolSize } returns 1

        // Keep conservative defaults for feature toggles so we exercise default branches
        every { AppConfig.corsEnabled } returns false
        every { AppConfig.evalOnlyMode } returns false
        every { AppConfig.jwtAuthEnabled } returns false
        every { AppConfig.jwtAuthCookieTokenName } returns "access_token"
        every { AppConfig.jwtAuthUserClaim } returns "sub"
        every { AppConfig.jwtAuthSecret } returns ""
        every { AppConfig.jwtAuthSigningMethod } returns "HS256"
        every { AppConfig.adminApiKey } returns ""
        every { AppConfig.cookieAuthEnabled } returns false
        every { AppConfig.adminAuthEnabled } returns true
        every { AppConfig.allowInsecureDefaults } returns true
        every { AppConfig.webPrefix } returns ""
        every { AppConfig.mcpEnabled } returns false

        // These are accessed in logging / metrics branches; provide simple defaults
        every { AppConfig.dbDriver } returns "sqlite3"
        every { AppConfig.firebaseRcSyncEnabled } returns false
        every { AppConfig.firebaseRcProjectId } returns ""
        every { AppConfig.firebaseAnalyticsEnabled } returns false
        every { AppConfig.firebaseAnalyticsApiSecret } returns ""
        every { AppConfig.firebaseAnalyticsMeasurementId } returns ""
        every { AppConfig.recorderType } returns "noop"

        application {
            // Database is already initialised by PostgresTestcontainerExtension; init() is idempotent
            module()
        }

        try {
            val response = client.get("/api/v1/health")
            assertEquals(HttpStatusCode.OK, response.status)
            val body = response.bodyAsText()
            assertTrue(body.contains("OK"), "Health response should contain OK, got: $body")
        } finally {
            unmockkObject(AppConfig)
        }
    }

    @Test
    fun `module returns 4xx for unknown api paths`() = testApplication {
        // Verify that module wiring (plugins + routes + error handling) returns a client error for unknown /api/* paths
        mockkObject(AppConfig)
        every { AppConfig.host } returns "0.0.0.0"
        every { AppConfig.port } returns 0
        every { AppConfig.workerPoolSize } returns 1
        every { AppConfig.corsEnabled } returns false
        every { AppConfig.evalOnlyMode } returns false
        every { AppConfig.jwtAuthEnabled } returns false
        every { AppConfig.jwtAuthCookieTokenName } returns "access_token"
        every { AppConfig.jwtAuthUserClaim } returns "sub"
        every { AppConfig.jwtAuthSecret } returns ""
        every { AppConfig.jwtAuthSigningMethod } returns "HS256"
        every { AppConfig.adminApiKey } returns ""
        every { AppConfig.cookieAuthEnabled } returns false
        every { AppConfig.adminAuthEnabled } returns true
        every { AppConfig.allowInsecureDefaults } returns true
        every { AppConfig.webPrefix } returns ""
        every { AppConfig.mcpEnabled } returns false
        every { AppConfig.dbDriver } returns "sqlite3"
        every { AppConfig.firebaseRcSyncEnabled } returns false
        every { AppConfig.firebaseRcProjectId } returns ""
        every { AppConfig.firebaseAnalyticsEnabled } returns false
        every { AppConfig.firebaseAnalyticsApiSecret } returns ""
        every { AppConfig.firebaseAnalyticsMeasurementId } returns ""
        every { AppConfig.recorderType } returns "noop"

        application {
            module()
        }

        try {
            val response = client.get("/api/unknown/path")
            val body = response.bodyAsText()
            assertTrue(
                response.status.value in 400..499,
                "Expected 4xx for unknown API path, got: ${response.status}"
            )
            assertTrue(body.isNotBlank(), "Error body for unknown API path should not be empty")
            assertTrue(
                body.trimStart().startsWith("{"),
                "Unknown API path should return JSON, got: $body"
            )
            assertTrue(
                response.headers["Content-Type"]?.contains("json") == true || body.contains("Not found") || body.contains("error"),
                "Unknown API path should not return SPA HTML, got: $body"
            )
        } finally {
            unmockkObject(AppConfig)
        }
    }
}

