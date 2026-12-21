package flagent.frontend.components.auth

import flagent.frontend.api.SsoProviderResponse

internal object LoginSso {
    fun enabledLoginProviders(providers: List<SsoProviderResponse>): List<SsoProviderResponse> =
        providers.filter { provider ->
            provider.enabled && (provider.type.equals("OAUTH", ignoreCase = true) ||
                provider.type.equals("OIDC", ignoreCase = true))
        }

    fun loginUrl(providerId: Long, origin: String, apiBaseUrl: String): String {
        val base = apiBaseUrl.trimEnd('/')
        return if (base.isEmpty() || base == "http://localhost" || base == "https://localhost") {
            "$origin/sso/login/$providerId"
        } else {
            "$base/sso/login/$providerId"
        }
    }
}
