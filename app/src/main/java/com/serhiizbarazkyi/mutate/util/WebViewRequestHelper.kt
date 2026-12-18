package com.serhiizbarazkyi.mutate.util

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.serhiizbarazkyi.mutate.R
import kotlinx.coroutines.Job
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@Immutable
data class WebViewProxyConfig(
    val proxyType: Int = 0, // 0 = Direct, 1 = HTTP, 2 = SOCKS5
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val proxyUsername: String = "",
    val proxyPassword: String = ""
) {
    val isActive: Boolean
        get() = proxyType in 1..2 && proxyHost.isNotBlank() && proxyPort in 1..65535

    val hasCredentials: Boolean
        get() = proxyUsername.isNotBlank()
}

@Immutable
data class VisualPickerRequest(
    val url: String,
    val title: String,
    val isDesktopMode: Boolean = false,
    val customHeaders: String = "",
    val proxyConfig: WebViewProxyConfig = WebViewProxyConfig(),
    val allowMultiSelect: Boolean = false,
    val initialSelectedSelectors: List<String> = emptyList(),
    val hideQueuedOnAdd: Boolean = true
)

object VisualPickerRequestStore {
    private const val MAX_ENTRIES = 16
    private val requests = object : LinkedHashMap<String, VisualPickerRequest>(MAX_ENTRIES, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, VisualPickerRequest>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun put(request: VisualPickerRequest): String {
        val token = UUID.randomUUID().toString()
        synchronized(requests) {
            requests[token] = request
        }
        return token
    }

    fun get(token: String?): VisualPickerRequest? {
        if (token.isNullOrBlank()) return null
        return synchronized(requests) { requests[token] }
    }

    fun remove(token: String?) {
        if (!token.isNullOrBlank()) {
            synchronized(requests) { requests.remove(token) }
        }
    }
}

object WebViewRequestHelper {

    private val visualPickerActiveCount = AtomicInteger(0)
    private val activeProxyOwner = AtomicReference<Any?>(null)
    private val activeBackgroundJob = AtomicReference<Job?>(null)

    val isVisualPickerActive: Boolean
        get() = visualPickerActiveCount.get() > 0

    fun registerBackgroundFetchJob(job: Job?) {
        activeBackgroundJob.set(job)
    }

    fun clearBackgroundFetchJob(job: Job?) {
        activeBackgroundJob.compareAndSet(job, null)
    }

    fun setVisualPickerActive(active: Boolean) {
        if (active) {
            visualPickerActiveCount.incrementAndGet()
            activeBackgroundJob.getAndSet(null)?.cancel()
        } else {
            visualPickerActiveCount.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
        }
    }

    /**
     * Returns a localized error string resource ID if the configured proxy
     * cannot be safely enforced in WebView, or null if routing is safe.
     */
    fun getProxyRoutingErrorResId(proxy: WebViewProxyConfig): Int? {
        if (!proxy.isActive) return null
        if (proxy.proxyType == 2 && proxy.hasCredentials) {
            return R.string.error_webview_proxy_socks_auth
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            return R.string.error_webview_proxy_unsupported
        }
        return null
    }

    /**
     * Chromium WebView supports HTTP proxy authentication via onReceivedHttpAuthRequest,
     * but does not support RFC 1929 SOCKS5 username/password authentication.
     * Refuse falling back to a direct connection if proxy routing cannot be guaranteed.
     */
    fun canRouteSafely(proxy: WebViewProxyConfig): Boolean =
        getProxyRoutingErrorResId(proxy) == null

    fun applyProxyOverride(
        context: Context,
        proxy: WebViewProxyConfig,
        owner: Any? = null,
        onReady: () -> Unit
    ): Boolean {
        if (!proxy.isActive) {
            onReady()
            return false
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE) || !canRouteSafely(proxy)) {
            return false
        }

        val scheme = if (proxy.proxyType == 2) "socks5" else "http"
        val proxyUrl = "$scheme://${proxy.proxyHost.trim()}:${proxy.proxyPort}"
        val config = ProxyConfig.Builder()
            .addProxyRule(proxyUrl)
            .build()

        activeProxyOwner.set(owner)
        ProxyController.getInstance().setProxyOverride(
            config,
            ContextCompat.getMainExecutor(context.applicationContext)
        ) { onReady() }
        return true
    }

    fun clearProxyOverride(context: Context, owner: Any? = null) {
        if (owner != null) {
            if (!activeProxyOwner.compareAndSet(owner, null)) {
                return
            }
        } else {
            activeProxyOwner.set(null)
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            try {
                ProxyController.getInstance().clearProxyOverride(
                    ContextCompat.getMainExecutor(context.applicationContext)
                ) {}
            } catch (_: Exception) {}
        }
    }

    fun parseCustomHeaders(customHeaders: String): Map<String, String> {
        val headersMap = mutableMapOf<String, String>()
        if (customHeaders.isBlank()) return headersMap

        customHeaders.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isNotBlank() && trimmed.contains(':')) {
                val name = trimmed.substringBefore(':').trim()
                val value = trimmed.substringAfter(':').trim()
                if (name.isNotBlank() && value.isNotBlank()) {
                    headersMap[name] = value
                }
            }
        }
        return headersMap
    }

    fun hasExplicitCookieHeader(customHeaders: String): Boolean =
        parseCustomHeaders(customHeaders).keys.any { it.equals("Cookie", ignoreCase = true) }

    fun escapeJsStringLiteral(value: String): String = buildString(value.length + 8) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\u2028' -> append("\\u2028")
                '\u2029' -> append("\\u2029")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
    }
}