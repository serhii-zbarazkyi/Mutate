package com.serhiizbarazkyi.mutate.util

import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import org.junit.Assert.*
import org.junit.Test

import org.junit.Before
import java.util.Locale

class DiffUtilsTest {

    @Before
    fun setUp() {
        Locale.setDefault(Locale.US)
    }

    private fun page(
        triggerType: TriggerType = TriggerType.ANY_CHANGE,
        cssSelector: String = "",
        ignoreSelector: String = "",
        keywords: String = "",
        category: String = "General",
        lastChecked: Long = 0L
    ) = WebPage(
        name = "Test",
        url = "https://example.com",
        lastChecked = lastChecked,
        triggerType = triggerType,
        cssSelector = cssSelector,
        ignoreSelector = ignoreSelector,
        keywords = keywords,
        category = category
    )

    @Test
    fun firstRun_whenOldContentEmpty() {
        val result = generateDiff(page(), oldContent = "", lastContent = "Something new here.")

        assertTrue(result.isFirstRun)
        assertTrue(result.added.isEmpty())
        assertTrue(result.removed.isEmpty())
    }

    @Test
    fun firstRun_whenNewContentEmpty() {
        val result = generateDiff(page(), oldContent = "Previous text was here.", lastContent = "")

        assertTrue(result.isFirstRun)
    }

    @Test
    fun detectsAddedSentences() {
        val result = generateDiff(
            page(),
            oldContent = "Product is in stock.",
            lastContent = "Product is in stock. New discount of 20 percent is available."
        )

        assertFalse(result.isFirstRun)
        assertFalse(result.isUnchanged)
        assertEquals(1, result.added.size)
        assertTrue(result.added[0].contains("discount"))
        assertTrue(result.removed.isEmpty())
    }

    @Test
    fun detectsRemovedSentences() {
        val result = generateDiff(
            page(),
            oldContent = "Product is in stock. Special promotion valid until end of month.",
            lastContent = "Product is in stock."
        )

        assertEquals(1, result.removed.size)
        assertTrue(result.removed[0].contains("promotion"))
        assertTrue(result.added.isEmpty())
    }

    @Test
    fun identicalContent_isUnchanged() {
        val text = "Price: $999. Free shipping on all orders."
        val result = generateDiff(page(), oldContent = text, lastContent = text)

        assertTrue(result.isUnchanged)
        assertTrue(result.added.isEmpty())
        assertTrue(result.removed.isEmpty())
    }

    @Test
    fun shortFragments_areIgnored() {
        val result = generateDiff(
            page(),
            oldContent = "One. Two. Old.",
            lastContent = "One. Two. Three. Done."
        )

        assertTrue(result.added.none { it.length <= 3 })
        assertTrue(result.removed.none { it.length <= 3 })
    }

    @Test
    fun getDomain_extractsHostFromUrl() {
        assertEquals("example.com", getDomain("https://example.com/some/path?x=1"))
    }

    @Test
    fun getDomain_fallsBackToRawStringOnInvalidUrl() {
        assertEquals("not a url", getDomain("not a url"))
    }

    @Test
    fun buildChangeNotificationMessage_showsSnippet() {
        val diff = generateDiff(
            page(),
            oldContent = "Product is in stock.",
            lastContent = "Product is in stock. New discount of 20 percent is available."
        )
        val message = buildChangeNotificationMessage(diff)

        assertTrue(message.contains("discount"))
        assertFalse(message.contains("+1"))
    }

    @Test
    fun buildChangeNotificationMessage_truncatesLongSnippet() {
        val longSentence = "This is a very long sentence that contains more than eighty characters and therefore must be truncated with an ellipsis"
        val diff = generateDiff(
            page(),
            oldContent = "Brief text.",
            lastContent = "Brief text. $longSentence."
        )
        val message = buildChangeNotificationMessage(diff)

        assertTrue(message.endsWith("…"))
        assertTrue(message.length <= 83)
    }

    @Test
    fun generateDiff_filtersOutUniversalTimeAgoAndNoiseFragments() {
        val diff = generateDiff(
            page(),
            oldContent = "Initial content.",
            lastContent = "Initial content. Important article body. 5 хвилин тому 10 hours ago 2 часа назад Mehr anzeigen"
        )

        assertTrue(diff.added.none { it.trim().equals("5 хвилин тому", ignoreCase = true) })
        assertTrue(diff.added.none { it.trim().equals("10 hours ago", ignoreCase = true) })
        assertTrue(diff.added.none { it.trim().equals("2 часа назад", ignoreCase = true) })
        assertTrue(diff.added.none { it.trim().equals("Mehr anzeigen", ignoreCase = true) })
        assertTrue(diff.added.any { it.contains("Important article body") })
    }

