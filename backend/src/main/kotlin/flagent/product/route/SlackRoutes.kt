package flagent.product.route

import flagent.api.constants.ApiConstants
import flagent.middleware.withManagementAuth
import flagent.product.config.EnterpriseConfig
import flagent.product.service.SlackNotificationService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("SlackRoutes")

@Serializable
data class SlackStatusResponse(
    val enabled: Boolean,
    val configured: Boolean
)

@Serializable
data class SlackTestResponse(
    val success: Boolean,
    val message: String? = null,
    val error: String? = null
)

fun Routing.configureSlackRoutes(slackNotificationService: SlackNotificationService?) {
    route(ApiConstants.API_BASE_PATH) {
      withManagementAuth {
        get("/slack/status") {
            val enabled = EnterpriseConfig.slackEnabled
            val configured = EnterpriseConfig.slackWebhookUrl.isNotBlank()
            call.respond(HttpStatusCode.OK, SlackStatusResponse(enabled = enabled, configured = configured))
        }

        post("/slack/test") {
            if (slackNotificationService == null) {
                call.respond(HttpStatusCode.OK, SlackTestResponse(success = false, error = "Slack not configured"))
                return@post
            }
            try {
                val success = slackNotificationService.sendTestNotification()
                if (success) {
                    call.respond(HttpStatusCode.OK, SlackTestResponse(success = true, message = "Test notification sent"))
                } else {
                    call.respond(HttpStatusCode.OK, SlackTestResponse(success = false, error = "Slack webhook not configured"))
                }
            } catch (e: Exception) {
                logger.error("Failed to send Slack test notification", e)
                call.respond(HttpStatusCode.OK, SlackTestResponse(success = false, error = e.message ?: "Failed to send"))
            }
        }
      }
    }
}
