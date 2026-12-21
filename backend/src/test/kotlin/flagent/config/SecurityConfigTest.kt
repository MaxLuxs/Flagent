package flagent.config

import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SecurityConfigTest {

    @AfterTest
    fun tearDown() {
        unmockkObject(AppConfig)
    }

    private fun stub(
        jwtEnabled: Boolean = false,
        jwtSecret: String = "",
        cookieEnabled: Boolean = false,
        cookieClaim: String = "email",
        adminEnabled: Boolean = true,
        adminPassword: String = "secret123",
        adminHash: String = "",
        allowInsecure: Boolean = false,
    ) {
        mockkObject(AppConfig)
        every { AppConfig.jwtAuthEnabled } returns jwtEnabled
        every { AppConfig.jwtAuthSecret } returns jwtSecret
        every { AppConfig.cookieAuthEnabled } returns cookieEnabled
        every { AppConfig.cookieAuthUserFieldJWTClaim } returns cookieClaim
        every { AppConfig.adminAuthEnabled } returns adminEnabled
        every { AppConfig.adminPassword } returns adminPassword
        every { AppConfig.adminPasswordHash } returns adminHash
        every { AppConfig.allowInsecureDefaults } returns allowInsecure
    }

    @Test
    fun jwtEnabledRequiresSecretLength() {
        stub(jwtEnabled = true, jwtSecret = "short")
        val error = assertFailsWith<IllegalStateException> { SecurityConfig.validateOrThrow() }
        assertTrue(error.message!!.contains("32"))
    }

    @Test
    fun jwtEnabledRejectsPlaceholderSecret() {
        stub(jwtEnabled = true, jwtSecret = "dev-secret-min-32-chars-required-for-jwt")
        val error = assertFailsWith<IllegalStateException> { SecurityConfig.validateOrThrow() }
        assertTrue(error.message!!.contains("placeholder"))
    }

    @Test
    fun jwtEnabledAcceptsUniqueSecret() {
        stub(jwtEnabled = true, jwtSecret = "unique-secret-at-least-32-characters")
        SecurityConfig.validateOrThrow()
    }

    @Test
    fun adminPasswordAdminRejectedWithoutHatch() {
        stub(adminPassword = "admin")
        val error = assertFailsWith<IllegalStateException> { SecurityConfig.validateOrThrow() }
        assertTrue(error.message!!.contains("admin"))
    }

    @Test
    fun adminPasswordAdminAllowedWithHatch() {
        stub(adminPassword = "admin", allowInsecure = true)
        SecurityConfig.validateOrThrow()
    }

    @Test
    fun cookieClaimModeRequiresJwtSecret() {
        stub(cookieEnabled = true, cookieClaim = "email", jwtSecret = "")
        assertFailsWith<IllegalStateException> { SecurityConfig.validateOrThrow() }
    }
}
