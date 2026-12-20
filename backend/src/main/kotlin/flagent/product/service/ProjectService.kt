package flagent.product.service

import flagent.product.domain.entity.Application
import flagent.product.domain.entity.Instance
import flagent.product.domain.entity.Project
import flagent.product.domain.repository.IProjectRepository

/**
 * Projects / Applications / Instances (Enterprise).
 * Hierarchy: Tenant -> Projects -> Applications -> Instances (app + environment).
 */
class ProjectService(
    private val repository: IProjectRepository
) {
    suspend fun createProject(tenantId: Long, name: String, key: String): Project =
        repository.saveProject(Project(tenantId = tenantId, name = name, key = key))

    suspend fun getProject(id: Long, tenantId: Long): Project? =
        repository.findProjectById(id, tenantId)

    suspend fun listProjects(tenantId: Long): List<Project> =
        repository.listProjects(tenantId)

    suspend fun createApplication(projectId: Long, tenantId: Long, name: String, key: String, platform: String = "web"): Application? {
        val project = repository.findProjectById(projectId, tenantId) ?: return null
        return repository.saveApplication(Application(projectId = project.id, name = name, key = key, platform = platform))
    }

    suspend fun getApplication(projectId: Long, appId: Long, tenantId: Long): Application? {
        repository.findProjectById(projectId, tenantId) ?: return null
        return repository.findApplicationById(appId, projectId)
    }

    suspend fun listApplications(projectId: Long, tenantId: Long): List<Application> {
        repository.findProjectById(projectId, tenantId) ?: return emptyList()
        return repository.listApplications(projectId)
    }

    suspend fun createInstance(projectId: Long, appId: Long, tenantId: Long, environmentId: Long, name: String): Instance? {
        val app = getApplication(projectId, appId, tenantId) ?: return null
        return repository.saveInstance(Instance(applicationId = app.id, environmentId = environmentId, name = name))
    }

    suspend fun getInstance(projectId: Long, appId: Long, instanceId: Long, tenantId: Long): Instance? {
        val app = getApplication(projectId, appId, tenantId) ?: return null
        return repository.findInstanceById(instanceId, app.id)
    }

    suspend fun listInstances(projectId: Long, appId: Long, tenantId: Long): List<Instance> {
        val app = getApplication(projectId, appId, tenantId) ?: return emptyList()
        return repository.listInstances(app.id)
    }
}
