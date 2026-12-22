package flagent.product.route

import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.TenantRole
import flagent.product.domain.entity.TenantUser
import flagent.product.domain.repository.ITenantRepository
import flagent.product.middleware.tenantContext
import flagent.product.service.dto.AddUserRequest
import flagent.product.service.dto.toDTO
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/**
 * Instance users for RBAC. Aliases /tenants/me so the existing UI keeps working.
 * Tenant admin APIs are not registered.
 */
fun Route.configureInstanceUserRoutes(tenantRepository: ITenantRepository) {
    route("/tenants/me") {
      withManagementAuth {
        get("/users") {
            val ctx = call.tenantContext()
            val users = tenantRepository.listUsers(ctx.tenantId)
            call.respond(users.map { it.toDTO() })
        }
        post("/users") {
            val ctx = call.tenantContext()
            val request = call.receive<AddUserRequest>()
            val role = try {
                TenantRole.valueOf(request.role.uppercase())
            } catch (_: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid role"))
                return@post
            }
            if (request.email.isBlank()) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "email is required"))
                return@post
            }
            val existing = tenantRepository.findUser(ctx.tenantId, request.email.trim())
            if (existing != null) {
                call.respond(HttpStatusCode.Conflict, mapOf("error" to "User already exists"))
                return@post
            }
            val user = tenantRepository.addUser(
                TenantUser(tenantId = ctx.tenantId, email = request.email.trim(), role = role)
            )
            call.respond(HttpStatusCode.Created, user.toDTO())
        }
      }
    }
}
