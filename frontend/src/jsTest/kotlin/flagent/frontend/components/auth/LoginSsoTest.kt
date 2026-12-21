package flagent.frontend.components.auth

import flagent.frontend.api.SsoProviderResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LoginSsoTest {

    @Test
    fun enabledLoginProvidersKeepsOauthAndOidc() {
        val providers = listOf(
            provider(1, "Okta", "OIDC", true),
            provider(2, "Legacy", "SAML", true),
            provider(3, "Off", "OAUTH", false),
            provider(4, "Google", "oauth", true)
        )
        val enabled = LoginSso.enabledLoginProviders(providers)
        assertEquals(listOf(1L, 4L), enabled.map { it.id })
    }

    @Test
    fun loginUrlUsesOriginWhenApiBaseIsLocalhost() {
        assertEquals(
            "http://127.0.0.1:18000/sso/login/7",
            LoginSso.loginUrl(7, "http://127.0.0.1:18000", "http://localhost")
        )
    }

    @Test
    fun loginUrlUsesApiBaseWhenRemote() {
        assertEquals(
            "https://flags.example/sso/login/3",
            LoginSso.loginUrl(3, "https://ui.example", "https://flags.example/")
        )
    }

    @Test
    fun emptyProviderListIsEmpty() {
        assertTrue(LoginSso.enabledLoginProviders(emptyList()).isEmpty())
    }

    private fun provider(id: Long, name: String, type: String, enabled: Boolean) = SsoProviderResponse(
        id = id,
        tenantId = 1,
        name = name,
        type = type,
        enabled = enabled,
        metadata = "{}",
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = "2026-01-01T00:00:00Z"
    )
}
