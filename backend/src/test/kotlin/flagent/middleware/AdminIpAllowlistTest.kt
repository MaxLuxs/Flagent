package flagent.middleware

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdminIpAllowlistTest {
    @Test
    fun evaluationAndHealthStayPublic() {
        assertTrue(isPublicWhenAllowlisted("/api/v1/evaluation"))
        assertTrue(isPublicWhenAllowlisted("/api/v1/evaluation/batch"))
        assertTrue(isPublicWhenAllowlisted("/api/v1/health"))
        assertTrue(isPublicWhenAllowlisted("/api/v1/ready"))
        assertFalse(isPublicWhenAllowlisted("/api/v1/flags"))
        assertFalse(isPublicWhenAllowlisted("/mcp"))
    }

    @Test
    fun cidrMatch() {
        assertTrue(ipAllowed("10.1.2.3", "10.1.0.0/16"))
        assertFalse(ipAllowed("10.2.2.3", "10.1.0.0/16"))
        assertTrue(ipAllowed("192.168.1.8", "192.168.1.8"))
    }
}
