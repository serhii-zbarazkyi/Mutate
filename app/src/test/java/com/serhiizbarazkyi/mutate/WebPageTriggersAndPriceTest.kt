package com.serhiizbarazkyi.mutate

import org.junit.Assert.*
import org.junit.Test

class WebPageTriggersAndPriceTest {

    @Test
    fun testExtractPrice_validCases() {
        assertEquals(799.0, WebPageContentFetcher.extractPrice("Price: 799 USD")!!, 0.01)
        assertEquals(1299.99, WebPageContentFetcher.extractPrice("Total: 1299.99 USD")!!, 0.01)
        assertEquals(45.50, WebPageContentFetcher.extractPrice("45.50 EUR")!!, 0.01)
        assertNull(WebPageContentFetcher.extractPrice("Out of stock"))
    }

    @Test
    fun testExtractPrice_prefersCurrencyContext() {
        assertEquals(850.0, WebPageContentFetcher.extractPrice("Updated in 2024. Price: 850 USD")!!, 0.01)
    }

    @Test
    fun testExtractPrice_ignoresPercentDiscount() {
        assertEquals(1000.0, WebPageContentFetcher.extractPrice("Discount 20% Price 1000 USD")!!, 0.01)
    }

    @Test
    fun testExtractPrice_oldAndNewPriceTakesLower() {
        assertEquals(1200.0, WebPageContentFetcher.extractPrice("Old price 1500 USD New price 1200 USD")!!, 0.01)
    }

    @Test
    fun testExtractPrice_thousandsWithSpace() {
        assertEquals(1299.50, WebPageContentFetcher.extractPrice("Price: 1 299.50 USD")!!, 0.01)
    }

    @Test
    fun testPriceDropTrigger() {
        val page = WebPage(
            name = "Test",
            url = "https://example.com",
            lastChecked = 1L,
            triggerType = TriggerType.PRICE_DROP
        )

        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Price: 1000 USD", newContent = "Price: 850 USD"))
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Price: 1000 USD", newContent = "Price: 1200 USD"))
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Price: 1000 USD", newContent = "Price: 1000 USD"))
    }

    @Test
    fun testKeywordTrigger() {
        val page = WebPage(
            name = "Test",
            url = "https://example.com",
            lastChecked = 1L,
            triggerType = TriggerType.KEYWORD_APPEARED,
            keywords = "In stock"
        )

        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Item is sold out", newContent = "Item is back In stock!"))
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Item is sold out", newContent = "Item is sold out"))
    }

    @Test
    fun testStockStatusDetection() {
        assertEquals(
            StockStatus.OUT_OF_STOCK,
            WebPageContentFetcher.extractStockStatus("Unfortunately, this product is finished. Out of stock.")
        )
        assertEquals(
            StockStatus.PRE_ORDER,
            WebPageContentFetcher.extractStockStatus("Place a pre-order for PlayStation 5. Coming soon.")
        )
        assertEquals(
            StockStatus.IN_STOCK,
            WebPageContentFetcher.extractStockStatus("Price $850. In stock! Add to cart")
        )
        assertEquals(
            StockStatus.OUT_OF_STOCK,
            WebPageContentFetcher.extractStockStatus("Product is unavailable")
        )
        assertEquals(
            StockStatus.OUT_OF_STOCK,
            WebPageContentFetcher.extractStockStatus("Not available right now")
        )
        assertEquals(
            StockStatus.OUT_OF_STOCK,
            WebPageContentFetcher.extractStockStatus("Not in stock")
        )
    }

    @Test
    fun testPreOrderTransition() {
        val page = WebPage(
            name = "Smartphone",
            url = "https://example.com/phone",
            lastChecked = 1L,
            triggerType = TriggerType.STOCK_STATUS
        )

        // Pre-order opened -> should trigger alert
        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Out of stock", newContent = "Pre-order now available!"))
    }

    @Test
    fun testStockTriggerChanges() {
        val page = WebPage(
            name = "Test Stock",
            url = "https://example.com/item",
            lastChecked = 1L,
            triggerType = TriggerType.STOCK_STATUS
        )

        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Out of stock", newContent = "Item in stock! Buy now"))
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Sold out", newContent = "Sold out"))
    }

