package com.serhiizbarazkyi.mutate

import android.content.Context
import android.util.Log
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.data.NetworkError
import com.serhiizbarazkyi.mutate.util.ContentFilterDictionary
import com.serhiizbarazkyi.mutate.util.FaviconStore
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.generateDiff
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
import org.jsoup.nodes.Element
import java.io.ByteArrayInputStream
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
        val faviconUrl: String? = null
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

enum class StockStatus {
    IN_STOCK,
    PRE_ORDER,
    OUT_OF_STOCK,
    UNKNOWN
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
    private const val TITLE_LINE_PREFIX = "Title:"
    const val TEXT_IGNORE_PREFIX = "text:"

    private val FILE_EXTENSIONS_REGEX = Regex(
        """(?i)\.(apk|bin|trx|zip|pdf|exe|tar\.gz|tgz|gz|7z|rar|dmg|pkg|iso|msi|img|ipk|deb|rpm)(\?|#|$)"""
    )

    private val PRICE_NUMBER_REGEX = Regex(
        """(?<!\d)(\d{1,3}(?:[ \t\u00A0\u202F\u2009.,]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)(?!\d)"""
    )
    private val CURRENCY_NEARBY_REGEX = Regex(
        """[€$£₴₽¥₹₺₩]|(?<!\p{L})(?:грн(?!\p{L})\.?|руб(?!\p{L})\.?|uah|usd|eur|злотих|zł|pln|gbp|czk|kč|jpy|inr|try|krw|chf)(?!\p{L})""",
        RegexOption.IGNORE_CASE
    )
    private val KEYWORD_NEARBY_REGEX = Regex(
        """(?<!\p{L})(?:цін[аиуе]|price|cost|зараз|now|всього|разом|до\s+сплати|amount)(?!\p{L})""",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_CURRENCY_PREFIX_REGEX = Regex(
        """(?:[€$£₴₽¥₹₺₩]|(?<!\p{L})(?:uah|usd|eur|pln|gbp|czk|jpy|inr|try|krw|chf))[ \t\u00A0\u202F\u2009]*[:\-]?[ \t\u00A0\u202F\u2009]*$""",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_CURRENCY_SUFFIX_REGEX = Regex(
        """^[ \t\u00A0\u202F\u2009]*(?:[€$£₴₽¥₹₺₩]|(?:\u0433\u0440\u043D(?!\p{L})\.?|\u0440\u0443\u0431(?!\p{L})\.?|uah|usd|eur|\u0437\u043B\u043E\u0442\u0438\u0445|z\u0142|pln|gbp|czk|k\u010D|jpy|inr|try|krw|chf)(?!\p{L}))""",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_KEYWORD_PREFIX_REGEX = Regex(
        """(?<!\p{L})(?:\u0446\u0456\u043D[\u0430\u0438\u0443\u0435]|price|cost|\u0437\u0430\u0440\u0430\u0437|now|\u0432\u0441\u044C\u043E\u0433\u043E|\u0440\u0430\u0437\u043E\u043C|\u0434\u043E\s+\u0441\u043F\u043B\u0430\u0442\u0438|amount)[ \t\u00A0\u202F\u2009]*[:=\-]?[ \t\u00A0\u202F\u2009]*$""",
        RegexOption.IGNORE_CASE
    )
    private val DELIVERY_LINE_REGEX = Regex(
        """(?<!\p{L})(?:delivery|shipping|postage|freight|\u0434\u043E\u0441\u0442\u0430\u0432\u043A[\u0430\u0438\u0443]|\u043F\u0435\u0440\u0435\u0441\u0438\u043B\u043A[\u0430\u0438])(?!\p{L})""",
        RegexOption.IGNORE_CASE
    )
    private val NUMBER_EXTRACT_REGEX = Regex(
        """(?<![\d-])(-?(?:\d{1,3}(?:[ \t\u00A0\u202F\u2009.,]\d{3})*(?:[.,]\d+)?|\d+(?:[.,]\d+)?))(?!\d)"""
    )
    private val VALID_SIMPLE_CSS_PREFIX_REGEX = Regex("""^(?:\.[A-Za-z_-]|#[A-Za-z_-]|\[[^]]+])""")
    val ITEM_COUNT_REGEX = Regex("""(?i)Items found:\s*(\d+)""")

    private val DOWNLOAD_KEYWORDS = listOf(
        "download", "завантажити", "скачать", "firmware", "driver", "прошивка", "драйвер", "release"
    )

    data class ParsedIgnoreRules(
        val cssSelectors: List<String>,
        val textPhrases: List<String>
    )

    fun formatTextIgnoreRule(phrase: String): String {
        val cleaned = phrase.trim()
        return if (cleaned.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) {
            cleaned
        } else {
            "$TEXT_IGNORE_PREFIX$cleaned"
        }
    }

    fun stripTextIgnorePrefix(rule: String): String {
        val trimmed = rule.trim()
        return if (trimmed.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) {
            trimmed.substring(TEXT_IGNORE_PREFIX.length).trim()
        } else {
            trimmed
        }
    }

    fun parseIgnoreRules(rules: String): ParsedIgnoreRules {
        if (rules.isBlank()) return ParsedIgnoreRules(emptyList(), emptyList())

        val cssList = mutableListOf<String>()
        val phraseList = mutableListOf<String>()

        for (rawLine in rules.lines()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue

            if (line.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) {
                val phrase = line.substring(TEXT_IGNORE_PREFIX.length).trim()
                if (phrase.isNotEmpty()) {
                    phraseList.add(phrase)
                }
            } else if (isLikelyCssSelector(line)) {
                cssList.add(line)
            } else {
                phraseList.add(line)
            }
        }

        return ParsedIgnoreRules(cssList, phraseList)
    }

    private val KNOWN_HTML_TAGS = setOf(
        "a", "abbr", "address", "article", "aside", "audio", "b", "bdi", "bdo", "blockquote",
        "body", "br", "button", "canvas", "caption", "cite", "code", "col", "colgroup",
        "data", "datalist", "dd", "del", "details", "dfn", "dialog", "div", "dl", "dt",
        "em", "embed", "fieldset", "figcaption", "figure", "footer", "form",
        "h1", "h2", "h3", "h4", "h5", "h6", "head", "header", "hgroup", "hr", "html",
        "i", "iframe", "img", "input", "ins", "kbd", "label", "legend", "li", "link",
        "main", "map", "mark", "menu", "meta", "meter", "nav", "noscript", "object", "ol",
        "optgroup", "option", "output", "p", "picture", "pre", "progress", "q", "rp", "rt",
        "ruby", "s", "samp", "script", "search", "section", "select", "slot", "small",
        "source", "span", "strong", "style", "sub", "summary", "sup", "svg",
        "table", "tbody", "td", "template", "textarea", "tfoot", "th", "thead", "time",
        "title", "tr", "track", "u", "ul", "var", "video", "wbr"
    )

    private val CUSTOM_ELEMENT_TAG_REGEX = Regex("""^[a-z][a-z0-9]*-[a-z0-9-]+$""")

    fun isLikelyCssSelector(rule: String): Boolean {
        val trimmed = rule.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) return false

        if (trimmed.any { it in '\u0400'..'\u04FF' }) return false

        if (trimmed.contains("!") || trimmed.contains("?") || trimmed.contains(";") ||
            trimmed.contains("\u2026")
        ) {
            return false
        }

        val hasCssSymbols = trimmed.any { it in setOf('.', '#', '[', ']', '>', ':', '~', '+', ',', '=') }
        val tokens = trimmed.split(Regex("""\s+"""))

        if ((trimmed.startsWith(".") || trimmed.startsWith("#") || trimmed.startsWith("[")) &&
            !VALID_SIMPLE_CSS_PREFIX_REGEX.containsMatchIn(trimmed)
        ) {
            return false
        }

        if (!hasCssSymbols && (trimmed.contains("\"") || trimmed.contains("'"))) {
            return false
        }

        return try {
            org.jsoup.select.QueryParser.parse(trimmed)
            hasCssSymbols || (
                    tokens.size == 1 && (
                            trimmed in KNOWN_HTML_TAGS ||
                                    CUSTOM_ELEMENT_TAG_REGEX.matches(trimmed)
                            )
                    )
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeText(rawText: String, ignoreRules: String = ""): String {
        val ignorePhrases = parseIgnoreRules(ignoreRules).textPhrases

        return rawText.lines()
            .map { line ->
                var text = line

                for (phrase in ignorePhrases) {
                    if (phrase.length >= 2) {
                        text = text.replace(phrase, "", ignoreCase = true)
                        val trimmedPunctuation = phrase.trimEnd('.', '!', '?', ';', ',')
                        if (trimmedPunctuation != phrase && trimmedPunctuation.length >= 2) {
                            text = text.replace(trimmedPunctuation, "", ignoreCase = true)
                        }
                    }
                }
                text.replace(Regex("""\s*\.\s*\."""), ".")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .trim()
    }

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
                    val needsFallback = !result.regexInvalid && (
                            result.selectorMatched == false ||
                                    (!isSoleNewFile && needsJsRenderFallback(result.content, page)) ||
                                    (isSoleNewFile && isChallengeOrSpaPlaceholder(result.content))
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

    internal fun isChallengeOrSpaPlaceholder(content: String): Boolean {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase()

        val hasCloudflareSignature = trimmed.length <= 1500 && (
                (lower.contains("cloudflare") && lower.contains("ray id")) ||
                        lower.contains("attention required! | cloudflare")
                )
        if (hasCloudflareSignature) return true

        // Generic challenge/noscript phrases in long articles must not trigger WebView or CloudflareBlocked
        if (trimmed.length > 600) return false

        return lower.contains("just a moment") ||
                lower.contains("checking your browser") ||
                lower.contains("verify you are human") ||
                lower.contains("enable javascript") ||
                lower.contains("javascript is required") ||
                lower.contains("\u0443\u0432\u0456\u043c\u043a\u043d\u0456\u0442\u044c javascript")
    }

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

    private fun isRetryable(error: NetworkError?): Boolean = when (error) {
        null,
        is NetworkError.CloudflareBlocked,
        is NetworkError.SslFailure,
        is NetworkError.EmptyContent,
        is NetworkError.LocalNetworkPermissionRequired -> false
        is NetworkError.Timeout,
        is NetworkError.DnsFailure,
        is NetworkError.General -> true
        is NetworkError.HttpError -> error.statusCode in listOf(408, 429, 500, 502, 503, 504)
    }

    private fun safeSelect(root: Element, selector: String): org.jsoup.select.Elements {
        if (selector.isBlank()) return org.jsoup.select.Elements()
        return try {
            root.select(selector)
        } catch (_: Exception) {
            org.jsoup.select.Elements()
        }
    }

    fun parseTrackSelectors(cssSelector: String): List<String> {
        if (cssSelector.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        for (rawLine in cssSelector.lines()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            val current = StringBuilder()
            var parenDepth = 0
            var bracketDepth = 0
            var inSingleQuote = false
            var inDoubleQuote = false
            for (ch in line) {
                when (ch) {
                    '\'' -> if (!inDoubleQuote) inSingleQuote = !inSingleQuote
                    '"' -> if (!inSingleQuote) inDoubleQuote = !inDoubleQuote
                    '(' -> if (!inSingleQuote && !inDoubleQuote) parenDepth++
                    ')' -> if (!inSingleQuote && !inDoubleQuote && parenDepth > 0) parenDepth--
                    '[' -> if (!inSingleQuote && !inDoubleQuote) bracketDepth++
                    ']' -> if (!inSingleQuote && !inDoubleQuote && bracketDepth > 0) bracketDepth--
                }
                if (ch == ',' && !inSingleQuote && !inDoubleQuote && parenDepth == 0 && bracketDepth == 0) {
                    val token = current.toString().trim()
                    if (token.isNotEmpty()) result.add(token)
                    current.clear()
                } else {
                    current.append(ch)
                }
            }
            val tail = current.toString().trim()
            if (tail.isNotEmpty()) result.add(tail)
        }
        return result.distinct()
    }

    private fun selectTrackElementsWithFallback(doc: Document, singleSelector: String): org.jsoup.select.Elements {
        if (singleSelector.isBlank()) return org.jsoup.select.Elements()
        var elements = safeSelect(doc, singleSelector)
        if (elements.isEmpty()) {
            val flexible = singleSelector.replace(" > ", " ")
            elements = safeSelect(doc, flexible)
        }
        if (elements.isEmpty()) {
            val cleanSelector = singleSelector
                .replace(Regex(""":nth-of-type\(\d+\)"""), "")
                .replace(" > ", " ")
                .trim()
            if (cleanSelector.isNotBlank()) {
                elements = safeSelect(doc, cleanSelector)
            }
        }
        if (elements.isEmpty()) {
            val lastSegment = singleSelector.split(">", " ").lastOrNull()
                ?.replace(Regex(""":nth-of-type\(\d+\)"""), "")?.trim().orEmpty()
            // Only fall back to the final segment if it carries an ID or class qualifier,
            // never a bare HTML tag like "div" or "span".
            if (lastSegment.isNotBlank() && (lastSegment.contains('#') || lastSegment.contains('.'))) {
                elements = safeSelect(doc, lastSegment)
            }
        }
        return elements
    }

    private fun extractStandardTextDetailed(doc: Document, cssSelector: String): Pair<String, Boolean> {
        val selectors = parseTrackSelectors(cssSelector)
        if (selectors.isEmpty()) return doc.body().text() to true

        val extractedBlocks = mutableListOf<String>()
        var matchedAny = false
        for (sel in selectors) {
            val elements = selectTrackElementsWithFallback(doc, sel)
            if (elements.isNotEmpty()) {
                matchedAny = true
                val blockText = elements.text().trim()
                if (blockText.isNotEmpty()) {
                    extractedBlocks.add(blockText)
                }
            }
        }
        return if (matchedAny) {
            extractedBlocks.joinToString("\n") to true
        } else {
            "" to false
        }
    }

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

    private fun parseDocumentFromBytes(
        rawBytes: ByteArray,
        headerCharset: String?,
        baseUrl: String
    ): Document = ByteArrayInputStream(rawBytes).use { stream ->
        Jsoup.parse(stream, headerCharset, baseUrl)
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
                        runCatching { response.peekBody(8192L).string().lowercase() }.getOrDefault("")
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

                val contentType = response.header("Content-Type").orEmpty().lowercase()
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
                val parsed = parseDocumentFromBytes(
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
                safeSelect(parsed, selector).isEmpty() &&
                        safeSelect(parsed, selector.replace(" > ", " ")).isEmpty()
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
                    var elements = safeSelect(activeDoc, rule)
                    if (elements.isEmpty()) {
                        elements = safeSelect(activeDoc, rule.replace(" > ", " "))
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
                selectTrackElementsWithFallback(parsed, selector).isEmpty()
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
                extractContentFromDocument(activeDoc!!, page.copy(cssSelector = ""), pageTitle).content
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
                activeDoc.select(ignoreSel).remove()
                activeDoc.select(ignoreSel.replace(" > ", " ")).remove()
            } catch (_: Exception) {}
        }

        val items = rawRules.map { selector ->
            val elements = selectTrackElementsWithFallback(activeDoc, selector)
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

                val doc: Document = parseDocumentFromBytes(rawBytes, httpResult.headerCharset, finalRedirectedUrl)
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
                                        val subDoc = parseDocumentFromBytes(subBytes, subHeaderCharset, subUrl)
                                        subDoc.select("script, style, noscript, iframe, header, footer").remove()
                                        val extractedChangelog = sanitizeText(subDoc.body().text(), page.ignoreSelector)
                                        if (extractedChangelog.isNotBlank()) {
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
                                                faviconUrl = faviconUrl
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
                            faviconUrl = faviconUrl
                        )
                    }
                }

                val extracted = extractContentFromDocument(doc, page, pageTitle)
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
                    faviconUrl = extracted.faviconUrl ?: faviconUrl
                )
            }
        }
    }

    internal data class ExtractedHtmlContent(
        val content: String,
        val pageTitle: String?,
        val selectorMatched: Boolean,
        val faviconUrl: String? = null
    )

    internal fun extractContentFromHtml(
        html: String,
        baseUrl: String,
        page: WebPage
    ): ExtractedHtmlContent {
        val doc: Document = Jsoup.parse(html, baseUrl)
        val pageTitle = doc.title().trim().takeIf { it.isNotBlank() }
            ?: doc.select("h1").first()?.text()?.trim()?.takeIf { it.isNotBlank() }
        return extractContentFromDocument(doc, page, pageTitle)
    }

    private fun extractContentFromDocument(
        doc: Document,
        page: WebPage,
        pageTitle: String?
    ): ExtractedHtmlContent {
        val activeTriggers = page.getActiveTriggerTypes().ifEmpty { setOf(page.triggerType) }
        val faviconUrl = FaviconStore.extractFaviconUrlFromDocument(
            doc,
            doc.location().ifBlank { page.url }
        )

        doc.select("script, style, noscript, iframe").remove()

        val cssSelectors = parseIgnoreRules(page.ignoreSelector).cssSelectors
        for (selector in cssSelectors) {
            try {
                doc.select(selector).remove()
                val flexible = selector.replace(" > ", " ")
                doc.select(flexible).remove()
            } catch (_: Exception) {}
        }

        val detectedFiles = if (TriggerType.NEW_FILE in activeTriggers) {
            extractDownloadFiles(doc, page.cssSelector)
        } else {
            emptyList()
        }
        if (TriggerType.NEW_FILE in activeTriggers && activeTriggers.size == 1) {
            val trackCssSelectors = parseTrackSelectors(page.cssSelector)
            val areaMatched = if (trackCssSelectors.isEmpty()) {
                val bodyText = doc.body().text().trim()
                detectedFiles.isNotEmpty() ||
                        (bodyText.length >= 40 && !isChallengeOrSpaPlaceholder(bodyText))
            } else {
                trackCssSelectors.any { selectTrackElementsWithFallback(doc, it).isNotEmpty() }
            }
            return ExtractedHtmlContent(
                content = detectedFiles.joinToString("\n"),
                pageTitle = pageTitle,
                selectorMatched = areaMatched,
                faviconUrl = faviconUrl
            )
        }

        val fullPageFallbackText = if (page.cssSelector.isBlank()) {
            doc.body().text().trim()
        } else {
            ""
        }

        // Avoid broad substring wildcards like '[class*=footer]' or '[class*=privacy]'
        // because root SPA wrappers often carry classes such as 'page-footer-layout' or 'privacy-ready'.
        if (page.cssSelector.isBlank()) {
            doc.select("header, footer, nav, aside").remove()
            doc.select("#footer, .footer, #subfooter, .subfooter, #copyright, .copyright, #privacy-banner, .privacy-banner, #cookie-banner, .cookie-banner").remove()
            doc.select("[class*='-ad-'], [class^='ad-'], [class$='-ad'], [class*='_ad_'], [class^='ad_'], [class$='_ad'], .advertisement, .ads, [id*='-ad-'], [id^='ad-'], [id$='-ad'], [id*='_ad_'], [id^='ad_'], [id$='_ad'], .banner, .social, .counter, .views, .comments, .timer, .timestamp").remove()
        }

        val hasTitleTrigger = TriggerType.TITLE in activeTriggers
        val hasItemCountTrigger = TriggerType.ITEM_COUNT in activeTriggers
        val needsStandardText = activeTriggers.any {
            it != TriggerType.TITLE && it != TriggerType.ITEM_COUNT && it != TriggerType.NEW_FILE
        }

        var selectorMatched = true
        val baseRawResult = if (hasTitleTrigger && activeTriggers.size == 1) {
            val h1Text = doc.select("h1").first()?.text().orEmpty()
            val titleText = doc.title()
            val combined = listOf(h1Text, titleText).filter { it.isNotBlank() }.joinToString(" | ")
            combined.ifBlank { doc.body().text() }
        } else {
            val parts = mutableListOf<String>()

            if (hasTitleTrigger) {
                val h1Text = doc.select("h1").first()?.text().orEmpty()
                val titleText = doc.title()
                val combined = listOf(h1Text, titleText).filter { it.isNotBlank() }.joinToString(" | ")
                val titleLine = "$TITLE_LINE_PREFIX $combined".trim()
                if (titleLine.isNotBlank()) {
                    parts.add(titleLine)
                }
            }

            var itemCountMatched = true
            if (hasItemCountTrigger) {
                val trackSelectors = parseTrackSelectors(page.cssSelector)
                val elements = if (trackSelectors.isEmpty()) {
                    val fallbackSel = "[data-cy*='card'], .card, article, li, [class*='item']"
                    safeSelect(doc, fallbackSel)
                } else {
                    val combined = trackSelectors.flatMap { sel ->
                        safeSelect(doc, sel).ifEmpty { safeSelect(doc, sel.replace(" > ", " ")) }
                    }.distinct()
                    org.jsoup.select.Elements(combined)
                }
                val count = elements.size
                if (trackSelectors.isNotEmpty() && count == 0) {
                    itemCountMatched = false
                }
                val prefix = "Items found: $count"
                val itemCountSummary = if (!needsStandardText) {
                    val sampleTitles = elements.take(5).mapNotNull { el ->
                        val t = el.select("h2, h3, h4, a, strong, [class*='title']").first()?.text()?.trim()
                            ?: el.text().take(50).trim()
                        t.takeIf { it.isNotBlank() }
                    }
                    if (sampleTitles.isNotEmpty()) {
                        "$prefix\n" + sampleTitles.joinToString("\n") { "\u2022 $it" }
                    } else {
                        prefix
                    }
                } else {
                    prefix
                }
                parts.add(itemCountSummary)
            }

            if (needsStandardText || !hasItemCountTrigger) {
                val [extractedText, textMatched] = extractStandardTextDetailed(doc, page.cssSelector)
                val effectiveText = if (extractedText.isBlank() && page.cssSelector.isBlank() && fullPageFallbackText.isNotBlank()) {
                    fullPageFallbackText
                } else {
                    extractedText
                }
                if (effectiveText.isNotBlank()) {
                    parts.add(effectiveText)
                }
                selectorMatched = if (hasItemCountTrigger) {
                    textMatched || itemCountMatched
                } else {
                    textMatched
                }
            } else {
                selectorMatched = itemCountMatched
            }

            parts.joinToString("\n")
        }

        val rawResult = if (detectedFiles.isNotEmpty()) {
            listOf(baseRawResult, detectedFiles.joinToString("\n"))
                .filter { it.isNotBlank() }
                .joinToString("\n")
        } else {
            baseRawResult
        }

        return ExtractedHtmlContent(
            content = sanitizeText(rawResult, page.ignoreSelector),
            pageTitle = pageTitle,
            selectorMatched = selectorMatched,
            faviconUrl = faviconUrl
        )
    }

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
                    for (match in regex.findAll(guardedInput)) {
                        ensureActive()
                        val value = match.value.trim()
                        if (value.isNotBlank()) {
                            matches.add(value)
                        }
                    }
                    if (matches.isNotEmpty()) {
                        RegexFilterResult(content = matches.joinToString("\n"), matched = true)
                    } else {
                        RegexFilterResult(content = "", matched = false)
                    }
                }
            } catch (_: RegexTimeoutException) {
                runCatching { Log.e(TAG, "Regex execution timed out for pattern: $pattern") }
                RegexFilterResult(content = "", matched = false)
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                runCatching { Log.e(TAG, "Regex execution timed out for pattern: $pattern") }
                RegexFilterResult(content = "", matched = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                runCatching { Log.w(TAG, "Invalid Regex pattern: $pattern", e) }
                RegexFilterResult(content = "", matched = false, isInvalidPattern = true)
            }
        }
    }

