-- Minute buckets for O(1)-ish aggregation under high ingest concurrency.
-- tenant_key '' and variant_key -1 mean NULL on the raw metric row.
CREATE TABLE IF NOT EXISTS metric_agg_buckets (
    flag_id INTEGER NOT NULL,
    metric_type VARCHAR(50) NOT NULL,
    tenant_key VARCHAR(255) NOT NULL DEFAULT '',
    variant_key INTEGER NOT NULL DEFAULT -1,
    bucket_start_ms BIGINT NOT NULL,
    flag_key VARCHAR(64) NOT NULL DEFAULT '',
    cnt BIGINT NOT NULL DEFAULT 0,
    sum_v DOUBLE PRECISION NOT NULL DEFAULT 0,
    sum_sq DOUBLE PRECISION NOT NULL DEFAULT 0,
    min_v DOUBLE PRECISION NOT NULL,
    max_v DOUBLE PRECISION NOT NULL,
    PRIMARY KEY (flag_id, metric_type, tenant_key, variant_key, bucket_start_ms)
);

CREATE INDEX IF NOT EXISTS metric_agg_buckets_flag_type_bucket
    ON metric_agg_buckets (flag_id, metric_type, tenant_key, bucket_start_ms);
