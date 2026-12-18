package com.serhiizbarazkyi.mutate

import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.data.NetworkError
import com.serhiizbarazkyi.mutate.util.ExternalAlertDispatcher
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class WebPageCoreLogicTest {

    @Test
    fun buildHttpRequest_appliesCustomHeadersCacheHeadersAndDesktopMode() {
        val page = WebPage(
            name = "Test",
            url = "https://example.com/deals",
            lastChecked = 1000L,
            isDesktopMode = true,
            lastEtag = "\"v1\"",
            lastModifiedHeader = "Wed, 21 Oct 2026 07:28:00 GMT",
            customHeaders = "X-Api-Key: secret-123\nCookie: session=abc"
        )

        val request = WebPageContentFetcher.buildHttpRequest(page, includeCacheHeaders = true)

        assertEquals("\"v1\"", request.header("If-None-Match"))
        assertEquals("Wed, 21 Oct 2026 07:28:00 GMT", request.header("If-Modified-Since"))
        assertEquals("secret-123", request.header("X-Api-Key"))
        assertEquals("session=abc", request.header("Cookie"))
        assertEquals("?0", request.header("Sec-Ch-Ua-Mobile"))
        assertTrue(request.header("User-Agent").orEmpty().contains("Windows NT 10.0"))

        val noCacheRequest = WebPageContentFetcher.buildHttpRequest(page, includeCacheHeaders = false)
        assertNull(noCacheRequest.header("If-None-Match"))
        assertNull(noCacheRequest.header("If-Modified-Since"))
    }

    @Test
    fun buildHttpRequest_invalidHeaderMapsToHeadersFormatError() {
        val invalidHeaderPage = WebPage(
            name = "Bad Header",
            url = "https://example.com",
            lastChecked = 0L,
            customHeaders = "Bad Header Name: value"
        )

        try {
            WebPageContentFetcher.buildHttpRequest(invalidHeaderPage, includeCacheHeaders = false)
            fail("Expected IllegalArgumentException for invalid header name")
        } catch (e: IllegalArgumentException) {
            val mapped = NetworkError.fromThrowable(e, invalidHeaderPage.url)
            assertTrue(mapped is NetworkError.General)
            assertEquals("Format: Name: Value", mapped.userMessage)
        }
    }

    @Test
    fun buildHttpRequest_invalidUrlMapsToInvalidUrlError() {
        val invalidUrlPage = WebPage(
            name = "Bad URL",
            url = "not-a-valid-url",
            lastChecked = 0L
        )

        try {
            WebPageContentFetcher.buildHttpRequest(invalidUrlPage, includeCacheHeaders = false)
            fail("Expected IllegalArgumentException for invalid URL")
        } catch (e: IllegalArgumentException) {
            val mapped = NetworkError.fromThrowable(e, invalidUrlPage.url)
            assertTrue(mapped is NetworkError.General)
            assertEquals("Invalid site address", mapped.userMessage)
        }
    }

    @Test
    fun extractCurrencySymbol_and_formatPrice_handleExplicitAndMissingCurrency() {
        assertEquals("$", WebPageContentFetcher.extractCurrencySymbol("Price: $19.99"))
        assertEquals("€", WebPageContentFetcher.extractCurrencySymbol("Total 45.50 EUR"))
        assertEquals("₴", WebPageContentFetcher.extractCurrencySymbol("Price 999 UAH"))
        assertEquals("", WebPageContentFetcher.extractCurrencySymbol("Price: 499"))
        assertEquals("", WebPageContentFetcher.extractCurrencySymbol(""))

        assertEquals("499", WebPageContentFetcher.formatPrice(499.0, ""))
        assertEquals("$19.99", WebPageContentFetcher.formatPrice(19.99, "$"))
        assertEquals("1 250 ₴", WebPageContentFetcher.formatPrice(1250.0, "₴"))
    }

    @Test
    fun externalAlertDispatcher_escapesTelegramHtmlAndAttributes() {
        assertEquals(
            "A &lt;b&gt;Test&lt;/b&gt; &amp; Demo",
            ExternalAlertDispatcher.escapeTelegramHtml("A <b>Test</b> & Demo")
        )
        assertEquals(
            "https://example.com/?a=1&amp;b=&quot;2&quot;&lt;&gt;",
            ExternalAlertDispatcher.escapeTelegramHtmlAttr("https://example.com/?a=1&b=\"2\"<>")
        )
    }

    @Test
    fun webPage_and_siteFormDraft_handleTriggersAndProxyNormalization() {
        val page = WebPage(
            name = "Shop",
            url = "https://example.com/item",
            lastChecked = 0L,
            checkIntervalMin = 5L,
            triggerType = TriggerType.ANY_CHANGE,
            triggerTypes = "${TriggerType.PRICE_DROP.code},${TriggerType.STOCK_STATUS.code}",
            proxyType = 1,
            proxyHost = "",
            proxyPort = 8080,
            proxyUsername = "user",
            proxyPassword = "secret"
        )

        val activeTriggers = page.getActiveTriggerTypes()
        assertEquals(setOf(TriggerType.PRICE_DROP, TriggerType.STOCK_STATUS), activeTriggers)

        val draft = SiteFormDraft.fromWebPage(page)
        assertEquals(15L, draft.intervalMin)
        assertEquals(0, draft.proxyType)
        assertEquals(0, draft.proxyPort)
        assertEquals("", draft.proxyUsername)
        assertEquals("", draft.proxyPassword)
        assertEquals(TriggerType.PRICE_DROP, draft.triggerType)
    }

    @Test
    fun sanitizeRedirectHopRequest_stripsCustomHeadersOnCrossHostAndDowngrade() {
        val page = WebPage(
            name = "Protected",
            url = "https://example.com/account",
            lastChecked = 0L,
            customHeaders = "Cookie: session=secret\nX-Api-Key: token-123"
        )
        val initialRequest = WebPageContentFetcher.buildHttpRequest(page, includeCacheHeaders = false)
        val originUrl = page.url.toHttpUrl()
        val headerNames = setOf("Cookie", "X-Api-Key")

        // Same host over HTTPS -> preserve headers
        val sameOriginHop = NetworkClient.sanitizeRedirectHopRequest(
            request = initialRequest.newBuilder().url("https://example.com/profile").build(),
            fallbackOriginUrl = originUrl,
            fallbackHeaderNames = headerNames
        )
        assertEquals("session=secret", sameOriginHop.header("Cookie"))
        assertEquals("token-123", sameOriginHop.header("X-Api-Key"))

        // Cross-host redirect -> strip all custom headers
        val crossHostHop = NetworkClient.sanitizeRedirectHopRequest(
            request = initialRequest.newBuilder().url("https://other-host.com/landing").build(),
            fallbackOriginUrl = originUrl,
            fallbackHeaderNames = headerNames
        )
        assertNull(crossHostHop.header("Cookie"))
        assertNull(crossHostHop.header("X-Api-Key"))

        // HTTPS -> HTTP downgrade on same host -> strip all custom headers
        val downgradeHop = NetworkClient.sanitizeRedirectHopRequest(
            request = initialRequest.newBuilder().url("http://example.com/account").build(),
            fallbackOriginUrl = originUrl,
            fallbackHeaderNames = headerNames
        )
        assertNull(downgradeHop.header("Cookie"))
        assertNull(downgradeHop.header("X-Api-Key"))
    }

    @Test
    fun waybackArchiver_rejectsLocalCredentialedAndTokenizedUrls() {
        assertTrue(com.serhiizbarazkyi.mutate.util.WaybackArchiver.canArchiveUrl("https://example.com/news/post-1"))
        assertFalse(com.serhiizbarazkyi.mutate.util.WaybackArchiver.canArchiveUrl("http://192.168.1.50/admin"))
        assertFalse(com.serhiizbarazkyi.mutate.util.WaybackArchiver.canArchiveUrl("http://localhost:8080/status"))
        assertFalse(com.serhiizbarazkyi.mutate.util.WaybackArchiver.canArchiveUrl("https://user:pass@example.com/private"))
        assertFalse(com.serhiizbarazkyi.mutate.util.WaybackArchiver.canArchiveUrl("https://example.com/doc?token=secret123"))
    }

    @Test
    fun csvExporter_neutralizesFormulaInjectionPrefixes() {
        assertEquals("\"'=CMD('calc')\"", com.serhiizbarazkyi.mutate.util.CsvExporter.escapeCsv("=CMD('calc')"))
        assertEquals("\"'+1+2\"", com.serhiizbarazkyi.mutate.util.CsvExporter.escapeCsv("+1+2"))
        assertEquals("\"'-10\"", com.serhiizbarazkyi.mutate.util.CsvExporter.escapeCsv("-10"))
        assertEquals("\"'@SUM(A1:A2)\"", com.serhiizbarazkyi.mutate.util.CsvExporter.escapeCsv("@SUM(A1:A2)"))
        assertEquals("\"'  =HYPERLINK()\"", com.serhiizbarazkyi.mutate.util.CsvExporter.escapeCsv("  =HYPERLINK()"))
        assertEquals("Normal text", com.serhiizbarazkyi.mutate.util.CsvExporter.escapeCsv("Normal text"))
    }

    @Test
    fun pageCheckLocks_removeLockAllowsCleanSubsequentExecution() = kotlinx.coroutines.runBlocking {
        val first = com.serhiizbarazkyi.mutate.util.PageCheckLocks.withPageLock(999L) { "ok-1" }
        assertEquals("ok-1", first)
        com.serhiizbarazkyi.mutate.util.PageCheckLocks.removeLock(999L)
        val second = com.serhiizbarazkyi.mutate.util.PageCheckLocks.withPageLock(999L) { "ok-2" }
        assertEquals("ok-2", second)
        com.serhiizbarazkyi.mutate.util.PageCheckLocks.removeLock(999L)
    }
}