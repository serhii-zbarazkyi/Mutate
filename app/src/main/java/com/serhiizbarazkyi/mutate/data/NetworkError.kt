package com.serhiizbarazkyi.mutate.data

import android.content.Context
import android.content.res.Resources
import androidx.annotation.StringRes
import com.serhiizbarazkyi.mutate.R
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import java.io.EOFException
import java.net.SocketException
import java.security.cert.CertificateException
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * Network failure with a user-facing message.
 * Prefer [localizedMessage] when a [Context] or [Resources] is available so strings respect locale.
 */
sealed class NetworkError(open val userMessage: String) {
    data class DnsFailure(val host: String, override val userMessage: String) : NetworkError(userMessage)
    data class Timeout(override val userMessage: String) : NetworkError(userMessage)
    data class CloudflareBlocked(override val userMessage: String) : NetworkError(userMessage)
    data class SslFailure(override val userMessage: String) : NetworkError(userMessage)
    data class HttpError(val statusCode: Int, val statusMessage: String, override val userMessage: String) : NetworkError(userMessage)
    data class EmptyContent(override val userMessage: String) : NetworkError(userMessage)
    data class LocalNetworkPermissionRequired(override val userMessage: String) : NetworkError(userMessage)
    data class General(
        val originalMessage: String,
        override val userMessage: String = originalMessage,
        @get:StringRes val messageResId: Int? = null
    ) : NetworkError(userMessage)

    fun localizedMessage(context: Context): String = localizedMessage(context.resources)

    fun localizedMessage(resources: Resources): String = when (this) {
        is DnsFailure -> resources.getString(R.string.error_dns, host)
        is Timeout -> resources.getString(R.string.error_timeout)
        is CloudflareBlocked -> resources.getString(R.string.error_cloudflare)
        is SslFailure -> resources.getString(R.string.error_ssl)
        is HttpError -> when (statusCode) {
            400 -> resources.getString(R.string.error_http_400)
            401 -> resources.getString(R.string.error_http_401)
            403 -> resources.getString(R.string.error_http_403)
            404 -> resources.getString(R.string.error_http_404)
            408 -> resources.getString(R.string.error_http_408)
            429 -> resources.getString(R.string.error_http_429)
            500 -> resources.getString(R.string.error_http_500)
            502 -> resources.getString(R.string.error_http_502)
            503 -> resources.getString(R.string.error_http_503)
            504 -> resources.getString(R.string.error_http_504)
            else -> {
                val cleanReason = normalizeHttpReason(statusCode, statusMessage)
                if (cleanReason.isNotEmpty()) {
                    resources.getString(R.string.error_http, statusCode, cleanReason)
                } else {
                    resources.getString(R.string.error_http_code, statusCode)
                }
            }
        }
        is EmptyContent -> resources.getString(R.string.error_empty_page)
        is LocalNetworkPermissionRequired -> resources.getString(R.string.error_local_network_permission)
        is General -> when {
            messageResId != null -> resources.getString(messageResId)
            userMessage.isNotBlank() -> userMessage
            else -> resources.getString(R.string.error_unknown_network)
        }
    }

