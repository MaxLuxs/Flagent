package flagent.route

import flagent.repository.Database
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.routing.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlin.test.*

class HealthRoutesTest {
    @Test
    fun testHealthCheck() = testApplication {
        Database.initForTests("jdbc:sqlite::memory:", "org.sqlite.JDBC")
        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureHealthRoutes()
            }
        }

        val live = client.get("/api/v1/live")
        assertEquals(HttpStatusCode.OK, live.status)

        val response = client.get("/api/v1/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("OK"))

        val ready = client.get("/api/v1/ready")
        assertEquals(HttpStatusCode.OK, ready.status)
    }

    @Test
    fun testReadyFailsWhenDatabaseIsClosed() = testApplication {
        Database.close()
        application {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            routing {
                configureHealthRoutes()
            }
        }

        val live = client.get("/api/v1/live")
        assertEquals(HttpStatusCode.OK, live.status)

        val ready = client.get("/api/v1/ready")
        assertEquals(HttpStatusCode.ServiceUnavailable, ready.status)
    }
}
