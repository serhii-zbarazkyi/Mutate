package com.serhiizbarazkyi.mutate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebPageContentExtractionTest {

    @Test
    fun extractContentFromHtml_cssSelectorExtractsTargetWithFallback() {
        val html = """
            <html>
                <head><title>Store</title></head>
                <body>
                    <div class="box"><span class="price">999 USD</span></div>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Store",
            url = "https://example.com/item",
            lastChecked = 0L,
            cssSelector = "div.box > p > span.price"
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertTrue(extracted.selectorMatched)
        assertEquals("999 USD", extracted.content)
        assertEquals("Store", extracted.pageTitle)
    }

    @Test
    fun extractContentFromHtml_unmatchedCssSelectorReportsSelectorMatchedFalse() {
        val html = "<html><body><p>Hello world</p></body></html>"
        val page = WebPage(
            name = "Item",
            url = "https://example.com/item",
            lastChecked = 0L,
            cssSelector = ".non-existent-price"
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertFalse(extracted.selectorMatched)
        assertEquals("", extracted.content)
    }

    @Test
    fun extractContentFromHtml_ignoreSelectorExcludesDownloadLinksForNewFile() {
        val html = """
            <html>
                <body>
                    <footer>
                        <a href="https://example.com/legacy_v1.zip">Legacy v1</a>
                    </footer>
                    <main>
                        <a href="https://example.com/firmware_v2.bin">Firmware v2</a>
                    </main>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Firmware",
            url = "https://example.com/downloads",
            lastChecked = 0L,
            ignoreSelector = "footer",
            triggerType = TriggerType.NEW_FILE
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertTrue(extracted.content.contains("firmware_v2.bin"))
        assertFalse(extracted.content.contains("legacy_v1.zip"))
    }

    @Test
    fun extractContentFromHtml_itemCountCountsMatchingElements() {
        val html = """
            <html>
                <body>
                    <ul>
                        <li class="ad">Offer 1</li>
                        <li class="ad">Offer 2</li>
                    </ul>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Listings",
            url = "https://example.com/list",
            lastChecked = 0L,
            cssSelector = "li.ad",
            triggerType = TriggerType.ITEM_COUNT
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertTrue(extracted.selectorMatched)
        assertTrue(extracted.content.startsWith("Items found: 2"))
    }

    @Test
    fun hasContentChanged_returnsFalseWhenNewContentIsEmptyExceptPageAvailable() {
        val normalPage = WebPage(
            name = "Normal",
            url = "https://example.com",
            lastChecked = 1000L,
            lastStatusCode = 200,
            triggerType = TriggerType.ANY_CHANGE
        )

        assertFalse(WebPageContentFetcher.hasContentChanged(normalPage, "Price: 100 USD", ""))
        assertFalse(WebPageContentFetcher.hasContentChanged(normalPage, "Price: 100 USD", "   "))

        val recoveringPage = normalPage.copy(
            lastStatusCode = 503,
            triggerType = TriggerType.PAGE_AVAILABLE
        )
        assertTrue(WebPageContentFetcher.hasContentChanged(recoveringPage, "Old", ""))
    }

    @Test
    fun parseTrackSelectors_supportsNewlinesCommasAndFunctions() {
        val input = """
            .price, .stock
            div.main > span:is(.a, .b)
            #availability
        """.trimIndent()

        val parsed = WebPageContentFetcher.parseTrackSelectors(input)
        assertEquals(
            listOf(
                ".price",
                ".stock",
                "div.main > span:is(.a, .b)",
                "#availability"
            ),
            parsed
        )
    }

    @Test
    fun extractContentFromHtml_multiTrackSelectorsExtractSeparatedBlocks() {
        val html = """
            <html>
                <body>
                    <h1 class="title">Laptop Pro</h1>
                    <div class="banner">Ad banner</div>
                    <span class="price">1299 USD</span>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Laptop",
            url = "https://example.com/laptop",
            lastChecked = 0L,
            cssSelector = ".title\n.price"
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertTrue(extracted.selectorMatched)
        assertEquals("Laptop Pro\n1299 USD", extracted.content)
    }

    @Test
    fun isLikelyCssSelector_distinguishesWordsFromHtmlTags() {
        assertTrue(WebPageContentFetcher.isLikelyCssSelector("footer"))
        assertTrue(WebPageContentFetcher.isLikelyCssSelector(".ad-banner"))
        assertTrue(WebPageContentFetcher.isLikelyCssSelector("#promo"))
        assertTrue(WebPageContentFetcher.isLikelyCssSelector("cookie-banner"))
        assertFalse(WebPageContentFetcher.isLikelyCssSelector("Sponsored"))
        assertFalse(WebPageContentFetcher.isLikelyCssSelector("Pre-order"))
        assertFalse(WebPageContentFetcher.isLikelyCssSelector("Sale"))
    }

    @Test
    fun extractContentFromHtml_combinedItemCountAndKeywordExtractsFullMatchedText() {
        val initialHtml = """
            <html>
                <body>
                    <ul>
                        <li class="ad">Item 1</li>
                        <li class="ad">Item 2</li>
                        <li class="ad">Item 3</li>
                        <li class="ad">Item 4</li>
                        <li class="ad">Item 5</li>
                        <li class="ad">Item 6 standard listing</li>
                    </ul>
                </body>
            </html>
        """.trimIndent()

        val updatedHtmlSameCount = """
            <html>
                <body>
                    <ul>
                        <li class="ad">Item 1</li>
                        <li class="ad">Item 2</li>
                        <li class="ad">Item 3</li>
                        <li class="ad">Item 4</li>
                        <li class="ad">Item 5</li>
                        <li class="ad">Special MacBook Pro M4 1999 USD</li>
                    </ul>
                </body>
            </html>
        """.trimIndent()

        val updatedHtmlNewCount = """
            <html>
                <body>
                    <ul>
                        <li class="ad">Item 1</li>
                        <li class="ad">Item 2</li>
                        <li class="ad">Item 3</li>
                        <li class="ad">Item 4</li>
                        <li class="ad">Item 5</li>
                        <li class="ad">Item 6 standard listing</li>
                        <li class="ad">Item 7 standard listing</li>
                    </ul>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Classifieds",
            url = "https://example.com/ads",
            lastChecked = 1L,
            cssSelector = "li.ad",
            keywords = "MacBook",
            triggerType = TriggerType.ITEM_COUNT,
            triggerTypes = "${TriggerType.ITEM_COUNT.code},${TriggerType.KEYWORD_APPEARED.code}"
        )

        val initialExtracted = WebPageContentFetcher.extractContentFromHtml(initialHtml, page.url, page)
        val keywordExtracted = WebPageContentFetcher.extractContentFromHtml(updatedHtmlSameCount, page.url, page)
        val countExtracted = WebPageContentFetcher.extractContentFromHtml(updatedHtmlNewCount, page.url, page)

        assertTrue(initialExtracted.selectorMatched)
        assertTrue(keywordExtracted.selectorMatched)
        assertTrue(keywordExtracted.content.contains("Items found: 6"))
        assertTrue(keywordExtracted.content.contains("Special MacBook Pro M4 1999 USD"))

        assertTrue(
            WebPageContentFetcher.hasContentChanged(
                page = page,
                previousContent = initialExtracted.content,
                newContent = keywordExtracted.content
            )
        )
        assertTrue(
            WebPageContentFetcher.hasContentChanged(
                page = page,
                previousContent = initialExtracted.content,
                newContent = countExtracted.content
            )
        )
        assertFalse(
            WebPageContentFetcher.hasContentChanged(
                page = page,
                previousContent = initialExtracted.content,
                newContent = initialExtracted.content
            )
        )
    }

    @Test
    fun extractContentFromHtml_combinedTitleItemCountAndPricePreservesTitleLineAndPrice() {
        val htmlV1 = """
            <html>
                <head><title>Store Deals</title></head>
                <body>
                    <h1>Gadgets</h1>
                    <div class="offer">Phone A - 1000 USD</div>
                </body>
            </html>
        """.trimIndent()

        val htmlV2TitleChanged = """
            <html>
                <head><title>Flash Sale</title></head>
                <body>
                    <h1>Gadgets</h1>
                    <div class="offer">Phone A - 1000 USD</div>
                </body>
            </html>
        """.trimIndent()

        val htmlV3PriceDropped = """
            <html>
                <head><title>Store Deals</title></head>
                <body>
                    <h1>Gadgets</h1>
                    <div class="offer">Phone A - 850 USD</div>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Deals",
            url = "https://example.com/deals",
            lastChecked = 1L,
            cssSelector = ".offer",
            triggerType = TriggerType.TITLE,
            triggerTypes = "${TriggerType.TITLE.code},${TriggerType.ITEM_COUNT.code},${TriggerType.PRICE_DROP.code}"
        )

        val extractedV1 = WebPageContentFetcher.extractContentFromHtml(htmlV1, page.url, page)
        val extractedV2 = WebPageContentFetcher.extractContentFromHtml(htmlV2TitleChanged, page.url, page)
        val extractedV3 = WebPageContentFetcher.extractContentFromHtml(htmlV3PriceDropped, page.url, page)

        assertTrue(extractedV1.content.startsWith("Title: Gadgets | Store Deals"))
        assertTrue(extractedV1.content.contains("Items found: 1"))
        assertTrue(extractedV1.content.contains("1000 USD"))

        assertTrue(WebPageContentFetcher.hasContentChanged(page, extractedV1.content, extractedV2.content))
        assertTrue(WebPageContentFetcher.hasContentChanged(page, extractedV1.content, extractedV3.content))
        assertFalse(WebPageContentFetcher.hasContentChanged(page, extractedV1.content, extractedV1.content))
    }

    @Test
    fun parseIgnoreRules_textPrefixPreventsTagDeletionAndStripsPhrases() {
        val html = """
            <html>
                <body>
                    <main>
                        <p>Main article headline</p>
                        <p>#1 Best Seller badge</p>
                    </main>
                    <footer>Footer noise</footer>
                </body>
            </html>
        """.trimIndent()

        val ignoreRules = listOf(
            WebPageContentFetcher.formatTextIgnoreRule("Main"),
            WebPageContentFetcher.formatTextIgnoreRule("#1 Best Seller"),
            "footer"
        ).joinToString("\n")

        val parsed = WebPageContentFetcher.parseIgnoreRules(ignoreRules)
        assertEquals(listOf("footer"), parsed.cssSelectors)
        assertEquals(listOf("Main", "#1 Best Seller"), parsed.textPhrases)

        val page = WebPage(
            name = "Article",
            url = "https://example.com/post",
            lastChecked = 0L,
            cssSelector = "main",
            ignoreSelector = ignoreRules
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertTrue(extracted.selectorMatched)
        assertTrue(extracted.content.contains("article headline"))
        assertFalse(extracted.content.contains("Best Seller"))
        assertFalse(extracted.content.contains("Footer noise"))
    }

    @Test
    fun isLikelyCssSelector_rejectsCapitalizedTagsInvalidBracketsAndTextPrefix() {
        assertFalse(WebPageContentFetcher.isLikelyCssSelector("Main"))
        assertFalse(WebPageContentFetcher.isLikelyCssSelector("#1 Best Seller"))
        assertFalse(WebPageContentFetcher.isLikelyCssSelector("[Updated"))
        assertFalse(WebPageContentFetcher.isLikelyCssSelector("text:footer"))
        assertTrue(WebPageContentFetcher.isLikelyCssSelector("footer"))
        assertTrue(WebPageContentFetcher.isLikelyCssSelector(".price-tag"))
        assertTrue(WebPageContentFetcher.isLikelyCssSelector("div[data-id=\"1\"]"))
    }

    @Test
    fun extractContentFromHtml_soleNewFileHandlesZeroFilesWithoutFalseUnmatched() {
        val normalHtmlWithoutFiles = """
            <html>
                <body>
                    <div id="downloads">
                        <p>No firmware releases have been published for this router model yet.</p>
                    </div>
                </body>
            </html>
        """.trimIndent()

        val fullPageMonitor = WebPage(
            name = "Firmware",
            url = "https://example.com/fw",
            lastChecked = 0L,
            triggerType = TriggerType.NEW_FILE
        )
        val fullExtracted = WebPageContentFetcher.extractContentFromHtml(
            normalHtmlWithoutFiles,
            fullPageMonitor.url,
            fullPageMonitor
        )
        assertTrue(fullExtracted.selectorMatched)
        assertEquals("", fullExtracted.content)

        val scopedMonitor = fullPageMonitor.copy(cssSelector = "#downloads")
        val scopedExtracted = WebPageContentFetcher.extractContentFromHtml(
            normalHtmlWithoutFiles,
            scopedMonitor.url,
            scopedMonitor
        )
        assertTrue(scopedExtracted.selectorMatched)
        assertEquals("", scopedExtracted.content)

        val missingScopedMonitor = fullPageMonitor.copy(cssSelector = "#non-existent")
        val missingExtracted = WebPageContentFetcher.extractContentFromHtml(
            normalHtmlWithoutFiles,
            missingScopedMonitor.url,
            missingScopedMonitor
        )
        assertFalse(missingExtracted.selectorMatched)
    }

    @Test
    fun hasContentChanged_itemCountOnRssLinesDoesNotFalseTriggerOnTextEdit() {
        val rssItemCountPage = WebPage(
            name = "RSS Feed",
            url = "https://example.com/rss.xml",
            lastChecked = 1000L,
            triggerType = TriggerType.ITEM_COUNT
        )

        assertFalse(
            WebPageContentFetcher.hasContentChanged(
                rssItemCountPage,
                previousContent = "Post 1\nPost 2",
                newContent = "Post 1 edited\nPost 2"
            )
        )
        assertTrue(
            WebPageContentFetcher.hasContentChanged(
                rssItemCountPage,
                previousContent = "Post 1\nPost 2",
                newContent = "Post 1\nPost 2\nPost 3"
            )
        )
    }

    @Test
    fun extractNumber_handlesNegativeNumbersAndThousandsSeparators() {
        assertEquals(-5.5, WebPageContentFetcher.extractNumber("Temp: -5.5 C")!!, 0.001)
        assertEquals(1200.0, WebPageContentFetcher.extractNumber("Stock: 1,200 units")!!, 0.001)
        assertEquals(-1250.5, WebPageContentFetcher.extractNumber("Balance: -1 250,50")!!, 0.001)
    }

    @Test
    fun selectTrackElementsWithFallback_doesNotBroadenToBareHtmlTag() {
        val html = """
            <html>
                <body>
                    <div class="unrelated">Full site navigation and long article body</div>
                    <section id="content"><p>Target</p></section>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Selector",
            url = "https://example.com/item",
            lastChecked = 0L,
            cssSelector = "#missing-card > div"
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertFalse(extracted.selectorMatched)
        assertEquals("", extracted.content)
    }

    @Test
    fun sanitizeText_preservesTextAfterCopyrightOrPromoMarkers() {
        val raw = "Article header. \u00A9 2026 Demo LLC. Important price update: 500 USD."
        val sanitized = WebPageContentFetcher.sanitizeText(raw)
        assertTrue(sanitized.contains("Important price update: 500 USD."))
    }

    @Test
    fun rssXmlParser_extractsCdataAndDoesNotTreatXhtmlAsFeed() {
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>News</title>
                <item>
                  <title><![CDATA[Breaking Release v2.0]]></title>
                  <description><![CDATA[Available for download today across all platforms.]]></description>
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val rssBytes = rssXml.toByteArray(Charsets.UTF_8)
        val htmlParsedRss = org.jsoup.Jsoup.parse(rssXml)
        assertTrue(WebPageContentFetcher.isRssOrAtomFeed(htmlParsedRss, rssBytes))

        val feedText = WebPageContentFetcher.parseRssOrAtom(rssBytes, "UTF-8", "https://example.com/rss.xml")
        assertTrue(feedText.contains("Breaking Release v2.0"))
        assertTrue(feedText.contains("Available for download today"))

        val xhtmlPage = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE html>
            <html xmlns="http://www.w3.org/1999/xhtml">
              <body><p>Normal XHTML page content</p></body>
            </html>
        """.trimIndent()
        val xhtmlBytes = xhtmlPage.toByteArray(Charsets.UTF_8)
        val parsedXhtml = org.jsoup.Jsoup.parse(xhtmlPage)
        assertFalse(WebPageContentFetcher.isRssOrAtomFeed(parsedXhtml, xhtmlBytes))
    }

    @Test
    fun extractContentFromHtml_exactIgnoreSelectorDoesNotRemoveUnmatchedDescendants() {
        val html = """
            <html>
                <body>
                    <div class="card">
                        <span class="ad">Direct ad</span>
                        <div class="body">
                            <span class="ad">Important nested text</span>
                        </div>
                    </div>
                </body>
            </html>
        """.trimIndent()

        val page = WebPage(
            name = "Card",
            url = "https://example.com/card",
            lastChecked = 0L,
            cssSelector = "div.card",
            ignoreSelector = "div.card > span.ad"
        )

        val extracted = WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
        assertTrue(extracted.selectorMatched)
        assertFalse(extracted.content.contains("Direct ad"))
        assertTrue(extracted.content.contains("Important nested text"))
    }
}