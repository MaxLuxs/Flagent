package flagent.product.config

/**
 * Enterprise module configuration from environment.
 * Read by enterprise services; not dependent on backend AppConfig.
 */
object EnterpriseConfig {
    val multiTenancyEnabled: Boolean =
        System.getenv("FLAGENT_MULTI_TENANCY_ENABLED")?.toBoolean() ?: false

    val stripeEnabled: Boolean =
        System.getenv("FLAGENT_STRIPE_ENABLED")?.toBoolean() ?: false
    val stripeSecretKey: String = System.getenv("FLAGENT_STRIPE_SECRET_KEY") ?: ""
    val stripePublishableKey: String = System.getenv("FLAGENT_STRIPE_PUBLISHABLE_KEY") ?: ""
    val stripeWebhookSecret: String = System.getenv("FLAGENT_STRIPE_WEBHOOK_SECRET") ?: ""
    val stripePriceStarter: String = System.getenv("STRIPE_PRICE_STARTER") ?: ""
    val stripePricePro: String = System.getenv("STRIPE_PRICE_PRO") ?: ""
    val stripePriceEnterprise: String = System.getenv("STRIPE_PRICE_ENTERPRISE") ?: ""
    val stripePriceSelfHosted: String = System.getenv("STRIPE_PRICE_SELF_HOSTED") ?: ""

    val slackEnabled: Boolean =
        System.getenv("FLAGENT_SLACK_ENABLED")?.toBoolean() ?: false

    /** Pending and approved change requests older than this cannot be approved or applied. */
    val changeRequestTtlHours: Long =
        System.getenv("FLAGENT_CHANGE_REQUEST_TTL_HOURS")?.toLongOrNull()?.takeIf { it > 0 } ?: 168

    val aiRolloutSchedulerEnabled: Boolean =
        System.getenv("FLAGENT_AI_ROLLOUT_SCHEDULER")?.toBoolean() ?: true
    val slackWebhookUrl: String = System.getenv("FLAGENT_SLACK_WEBHOOK_URL") ?: ""
    val slackChannel: String? = System.getenv("FLAGENT_SLACK_CHANNEL")

    val ssoCallbackRedirectUrl: String =
        System.getenv("FLAGENT_SSO_CALLBACK_REDIRECT_URL") ?: "/"
    /**
     * SSO session JWT secret. Defaults to FLAGENT_JWT_AUTH_SECRET so admin login
     * tokens and SSO tokens share one HMAC key unless an explicit dual-secret is set.
     */
    val ssoJwtSecret: String =
        System.getenv("FLAGENT_SSO_JWT_SECRET")
            ?: System.getenv("FLAGENT_JWT_AUTH_SECRET")
            ?: "your-secret-key-at-least-32-characters-long"

    // Public Google OAuth for SaaS (optional)
    val googleClientId: String = System.getenv("FLAGENT_GOOGLE_CLIENT_ID") ?: ""
    val googleClientSecret: String = System.getenv("FLAGENT_GOOGLE_CLIENT_SECRET") ?: ""
    val googleRedirectUrl: String = System.getenv("FLAGENT_GOOGLE_REDIRECT_URL") ?: ""

    // SMTP email (optional, for magic-link and notifications)
    val smtpEnabled: Boolean =
        System.getenv("FLAGENT_SMTP_ENABLED")?.toBoolean() ?: false
    val smtpHost: String = System.getenv("FLAGENT_SMTP_HOST") ?: ""
    val smtpPort: Int = System.getenv("FLAGENT_SMTP_PORT")?.toIntOrNull() ?: 587
    val smtpUsername: String = System.getenv("FLAGENT_SMTP_USERNAME") ?: ""
    val smtpPassword: String = System.getenv("FLAGENT_SMTP_PASSWORD") ?: ""
    val smtpUseTls: Boolean =
        System.getenv("FLAGENT_SMTP_USE_TLS")?.toBoolean() ?: true
    val smtpFromEmail: String = System.getenv("FLAGENT_SMTP_FROM_EMAIL") ?: "no-reply@localhost"
    val smtpFromName: String = System.getenv("FLAGENT_SMTP_FROM_NAME") ?: "Flagent"

    // Admin auth: protect /admin/* with JWT (admin claim) or X-Admin-Key
    val adminAuthEnabled: Boolean = System.getenv("FLAGENT_ADMIN_AUTH_ENABLED")?.toBoolean() ?: true
    val adminApiKey: String = System.getenv("FLAGENT_ADMIN_API_KEY") ?: ""
    val jwtAuthSecretForAdmin: String = System.getenv("FLAGENT_JWT_AUTH_SECRET") ?: ""

    val licenseKey: String = System.getenv("FLAGENT_LICENSE_KEY") ?: ""
    val licenseServerUrl: String = System.getenv("FLAGENT_LICENSE_SERVER_URL") ?: ""

    private fun String.toBoolean(): Boolean = this.lowercase() in listOf("true", "1", "yes")
}
