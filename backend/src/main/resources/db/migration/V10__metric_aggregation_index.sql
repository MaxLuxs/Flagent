CREATE INDEX IF NOT EXISTS metric_data_points_flag_type_timestamp
    ON metric_data_points (flag_id, metric_type, "timestamp");
