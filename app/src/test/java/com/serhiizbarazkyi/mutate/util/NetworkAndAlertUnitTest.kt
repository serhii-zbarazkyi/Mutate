package com.serhiizbarazkyi.mutate.util

import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.data.NetworkClient
import kotlinx.coroutines.runBlocking
import okhttp3.CookieJar
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Proxy

class NetworkAndAlertUnitTest {

    @Test
    fun getClientForPage_configuresProxyCookieBypassAndRedirectGuard() {
        val plainPage = WebPage(name = "Plain", url = "https://example.com", lastChecked = 0L)
        assertSame(NetworkClient.okHttpClient, NetworkClient.getClientForPage(plainPage))

        val cookiePage = plainPage.copy(customHeaders = "Cookie: sid=123\nX-Token: abc")
        val cookieClient = NetworkClient.getClientForPage(cookiePage)
        assertNotSame(NetworkClient.okHttpClient, cookieClient)
        assertSame(CookieJar.NO_COOKIES, cookieClient.cookieJar)
        assertTrue(cookieClient.networkInterceptors.isNotEmpty())

        val httpProxyPage = plainPage.copy(proxyType = 1, proxyHost = "127.0.0.1", proxyPort = 8080)
        assertEquals(Proxy.Type.HTTP, NetworkClient.getClientForPage(httpProxyPage).proxy?.type())

        val socksProxyPage = plainPage.copy(proxyType = 2, proxyHost = "127.0.0.1", proxyPort = 1080)
        assertEquals(Proxy.Type.SOCKS, NetworkClient.getClientForPage(socksProxyPage).proxy?.type())
    }

    @Test
    fun sanitizeRedirectHopRequest_stripsHeadersAfterHttpsUpgradeThenDowngrade() {
        val page = WebPage(
            name = "Bounce",
            url = "http://example.com/start",
            lastChecked = 0L,
            customHeaders = "Cookie: sid=secret\nX-Api-Key: k1"
        )
        val initialRequest = WebPageContentFetcher.buildHttpRequest(page, includeCacheHeaders = false)
        val originUrl = page.url.toHttpUrl()
        val headerNames = setOf("Cookie", "X-Api-Key")

        val upgradedHop = NetworkClient.sanitizeRedirectHopRequest(
            request = initialRequest.newBuilder().url("https://example.com/secure").build(),
            fallbackOriginUrl = originUrl,
            fallbackHeaderNames = headerNames
        )
        assertEquals("sid=secret", upgradedHop.header("Cookie"))

        val downgradedHop = NetworkClient.sanitizeRedirectHopRequest(
            request = upgradedHop.newBuilder().url("http://example.com/downgrade").build(),
            fallbackOriginUrl = originUrl,
            fallbackHeaderNames = headerNames
        )
        assertNull(downgradedHop.header("Cookie"))
        assertNull(downgradedHop.header("X-Api-Key"))
    }

    @Test
    fun externalAlertDispatcher_rejectsInvalidTelegramAndWebhookInputs() = runBlocking {
        assertTrue(ExternalAlertDispatcher.sendTelegramMessage("", "123", "hi").isFailure)
        assertTrue(ExternalAlertDispatcher.sendTelegramMessage("123:abc", "", "hi").isFailure)
        assertTrue(ExternalAlertDispatcher.sendWebhook("", "Site", "https://example.com", "diff").isFailure)
        assertTrue(ExternalAlertDispatcher.sendWebhook("ftp://example.com/hook", "Site", "https://example.com", "diff").isFailure)
    }

    @Test
    fun getClientForPage_isolatesCookieJarForProxiedClientsAndPlainNoCookieClient() {
        val plainPage = WebPage(name = "Plain", url = "https://example.com", lastChecked = 0L)
        val directClient = NetworkClient.getClientForPage(plainPage)
        assertSame(CookieJar.NO_COOKIES, NetworkClient.plainNoCookieClient.cookieJar)

        val proxyPage = plainPage.copy(proxyType = 1, proxyHost = "127.0.0.1", proxyPort = 8080)
        val proxyClient = NetworkClient.getClientForPage(proxyPage)
        assertNotSame(directClient.cookieJar, proxyClient.cookieJar)
        assertNotSame(CookieJar.NO_COOKIES, proxyClient.cookieJar)

        val proxyWithCookieHeader = proxyPage.copy(customHeaders = "Cookie: sid=xyz")
        assertSame(CookieJar.NO_COOKIES, NetworkClient.getClientForPage(proxyWithCookieHeader).cookieJar)
    }

