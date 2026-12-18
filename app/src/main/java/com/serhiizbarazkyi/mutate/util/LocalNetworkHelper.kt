package com.serhiizbarazkyi.mutate.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.serhiizbarazkyi.mutate.WebPage
import java.util.Locale

object LocalNetworkHelper {

    private const val ANDROID_17_API = 37

    private val LOCAL_DOMAIN_SUFFIXES = listOf(".local", ".lan", ".home", ".internal", ".arpa")

    fun extractHost(hostOrUrl: String): String {
        val trimmed = hostOrUrl.trim()
        if (trimmed.isEmpty()) return ""

        val afterScheme = if (trimmed.contains("://")) {
            trimmed.substringAfter("://")
        } else {
            trimmed
        }
        val authority = afterScheme
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('@')
            .trim()

        if (authority.isEmpty()) return ""

        return if (authority.startsWith("[")) {
            authority.substringAfter('[').substringBefore(']').substringBefore('%').trim()
        } else {
            val colonCount = authority.count { it == ':' }
            when {
                colonCount == 1 -> authority.substringBefore(':').trim()
                colonCount > 1 -> authority.substringBefore('%').trim()
                else -> authority
            }
        }
    }

    fun isLocalNetworkHost(hostOrUrl: String): Boolean {
        val rawHost = extractHost(hostOrUrl)
        if (rawHost.isEmpty()) return false

        val host = rawHost.lowercase(Locale.ROOT)
        // Loopback within the same app profile remains allowed without ACCESS_LOCAL_NETWORK.
        if (host == "localhost" || host == "::1" || host == "0:0:0:0:0:0:0:1") {
            return false
        }

        parseIpv4Octets(host)?.let { octets ->
            val a = octets[0]
            val b = octets[1]
            return when (a) {
                127 -> false // Loopback
                10 -> true // 10.0.0.0/8
                172 -> b in 16..31 // 172.16.0.0/12
                192 -> b == 168 // 192.168.0.0/16
                169 -> b == 254 // 169.254.0.0/16 link-local
                in 224..239 -> true // Multicast
                else -> false
            }
        }

        if (host.contains(':')) {
            val firstGroup = host.substringBefore(':').toIntOrNull(16) ?: return false
            return (firstGroup and 0xFE00) == 0xFC00 || // fc00::/7 unique local
                    (firstGroup and 0xFFC0) == 0xFE80 || // fe80::/10 link-local
                    (firstGroup and 0xFF00) == 0xFF00 // ff00::/8 multicast
        }

        // Single-label hostnames (e.g. "homeassistant", "router", "nas") and local suffixes resolve on LAN.
        return LOCAL_DOMAIN_SUFFIXES.any { host.endsWith(it) } || !host.contains('.')
    }

    private fun parseIpv4Octets(host: String): IntArray? {
        val parts = host.split('.')
        if (parts.size != 4) return null
        val result = IntArray(4)
        for (i in 0..3) {
            val part = parts[i]
            if (part.isEmpty() || part.length > 3 || !part.all { it.isDigit() }) return null
            val num = part.toIntOrNull() ?: return null
            if (num !in 0..255) return null
            result[i] = num
        }
        return result
    }

    fun requiresLocalNetworkPermission(
        url: String,
        proxyHost: String = "",
        proxyEnabled: Boolean = false
    ): Boolean {
        return isLocalNetworkHost(url) || (proxyEnabled && isLocalNetworkHost(proxyHost))
    }

    fun requiresLocalNetworkPermission(page: WebPage): Boolean {
        val proxyEnabled = page.proxyType != 0 && page.proxyHost.isNotBlank()
        return requiresLocalNetworkPermission(page.url, page.proxyHost, proxyEnabled)
    }

    fun hasLocalNetworkPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < ANDROID_17_API ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_LOCAL_NETWORK
                ) == PackageManager.PERMISSION_GRANTED

    fun isBlockedByLocalNetworkPermission(context: Context, page: WebPage): Boolean {
        return Build.VERSION.SDK_INT >= ANDROID_17_API &&
                requiresLocalNetworkPermission(page) &&
                !hasLocalNetworkPermission(context)
    }

    fun isBlockedByLocalNetworkPermission(
        context: Context,
        url: String,
        proxyHost: String = "",
        proxyEnabled: Boolean = false
    ): Boolean {
        return Build.VERSION.SDK_INT >= ANDROID_17_API &&
                requiresLocalNetworkPermission(url, proxyHost, proxyEnabled) &&
                !hasLocalNetworkPermission(context)
    }
}