package flagent.service

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WebhookUrlGuardTest {

    @Test
    fun publicHttpsUrlIsAllowedWithoutDns() {
        assertNull(WebhookUrlGuard.blockedReason("https://example.com/hook", resolveDns = false))
    }

    @Test
    fun loopbackAndPrivateAndMetadataAreBlocked() {
        assertNotNull(WebhookUrlGuard.blockedReason("http://127.0.0.1/hook", resolveDns = false))
        assertNotNull(WebhookUrlGuard.blockedReason("http://localhost/hook", resolveDns = false))
        assertNotNull(WebhookUrlGuard.blockedReason("http://10.0.0.8/hook", resolveDns = false))
        assertNotNull(WebhookUrlGuard.blockedReason("http://192.168.1.10/hook", resolveDns = false))
        assertNotNull(WebhookUrlGuard.blockedReason("http://169.254.169.254/latest/meta-data", resolveDns = false))
        assertNotNull(WebhookUrlGuard.blockedReason("http://[::1]/hook", resolveDns = false))
        assertNotNull(WebhookUrlGuard.blockedReason("file:///etc/passwd", resolveDns = false))
    }

    @Test
    fun allowlistPermitsLocalhost() {
        assertNull(
            WebhookUrlGuard.blockedReason(
                "http://localhost/hook",
                resolveDns = false,
                allowedHosts = listOf("localhost")
            )
        )
    }
}