    suspend fun applyRegexFilter(text: String, pattern: String): String =
        applyRegexFilterDetailed(text, pattern).content

    fun extractDownloadFiles(doc: Document, cssSelector: String = ""): List<String> {
        val selectors = parseTrackSelectors(cssSelector)
        val roots: List<Element> = if (selectors.isNotEmpty()) {
            selectors.flatMap { safeSelect(doc, it) }.distinct().ifEmpty { listOf(doc) }
        } else {
            listOf(doc)
        }

        val links = roots.flatMap { it.select("a[href], button[data-href], a[download]") }.distinct()
        val results = mutableListOf<String>()

        for (link in links) {
            val href = link.attr("abs:href").ifBlank { link.attr("href") }
            val text = link.text().trim()

            val isFileExt = FILE_EXTENSIONS_REGEX.containsMatchIn(href)
            val isDownloadKeyword = DOWNLOAD_KEYWORDS.any {
                href.contains(it, ignoreCase = true) || text.contains(it, ignoreCase = true)
            }

            if (isFileExt || (isDownloadKeyword && href.length > 8)) {
                val fileNameFromUrl = href.substringBefore('?').substringBefore('#').substringAfterLast('/')
                val displayName = when {
                    text.isNotBlank() && text.length in 3..60 -> text
                    fileNameFromUrl.isNotBlank() -> fileNameFromUrl
                    else -> href
                }
                results.add("$displayName ($href)")
            }
        }

        return results.distinct()
    }

