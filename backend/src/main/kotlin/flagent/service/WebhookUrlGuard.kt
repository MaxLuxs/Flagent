package flagent.service

import flagent.config.AppConfig
import java.net.InetAddress
import java.net.URI

object WebhookUrlGuard {
    fun blockedReason(
        url: String,
        resolveDns: Boolean,
        allowedHosts: List<String> = AppConfig.webhookAllowedHosts
    ): String? {
        val uri = runCatching { URI(url.trim()) }.getOrNull()
            ?: return "Webhook URL is not allowed"
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return "Webhook URL is not allowed"
        }
        val host = uri.host?.trim()?.removePrefix("[")?.removeSuffix("]")?.lowercase()
            ?: return "Webhook URL is not allowed"
        if (host.isBlank()) return "Webhook URL is not allowed"
        if (host in allowedHosts.map { it.lowercase() }) return null
        if (isBlockedHostname(host)) return "Webhook URL is not allowed"
        if (looksLikeIp(host)) {
            val address = runCatching { InetAddress.getByName(host) }.getOrNull()
                ?: return "Webhook URL is not allowed"
            if (isBlockedAddress(address)) return "Webhook URL is not allowed"
            return null
        }
        if (!resolveDns) return null
        val addresses = runCatching { InetAddress.getAllByName(host) }.getOrNull()
            ?: return "Webhook URL is not allowed"
        if (addresses.any { isBlockedAddress(it) }) return "Webhook URL is not allowed"
        return null
    }

    private fun isBlockedHostname(host: String): Boolean {
        return host == "localhost" ||
            host.endsWith(".localhost") ||
            host == "metadata" ||
            host == "metadata.google.internal" ||
            host == "metadata.goog" ||
            host == "instance-data"
    }

    private fun looksLikeIp(host: String): Boolean {
        if (host.contains(':')) return true
        if (host.startsWith("0x")) return true
        return host.all { it.isDigit() || it == '.' }
    }

    private fun isBlockedAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return true
        }
        val bytes = address.address
        if (bytes.size == 16) {
            val first = bytes[0].toInt() and 0xff
            if (first == 0xfc || first == 0xfd) return true
            if (bytes.copyOfRange(0, 10).all { it == 0.toByte() } &&
                bytes[10] == 0xff.toByte() &&
                bytes[11] == 0xff.toByte()
            ) {
                val mapped = InetAddress.getByAddress(bytes.copyOfRange(12, 16))
                return isBlockedAddress(mapped)
            }
        }
        return false
    }
}
