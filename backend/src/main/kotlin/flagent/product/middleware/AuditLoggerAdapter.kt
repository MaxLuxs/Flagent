package flagent.product.middleware

import flagent.api.AuditLogger
import flagent.product.middleware.tenantContextOrNull
import flagent.product.service.AuditLogService
import io.ktor.server.application.ApplicationCall
import kotlinx.coroutines.runBlocking

/**
 * Adapter that bridges sync AuditLogger interface to suspend AuditLogService.
 */
class AuditLoggerAdapter(
    private val auditLogService: AuditLogService
) : AuditLogger {
    override fun log(call: ApplicationCall?, action: String, resource: String, details: Map<String, Any?>?) {
        val (tenantId, actor) = when (val ctx = call?.tenantContextOrNull()) {
            null -> null to "api-key"
            else -> ctx.tenantId to (ctx.userEmail ?: "api-key")
        }
        runBlocking {
            auditLogService.log(tenantId, actor, action, resource, details)
        }
    }
}