    internal fun isRssOrAtomFeed(doc: Document, rawBytes: ByteArray): Boolean {
        val head = String(rawBytes, 0, minOf(rawBytes.size, 1024), Charsets.ISO_8859_1).trimStart()
        val hasXmlFeedRoot = (head.startsWith("<?xml", ignoreCase = true) &&
                (head.contains("<rss", ignoreCase = true) || head.contains("<feed", ignoreCase = true))) ||
                head.startsWith("<rss", ignoreCase = true) ||
                head.startsWith("<feed", ignoreCase = true)
        return hasXmlFeedRoot || (doc.select("rss, channel, feed").isNotEmpty() && doc.select("item, entry").isNotEmpty())
    }

    internal fun parseRssOrAtom(rawBytes: ByteArray, headerCharset: String?, baseUrl: String): String {
        val xmlDoc = ByteArrayInputStream(rawBytes).use { stream ->
            Jsoup.parse(stream, headerCharset, baseUrl, org.jsoup.parser.Parser.xmlParser())
        }
        val items = xmlDoc.select("item, entry")
        if (items.isEmpty()) return ""

        return items.take(40).mapNotNull { item ->
            val title = item.select("title").first()?.text()?.trim()
            val desc = item.select("description, summary").first()?.text()?.trim()
            if (!title.isNullOrBlank()) {
                if (!desc.isNullOrBlank() && desc.length in 10..140 && !desc.contains(title, ignoreCase = true)) {
                    "$title \u2014 $desc"
                } else {
                    title
                }
            } else null
        }.joinToString("\n")
    }

