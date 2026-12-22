package flagent.product.route

import flagent.api.constants.ApiConstants
import flagent.middleware.withManagementAuth
import flagent.product.domain.entity.Application
import flagent.product.domain.entity.Instance
import flagent.product.domain.entity.Project
import flagent.product.middleware.tenantContextOrNull
import flagent.product.service.ProjectService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class CreateProjectRequest(val name: String, val key: String)

@Serializable
data class CreateApplicationRequest(val name: String, val key: String, val platform: String = "web")

@Serializable
data class CreateInstanceRequest(val environmentId: Long, val name: String)

@Serializable
data class ProjectResponse(val id: Long, val tenantId: Long, val name: String, val key: String)

@Serializable
data class ApplicationResponse(val id: Long, val projectId: Long, val name: String, val key: String, val platform: String)

@Serializable
data class InstanceResponse(val id: Long, val applicationId: Long, val environmentId: Long, val name: String)

fun Routing.configureProjectRoutes(projectService: ProjectService) {
    route(ApiConstants.API_BASE_PATH) {
      withManagementAuth {
        get("/projects") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@get
            }
            val list = projectService.listProjects(ctx.tenantId)
            call.respond(list.map { ProjectResponse(it.id, it.tenantId, it.name, it.key) })
        }
        post("/projects") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@post
            }
            val req = call.receive<CreateProjectRequest>()
            val project = projectService.createProject(ctx.tenantId, req.name, req.key)
            call.respond(HttpStatusCode.OK, ProjectResponse(project.id, project.tenantId, project.name, project.key))
        }
        get("/projects/{projectId}") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@get
            }
            val projectId = call.parameters["projectId"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid projectId"))
                return@get
            }
            val project = projectService.getProject(projectId, ctx.tenantId) ?: run {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Project not found"))
                return@get
            }
            call.respond(ProjectResponse(project.id, project.tenantId, project.name, project.key))
        }
        get("/projects/{projectId}/applications") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@get
            }
            val projectId = call.parameters["projectId"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid projectId"))
                return@get
            }
            val list = projectService.listApplications(projectId, ctx.tenantId)
            call.respond(list.map { ApplicationResponse(it.id, it.projectId, it.name, it.key, it.platform) })
        }
        post("/projects/{projectId}/applications") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@post
            }
            val projectId = call.parameters["projectId"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid projectId"))
                return@post
            }
            val req = call.receive<CreateApplicationRequest>()
            val app = projectService.createApplication(projectId, ctx.tenantId, req.name, req.key, req.platform)
                ?: run {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Project not found"))
                    return@post
                }
            call.respond(HttpStatusCode.OK, ApplicationResponse(app.id, app.projectId, app.name, app.key, app.platform))
        }
        get("/projects/{projectId}/applications/{appId}/instances") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@get
            }
            val projectId = call.parameters["projectId"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid projectId"))
                return@get
            }
            val appId = call.parameters["appId"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid appId"))
                return@get
            }
            val list = projectService.listInstances(projectId, appId, ctx.tenantId)
            call.respond(list.map { InstanceResponse(it.id, it.applicationId, it.environmentId, it.name) })
        }
        post("/projects/{projectId}/applications/{appId}/instances") {
            val ctx = call.tenantContextOrNull() ?: run {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Tenant context required"))
                return@post
            }
            val projectId = call.parameters["projectId"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid projectId"))
                return@post
            }
            val appId = call.parameters["appId"]?.toLongOrNull() ?: run {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid appId"))
                return@post
            }
            val req = call.receive<CreateInstanceRequest>()
            val instance = projectService.createInstance(projectId, appId, ctx.tenantId, req.environmentId, req.name)
                ?: run {
                    call.respond(HttpStatusCode.NotFound, mapOf("error" to "Project or application not found"))
                    return@post
                }
            call.respond(HttpStatusCode.OK, InstanceResponse(instance.id, instance.applicationId, instance.environmentId, instance.name))
        }
      }
    }
}
