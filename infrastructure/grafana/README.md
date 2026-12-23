# Grafana Dashboards for Flagent

Ready-to-use Grafana dashboards for monitoring AI-Powered Rollouts.

## Quick Start

### 1. Start Grafana

```bash
# From the repository root, with the rest of the stack
export POSTGRES_PASSWORD='replace-with-a-db-password'
export FLAGENT_ADMIN_PASSWORD='replace-with-a-strong-password'
export FLAGENT_JWT_AUTH_SECRET='replace-with-a-unique-secret-32chars-min'
export GRAFANA_ADMIN_PASSWORD='replace-with-a-grafana-password'
docker compose --profile grafana up -d

# Or the Grafana-only file, from infrastructure/, on the existing flagent-network
cd infrastructure
docker compose -f grafana/docker-compose.grafana.yml up -d
```

Grafana listens on http://localhost:3000. The provisioned dashboards are Evaluations, Metrics Overview, and Anomaly Alerts.

### 2. Open Grafana

```
URL: http://localhost:3000
Username: admin (or GRAFANA_ADMIN_USER)
Password: the value of GRAFANA_ADMIN_PASSWORD
```

### 3. Configure Data Source

Grafana auto-configures PostgreSQL data source via provisioning.

**Manual setup (if needed):**
1. Configuration → Data Sources → Add data source
2. Select PostgreSQL
3. Settings:
   - Host: `postgres:5432` (or `localhost:5432` for local)
   - Database: `flagent`
   - User: `flagent`
   - Password: `flagent`
   - SSL Mode: `disable`
4. Save & Test

## Dashboards

### 0. Flagent - Evaluations

**UID:** `flagent-evaluations`

Reads `evaluation_events` joined to `flags.key`. Panels: evaluations in the last hour, distinct flags, distinct clients, evaluations by flag, top flags.

### 1. Flagent - Metrics Overview

**UID:** `flagent-metrics`

**Panels:**
1. **Success Rate by Flag** - success rate trend per flag
2. **Error Rate by Flag** - error rate trend (threshold: 5%)
3. **Latency by Flag** - avg, p95, max latency (threshold: 1000ms)
4. **Top 10 Flags by Metric Volume** - most active flags
5. **Unresolved Anomalies** - gauge (last hour)
6. **Active Smart Rollouts** - gauge
7. **Total Metrics** - counter (last hour)
8. **Active Flags** - distinct flags (last hour)

**Time Range:** Last 6 hours (default)
**Refresh:** 30 seconds

**Variables:**
- None (can add `$flag_id` for filtering)

**Alerts:**
- High Error Rate (>5%)
- High Latency (>1000ms)

### 2. Flagent - Anomaly Alerts

**UID:** `flagent-anomalies`

**Panels:**
1. **Anomalies by Severity** - pie chart (CRITICAL/HIGH/MEDIUM/LOW)
2. **Anomalies by Type** - donut chart (type distribution)
3. **Anomaly Detection Timeline** - stacked bar chart over time
4. **Recent Anomaly Alerts** - table with last 100 alerts
5. **Critical Anomalies (Unresolved)** - gauge
6. **Actions Taken** - pie chart (action distribution)
7. **Resolution Rate** - gauge (resolved / total)

**Time Range:** Last 24 hours (default)
**Refresh:** 30 seconds

**Table Columns:**
- Flag - flag with anomaly
- Type - anomaly type
- Severity - criticality (color-coded)
- Message - description
- Action - action taken (FLAG_DISABLED, ROLLOUT_PAUSED, etc.)
- Status - OPEN/RESOLVED (color-coded)
- Detected - timestamp (relative time)

## Queries

### Metrics Queries

**Success Rate:**
```sql
SELECT
  to_timestamp((timestamp / 300000) * 300) AS time,
  flag_key,
  AVG(metric_value) AS value
FROM metric_data_points
WHERE metric_type = 'SUCCESS_RATE'
  AND timestamp >= extract(epoch from now() - interval '$__range')::bigint * 1000
GROUP BY time, flag_key
ORDER BY time
```

**Error Rate:**
```sql
SELECT
  to_timestamp((timestamp / 300000) * 300) AS time,
  flag_key,
  AVG(metric_value) AS value
FROM metric_data_points
WHERE metric_type = 'ERROR_RATE'
  AND timestamp >= extract(epoch from now() - interval '$__range')::bigint * 1000
GROUP BY time, flag_key
ORDER BY time
```

**Latency (p95):**
```sql
SELECT
  to_timestamp((timestamp / 300000) * 300) AS time,
  flag_key,
  percentile_cont(0.95) WITHIN GROUP (ORDER BY metric_value) AS p95
FROM metric_data_points
WHERE metric_type = 'LATENCY_MS'
  AND timestamp >= extract(epoch from now() - interval '$__range')::bigint * 1000
GROUP BY time, flag_key
ORDER BY time
```

### Anomaly Queries