    fun hasContentChanged(page: WebPage, previousContent: String, newContent: String): Boolean {
        val activeTriggers = page.getActiveTriggerTypes().ifEmpty { setOf(TriggerType.ANY_CHANGE) }
        val isPageBecameAvailable = TriggerType.PAGE_AVAILABLE in activeTriggers &&
                page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
        if (isPageBecameAvailable) return true

        val cleanOld = sanitizeText(previousContent, page.ignoreSelector)
        val cleanNew = sanitizeText(newContent, page.ignoreSelector)

        if (cleanOld.isEmpty() || cleanNew.isEmpty()) return false
        if (cleanOld == cleanNew) return false

        // Returns true if ANY of the selected triggers fired (OR-logic)
        return activeTriggers.any { trigger ->
            when (trigger) {
                TriggerType.ANY_CHANGE -> {
                    page.minChangeWords <= 0 || run {
                        val diff = generateDiff(page, cleanOld, cleanNew)
                        val totalWords: Int = (diff.added + diff.removed).sumOf { fragment: String ->
                            fragment.split(Regex("""\s+""")).count { it.isNotBlank() }
                        }
                        totalWords >= page.minChangeWords
                    }
                }
                TriggerType.TITLE -> hasTitleTriggerChanged(
                    cleanOld = cleanOld,
                    cleanNew = cleanNew,
                    singleTitleMode = activeTriggers.size == 1
                )
                TriggerType.KEYWORD_APPEARED -> {
                    val keywordsList = page.keywords.split(",", ";")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    keywordsList.any { kw ->
                        cleanNew.contains(kw, ignoreCase = true) &&
                                !cleanOld.contains(kw, ignoreCase = true)
                    }
                }
                TriggerType.KEYWORD_DISAPPEARED -> {
                    val searchWord = page.keywordDisappeared.ifBlank { page.keywords }
                    val wordsList = searchWord.split(",", ";")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    wordsList.any { kw ->
                        !cleanNew.contains(kw, ignoreCase = true) &&
                                cleanOld.contains(kw, ignoreCase = true)
                    }
                }
                TriggerType.PRICE_DROP -> {
                    val oldPrice = extractPrice(cleanOld)
                    val newPrice = extractPrice(cleanNew)
                    oldPrice != null && newPrice != null && newPrice < oldPrice
                }
                TriggerType.PRICE_INCREASE -> {
                    val oldPrice = extractPrice(cleanOld)
                    val newPrice = extractPrice(cleanNew)
                    oldPrice != null && newPrice != null && newPrice > oldPrice
                }
                TriggerType.PRICE_ANY_CHANGE -> {
                    val oldPrice = extractPrice(cleanOld)
                    val newPrice = extractPrice(cleanNew)
                    oldPrice != null && newPrice != null && newPrice != oldPrice
                }
                TriggerType.STOCK_STATUS -> {
                    val oldStock = extractStockStatus(cleanOld)
                    val newStock = extractStockStatus(cleanNew)
                    oldStock != newStock && oldStock != StockStatus.UNKNOWN && newStock != StockStatus.UNKNOWN
                }
                TriggerType.NEW_FILE -> {
                    val oldFiles = cleanOld.lines().filter { it.isNotBlank() }
                    val newFiles = cleanNew.lines().filter { it.isNotBlank() }
                    newFiles.any { it !in oldFiles }
                }
                TriggerType.ITEM_COUNT -> {
                    val oldCount = ITEM_COUNT_REGEX.find(cleanOld)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    val newCount = ITEM_COUNT_REGEX.find(cleanNew)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    if (oldCount != null && newCount != null) {
                        oldCount != newCount
                    } else if (oldCount == null && newCount == null) {
                        cleanOld.lines().count { it.isNotBlank() } != cleanNew.lines().count { it.isNotBlank() }
                    } else {
                        true
                    }
                }
                TriggerType.NUMERIC_LESS_THAN -> {
                    val thresholdStr = page.numericThreshold.ifBlank { page.keywords }
                    val threshold = thresholdStr.replace(',', '.').trim().toDoubleOrNull()
                    val newNum = extractNumber(cleanNew)
                    val oldNum = extractNumber(cleanOld)
                    threshold != null && newNum != null && newNum < threshold && (oldNum == null || oldNum >= threshold || newNum != oldNum)
                }
                TriggerType.NUMERIC_GREATER_THAN -> {
                    val thresholdStr = page.numericGreaterThan.ifBlank { page.numericThreshold }.ifBlank { page.keywords }
                    val threshold = thresholdStr.replace(',', '.').trim().toDoubleOrNull()
                    val newNum = extractNumber(cleanNew)
                    val oldNum = extractNumber(cleanOld)
                    threshold != null && newNum != null && newNum > threshold && (oldNum == null || oldNum <= threshold || newNum != oldNum)
                }
                TriggerType.NUMERIC_INCREASED -> {
                    val newNum = extractNumber(cleanNew)
                    val oldNum = extractNumber(cleanOld)
                    newNum != null && oldNum != null && newNum > oldNum
                }
                TriggerType.PAGE_AVAILABLE -> {
                    page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
                }
            }
        }
    }

