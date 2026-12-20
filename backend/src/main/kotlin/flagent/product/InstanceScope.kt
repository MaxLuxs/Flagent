package flagent.product

import flagent.product.domain.entity.Environment
import flagent.product.domain.entity.Tenant
import flagent.product.domain.entity.TenantPlan
import flagent.product.domain.entity.TenantRole
import flagent.product.domain.entity.TenantStatus
import flagent.product.domain.entity.TenantUser
import flagent.product.domain.repository.ITenantRepository
import flagent.product.domain.value.TenantContext
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Single self-hosted instance scope. The tenants row is an internal instance record,
 * not a multi-tenant admin surface.
 */
object InstanceScope {
    const val KEY = "default"

    @Volatile
    var tenantId: Long = 0
        private set

    @Volatile
    var tenantKey: String = KEY
        private set

    @Volatile
    var defaultEnvironmentId: Long? = null
        private set

    fun context(
        userId: Long? = null,
        userEmail: String? = null,
        role: TenantRole? = null,
        customRoleId: Long? = null,
        environmentId: Long? = defaultEnvironmentId
    ): TenantContext = TenantContext(
        tenantId = tenantId,
        tenantKey = tenantKey,
        schemaName = "public",
        plan = TenantPlan.ENTERPRISE,
        environmentId = environmentId,
        userId = userId,
        userEmail = userEmail,
        role = role,
        customRoleId = customRoleId
    )

    suspend fun ensure(tenantRepository: ITenantRepository) {
        val existing = tenantRepository.findByKey(KEY)
        val tenant = existing ?: tenantRepository.create(
            Tenant(
                key = KEY,
                name = "Default",
                plan = TenantPlan.ENTERPRISE,
                status = TenantStatus.ACTIVE,
                schemaName = "public"
            )
        )
        tenantId = tenant.id
        tenantKey = tenant.key
        val env = tenantRepository.findDefaultEnvironmentByTenantId(tenant.id)
            ?: tenantRepository.createEnvironment(
                Environment(tenantId = tenant.id, key = "default", name = "Default")
            )
        defaultEnvironmentId = env.id
        val adminEmail = System.getenv("FLAGENT_ADMIN_EMAIL")?.takeIf { it.isNotBlank() }
        if (adminEmail != null && tenantRepository.findUser(tenant.id, adminEmail) == null) {
            tenantRepository.addUser(
                TenantUser(tenantId = tenant.id, email = adminEmail, role = TenantRole.OWNER)
            )
        }
        logger.info { "Self-hosted instance scope ready: id=${tenant.id}, environment=${env.id}" }
    }
}
