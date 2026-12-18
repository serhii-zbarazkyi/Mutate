package com.serhiizbarazkyi.mutate.util

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.net.toUri
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.data.NetworkClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

object WaybackArchiver {

    private const val TAG = "WaybackArchiver"

    private val SENSITIVE_QUERY_KEYS = setOf(
        "token", "access_token", "refresh_token", "id_token", "auth", "authorization",
        "key", "api_key", "apikey", "secret", "password", "passwd", "pwd",
        "session", "sessionid", "sid", "jwt", "sig", "signature", "code"
    )

    private val archiveClient by lazy {
        NetworkClient.plainNoCookieClient.newBuilder()
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun canArchiveUrl(url: String): Boolean {
        val parsed = url.trim().toHttpUrlOrNull() ?: return false
        if (parsed.scheme != "http" && parsed.scheme != "https") return false

        val host = parsed.host.lowercase(Locale.ROOT)
        if (host == "localhost" || host == "::1" || host.startsWith("127.") ||
            LocalNetworkHelper.isLocalNetworkHost(host)
        ) {
            return false
        }

        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) {
            return false
        }

        for (i in 0 until parsed.querySize) {
            val name = parsed.queryParameterName(i).lowercase(Locale.ROOT)
            if (name in SENSITIVE_QUERY_KEYS) {
                return false
            }
        }
        return true
    }

    fun getWaybackCalendarUrl(url: String): String {
        return "https://web.archive.org/web/*/$url"
    }

    suspend fun archivePageNow(url: String): Result<String> = withContext(Dispatchers.IO) {
        if (!canArchiveUrl(url)) {
            return@withContext Result.failure(
                IllegalArgumentException("URL is private or contains credentials and cannot be archived publicly")
            )
        }

        try {
            val saveUrl = "https://web.archive.org/save/$url"
            val request = Request.Builder()
                .url(saveUrl)
                .header("User-Agent", NetworkClient.MOBILE_USER_AGENT)
                .get()
                .build()

            archiveClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Wayback archive returned HTTP ${response.code}")
                    )
                }

                val finalUrl = response.request.url.toString()
                if (finalUrl.contains("web.archive.org/web/") && !finalUrl.contains("web.archive.org/web/*/")) {
                    Log.i(TAG, "Page archived: $finalUrl")
                    return@withContext Result.success(finalUrl)
                }

                val contentLocation = response.header("Content-Location")
                if (!contentLocation.isNullOrBlank() && contentLocation.contains("/web/")) {
                    val archiveLink = if (contentLocation.startsWith("http")) {
                        contentLocation
                    } else {
                        "https://web.archive.org$contentLocation"
                    }
                    return@withContext Result.success(archiveLink)
                }

                Result.failure(IOException("Wayback archive response did not contain a snapshot link"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Archiving error $url: ${e.message}")
            Result.failure(e)
        }
    }

    fun openInBrowser(
        context: Context,
        url: String,
        onError: () -> Unit = {
            Toast.makeText(context, context.getString(R.string.share_could_not_open_browser), Toast.LENGTH_SHORT).show()
        }
    ) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            onError()
        }
    }
}