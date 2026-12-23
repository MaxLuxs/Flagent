package flagent.product

import flagent.api.AuditLoggerRegistry
import flagent.api.EnvironmentFreezeGate
import flagent.api.ProdEnableGate
import flagent.api.ProdWriteGate
import flagent.api.RequestRoleElement
import kotlin.coroutines.coroutineContext
import flagent.api.EnterpriseBackendContext
import flagent.api.EvalEnvironmentProvider
import flagent.product.config.EnterpriseConfig
import flagent.product.middleware.AuditLoggerAdapter
import flagent.product.middleware.InstanceContextMiddleware
import flagent.product.middleware.RbacMiddleware
import flagent.product.middleware.addSsoJwtBearer
import flagent.product.middleware.tenantContextOrNull
import flagent.product.repository.impl.AnomalyAlertRepository
import flagent.product.repository.impl.AuditLogRepository
import flagent.product.repository.impl.ChangeRequestRepository
import flagent.product.repository.impl.MetricsRepository
import flagent.product.repository.impl.ProjectRepository
import flagent.product.repository.impl.RoleRepository
import flagent.product.repository.impl.SmartRolloutRepository
import flagent.product.repository.impl.SsoRepository
import flagent.product.repository.impl.TenantRepository
import flagent.product.repository.tables.AnomalyAlerts
import flagent.product.repository.tables.AnomalyDetectionConfigs
import flagent.product.repository.tables.Applications
import flagent.product.repository.tables.AuditLogs
import flagent.product.repository.tables.ChangeRequests
import flagent.product.repository.tables.CustomRolePermissions
import flagent.product.repository.tables.CustomRoles
import flagent.product.repository.tables.Environments
import flagent.product.repository.tables.Instances
import flagent.product.repository.tables.MetricAggBuckets
import flagent.product.repository.tables.MetricDataPoints
import flagent.product.repository.tables.Projects
import flagent.product.repository.tables.SmartRolloutConfigs
import flagent.product.repository.tables.SmartRolloutHistory
import flagent.product.repository.tables.SsoLoginAttempts
import flagent.product.repository.tables.SsoProviders
import flagent.product.repository.tables.SsoSessions
import flagent.product.repository.tables.TenantApiKeys
import flagent.product.repository.tables.TenantUsage
import flagent.product.repository.tables.TenantUsers
import flagent.product.repository.tables.Tenants
import flagent.product.route.configureAnomalyRoutes
import flagent.product.route.configureAuditLogRoutes
import flagent.product.route.configureChangeRequestRoutes
import flagent.product.route.configureEnvironmentRoutes
import flagent.product.route.configureInstanceUserRoutes
import flagent.product.route.configureMetricsRoutes
import flagent.product.route.configureProjectRoutes
import flagent.product.route.configureRbacRoutes
import flagent.product.route.configureSlackRoutes
import flagent.product.route.configureSmartRolloutRoutes
import flagent.product.route.ssoRoutes
import flagent.product.service.AiRolloutScheduler
import flagent.product.service.AnomalyDetectionService
import flagent.product.service.AuditLogService
import flagent.product.service.ChangeRequestNotifier
import flagent.product.service.ChangeRequestService
import flagent.product.service.ExperimentInsightsService
import flagent.product.service.MetricsCollectionService
import flagent.product.service.ProjectService
import flagent.product.service.RbacService
import flagent.product.service.SlackNotificationService
import flagent.product.service.SmartRolloutService
import flagent.product.service.SsoService
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.AuthenticationConfig
import flagent.service.WebhookService
import io.ktor.server.routing.Routing
import kotlinx.coroutines.runBlocking
import mu.KotlinLogging
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager

private val logger = KotlinLogging.logger {}

/**
 * Registers self-hosted product features when the private enterprise JAR is absent.
 * No license gate.
 */
object ProductBootstrap {
    @Volatile
    private var rolloutScheduler: AiRolloutScheduler? = null

    fun stop() {
        rolloutScheduler?.stop()
        rolloutScheduler = null
    }

    fun configureAuthentication(config: AuthenticationConfig) {
        config.addSsoJwtBearer()
    }

    fun configure(application: Application, context: EnterpriseBackendContext) {
        logger.info { "Configuring self-hosted product features" }
        context.runMigrations {
            // 0.2.0 dropped uniqueness so several points can share a millisecond.
            // Existing DBs still have UNIQUE indexes with the same names; recreate as non-unique.
            relaxMetricTimestampIndexes()
            relaxAnomalyAlertResolvedIndex()
            SchemaUtils.createMissingTablesAndColumns(
                Tenants,
                CustomRoles,
                CustomRolePermissions,
                TenantUsers,
                Environments,
                TenantApiKeys,
                TenantUsage,
                SsoProviders,
                SsoSessions,
                SsoLoginAttempts,
                MetricDataPoints,
                MetricAggBuckets,
                AnomalyAlerts,
                AnomalyDetectionConfigs,
                SmartRolloutConfigs,
                SmartRolloutHistory,
                AuditLogs,
                ChangeRequests,
                Projects,
                Applications,
                Instances
            )
            ensureMetricAggregationIndex()
        }
        val tenantRepository = TenantRepository(context)
        runBlocking { InstanceScope.ensure(tenantRepository) }
        val roleRepository = RoleRepository(context)
        val rbacService = RbacService(roleRepository, tenantRepository)
        InstanceContextMiddleware(tenantRepository).configure(application)
        EvalEnvironmentProvider.getEnvironmentId = { call ->
            (call as? ApplicationCall)?.tenantContextOrNull()?.environmentId
        }
        RbacMiddleware(rbacService).configure(application)
    }