    @Test
    fun escapeJsStringLiteral_escapesQuotesControlCharsAndUnicodeLineSeparators() {
        val raw = "div\\a\"b\nc\rd\te\bf\u000Cg\u2028h\u2029i\u0000"
        val escaped = WebViewRequestHelper.escapeJsStringLiteral(raw)

        assertEquals(
            "div\\\\a\\\"b\\nc\\rd\\te\\bf\\fg\\u2028h\\u2029i\\u0000",
            escaped
        )
        assertNotEquals(raw, escaped)
    }

    @Test
    fun visualPickerRequestStore_evictsOnlyOldestEntryBeyondLimit() {
        val firstToken = VisualPickerRequestStore.put(VisualPickerRequest(url = "https://first.example.com", title = "First"))
        val secondToken = VisualPickerRequestStore.put(VisualPickerRequest(url = "https://second.example.com", title = "Second"))
        repeat(16) { idx ->
            VisualPickerRequestStore.put(VisualPickerRequest(url = "https://item$idx.example.com", title = "Item $idx"))
        }

        assertNull(VisualPickerRequestStore.get(firstToken))
        assertNull(VisualPickerRequestStore.get(secondToken))
        val lastToken = VisualPickerRequestStore.put(VisualPickerRequest(url = "https://last.example.com", title = "Last"))
        assertEquals("https://last.example.com", VisualPickerRequestStore.get(lastToken)?.url)
        VisualPickerRequestStore.remove(lastToken)
    }

    @Test
    fun externalAlertDispatcher_rejectsMalformedTelegramTokens() = runBlocking {
        assertTrue(ExternalAlertDispatcher.sendTelegramMessage("123:abc/evil", "456", "hi").isFailure)
        assertTrue(ExternalAlertDispatcher.sendTelegramMessage("not-a-token", "456", "hi").isFailure)
        assertTrue(ExternalAlertDispatcher.sendTelegramMessage("123:abc?x=1", "456", "hi").isFailure)
    }

    @Test
    fun externalAlertDispatcher_isValidTelegramToken_matchesStrictFormat() {
        assertTrue(ExternalAlertDispatcher.isValidTelegramToken("123456:ABC-def_123"))
        assertTrue(ExternalAlertDispatcher.isValidTelegramToken("bot123456:ABC-def_123"))
        assertTrue(!ExternalAlertDispatcher.isValidTelegramToken(""))
        assertTrue(!ExternalAlertDispatcher.isValidTelegramToken("foo:bar"))
        assertTrue(!ExternalAlertDispatcher.isValidTelegramToken("123:abc/evil"))
        assertTrue(!ExternalAlertDispatcher.isValidTelegramToken("123:abc?x=1"))
    }

    @Test
    fun webPageIsPriceTracking_handlesSingleAndCombinedTriggers() {
        val base = WebPage(name = "Shop", url = "https://example.com", lastChecked = 0L)
        assertTrue(base.copy(triggerType = TriggerType.PRICE_DROP).isPriceTracking())
        assertTrue(base.copy(triggerTypes = "${TriggerType.STOCK_STATUS.code},${TriggerType.PRICE_INCREASE.code}").isPriceTracking())
        assertTrue(base.copy(triggerTypes = "${TriggerType.PRICE_ANY_CHANGE.code}").isPriceTracking())
        assertTrue(!base.copy(triggerType = TriggerType.STOCK_STATUS).isPriceTracking())
    }

    @Test
    fun getClientForPage_reusesCookieJarForSameProxiedPageAndIsolatesDifferentPages() {
        val pageA = WebPage(
            id = 101L,
            name = "Proxy A",
            url = "https://example.com/a",
            lastChecked = 0L,
            proxyType = 1,
            proxyHost = "127.0.0.1",
            proxyPort = 8080
        )
        val pageB = pageA.copy(id = 102L, url = "https://example.com/b")

        val clientA1 = NetworkClient.getClientForPage(pageA)
        val clientA2 = NetworkClient.getClientForPage(pageA)
        val clientB = NetworkClient.getClientForPage(pageB)

        assertSame(clientA1.cookieJar, clientA2.cookieJar)
        assertNotSame(clientA1.cookieJar, clientB.cookieJar)

        NetworkClient.clearProxyCookieJar(pageA.id)
        val clientAAfterClear = NetworkClient.getClientForPage(pageA)
        assertNotSame(clientA1.cookieJar, clientAAfterClear.cookieJar)

        NetworkClient.clearProxyCookieJar(pageA.id)
        NetworkClient.clearProxyCookieJar(pageB.id)
    }
}