    private fun extractTitleLine(cleanText: String, singleTitleMode: Boolean): String? {
        if (singleTitleMode) return cleanText
        val firstLine = cleanText.lineSequence().firstOrNull()?.trim().orEmpty()
        return if (firstLine.startsWith(TITLE_LINE_PREFIX)) {
            firstLine.removePrefix(TITLE_LINE_PREFIX).trim()
        } else {
            null
        }
    }

    private fun hasTitleTriggerChanged(
        cleanOld: String,
        cleanNew: String,
        singleTitleMode: Boolean
    ): Boolean {
        val oldTitle = extractTitleLine(cleanOld, singleTitleMode)
        val newTitle = extractTitleLine(cleanNew, singleTitleMode)
        return when {
            oldTitle != null && newTitle != null -> oldTitle != newTitle
            !singleTitleMode && newTitle != null -> {
                val legacyFirstLine = cleanOld.lineSequence().firstOrNull()?.trim().orEmpty()
                legacyFirstLine != newTitle
            }
            else -> cleanOld != cleanNew
        }
    }

    fun extractNumber(text: String): Double? {
        val price = extractPrice(text)
        if (price != null) return price

        val cleaned = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2009', ' ')

        val match = NUMBER_EXTRACT_REGEX.find(cleaned) ?: return null
        val raw = match.value.trim()
        val isNegative = raw.startsWith("-")
        val unsigned = if (isNegative) raw.substring(1) else raw
        val parsed = parsePriceNumber(unsigned) ?: return null
        return if (isNegative) -parsed else parsed
    }

