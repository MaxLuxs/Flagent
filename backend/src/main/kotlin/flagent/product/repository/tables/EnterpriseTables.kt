package flagent.product.repository.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.core.ReferenceOption

object Tenants : LongIdTable("tenants") {
    val key = varchar("key", 255).uniqueIndex("idx_tenant_key")
    val name = varchar("name", 255)
    val plan = varchar("plan", 50)
    val status = varchar("status", 50)
    val tenantSchemaName = varchar("schema_name", 255).uniqueIndex("idx_tenant_schema")
    val stripeCustomerId = varchar("stripe_customer_id", 255).nullable().uniqueIndex("idx_tenant_stripe_customer")
    val stripeSubscriptionId = varchar("stripe_subscription_id", 255).nullable()
    val billingEmail = varchar("billing_email", 255).nullable()
    val createdAt = datetime("created_at")
    val updatedAt = datetime("updated_at")
    val deletedAt = datetime("deleted_at").nullable()
}

object CustomRoles : LongIdTable("custom_roles") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_custom_role_tenant")
    val key = varchar("key", 64)
    val name = varchar("name", 255)
    val createdAt = datetime("created_at")
    init { uniqueIndex("idx_custom_role_tenant_key", tenantId, key) }
}

object CustomRolePermissions : LongIdTable("custom_role_permissions") {
    val roleId = long("role_id").references(CustomRoles.id, onDelete = ReferenceOption.CASCADE).index("idx_crp_role")
    val permission = varchar("permission", 64)
    init { uniqueIndex("idx_crp_role_permission", roleId, permission) }
}

object TenantUsers : LongIdTable("tenant_users") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_tenant_user_tenant")
    val email = varchar("email", 255)
    val role = varchar("role", 50)
    val customRoleId = long("custom_role_id").nullable().index("idx_tenant_user_custom_role")
    val createdAt = datetime("created_at")
    init { uniqueIndex("tenant_users_unique", tenantId, email) }
}

object Environments : LongIdTable("environments") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_env_tenant")
    val key = varchar("key", 64)
    val name = varchar("name", 255)
    val frozen = bool("frozen").default(false)
    val freezeReason = varchar("freeze_reason", 1024).nullable()
    init { uniqueIndex("idx_env_tenant_key", tenantId, key) }
}

object TenantApiKeys : LongIdTable("tenant_api_keys") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_tenant_apikey_tenant")
    val environmentId = long("environment_id").nullable().index("idx_tenant_apikey_env")
    val keyHash = varchar("key_hash", 255).uniqueIndex("idx_tenant_apikey_hash")
    val name = varchar("name", 255)
    val scopes = text("scopes")
    val expiresAt = datetime("expires_at").nullable()
    val createdAt = datetime("created_at")
    val lastUsedAt = datetime("last_used_at").nullable()
}

object TenantUsage : LongIdTable("tenant_usage") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_tenant_usage_tenant")
    val periodStart = date("period_start")
    val periodEnd = date("period_end")
    val evaluationsCount = long("evaluations_count").default(0)
    val flagsCount = integer("flags_count").default(0)
    val apiCallsCount = long("api_calls_count").default(0)
    val createdAt = datetime("created_at")
    init { uniqueIndex("tenant_usage_unique", tenantId, periodStart) }
}

object SsoProviders : LongIdTable("sso_providers") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_sso_provider_tenant")
    val name = varchar("name", 255)
    val type = varchar("type", 50)
    val enabled = bool("enabled").default(true)
    val metadata = text("metadata")
    val createdAt = datetime("created_at")
    val updatedAt = datetime("updated_at")
}

object SsoSessions : LongIdTable("sso_sessions") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_sso_session_tenant")
    val userId = long("user_id").references(TenantUsers.id, onDelete = ReferenceOption.CASCADE).index("idx_sso_session_user")
    val providerId = long("provider_id").references(SsoProviders.id, onDelete = ReferenceOption.CASCADE).index("idx_sso_session_provider")
    val sessionToken = varchar("session_token", 512).uniqueIndex("idx_sso_session_token")
    val refreshToken = varchar("refresh_token", 512).nullable()
    val expiresAt = datetime("expires_at")
    val refreshExpiresAt = datetime("refresh_expires_at").nullable()
    val ipAddress = varchar("ip_address", 50).nullable()
    val userAgent = text("user_agent").nullable()
    val createdAt = datetime("created_at")
    val lastActivityAt = datetime("last_activity_at")
}

object SsoLoginAttempts : LongIdTable("sso_login_attempts") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_sso_attempt_tenant")
    val providerId = long("provider_id").references(SsoProviders.id, onDelete = ReferenceOption.CASCADE).index("idx_sso_attempt_provider")
    val userEmail = varchar("user_email", 255).nullable()
    val success = bool("success")
    val failureReason = text("failure_reason").nullable()
    val ipAddress = varchar("ip_address", 50).nullable()
    val userAgent = text("user_agent").nullable()
    val createdAt = datetime("created_at").index("idx_sso_attempt_created")
}