**By Severity:**
```sql
SELECT
  severity,
  COUNT(*) AS count
FROM anomaly_alerts
WHERE detected_at >= extract(epoch from now() - interval '$__range')::bigint * 1000
GROUP BY severity
ORDER BY
  CASE severity
    WHEN 'CRITICAL' THEN 1
    WHEN 'HIGH' THEN 2
    WHEN 'MEDIUM' THEN 3
    WHEN 'LOW' THEN 4
  END
```

**Timeline:**
```sql
SELECT
  date_trunc('hour', to_timestamp(detected_at / 1000.0)) AS time,
  severity,
  COUNT(*) AS value
FROM anomaly_alerts
WHERE detected_at >= extract(epoch from now() - interval '$__range')::bigint * 1000
GROUP BY time, severity
ORDER BY time
```

## Customization

### Add Variable for Filtering

1. Dashboard Settings → Variables → Add variable
2. Settings:
   - Name: `flag_id`
   - Type: Query
   - Data source: Flagent Postgres
   - Query: `SELECT DISTINCT flag_id FROM metric_data_points ORDER BY flag_id`
3. Save

4. Update queries:
```sql
WHERE flag_id = $flag_id
```

### Add Alert Rule

1. Edit panel → Alert tab
2. Create alert rule
3. Condition:
   - WHEN `avg()` OF `query(A, 5m, now)`
   - IS ABOVE `0.05` (5% error rate)
4. Notification channel: Slack/Email

### Export Dashboard

```bash
# Export dashboard JSON
curl -H "Authorization: Bearer <api-key>" \
  http://localhost:3000/api/dashboards/uid/flagent-metrics \
  | jq '.dashboard' > my-dashboard.json

# Import dashboard
curl -X POST -H "Authorization: Bearer <api-key>" \
  -H "Content-Type: application/json" \
  -d @my-dashboard.json \
  http://localhost:3000/api/dashboards/db
```

## Troubleshooting

### Dashboard Not Loading

**Cause:** Data source not configured

**Solution:**
```bash
# Check data source
curl http://localhost:3000/api/datasources

# Test connection
curl -X POST http://localhost:3000/api/datasources/<id>/health
```

### Queries Return Empty Results

**Cause:** No data in tables

**Solution:**
```sql
-- Check if data exists
SELECT COUNT(*) FROM metric_data_points;
SELECT COUNT(*) FROM anomaly_alerts;

-- Submit test metrics
curl -X POST http://localhost:8000/api/v1/metrics \
  -H "Content-Type: application/json" \
  -d '{
    "flagId": 1,
    "flagKey": "test_flag",
    "metricType": "SUCCESS_RATE",
    "metricValue": 0.95,
    "timestamp": '$(date +%s000)'
  }'
```

### PostgreSQL Connection Failed

**Cause:** Wrong credentials or host

**Solution:**
```bash
# Check connection from Grafana container
docker exec -it flagent-grafana sh
apk add postgresql-client
psql -h postgres -U flagent -d flagent -c "SELECT 1"

# Update data source if needed
# Configuration → Data Sources → Flagent Postgres → Edit
```

### Charts stay empty after provision

The shipped dashboards use plain Postgres (`to_timestamp` and `date_trunc`). They do not need TimescaleDB. Check that the datasource uid is `flagent-postgres` and that `evaluation_events` or `metric_data_points` has rows.

## Best Practices

1. **Regular refresh** - set dashboard refresh to 30s-1min for real-time monitoring
2. **Alert thresholds** - configure alerts for critical metrics
3. **Data retention** - purge old metrics (>90 days)
4. **Snapshot backups** - periodically save dashboard JSON
5. **Access control** - restrict access to production dashboards

## Advanced Features

### Template Variables

Add variables for dynamic filtering:

**Flag Filter:**
```sql
SELECT DISTINCT flag_key FROM metric_data_points ORDER BY flag_key
```

**Time Range Picker:**
- Use built-in `$__timeFrom()` and `$__timeTo()` functions

**Environment Filter:**
```sql
SELECT DISTINCT environment FROM flags ORDER BY environment
```

### Annotations

Display deployment events on charts:

```sql
SELECT
  to_timestamp(created_at / 1000) AS time,
  'Deployment' AS title,
  version AS text
FROM deployments
WHERE created_at >= extract(epoch from $__timeFrom())::bigint * 1000
  AND created_at <= extract(epoch from $__timeTo())::bigint * 1000
ORDER BY time
```

### Dashboard Links

Link dashboards together:
1. Dashboard Settings → Links → Add dashboard link
2. Specify target dashboard UID
3. Include time range & variables

## Resources

- [Grafana Documentation](https://grafana.com/docs/)
- [PostgreSQL Data Source](https://grafana.com/docs/grafana/latest/datasources/postgres/)
- [Dashboard Best Practices](https://grafana.com/docs/grafana/latest/best-practices/)
- [Alerting Guide](https://grafana.com/docs/grafana/latest/alerting/)