    fun extractStockStatus(text: String): StockStatus {
        if (text.isBlank()) return StockStatus.UNKNOWN

        val explicitMatches = listOfNotNull(
            ContentFilterDictionary.STOCK_PRE_ORDER_EXPLICIT_REGEX.find(text)?.let {
                StockStatus.PRE_ORDER to it.range.first
            },
            ContentFilterDictionary.STOCK_OUT_OF_STOCK_EXPLICIT_REGEX.find(text)?.let {
                StockStatus.OUT_OF_STOCK to it.range.first
            },
            ContentFilterDictionary.STOCK_IN_STOCK_EXPLICIT_REGEX.find(text)?.let {
                StockStatus.IN_STOCK to it.range.first
            }
        )
        if (explicitMatches.isNotEmpty()) {
            return explicitMatches.minBy { it.second }.first
        }

        val secondaryMatches = listOfNotNull(
            ContentFilterDictionary.STOCK_PRE_ORDER_SECONDARY_REGEX.find(text)?.let {
                StockStatus.PRE_ORDER to it.range.first
            },
            ContentFilterDictionary.STOCK_IN_STOCK_SECONDARY_REGEX.find(text)?.let {
                StockStatus.IN_STOCK to it.range.first
            }
        )
        if (secondaryMatches.isNotEmpty()) {
            return secondaryMatches.minBy { it.second }.first
        }

        return StockStatus.UNKNOWN
    }

    fun extractPrice(text: String): Double? {
        val candidates = extractPriceCandidates(text)
        if (candidates.isEmpty()) return null
        val bestScore = candidates.maxOf { it.score }
        val top = candidates.filter { it.score == bestScore }.map { it.value }
        return top.minOrNull()
    }

    fun extractCurrencySymbol(text: String): String {
        if (text.isBlank()) return ""
        val cleaned = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2009', ' ')

        val match = CURRENCY_NEARBY_REGEX.find(cleaned)?.value?.lowercase() ?: return ""
        return when {
            match.contains("$") || match.contains("usd") -> "$"
            match.contains("\u20AC") || match.contains("eur") -> "\u20AC"
            match.contains("\u00A3") || match.contains("gbp") -> "\u00A3"
            match.contains("z\u0142") || match.contains("\u0437\u043B\u043E\u0442\u0438\u0445") || match.contains("pln") -> "z\u0142"
            match.contains("k\u010D") || match.contains("czk") -> "K\u010D"
            match.contains("\u20B4") || match.contains("\u0433\u0440\u043D") || match.contains("uah") -> "\u20B4"
            match.contains("\u20BD") || match.contains("\u0440\u0443\u0431") -> "\u20BD"
            match.contains("\u00A5") || match.contains("jpy") -> "\u00A5"
            match.contains("\u20B9") || match.contains("inr") -> "\u20B9"
            match.contains("\u20BA") || match.contains("try") -> "\u20BA"
            match.contains("\u20A9") || match.contains("krw") -> "\u20A9"
            match.contains("chf") -> "CHF"
            else -> ""
        }
    }

