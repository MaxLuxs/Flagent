package com.flagent.enhanced.realtime

import io.ktor.client.HttpClient
import io.ktor.client.plugins.sse.sse
import io.ktor.client.request.get
import io.ktor.sse.ServerSentEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mu.KotlinLogging

private val logger = KotlinLogging.logger {}

class RealtimeClient(
    private val httpClient: HttpClient,
    private val baseUrl: String,
    private val config: RealtimeConfig = RealtimeConfig()
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var connectionJob: Job? = null
    private var connectionEpoch = 0

    private val _events = MutableSharedFlow<FlagUpdateEvent>(
        replay = 0,
        extraBufferCapacity = 100
    )
    val events: SharedFlow<FlagUpdateEvent> = _events.asSharedFlow()

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }

    fun connect(
        flagKeys: List<String>? = null,
        flagIDs: List<Long>? = null
    ) {
        if (connectionJob?.isActive == true) {
            logger.warn { "Already connected to realtime updates" }
            return
        }
        val epoch = ++connectionEpoch
        connectionJob = scope.launch {
            var reconnectAttempt = 0
            while (isActive && connectionEpoch == epoch) {
                try {
                    publish(epoch, ConnectionStatus.Connecting)
                    val url = buildString {
                        append("$baseUrl/api/v1/realtime/sse")
                        val params = mutableListOf<String>()
                        flagKeys?.forEach { params.add("flagKey=$it") }
                        flagIDs?.forEach { params.add("flagID=$it") }
                        if (params.isNotEmpty()) append("?${params.joinToString("&")}")
                    }
                    logger.info { "Connecting to SSE: $url" }
                    httpClient.sse(url) {
                        publish(epoch, ConnectionStatus.Connected)
                        reconnectAttempt = 0
                        logger.info { "Connected to realtime updates" }
                        incoming.collect { event -> handleSSEEvent(event) }
                    }
                    publish(epoch, ConnectionStatus.Disconnected)
                    logger.info { "SSE connection closed" }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    if (connectionEpoch != epoch || !isActive) break
                    logger.error(e) { "SSE connection error: ${e.message}" }
                    publish(epoch, ConnectionStatus.Error(e.message ?: "Unknown error"))
                    if (!config.autoReconnect) break
                    val delayMs = config.reconnectDelayMs * (1 shl reconnectAttempt.coerceAtMost(5))
                    reconnectAttempt++
                    logger.info { "Reconnecting in ${delayMs}ms (attempt $reconnectAttempt)..." }
                    delay(delayMs)
                }
            }
        }
    }

    fun disconnect() {
        connectionEpoch++
        connectionJob?.cancel()
        connectionJob = null
        _connectionStatus.value = ConnectionStatus.Disconnected
        logger.info { "Disconnected from realtime updates" }
    }

    private fun publish(epoch: Int, status: ConnectionStatus) {
        if (connectionEpoch != epoch) return
        _connectionStatus.value = status
        if (connectionEpoch != epoch) {
            _connectionStatus.value = ConnectionStatus.Disconnected
        }
    }

    private suspend fun handleSSEEvent(event: ServerSentEvent) {
        try {
            when (event.event) {
                "connection" -> logger.debug { "Connection event: ${event.data}" }
                "flag.created", "flag.updated", "flag.deleted", "flag.toggled",
                "segment.updated", "variant.updated" -> {
                    val flagEvent = json.decodeFromString<FlagUpdateEvent>(event.data ?: return)
                    _events.emit(flagEvent)
                    logger.debug { "Received event: ${flagEvent.type} for flag ${flagEvent.flagKey}" }
                }
                else -> logger.debug { "Unknown event type: ${event.event}" }
            }
        } catch (e: Exception) {
            logger.error(e) { "Failed to parse SSE event: ${event.data}" }
        }
    }

    fun shutdown() {
        disconnect()
        scope.cancel()
    }
}

data class RealtimeConfig(
    val autoReconnect: Boolean = true,
    val reconnectDelayMs: Long = 1000
)

sealed class ConnectionStatus {
    object Disconnected : ConnectionStatus()
    object Connecting : ConnectionStatus()
    object Connected : ConnectionStatus()
    data class Error(val message: String) : ConnectionStatus()
}

@Serializable
data class FlagUpdateEvent(
    val type: String,
    val flagID: Long? = null,
    val flagKey: String? = null,
    val message: String,
    val data: Map<String, String>? = null,
    val timestamp: Long
)
