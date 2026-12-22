package flagent.middleware

import flagent.config.AppConfig
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory lockout for POST /auth/login. Keyed by email.
 */
object LoginLockout {
    private data class Attempt(val failures: Int, val lockedUntilMs: Long)

    private val attempts = ConcurrentHashMap<String, Attempt>()

    fun isLocked(email: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val key = normalize(email)
        val current = attempts[key] ?: return false
        if (current.lockedUntilMs > nowMs) return true
        if (current.lockedUntilMs != 0L && current.lockedUntilMs <= nowMs) {
            attempts.remove(key, current)
        }
        return false
    }

    fun recordFailure(email: String, nowMs: Long = System.currentTimeMillis()) {
        val key = normalize(email)
        val maxFailures = AppConfig.loginMaxFailures.coerceAtLeast(1)
        val lockoutMs = AppConfig.loginLockoutMs.coerceAtLeast(1_000L)
        attempts.compute(key) { _, current ->
            val active = current?.takeUnless { it.lockedUntilMs != 0L && it.lockedUntilMs <= nowMs }
            val failures = (active?.failures ?: 0) + 1
            val lockedUntil = if (failures >= maxFailures) nowMs + lockoutMs else 0L
            Attempt(failures, lockedUntil)
        }
    }

    fun recordSuccess(email: String) {
        attempts.remove(normalize(email))
    }

    fun reset() {
        attempts.clear()
    }

    private fun normalize(email: String): String = email.trim().lowercase()
}
