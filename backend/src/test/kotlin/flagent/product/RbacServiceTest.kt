package flagent.product

import flagent.product.domain.entity.Permission
import flagent.product.domain.entity.TenantPlan
import flagent.product.domain.entity.TenantRole
import flagent.product.domain.value.TenantContext
import flagent.product.service.RbacService
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RbacServiceTest {

    private val rbac = RbacService()

    private fun ctx(role: TenantRole?) = TenantContext(
        tenantId = 1,
        tenantKey = "default",
        schemaName = "public",
        plan = TenantPlan.ENTERPRISE,
        role = role
    )

    @Test
    fun nullRoleIsDenied() = runBlocking {
        assertFalse(rbac.hasPermission(ctx(null), Permission.SETTINGS_READ))
        assertFalse(rbac.hasPermission(null as TenantRole?, Permission.FLAGS_READ))
    }

    @Test
    fun ownerHasSettingsRead() = runBlocking {
        assertTrue(rbac.hasPermission(ctx(TenantRole.OWNER), Permission.SETTINGS_READ))
        assertTrue(rbac.hasPermission(TenantRole.ADMIN, Permission.FLAGS_WRITE))
    }

    @Test
    fun viewerCannotWriteFlags() = runBlocking {
        assertFalse(rbac.hasPermission(ctx(TenantRole.VIEWER), Permission.FLAGS_WRITE))
        assertTrue(rbac.hasPermission(ctx(TenantRole.VIEWER), Permission.FLAGS_READ))
    }
}
