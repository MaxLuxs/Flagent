package flagent.product.service

import flagent.product.config.EnterpriseConfig
import flagent.product.domain.entity.AnomalyAlert
import flagent.product.domain.entity.RolloutDecision
import flagent.product.domain.entity.SmartRolloutConfig
import io.ktor.client.*
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import kotlin.math.pow

/**
 * SlackNotificationService - sends Slack notifications for critical events.
 */
class SlackNotificationService(
    private val webhookUrl: String? = EnterpriseConfig.slackWebhookUrl.takeIf { it.isNotBlank() },
    private val enabled: Boolean = EnterpriseConfig.slackEnabled,
    private val channel: String? = EnterpriseConfig.slackChannel,
    private val username: String = "Flagent Alert Bot",
    private val maxRetries: Int = 3,
    private val initialRetryDelayMs: Long = 1000,
    private val maxRetryDelayMs: Long = 10000
) {
    private val logger = LoggerFactory.getLogger(this::class.java)
    private val client = HttpClient(CIO) { expectSuccess = false }
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(Dispatchers.IO)
    private var lastNotificationTime = 0L
    private var notificationCount = 0
    private val rateLimitWindowMs = 60_000L
    private val maxNotificationsPerWindow = 30

    fun sendAnomalyAlert(alert: AnomalyAlert) {
        if (!enabled || webhookUrl.isNullOrBlank()) return
        if (alert.severity != AnomalyAlert.Severity.CRITICAL && alert.severity != AnomalyAlert.Severity.HIGH) return
        scope.launch {
            try {
                sendSlackMessage(buildAnomalyAlertMessage(alert))
                logger.info("Sent anomaly alert to Slack: flag=${alert.flagKey}, severity=${alert.severity}")
            } catch (e: Exception) {
                logger.error("Failed to send anomaly alert to Slack", e)
            }
        }
    }

    fun sendChangeRequestPending(cr: flagent.product.domain.entity.ChangeRequest) {
        if (!enabled || webhookUrl.isNullOrBlank()) return
        scope.launch {
            try {
                sendSlackMessage(
                    SlackMessage(
                        text = "Change request #${cr.id} for flag ${cr.flagId} is waiting for approval",
                        blocks = listOf(
                            SlackBlock(
                                "section",
                                text = SlackText(
                                    "mrkdwn",
                                    "*Change request #${cr.id}* for flag `${cr.flagId}` is waiting for approval.\nCreated by `${cr.createdBy}`."
                                )
                            )
                        ),
                        username = username,
                        channel = channel
                    )
                )
                logger.info("Sent pending change request to Slack: id=${cr.id}, flag=${cr.flagId}")
            } catch (e: Exception) {
                logger.error("Failed to send pending change request to Slack", e)
            }
        }
    }

    fun sendRolloutNotification(config: SmartRolloutConfig, decision: RolloutDecision, flagKey: String) {
        if (!enabled || webhookUrl.isNullOrBlank()) return
        if (decision.action != RolloutDecision.Action.ROLLBACK && decision.action != RolloutDecision.Action.FAIL && !config.notifyOnIncrement) return
        scope.launch {
            try {
                sendSlackMessage(buildRolloutNotificationMessage(config, decision, flagKey))
                logger.info("Sent rollout notification to Slack: flag=$flagKey, action=${decision.action}")
            } catch (e: Exception) {
                logger.error("Failed to send rollout notification to Slack", e)
            }
        }
    }

    suspend fun sendTestNotification(): Boolean {
        if (!enabled || webhookUrl.isNullOrBlank()) {
            logger.warn("Slack notifications disabled")
            return false
        }
        return try {
            val message = SlackMessage(
                text = "Test notification from Flagent",
                blocks = listOf(
                    SlackBlock("section", text = SlackText("mrkdwn", "*Flagent Alert Bot* is configured correctly!"))
                ),
                username = username,
                channel = channel
            )
            sendSlackMessage(message)
            true
        } catch (e: Exception) {
            logger.error("Failed to send test notification to Slack", e)
            false
        }
    }

    private fun buildAnomalyAlertMessage(alert: AnomalyAlert): SlackMessage {
        val emoji = when (alert.severity) {
            AnomalyAlert.Severity.CRITICAL -> ":rotating_light:"
            AnomalyAlert.Severity.HIGH -> ":warning:"
            AnomalyAlert.Severity.MEDIUM -> ":exclamation:"
            AnomalyAlert.Severity.LOW -> ":information_source:"
        }
        val color = when (alert.severity) {
            AnomalyAlert.Severity.CRITICAL -> "#ff0000"
            AnomalyAlert.Severity.HIGH -> "#ff9900"
            AnomalyAlert.Severity.MEDIUM -> "#ffcc00"
            AnomalyAlert.Severity.LOW -> "#3399ff"
        }
        return SlackMessage(
            text = "$emoji *${alert.severity} Anomaly Detected* in flag `${alert.flagKey}`",
            blocks = listOf(
                SlackBlock("header", text = SlackText("plain_text", "$emoji ${alert.severity} Anomaly Detected", emoji = true)),
                SlackBlock("section", fields = listOf(
                    SlackText("mrkdwn", "*Flag:*\n`${alert.flagKey}`"),
                    SlackText("mrkdwn", "*Severity:*\n${alert.severity.name}")
                ))
            ),
            attachments = listOf(SlackAttachment(color, listOf(
                SlackAttachmentField("Current Value", String.format("%.4f", alert.metricValue), true),
                SlackAttachmentField("Expected Value", String.format("%.4f", alert.expectedValue), true)
            ))),
            username = username,
            channel = channel
        )
    }

    private fun buildRolloutNotificationMessage(config: SmartRolloutConfig, decision: RolloutDecision, flagKey: String): SlackMessage {
        val title = when (decision.action) {
            RolloutDecision.Action.INCREMENT -> "Rollout Incremented"
            RolloutDecision.Action.ROLLBACK -> "Rollout Rolled Back"
            RolloutDecision.Action.FAIL -> "Rollout Failed"
            RolloutDecision.Action.COMPLETE -> "Rollout Completed"
            RolloutDecision.Action.PAUSE -> "Rollout Paused"
        }
        val color = when (decision.action) {
            RolloutDecision.Action.INCREMENT -> "#00ff00"
            RolloutDecision.Action.COMPLETE -> "#00cc00"
            RolloutDecision.Action.PAUSE -> "#ffcc00"
            RolloutDecision.Action.ROLLBACK -> "#ff9900"
            RolloutDecision.Action.FAIL -> "#ff0000"
        }
        return SlackMessage(
            text = "*$title* for flag `$flagKey`",
            blocks = listOf(
                SlackBlock("header", text = SlackText("plain_text", title, emoji = true)),
                SlackBlock("section", fields = listOf(
                    SlackText("mrkdwn", "*Flag:*\n`$flagKey`"),
                    SlackText("mrkdwn", "*Action:*\n${decision.action.name}"),
                    SlackText("mrkdwn", "*Current:*\n${config.currentRolloutPercent}%"),
                    SlackText("mrkdwn", "*New:*\n${decision.newRolloutPercent ?: config.currentRolloutPercent}%")
                )),
                SlackBlock("section", text = SlackText("mrkdwn", "*Reason:*\n${decision.reason}"))
            ),
            attachments = listOf(SlackAttachment(color, listOf(
                SlackAttachmentField("Confidence", String.format("%.1f%%", decision.confidence * 100), true),
                SlackAttachmentField("Target", "${config.targetRolloutPercent}%", true)
            ))),
            username = username,
            channel = channel
        )
    }

    private suspend fun sendSlackMessage(message: SlackMessage) {
        if (webhookUrl.isNullOrBlank()) throw IllegalStateException("Slack webhook URL not configured")
        if (!checkRateLimit()) {
            logger.warn("Slack rate limit exceeded, dropping notification")
            return
        }
        var lastException: Exception? = null
        for (attempt in 0..maxRetries) {
            try {
                val response = client.post(webhookUrl) {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(SlackMessage.serializer(), message))
                }
                if (response.status.isSuccess()) return
                if (response.status == HttpStatusCode.TooManyRequests) {
                    delay((response.headers["Retry-After"]?.toLongOrNull() ?: 60) * 1000)
                    continue
                }
                if (response.status.value in 400..499) throw Exception("Slack API returned ${response.status}: ${response.bodyAsText()}")
                lastException = Exception("Slack API returned ${response.status}: ${response.bodyAsText()}")
            } catch (e: Exception) {
                lastException = e
            }
            if (attempt < maxRetries) delay((initialRetryDelayMs * 2.0.pow(attempt)).toLong().coerceAtMost(maxRetryDelayMs))
        }
        throw lastException ?: Exception("Unknown error sending Slack notification")
    }

    private fun checkRateLimit(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastNotificationTime > rateLimitWindowMs) {
            notificationCount = 0
            lastNotificationTime = now
        }
        if (notificationCount >= maxNotificationsPerWindow) return false
        notificationCount++
        return true
    }

    fun close() { client.close() }
}

@Serializable
data class SlackMessage(
    val text: String,
    val blocks: List<SlackBlock>? = null,
    val attachments: List<SlackAttachment>? = null,
    val username: String? = null,
    val channel: String? = null
)

@Serializable
data class SlackBlock(
    val type: String,
    val text: SlackText? = null,
    val fields: List<SlackText>? = null
)

@Serializable
data class SlackText(
    val type: String,
    val text: String,
    val emoji: Boolean? = null
)

@Serializable
data class SlackAttachment(
    val color: String,
    val fields: List<SlackAttachmentField>? = null
)

@Serializable
data class SlackAttachmentField(
    val title: String,
    val value: String,
    val short: Boolean = false
)
