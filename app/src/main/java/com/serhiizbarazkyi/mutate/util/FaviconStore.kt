package com.serhiizbarazkyi.mutate.util

import android.content.Context
import androidx.core.content.edit
import coil.network.HttpException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.nodes.Document
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object FaviconStore {

    private const val PREFS_NAME = "mutate_favicon_urls"
    private const val MAX_STORED_ORIGINS = 500
    private const val MAX_ICON_URL_LENGTH = 2048
    const val MAX_FAVICON_BYTES = 1024 * 1024L // 1 MB

    private const val PERMANENT_FAILURE_TTL_MS = 24L * 60 * 60 * 1000L
    private const val TRANSIENT_FAILURE_TTL_MS = 10L * 60 * 1000L

    private val loadLock = Any()

    @Volatile
    private var isLoaded = false

    private val _urlsFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    private val failedUrls = ConcurrentHashMap<String, Long>()

    fun observeUrls(context: Context): StateFlow<Map<String, String>> {
        ensureLoaded(context.applicationContext)
        return _urlsFlow.asStateFlow()
    }

    private fun ensureLoaded(appContext: Context) {
        if (isLoaded) return
        synchronized(loadLock) {
            if (isLoaded) return
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val loaded = LinkedHashMap<String, String>()
            for ((key, value) in prefs.all) {
                val url = value as? String ?: continue
                if (isSupportedFaviconUrl(url)) {
                    loaded[key] = url
                }
            }
            _urlsFlow.value = loaded
            isLoaded = true
        }
    }

    fun saveFaviconUrl(
        context: Context,
        pageUrl: String,
        iconUrl: String?,
        finalPageUrl: String? = null
    ) {
        val cleanedIcon = iconUrl?.trim().orEmpty()
        if (!isSupportedFaviconUrl(cleanedIcon)) return
        if (!isSafeIconTarget(pageUrl, cleanedIcon)) return
        if (!finalPageUrl.isNullOrBlank() && !isSafeIconTarget(finalPageUrl, cleanedIcon)) return

        val keys = buildSet {
            normalizeOrigin(pageUrl)?.let(::add)
            if (!finalPageUrl.isNullOrBlank()) {
                normalizeOrigin(finalPageUrl)?.let(::add)
            }
        }
        if (keys.isEmpty()) return

        val appContext = context.applicationContext
        ensureLoaded(appContext)
        failedUrls.remove(cleanedIcon)

        synchronized(loadLock) {
            val current = _urlsFlow.value
            val needsUpdate = keys.any { current[it] != cleanedIcon }
            if (!needsUpdate) return

            val updated = LinkedHashMap<String, String>(current)
            val removedKeys = mutableListOf<String>()
            keys.forEach { key ->
                updated.remove(key)
                updated[key] = cleanedIcon
            }
            while (updated.size > MAX_STORED_ORIGINS) {
                val eldestKey = updated.entries.firstOrNull()?.key ?: break
                updated.remove(eldestKey)
                removedKeys.add(eldestKey)
            }
            _urlsFlow.value = updated

            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                removedKeys.forEach(::remove)
                keys.forEach { key -> putString(key, cleanedIcon) }
            }
        }
    }

    fun isTemporarilyFailed(iconUrl: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val expiresAt = failedUrls[iconUrl] ?: return false
        if (nowMs >= expiresAt) {
            failedUrls.remove(iconUrl, expiresAt)
            return false
        }
        return true
    }

    fun markFailed(
        iconUrl: String,
        throwable: Throwable?,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val isPermanent = when (throwable) {
            is HttpException -> throwable.response.code in setOf(400, 403, 404, 410, 414, 415)
            is java.io.IOException -> false
            null -> false
            else -> true
        }
        val ttl = if (isPermanent) PERMANENT_FAILURE_TTL_MS else TRANSIENT_FAILURE_TTL_MS
        if (failedUrls.size > 512) {
            failedUrls.entries.removeIf { nowMs >= it.value }
        }
        failedUrls[iconUrl] = nowMs + ttl
    }

    fun normalizeOrigin(rawUrl: String): String? {
        val httpUrl = rawUrl.trim().toHttpUrlOrNull() ?: return null
        if (httpUrl.scheme != "http" && httpUrl.scheme != "https") return null
        val isDefaultPort = (httpUrl.scheme == "https" && httpUrl.port == 443) ||
                (httpUrl.scheme == "http" && httpUrl.port == 80)
        return if (isDefaultPort) {
            "${httpUrl.scheme}://${httpUrl.host}".lowercase(Locale.ROOT)
        } else {
            "${httpUrl.scheme}://${httpUrl.host}:${httpUrl.port}".lowercase(Locale.ROOT)
        }
    }

    fun buildDefaultFaviconUrl(pageUrl: String): String? {
        val origin = normalizeOrigin(pageUrl) ?: return null
        return "$origin/favicon.ico"
    }

    fun isLoopbackHost(urlOrHost: String): Boolean {
        val host = LocalNetworkHelper.extractHost(urlOrHost).lowercase(Locale.ROOT)
        return host == "localhost" ||
                host.startsWith("127.") ||
                host == "::1" ||
                host == "0:0:0:0:0:0:0:1"
    }

    fun isLocalOrLoopbackHost(urlOrHost: String): Boolean =
        LocalNetworkHelper.isLocalNetworkHost(urlOrHost) || isLoopbackHost(urlOrHost)

    fun isSafeIconTarget(pageUrl: String, iconUrl: String): Boolean =
        isLocalOrLoopbackHost(pageUrl) || !isLocalOrLoopbackHost(iconUrl)

    fun isSupportedFaviconUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_ICON_URL_LENGTH) return false
        val lower = trimmed.lowercase(Locale.ROOT)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        val parsed = trimmed.toHttpUrlOrNull() ?: return false
        if (parsed.scheme != "http" && parsed.scheme != "https") return false
        val path = parsed.encodedPath.lowercase(Locale.ROOT)
        return !path.endsWith(".svg") && !path.endsWith(".svgz")
    }

    fun extractFaviconUrlFromDocument(doc: Document, baseUrl: String): String? {
        val baseHttpUrl = baseUrl.trim().toHttpUrlOrNull()
        val links = doc.select("link[rel][href]")
        if (links.isEmpty()) return null

        var bestUrl: String? = null
        var bestScore = Int.MIN_VALUE

        for (element in links) {
            val relTokens = element.attr("rel")
                .lowercase(Locale.ROOT)
                .split(Regex("""\s+"""))
                .filter { it.isNotEmpty() }
                .toSet()

            val isStandardIcon = "icon" in relTokens
            val isAppleTouchIcon = "apple-touch-icon" in relTokens ||
                    "apple-touch-icon-precomposed" in relTokens
            if (!isStandardIcon && !isAppleTouchIcon) continue

            val typeAttr = element.attr("type").lowercase(Locale.ROOT)
            if (typeAttr.contains("svg")) continue

            val rawHref = element.attr("href").trim()
            if (rawHref.isEmpty()) continue
            val lowerHref = rawHref.lowercase(Locale.ROOT)
            if (lowerHref.startsWith("data:") ||
                lowerHref.startsWith("javascript:") ||
                lowerHref.startsWith("blob:") ||
                lowerHref.startsWith("file:")
            ) {
                continue
            }

            val resolvedUrl = element.attr("abs:href").trim().takeIf { it.isNotEmpty() }
                ?: baseHttpUrl?.resolve(rawHref)?.toString()
                ?: continue

            if (!isSupportedFaviconUrl(resolvedUrl)) continue
            if (!isSafeIconTarget(baseUrl, resolvedUrl)) continue

            val score = scoreCandidate(
                isStandardIcon = isStandardIcon,
                typeAttr = typeAttr,
                sizesAttr = element.attr("sizes"),
                resolvedUrl = resolvedUrl
            )
            if (score > bestScore) {
                bestScore = score
                bestUrl = resolvedUrl
            }
        }

        return bestUrl
    }

    private fun scoreCandidate(
        isStandardIcon: Boolean,
        typeAttr: String,
        sizesAttr: String,
        resolvedUrl: String
    ): Int {
        val path = resolvedUrl.toHttpUrlOrNull()?.encodedPath?.lowercase(Locale.ROOT).orEmpty()
        var score = if (isStandardIcon) 100 else 20

        score += when {
            typeAttr.contains("png") || path.endsWith(".png") -> 30
            typeAttr.contains("webp") || path.endsWith(".webp") -> 28
            typeAttr.contains("jpeg") || typeAttr.contains("jpg") || path.endsWith(".jpg") || path.endsWith(".jpeg") -> 15
            typeAttr.contains("icon") || path.endsWith(".ico") -> 10
            else -> 5
        }

        val maxDim = parseMaxIconDimension(sizesAttr)
        score += when (maxDim) {
            null -> 0
            in 32..192 -> 40
            in 193..512 -> 20
            in 1..31 -> 10
            else -> -10
        }

        return score
    }

    private fun parseMaxIconDimension(sizesAttr: String): Int? {
        if (sizesAttr.isBlank()) return null
        var maxDim: Int? = null
        for (token in sizesAttr.lowercase(Locale.ROOT).split(Regex("""\s+"""))) {
            if (token.isBlank() || token == "any") continue
            val parts = token.split('x')
            if (parts.size != 2) continue
            val w = parts[0].toIntOrNull() ?: continue
            val h = parts[1].toIntOrNull() ?: continue
            val dim = maxOf(w, h)
            if (dim > 0 && (maxDim == null || dim > maxDim)) {
                maxDim = dim
            }
        }
        return maxDim
    }
}