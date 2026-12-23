package flagent.product

import flagent.application.module
import flagent.config.AppConfig
import flagent.test.PostgresTestcontainerExtension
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
import io.ktor.server.testing.testApplication
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
        every { AppConfig.adminApiKeyPrevious } returns ""
        every { AppConfig.ingestKey } returns ""
        every { AppConfig.ingestKeyPrevious } returns ""
        every { AppConfig.adminIpAllowlist } returns emptyList()
        every { AppConfig.prometheusEnabled } returns false
        every { AppConfig.mcpPath } returns "/mcp"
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
        flagent.api.ProdEnableGate.blocksDirectToggle = null
        flagent.api.ProdWriteGate.blocksWrite = null
        flagent.api.EnvironmentFreezeGate.isFrozen = null
    }

    @Test
    fun `anonymous product routes are 401 when jwt is enabled`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val paths = listOf(
            "/api/v1/roles",
            "/api/v1/me",
            "/api/v1/audit-logs",
            "/api/v1/audit-logs/export",
            "/api/v1/change-requests",
            "/api/v1/environments",
            "/api/v1/projects",
            "/api/v1/crashes",
            "/api/v1/anomaly/alerts",
            "/api/v1/slack/status",
            "/tenants/me/users",
            "/tenants/me/sso/providers",
            "/realtime/sse/health",
            "/api/v1/realtime/sse/health",
            "/docs",
            "/openapi"
        )
        for (path in paths) {
            val response = client.get(path)
            assertEquals(HttpStatusCode.Unauthorized, response.status, "$path: ${response.bodyAsText()}")
        }

        val createSso = client.post("/sso/providers") {
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("{}")
        }
        assertEquals(HttpStatusCode.Unauthorized, createSso.status, createSso.bodyAsText())
    }

    @Test
    fun `crash ingest and public sso login list stay open without a token`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val ingest = client.post("/api/v1/crashes") {
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody(
                """{"stackTrace":"at app.Main","message":"NPE","platform":"android"}"""
            )
        }
        assertEquals(HttpStatusCode.Unauthorized, ingest.status, ingest.bodyAsText())

        every { AppConfig.ingestKey } returns "client-ingest-key-for-tests"
        val keyed = client.post("/api/v1/crashes") {
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            header("X-Flagent-Ingest-Key", "client-ingest-key-for-tests")
            setBody(
                """{"stackTrace":"at app.Main","message":"NPE","platform":"android"}"""
            )
        }
        assertEquals(HttpStatusCode.Created, keyed.status, keyed.bodyAsText())

        val snapshot = client.get("/api/v1/export/eval_cache/json")
        assertEquals(HttpStatusCode.OK, snapshot.status, snapshot.bodyAsText())

        val publicSso = client.get("/sso/providers")
        assertEquals(HttpStatusCode.OK, publicSso.status, publicSso.bodyAsText())
    }

    @Test
    fun `public sso list omits client id issuer and metadata`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val token = JwtUtils.createAdminToken("admin@local", secret, "sub")
        val created = client.post("/tenants/me/sso/providers") {
            header(HttpHeaders.Authorization, "Bearer $token")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody(
                """
                {"name":"Keycloak","type":"OIDC","enabled":true,"metadata":"{\"issuer\":\"https://idp.example/realms/bank\",\"clientId\":\"flagent-console\",\"clientSecret\":\"super-secret\"}"}
                """.trimIndent()
            )
        }
        assertEquals(HttpStatusCode.Created, created.status, created.bodyAsText())
        assertTrue(created.bodyAsText().contains("***REDACTED***"), created.bodyAsText())

        val publicSso = client.get("/sso/providers")
        val body = publicSso.bodyAsText()
        assertEquals(HttpStatusCode.OK, publicSso.status, body)
        assertTrue(body.contains("Keycloak"), body)
        assertTrue(body.contains("OIDC"), body)
        assertFalse(body.contains("clientId"), body)
        assertFalse(body.contains("issuer"), body)
        assertFalse(body.contains("metadata"), body)
        assertFalse(body.contains("flagent-console"), body)
        assertFalse(body.contains("idp.example"), body)
        assertFalse(body.contains("super-secret"), body)

        val settings = client.get("/tenants/me/sso/providers") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, settings.status, settings.bodyAsText())
        assertTrue(settings.bodyAsText().contains("flagent-console"), settings.bodyAsText())
        assertFalse(settings.bodyAsText().contains("super-secret"), settings.bodyAsText())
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

        val me = client.get("/api/v1/me") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, me.status, me.bodyAsText())
        assertTrue(me.bodyAsText().contains("FLAGS_WRITE"), me.bodyAsText())

        val audit = client.get("/api/v1/audit-logs") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, audit.status, audit.bodyAsText())

        val auditExport = client.get("/api/v1/audit-logs/export?format=csv") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, auditExport.status, auditExport.bodyAsText())

        val crashes = client.get("/api/v1/crashes") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, crashes.status, crashes.bodyAsText())

        val environments = client.get("/api/v1/environments") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, environments.status, environments.bodyAsText())

        val flags = client.get("/api/v1/flags") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, flags.status, flags.bodyAsText())

        val sseHealth = client.get("/api/v1/realtime/sse/health") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, sseHealth.status, sseHealth.bodyAsText())

        val docs = client.get("/docs") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, docs.status, docs.bodyAsText())
    }

    @Test
    fun `viewer cannot approve change requests`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val admin = JwtUtils.createAdminToken("admin@local", secret, "sub")
        val created = client.post("/tenants/me/users") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"email":"viewer@local","role":"VIEWER"}""")
        }
        assertEquals(HttpStatusCode.Created, created.status, created.bodyAsText())

        val viewer = JwtUtils.createAdminToken("viewer@local", secret, "sub")
        val me = client.get("/api/v1/me") {
            header(HttpHeaders.Authorization, "Bearer $viewer")
        }
        assertEquals(HttpStatusCode.OK, me.status, me.bodyAsText())
        assertTrue(me.bodyAsText().contains("FLAGS_READ"), me.bodyAsText())
        assertFalse(me.bodyAsText().contains("FLAGS_WRITE"), me.bodyAsText())

        val approve = client.post("/api/v1/change-requests/1/approve") {
            header(HttpHeaders.Authorization, "Bearer $viewer")
        }
        assertEquals(HttpStatusCode.Forbidden, approve.status, approve.bodyAsText())
    }

    @Test
    fun `author cannot approve own change request`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val admin = JwtUtils.createAdminToken("admin@local", secret, "sub")
        val flag = client.post("/api/v1/flags") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"self-approve-flag","description":"self approve"}""")
        }
        assertEquals(HttpStatusCode.OK, flag.status, flag.bodyAsText())
        val flagId = flag.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val created = client.post("/api/v1/change-requests") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"flagId":$flagId,"changes":[{"field":"enabled","value":true}]}""")
        }
        assertEquals(HttpStatusCode.OK, created.status, created.bodyAsText())
        val crId = created.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val selfApprove = client.post("/api/v1/change-requests/$crId/approve") {
            header(HttpHeaders.Authorization, "Bearer $admin")
        }
        assertEquals(HttpStatusCode.Conflict, selfApprove.status, selfApprove.bodyAsText())

        val reviewerUser = client.post("/tenants/me/users") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"email":"reviewer@local","role":"MEMBER"}""")
        }
        assertEquals(HttpStatusCode.Created, reviewerUser.status, reviewerUser.bodyAsText())

        val reviewer = JwtUtils.createAdminToken("reviewer@local", secret, "sub")
        val approved = client.post("/api/v1/change-requests/$crId/approve") {
            header(HttpHeaders.Authorization, "Bearer $reviewer")
        }
        assertEquals(HttpStatusCode.OK, approved.status, approved.bodyAsText())
        assertTrue(approved.bodyAsText().contains("APPROVED"), approved.bodyAsText())
    }

    @Test
    fun `prod flag enable requires an approved change request`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val admin = JwtUtils.createAdminToken("admin@local", secret, "sub")
        val env = client.post("/api/v1/environments") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"prod","name":"Production"}""")
        }
        assertEquals(HttpStatusCode.Created, env.status, env.bodyAsText())
        val envId = env.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val flag = client.post("/api/v1/flags") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"prod-gate-flag","description":"prod gate","environmentId":$envId}""")
        }
        assertEquals(HttpStatusCode.OK, flag.status, flag.bodyAsText())
        val flagId = flag.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val blocked = client.put("/api/v1/flags/$flagId/enabled") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"enabled":true}""")
        }
        assertEquals(HttpStatusCode.Conflict, blocked.status, blocked.bodyAsText())

        val created = client.post("/api/v1/change-requests") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"flagId":$flagId,"changes":[{"field":"enabled","value":true}]}""")
        }
        assertEquals(HttpStatusCode.OK, created.status, created.bodyAsText())
        val crId = created.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val reviewerUser = client.post("/tenants/me/users") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"email":"prod-reviewer@local","role":"MEMBER"}""")
        }
        assertEquals(HttpStatusCode.Created, reviewerUser.status, reviewerUser.bodyAsText())
        val reviewer = JwtUtils.createAdminToken("prod-reviewer@local", secret, "sub")
        val approved = client.post("/api/v1/change-requests/$crId/approve") {
            header(HttpHeaders.Authorization, "Bearer $reviewer")
        }
        assertEquals(HttpStatusCode.OK, approved.status, approved.bodyAsText())

        val applied = client.post("/api/v1/change-requests/$crId/apply") {
            header(HttpHeaders.Authorization, "Bearer $reviewer")
        }
        assertEquals(HttpStatusCode.OK, applied.status, applied.bodyAsText())

        val got = client.get("/api/v1/flags/$flagId") {
            header(HttpHeaders.Authorization, "Bearer $admin")
        }
        assertEquals(HttpStatusCode.OK, got.status, got.bodyAsText())
        assertTrue(got.bodyAsText().contains("\"enabled\":true") || got.bodyAsText().contains("\"enabled\": true"), got.bodyAsText())
    }

    @Test
    fun `editor cannot write flags in prod`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val admin = JwtUtils.createAdminToken("admin@local", secret, "sub")
        val stage = client.post("/api/v1/environments") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"stage","name":"Stage"}""")
        }
        assertEquals(HttpStatusCode.Created, stage.status, stage.bodyAsText())
        val stageId = stage.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val prod = client.post("/api/v1/environments") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"prod","name":"Production"}""")
        }
        assertEquals(HttpStatusCode.Created, prod.status, prod.bodyAsText())
        val prodId = prod.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val editorUser = client.post("/tenants/me/users") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"email":"editor@local","role":"MEMBER"}""")
        }
        assertEquals(HttpStatusCode.Created, editorUser.status, editorUser.bodyAsText())
        val editor = JwtUtils.createAdminToken("editor@local", secret, "sub")

        val stageFlag = client.post("/api/v1/flags") {
            header(HttpHeaders.Authorization, "Bearer $editor")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"stage-editor-flag","description":"stage write","environmentId":$stageId}""")
        }
        assertEquals(HttpStatusCode.OK, stageFlag.status, stageFlag.bodyAsText())

        val prodFlag = client.post("/api/v1/flags") {
            header(HttpHeaders.Authorization, "Bearer $editor")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"prod-editor-flag","description":"prod write","environmentId":$prodId}""")
        }
        assertEquals(HttpStatusCode.Forbidden, prodFlag.status, prodFlag.bodyAsText())

        val adminProdFlag = client.post("/api/v1/flags") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"prod-admin-flag","description":"admin prod","environmentId":$prodId}""")
        }
        assertEquals(HttpStatusCode.OK, adminProdFlag.status, adminProdFlag.bodyAsText())
        val flagId = adminProdFlag.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val editorPut = client.put("/api/v1/flags/$flagId") {
            header(HttpHeaders.Authorization, "Bearer $editor")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"description":"editor prod edit"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, editorPut.status, editorPut.bodyAsText())
    }

    @Test
    fun `freeze and kill switch require a reason and write audit`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val admin = JwtUtils.createAdminToken("admin@local", secret, "sub")
        val env = client.post("/api/v1/environments") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"stage-freeze","name":"Stage freeze"}""")
        }
        assertEquals(HttpStatusCode.Created, env.status, env.bodyAsText())
        val envId = env.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val flag = client.post("/api/v1/flags") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"key":"freeze-kill-flag","description":"freeze","environmentId":$envId}""")
        }
        assertEquals(HttpStatusCode.OK, flag.status, flag.bodyAsText())
        val flagId = flag.bodyAsText().substringAfter("\"id\":").substringBefore(",").trim()

        val freezeNoReason = client.put("/api/v1/environments/$envId/freeze") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"frozen":true,"reason":"  "}""")
        }
        assertEquals(HttpStatusCode.BadRequest, freezeNoReason.status, freezeNoReason.bodyAsText())

        val frozen = client.put("/api/v1/environments/$envId/freeze") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"frozen":true,"reason":"blackout window"}""")
        }
        assertEquals(HttpStatusCode.OK, frozen.status, frozen.bodyAsText())
        assertTrue(frozen.bodyAsText().contains("\"frozen\":true") || frozen.bodyAsText().contains("\"frozen\": true"), frozen.bodyAsText())

        val blocked = client.put("/api/v1/flags/$flagId") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"description":"should fail"}""")
        }
        assertEquals(HttpStatusCode.Conflict, blocked.status, blocked.bodyAsText())

        val killNoReason = client.post("/api/v1/flags/$flagId/kill") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"reason":""}""")
        }
        assertEquals(HttpStatusCode.BadRequest, killNoReason.status, killNoReason.bodyAsText())

        val killed = client.post("/api/v1/flags/$flagId/kill") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"reason":"incident 4412"}""")
        }
        assertEquals(HttpStatusCode.OK, killed.status, killed.bodyAsText())
        assertTrue(killed.bodyAsText().contains("\"enabled\":false") || killed.bodyAsText().contains("\"enabled\": false"), killed.bodyAsText())

        val audit = client.get("/api/v1/audit-logs") {
            header(HttpHeaders.Authorization, "Bearer $admin")
        }
        assertEquals(HttpStatusCode.OK, audit.status, audit.bodyAsText())
        val auditBody = audit.bodyAsText()
        assertTrue(auditBody.contains("environment.frozen"), auditBody)
        assertTrue(auditBody.contains("blackout window"), auditBody)
        assertTrue(auditBody.contains("flag.killed"), auditBody)
        assertTrue(auditBody.contains("incident 4412"), auditBody)

        val thawed = client.put("/api/v1/environments/$envId/freeze") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"frozen":false,"reason":"window closed"}""")
        }
        assertEquals(HttpStatusCode.OK, thawed.status, thawed.bodyAsText())

        val after = client.put("/api/v1/flags/$flagId") {
            header(HttpHeaders.Authorization, "Bearer $admin")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody("""{"description":"after thaw"}""")
        }
        assertEquals(HttpStatusCode.OK, after.status, after.bodyAsText())
    }

    @Test
    fun `anonymous flags stay 401 when jwt is enabled`() = testApplication {
        mockJwtAppConfig()
        application { module() }

        val flags = client.get("/api/v1/flags")
        assertEquals(HttpStatusCode.Unauthorized, flags.status, flags.bodyAsText())
    }
}