    fun configureRoutes(routing: Routing, context: EnterpriseBackendContext, webhookService: WebhookService? = null) {
        val tenantRepository = TenantRepository(context)
        val ssoRepository = SsoRepository(context)
        val anomalyAlertRepository = AnomalyAlertRepository(context)
        val smartRolloutRepository = SmartRolloutRepository(context)
        val metricsRepository = MetricsRepository(context)
        val coreDeps = context.getCoreDependencies()
        val slackNotificationService: SlackNotificationService? =
            if (EnterpriseConfig.slackEnabled) SlackNotificationService() else null
        val roleRepository = RoleRepository(context)
        val auditLogService = AuditLogService(AuditLogRepository(context))
        val rbacService = RbacService(roleRepository, tenantRepository)
        val ssoService = SsoService(ssoRepository, tenantRepository)
        val anomalyDetectionService = AnomalyDetectionService(
            anomalyAlertRepository,
            metricsRepository,
            coreDeps?.getFlagRepository(),
            slackNotificationService
        )
        val smartRolloutService = SmartRolloutService(
            smartRolloutRepository,
            metricsRepository,
            coreDeps?.getSegmentService(),
            slackNotificationService
        )
        val metricsCollectionService = MetricsCollectionService(metricsRepository)
        val experimentInsightsService = ExperimentInsightsService(metricsRepository)
        val changeRequestService = ChangeRequestService(
            ChangeRequestRepository(context),
            coreDeps,
            notifier = ChangeRequestNotifier { cr ->
                slackNotificationService?.sendChangeRequestPending(cr)
                webhookService?.dispatchChangeRequestPending(cr)
            }
        )
        if (EnterpriseConfig.aiRolloutSchedulerEnabled && rolloutScheduler == null) {
            val scheduler = AiRolloutScheduler(
                anomalyDetectionService,
                smartRolloutService,
                metricsCollectionService
            )
            scheduler.start()
            rolloutScheduler = scheduler
        }
        val projectService = ProjectService(ProjectRepository(context))

        routing.configureChangeRequestRoutes(changeRequestService)
        routing.configureProjectRoutes(projectService)
        routing.configureEnvironmentRoutes(tenantRepository)
        routing.configureInstanceUserRoutes(tenantRepository)
        AuditLoggerRegistry.logger = AuditLoggerAdapter(auditLogService)
        ProdEnableGate.blocksDirectToggle = { environmentId ->
            environmentId != null &&
                tenantRepository.findEnvironmentById(environmentId)?.key.equals("prod", ignoreCase = true)
        }
        ProdWriteGate.blocksWrite = { environmentId ->
            val prod = environmentId != null &&
                tenantRepository.findEnvironmentById(environmentId)?.key.equals("prod", ignoreCase = true)
            val role = coroutineContext[RequestRoleElement]?.role
            prod && role != null && role != "OWNER" && role != "ADMIN"
        }
        EnvironmentFreezeGate.isFrozen = { environmentId ->
            environmentId != null && tenantRepository.findEnvironmentById(environmentId)?.frozen == true
        }
        routing.configureRbacRoutes(rbacService)
        routing.configureAuditLogRoutes(auditLogService)
        routing.ssoRoutes(ssoService)
        routing.configureSmartRolloutRoutes(smartRolloutService)
        routing.configureAnomalyRoutes(anomalyDetectionService)
        routing.configureMetricsRoutes(metricsCollectionService, experimentInsightsService)
        routing.configureSlackRoutes(slackNotificationService)
        logger.info { "Self-hosted product routes registered" }
    }
}

internal fun ensureMetricAggregationIndex() {
    TransactionManager.current().exec(
        """CREATE INDEX IF NOT EXISTS metric_data_points_flag_type_timestamp ON metric_data_points (flag_id, metric_type, "timestamp")"""
    )
}

internal fun relaxMetricTimestampIndexes() {
    val connection = TransactionManager.current()
    listOf(
        "metric_data_points_flag_id_timestamp",
        "metric_data_points_flag_key_timestamp"
    ).forEach { name ->
        connection.exec("DROP INDEX IF EXISTS $name")
    }
}

internal fun relaxAnomalyAlertResolvedIndex() {
    val connection = TransactionManager.current()
    try {
        connection.exec("ALTER TABLE anomaly_alerts DROP CONSTRAINT IF EXISTS anomaly_alerts_flag_id_resolved")
    } catch (_: Exception) {
        // SQLite has no DROP CONSTRAINT; dropping the unique index is enough.
    }
    connection.exec("DROP INDEX IF EXISTS anomaly_alerts_flag_id_resolved")
}