    @Test
    fun decimalPricesAndVersions_areNotSplitOrCorrupted() {
        val result = generateDiff(
            page(),
            oldContent = "Old content.",
            lastContent = "Old content. Price is 12.50 USD. Firmware version v1.0.4 is available on site.com."
        )

        assertEquals(2, result.added.size)
        assertTrue(result.added.any { it.contains("12.50 USD") })
        assertTrue(result.added.any { it.contains("v1.0.4") && it.contains("site.com") })
    }

    @Test
    fun sanitizeUrl_removesUtmAndTrackingParams() {
        val dirty = "https://example.com/item?id=123&utm_source=telegram&utm_medium=cpc&fbclid=IwAR123#reviews"
        val clean = sanitizeUrl(dirty)
        assertEquals("https://example.com/item?id=123#reviews", clean)
    }

    @Test
    fun sanitizeUrl_removesQuestionMarkWhenAllParamsAreTrackers() {
        val dirty = "https://example.com/article?utm_campaign=summer&gclid=xyz"
        val clean = sanitizeUrl(dirty)
        assertEquals("https://example.com/article", clean)
    }

    @Test
    fun sanitizeUrl_preservesUrlsWithoutTrackers() {
        val clean = "https://example.com/search?q=kotlin&page=2"
        assertEquals(clean, sanitizeUrl(clean))
    }

    @Test
    fun sanitizeText_excisesPhrasesWithoutDeletingLine() {
        val raw = "Product iPhone 15. Price is 999 USD. Published 5 hours ago. In stock."
        val result = WebPageContentFetcher.sanitizeText(raw, "Published 5 hours ago")
        assertTrue(result.contains("Product iPhone 15"))
        assertTrue(result.contains("Price is 999 USD"))
        assertTrue(result.contains("In stock"))
        assertFalse(result.contains("Published 5 hours ago"))
    }

    @Test
    fun shortTargetedValues_preserveDiffWhenNoLongerFragmentsExist() {
        val priceChange = generateDiff(page(), oldContent = "$9", lastContent = "$5")
        assertFalse(priceChange.isFirstRun)
        assertFalse(priceChange.isUnchanged)
        assertEquals(listOf("$5"), priceChange.added)
        assertEquals(listOf("$9"), priceChange.removed)

        val numberChange = generateDiff(page(), oldContent = "10", lastContent = "15")
        assertFalse(numberChange.isUnchanged)
        assertEquals(listOf("15"), numberChange.added)
        assertEquals(listOf("10"), numberChange.removed)
    }

    @Test
    fun generateDiff_filtersOutLatinEzeTimeAgo() {
        val diff = generateDiff(
            page(),
            oldContent = "Initial content.",
            lastContent = "Initial content. Real news update. 5 perce eze"
        )

        assertTrue(diff.added.none { it.equals("5 perce eze", ignoreCase = true) })
        assertTrue(diff.added.any { it.contains("Real news update") })
    }

    @Test
    fun shortTargetedValue_preservedWhenPairedWithLongerText() {
        val longToShort = generateDiff(page(), oldContent = "Out of stock", lastContent = "$5")
        assertFalse(longToShort.isUnchanged)
        assertEquals(listOf("$5"), longToShort.added)
        assertEquals(listOf("Out of stock"), longToShort.removed)

        val shortToLong = generateDiff(page(), oldContent = "$9", lastContent = "Price is 1000 USD.")
        assertFalse(shortToLong.isUnchanged)
        assertEquals(listOf("Price is 1000 USD"), shortToLong.added)
        assertEquals(listOf("$9"), shortToLong.removed)
    }

    @Test
    fun newFileTrigger_afterEmptyBaseline_exposesAddedFilesInsteadOfFirstRun() {
        val initialNewFilePage = page(triggerType = TriggerType.NEW_FILE)
        val initialDiff = generateDiff(
            initialNewFilePage,
            oldContent = "",
            lastContent = "firmware_v1.bin (https://example.com/firmware_v1.bin)"
        )
        assertTrue(initialDiff.isFirstRun)
        assertTrue(initialDiff.added.isEmpty())

        val changedNewFilePage = initialNewFilePage.copy(hasChanges = true, lastChangedAt = 1_700_000_000_000L)
        val appearedDiff = generateDiff(
            changedNewFilePage,
            oldContent = "",
            lastContent = "firmware_v2.bin (https://example.com/firmware_v2.bin)"
        )
        assertFalse(appearedDiff.isFirstRun)
        assertFalse(appearedDiff.isUnchanged)
        assertEquals(
            listOf("firmware_v2.bin (https://example.com/firmware_v2.bin)"),
            appearedDiff.added
        )
        assertTrue(appearedDiff.removed.isEmpty())
    }

    @Test
    fun shortNumericFragmentsInMixedText_arePreservedInDiff() {
        val result = generateDiff(
            page(),
            oldContent = "Available units:\n5\nMore details about delivery.",
            lastContent = "Available units:\n6\nMore details about delivery."
        )

        assertFalse(result.isUnchanged)
        assertEquals(listOf("6"), result.added)
        assertEquals(listOf("5"), result.removed)
    }

