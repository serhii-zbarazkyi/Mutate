package com.serhiizbarazkyi.mutate

import android.content.Context
import android.util.Log
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.data.NetworkError
import com.serhiizbarazkyi.mutate.util.FaviconStore
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import okio.Buffer
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

sealed class FetchResult {
    data class Success(
        val content: String,
        val etag: String,
        val lastModified: String,
        val statusCode: Int = 200,
        val contentLengthBytes: Long = 0L,
        val finalUrl: String? = null,
        val pageTitle: String? = null,
        val regexMatched: Boolean? = null,
        val regexInvalid: Boolean = false,
        val selectorMatched: Boolean? = null,
        val faviconUrl: String? = null,
        val isChallengeDetected: Boolean = false
    ) : FetchResult()

    data class NotModified(
        val etag: String,
        val lastModified: String,
        val statusCode: Int = 304
    ) : FetchResult()

    data class Failure(
        val error: NetworkError,
        val statusCode: Int = -1,
        val retryAfterMs: Long? = null
    ) : FetchResult()
}

data class TriggerAttribution(
    val triggerType: TriggerType,
    val title: String,
    val detail: String
)

data class RuleCheckItem(
    val rule: String,
    val isCss: Boolean,
    val matchCount: Int,
    val previewText: String
)

data class IgnoreRulesInspectionResult(
    val items: List<RuleCheckItem>,
    val error: NetworkError? = null
)

data class TrackRulesInspectionResult(
    val items: List<RuleCheckItem>,
    val fullPagePreview: String? = null,
    val pageTitle: String? = null,
    val error: NetworkError? = null
)

object WebPageContentFetcher {

    private const val TAG = "WebPageContentFetcher"
    private const val MAX_RESPONSE_BODY_BYTES = 5 * 1024 * 1024L // 5 MB ceiling to prevent OOM
    private const val MAX_REGEX_MATCHES = 500
    private const val MAX_REGEX_OUTPUT_CHARS = 100_000

    val ITEM_COUNT_REGEX: Regex = TriggerEvaluator.ITEM_COUNT_REGEX

    fun formatTextIgnoreRule(phrase: String): String =
        RuleParsers.formatTextIgnoreRule(phrase)

    fun stripTextIgnorePrefix(rule: String): String =
        RuleParsers.stripTextIgnorePrefix(rule)

    fun parseIgnoreRules(rules: String): ParsedIgnoreRules =
        RuleParsers.parseIgnoreRules(rules)

    fun isLikelyCssSelector(rule: String): Boolean =
        RuleParsers.isLikelyCssSelector(rule)

    fun sanitizeText(rawText: String, ignoreRules: String = ""): String =
        RuleParsers.sanitizeText(rawText, ignoreRules)

    suspend fun fetchContent(
        page: WebPage,
        context: Context,
        maxAttempts: Int = 3
    ): FetchResult {
        require(maxAttempts in 1..5) { "maxAttempts must be 1..5" }

        if (LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, page)) {
            return FetchResult.Failure(
                error = NetworkError.LocalNetworkPermissionRequired(
                    context.getString(R.string.error_local_network_permission)
                ),
                statusCode = -1
            )
        }

        var lastError: NetworkError? = null
        var lastStatusCode = -1
        var lastSuccessResult: FetchResult.Success? = null
        var shouldAttemptWebView = false

        for (attempt in 0 until maxAttempts) {
            when (val result = fetchContentOnce(page, context)) {
                is FetchResult.NotModified -> return result
                is FetchResult.Success -> {
                    val isSoleNewFile = page.getActiveTriggerTypes().let {
                        TriggerType.NEW_FILE in it && it.size == 1
                    }
                    val regexUnmatchedOnFoundContent = result.regexMatched == false
                    val needsFallback = !result.regexInvalid && (
                            result.isChallengeDetected ||
                                    result.selectorMatched == false ||
                                    (!regexUnmatchedOnFoundContent && !isSoleNewFile && needsJsRenderFallback(result.content, page))
                            )
                    if (!needsFallback) {
                        return result
                    }
                    Log.i(TAG, "Content incomplete or challenge detected for ${page.url}, trying WebView")
                    lastSuccessResult = result
                    shouldAttemptWebView = true
                    break
                }
                is FetchResult.Failure -> {
                    lastError = result.error
                    lastStatusCode = result.statusCode

                    if (lastError is NetworkError.CloudflareBlocked || lastStatusCode == 403) {
                        Log.i(TAG, "Cloudflare/403 encountered on ${page.url}, attempting WebView fallback")
                        shouldAttemptWebView = true
                        break
                    }

                    if (lastStatusCode == 429) {
                        val requestedWaitMs = result.retryAfterMs
                        if (requestedWaitMs != null && requestedWaitMs in 1L..5_000L && attempt == 0) {
                            delay(requestedWaitMs.milliseconds)
                            continue
                        }
                        break
                    }
                    if (!isRetryable(lastError)) break
                    val requestedWaitMs = result.retryAfterMs
                    if (requestedWaitMs != null && requestedWaitMs > 10_000L) break
                    if (attempt < maxAttempts - 1) {
                        val backoffMs = maxOf(600L * (attempt + 1), requestedWaitMs?.coerceAtMost(5_000L) ?: 0L)
                        delay(backoffMs.milliseconds)
                    }
                }
            }
        }

