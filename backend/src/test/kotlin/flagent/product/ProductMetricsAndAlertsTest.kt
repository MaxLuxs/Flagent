package flagent.product

import flagent.application.EnterpriseBackendContextImpl
import flagent.product.domain.entity.AnomalyAlert
import flagent.product.domain.entity.MetricDataPoint
import flagent.product.repository.impl.AnomalyAlertRepository
import flagent.product.repository.impl.MetricsRepository
import flagent.product.repository.tables.AnomalyAlerts
import flagent.product.repository.tables.MetricAggBuckets
import flagent.product.repository.tables.MetricDataPoints
import flagent.repository.Database
import flagent.test.PostgresTestcontainerExtension
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@ExtendWith(PostgresTestcontainerExtension::class)
class ProductMetricsAndAlertsTest {

    private val context = EnterpriseBackendContextImpl()
    private lateinit var metrics: MetricsRepository
    private lateinit var alerts: AnomalyAlertRepository

    @BeforeTest
    fun setup() {
        transaction(Database.getDatabase()) {
            SchemaUtils.createMissingTablesAndColumns(MetricDataPoints, MetricAggBuckets, AnomalyAlerts)
        }
        metrics = MetricsRepository(context)
        alerts = AnomalyAlertRepository(context)
    }

    @AfterTest
    fun cleanup() {
        try {
            transaction(Database.getDatabase()) {
                SchemaUtils.drop(MetricAggBuckets, MetricDataPoints, AnomalyAlerts)
            }
        } catch (_: Exception) {
        }
    }

    @Test
    fun aggregationIncludesVariantMetricsWhenVariantIsOmitted() = runBlocking {
        val now = 1_700_000_000_000L
        metrics.save(metric(variantId = 1, value = 0.9, timestamp = now))
        metrics.save(metric(variantId = 2, value = 0.8, timestamp = now + 1))

        val all = metrics.getAggregation(1, MetricDataPoint.MetricType.SUCCESS_RATE, now - 1, now + 10)
        assertNotNull(all)
        assertEquals(2, all.count)
        assertEquals(0.85, all.avgValue, 0.0001)

        val variant = metrics.getAggregation(1, MetricDataPoint.MetricType.SUCCESS_RATE, now - 1, now + 10, variantId = 1)
        assertNotNull(variant)
        assertEquals(1, variant.count)
        assertEquals(0.9, variant.avgValue, 0.0001)

        val listed = metrics.findByFlagId(1, now - 1, now + 10)
        assertEquals(2, listed.size)
    }

    @Test
    fun saveBatchAssignsIdsAndKeepsRowsQueryable() = runBlocking {
        val now = 1_700_000_000_100L
        val saved = metrics.saveBatch(
            listOf(
                metric(variantId = 1, value = 0.91, timestamp = now),
                metric(variantId = 2, value = 0.82, timestamp = now + 1)
            )
        )
        assertEquals(2, saved.size)
        assertTrue(saved.all { it.id > 0 })
        assertTrue(saved[0].id != saved[1].id)

        val listed = metrics.findByFlagId(1, now - 1, now + 10)
        assertEquals(2, listed.size)
        val agg = metrics.getAggregation(1, MetricDataPoint.MetricType.SUCCESS_RATE, now - 1, now + 10)
        assertNotNull(agg)
        assertEquals(2, agg.count)
    }

    @Test
    fun severalAlertsForOneFlagCanBeSavedAndResolved() = runBlocking {
        val first = alerts.saveAlert(alert("SUCCESS_RATE drop"))
        val second = alerts.saveAlert(alert("ERROR_RATE spike"))
        assertTrue(first.id > 0)
        assertTrue(second.id > 0)
        assertTrue(first.id != second.id)

        val resolvedFirst = alerts.markResolved(first.id, null)
        val resolvedSecond = alerts.markResolved(second.id, null)
        assertNotNull(resolvedFirst)
        assertNotNull(resolvedSecond)
        assertTrue(resolvedFirst.resolved)
        assertTrue(resolvedSecond.resolved)
        assertEquals(2, alerts.findAlertsByFlagId(1, resolved = true, limit = 10).size)
    }

    private fun metric(variantId: Int, value: Double, timestamp: Long) = MetricDataPoint(
        flagId = 1,
        flagKey = "checkout",
        segmentId = null,
        variantId = variantId,
        variantKey = "v$variantId",
        metricType = MetricDataPoint.MetricType.SUCCESS_RATE,
        metricValue = value,
        timestamp = timestamp,
        entityId = "user",
        tenantId = null
    )

    private fun alert(message: String) = AnomalyAlert(
        flagId = 1,
        flagKey = "checkout",
        variantId = null,
        variantKey = null,
        anomalyType = AnomalyAlert.AnomalyType.LOW_SUCCESS_RATE,
        severity = AnomalyAlert.Severity.HIGH,
        detectedAt = System.currentTimeMillis(),
        metricType = MetricDataPoint.MetricType.SUCCESS_RATE,
        metricValue = 0.5,
        expectedValue = 0.95,
        zScore = 3.2,
        message = message
    )
}
