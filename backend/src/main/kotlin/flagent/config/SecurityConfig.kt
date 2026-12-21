package flagent.config

/**
 * Fail-closed checks for secrets. Docker/compose enable JWT and must supply real values.
 */
object SecurityConfig {
    private val placeholderJwtSecrets = setOf(
        "dev-secret-min-32-chars-required-for-jwt",
        "change-me-in-production-min-32-chars",
    )

    fun validateOrThrow() {
        val allowInsecure = AppConfig.allowInsecureDefaults
        if (AppConfig.jwtAuthEnabled) {
            requireJwtSecret(AppConfig.jwtAuthSecret, allowInsecure, "JWT auth is enabled")
        }
        if (AppConfig.cookieAuthEnabled && AppConfig.cookieAuthUserFieldJWTClaim.isNotEmpty()) {
            requireJwtSecret(AppConfig.jwtAuthSecret, allowInsecure, "cookie JWT auth is enabled")
        }
        if (AppConfig.adminAuthEnabled && !allowInsecure) {
            val hash = AppConfig.adminPasswordHash
            val password = AppConfig.adminPassword
            if (hash.isBlank() && (password.isBlank() || password == "admin")) {
                throw IllegalStateException(
                    "FLAGENT_ADMIN_PASSWORD is empty or the default 'admin'. " +
                        "Set a strong password, or FLAGENT_ALLOW_INSECURE_DEFAULTS=true for local development only."
                )
            }
        }
    }

    private fun requireJwtSecret(secret: String, allowInsecure: Boolean, reason: String) {
        if (secret.isBlank() || secret.length < 32) {
            throw IllegalStateException(
                "FLAGENT_JWT_AUTH_SECRET must be set and at least 32 characters when $reason"
            )
        }
        if (!allowInsecure && secret in placeholderJwtSecrets) {
            throw IllegalStateException(
                "FLAGENT_JWT_AUTH_SECRET is a known placeholder. Set a unique secret of at least 32 characters."
            )
        }
    }
}