        val isNetworkAlive = lastError !is NetworkError.DnsFailure &&
                lastError !is NetworkError.SslFailure &&
                lastError !is NetworkError.LocalNetworkPermissionRequired &&
                lastStatusCode != 404

        if (page.useJsRender && shouldAttemptWebView && isNetworkAlive) {
            try {
                val rendered = WebViewContentFetcher.fetchPageContent(
                    context = context,
                    page = page,
                    timeoutMs = WebViewContentFetcher.DEFAULT_TIMEOUT_MS
                )
                if (rendered != null && rendered.content.isNotBlank()) {
                    val regexResult = applyRegexFilterDetailed(rendered.content, page.regexPattern)
                    val bytes = regexResult.content.toByteArray(Charsets.UTF_8).size.toLong()
                    return FetchResult.Success(
                        content = regexResult.content,
                        etag = "",
                        lastModified = "",
                        statusCode = 200,
                        contentLengthBytes = bytes,
                        finalUrl = null,
                        pageTitle = rendered.pageTitle ?: lastSuccessResult?.pageTitle,
                        regexMatched = regexResult.matched,
                        regexInvalid = regexResult.isInvalidPattern,
                        selectorMatched = true,
                        faviconUrl = rendered.faviconUrl ?: lastSuccessResult?.faviconUrl
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "WebView fallback failed: ${e.message}", e)
            }
        }

        if (lastSuccessResult != null && !isChallengeOrSpaPlaceholder(lastSuccessResult.content)) {
            return lastSuccessResult
        }

        return FetchResult.Failure(
            error = lastError ?: if (lastSuccessResult != null) {
                NetworkError.CloudflareBlocked(context.getString(R.string.error_cloudflare))
            } else {
                NetworkError.General(
                    originalMessage = "",
                    userMessage = context.getString(R.string.error_failed_to_load),
                    messageResId = R.string.error_failed_to_load
                )
            },
            statusCode = lastStatusCode
        )
    }

    internal fun isChallengeOrSpaPlaceholder(content: String): Boolean =
        HtmlContentExtractor.isChallengeOrSpaPlaceholder(content)

    internal fun needsJsRenderFallback(content: String, page: WebPage): Boolean {
        val trimmed = content.trim()

        // 1. Detect Cloudflare / bot challenges and unrendered SPA placeholders
        if (isChallengeOrSpaPlaceholder(trimmed)) {
            return true
        }

        // 2. Targeted CSS selector: empty result needs JS render, non-empty result is valid
        if (page.cssSelector.isNotBlank()) {
            return trimmed.isEmpty()
        }

        val activeTriggers = page.getActiveTriggerTypes()
        if (activeTriggers.any {
                it == TriggerType.PRICE_DROP ||
                        it == TriggerType.PRICE_INCREASE ||
                        it == TriggerType.PRICE_ANY_CHANGE ||
                        it == TriggerType.STOCK_STATUS ||
                        it == TriggerType.ITEM_COUNT ||
                        it == TriggerType.NEW_FILE ||
                        it == TriggerType.TITLE
            } && trimmed.isNotEmpty()) {
            return false
        }

        // 3. For full-page monitoring without selectors, short text indicates an unrendered shell
        if (trimmed.length >= 80) return false
        return trimmed.length < 40
    }

    private val NON_RETRYABLE_GENERAL_ERROR_RES_IDS = setOf(
        R.string.error_invalid_url_format,
        R.string.error_headers_format,
        R.string.error_page_too_large,
        R.string.error_unsupported_content_type
    )

    private fun isRetryable(error: NetworkError?): Boolean = when (error) {
        null,
        is NetworkError.CloudflareBlocked,
        is NetworkError.SslFailure,
        is NetworkError.EmptyContent,
        is NetworkError.LocalNetworkPermissionRequired -> false
        is NetworkError.Timeout,
        is NetworkError.DnsFailure -> true
        is NetworkError.General -> error.messageResId !in NON_RETRYABLE_GENERAL_ERROR_RES_IDS
        is NetworkError.HttpError -> error.statusCode in listOf(408, 429, 500, 502, 503, 504)
    }

    fun parseTrackSelectors(cssSelector: String): List<String> =
        RuleParsers.parseTrackSelectors(cssSelector)

    private sealed class RawHttpResponse {
        class Html(
            val rawBytes: ByteArray,
            val headerCharset: String?,
            val finalUrl: String,
            val etag: String,
            val lastModified: String,
            val statusCode: Int
        ) : RawHttpResponse()

