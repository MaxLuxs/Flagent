package flagent.middleware

import flagent.config.AppConfig
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.origin
import io.ktor.server.response.respond
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

private data class Window(val minute: Long, val count: AtomicInteger)

private val windows = ConcurrentHashMap<String, Window>()

/** Returns false after responding 429 when the client exceeded the evaluation limit. */
suspend fun ApplicationCall.allowEvaluation(): Boolean {
    val limit = AppConfig.evalRateLimitPerMinute
    if (limit <= 0) return true
    val key = request.origin.remoteHost
    val minute = System.currentTimeMillis() / 60_000
    val window = windows.compute(key) { _, current ->
        if (current == null || current.minute != minute) Window(minute, AtomicInteger(0)) else current
    }!!
    if (window.count.incrementAndGet() > limit) {
        respond(HttpStatusCode.TooManyRequests, mapOf("error" to "Evaluation rate limit exceeded"))
        return false
    }
    return true
}
