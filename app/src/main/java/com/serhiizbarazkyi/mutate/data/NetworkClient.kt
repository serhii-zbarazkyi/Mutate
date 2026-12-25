package com.serhiizbarazkyi.mutate.data

import android.webkit.CookieManager
import com.serhiizbarazkyi.mutate.WebPage
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Credentials
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

object NetworkClient {

    const val CHROME_MAJOR_VERSION = "142"
    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$CHROME_MAJOR_VERSION.0.0.0 Mobile Safari/537.36"
    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$CHROME_MAJOR_VERSION.0.0.0 Safari/537.36"

    fun resolveUserAgent(isDesktopMode: Boolean): String =
        if (isDesktopMode) DESKTOP_USER_AGENT else MOBILE_USER_AGENT

    private val cookieJar = object : CookieJar {
        // Safely retrieve CookieManager. Accessing it directly in object init
        // can crash on older Androids if called from a background thread before UI init.
        private val cookieManager: CookieManager?
            get() = try { CookieManager.getInstance() } catch (_: Exception) { null }

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val urlString = url.toString()
            for (cookie in cookies) {
                try {
                    cookieManager?.setCookie(urlString, cookie.toString())
                } catch (_: Exception) {}
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val urlString = url.toString()
            val cookieHeader = try {
                cookieManager?.getCookie(urlString)
            } catch (_: Exception) {
                null
            } ?: return emptyList()

            // CookieManager returns client header format "name=val; name2=val2", not "Set-Cookie".
            // Explicitly build Cookie with Path="/" to prevent OkHttp from restricting cookies
            // to sub-paths (which causes session cookies to be lost on different endpoints of the host).
            return cookieHeader.split(";").mapNotNull { raw ->
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) return@mapNotNull null
                val eqIndex = trimmed.indexOf('=')
                if (eqIndex <= 0) return@mapNotNull null
                val name = trimmed.substring(0, eqIndex).trim()
                val value = trimmed.substring(eqIndex + 1).trim()
                if (name.isEmpty()) return@mapNotNull null

                try {
                    Cookie.Builder()
                        .name(name)
                        .value(value)
                        .domain(url.host)
                        .path("/")
                        .build()
                } catch (_: Exception) {
                    Cookie.parse(url, "$name=$value; Path=/")
                }
            }
        }
    }

    fun flushCookies() {
        try {
            CookieManager.getInstance().flush()
        } catch (_: Exception) {}
    }

    private val safeDns = Dns { hostname ->
        try {
            Dns.SYSTEM.lookup(hostname)
        } catch (e: SecurityException) {
            throw UnknownHostException("Network access denied for $hostname").apply { initCause(e) }
        }
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .cookieJar(cookieJar)
        .dns(safeDns)
        .addInterceptor { chain ->
            try {
                chain.proceed(chain.request())
            } catch (e: SecurityException) {
                throw IOException("Network permission denied: ${e.message}", e)
            }
        }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    val plainNoCookieClient: OkHttpClient = okHttpClient.newBuilder()
        .cookieJar(CookieJar.NO_COOKIES)
        .build()

    private class InMemoryCookieJar : CookieJar {
        private val store = java.util.concurrent.ConcurrentHashMap<String, MutableList<Cookie>>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (cookies.isEmpty()) return
            val list = store.computeIfAbsent(url.host.lowercase(Locale.ROOT)) {
                java.util.Collections.synchronizedList(mutableListOf())
            }
            synchronized(list) {
                for (cookie in cookies) {
                    list.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                    if (cookie.expiresAt > System.currentTimeMillis()) {
                        list.add(cookie)
                    }
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            val result = mutableListOf<Cookie>()
            store.values.forEach { list ->
                synchronized(list) {
                    val it = list.iterator()
                    while (it.hasNext()) {
                        val cookie = it.next()
                        if (cookie.expiresAt <= now) {
                            it.remove()
                        } else if (cookie.matches(url)) {
                            result.add(cookie)
                        }
                    }
                }
            }
            return result
        }
    }

    private const val PROXY_CREDENTIAL_TTL_MS = 5 * 60 * 1000L
    private const val MAX_PROXY_CREDENTIAL_ENTRIES = 64
    private const val MAX_PROXY_COOKIE_JARS = 64

    private data class ProxyCookieJarKey(
        val pageId: Long,
        val proxyType: Int,
        val proxyHost: String,
        val proxyPort: Int,
        val proxyUsername: String
    )

    private val proxyCookieJars = object : LinkedHashMap<ProxyCookieJarKey, InMemoryCookieJar>(16, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<ProxyCookieJarKey, InMemoryCookieJar>?
        ): Boolean = size > MAX_PROXY_COOKIE_JARS
    }

    private fun getOrCreateProxyCookieJar(page: WebPage): InMemoryCookieJar {
        val key = ProxyCookieJarKey(
            pageId = page.id,
            proxyType = page.proxyType,
            proxyHost = page.proxyHost.trim().lowercase(Locale.ROOT),
            proxyPort = page.proxyPort,
            proxyUsername = page.proxyUsername.trim()
        )
        return synchronized(proxyCookieJars) {
            proxyCookieJars.getOrPut(key) { InMemoryCookieJar() }
        }
    }

    fun clearProxyCookieJar(pageId: Long) {
        if (pageId <= 0L) return
        synchronized(proxyCookieJars) {
            proxyCookieJars.keys.removeAll { it.pageId == pageId }
        }
    }

    fun clearProxyCredentials(host: String, port: Int, pageId: Long = 0L) {
        val trimmedHost = host.trim()
        if (trimmedHost.isEmpty()) return
        if (port > 0) {
            val key = "$trimmedHost:$port"
            if (pageId > 0L) {
                proxyCredentials[key]?.let { byPage ->
                    byPage.remove(pageId)
                    if (byPage.isEmpty()) {
                        proxyCredentials.remove(key, byPage)
                    }
                }
            } else {
                proxyCredentials.remove(key)
            }
        } else {
            val prefix = "$trimmedHost:"
            if (pageId > 0L) {
                proxyCredentials.entries.forEach { [key, byPage] ->
                    if (key.startsWith(prefix)) {
                        byPage.remove(pageId)
                        if (byPage.isEmpty()) {
                            proxyCredentials.remove(key, byPage)
                        }
                    }
                }
            } else {
                proxyCredentials.keys.removeAll { it.startsWith(prefix) }
            }
        }
    }

    private fun pruneProxyCredentials(nowMs: Long) {
        proxyCredentials.entries.removeIf { [_, byPage] ->
            byPage.entries.removeIf { it.value.expiresAtMs <= nowMs }
            byPage.isEmpty()
        }
        val totalEntries = proxyCredentials.values.sumOf { it.size }
        if (totalEntries > MAX_PROXY_CREDENTIAL_ENTRIES) {
            val overflow = totalEntries - MAX_PROXY_CREDENTIAL_ENTRIES
            val oldest = proxyCredentials.entries
                .flatMap { [hostKey, byPage] ->
                    byPage.entries.map { [pageId, creds] -> Triple(hostKey, pageId, creds) }
                }
                .sortedBy { it.third.expiresAtMs }
                .take(overflow)
            oldest.forEach { [hostKey, pageId, creds] ->
                proxyCredentials[hostKey]?.let { byPage ->
                    byPage.remove(pageId, creds)
                    if (byPage.isEmpty()) {
                        proxyCredentials.remove(hostKey, byPage)
                    }
                }
            }
        }
    }

    private data class SocksThreadAuth(
        val useAuth: Boolean,
        val username: String = "",
        val password: String = ""
    )

    private data class ExpiringCredentials(
        val username: String,
        val password: String,
        val expiresAtMs: Long
    )

    private val proxyCredentials = java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.ConcurrentHashMap<Long, ExpiringCredentials>>()
    private val threadSocksAuth = ThreadLocal<SocksThreadAuth?>()
    private val socksAuthenticatorInstalled = AtomicBoolean(false)

    // Return fallback credentials only when a single unambiguous non-expired pair exists for host:port.
    private fun lookupUniqueFallbackCredentials(hostKey: String, nowMs: Long): ExpiringCredentials? {
        val byPage = proxyCredentials[hostKey] ?: return null
        byPage.entries.removeIf { it.value.expiresAtMs <= nowMs }
        if (byPage.isEmpty()) {
            proxyCredentials.remove(hostKey, byPage)
            return null
        }
        val distinctPairs = byPage.values.map { it.username to it.password }.distinct()
        return if (distinctPairs.size == 1) byPage.values.firstOrNull() else null
    }

    // Process-wide Authenticator is required because Android's java.net.SocksSocketImpl
    // does not support per-socket credentials. Primary isolation relies on threadSocksAuth;
    // proxyCredentials serves only as a short-lived unambiguous host:port fallback.
    private fun ensureSocksAuthenticatorInstalled() {
        if (socksAuthenticatorInstalled.compareAndSet(false, true)) {
            java.net.Authenticator.setDefault(object : java.net.Authenticator() {
                override fun getPasswordAuthentication(): java.net.PasswordAuthentication? {
                    if (requestorType != RequestorType.PROXY &&
                        !requestingProtocol.orEmpty().startsWith("SOCKS", ignoreCase = true)
                    ) {
                        return null
                    }
                    val threadScoped = threadSocksAuth.get()
                    if (threadScoped != null) {
                        return if (threadScoped.useAuth) {
                            java.net.PasswordAuthentication(
                                threadScoped.username,
                                threadScoped.password.toCharArray()
                            )
                        } else {
                            null
                        }
                    }
                    val now = System.currentTimeMillis()
                    val port = requestingPort
                    if (port !in 1..65535) return null
                    val host = requestingHost.orEmpty().ifBlank { requestingSite?.hostName.orEmpty() }
                    val ip = requestingSite?.hostAddress.orEmpty()
                    val entry = (if (host.isNotBlank()) lookupUniqueFallbackCredentials("$host:$port", now) else null)
                        ?: (if (ip.isNotBlank()) lookupUniqueFallbackCredentials("$ip:$port", now) else null)
                        ?: return null
                    return java.net.PasswordAuthentication(entry.username, entry.password.toCharArray())
                }
            })
        }
    }

    class RedirectHeaderGuard(
        val originHost: String,
        originIsHttps: Boolean,
        val headerNames: Set<String>
    ) {
        val sawHttps = AtomicBoolean(originIsHttps)
    }

    internal fun extractCustomHeaderNames(customHeaders: String): Set<String> {
        if (customHeaders.isBlank()) return emptySet()
        return buildSet {
            customHeaders.lines().forEach { line ->
                val trimmed = line.trim()
                val colonIndex = trimmed.indexOf(':')
                if (colonIndex > 0) {
                    val name = trimmed.substring(0, colonIndex).trim()
                    val value = trimmed.substring(colonIndex + 1).trim()
                    if (name.isNotBlank() && value.isNotBlank()) {
                        add(name)
                    }
                }
            }
        }
    }

    internal fun sanitizeRedirectHopRequest(
        request: Request,
        fallbackOriginUrl: HttpUrl?,
        fallbackHeaderNames: Set<String>
    ): Request {
        val guard = request.tag(RedirectHeaderGuard::class.java)
        val originHost = guard?.originHost ?: fallbackOriginUrl?.host ?: return request
        val headerNames = guard?.headerNames ?: fallbackHeaderNames
        if (headerNames.isEmpty()) return request

        val hopUrl = request.url
        val hadHttps = if (guard != null) {
            if (hopUrl.isHttps) {
                guard.sawHttps.getAndSet(true)
            } else {
                guard.sawHttps.get()
            }
        } else {
            fallbackOriginUrl?.isHttps == true
        }

        val isCrossHost = !hopUrl.host.equals(originHost, ignoreCase = true)
        val isHttpsDowngrade = hadHttps && !hopUrl.isHttps
        if (!isCrossHost && !isHttpsDowngrade) {
            return request
        }

        val builder = request.newBuilder()
        headerNames.forEach { headerName ->
            builder.removeHeader(headerName)
        }
        return builder.build()
    }

    fun getClientForPage(page: WebPage): OkHttpClient {
        val customHeaderNames = extractCustomHeaderNames(page.customHeaders)
        val bypassGlobalCookieJar = customHeaderNames.any { it.equals("Cookie", ignoreCase = true) }
        val fallbackOriginUrl = page.url.toHttpUrlOrNull()
        val proxyType = when (page.proxyType) {
            1 -> Proxy.Type.HTTP
            2 -> Proxy.Type.SOCKS
            else -> null
        }

        fun attachRedirectHeaderGuard(builder: OkHttpClient.Builder) {
            if (customHeaderNames.isNotEmpty()) {
                builder.addNetworkInterceptor { chain ->
                    val sanitized = sanitizeRedirectHopRequest(
                        request = chain.request(),
                        fallbackOriginUrl = fallbackOriginUrl,
                        fallbackHeaderNames = customHeaderNames
                    )
                    chain.proceed(sanitized)
                }
            }
        }

        if (proxyType == null || page.proxyHost.isBlank() || page.proxyPort !in 1..65535) {
            if (!bypassGlobalCookieJar && customHeaderNames.isEmpty()) {
                return okHttpClient
            }
            val builder = okHttpClient.newBuilder()
            if (bypassGlobalCookieJar) {
                builder.cookieJar(CookieJar.NO_COOKIES)
            }
            attachRedirectHeaderGuard(builder)
            return builder.build()
        }

        return try {
            val trimmedHost = page.proxyHost.trim()
            // Use createUnresolved to avoid synchronous, blocking DNS resolution on the calling thread.
            val proxyAddress = InetSocketAddress.createUnresolved(trimmedHost, page.proxyPort)
            val proxy = Proxy(proxyType, proxyAddress)
            val builder = okHttpClient.newBuilder()
                .proxy(proxy)
                .cookieJar(if (bypassGlobalCookieJar) CookieJar.NO_COOKIES else getOrCreateProxyCookieJar(page))
            attachRedirectHeaderGuard(builder)

            if (page.proxyType == 1) {
                if (page.proxyUsername.isNotBlank()) {
                    // HTTP proxy uses HTTP 407 Proxy-Authorization headers
                    builder.proxyAuthenticator { _, response ->
                        if (response.request.header("Proxy-Authorization") != null) {
                            return@proxyAuthenticator null
                        }
                        val credential = Credentials.basic(page.proxyUsername.trim(), page.proxyPassword.trim())
                        response.request.newBuilder()
                            .header("Proxy-Authorization", credential)
                            .build()
                    }
                }
            } else {
                // Bind SOCKS5 auth to the socket-connecting thread to avoid cross-monitor credential races
                ensureSocksAuthenticatorInstalled()
                val hasAuth = page.proxyUsername.isNotBlank()
                val scopedAuth = if (hasAuth) {
                    val now = System.currentTimeMillis()
                    pruneProxyCredentials(now)
                    val user = page.proxyUsername.trim()
                    val pass = page.proxyPassword.trim()
                    val hostKey = "$trimmedHost:${page.proxyPort}"
                    val byPage = proxyCredentials.computeIfAbsent(hostKey) {
                        java.util.concurrent.ConcurrentHashMap()
                    }
                    byPage[page.id] = ExpiringCredentials(
                        username = user,
                        password = pass,
                        expiresAtMs = now + PROXY_CREDENTIAL_TTL_MS
                    )
                    SocksThreadAuth(useAuth = true, username = user, password = pass)
                } else {
                    SocksThreadAuth(useAuth = false)
                }

                builder.eventListenerFactory {
                    object : EventListener() {
                        override fun connectStart(
                            call: Call,
                            inetSocketAddress: InetSocketAddress,
                            proxy: Proxy
                        ) {
                            if (proxy.type() == Proxy.Type.SOCKS) {
                                threadSocksAuth.set(scopedAuth)
                            }
                        }

                        override fun connectEnd(
                            call: Call,
                            inetSocketAddress: InetSocketAddress,
                            proxy: Proxy,
                            protocol: Protocol?
                        ) {
                            if (proxy.type() == Proxy.Type.SOCKS) {
                                threadSocksAuth.remove()
                            }
                        }

                        override fun connectFailed(
                            call: Call,
                            inetSocketAddress: InetSocketAddress,
                            proxy: Proxy,
                            protocol: Protocol?,
                            ioe: IOException
                        ) {
                            if (proxy.type() == Proxy.Type.SOCKS) {
                                threadSocksAuth.remove()
                            }
                        }

                        override fun callEnd(call: Call) {
                            threadSocksAuth.remove()
                        }

                        override fun callFailed(call: Call, ioe: IOException) {
                            threadSocksAuth.remove()
                        }
                    }
                }
            }

            builder.build()
        } catch (e: Exception) {
            throw IOException("Invalid proxy configuration: ${e.message}", e)
        }
    }
}