    @Test
    fun duplicateFragments_areDetectedInDiff() {
        val addedDuplicate = generateDiff(
            page(),
            oldContent = "Offer first.\nOffer second.",
            lastContent = "Offer first.\nOffer second.\nOffer first."
        )
        assertFalse(addedDuplicate.isUnchanged)
        assertEquals(listOf("Offer first"), addedDuplicate.added)
        assertTrue(addedDuplicate.removed.isEmpty())

        val removedDuplicate = generateDiff(
            page(),
            oldContent = "Offer first.\nOffer first.\nOffer second.",
            lastContent = "Offer first.\nOffer second."
        )
        assertFalse(removedDuplicate.isUnchanged)
        assertTrue(removedDuplicate.added.isEmpty())
        assertEquals(listOf("Offer first"), removedDuplicate.removed)
    }

    @Test
    fun isValidSiteUrlInput_acceptsHttpAndLocalHostsAndRejectsMalformedOrUnsafeSchemes() {
        assertTrue(isValidSiteUrlInput("example.com"))
        assertTrue(isValidSiteUrlInput("https://example.com/path?a=1"))
        assertTrue(isValidSiteUrlInput("http://192.168.1.1:8123"))
        assertTrue(isValidSiteUrlInput("http://homeassistant:8123"))
        assertTrue(isValidSiteUrlInput("nas:8080"))
        assertTrue(isValidSiteUrlInput("nas/status"))

        assertFalse(isValidSiteUrlInput(""))
        assertFalse(isValidSiteUrlInput("   "))
        assertFalse(isValidSiteUrlInput("https://"))
        assertFalse(isValidSiteUrlInput("http://"))
        assertFalse(isValidSiteUrlInput("file:///etc/passwd"))
        assertFalse(isValidSiteUrlInput("ftp://example.com"))
        assertFalse(isValidSiteUrlInput("javascript:alert(1)"))
        assertFalse(isValidSiteUrlInput("https://a..b"))
        assertFalse(isValidSiteUrlInput("not a url"))
    }

    @Test
    fun getDomain_handlesCredentialsAndIpv6() {
        assertEquals("example.com", getDomain("https://user:pass@www.example.com:8443/path"))
        assertEquals("2001:db8::1", getDomain("http://[2001:db8::1]:8080/status"))
    }

    @Test
    fun isHttpOrHttpsUrl_allowsOnlyHttpAndHttpsSchemes() {
        assertTrue(isHttpOrHttpsUrl("https://example.com/deals"))
        assertTrue(isHttpOrHttpsUrl("http://192.168.1.1:8080/status"))
        assertTrue(isHttpOrHttpsUrl("https://example.com/page#:~:text=hello"))

        assertFalse(isHttpOrHttpsUrl(""))
        assertFalse(isHttpOrHttpsUrl("javascript:alert(1)"))
        assertFalse(isHttpOrHttpsUrl("file:///etc/passwd"))
        assertFalse(isHttpOrHttpsUrl("intent://scan"))
        assertFalse(isHttpOrHttpsUrl("ftp://example.com/file"))
        assertFalse(isHttpOrHttpsUrl("tel:+123456"))
    }

    @Test
    fun sanitizeUrl_unwrapsGoogleRedirectsAndStripsNestedTrackers() {
        val googleQ = "https://www.google.com/url?q=https%3A%2F%2Fexample.com%2Fitem%3Futm_source%3Dtest&sa=U&ved=abc"
        assertEquals("https://example.com/item", sanitizeUrl(googleQ))

        val googleUrlParam = "https://www.google.com.ua/url?url=https%3A%2F%2Fexample.com%2Fpage%3Ffbclid%3D123%23top&usg=xyz"
        assertEquals("https://example.com/page#top", sanitizeUrl(googleUrlParam))

        val unsafeTarget = "https://www.google.com/url?q=javascript:alert(1)&sa=U"
        assertEquals(unsafeTarget, sanitizeUrl(unsafeTarget))

        val lookalikeHost = "https://not-google.com/url?q=https%3A%2F%2Fexample.com"
        assertEquals(lookalikeHost, sanitizeUrl(lookalikeHost))
    }

    @Test
    fun formatAbsoluteTimestamp_handlesZeroAndIncludesYear() {
        assertEquals("—", formatAbsoluteTimestamp(0L))
        assertEquals("—", formatAbsoluteTimestamp(-100L))

        val formatted = formatAbsoluteTimestamp(System.currentTimeMillis())
        val currentYear = java.time.LocalDate.now().year.toString()
        assertTrue(formatted.contains(currentYear))
        assertTrue(formatted.contains(":"))
    }
}
