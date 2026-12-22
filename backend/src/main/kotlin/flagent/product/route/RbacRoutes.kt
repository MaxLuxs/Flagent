package flagent.product.route

import flagent.config.AppConfig
import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.Permission
import flagent.product.domain.entity.TenantRole
import flagent.product.middleware.tenantContext
import flagent.product.service.RbacService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

@kotlinx.serialization.Serializable
data class CreateRoleRequest(val key: String, val name: String, val permissions: List<String>)

@kotlinx.serialization.Serializable
data class AssignRoleRequest(val roleKey: String? = null, val customRoleId: Long? = null)

@kotlinx.serialization.Serializable
data class RoleResponse(val key: String, val name: String, val permissions: List<String>, val isBuiltIn: Boolean, val id: Long? = null)

@kotlinx.serialization.Serializable
data class RolesResponse(val roles: List<RoleResponse>)

@kotlinx.serialization.Serializable
data class MeResponse(
    val email: String? = null,
    val role: String? = null,
    val customRoleId: Long? = null,
    val permissions: List<String>
)

fun Routing.configureRbacRoutes(rbacService: RbacService) {
    route("/api/v1") {
      withManagementAuth {
        get("/me") {
            val ctx = call.tenantContext()
            // JWT-off local jar keeps the open hatch: missing role is treated as owner.
            val effective = if (ctx.role == null && ctx.customRoleId == null && !AppConfig.jwtAuthEnabled) {
                ctx.copy(role = TenantRole.OWNER)
            } else {
                ctx
            }
            val permissions = rbacService.getPermissions(effective).map { it.name }.sorted()
            call.respond(
                MeResponse(
                    email = ctx.userEmail,
                    role = effective.role?.name,
                    customRoleId = ctx.customRoleId,
                    permissions = permissions
                )
            )
        }
        get("/roles") {
            val ctx = call.tenantContext()
            val roles = rbacService.listRolesForApi(ctx.tenantId).map { (role, id) ->
                RoleResponse(role.key, role.name, role.permissions.map { it.name }, role.isBuiltIn, id)
            }
            call.respond(RolesResponse(roles))
        }
        post("/roles") {
            val ctx = call.tenantContext()
            val req = call.receive<CreateRoleRequest>()
            val perms = req.permissions.mapNotNull { p ->
                try { Permission.valueOf(p) } catch (e: IllegalArgumentException) { null }
            }.toSet()
            if (perms.size != req.permissions.size) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid permission(s)"))
                return@post
            }
            val role = rbacService.createCustomRole(ctx.tenantId, req.key, req.name, perms)
            call.respond(HttpStatusCode.Created, RoleResponse(role.key, role.name, role.permissions.map { it.name }, false, role.id))
        }
      }
    }
    route("/tenants/me") {
      withManagementAuth {
        put("/users/{id}/roles") {
            val ctx = call.tenantContext()
            val userId = call.parameters["id"]?.toLongOrNull()
                ?: run { call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid user ID")); return@put }
            val req = call.receive<AssignRoleRequest>()
            rbacService.assignUserRole(ctx.tenantId, userId, req.roleKey, req.customRoleId)
            call.respond(HttpStatusCode.NoContent)
        }
      }
    }
}