    @Test
    fun testNewFileTriggerChanges() {
        val page = WebPage(
            name = "ASUS Router Firmware",
            url = "https://asus.com/support",
            lastChecked = 1L,
            triggerType = TriggerType.NEW_FILE
        )

        val previousContent = "RT-BE55_v3.0.0.4.trx (https://dlcdnet.asus.com/pub/ASUS/wireless/RT-BE55/RT-BE55_v3.0.0.4.zip)"
        val updatedContent = "RT-BE55_v3.0.0.4.trx (https://dlcdnet.asus.com/pub/ASUS/wireless/RT-BE55/RT-BE55_v3.0.0.4.zip)\nRT-BE55_v3.0.0.5.trx (https://dlcdnet.asus.com/pub/ASUS/wireless/RT-BE55/RT-BE55_v3.0.0.5.zip)"

        // New firmware version v3.0.0.5 appeared -> should trigger alert
        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = previousContent, newContent = updatedContent))
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = previousContent, newContent = previousContent))
    }

    @Test
    fun testNumericThresholdLessThan() {
        val page = WebPage(
            name = "Euro Exchange Rate",
            url = "https://bank.gov.ua",
            lastChecked = 1L,
            triggerType = TriggerType.NUMERIC_LESS_THAN,
            keywords = "45.0"
        )

        // Dropped below 45.0 -> should trigger alert
        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Rate: 46.50", newContent = "Rate: 44.80"))
        // Still above 45.0 -> should not trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Rate: 46.50", newContent = "Rate: 45.50"))
    }

    @Test
    fun testNumericThresholdGreaterThan() {
        val page = WebPage(
            name = "Product Rating",
            url = "https://example.com/item",
            lastChecked = 1L,
            triggerType = TriggerType.NUMERIC_GREATER_THAN,
            keywords = "4.5"
        )

        // Exceeded 4.5 -> should trigger alert
        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Rating: 4.2 stars", newContent = "Rating: 4.8 stars"))
        // Below 4.5 -> should not trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Rating: 4.2 stars", newContent = "Rating: 4.3 stars"))
    }

    @Test
    fun testNumericIncreased() {
        val page = WebPage(
            name = "Reviews Count",
            url = "https://example.com",
            lastChecked = 1L,
            triggerType = TriggerType.NUMERIC_INCREASED
        )

        // Value increased -> should trigger alert
        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Reviews: 15", newContent = "Reviews: 18"))
        // Value decreased or stayed identical -> should not trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Reviews: 15", newContent = "Reviews: 15"))
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Reviews: 15", newContent = "Reviews: 12"))
    }

    @Test
    fun testRegexFilterExtraction() = kotlinx.coroutines.runBlocking {
        val rawHtmlText = "ASUS RT-BE55 Firmware update for Windows 11 Version 3.0.0.4.388 Released on 2026-08-20"
        val extractedVersion = WebPageContentFetcher.applyRegexFilter(rawHtmlText, """\d+(?:\.\d+)+""")

        assertEquals("3.0.0.4.388", extractedVersion)
    }

    @Test
    fun testItemCountTriggerChanges() {
        val page = WebPage(
            name = "Classifieds Search",
            url = "https://example.com",
            lastChecked = 1L,
            triggerType = TriggerType.ITEM_COUNT
        )

        val previousContent = "Items found: 12\n• Item 1\n• Item 2"
        val updatedContent = "Items found: 14\n• Item 1\n• Item 2\n• Item 3"

        // Count grew from 12 to 14 -> should trigger alert
        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = previousContent, newContent = updatedContent))
        // Same count (12) -> should not trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = previousContent, newContent = previousContent))
    }

    @Test
    fun testMinChangeWordsSensitivity() {
        val baseText = "Welcome to our store. We provide great service and fast delivery across the country."
        val minorChange = "$baseText Extra word." // 2 words added
        val majorChange = "$baseText We have completely renewed our product catalog with fifteen new items." // > 10 words added

        val pageStrict = WebPage(
            name = "Strict sensitivity site",
            url = "https://example.com/strict",
            lastChecked = 1L,
            triggerType = TriggerType.ANY_CHANGE,
            minChangeWords = 5
        )

        // Minor change (2 words) < threshold (5 words) -> must NOT trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(pageStrict, previousContent = baseText, newContent = minorChange))

        // Major change (> 5 words) >= threshold (5 words) -> MUST trigger
        assertTrue(WebPageContentFetcher.hasContentChanged(pageStrict, previousContent = baseText, newContent = majorChange))

        val pageZero = pageStrict.copy(minChangeWords = 0)
        // With threshold = 0, even minor change triggers
        assertTrue(WebPageContentFetcher.hasContentChanged(pageZero, previousContent = baseText, newContent = minorChange))
    }

    @Test
    fun testKeywordDisappearedTrigger() {
        val page = WebPage(
            name = "Status monitor",
            url = "https://example.com/status",
            lastChecked = 1L,
            triggerType = TriggerType.KEYWORD_DISAPPEARED,
            keywordDisappeared = "Out of stock"
        )

        // Phrase disappeared -> should trigger
        assertTrue(WebPageContentFetcher.hasContentChanged(page, previousContent = "Item is Out of stock currently", newContent = "Item is now available to order"))

        // Phrase still present -> should NOT trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Item is Out of stock currently", newContent = "Item is still Out of stock unfortunately"))

        // Phrase was not in old content -> should NOT trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(page, previousContent = "Item is available", newContent = "Item is available"))
    }

    @Test
    fun testNeedsJsRenderFallbackHeuristics() {
        val targetedPage = WebPage(
            name = "Price target",
            url = "https://example.com/item",
            lastChecked = 1L,
            cssSelector = "#price"
        )

        // Short targeted content (e.g. price $19.99) with CSS selector must NOT trigger fallback
        assertFalse(WebPageContentFetcher.needsJsRenderFallback("$19.99", targetedPage))

        val generalPage = WebPage(
            name = "Full page",
            url = "https://example.com/spa",
            lastChecked = 1L,
            cssSelector = ""
        )

        // Suspiciously short content for full page (< 40 chars) -> MUST trigger fallback
        assertTrue(WebPageContentFetcher.needsJsRenderFallback("Loading...", generalPage))

        // Bot challenge text -> MUST always trigger fallback
        assertTrue(WebPageContentFetcher.needsJsRenderFallback("Checking your browser before accessing. Cloudflare Ray ID.", targetedPage))
    }

    @Test
    fun testFormatPrice_handlesThousandsCleanly() {
        assertEquals("1 250.5 ₴", WebPageContentFetcher.formatPrice(1250.5, "₴"))
        assertEquals("$1 299.99", WebPageContentFetcher.formatPrice(1299.99, "$"))
        assertEquals("€1 000", WebPageContentFetcher.formatPrice(1000.0, "€"))
    }

    @Test
    fun testMultipleKeywordsCommaAndSemicolonSeparated() {
        val appearedPage = WebPage(
            name = "Multi keyword appeared",
            url = "https://example.com/deals",
            lastChecked = 1L,
            triggerType = TriggerType.KEYWORD_APPEARED,
            keywords = "discount, in stock; sale"
        )

        assertTrue(WebPageContentFetcher.hasContentChanged(appearedPage, previousContent = "Out of stock", newContent = "Now on Sale!"))
        assertFalse(WebPageContentFetcher.hasContentChanged(appearedPage, previousContent = "Out of stock", newContent = "Coming next month"))

        val disappearedPage = WebPage(
            name = "Multi keyword disappeared",
            url = "https://example.com/deals",
            lastChecked = 1L,
            triggerType = TriggerType.KEYWORD_DISAPPEARED,
            keywordDisappeared = "sold out, out of stock"
        )

        assertTrue(WebPageContentFetcher.hasContentChanged(disappearedPage, previousContent = "Currently out of stock", newContent = "Available now"))
        assertFalse(WebPageContentFetcher.hasContentChanged(disappearedPage, previousContent = "Currently out of stock", newContent = "Still out of stock"))
    }

    @Test
    fun testPageAvailableTrigger_firesWhenRecoveringFromFailure() {
        val recoveringPage = WebPage(
            name = "Recovering site",
            url = "https://example.com/status",
            lastChecked = 1000L,
            lastStatusCode = 503,
            triggerType = TriggerType.PAGE_AVAILABLE
        )

        assertTrue(WebPageContentFetcher.hasContentChanged(recoveringPage, previousContent = "", newContent = "Service online"))
        assertTrue(WebPageContentFetcher.hasContentChanged(recoveringPage, previousContent = "Same content", newContent = "Same content"))

        val healthyPage = recoveringPage.copy(lastStatusCode = 200)
        assertFalse(WebPageContentFetcher.hasContentChanged(healthyPage, previousContent = "Same content", newContent = "Same content"))
    }

    @Test
    fun testCombinedTriggerTypes_orLogic() {
        val combinedPage = WebPage(
            name = "Price and keyword combo",
            url = "https://example.com/item",
            lastChecked = 1L,
            triggerType = TriggerType.PRICE_DROP,
            triggerTypes = "${TriggerType.PRICE_DROP.code},${TriggerType.KEYWORD_APPEARED.code}",
            keywords = "bonus"
        )

        // Keyword appeared even though price stayed identical -> triggers
        assertTrue(WebPageContentFetcher.hasContentChanged(combinedPage, previousContent = "Price: 1000 USD", newContent = "Price: 1000 USD + bonus"))
        // Price dropped even without keyword -> triggers
        assertTrue(WebPageContentFetcher.hasContentChanged(combinedPage, previousContent = "Price: 1000 USD", newContent = "Price: 900 USD"))
        // Price increased and no keyword -> does not trigger
        assertFalse(WebPageContentFetcher.hasContentChanged(combinedPage, previousContent = "Price: 1000 USD", newContent = "Price: 1100 USD"))
    }

    @Test
    fun testCombinedTitleTrigger_firesOnlyWhenTitleLineChanges() {
        val page = WebPage(
            name = "Combo Title",
            url = "https://example.com/item",
            lastChecked = 1L,
            triggerType = TriggerType.TITLE,
            triggerTypes = "${TriggerType.TITLE.code},${TriggerType.KEYWORD_APPEARED.code}",
            keywords = "discount"
        )

        // Body changed without keyword and title remained identical -> must NOT trigger
        assertFalse(
            WebPageContentFetcher.hasContentChanged(
                page,
                previousContent = "Title: Store | Phone\nIn stock",
                newContent = "Title: Store | Phone\nIn stock today"
            )
        )

        // Title line actually changed -> MUST trigger
        assertTrue(
            WebPageContentFetcher.hasContentChanged(
                page,
                previousContent = "Title: Store | Phone\nIn stock",
                newContent = "Title: Store | Phone Pro\nIn stock"
            )
        )
    }

    @Test
    fun testPriceExtraction_ignoresWordSubstringsLikeEuropeNowAndRubric() {
        assertNull(WebPageContentFetcher.extractPrice("Travel across Europe 12 days, know 5 things, snow 3 cm"))
        assertNull(WebPageContentFetcher.extractPrice("Рубрика 5 новин"))
        assertEquals("", WebPageContentFetcher.extractCurrencySymbol("Explore Europe today"))
        assertEquals(250.0, WebPageContentFetcher.extractPrice("100% pure, 250грн")!!, 0.01)
    }

    @Test
    fun testStockStatus_explicitStatusBeatsRecommendationsAndHandlesSubstrings() {
        // Recommendation block saying "coming soon" / "очікується" must not override explicit in-stock status
        assertEquals(
            StockStatus.IN_STOCK,
            WebPageContentFetcher.extractStockStatus("Smartphone X. In stock. Add to cart. Recommended: Watch Y coming soon, очікується.")
        )
        // Main product out of stock must win over recommendation buy button
        assertEquals(
            StockStatus.OUT_OF_STOCK,
            WebPageContentFetcher.extractStockStatus("Out of stock. Recommended: Case Z In stock. Buy now.")
        )
    }

    @Test
    fun testChallengeDetector_doesNotFlagLongArticles() {
        val longArticle = "Wait just a moment before you enable javascript in your browser. " + "This is normal article text. ".repeat(30)
        assertFalse(WebPageContentFetcher.isChallengeOrSpaPlaceholder(longArticle))

        val shortChallenge = "Just a moment... Checking your browser before accessing example.com."
        assertTrue(WebPageContentFetcher.isChallengeOrSpaPlaceholder(shortChallenge))
    }
}