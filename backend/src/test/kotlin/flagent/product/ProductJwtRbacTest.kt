package flagent.product

import flagent.application.module
import flagent.config.AppConfig
import flagent.test.PostgresTestcontainerExtension
import flagent.util.JwtUtils
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@ExtendWith(PostgresTestcontainerExtension::class)
class ProductJwtRbacTest {

    private val secret = "test-secret-at-least-32-characters!!"

    private fun mockJwtAppConfig() {
        mockkObject(AppConfig)
        every { AppConfig.host } returns "0.0.0.0"
        every { AppConfig.port } returns 0
        every { AppConfig.workerPoolSize } returns 1
        every { AppConfig.corsEnabled } returns false
        every { AppConfig.evalOnlyMode } returns false
        every { AppConfig.jwtAuthEnabled } returns true
        every { AppConfig.jwtAuthSecret } returns secret
        every { AppConfig.jwtAuthSigningMethod } returns "HS256"
        every { AppConfig.jwtAuthUserClaim } returns "sub"
        every { AppConfig.jwtAuthCookieTokenName } returns "access_token"
        every { AppConfig.jwtAuthNoTokenRedirectURL } returns ""
        every { AppConfig.jwtAuthNoTokenStatusCode } returns 401
        every { AppConfig.jwtAuthPrefixWhitelistPaths } returns listOf(
            "/api/v1/health",
            "/api/v1/evaluation"
        )
        every { AppConfig.jwtAuthExactWhitelistPaths } returns listOf("", "/")
        every { AppConfig.cookieAuthEnabled } returns false
        every { AppConfig.basicAuthEnabled } returns false
        every { AppConfig.headerAuthEnabled } returns false
        every { AppConfig.adminAuthEnabled } returns true
        every { AppConfig.adminApiKey } returns ""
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
    }

    @AfterTest
    fun tearDown() {
        unmockkObject(AppConfig)
    }

    @Test
    fun `anonymous product rbac is denied when jwt is enabled`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val roles = client.get("/api/v1/roles")
        assertEquals(HttpStatusCode.Forbidden, roles.status, roles.bodyAsText())

        val audit = client.get("/api/v1/audit-logs")
        assertEquals(HttpStatusCode.Forbidden, audit.status, audit.bodyAsText())
    }

    @Test
    fun `admin bearer after login passes product rbac`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val token = JwtUtils.createAdminToken("admin@local", secret, "sub")
        val roles = client.get("/api/v1/roles") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, roles.status, roles.bodyAsText())
        assertTrue(roles.bodyAsText().contains("ADMIN") || roles.bodyAsText().contains("roles"))

        val audit = client.get("/api/v1/audit-logs") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, audit.status, audit.bodyAsText())
    }
}
