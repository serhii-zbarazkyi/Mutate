package com.serhiizbarazkyi.mutate.util

import android.content.Context
import android.util.Log
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.data.NetworkError
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

object ExternalAlertDispatcher {

    private const val TAG = "ExternalAlertDispatcher"
    private const val MAX_ERROR_RESPONSE_BYTES = 64L * 1024L
    private const val MAX_ERROR_BODY_CHARS = 160
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val TELEGRAM_TOKEN_REGEX = Regex("""^\d+:[A-Za-z0-9_-]+$""")

    fun isValidTelegramToken(botToken: String): Boolean {
        val cleanToken = botToken.trim().removePrefix("bot")
        return TELEGRAM_TOKEN_REGEX.matches(cleanToken)
    }

    private fun truncateErrorDetail(text: String): String {
        val singleLine = text.replace(Regex("""\s+"""), " ").trim()
        return if (singleLine.length > MAX_ERROR_BODY_CHARS) {
            singleLine.take(MAX_ERROR_BODY_CHARS).trimEnd() + "\u2026"
        } else {
            singleLine
        }
    }
    private val alertClient by lazy {
        NetworkClient.plainNoCookieClient.newBuilder()
            .callTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Escapes special HTML characters so that Telegram's HTML parse mode
     * does not reject the payload with an "unsupported tag" or "can't parse entities" error.
     */
    fun escapeTelegramHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    /**
     * Escapes characters within HTML attributes (e.g. href="...").
     */
    fun escapeTelegramHtmlAttr(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    suspend fun sendTelegramMessage(
        botToken: String,
        chatId: String,
        messageHtml: String,
        context: Context? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            if (botToken.isBlank() || chatId.isBlank()) {
                val err = context?.getString(R.string.settings_telegram_empty) ?: "Empty token or chat ID"
                return@withContext Result.failure(IllegalArgumentException(err))
            }

            val cleanToken = botToken.trim().removePrefix("bot")
            if (!isValidTelegramToken(cleanToken)) {
                val err = context?.getString(R.string.settings_telegram_empty) ?: "Invalid bot token format"
                return@withContext Result.failure(IllegalArgumentException(err))
            }
            val url = "https://api.telegram.org/bot$cleanToken/sendMessage"

            val formBody = FormBody.Builder()
                .add("chat_id", chatId.trim())
                .add("text", messageHtml)
                .add("parse_mode", "HTML")
                .add("disable_web_page_preview", "false")
                .build()

            val request = Request.Builder()
                .url(url)
                .post(formBody)
                .build()

            alertClient.newCall(request).execute().use { response ->
                val statusCode = response.code
                val body = response.peekBody(MAX_ERROR_RESPONSE_BYTES).string()

                val isOk = response.isSuccessful && runCatching {
                    JSONObject(body).optBoolean("ok", false)
                }.getOrDefault(false)
                if (isOk) {
                    Log.i(TAG, "Message sent to Telegram successfully")
                    Result.success(true)
                } else {
                    val errorDesc = try {
                        val apiDesc = JSONObject(body).optString("description").trim()
                        when {
                            apiDesc.isNotEmpty() -> truncateErrorDetail(apiDesc)
                            body.isNotBlank() -> "HTTP $statusCode: ${truncateErrorDetail(body)}"
                            else -> "HTTP $statusCode"
                        }
                    } catch (_: Exception) {
                        if (body.isNotBlank()) "HTTP $statusCode: ${truncateErrorDetail(body)}" else "HTTP $statusCode"
                    }
                    Log.e(TAG, "Telegram API error: $errorDesc")
                    Result.failure(Exception(errorDesc))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Telegram send failure: ${e.message}", e)
            val localizedError = if (context != null) {
                NetworkError.fromThrowable(e, "https://api.telegram.org", context).localizedMessage(context)
            } else {
                e.message.orEmpty()
            }
            Result.failure(Exception(localizedError))
        }
    }

    suspend fun sendWebhook(
        webhookUrl: String,
        siteName: String,
        siteUrl: String,
        changeSummary: String,
        context: Context? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val trimmedUrl = webhookUrl.trim()
        if (trimmedUrl.isBlank()) {
            val err = context?.getString(R.string.settings_webhook_empty) ?: "Empty Webhook URL"
            return@withContext Result.failure(IllegalArgumentException(err))
        }

        if (!isHttpOrHttpsUrl(trimmedUrl)) {
            val err = context?.getString(R.string.error_invalid_url_format) ?: "Invalid URL format"
            return@withContext Result.failure(IllegalArgumentException(err))
        }

        try {
            val messageText = "**[Mutate Alert]** $siteName\n$changeSummary\n$siteUrl"
            val jsonPayload = JSONObject().apply {
                put("content", messageText)
                put("text", messageText)
                put("allowed_mentions", JSONObject().put("parse", JSONArray()))
                put("siteName", siteName)
                put("url", siteUrl)
                put("change", changeSummary)
                put("timestamp", System.currentTimeMillis())
            }

            val requestBody = jsonPayload.toString().toRequestBody(JSON_MEDIA_TYPE)
            val request = Request.Builder()
                .url(trimmedUrl)
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            alertClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    val statusText = if (context != null) {
                        NetworkError.fromThrowable(Exception("HTTP ${response.code}"), trimmedUrl, context).localizedMessage(context)
                    } else {
                        "HTTP ${response.code}"
                    }
                    Result.failure(Exception(statusText))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val localizedError = if (context != null) {
                NetworkError.fromThrowable(e, trimmedUrl, context).localizedMessage(context)
            } else {
                e.message.orEmpty()
            }
            Result.failure(Exception(localizedError))
        }
    }

    private suspend fun sendWithRetry(
        label: String,
        block: suspend () -> Result<Boolean>
    ) {
        val first = block()
        if (first.isSuccess) return
        Log.w(TAG, "$label alert failed (${first.exceptionOrNull()?.message}), retrying once")
        delay(1.seconds)
        val second = block()
        if (second.isFailure) {
            Log.e(TAG, "$label alert delivery failed after retry: ${second.exceptionOrNull()?.message}")
        }
    }

    suspend fun dispatchAlertsIfEnabled(context: Context, page: WebPage, changeSummary: String) {
        withContext(Dispatchers.IO) {
            try {
                val prefsRepo = UserPreferencesRepository(context)
                val prefs = prefsRepo.userPreferencesFlow.first()

                supervisorScope {
                    val jobs = mutableListOf<Job>()

                    // 1. Send to Telegram
                    if (prefs.telegramEnabled && prefs.telegramBotToken.isNotBlank() && prefs.telegramChatId.isNotBlank()) {
                        jobs += launch {
                            val safeDisplayName = if (page.name.length > 200) {
                                page.name.take(200).trimEnd() + "\u2026"
                            } else {
                                page.name
                            }
                            val validPageUrl = page.url.take(1500).takeIf { isHttpOrHttpsUrl(it) }
                            val escapedUrl = validPageUrl?.let(::escapeTelegramHtmlAttr).orEmpty()
                            val escapedName = escapeTelegramHtml(safeDisplayName)
                            val alertTitle = context.getString(R.string.notif_mutate_site_changes)
                            val changeDetailsLabel = context.getString(R.string.alert_change_details)
                            val siteLabel = context.getString(R.string.section_site)
                            val timestampText = formatReadableTimestamp(System.currentTimeMillis(), context)

                            val overheadChars = alertTitle.length + siteLabel.length + changeDetailsLabel.length +
                                    escapedUrl.length + escapedName.length + timestampText.length + 64
                            val maxSummaryChars = ((3900 - overheadChars) / 2).coerceIn(100, 1000)
                            val truncatedSummary = if (changeSummary.length > maxSummaryChars) {
                                changeSummary.take(maxSummaryChars).trimEnd() + "\u2026"
                            } else {
                                changeSummary
                            }
                            val escapedSummary = escapeTelegramHtml(truncatedSummary)

                            val siteValueHtml = if (escapedUrl.isNotEmpty()) {
                                "<a href=\"$escapedUrl\">$escapedName</a>"
                            } else {
                                escapedName
                            }
                            val messageHtml = buildString {
                                appendLine("<b>[$alertTitle]</b>")
                                appendLine("<b>$siteLabel:</b> $siteValueHtml")
                                appendLine(changeDetailsLabel)
                                appendLine("<code>$escapedSummary</code>")
                                appendLine("<i>$timestampText</i>")
                            }
                            sendWithRetry("Telegram") {
                                sendTelegramMessage(prefs.telegramBotToken, prefs.telegramChatId, messageHtml, context)
                            }
                        }
                    }

                    // 2. Send to Webhook / Discord
                    if (prefs.webhookEnabled && prefs.webhookUrl.isNotBlank()) {
                        jobs += launch {
                            // Keep the combined message safely below Discord's 2000-char content limit
                            val safeSiteName = if (page.name.length > 200) {
                                page.name.take(200).trimEnd() + "\u2026"
                            } else {
                                page.name
                            }
                            val safeSiteUrl = page.url.take(1500)
                            val wrapperOverhead = "**[Mutate Alert]** \n\n".length + safeSiteName.length + safeSiteUrl.length
                            val maxSummaryChars = (1980 - wrapperOverhead).coerceAtLeast(20)
                            val webhookSummary = if (changeSummary.length > maxSummaryChars) {
                                changeSummary.take(maxSummaryChars).trimEnd() + "\u2026"
                            } else {
                                changeSummary
                            }
                            sendWithRetry("Webhook") {
                                sendWebhook(prefs.webhookUrl, safeSiteName, safeSiteUrl, webhookSummary, context)
                            }
                        }
                    }

                    jobs.joinAll()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Background alert dispatch error: ${e.message}")
            }
        }
    }
}