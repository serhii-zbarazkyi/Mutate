package com.serhiizbarazkyi.mutate

import com.serhiizbarazkyi.mutate.util.FaviconStore
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import org.jsoup.select.Elements
import java.io.ByteArrayInputStream
import java.util.Locale

internal data class ExtractedHtmlContent(
    val content: String,
    val pageTitle: String?,
    val selectorMatched: Boolean,
    val faviconUrl: String? = null
)

internal object HtmlContentExtractor {

    private val FILE_EXTENSIONS_REGEX = Regex(
        """(?i)\.(apk|bin|trx|zip|pdf|exe|tar\.gz|tgz|gz|7z|rar|dmg|pkg|iso|msi|img|ipk|deb|rpm)(\?|#|$)"""
    )

    private val DOWNLOAD_KEYWORDS = listOf(
        "download",
        "\u0437\u0430\u0432\u0430\u043D\u0442\u0430\u0436\u0438\u0442\u0438",
        "\u0441\u043A\u0430\u0447\u0430\u0442\u044C",
        "firmware",
        "driver",
        "\u043F\u0440\u043E\u0448\u0438\u0432\u043A\u0430",
        "\u0434\u0440\u0430\u0439\u0432\u0435\u0440",
        "release"
    )

    fun isChallengeOrSpaPlaceholder(content: String): Boolean {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase(Locale.ROOT)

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
                lower.contains("\u0443\u0432\u0456\u043C\u043A\u043D\u0456\u0442\u044C javascript")
    }

    fun safeSelect(root: Element, selector: String): Elements {
        if (selector.isBlank()) return Elements()
        return try {
            root.select(selector)
        } catch (_: Exception) {
            Elements()
        }
    }

    fun selectTrackElementsWithFallback(doc: Document, singleSelector: String): Elements {
        if (singleSelector.isBlank()) return Elements()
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
        val selectors = RuleParsers.parseTrackSelectors(cssSelector)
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

    fun parseDocumentFromBytes(
        rawBytes: ByteArray,
        headerCharset: String?,
        baseUrl: String
    ): Document = ByteArrayInputStream(rawBytes).use { stream ->
        Jsoup.parse(stream, headerCharset, baseUrl)
    }

    fun extractContentFromHtml(
        html: String,
        baseUrl: String,
        page: WebPage
    ): ExtractedHtmlContent {
        val doc: Document = Jsoup.parse(html, baseUrl)
        val pageTitle = doc.title().trim().takeIf { it.isNotBlank() }
            ?: doc.select("h1").first()?.text()?.trim()?.takeIf { it.isNotBlank() }
        return extractContentFromDocument(doc, page, pageTitle)
    }

    fun extractContentFromDocument(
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

        val cssSelectors = RuleParsers.parseIgnoreRules(page.ignoreSelector).cssSelectors
        for (selector in cssSelectors) {
            try {
                val matched = doc.select(selector)
                if (matched.isNotEmpty()) {
                    matched.remove()
                } else {
                    val flexible = selector.replace(" > ", " ")
                    doc.select(flexible).remove()
                }
            } catch (_: Exception) {}
        }

        val detectedFiles = if (TriggerType.NEW_FILE in activeTriggers) {
            extractDownloadFiles(doc, page.cssSelector)
        } else {
            emptyList()
        }
        if (TriggerType.NEW_FILE in activeTriggers && activeTriggers.size == 1) {
            val trackCssSelectors = RuleParsers.parseTrackSelectors(page.cssSelector)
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
                val titleLine = "${TriggerEvaluator.TITLE_LINE_PREFIX} $combined".trim()
                if (titleLine.isNotBlank()) {
                    parts.add(titleLine)
                }
            }

            var itemCountMatched = true
            if (hasItemCountTrigger) {
                val trackSelectors = RuleParsers.parseTrackSelectors(page.cssSelector)
                val elements = if (trackSelectors.isEmpty()) {
                    val fallbackSel = "[data-cy*='card'], .card, article, li, [class*='item']"
                    safeSelect(doc, fallbackSel)
                } else {
                    val combined = trackSelectors.flatMap { sel ->
                        selectTrackElementsWithFallback(doc, sel)
                    }.distinct()
                    Elements(combined)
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
            content = RuleParsers.sanitizeText(rawResult, page.ignoreSelector),
            pageTitle = pageTitle,
            selectorMatched = selectorMatched,
            faviconUrl = faviconUrl
        )
    }

    fun extractDownloadFiles(doc: Document, cssSelector: String = ""): List<String> {
        val selectors = RuleParsers.parseTrackSelectors(cssSelector)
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

    fun isRssOrAtomFeed(doc: Document, rawBytes: ByteArray): Boolean {
        val head = String(rawBytes, 0, minOf(rawBytes.size, 1024), Charsets.ISO_8859_1).trimStart()
        val hasXmlFeedRoot = (head.startsWith("<?xml", ignoreCase = true) &&
                (head.contains("<rss", ignoreCase = true) || head.contains("<feed", ignoreCase = true))) ||
                head.startsWith("<rss", ignoreCase = true) ||
                head.startsWith("<feed", ignoreCase = true)
        return hasXmlFeedRoot || (doc.select("rss, channel, feed").isNotEmpty() && doc.select("item, entry").isNotEmpty())
    }

    fun parseRssOrAtom(rawBytes: ByteArray, headerCharset: String?, baseUrl: String): String {
        val xmlDoc = ByteArrayInputStream(rawBytes).use { stream ->
            Jsoup.parse(stream, headerCharset, baseUrl, Parser.xmlParser())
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
}