// AI rollouts: flag_id/segment_id/variant_id are plain integers (core tables live in backend)
object MetricDataPoints : LongIdTable("metric_data_points") {
    val flagId = integer("flag_id").index("idx_metric_flag")
    val flagKey = varchar("flag_key", 64).index("idx_metric_flag_key")
    val segmentId = integer("segment_id").nullable().index("idx_metric_segment")
    val variantId = integer("variant_id").nullable().index("idx_metric_variant")
    val variantKey = varchar("variant_key", 255).nullable()
    val metricType = varchar("metric_type", 50)
    val metricValue = decimal("metric_value", 10, 6)
    val timestamp = long("timestamp").index("idx_metric_timestamp")
    val entityId = varchar("entity_id", 255).nullable()
    val tenantId = varchar("tenant_id", 255).nullable().index("idx_metric_tenant")
    val createdAt = datetime("created_at")
    init {
        // Match existing DB index names to avoid Exposed warnings
        index("metric_data_points_flag_id_timestamp", false, flagId, timestamp)
        index("metric_data_points_flag_key_timestamp", false, flagKey, timestamp)
        index("metric_data_points_flag_type_timestamp", false, flagId, metricType, timestamp)
    }
}

/** Per-minute rollups updated on ingest. '' / -1 stand in for NULL tenant / variant. */
object MetricAggBuckets : Table("metric_agg_buckets") {
    val flagId = integer("flag_id")
    val metricType = varchar("metric_type", 50)
    val tenantKey = varchar("tenant_key", 255).default("")
    val variantKey = integer("variant_key").default(-1)
    val bucketStartMs = long("bucket_start_ms")
    val flagKey = varchar("flag_key", 64).default("")
    val cnt = long("cnt").default(0)
    val sumV = double("sum_v").default(0.0)
    val sumSq = double("sum_sq").default(0.0)
    val minV = double("min_v")
    val maxV = double("max_v")
    override val primaryKey = PrimaryKey(flagId, metricType, tenantKey, variantKey, bucketStartMs)
    init {
        index("metric_agg_buckets_flag_type_bucket", false, flagId, metricType, tenantKey, bucketStartMs)
    }
}

object AnomalyAlerts : IntIdTable("anomaly_alerts") {
    val flagId = integer("flag_id").index("idx_anomaly_flag")
    val flagKey = varchar("flag_key", 64)
    val variantId = integer("variant_id").nullable()
    val variantKey = varchar("variant_key", 255).nullable()
    val anomalyType = varchar("anomaly_type", 50)
    val severity = varchar("severity", 50)
    val detectedAt = long("detected_at").index("idx_anomaly_detected")
    val metricType = varchar("metric_type", 50)
    val metricValue = decimal("metric_value", 10, 6)
    val expectedValue = decimal("expected_value", 10, 6)
    val zScore = decimal("z_score", 10, 4)
    val message = text("message")
    val actionTaken = varchar("action_taken", 50).nullable()
    val actionTakenAt = long("action_taken_at").nullable()
    val resolved = bool("resolved").default(false)
    val resolvedAt = long("resolved_at").nullable()
    val tenantId = varchar("tenant_id", 255).nullable().index("idx_anomaly_tenant")
    val createdAt = datetime("created_at")
    val updatedAt = datetime("updated_at").nullable()
    init {
        // Several alerts per flag can be open or resolved at once.
        index("anomaly_alerts_flag_id_resolved", false, flagId, resolved)
    }
}

object AnomalyDetectionConfigs : IntIdTable("anomaly_detection_configs") {
    val flagId = integer("flag_id").uniqueIndex("idx_anomaly_config_flag")
    val enabled = bool("enabled").default(true)
    val zScoreThreshold = decimal("z_score_threshold", 5, 2).default(3.0.toBigDecimal())
    val errorRateThreshold = decimal("error_rate_threshold", 5, 4).default(0.1.toBigDecimal())
    val successRateThreshold = decimal("success_rate_threshold", 5, 4).default(0.8.toBigDecimal())
    val latencyThresholdMs = decimal("latency_threshold_ms", 10, 2).default(1000.0.toBigDecimal())
    val conversionRateThreshold = decimal("conversion_rate_threshold", 5, 4).default(0.05.toBigDecimal())
    val minSampleSize = integer("min_sample_size").default(100)
    val windowSizeMs = long("window_size_ms").default(300_000)
    val autoKillSwitch = bool("auto_kill_switch").default(false)
    val autoRollback = bool("auto_rollback").default(false)
    val tenantId = varchar("tenant_id", 255).nullable().index("idx_anomaly_config_tenant")
    val createdAt = datetime("created_at")
    val updatedAt = datetime("updated_at").nullable()
}