    companion object {
        private val HTTP_STATUS_REGEX = Regex("""http\s+(\d{3})(?::\s*(.*))?""", RegexOption.IGNORE_CASE)

        private fun normalizeHttpReason(statusCode: Int, rawReason: String): String {
            var cleaned = rawReason.trim()
            if (cleaned.isEmpty()) return ""
            val codeStr = statusCode.toString()
            if (cleaned == codeStr || cleaned.equals("HTTP $codeStr", ignoreCase = true)) {
                return ""
            }
            if (cleaned.startsWith(codeStr)) {
                cleaned = cleaned.removePrefix(codeStr).trimStart(':', '-', ' ')
            }
            return cleaned
        }

        private fun isTransientTlsIoFailure(throwable: Throwable): Boolean {
            if (throwable is SSLPeerUnverifiedException) return false
            var current: Throwable? = throwable
            while (current != null) {
                if (current is CertificateException) return false
                if (current is SocketException || current is EOFException || current is SocketTimeoutException) {
                    return true
                }
                val msg = current.message.orEmpty().lowercase()
                if (msg.contains("connection reset") ||
                    msg.contains("broken pipe") ||
                    msg.contains("unexpected end of stream") ||
                    msg.contains("read timed out")
                ) {
                    return true
                }
                current = current.cause
            }
            return false
        }

        fun fromThrowable(throwable: Throwable, url: String, context: Context? = null): NetworkError {
            val msg = throwable.message.orEmpty()
            fun s(resId: Int, vararg args: Any): String =
                context?.getString(resId, *args) ?: fallback(resId, args)

            val lowerMsg = msg.lowercase()
            val httpMatch = HTTP_STATUS_REGEX.find(msg)
            val httpCode = httpMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
            val httpReason = httpMatch?.groupValues?.getOrNull(2)?.trim().orEmpty()

            return when {
                throwable is IllegalArgumentException &&
                        (lowerMsg.contains("in header name") || lowerMsg.contains(" value:")) ->
                    General(msg, s(R.string.error_headers_format), R.string.error_headers_format)

                throwable is IllegalArgumentException ||
                        lowerMsg.contains("expected url scheme") ||
                        lowerMsg.contains("no scheme") ||
                        lowerMsg.contains("malformed url") ->
                    General(msg, s(R.string.error_invalid_url_format), R.string.error_invalid_url_format)

                throwable is UnknownHostException ->
                    DnsFailure(url, s(R.string.error_dns, url))

                throwable is ConnectException ||
                        lowerMsg.contains("failed to connect") ||
                        lowerMsg.contains("connection refused") ->
                    General(msg, s(R.string.error_network_io), R.string.error_network_io)

                lowerMsg.contains("cloudflare") || (lowerMsg.contains("403") && lowerMsg.contains("captcha")) ->
                    CloudflareBlocked(s(R.string.error_cloudflare))

                httpCode == 400 -> HttpError(400, "400", s(R.string.error_http_400))
                httpCode == 401 -> HttpError(401, "401", s(R.string.error_http_401))
                httpCode == 403 -> HttpError(403, "403", s(R.string.error_http_403))
                httpCode == 404 -> HttpError(404, "404", s(R.string.error_http_404))
                httpCode == 408 -> HttpError(408, "408", s(R.string.error_http_408))
                httpCode == 429 -> HttpError(429, "429", s(R.string.error_http_429))
                httpCode == 500 -> HttpError(500, "500", s(R.string.error_http_500))
                httpCode == 502 -> HttpError(502, "502", s(R.string.error_http_502))
                httpCode == 503 -> HttpError(503, "503", s(R.string.error_http_503))
                httpCode == 504 -> HttpError(504, "504", s(R.string.error_http_504))
                httpCode != null -> {
                    val cleanReason = normalizeHttpReason(httpCode, httpReason)
                    val userMsg = if (cleanReason.isNotEmpty()) {
                        s(R.string.error_http, httpCode, cleanReason)
                    } else {
                        s(R.string.error_http_code, httpCode)
                    }
                    HttpError(httpCode, cleanReason, userMsg)
                }

                throwable is SocketTimeoutException || lowerMsg.contains("timeout") ->
                    Timeout(s(R.string.error_timeout))

                throwable is SSLException && isTransientTlsIoFailure(throwable) ->
                    General(msg, s(R.string.error_connection_reset), R.string.error_connection_reset)

                throwable is SSLException || lowerMsg.contains("ssl") || lowerMsg.contains("cert") ->
                    SslFailure(s(R.string.error_ssl))

                lowerMsg.contains("exceeds 5 mb") ->
                    General(msg, s(R.string.error_page_too_large), R.string.error_page_too_large)

                lowerMsg.contains("empty response") ->
                    EmptyContent(s(R.string.error_empty_page))

                lowerMsg.contains("unsupported content-type") ->
                    General(msg, s(R.string.error_unsupported_content_type), R.string.error_unsupported_content_type)

                throwable is IOException -> when {
                    lowerMsg.contains("reset") || lowerMsg.contains("closed") || lowerMsg.contains("broken pipe") ->
                        General(msg, s(R.string.error_connection_reset), R.string.error_connection_reset)
                    lowerMsg.contains("end of stream") ->
                        EmptyContent(s(R.string.error_empty_page))
                    else ->
                        General(msg, s(R.string.error_network_io), R.string.error_network_io)
                }

                else ->
                    General(msg, s(R.string.error_unknown_network), R.string.error_unknown_network)
            }
        }

        private fun fallback(resId: Int, args: Array<out Any>): String = when (resId) {
            R.string.error_headers_format -> "Format: Name: Value"
            R.string.error_invalid_url_format -> "Invalid site address"
            R.string.error_dns -> "Could not resolve host: ${args.getOrNull(0)}"
            R.string.error_timeout, R.string.error_http_408 -> "Server did not respond in time"
            R.string.error_cloudflare -> "Bot protection active (Cloudflare)"
            R.string.error_ssl -> "SSL certificate security error"
            R.string.error_http_400 -> "Invalid request (400)"
            R.string.error_http_401 -> "Sign-in required (401)"
            R.string.error_http_403 -> "Access denied (403)"
            R.string.error_http_404 -> "Page not found (404)"
            R.string.error_http_429 -> "Too many requests (429)"
            R.string.error_http_500 -> "Internal server error (500)"
            R.string.error_http_502 -> "Bad Gateway (502)"
            R.string.error_http_503 -> "Service unavailable (503)"
            R.string.error_http_504 -> "Gateway timeout (504)"
            R.string.error_http -> "HTTP server error ${args.getOrNull(0)}: ${args.getOrNull(1)}"
            R.string.error_http_code -> "HTTP server error (${args.getOrNull(0)})"
            R.string.error_page_too_large -> "Page size exceeds 5 MB limit"
            R.string.error_unsupported_content_type -> "Unsupported content type"
            R.string.error_empty_page -> "Received empty page"
            R.string.error_local_network_permission -> "Local network access permission is required for this address"
            R.string.error_connection_reset -> "Connection interrupted by server"
            R.string.error_network_io -> "Network connection error"
            R.string.error_failed_to_load -> "Failed to load page"
            else -> "Network error"
        }
    }
}