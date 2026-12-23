package flagent.route

import flagent.api.constants.ApiConstants
import flagent.repository.Database
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.get
import io.ktor.server.routing.route

/**
 * Liveness stays up while the process runs.
 * Readiness and /health require a database ping.
 */
fun Routing.configureHealthRoutes() {
    route(ApiConstants.API_BASE_PATH) {
        get("/live") {
            call.respond(mapOf("status" to "OK"))
        }
        get("/ready") {
            respondDatabaseHealth()
        }
        get("/health") {
            respondDatabaseHealth()
        }
    }
}

private suspend fun io.ktor.server.routing.RoutingContext.respondDatabaseHealth() {
    if (Database.ping()) {
        call.respond(mapOf("status" to "OK"))
    } else {
        call.respond(HttpStatusCode.ServiceUnavailable, mapOf("status" to "UNAVAILABLE"))
    }
}