object SmartRolloutConfigs : IntIdTable("smart_rollout_configs") {
    val flagId = integer("flag_id").index("idx_rollout_config_flag")
    val segmentId = integer("segment_id").index("idx_rollout_config_segment")
    val enabled = bool("enabled").default(true)
    val targetRolloutPercent = integer("target_rollout_percent").default(100)
    val currentRolloutPercent = integer("current_rollout_percent").default(0)
    val incrementPercent = integer("increment_percent").default(10)
    val incrementIntervalMs = long("increment_interval_ms").default(3600_000)
    val successRateThreshold = decimal("success_rate_threshold", 5, 4).default(0.95.toBigDecimal())
    val errorRateThreshold = decimal("error_rate_threshold", 5, 4).default(0.05.toBigDecimal())
    val crashRateThreshold = decimal("crash_rate_threshold", 5, 4).default(0.01.toBigDecimal())
    val conversionRateThreshold = decimal("conversion_rate_threshold", 5, 4).nullable()
    val minSampleSize = integer("min_sample_size").default(100)
    val autoRollback = bool("auto_rollback").default(true)
    val rollbackOnAnomaly = bool("rollback_on_anomaly").default(true)
    val pauseOnAnomaly = bool("pause_on_anomaly").default(true)
    val notifyOnIncrement = bool("notify_on_increment").default(true)
    val lastIncrementAt = long("last_increment_at").nullable()
    val completedAt = long("completed_at").nullable()
    val status = varchar("status", 50).default("PENDING")
    val tenantId = varchar("tenant_id", 255).nullable().index("idx_rollout_config_tenant")
    val createdAt = datetime("created_at")
    val updatedAt = datetime("updated_at").nullable()
    init { uniqueIndex("smart_rollout_unique", flagId, segmentId) }
}

object SmartRolloutHistory : IntIdTable("smart_rollout_history") {
    val rolloutConfigId = integer("rollout_config_id").references(SmartRolloutConfigs.id, onDelete = ReferenceOption.CASCADE).index("idx_rollout_history_config")
    val flagId = integer("flag_id").index("idx_rollout_history_flag")
    val segmentId = integer("segment_id").index("idx_rollout_history_segment")
    val previousPercent = integer("previous_percent")
    val newPercent = integer("new_percent")
    val reason = text("reason")
    val successRate = decimal("success_rate", 5, 4).nullable()
    val errorRate = decimal("error_rate", 5, 4).nullable()
    val sampleSize = integer("sample_size").nullable()
    val timestamp = long("timestamp").index("idx_rollout_history_timestamp")
    val tenantId = varchar("tenant_id", 255).nullable().index("idx_rollout_history_tenant")
    val createdAt = datetime("created_at")
}

object AuditLogs : LongIdTable("audit_logs") {
    val tenantId = long("tenant_id").nullable().index("idx_audit_tenant")
    val timestamp = long("timestamp").index("idx_audit_timestamp")
    val actor = varchar("actor", 255)
    val action = varchar("action", 100)
    val resource = varchar("resource", 255)
    val detailsJson = text("details_json").nullable()
}

object ChangeRequests : LongIdTable("change_requests") {
    val tenantId = long("tenant_id").nullable().index("idx_change_request_tenant")
    val flagId = integer("flag_id").index("idx_change_request_flag")
    val status = varchar("status", 32)
    val createdBy = varchar("created_by", 255)
    val changesJson = text("changes_json")
    val approvedBy = varchar("approved_by", 255).nullable()
    val approvedAt = long("approved_at").nullable()
    val createdAt = long("created_at").index("idx_change_request_created")
}

object Projects : LongIdTable("projects") {
    val tenantId = long("tenant_id").references(Tenants.id, onDelete = ReferenceOption.CASCADE).index("idx_project_tenant")
    val name = varchar("name", 255)
    val key = varchar("key", 64)
    init { uniqueIndex("idx_project_tenant_key", tenantId, key) }
}

object Applications : LongIdTable("applications") {
    val projectId = long("project_id").references(Projects.id, onDelete = ReferenceOption.CASCADE).index("idx_app_project")
    val name = varchar("name", 255)
    val key = varchar("key", 64)
    val platform = varchar("platform", 32).default("web")
    init { uniqueIndex("idx_app_project_key", projectId, key) }
}

object Instances : LongIdTable("instances") {
    val applicationId = long("application_id").references(Applications.id, onDelete = ReferenceOption.CASCADE).index("idx_instance_app")
    val environmentId = long("environment_id").references(Environments.id, onDelete = ReferenceOption.CASCADE).index("idx_instance_env")
    val name = varchar("name", 255)
    init { uniqueIndex("idx_instance_app_env", applicationId, environmentId) }
}
