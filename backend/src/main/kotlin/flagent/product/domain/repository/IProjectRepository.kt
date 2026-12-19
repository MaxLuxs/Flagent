package flagent.product.domain.repository

import flagent.product.domain.entity.Application
import flagent.product.domain.entity.Instance
import flagent.product.domain.entity.Project

interface IProjectRepository {
    suspend fun saveProject(project: Project): Project
    suspend fun findProjectById(id: Long, tenantId: Long): Project?
    suspend fun listProjects(tenantId: Long): List<Project>
    suspend fun saveApplication(application: Application): Application
    suspend fun findApplicationById(id: Long, projectId: Long): Application?
    suspend fun listApplications(projectId: Long): List<Application>
    suspend fun saveInstance(instance: Instance): Instance
    suspend fun findInstanceById(id: Long, applicationId: Long): Instance?
    suspend fun listInstances(applicationId: Long): List<Instance>
}
