-- Self-hosted product tables (smart rollout, anomaly, metrics, SSO, RBAC, audit, projects, environments).
-- Billing, signup, and license tables stay out of the public schema.

CREATE TABLE IF NOT EXISTS tenants (
    id BIGSERIAL PRIMARY KEY,
    key VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    plan VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    schema_name VARCHAR(255) NOT NULL,
    stripe_customer_id VARCHAR(255),
    stripe_subscription_id VARCHAR(255),
    billing_email VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    deleted_at TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_tenant_key ON tenants (key);
CREATE UNIQUE INDEX IF NOT EXISTS idx_tenant_schema ON tenants (schema_name);

CREATE TABLE IF NOT EXISTS custom_roles (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    key VARCHAR(64) NOT NULL,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_custom_role_tenant ON custom_roles (tenant_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_custom_role_tenant_key ON custom_roles (tenant_id, key);

CREATE TABLE IF NOT EXISTS custom_role_permissions (
    id BIGSERIAL PRIMARY KEY,
    role_id BIGINT NOT NULL REFERENCES custom_roles(id) ON DELETE CASCADE,
    permission VARCHAR(64) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_crp_role ON custom_role_permissions (role_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_crp_role_permission ON custom_role_permissions (role_id, permission);

CREATE TABLE IF NOT EXISTS tenant_users (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    email VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    custom_role_id BIGINT,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_tenant_user_tenant ON tenant_users (tenant_id);
CREATE INDEX IF NOT EXISTS idx_tenant_user_custom_role ON tenant_users (custom_role_id);
CREATE UNIQUE INDEX IF NOT EXISTS tenant_users_unique ON tenant_users (tenant_id, email);

CREATE TABLE IF NOT EXISTS environments (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    key VARCHAR(64) NOT NULL,
    name VARCHAR(255) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_env_tenant ON environments (tenant_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_env_tenant_key ON environments (tenant_id, key);

CREATE TABLE IF NOT EXISTS tenant_api_keys (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    environment_id BIGINT,
    key_hash VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    scopes TEXT NOT NULL,
    expires_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    last_used_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_tenant_apikey_tenant ON tenant_api_keys (tenant_id);
CREATE INDEX IF NOT EXISTS idx_tenant_apikey_env ON tenant_api_keys (environment_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_tenant_apikey_hash ON tenant_api_keys (key_hash);

CREATE TABLE IF NOT EXISTS tenant_usage (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    evaluations_count BIGINT NOT NULL DEFAULT 0,
    flags_count INTEGER NOT NULL DEFAULT 0,
    api_calls_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_tenant_usage_tenant ON tenant_usage (tenant_id);
CREATE UNIQUE INDEX IF NOT EXISTS tenant_usage_unique ON tenant_usage (tenant_id, period_start);

CREATE TABLE IF NOT EXISTS sso_providers (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    metadata TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sso_provider_tenant ON sso_providers (tenant_id);

CREATE TABLE IF NOT EXISTS sso_sessions (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES tenant_users(id) ON DELETE CASCADE,
    provider_id BIGINT NOT NULL REFERENCES sso_providers(id) ON DELETE CASCADE,
    session_token VARCHAR(512) NOT NULL,
    refresh_token VARCHAR(512),
    expires_at TIMESTAMP NOT NULL,
    refresh_expires_at TIMESTAMP,
    ip_address VARCHAR(50),
    user_agent TEXT,
    created_at TIMESTAMP NOT NULL,
    last_activity_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sso_session_tenant ON sso_sessions (tenant_id);
CREATE INDEX IF NOT EXISTS idx_sso_session_user ON sso_sessions (user_id);
CREATE INDEX IF NOT EXISTS idx_sso_session_provider ON sso_sessions (provider_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_sso_session_token ON sso_sessions (session_token);

CREATE TABLE IF NOT EXISTS sso_login_attempts (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    provider_id BIGINT NOT NULL REFERENCES sso_providers(id) ON DELETE CASCADE,
    user_email VARCHAR(255),
    success BOOLEAN NOT NULL,
    failure_reason TEXT,
    ip_address VARCHAR(50),
    user_agent TEXT,
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sso_attempt_tenant ON sso_login_attempts (tenant_id);
CREATE INDEX IF NOT EXISTS idx_sso_attempt_provider ON sso_login_attempts (provider_id);
CREATE INDEX IF NOT EXISTS idx_sso_attempt_created ON sso_login_attempts (created_at);

CREATE TABLE IF NOT EXISTS metric_data_points (
    id BIGSERIAL PRIMARY KEY,
    flag_id INTEGER NOT NULL,
    flag_key VARCHAR(64) NOT NULL,
    segment_id INTEGER,
    variant_id INTEGER,
    variant_key VARCHAR(255),
    metric_type VARCHAR(50) NOT NULL,
    metric_value DECIMAL(10, 6) NOT NULL,
    "timestamp" BIGINT NOT NULL,
    entity_id VARCHAR(255),
    tenant_id VARCHAR(255),
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_metric_flag ON metric_data_points (flag_id);
CREATE INDEX IF NOT EXISTS idx_metric_flag_key ON metric_data_points (flag_key);
CREATE INDEX IF NOT EXISTS idx_metric_segment ON metric_data_points (segment_id);
CREATE INDEX IF NOT EXISTS idx_metric_variant ON metric_data_points (variant_id);
CREATE INDEX IF NOT EXISTS idx_metric_timestamp ON metric_data_points ("timestamp");
CREATE INDEX IF NOT EXISTS idx_metric_tenant ON metric_data_points (tenant_id);

CREATE TABLE IF NOT EXISTS anomaly_alerts (
    id SERIAL PRIMARY KEY,
    flag_id INTEGER NOT NULL,
    flag_key VARCHAR(64) NOT NULL,
    variant_id INTEGER,
    variant_key VARCHAR(255),
    anomaly_type VARCHAR(50) NOT NULL,
    severity VARCHAR(50) NOT NULL,
    detected_at BIGINT NOT NULL,
    metric_type VARCHAR(50) NOT NULL,
    metric_value DECIMAL(10, 6) NOT NULL,
    expected_value DECIMAL(10, 6) NOT NULL,
    z_score DECIMAL(10, 4) NOT NULL,
    message TEXT NOT NULL,
    action_taken VARCHAR(50),
    action_taken_at BIGINT,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_at BIGINT,
    tenant_id VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_anomaly_flag ON anomaly_alerts (flag_id);
CREATE INDEX IF NOT EXISTS idx_anomaly_detected ON anomaly_alerts (detected_at);
CREATE INDEX IF NOT EXISTS idx_anomaly_tenant ON anomaly_alerts (tenant_id);

CREATE TABLE IF NOT EXISTS anomaly_detection_configs (
    id SERIAL PRIMARY KEY,
    flag_id INTEGER NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    z_score_threshold DECIMAL(5, 2) NOT NULL DEFAULT 3.0,
    error_rate_threshold DECIMAL(5, 4) NOT NULL DEFAULT 0.1,
    success_rate_threshold DECIMAL(5, 4) NOT NULL DEFAULT 0.8,
    latency_threshold_ms DECIMAL(10, 2) NOT NULL DEFAULT 1000.0,
    conversion_rate_threshold DECIMAL(5, 4) NOT NULL DEFAULT 0.05,
    min_sample_size INTEGER NOT NULL DEFAULT 100,
    window_size_ms BIGINT NOT NULL DEFAULT 300000,
    auto_kill_switch BOOLEAN NOT NULL DEFAULT FALSE,
    auto_rollback BOOLEAN NOT NULL DEFAULT FALSE,
    tenant_id VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_anomaly_config_flag ON anomaly_detection_configs (flag_id);
CREATE INDEX IF NOT EXISTS idx_anomaly_config_tenant ON anomaly_detection_configs (tenant_id);

CREATE TABLE IF NOT EXISTS smart_rollout_configs (
    id SERIAL PRIMARY KEY,
    flag_id INTEGER NOT NULL,
    segment_id INTEGER NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    target_rollout_percent INTEGER NOT NULL DEFAULT 100,
    current_rollout_percent INTEGER NOT NULL DEFAULT 0,
    increment_percent INTEGER NOT NULL DEFAULT 10,
    increment_interval_ms BIGINT NOT NULL DEFAULT 3600000,
    success_rate_threshold DECIMAL(5, 4) NOT NULL DEFAULT 0.95,
    error_rate_threshold DECIMAL(5, 4) NOT NULL DEFAULT 0.05,
    crash_rate_threshold DECIMAL(5, 4) NOT NULL DEFAULT 0.01,
    conversion_rate_threshold DECIMAL(5, 4),
    min_sample_size INTEGER NOT NULL DEFAULT 100,
    auto_rollback BOOLEAN NOT NULL DEFAULT TRUE,
    rollback_on_anomaly BOOLEAN NOT NULL DEFAULT TRUE,
    pause_on_anomaly BOOLEAN NOT NULL DEFAULT TRUE,
    notify_on_increment BOOLEAN NOT NULL DEFAULT TRUE,
    last_increment_at BIGINT,
    completed_at BIGINT,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    tenant_id VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_rollout_config_flag ON smart_rollout_configs (flag_id);
CREATE INDEX IF NOT EXISTS idx_rollout_config_segment ON smart_rollout_configs (segment_id);
CREATE INDEX IF NOT EXISTS idx_rollout_config_tenant ON smart_rollout_configs (tenant_id);
CREATE UNIQUE INDEX IF NOT EXISTS smart_rollout_unique ON smart_rollout_configs (flag_id, segment_id);

CREATE TABLE IF NOT EXISTS smart_rollout_history (
    id SERIAL PRIMARY KEY,
    rollout_config_id INTEGER NOT NULL REFERENCES smart_rollout_configs(id) ON DELETE CASCADE,
    flag_id INTEGER NOT NULL,
    segment_id INTEGER NOT NULL,
    previous_percent INTEGER NOT NULL,
    new_percent INTEGER NOT NULL,
    reason TEXT NOT NULL,
    success_rate DECIMAL(5, 4),
    error_rate DECIMAL(5, 4),
    sample_size INTEGER,
    "timestamp" BIGINT NOT NULL,
    tenant_id VARCHAR(255),
    created_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_rollout_history_config ON smart_rollout_history (rollout_config_id);
CREATE INDEX IF NOT EXISTS idx_rollout_history_flag ON smart_rollout_history (flag_id);
CREATE INDEX IF NOT EXISTS idx_rollout_history_segment ON smart_rollout_history (segment_id);
CREATE INDEX IF NOT EXISTS idx_rollout_history_timestamp ON smart_rollout_history ("timestamp");
CREATE INDEX IF NOT EXISTS idx_rollout_history_tenant ON smart_rollout_history (tenant_id);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT,
    "timestamp" BIGINT NOT NULL,
    actor VARCHAR(255) NOT NULL,
    action VARCHAR(100) NOT NULL,
    resource VARCHAR(255) NOT NULL,
    details_json TEXT
);
CREATE INDEX IF NOT EXISTS idx_audit_tenant ON audit_logs (tenant_id);
CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON audit_logs ("timestamp");

CREATE TABLE IF NOT EXISTS change_requests (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT,
    flag_id INTEGER NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    changes_json TEXT NOT NULL,
    approved_by VARCHAR(255),
    approved_at BIGINT,
    created_at BIGINT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_change_request_tenant ON change_requests (tenant_id);
CREATE INDEX IF NOT EXISTS idx_change_request_flag ON change_requests (flag_id);
CREATE INDEX IF NOT EXISTS idx_change_request_created ON change_requests (created_at);

CREATE TABLE IF NOT EXISTS projects (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    key VARCHAR(64) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_project_tenant ON projects (tenant_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_project_tenant_key ON projects (tenant_id, key);

CREATE TABLE IF NOT EXISTS applications (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    key VARCHAR(64) NOT NULL,
    platform VARCHAR(32) NOT NULL DEFAULT 'web'
);
CREATE INDEX IF NOT EXISTS idx_app_project ON applications (project_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_app_project_key ON applications (project_id, key);

CREATE TABLE IF NOT EXISTS instances (
    id BIGSERIAL PRIMARY KEY,
    application_id BIGINT NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    environment_id BIGINT NOT NULL REFERENCES environments(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_instance_app ON instances (application_id);
CREATE INDEX IF NOT EXISTS idx_instance_env ON instances (environment_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_instance_app_env ON instances (application_id, environment_id);
