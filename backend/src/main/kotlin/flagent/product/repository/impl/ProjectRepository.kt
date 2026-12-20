package flagent.product.repository.impl

import flagent.api.EnterpriseBackendContext
import flagent.product.domain.entity.Application
import flagent.product.domain.entity.Instance
import flagent.product.domain.entity.Project
import flagent.product.domain.repository.IProjectRepository
import flagent.product.repository.tables.Applications
import flagent.product.repository.tables.Instances
import flagent.product.repository.tables.Projects
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*

class ProjectRepository(
    private val context: EnterpriseBackendContext
) : IProjectRepository {

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        context.runTransactionSuspend { block() }

    override suspend fun saveProject(project: Project): Project = dbQuery {
        val id = Projects.insert {
            it[tenantId] = project.tenantId
            it[name] = project.name
            it[key] = project.key
        }[Projects.id].value
        project.copy(id = id)
    }

    override suspend fun findProjectById(id: Long, tenantId: Long): Project? = dbQuery {
        Projects.selectAll().where { (Projects.id eq id) and (Projects.tenantId eq tenantId) }
            .limit(1).map { it.toProject() }.firstOrNull()
    }

    override suspend fun listProjects(tenantId: Long): List<Project> = dbQuery {
        Projects.selectAll().where { Projects.tenantId eq tenantId }.map { it.toProject() }
    }

    override suspend fun saveApplication(application: Application): Application = dbQuery {
        val id = Applications.insert {
            it[projectId] = application.projectId
            it[name] = application.name
            it[key] = application.key
            it[platform] = application.platform
        }[Applications.id].value
        application.copy(id = id)
    }

    override suspend fun findApplicationById(id: Long, projectId: Long): Application? = dbQuery {
        Applications.selectAll().where { (Applications.id eq id) and (Applications.projectId eq projectId) }
            .limit(1).map { it.toApplication() }.firstOrNull()
    }

    override suspend fun listApplications(projectId: Long): List<Application> = dbQuery {
        Applications.selectAll().where { Applications.projectId eq projectId }.map { it.toApplication() }
    }

    override suspend fun saveInstance(instance: Instance): Instance = dbQuery {
        val id = Instances.insert {
            it[applicationId] = instance.applicationId
            it[environmentId] = instance.environmentId
            it[name] = instance.name
        }[Instances.id].value
        instance.copy(id = id)
    }

    override suspend fun findInstanceById(id: Long, applicationId: Long): Instance? = dbQuery {
        Instances.selectAll().where { (Instances.id eq id) and (Instances.applicationId eq applicationId) }
            .limit(1).map { it.toInstance() }.firstOrNull()
    }

    override suspend fun listInstances(applicationId: Long): List<Instance> = dbQuery {
        Instances.selectAll().where { Instances.applicationId eq applicationId }.map { it.toInstance() }
    }
}

private fun ResultRow.toProject(): Project = Project(
    id = this[Projects.id].value,
    tenantId = this[Projects.tenantId],
    name = this[Projects.name],
    key = this[Projects.key]
)

private fun ResultRow.toApplication(): Application = Application(
    id = this[Applications.id].value,
    projectId = this[Applications.projectId],
    name = this[Applications.name],
    key = this[Applications.key],
    platform = this[Applications.platform]
)

private fun ResultRow.toInstance(): Instance = Instance(
    id = this[Instances.id].value,
    applicationId = this[Instances.applicationId],
    environmentId = this[Instances.environmentId],
    name = this[Instances.name]
)
