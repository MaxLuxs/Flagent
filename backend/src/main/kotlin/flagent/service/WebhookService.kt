package flagent.service

import flagent.api.model.FlagResponse
import flagent.domain.entity.Webhook
import flagent.domain.entity.WebhookEvents
import flagent.product.domain.entity.ChangeRequest
import flagent.domain.repository.IFlagRepository
import flagent.domain.repository.IWebhookRepository
import flagent.route.mapper.ResponseMappers.mapFlagToResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mu.KotlinLogging
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private val logger = KotlinLogging.logger {}

/**
 * WebhookService - CRUD for webhooks and async dispatch with retry.
 */
class WebhookService(
    private val webhookRepository: IWebhookRepository,
    private val flagRepository: IFlagRepository? = null,
    private val tenantId: String? = null,
    private val httpClient: HttpClient = HttpClient(CIO) {
        followRedirects = false
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                }
            )
        }
    },
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun create(webhook: Webhook): Webhook {
        requireAllowedUrl(webhook.url)
        return webhookRepository.create(webhook.copy(tenantId = webhook.tenantId ?: tenantId))
    }

    suspend fun findById(id: Int): Webhook? = webhookRepository.findById(id, tenantId)
    suspend fun findAll(): List<Webhook> = webhookRepository.findAll(tenantId)
    suspend fun update(webhook: Webhook): Webhook {
        requireAllowedUrl(webhook.url)
        return webhookRepository.update(webhook)
    }

    private fun requireAllowedUrl(url: String) {
        val reason = WebhookUrlGuard.blockedReason(url, resolveDns = false)
        require(reason == null) { reason ?: "Webhook URL is not allowed" }
    }
    suspend fun delete(id: Int): Boolean = webhookRepository.delete(id, tenantId)

    /**
     * Dispatch webhook event asynchronously (fire-and-forget with retry).
     */
    fun dispatch(event: String, payload: WebhookPayload) {
        scope.launch {
            dispatchSync(event, payload)
        }
    }

    /**
     * Cancel in-flight webhook work. Call before closing the database.
     */
    fun stop() {
        runBlocking {
            scope.cancel()
            scope.coroutineContext.job.join()
        }
        httpClient.close()
    }

    /**
     * Dispatch webhook event synchronously (used in tests and internal flows).
     */
    suspend fun dispatchSync(event: String, payload: WebhookPayload) {
        try {
            val webhooks = webhookRepository.findByEvent(event, tenantId)
            webhooks.forEach { webhook ->
                dispatchToWebhook(webhook, event, payload)
            }
        } catch (e: Exception) {
            logger.warn(e) { "Webhook dispatch failed for event=$event" }
        }
    }

    fun dispatchChangeRequestPending(cr: ChangeRequest) {
        dispatch(
            WebhookEvents.CHANGE_REQUEST_PENDING,
            WebhookPayload(
                event = WebhookEvents.CHANGE_REQUEST_PENDING,
                changeRequestData = WebhookChangeRequestData(
                    id = cr.id,
                    flagId = cr.flagId,
                    createdBy = cr.createdBy,
                    status = cr.status.name
                )
            )
        )
    }

    /**
     * Dispatch flag.created event.
     */
    fun dispatchFlagCreated(flagId: Int) {
        scope.launch {
            try {
                val flag = flagRepository?.findById(flagId) ?: return@launch
                val data = mapFlagToResponse(flag)
                dispatch(
                    WebhookEvents.FLAG_CREATED,
                    WebhookPayload(event = WebhookEvents.FLAG_CREATED, flagData = data)
                )
            } catch (e: Exception) {
                logger.warn(e) { "Failed to dispatch flag.created for flagId=$flagId" }
            }
        }
    }

    /**
     * Dispatch flag.updated event.
     */
    fun dispatchFlagUpdated(flagId: Int) {
        scope.launch {
            try {
                val flag = flagRepository?.findById(flagId) ?: return@launch
                val data = mapFlagToResponse(flag)
                dispatch(
                    WebhookEvents.FLAG_UPDATED,
                    WebhookPayload(event = WebhookEvents.FLAG_UPDATED, flagData = data)
                )
            } catch (e: Exception) {
                logger.warn(e) { "Failed to dispatch flag.updated for flagId=$flagId" }
            }
        }
    }

    /**
     * Dispatch flag.deleted event.
     */
    fun dispatchFlagDeleted(flagId: Int, flagKey: String) {
        val data = WebhookFlagDeletedData(flagId = flagId, flagKey = flagKey, deleted = true)
        dispatch(
            WebhookEvents.FLAG_DELETED,
            WebhookPayload(event = WebhookEvents.FLAG_DELETED, flagDeletedData = data)
        )
    }

    /**
     * Dispatch flag.enabled or flag.disabled event.
     */
    fun dispatchFlagToggled(flagId: Int, enabled: Boolean) {
        scope.launch {
            try {
                val flag = flagRepository?.findById(flagId) ?: return@launch
                val data = mapFlagToResponse(flag)
                val event = if (enabled) WebhookEvents.FLAG_ENABLED else WebhookEvents.FLAG_DISABLED
                dispatch(event, WebhookPayload(event = event, flagData = data))
            } catch (e: Exception) {
                logger.warn(e) { "Failed to dispatch flag toggle for flagId=$flagId" }
            }
        }
    }

    private suspend fun dispatchToWebhook(
        webhook: Webhook,
        event: String,
        payload: WebhookPayload
    ) {
        if (WebhookUrlGuard.blockedReason(webhook.url, resolveDns = true) != null) {
            logger.warn { "Webhook URL blocked: ${webhook.url}" }
            return
        }
        val body = json.encodeToString(payload)
        val retryDelays = listOf(1000L, 5000L, 30000L)
        for ((attempt, delayMs) in retryDelays.withIndex()) {
            try {
                val signature = webhook.secret?.let { secret -> computeHmacSha256(body, secret) }
                httpClient.post(webhook.url) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                    header("X-Flagent-Event", event)
                    header("X-Flagent-Delivery", java.util.UUID.randomUUID().toString())
                    signature?.let { header("X-Flagent-Signature", "sha256=$it") }
                }
                logger.debug { "Webhook delivered: ${webhook.url} event=$event" }
                return
            } catch (e: Exception) {
                logger.warn(e) { "Webhook delivery failed (attempt ${attempt + 1}/${retryDelays.size}): ${webhook.url} - ${e.message}" }
                if (attempt < retryDelays.lastIndex) delay(delayMs)
            }
        }
    }

    private fun computeHmacSha256(message: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return Base64.getEncoder().encodeToString(mac.doFinal(message.toByteArray(Charsets.UTF_8)))
    }
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class WebhookPayload(
    val event: String,
    val timestamp: Long = System.currentTimeMillis(),
    val flagData: FlagResponse? = null,
    val flagDeletedData: WebhookFlagDeletedData? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val changeRequestData: WebhookChangeRequestData? = null
) {
    constructor(event: String, flagData: FlagResponse) : this(
        event,
        System.currentTimeMillis(),
        flagData,
        null
    )

    constructor(event: String, flagDeletedData: WebhookFlagDeletedData) : this(
        event,
        System.currentTimeMillis(),
        null,
        flagDeletedData
    )
}

@Serializable
data class WebhookChangeRequestData(
    val id: Long,
    val flagId: Int,
    val createdBy: String,
    val status: String
)

@Serializable
data class WebhookFlagDeletedData(
    val flagId: Int,
    val flagKey: String,
    val deleted: Boolean = true
)
