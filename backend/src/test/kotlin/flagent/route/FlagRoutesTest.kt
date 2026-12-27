package flagent.route

import flagent.api.AuditLoggerRegistry
import flagent.repository.Database
import flagent.repository.impl.FlagRepository
import flagent.service.FlagService
import flagent.test.bodyJsonObject
import flagent.test.intOrNull
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import io.mockk.coEvery
import io.mockk.mockk
import kotlin.test.*
import kotlinx.serialization.json.*

class FlagRoutesTest {

    @BeforeTest
    fun beforeTest() {
        Database.close()
        AuditLoggerRegistry.logger = null
    }

    @Test
    fun testGetFlags() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val response = client.get("/api/v1/flags")
            assertEquals(HttpStatusCode.OK, response.status)
            val json = Json.parseToJsonElement(response.bodyAsText())
            assertTrue(json is JsonArray)
        } finally {
            Database.close()
        }
    }
    
    @Test
    fun testCreateFlag() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val response = client.post("/api/v1/flags") {
                contentType(ContentType.Application.Json)
                setBody("""{"description":"Test flag"}""")
            }
            
            assertEquals(HttpStatusCode.OK, response.status, "Create flag failed: ${response.status} - ${response.bodyAsText()}")
            val json = response.bodyJsonObject()
            assertTrue(json.containsKey("id"))
            assertTrue(json.containsKey("key"))
        } finally {
            Database.close()
        }
    }
    
    @Test
    fun testGetFlagById() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            // First create a flag
            val createResponse = client.post("/api/v1/flags") {
                contentType(ContentType.Application.Json)
                setBody("""{"description":"Test flag"}""")
            }
            assertEquals(HttpStatusCode.OK, createResponse.status, "Create flag failed: ${createResponse.status} - ${createResponse.bodyAsText()}")
            val createdFlag = createResponse.bodyJsonObject()
            val flagId = createdFlag.intOrNull("id") ?: error("Missing id in create response: ${createResponse.bodyAsText()}")
            
            // Then get it
            val response = client.get("/api/v1/flags/$flagId")
            assertEquals(HttpStatusCode.OK, response.status)
            val json = response.bodyJsonObject()
            assertEquals(flagId, json.intOrNull("id"))
        } finally {
            Database.close()
        }
    }
    
    @Test
    fun testGetFlags_ReturnsXTotalCountHeader() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val response = client.get("/api/v1/flags")
            assertEquals(HttpStatusCode.OK, response.status)
            val totalCount = response.headers["X-Total-Count"]
            assertNotNull(totalCount)
            assertTrue((totalCount?.toLongOrNull() ?: -1) >= 0)
        } finally {
            Database.close()
        }
    }
    
    @Test
    fun testGetFlags_WithPaginationParams() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val response = client.get("/api/v1/flags?limit=5&offset=0")
            assertEquals(HttpStatusCode.OK, response.status)
            val json = Json.parseToJsonElement(response.bodyAsText())
            assertTrue(json is JsonArray)
            assertTrue(json.jsonArray.size <= 5)
        } finally {
            Database.close()
        }
    }
    
    @Test
    fun testGetFlags_WithFilters() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val response = client.get("/api/v1/flags?enabled=true&descriptionLike=test")
            assertEquals(HttpStatusCode.OK, response.status)
            val totalCount = response.headers["X-Total-Count"]
            assertNotNull(totalCount)
        } finally {
            Database.close()
        }
    }

    @Test
    fun testGetFlags_WithKeyFilter() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val uniqueKey = "key_filter_${System.currentTimeMillis()}"
            client.post("/api/v1/flags") {
                contentType(ContentType.Application.Json)
                setBody("""{"description":"Key filter test","key":"$uniqueKey"}""")
            }
            client.post("/api/v1/flags") {
                contentType(ContentType.Application.Json)
                setBody("""{"description":"Other flag","key":"other_key_${System.currentTimeMillis()}"}""")
            }
            
            val response = client.get("/api/v1/flags?key=$uniqueKey")
            assertEquals(HttpStatusCode.OK, response.status)
            val json = Json.parseToJsonElement(response.bodyAsText())
            assertTrue(json is JsonArray)
            assertEquals(1, json.jsonArray.size)
            assertEquals(uniqueKey, json.jsonArray[0].jsonObject["key"]?.jsonPrimitive?.content)
            assertEquals("1", response.headers["X-Total-Count"])
        } finally {
            Database.close()
        }
    }
    
    @Test
    fun testBatchSetEnabled_ReturnsUpdatedFlags() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val createResponse = client.post("/api/v1/flags") {
                contentType(ContentType.Application.Json)
                setBody("""{"description":"Batch test flag","key":"batch_test_flag"}""")
            }
            assertEquals(HttpStatusCode.OK, createResponse.status, "Create flag failed: ${createResponse.status} - ${createResponse.bodyAsText()}")
            val created = createResponse.bodyJsonObject()
            val flagId = created.intOrNull("id") ?: error("Missing id in create response: ${createResponse.bodyAsText()}")
            
            val batchResponse = client.put("/api/v1/flags/batch/enabled") {
                contentType(ContentType.Application.Json)
                setBody("""{"ids":[${flagId}],"enabled":true}""")
            }
            assertEquals(HttpStatusCode.OK, batchResponse.status)
            val updated = Json.parseToJsonElement(batchResponse.bodyAsText())
            assertTrue(updated is JsonArray)
            assertEquals(1, updated.jsonArray.size)
            assertEquals(true, updated.jsonArray[0].jsonObject["enabled"]?.jsonPrimitive?.content?.toBoolean())
        } finally {
            Database.close()
        }
    }
    
    @Test
    fun testBatchSetEnabled_Returns400WhenIdsEmpty() = testApplication {
        Database.init()
        try {
            val flagRepository = FlagRepository()
            val flagService = FlagService(flagRepository)
            
            application {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
                routing {
                    configureFlagRoutes(flagService)
                }
            }
            
            val response = client.put("/api/v1/flags/batch/enabled") {
                contentType(ContentType.Application.Json)
                setBody("""{"ids":[],"enabled":true}""")
            }
            assertEquals(HttpStatusCode.BadRequest, response.status)
        } finally {
            Database.close()
        }
    }

    @Test
    fun `GET flag by id invalid returns 400`() = testApplication {
        val flagService = mockk<FlagService>(relaxed = true)
        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }
        val resp = client.get("/api/v1/flags/notanum")
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `GET flag by id returns 404 when not found`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.getFlag(42) } returns null

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.get("/api/v1/flags/42")
        assertEquals(HttpStatusCode.NotFound, resp.status)
    }

    @Test
    fun `POST flags maps IllegalArgumentException to 400`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.createFlag(any(), any()) } throws IllegalArgumentException("invalid key")

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.post("/api/v1/flags") {
            contentType(ContentType.Application.Json)
            setBody("""{"description":"bad","key":""}""")
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
        assertTrue(resp.bodyAsText().contains("invalid key"))
    }

    @Test
    fun `POST flags maps duplicate key to 409`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.createFlag(any(), any()) } throws RuntimeException("duplicate key value violates unique constraint \"idx_flag_key\"")

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.post("/api/v1/flags") {
            contentType(ContentType.Application.Json)
            setBody("""{"description":"dup","key":"dup_key"}""")
        }
        assertEquals(HttpStatusCode.Conflict, resp.status)
        assertTrue(resp.bodyAsText().contains("already exists"))
    }

    @Test
    fun `POST flags maps generic exception to 500`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.createFlag(any(), any()) } throws RuntimeException("boom")

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.post("/api/v1/flags") {
            contentType(ContentType.Application.Json)
            setBody("""{"description":"x","key":"k"}""")
        }
        assertEquals(HttpStatusCode.InternalServerError, resp.status)
        assertTrue(resp.bodyAsText().contains("boom"))
    }

    @Test
    fun `PUT flags with invalid id returns 400`() = testApplication {
        val flagService = mockk<FlagService>(relaxed = true)
        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }
        val resp = client.put("/api/v1/flags/notanum") {
            contentType(ContentType.Application.Json)
            setBody("""{"description":"d"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `PUT flags returns 404 when flag not found`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.getFlag(10) } returns null

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.put("/api/v1/flags/10") {
            contentType(ContentType.Application.Json)
            setBody("""{"description":"d"}""")
        }
        assertEquals(HttpStatusCode.NotFound, resp.status)
    }

    @Test
    fun `PUT flag enabled with invalid id returns 400`() = testApplication {
        val flagService = mockk<FlagService>(relaxed = true)
        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }
        val resp = client.put("/api/v1/flags/notanum/enabled") {
            contentType(ContentType.Application.Json)
            setBody("""{"enabled":true}""")
        }
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `PUT flag enabled returns 404 when flag not found`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.setFlagEnabled(10, any(), any()) } returns null

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.put("/api/v1/flags/10/enabled") {
            contentType(ContentType.Application.Json)
            setBody("""{"enabled":true}""")
        }
        assertEquals(HttpStatusCode.NotFound, resp.status)
    }

    @Test
    fun `PUT flag restore with invalid id returns 400`() = testApplication {
        val flagService = mockk<FlagService>(relaxed = true)
        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }
        val resp = client.put("/api/v1/flags/notanum/restore")
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `PUT flag restore returns 404 when not found`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.restoreFlag(10) } returns null

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.put("/api/v1/flags/10/restore")
        assertEquals(HttpStatusCode.NotFound, resp.status)
    }

    @Test
    fun `DELETE flag permanent with invalid id returns 400`() = testApplication {
        val flagService = mockk<FlagService>(relaxed = true)
        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }
        val resp = client.delete("/api/v1/flags/notanum/permanent")
        assertEquals(HttpStatusCode.BadRequest, resp.status)
    }

    @Test
    fun `DELETE flag permanent returns 404 when not found`() = testApplication {
        val flagService = mockk<FlagService>()
        coEvery { flagService.getFlagIncludeDeleted(10) } returns null

        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureFlagRoutes(flagService)
            }
        }

        val resp = client.delete("/api/v1/flags/10/permanent")
        assertEquals(HttpStatusCode.NotFound, resp.status)
    }
}
