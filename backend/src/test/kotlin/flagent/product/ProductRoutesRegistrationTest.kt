package flagent.product

import flagent.application.module
import flagent.config.AppConfig
import flagent.test.PostgresTestcontainerExtension
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import io.mockk.every
import io.mockk.mockkObject
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@ExtendWith(PostgresTestcontainerExtension::class)
class ProductRoutesRegistrationTest {

    private fun mockAppConfig() {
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
    }

    @AfterTest
    fun tearDown() {
        flagent.api.ProdEnableGate.blocksDirectToggle = null
        flagent.api.ProdWriteGate.blocksWrite = null
        flagent.api.EnvironmentFreezeGate.isFrozen = null
    }

    @Test
    fun `self-hosted product routes register without enterprise jar`() = testApplication {
        mockAppConfig()
        application { module() }

        val roles = client.get("/api/v1/roles")
        assertEquals(HttpStatusCode.OK, roles.status, roles.bodyAsText())
        assertTrue(roles.bodyAsText().contains("ADMIN") || roles.bodyAsText().contains("roles"))

        val me = client.get("/api/v1/me")
        assertEquals(HttpStatusCode.OK, me.status, me.bodyAsText())
        assertTrue(me.bodyAsText().contains("FLAGS_WRITE"), me.bodyAsText())

        val slack = client.get("/api/v1/slack/status")
        assertEquals(HttpStatusCode.OK, slack.status, slack.bodyAsText())

        val environments = client.get("/api/v1/environments")
        assertEquals(HttpStatusCode.OK, environments.status, environments.bodyAsText())
        assertTrue(environments.bodyAsText().contains("default"))

        val projects = client.get("/api/v1/projects")
        assertEquals(HttpStatusCode.OK, projects.status, projects.bodyAsText())

        val audit = client.get("/api/v1/audit-logs")
        assertEquals(HttpStatusCode.OK, audit.status, audit.bodyAsText())

        val auditExport = client.get("/api/v1/audit-logs/export?format=json")
        assertEquals(HttpStatusCode.OK, auditExport.status, auditExport.bodyAsText())
        val auditCsv = client.get("/api/v1/audit-logs/export?format=csv")
        assertEquals(HttpStatusCode.OK, auditCsv.status, auditCsv.bodyAsText())
        assertTrue(auditCsv.bodyAsText().startsWith("id,timestamp,actor,action,resource,details"))

        val sso = client.get("/tenants/me/sso/providers")
        assertEquals(HttpStatusCode.OK, sso.status, sso.bodyAsText())

        val users = client.get("/tenants/me/users")
        assertEquals(HttpStatusCode.OK, users.status, users.bodyAsText())

        val changeRequests = client.get("/api/v1/change-requests")
        assertNotEquals(HttpStatusCode.NotFound, changeRequests.status, changeRequests.bodyAsText())

        val overview = client.get("/api/v1/metrics/overview?start=0&end=1")
        assertEquals(HttpStatusCode.OK, overview.status, overview.bodyAsText())

        val rollout = client.get("/flags/1/smart-rollout/configs")
        assertNotEquals(HttpStatusCode.NotFound, rollout.status, rollout.bodyAsText())

        val anomaly = client.get("/api/v1/flags/1/anomaly/alerts")
        assertNotEquals(HttpStatusCode.NotFound, anomaly.status, anomaly.bodyAsText())
    }

    @Test
    fun `saml login is disabled in the public build`() = testApplication {
        mockAppConfig()
        application { module() }

        val saml = client.post("/sso/saml/callback")
        assertEquals(HttpStatusCode.NotImplemented, saml.status, saml.bodyAsText())
        assertTrue(saml.bodyAsText().contains("SAML"))
    }

    @Test
    fun `aggregation returns 200 for metrics stored with a variant`() = testApplication {
        mockAppConfig()
        application { module() }

        val now = System.currentTimeMillis()
        val created = client.post("/api/v1/metrics/single") {
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody(
                """
                {"flagId":1,"flagKey":"test_flag_1","segmentId":null,"variantId":2,"variantKey":"variant_2","metricType":"SUCCESS_RATE","metricValue":0.97,"timestamp":$now,"entityId":"user_1"}
                """.trimIndent()
            )
        }
        assertEquals(HttpStatusCode.Created, created.status, created.bodyAsText())

        val aggregation = client.get(
            "/api/v1/flags/1/aggregation?metric_type=SUCCESS_RATE&window_start=${now - 1_000}&window_end=${now + 1_000}"
        )
        assertEquals(HttpStatusCode.OK, aggregation.status, aggregation.bodyAsText())
        assertTrue(aggregation.bodyAsText().contains("\"count\":1") || aggregation.bodyAsText().contains("\"count\": 1"))
    }
}