    fun formatPrice(price: Double?, currency: String = ""): String {
        if (price == null) return "0"
        val symbols = java.text.DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ' '
            decimalSeparator = '.'
        }
        val df = java.text.DecimalFormat("#,##0.##", symbols)
        val formatted = df.format(price)
        return when {
            currency.isBlank() -> formatted
            currency == "$" || currency == "£" || currency == "€" -> "$currency$formatted"
            else -> "$formatted $currency"
        }
    }

    internal fun extractPriceCandidates(text: String): List<PriceCandidate> {
        if (text.isBlank()) return emptyList()

        val cleaned = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2009', ' ')

        val results = mutableListOf<PriceCandidate>()

        for (match in PRICE_NUMBER_REGEX.findAll(cleaned)) {
            val raw = match.value
            val start = match.range.first
            val endExclusive = match.range.last + 1

            val after = cleaned.substring(endExclusive, minOf(cleaned.length, endExclusive + 4)).trimStart()
            if (after.startsWith("%")) continue

            val value = parsePriceNumber(raw) ?: continue
            if (value <= 0.0) continue

            val lineStart = if (start == 0) {
                0
            } else {
                cleaned.lastIndexOf('\n', startIndex = start - 1) + 1
            }
            val lineEnd = cleaned.indexOf('\n', startIndex = endExclusive).let { idx ->
                if (idx == -1) cleaned.length else idx
            }
            val lineBefore = cleaned.substring(lineStart, start)
            val lineAfter = cleaned.substring(endExclusive, lineEnd)
            val lineText = cleaned.substring(lineStart, lineEnd)

            val hasDirectCurrency = DIRECT_CURRENCY_PREFIX_REGEX.containsMatchIn(lineBefore) ||
                    DIRECT_CURRENCY_SUFFIX_REGEX.containsMatchIn(lineAfter)

            val ctxStart = maxOf(lineStart, start - 20)
            val ctxEnd = minOf(lineEnd, endExclusive + 20)
            val context = cleaned.substring(ctxStart, ctxEnd)
            val hasDirectKeyword = DIRECT_KEYWORD_PREFIX_REGEX.containsMatchIn(lineBefore)
            val hasKeyword = hasDirectKeyword || KEYWORD_NEARBY_REGEX.containsMatchIn(context)

            // Ignore candidate if neither an adjacent currency symbol nor a price keyword is present
            if (!hasDirectCurrency && !hasKeyword) {
                continue
            }

            // Reject calendar years (e.g. 2024, 2025) and bare article/SKU numbers
            // unless an explicit currency symbol is directly attached.
            if (!hasDirectCurrency && value in 1900.0..2099.0 && value == value.toInt().toDouble()) continue
            if (!hasDirectCurrency && value >= 1_000_000.0) continue

            var score = 0
            if (hasDirectCurrency) score += 5
            if (hasDirectKeyword) {
                score += 3
            } else if (hasKeyword) {
                score += 1
            }
            if (value in 1.0..500_000.0) score += 1
            if (DELIVERY_LINE_REGEX.containsMatchIn(lineText)) score -= 2

            results += PriceCandidate(value, score, raw)
        }

        return results
    }

    internal fun parsePriceNumber(raw: String): Double? {
        var s = raw.replace(Regex("""[\s\u00A0\u202F\u2009]"""), "")
        val hasComma = s.contains(',')
        val hasDot = s.contains('.')

        s = when {
            hasComma && hasDot -> {
                // Both comma and dot are present: the last one is the decimal separator
                if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
                    // EU format: 1.250.000,50 -> 1250000.50
                    s.replace(".", "").replace(",", ".")
                } else {
                    // US format: 1,250,000.50 -> 1250000.50
                    s.replace(",", "")
                }
            }
            hasComma -> {
                val parts = s.split(',')
                if (parts.size > 1 && parts.drop(1).all { it.length == 3 } && parts[0] != "0") {
                    // Thousands separator: 1,299 or 1,250,000 (excluding 0,005)
                    s.replace(",", "")
                } else if (parts.size == 2) {
                    // Decimal separator: 12,99 or 0,005
                    s.replace(",", ".")
                } else {
                    // Fallback for irregular comma placement
                    s.replace(",", "")
                }
            }
            hasDot -> {
                val parts = s.split('.')
                if (parts.size > 2 && parts.drop(1).all { it.length == 3 }) {
                    // Multiple dots as thousands separator: 1.250.000 -> 1250000
                    s.replace(".", "")
                } else if (parts.size == 2 && parts[1].length == 3 && parts[0].length in 1..3 && parts[0] != "0") {
                    // Single dot with exactly 3 digits after it (excluding leading 0): 1.299 -> 1299
                    s.replace(".", "")
                } else {
                    // Standard decimal dot: 1299.50, 45.5, or 0.005
                    s
                }
            }
            else -> s
        }

        return s.toDoubleOrNull()
    }

    data class PriceCandidate(
        val value: Double,
        val score: Int,
        val raw: String
    )

    fun detectFiredTriggers(
        page: WebPage,
        oldContent: String,
        newContent: String,
        resources: android.content.res.Resources
    ): List<TriggerAttribution> {
        val cleanOld = sanitizeText(oldContent, page.ignoreSelector)
        val cleanNew = sanitizeText(newContent, page.ignoreSelector)
        if (cleanOld.isEmpty() || cleanNew.isEmpty() || cleanOld == cleanNew) return emptyList()

        val results = mutableListOf<TriggerAttribution>()
        val activeTriggers = page.getActiveTriggerTypes().ifEmpty { setOf(page.triggerType) }

        // 1. Keyword appeared
        if (TriggerType.KEYWORD_APPEARED in activeTriggers || page.triggerType == TriggerType.KEYWORD_APPEARED) {
            val keywordsList = page.keywords.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }
            for (kw in keywordsList) {
                if (cleanNew.contains(kw, ignoreCase = true) && !cleanOld.contains(kw, ignoreCase = true)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.KEYWORD_APPEARED,
                        title = resources.getString(R.string.trigger_name_keyword_appeared),
                        detail = kw
                    ))
                }
            }
        }

        // 2. Keyword disappeared
        if (TriggerType.KEYWORD_DISAPPEARED in activeTriggers || page.triggerType == TriggerType.KEYWORD_DISAPPEARED) {
            val searchWord = page.keywordDisappeared.ifBlank { page.keywords }
            val wordsList = searchWord.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }
            for (kw in wordsList) {
                if (!cleanNew.contains(kw, ignoreCase = true) && cleanOld.contains(kw, ignoreCase = true)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.KEYWORD_DISAPPEARED,
                        title = resources.getString(R.string.trigger_name_keyword_disappeared),
                        detail = kw
                    ))
                }
            }
        }

        // 3. Price changes
        val oldPrice = extractPrice(cleanOld)
        val newPrice = extractPrice(cleanNew)
        val currency = extractCurrencySymbol(cleanNew.takeIf { it.isNotBlank() } ?: cleanOld)
        if (oldPrice != null && newPrice != null && oldPrice != newPrice) {
            val oldFmt = formatPrice(oldPrice, currency)
            val newFmt = formatPrice(newPrice, currency)
            if (newPrice < oldPrice && (TriggerType.PRICE_DROP in activeTriggers || page.triggerType == TriggerType.PRICE_DROP)) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.PRICE_DROP,
                    title = resources.getString(R.string.trigger_name_price_drop),
                    detail = "$oldFmt ➔ $newFmt"
                ))
            } else if (newPrice > oldPrice && (TriggerType.PRICE_INCREASE in activeTriggers || page.triggerType == TriggerType.PRICE_INCREASE)) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.PRICE_INCREASE,
                    title = resources.getString(R.string.trigger_name_price_increase),
                    detail = "$oldFmt ➔ $newFmt"
                ))
            } else if (TriggerType.PRICE_ANY_CHANGE in activeTriggers || page.triggerType == TriggerType.PRICE_ANY_CHANGE) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.PRICE_ANY_CHANGE,
                    title = resources.getString(R.string.trigger_name_price_any_change),
                    detail = "$oldFmt ➔ $newFmt"
                ))
            }
        }

        // 4. Stock status
        if (TriggerType.STOCK_STATUS in activeTriggers || page.triggerType == TriggerType.STOCK_STATUS) {
            val oldStock = extractStockStatus(cleanOld)
            val newStock = extractStockStatus(cleanNew)
            if (oldStock != newStock && oldStock != StockStatus.UNKNOWN && newStock != StockStatus.UNKNOWN) {
                val label = when (newStock) {
                    StockStatus.IN_STOCK -> resources.getString(R.string.stock_in_stock)
                    StockStatus.PRE_ORDER -> resources.getString(R.string.stock_preorder)
                    else -> resources.getString(R.string.stock_out_of_stock)
                }
                results.add(TriggerAttribution(
                    triggerType = TriggerType.STOCK_STATUS,
                    title = resources.getString(R.string.trigger_name_stock),
                    detail = label
                ))
            }
        }

        // 5. Item count
        if (TriggerType.ITEM_COUNT in activeTriggers || page.triggerType == TriggerType.ITEM_COUNT) {
            val oldCount = ITEM_COUNT_REGEX.find(cleanOld)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val newCount = ITEM_COUNT_REGEX.find(cleanNew)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val resolvedOld = oldCount ?: cleanOld.lines().count { it.isNotBlank() }
            val resolvedNew = newCount ?: cleanNew.lines().count { it.isNotBlank() }
            if (resolvedOld != resolvedNew) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.ITEM_COUNT,
                    title = resources.getString(R.string.trigger_name_item_count),
                    detail = "$resolvedOld \u2794 $resolvedNew"
                ))
            }
        }

        // 6. Numeric triggers
        val oldNum = extractNumber(cleanOld)
        val newNum = extractNumber(cleanNew)
        if (newNum != null) {
            if (TriggerType.NUMERIC_LESS_THAN in activeTriggers || page.triggerType == TriggerType.NUMERIC_LESS_THAN) {
                val threshold = page.numericThreshold.ifBlank { page.keywords }
                    .replace(',', '.').trim().toDoubleOrNull()
                if (threshold != null && newNum < threshold && (oldNum == null || oldNum >= threshold || newNum != oldNum)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.NUMERIC_LESS_THAN,
                        title = resources.getString(R.string.trigger_name_numeric_less),
                        detail = if (oldNum != null) "$oldNum ➔ $newNum" else "$newNum"
                    ))
                }
            }
            if (TriggerType.NUMERIC_GREATER_THAN in activeTriggers || page.triggerType == TriggerType.NUMERIC_GREATER_THAN) {
                val threshold = page.numericGreaterThan.ifBlank { page.numericThreshold }.ifBlank { page.keywords }
                    .replace(',', '.').trim().toDoubleOrNull()
                if (threshold != null && newNum > threshold && (oldNum == null || oldNum <= threshold || newNum != oldNum)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.NUMERIC_GREATER_THAN,
                        title = resources.getString(R.string.trigger_name_numeric_greater),
                        detail = if (oldNum != null) "$oldNum ➔ $newNum" else "$newNum"
                    ))
                }
            }
            if ((TriggerType.NUMERIC_INCREASED in activeTriggers || page.triggerType == TriggerType.NUMERIC_INCREASED) &&
                oldNum != null && newNum > oldNum
            ) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.NUMERIC_INCREASED,
                    title = resources.getString(R.string.trigger_name_numeric_increased),
                    detail = "$oldNum ➔ $newNum"
                ))
            }
        }

        // 7. New file
        if (TriggerType.NEW_FILE in activeTriggers || page.triggerType == TriggerType.NEW_FILE) {
            val oldFiles = cleanOld.lines().filter { it.isNotBlank() }.toHashSet()
            val addedFiles = cleanNew.lines().filter { it.isNotBlank() && it !in oldFiles }
            if (addedFiles.isNotEmpty()) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.NEW_FILE,
                    title = resources.getString(R.string.trigger_name_new_file),
                    detail = "+${addedFiles.size}"
                ))
            }
        }

        // 8. Title change
        if (TriggerType.TITLE in activeTriggers || page.triggerType == TriggerType.TITLE) {
            val singleTitleMode = activeTriggers.size == 1
            if (hasTitleTriggerChanged(cleanOld, cleanNew, singleTitleMode)) {
                val detailText = if (singleTitleMode) {
                    generateDiff(page, cleanOld, cleanNew).added.firstOrNull().orEmpty()
                } else {
                    extractTitleLine(cleanNew, singleTitleMode = false).orEmpty()
                }
                results.add(TriggerAttribution(
                    triggerType = TriggerType.TITLE,
                    title = resources.getString(R.string.trigger_name_title),
                    detail = detailText
                ))
            }
        }

        // 9. Base changes
        if (results.isEmpty() && (TriggerType.ANY_CHANGE in activeTriggers || page.triggerType == TriggerType.ANY_CHANGE)) {
            val diff = generateDiff(page, cleanOld, cleanNew)
            if (!diff.isUnchanged && !diff.isFirstRun) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.ANY_CHANGE,
                    title = resources.getString(R.string.trigger_name_any_change),
                    detail = "+${diff.added.size} / -${diff.removed.size}"
                ))
            }
        }

        return results
    }
}