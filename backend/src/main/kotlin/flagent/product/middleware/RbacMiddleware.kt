package flagent.product.middleware

import flagent.api.constants.ApiConstants
import flagent.config.AppConfig
import flagent.product.domain.entity.Permission
import flagent.product.domain.entity.TenantRole
import flagent.product.service.RbacService
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.request.httpMethod
import io.ktor.server.response.respond
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("RbacMiddleware")

/**
 * Route permission rule: path pattern (regex), HTTP method, required permission.
 * First matching rule wins. If no rule matches, allow (backward compatibility).
 */
private data class RoutePermission(
    val pathPattern: Regex,
    val method: HttpMethod,
    val permission: Permission
)

/**
 * RbacMiddleware - enforces permission checks on /api/v1/... routes.
 * Runs after InstanceContextMiddleware. Null role is denied when JWT management
 * auth is on. Local jar with JWT off keeps the previous open hatch.
 * Paths not in the map are allowed.
 */
class RbacMiddleware(
    private val rbacService: RbacService
) {
    private val routePermissions: List<RoutePermission> = buildList {
        val base = Regex.escape(ApiConstants.API_BASE_PATH)
        // Flags
        add(RoutePermission(Regex("^$base/flags\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/flags\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+\$"), HttpMethod.Put, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+\$"), HttpMethod.Delete, Permission.FLAGS_DELETE))
        add(RoutePermission(Regex("^$base/flags/\\d+/enabled\$"), HttpMethod.Put, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/kill\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/environments\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/environments\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/environments/\\d+/freeze\$"), HttpMethod.Put, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/restore\$"), HttpMethod.Put, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/snapshots\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/snapshots/\\d+/restore\$"), HttpMethod.Put, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/entity_types\$"), HttpMethod.Get, Permission.FLAGS_READ))
        // Segments (nested under flags)
        add(RoutePermission(Regex("^$base/flags/\\d+/segments\$"), HttpMethod.Get, Permission.SEGMENTS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments\$"), HttpMethod.Post, Permission.SEGMENTS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/reorder\$"), HttpMethod.Put, Permission.SEGMENTS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+\$"), HttpMethod.Get, Permission.SEGMENTS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+\$"), HttpMethod.Put, Permission.SEGMENTS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+\$"), HttpMethod.Delete, Permission.SEGMENTS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+/constraints\$"), HttpMethod.Get, Permission.SEGMENTS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+/constraints\$"), HttpMethod.Post, Permission.SEGMENTS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+/constraints/\\d+\$"), HttpMethod.Put, Permission.SEGMENTS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+/constraints/\\d+\$"), HttpMethod.Delete, Permission.SEGMENTS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+/distributions\$"), HttpMethod.Get, Permission.SEGMENTS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/segments/\\d+/distributions\$"), HttpMethod.Put, Permission.SEGMENTS_WRITE))
        // Variants
        add(RoutePermission(Regex("^$base/flags/\\d+/variants\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/variants\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/variants/\\d+\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/variants/\\d+\$"), HttpMethod.Put, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/variants/\\d+\$"), HttpMethod.Delete, Permission.FLAGS_WRITE))
        // Tags
        add(RoutePermission(Regex("^$base/tags\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/tags\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/tags\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/flags/\\d+/tags/\\d+\$"), HttpMethod.Delete, Permission.FLAGS_WRITE))
        // Export / Import
        add(RoutePermission(Regex("^$base/export/"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/import\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/me\$"), HttpMethod.Get, Permission.FLAGS_READ))
        // Change requests (Enterprise)
        add(RoutePermission(Regex("^$base/change-requests\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/change-requests\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/change-requests/\\d+\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/change-requests/\\d+/approve\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/change-requests/\\d+/reject\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/change-requests/\\d+/apply\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        // Projects / Applications / Instances (Enterprise)
        add(RoutePermission(Regex("^$base/projects\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/projects\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/projects/\\d+\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/projects/\\d+/applications\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/projects/\\d+/applications\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/projects/\\d+/applications/\\d+/instances\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/projects/\\d+/applications/\\d+/instances\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        // Webhooks
        add(RoutePermission(Regex("^$base/webhooks\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        add(RoutePermission(Regex("^$base/webhooks\$"), HttpMethod.Post, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^$base/webhooks/\\d+\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        add(RoutePermission(Regex("^$base/webhooks/\\d+\$"), HttpMethod.Put, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^$base/webhooks/\\d+\$"), HttpMethod.Delete, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^$base/slack/status\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        add(RoutePermission(Regex("^$base/slack/test\$"), HttpMethod.Post, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^$base/audit-logs\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        add(RoutePermission(Regex("^$base/audit-logs/export\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        // Enterprise: roles, tenants, metrics, billing, smart rollout, anomaly
        add(RoutePermission(Regex("^$base/roles\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        add(RoutePermission(Regex("^$base/roles\$"), HttpMethod.Post, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^$base/tenants\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/tenants\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/tenants/\\d+\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/tenants/\\d+\$"), HttpMethod.Put, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/tenants/\\d+/users\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/tenants/\\d+/users\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/tenants/\\d+/users/\\d+\$"), HttpMethod.Put, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/tenants/\\d+/users/\\d+\$"), HttpMethod.Delete, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/tenants/\\d+/api-keys\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^$base/tenants/\\d+/api-keys\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/tenants/\\d+/api-keys/\\d+\$"), HttpMethod.Delete, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^$base/metrics/"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^$base/metrics/"), HttpMethod.Post, Permission.METRICS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/metrics\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/aggregation\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^$base/flags/\\d+/experiment-insights\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^$base/smart-rollout/"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^$base/smart-rollout/"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/smart-rollout/"), HttpMethod.Put, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/smart-rollout/"), HttpMethod.Delete, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^$base/anomaly/"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^$base/anomaly/"), HttpMethod.Post, Permission.METRICS_READ))
        add(RoutePermission(Regex("^$base/anomaly/"), HttpMethod.Put, Permission.METRICS_READ))
        // Enterprise routes at root (no /api/v1 prefix)
        add(RoutePermission(Regex("^/flags/\\d+/metrics\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/flags/\\d+/experiment-insights\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/metrics\$"), HttpMethod.Post, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/metrics/single\$"), HttpMethod.Post, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/metrics/overview\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/flags/\\d+/smart-rollout\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^/flags/\\d+/smart-rollout\$"), HttpMethod.Post, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^/flags/\\d+/smart-rollout/\\d+\$"), HttpMethod.Get, Permission.FLAGS_READ))
        add(RoutePermission(Regex("^/flags/\\d+/smart-rollout/\\d+\$"), HttpMethod.Put, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^/flags/\\d+/smart-rollout/\\d+\$"), HttpMethod.Delete, Permission.FLAGS_WRITE))
        add(RoutePermission(Regex("^/flags/\\d+/anomaly\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/flags/\\d+/anomaly\$"), HttpMethod.Post, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/flags/\\d+/anomaly/\\d+\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/flags/\\d+/anomaly/\\d+\$"), HttpMethod.Put, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/anomaly\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/anomaly/\\d+\$"), HttpMethod.Get, Permission.METRICS_READ))
        add(RoutePermission(Regex("^/tenants/me\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^/tenants/me/plan\$"), HttpMethod.Put, Permission.BILLING_READ))
        add(RoutePermission(Regex("^/tenants/me/users\$"), HttpMethod.Get, Permission.TENANTS_READ))
        add(RoutePermission(Regex("^/tenants/me/users\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^/tenants/me/users/\\d+/roles\$"), HttpMethod.Put, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^/tenants/me/api-keys\$"), HttpMethod.Post, Permission.TENANTS_WRITE))
        add(RoutePermission(Regex("^/tenants/me/billing/"), HttpMethod.Get, Permission.BILLING_READ))
        add(RoutePermission(Regex("^/tenants/me/billing/"), HttpMethod.Post, Permission.BILLING_READ))
        add(RoutePermission(Regex("^/api/billing/"), HttpMethod.Get, Permission.BILLING_READ))
        add(RoutePermission(Regex("^/api/billing/"), HttpMethod.Post, Permission.BILLING_READ))
        add(RoutePermission(Regex("^/tenants/me/sso/providers\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        add(RoutePermission(Regex("^/tenants/me/sso/providers\$"), HttpMethod.Post, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^/tenants/me/sso/providers/\\d+\$"), HttpMethod.Get, Permission.SETTINGS_READ))
        add(RoutePermission(Regex("^/tenants/me/sso/providers/\\d+\$"), HttpMethod.Put, Permission.SETTINGS_WRITE))
        add(RoutePermission(Regex("^/tenants/me/sso/providers/\\d+\$"), HttpMethod.Delete, Permission.SETTINGS_WRITE))
    }

    private fun pathNeedsRbac(path: String): Boolean {
        return path.startsWith(ApiConstants.API_BASE_PATH) ||
            path.startsWith("/flags/") ||
            path.startsWith("/metrics") ||
            path.startsWith("/anomaly") ||
            path.startsWith("/tenants/me") ||
            path.startsWith("/api/billing")
    }

    fun configure(application: Application) {
        application.intercept(ApplicationCallPipeline.Plugins) {
            val path = call.request.local.uri.substringBefore("?")
            if (!pathNeedsRbac(path)) return@intercept
            if (shouldSkipRbac(path, call.request.httpMethod)) return@intercept
            val tenantContext = call.tenantContextOrNull() ?: return@intercept
            val requiredPermission = resolvePermission(path, call.request.httpMethod) ?: return@intercept
            if (!rbacService.hasPermission(tenantContext, requiredPermission)) {
                val noRole = tenantContext.role == null && tenantContext.customRoleId == null
                val anonymous = noRole &&
                    tenantContext.userId == null &&
                    tenantContext.userEmail.isNullOrBlank()
                // JWT off: keep anonymous hatch for local binary / CI that never issued a role.
                if (!AppConfig.jwtAuthEnabled && noRole) {
                    return@intercept
                }
                // JWT on: let withManagementAuth answer 401. RBAC 403 is for a known principal.
                if (AppConfig.jwtAuthEnabled && anonymous) {
                    return@intercept
                }
                logger.debug("RBAC denied: path=$path method=${call.request.httpMethod} role=${tenantContext.role} customRoleId=${tenantContext.customRoleId} permission=$requiredPermission")
                call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Insufficient permissions: $requiredPermission"))
                return@intercept
            }
        }
    }

    private fun shouldSkipRbac(path: String, method: HttpMethod): Boolean {
        if (path.contains("/health") || path.contains("/info")) return true
        if (path.endsWith("/evaluation") || path.endsWith("/evaluation/batch")) return true
        if (path.startsWith("/api-docs") || path.startsWith("/swagger") || path.endsWith("openapi.yaml") || path.endsWith("openapi.json")) return true
        return false
    }

    private fun resolvePermission(path: String, method: HttpMethod): Permission? {
        return routePermissions.firstOrNull { it.pathPattern.matches(path) && it.method == method }?.permission
    }
}