        data class NotModified(
            val etag: String,
            val lastModified: String
        ) : RawHttpResponse()

        data class Failure(
            val error: NetworkError,
            val statusCode: Int,
            val retryAfterMs: Long? = null
        ) : RawHttpResponse()
    }

    private fun resolveUserAgent(isDesktopMode: Boolean): String =
        NetworkClient.resolveUserAgent(isDesktopMode)

    private fun resolveSystemAcceptLanguage(): String {
        val primaryTag = try {
            val sysLocales = android.content.res.Resources.getSystem().configuration.locales
            if (!sysLocales.isEmpty) sysLocales[0].toLanguageTag() else null
        } catch (_: Throwable) {
            null
        }
        if (primaryTag.isNullOrBlank() || primaryTag.startsWith("en", ignoreCase = true)) {
            return "en-US,en;q=0.9"
        }
        val baseLang = primaryTag.substringBefore('-').lowercase(Locale.ROOT)
        return if (baseLang != primaryTag.lowercase(Locale.ROOT)) {
            "$primaryTag,$baseLang;q=0.9,en-US;q=0.8,en;q=0.7"
        } else {
            "$primaryTag,en-US;q=0.8,en;q=0.7"
        }
    }

    private fun parseRetryAfterMs(headerValue: String?): Long? {
        val raw = headerValue?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        raw.toLongOrNull()?.let { seconds ->
            return (seconds * 1000L).coerceAtLeast(0L)
        }
        return try {
            val targetInstant = java.time.ZonedDateTime.parse(
                raw,
                java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME
            ).toInstant()
            (targetInstant.toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(0L)
        } catch (_: Exception) {
            null
        }
    }

    private fun readBoundedBodyBytes(body: okhttp3.ResponseBody): ByteArray {
        val declaredContentLength = body.contentLength()
        if (declaredContentLength > MAX_RESPONSE_BODY_BYTES) {
            throw IOException("Page size ($declaredContentLength bytes) exceeds 5 MB limit")
        }
        return body.source().use { source ->
            val buffer = Buffer()
            while (!source.exhausted() && buffer.size < MAX_RESPONSE_BODY_BYTES) {
                val bytesRead = source.read(buffer, 8192L)
                if (bytesRead == -1L) break
            }
            if (!source.exhausted()) {
                throw IOException("Page content exceeds 5 MB limit")
            }
            buffer.readByteArray()
        }
    }

    private suspend fun okhttp3.Call.awaitResponse(): okhttp3.Response =
        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { cancel() }
            enqueue(object : okhttp3.Callback {
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    if (cont.isActive) {
                        cont.resume(response) { _, value, _ -> value.close() }
                    } else {
                        response.close()
                    }
                }

                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    if (cont.isActive) {
                        cont.resumeWith(Result.failure(e))
                    }
                }
            })
        }

    internal fun buildHttpRequest(
        page: WebPage,
        includeCacheHeaders: Boolean
    ): Request {
        val userAgent = resolveUserAgent(page.isDesktopMode)
        val isMobileHeader = if (page.isDesktopMode) "?0" else "?1"
        val platformHeader = if (page.isDesktopMode) "\"Windows\"" else "\"Android\""

        val requestBuilder = Request.Builder()
            .url(page.url)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,application/rss+xml,application/atom+xml,*/*;q=0.8")
            .header("Accept-Language", resolveSystemAcceptLanguage())
            .header("Sec-Ch-Ua", "\"Chromium\";v=\"${NetworkClient.CHROME_MAJOR_VERSION}\", \"Google Chrome\";v=\"${NetworkClient.CHROME_MAJOR_VERSION}\", \"Not-A.Brand\";v=\"99\"")
            .header("Sec-Ch-Ua-Mobile", isMobileHeader)
            .header("Sec-Ch-Ua-Platform", platformHeader)
            .header("Upgrade-Insecure-Requests", "1")

        if (includeCacheHeaders && page.lastEtag.isNotBlank()) {
            requestBuilder.header("If-None-Match", page.lastEtag)
        }
        if (includeCacheHeaders && page.lastModifiedHeader.isNotBlank()) {
            requestBuilder.header("If-Modified-Since", page.lastModifiedHeader)
        }

        // Apply per-page custom headers directly to this request without mutating global CookieManager
        val customHeaderNames = mutableSetOf<String>()
        if (page.customHeaders.isNotBlank()) {
            page.customHeaders.lines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotBlank() && trimmed.contains(':')) {
                    val headerName = trimmed.substringBefore(':').trim()
                    val headerVal = trimmed.substringAfter(':').trim()
                    if (headerName.isNotBlank() && headerVal.isNotBlank()) {
                        requestBuilder.header(headerName, headerVal)
                        customHeaderNames.add(headerName)
                    }
                }
            }
        }

        if (customHeaderNames.isNotEmpty()) {
            page.url.toHttpUrlOrNull()?.let { originUrl ->
                requestBuilder.tag(
                    NetworkClient.RedirectHeaderGuard::class.java,
                    NetworkClient.RedirectHeaderGuard(
                        originHost = originUrl.host,
                        originIsHttps = originUrl.isHttps,
                        headerNames = customHeaderNames
                    )
                )
            }
        }

        return requestBuilder.build()
    }

    private suspend fun fetchRawHttp(
        page: WebPage,
        context: Context?,
        includeCacheHeaders: Boolean
    ): RawHttpResponse {
        return try {
            val client = NetworkClient.getClientForPage(page)
            val request = buildHttpRequest(page, includeCacheHeaders)
            client.newCall(request).awaitResponse().use { response ->
                val statusCode = response.code
                val finalRedirectedUrl = response.request.url.toString()

                if (statusCode == 304) {
                    val newEtag = response.header("ETag").orEmpty().ifBlank { page.lastEtag }
                    val newLastMod = response.header("Last-Modified").orEmpty().ifBlank { page.lastModifiedHeader }
                    return RawHttpResponse.NotModified(newEtag, newLastMod)
                }

                if (!response.isSuccessful) {
                    val cfMitigated = response.header("cf-mitigated").orEmpty()
                    val serverHeader = response.header("Server").orEmpty()
                    val previewBody = if (statusCode == 403 || statusCode == 503) {
                        runCatching { response.peekBody(8192L).string().lowercase(Locale.ROOT) }.getOrDefault("")
                    } else {
                        ""
                    }
                    val isBotChallenge = cfMitigated.equals("challenge", ignoreCase = true) ||
                            ((statusCode == 403 || statusCode == 503) && (
                                    serverHeader.contains("cloudflare", ignoreCase = true) ||
                                            previewBody.contains("just a moment") ||
                                            previewBody.contains("checking your browser") ||
                                            previewBody.contains("cf-browser-verification") ||
                                            previewBody.contains("ddos-guard")
                                    ))
                    if (isBotChallenge) {
                        return RawHttpResponse.Failure(
                            error = NetworkError.CloudflareBlocked(
                                context?.getString(R.string.error_cloudflare)
                                    ?: "Bot protection active (Cloudflare)"
                            ),
                            statusCode = statusCode
                        )
                    }
                    val retryAfterMs = parseRetryAfterMs(response.header("Retry-After"))
                    val reason = response.message.trim()
                    val errorMsg = if (reason.isNotEmpty()) "HTTP $statusCode: $reason" else "HTTP $statusCode"
                    return RawHttpResponse.Failure(
                        error = NetworkError.fromThrowable(IOException(errorMsg), page.url, context),
                        statusCode = statusCode,
                        retryAfterMs = retryAfterMs
                    )
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                if (contentType.isNotBlank() &&
                    !contentType.contains("text") &&
                    !contentType.contains("html") &&
                    !contentType.contains("xml") &&
                    !contentType.contains("json") &&
                    !contentType.contains("javascript")
                ) {
                    throw IOException("Unsupported Content-Type: ${contentType.substringBefore(';')}")
                }

                val body = response.body
                // Keep headerCharset null when omitted so Jsoup detects <meta charset> and BOM
                val headerCharset = body.contentType()?.charset()?.name()
                val rawBytes = readBoundedBodyBytes(body)

                RawHttpResponse.Html(
                    rawBytes = rawBytes,
                    headerCharset = headerCharset,
                    finalUrl = finalRedirectedUrl,
                    etag = response.header("ETag").orEmpty(),
                    lastModified = response.header("Last-Modified").orEmpty(),
                    statusCode = statusCode
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val networkError = NetworkError.fromThrowable(e, page.url, context)
            val statusCode = if (networkError is NetworkError.HttpError) {
                networkError.statusCode
            } else if (e.message?.contains("HTTP ") == true) {
                Regex("""HTTP (\d+)""").find(e.message.orEmpty())?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
            } else -1
            RawHttpResponse.Failure(networkError, statusCode)
        }
    }

    private data class InspectionDocumentLoad(
        val doc: Document? = null,
        val feedPlainText: String? = null,
        val pageTitle: String? = null,
        val error: NetworkError? = null
    )

    private suspend fun loadDocumentForInspection(
        page: WebPage,
        context: Context,
        anyCssMissing: (Document) -> Boolean
    ): InspectionDocumentLoad {
        if (LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, page)) {
            return InspectionDocumentLoad(
                error = NetworkError.LocalNetworkPermissionRequired(
                    context.getString(R.string.error_local_network_permission)
                )
            )
        }

        val httpResponse = fetchRawHttp(page, context, includeCacheHeaders = false)
        var doc: Document? = null
        var feedPlainText: String? = null
        var pageTitle: String? = null
        var failureError: NetworkError? = null
        var shouldFallbackToWebView = false

        when (httpResponse) {
            is RawHttpResponse.Html -> {
                val parsed = HtmlContentExtractor.parseDocumentFromBytes(
                    rawBytes = httpResponse.rawBytes,
                    headerCharset = httpResponse.headerCharset,
                    baseUrl = httpResponse.finalUrl
                )
                pageTitle = parsed.title().trim().takeIf { it.isNotBlank() }
                    ?: parsed.select("h1").first()?.text()?.trim()?.takeIf { it.isNotBlank() }
                val parsedFeed = if (isRssOrAtomFeed(parsed, httpResponse.rawBytes)) {
                    parseRssOrAtom(
                        rawBytes = httpResponse.rawBytes,
                        headerCharset = httpResponse.headerCharset,
                        baseUrl = httpResponse.finalUrl
                    ).takeIf { it.isNotBlank() }
                } else {
                    null
                }
                if (parsedFeed != null) {
                    feedPlainText = parsedFeed
                } else {
                    doc = parsed
                    val bodyText = parsed.body().text()
                    if (isChallengeOrSpaPlaceholder(bodyText) ||
                        bodyText.trim().length < 40 ||
                        anyCssMissing(parsed)
                    ) {
                        shouldFallbackToWebView = true
                    }
                }
            }
            is RawHttpResponse.NotModified -> {}
            is RawHttpResponse.Failure -> {
                failureError = httpResponse.error
                if (failureError is NetworkError.CloudflareBlocked || httpResponse.statusCode == 403) {
                    shouldFallbackToWebView = true
                }
            }
        }

        val isNetworkAlive = failureError !is NetworkError.DnsFailure &&
                failureError !is NetworkError.SslFailure &&
                failureError !is NetworkError.LocalNetworkPermissionRequired &&
                (httpResponse as? RawHttpResponse.Failure)?.statusCode != 404

        if (page.useJsRender && shouldFallbackToWebView && isNetworkAlive) {
            val renderedHtml = WebViewContentFetcher.fetchRawHtml(
                context = context,
                page = page,
                timeoutMs = WebViewContentFetcher.DEFAULT_TIMEOUT_MS
            )
            if (!renderedHtml.isNullOrBlank()) {
                val parsedRendered = Jsoup.parse(renderedHtml, page.url)
                doc = parsedRendered
                pageTitle = parsedRendered.title().trim().takeIf { it.isNotBlank() }
                    ?: parsedRendered.select("h1").first()?.text()?.trim()?.takeIf { it.isNotBlank() }
                            ?: pageTitle
                failureError = null
            }
        }

        if (doc == null && feedPlainText == null) {
            return InspectionDocumentLoad(
                error = failureError ?: NetworkError.General(
                    originalMessage = "",
                    userMessage = context.getString(R.string.error_failed_to_load),
                    messageResId = R.string.error_failed_to_load
                )
            )
        }

        return InspectionDocumentLoad(doc = doc, feedPlainText = feedPlainText, pageTitle = pageTitle)
    }

    suspend fun inspectIgnoreRules(
        page: WebPage,
        rulesText: String,
        context: Context
    ): IgnoreRulesInspectionResult = withContext(Dispatchers.IO) {
        val rawRules = rulesText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (rawRules.isEmpty()) {
            return@withContext IgnoreRulesInspectionResult(emptyList())
        }

        val cssRules = rawRules.filter { isLikelyCssSelector(it) }
        val loaded = loadDocumentForInspection(page, context) { parsed ->
            cssRules.any { selector ->
                HtmlContentExtractor.safeSelect(parsed, selector).isEmpty() &&
                        HtmlContentExtractor.safeSelect(parsed, selector.replace(" > ", " ")).isEmpty()
            }
        }
        if (loaded.error != null) {
            return@withContext IgnoreRulesInspectionResult(items = emptyList(), error = loaded.error)
        }
        val activeDoc = loaded.doc
        val feedPlainText = loaded.feedPlainText

        val fullPageText = if (feedPlainText != null) {
            sanitizeText(feedPlainText, "")
        } else {
            activeDoc!!.select("script, style, noscript, iframe").remove()
            sanitizeText(activeDoc.body().text(), "")
        }

        val items = rawRules.map { rule ->
            if (isLikelyCssSelector(rule)) {
                if (activeDoc == null) {
                    RuleCheckItem(rule = rule, isCss = true, matchCount = 0, previewText = "")
                } else {
                    var elements = HtmlContentExtractor.safeSelect(activeDoc, rule)
                    if (elements.isEmpty()) {
                        elements = HtmlContentExtractor.safeSelect(activeDoc, rule.replace(" > ", " "))
                    }
                    val preview = sanitizeText(
                        elements.eachText().filter { it.isNotBlank() }.joinToString("\n"),
                        ""
                    )
                    RuleCheckItem(
                        rule = rule,
                        isCss = true,
                        matchCount = elements.size,
                        previewText = preview
                    )
                }
            } else {
                val phrase = stripTextIgnorePrefix(rule)
                if (phrase.length < 2) {
                    RuleCheckItem(rule = rule, isCss = false, matchCount = 0, previewText = "")
                } else {
                    var matchCount = 0
                    var firstSnippet = ""
                    var searchIdx = 0
                    while (true) {
                        val foundIdx = fullPageText.indexOf(
                            phrase,
                            startIndex = searchIdx,
                            ignoreCase = true
                        )
                        if (foundIdx == -1) break
                        if (matchCount == 0) {
                            val ctxStart = (foundIdx - 40).coerceAtLeast(0)
                            val ctxEnd = (foundIdx + phrase.length + 80).coerceAtMost(fullPageText.length)
                            val prefix = if (ctxStart > 0) "\u2026" else ""
                            val suffix = if (ctxEnd < fullPageText.length) "\u2026" else ""
                            firstSnippet = "$prefix${fullPageText.substring(ctxStart, ctxEnd).trim()}$suffix"
                        }
                        matchCount++
                        searchIdx = foundIdx + phrase.length.coerceAtLeast(1)
                    }
                    RuleCheckItem(
                        rule = rule,
                        isCss = false,
                        matchCount = matchCount,
                        previewText = firstSnippet
                    )
                }
            }
        }

        IgnoreRulesInspectionResult(items = items)
    }

    suspend fun inspectTrackRules(
        page: WebPage,
        rulesText: String,
        context: Context
    ): TrackRulesInspectionResult = withContext(Dispatchers.IO) {
        val rawRules = parseTrackSelectors(rulesText)
        val loaded = loadDocumentForInspection(page, context) { parsed ->
            rawRules.any { selector ->
                HtmlContentExtractor.selectTrackElementsWithFallback(parsed, selector).isEmpty()
            }
        }
        if (loaded.error != null) {
            return@withContext TrackRulesInspectionResult(items = emptyList(), error = loaded.error)
        }
        val activeDoc = loaded.doc
        val feedPlainText = loaded.feedPlainText
        val pageTitle = loaded.pageTitle

        if (rawRules.isEmpty()) {
            val fullPreview = if (feedPlainText != null) {
                sanitizeText(feedPlainText, page.ignoreSelector)
            } else {
                HtmlContentExtractor.extractContentFromDocument(activeDoc!!, page.copy(cssSelector = ""), pageTitle).content
            }
            return@withContext TrackRulesInspectionResult(
                items = emptyList(),
                fullPagePreview = fullPreview,
                pageTitle = pageTitle
            )
        }

        if (activeDoc == null) {
            val emptyItems = rawRules.map { sel ->
                RuleCheckItem(rule = sel, isCss = true, matchCount = 0, previewText = "")
            }
            return@withContext TrackRulesInspectionResult(items = emptyItems, pageTitle = pageTitle)
        }

        activeDoc.select("script, style, noscript, iframe").remove()
        val ignoreCssSelectors = parseIgnoreRules(page.ignoreSelector).cssSelectors
        for (ignoreSel in ignoreCssSelectors) {
            try {
                val matched = activeDoc.select(ignoreSel)
                if (matched.isNotEmpty()) {
                    matched.remove()
                } else {
                    activeDoc.select(ignoreSel.replace(" > ", " ")).remove()
                }
            } catch (_: Exception) {}
        }

        val items = rawRules.map { selector ->
            val elements = HtmlContentExtractor.selectTrackElementsWithFallback(activeDoc, selector)
            val preview = sanitizeText(
                elements.eachText().filter { it.isNotBlank() }.joinToString("\n"),
                page.ignoreSelector
            )
            RuleCheckItem(
                rule = selector,
                isCss = true,
                matchCount = elements.size,
                previewText = preview
            )
        }

        TrackRulesInspectionResult(items = items, pageTitle = pageTitle)
    }

    private suspend fun fetchContentOnce(page: WebPage, context: Context? = null): FetchResult {
        val userAgent = resolveUserAgent(page.isDesktopMode)
        val client = NetworkClient.getClientForPage(page)

        return when (val httpResult = fetchRawHttp(page, context, includeCacheHeaders = true)) {
            is RawHttpResponse.NotModified -> {
                FetchResult.NotModified(httpResult.etag, httpResult.lastModified)
            }
            is RawHttpResponse.Failure -> {
                FetchResult.Failure(httpResult.error, httpResult.statusCode, httpResult.retryAfterMs)
            }
            is RawHttpResponse.Html -> {
                val rawBytes = httpResult.rawBytes
                val finalRedirectedUrl = httpResult.finalUrl
                val newEtag = httpResult.etag
                val newLastMod = httpResult.lastModified
                val statusCode = httpResult.statusCode

                val doc: Document = HtmlContentExtractor.parseDocumentFromBytes(rawBytes, httpResult.headerCharset, finalRedirectedUrl)
                val pageTitle = doc.title().trim().takeIf { it.isNotBlank() }
                    ?: doc.select("h1").first()?.text()?.trim()?.takeIf { it.isNotBlank() }
                val faviconUrl = FaviconStore.extractFaviconUrlFromDocument(doc, finalRedirectedUrl)

                // SAMSUNG DOCS AUTO-RESOLVER (locale-independent to avoid false diffs on UI language changes)
                if (page.url.contains("doc.samsungmobile.com", ignoreCase = true)) {
                    val searchableHtml = doc.outerHtml()
                    var subPath = Regex("""([A-Za-z0-9_-]+/\d+/eng\.html)""", RegexOption.IGNORE_CASE)
                        .find(searchableHtml)?.groupValues?.get(1)

                    if (subPath.isNullOrBlank()) {
                        subPath = Regex("""([A-Za-z0-9_-]+/\d+/[a-z0-9-]+\.html)""", RegexOption.IGNORE_CASE)
                            .find(searchableHtml)?.groupValues?.get(1)
                    }

                    if (!subPath.isNullOrBlank()) {
                        val subUrl = "https://doc.samsungmobile.com/${subPath.trimStart('/')}"
                        try {
                            val subReq = Request.Builder()
                                .url(subUrl)
                                .header("User-Agent", userAgent)
                                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                                .header("Accept-Language", "en-US,en;q=0.9")
                                .get()
                                .build()

                            client.newCall(subReq).awaitResponse().use { subResp ->
                                if (subResp.isSuccessful) {
                                    val subBody = subResp.body
                                    val subHeaderCharset = subBody.contentType()?.charset()?.name()
                                    val subBytes = readBoundedBodyBytes(subBody)
                                    if (subBytes.isNotEmpty()) {
                                        val subDoc = HtmlContentExtractor.parseDocumentFromBytes(subBytes, subHeaderCharset, subUrl)
                                        subDoc.select("script, style, noscript, iframe, header, footer").remove()
                                        val extractedChangelog = sanitizeText(subDoc.body().text(), page.ignoreSelector)
                                        if (extractedChangelog.isNotBlank()) {
                                            val challengeDetected = isChallengeOrSpaPlaceholder(extractedChangelog)
                                            val regexResult = applyRegexFilterDetailed(extractedChangelog, page.regexPattern)
                                            val resolvedTitle = subDoc.title().trim().takeIf { it.isNotBlank() }
                                                ?: subDoc.select("h1, h2").first()?.text()?.trim()

                                            return FetchResult.Success(
                                                content = regexResult.content,
                                                etag = newEtag,
                                                lastModified = newLastMod,
                                                statusCode = subResp.code,
                                                contentLengthBytes = regexResult.content.toByteArray(Charsets.UTF_8).size.toLong(),
                                                finalUrl = finalRedirectedUrl,
                                                pageTitle = resolvedTitle ?: pageTitle,
                                                regexMatched = regexResult.matched,
                                                regexInvalid = regexResult.isInvalidPattern,
                                                faviconUrl = faviconUrl,
                                                isChallengeDetected = challengeDetected
                                            )
                                        }
                                    }
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to resolve Samsung sub-language doc: ${e.message}")
                        }
                    }
                }

                // 1. RSS AND ATOM AUTO-PARSER
                if (isRssOrAtomFeed(doc, rawBytes)) {
                    val rssContent = parseRssOrAtom(rawBytes, httpResult.headerCharset, finalRedirectedUrl)
                    if (rssContent.isNotBlank()) {
                        val sanitizedRss = sanitizeText(rssContent, page.ignoreSelector)
                        val challengeDetected = isChallengeOrSpaPlaceholder(sanitizedRss)
                        val regexResult = applyRegexFilterDetailed(sanitizedRss, page.regexPattern)
                        return FetchResult.Success(
                            content = regexResult.content,
                            etag = newEtag,
                            lastModified = newLastMod,
                            statusCode = statusCode,
                            contentLengthBytes = regexResult.content.toByteArray(Charsets.UTF_8).size.toLong(),
                            finalUrl = finalRedirectedUrl,
                            pageTitle = pageTitle,
                            regexMatched = regexResult.matched,
                            regexInvalid = regexResult.isInvalidPattern,
                            faviconUrl = faviconUrl,
                            isChallengeDetected = challengeDetected
                        )
                    }
                }

                val extracted = HtmlContentExtractor.extractContentFromDocument(doc, page, pageTitle)
                val challengeDetected = isChallengeOrSpaPlaceholder(extracted.content)
                val regexResult = applyRegexFilterDetailed(extracted.content, page.regexPattern)

                FetchResult.Success(
                    content = regexResult.content,
                    etag = newEtag,
                    lastModified = newLastMod,
                    statusCode = statusCode,
                    contentLengthBytes = regexResult.content.toByteArray(Charsets.UTF_8).size.toLong(),
                    finalUrl = finalRedirectedUrl,
                    pageTitle = extracted.pageTitle,
                    regexMatched = regexResult.matched,
                    regexInvalid = regexResult.isInvalidPattern,
                    selectorMatched = extracted.selectorMatched,
                    faviconUrl = extracted.faviconUrl ?: faviconUrl,
                    isChallengeDetected = challengeDetected
                )
            }
        }
    }

    internal fun extractContentFromHtml(
        html: String,
        baseUrl: String,
        page: WebPage
    ): ExtractedHtmlContent =
        HtmlContentExtractor.extractContentFromHtml(html, baseUrl, page)

    internal data class RegexFilterResult(
        val content: String,
        val matched: Boolean?,
        val isInvalidPattern: Boolean = false
    )

    private class RegexTimeoutException : RuntimeException("Regex execution exceeded deadline")

    private class DeadlineCharSequence(
        private val delegate: CharSequence,
        private val deadlineNanos: Long
    ) : CharSequence {

        private var accessCount: Int = 0

        override val length: Int
            get() = delegate.length

        private fun checkDeadline(force: Boolean = false) {
            if (force || (accessCount++ and 0x3FF) == 0) {
                if (System.nanoTime() >= deadlineNanos) {
                    throw RegexTimeoutException()
                }
            }
        }

        override fun get(index: Int): Char {
            checkDeadline()
            return delegate[index]
        }

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
            checkDeadline(force = true)
            return DeadlineCharSequence(delegate.subSequence(startIndex, endIndex), deadlineNanos)
        }

        override fun toString(): String {
            checkDeadline(force = true)
            return delegate.toString()
        }
    }

    internal suspend fun applyRegexFilterDetailed(
        text: String,
        pattern: String,
        timeoutMs: Long = 2000L
    ): RegexFilterResult {
        if (pattern.isBlank()) return RegexFilterResult(content = text, matched = null)
        return withContext(Dispatchers.Default) {
            try {
                withTimeout(timeoutMs.milliseconds) {
                    val deadlineNanos = System.nanoTime() + (timeoutMs * 1_000_000L)
                    val guardedInput = DeadlineCharSequence(text, deadlineNanos)
                    val regex = Regex(pattern, setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
                    val matches = mutableListOf<String>()
                    var totalChars = 0
                    for (match in regex.findAll(guardedInput)) {
                        ensureActive()
                        val value = match.value.trim()
                        if (value.isNotBlank()) {
                            if (matches.size >= MAX_REGEX_MATCHES) break
                            val sepLen = if (matches.isEmpty()) 0 else 1
                            val projected = totalChars + sepLen + value.length
                            if (projected > MAX_REGEX_OUTPUT_CHARS) {
                                val remaining = MAX_REGEX_OUTPUT_CHARS - totalChars - sepLen
                                if (remaining > 0) {
                                    matches.add(value.take(remaining))
                                }
                                break
                            }
                            matches.add(value)
                            totalChars = projected
                        }
                    }
                    if (matches.isNotEmpty()) {
                        RegexFilterResult(content = matches.joinToString("\n"), matched = true)
                    } else {
                        RegexFilterResult(content = "", matched = false)
                    }
                }
            } catch (_: RegexTimeoutException) {
                try {
                    Log.e(TAG, "Regex execution timed out for pattern: $pattern")
                } catch (_: Exception) {}
                RegexFilterResult(content = "", matched = false)
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                try {
                    Log.e(TAG, "Regex execution timed out for pattern: $pattern")
                } catch (_: Exception) {}
                RegexFilterResult(content = "", matched = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                try {
                    Log.w(TAG, "Invalid Regex pattern: $pattern", e)
                } catch (_: Exception) {}
                RegexFilterResult(content = "", matched = false, isInvalidPattern = true)
            }
        }
    }

    suspend fun applyRegexFilter(text: String, pattern: String): String =
        applyRegexFilterDetailed(text, pattern).content

    internal fun isRssOrAtomFeed(doc: Document, rawBytes: ByteArray): Boolean =
        HtmlContentExtractor.isRssOrAtomFeed(doc, rawBytes)

    internal fun parseRssOrAtom(rawBytes: ByteArray, headerCharset: String?, baseUrl: String): String =
        HtmlContentExtractor.parseRssOrAtom(rawBytes, headerCharset, baseUrl)

    fun hasContentChanged(page: WebPage, previousContent: String, newContent: String): Boolean =
        TriggerEvaluator.hasContentChanged(page, previousContent, newContent)

    fun extractNumber(text: String): Double? = PriceParser.extractNumber(text)

    fun extractStockStatus(text: String): StockStatus = StockParser.extractStockStatus(text)

    fun extractPrice(text: String): Double? = PriceParser.extractPrice(text)

    fun extractCurrencySymbol(text: String): String = PriceParser.extractCurrencySymbol(text)

    fun formatPrice(price: Double?, currency: String = ""): String =
        PriceParser.formatPrice(price, currency)

    fun detectFiredTriggers(
        page: WebPage,
        oldContent: String,
        newContent: String,
        resources: android.content.res.Resources
    ): List<TriggerAttribution> =
        TriggerEvaluator.detectFiredTriggers(page, oldContent, newContent, resources)
}