package com.serhiizbarazkyi.mutate

import com.serhiizbarazkyi.mutate.data.WebPageRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class PageMonitorScheduleTest {

    private val dayMs = 24L * 60 * 60 * 1000L

    @Test
    fun adaptivePolling_scalesIntervalAndCapsAtOneDay() {
        val now = 100 * dayMs
        val page = WebPage(
            name = "Site",
            url = "https://example.com",
            lastChecked = now - 60_000L,
            checkIntervalMin = 60L,
            isAdaptivePolling = true
        )

        assertEquals(60L, PageMonitorWorker.computeEffectiveIntervalMinutes(page, now - 1 * dayMs, now))
        assertEquals(120L, PageMonitorWorker.computeEffectiveIntervalMinutes(page, now - 3 * dayMs, now))
        assertEquals(240L, PageMonitorWorker.computeEffectiveIntervalMinutes(page, now - 14 * dayMs, now))
        assertEquals(360L, PageMonitorWorker.computeEffectiveIntervalMinutes(page, now - 30 * dayMs, now))

        val slowBase = page.copy(checkIntervalMin = 480L)
        assertEquals(1440L, PageMonitorWorker.computeEffectiveIntervalMinutes(slowBase, now - 30 * dayMs, now))

        val nonAdaptive = page.copy(isAdaptivePolling = false)
        assertEquals(60L, PageMonitorWorker.computeEffectiveIntervalMinutes(nonAdaptive, now - 40 * dayMs, now))
    }

    @Test
    fun isPageDue_respectsPausedStateToleranceAndClockReset() {
        val now = 10_000_000L
        val intervalMs = 15L * 60 * 1000L
        val base = WebPage(
            name = "Site",
            url = "https://example.com",
            lastChecked = 0L,
            checkIntervalMin = 15L,
            isAdaptivePolling = false
        )

        assertFalse(PageMonitorWorker.isPageDue(base.copy(isActive = false), now, null))
        assertTrue(PageMonitorWorker.isPageDue(base.copy(lastChecked = 0L), now, null))
        assertTrue(PageMonitorWorker.isPageDue(base.copy(lastChecked = now + 10_000L), now, null))

        // Within 60s tolerance window -> due
        assertTrue(PageMonitorWorker.isPageDue(base.copy(lastChecked = now - (intervalMs - 55_000L)), now, null))
        // Outside 60s tolerance window -> not yet due
        assertFalse(PageMonitorWorker.isPageDue(base.copy(lastChecked = now - (intervalMs - 70_000L)), now, null))
    }

    @Test
    fun isPageDue_customScheduleHandlesWeekdaysAndOvernightWindows() {
        val now = 10_000_000L
        val page = WebPage(
            name = "Workday Monitor",
            url = "https://example.com",
            lastChecked = 0L,
            isCustomSchedule = true,
            scheduleDays = 31, // Mon-Fri
            scheduleStartHour = 22,
            scheduleEndHour = 6
        )

        // 2026-11-27 is Friday
        val fridayLate = LocalDateTime.of(2026, 11, 27, 23, 0)
        val fridayNight = LocalDateTime.of(2026, 11, 27, 3, 0)
        val fridayDaytime = LocalDateTime.of(2026, 11, 27, 12, 0)
        // 2026-11-28 is Saturday
        val saturdayNight = LocalDateTime.of(2026, 11, 28, 23, 0)

        assertTrue(PageMonitorWorker.isPageDue(page, now, null, fridayLate))
        assertTrue(PageMonitorWorker.isPageDue(page, now, null, fridayNight))
        assertFalse(PageMonitorWorker.isPageDue(page, now, null, fridayDaytime))
        assertFalse(PageMonitorWorker.isPageDue(page, now, null, saturdayNight))

        val zeroWindow = page.copy(scheduleStartHour = 9, scheduleEndHour = 9)
        assertFalse(PageMonitorWorker.isPageDue(zeroWindow, now, null, LocalDateTime.of(2026, 11, 27, 9, 0)))
    }

    @Test
    fun regexFilterDetailed_returnsEmptyWhenPatternDoesNotMatchOrIsInvalid() = runBlocking {
        val matched = WebPageContentFetcher.applyRegexFilterDetailed("Version 2.4.1 released", """\d+\.\d+\.\d+""")
        assertEquals(true, matched.matched)
        assertFalse(matched.isInvalidPattern)
        assertEquals("2.4.1", matched.content)

        val unmatched = WebPageContentFetcher.applyRegexFilterDetailed("Full page header and footer", """\d+\.\d+\.\d+""")
        assertEquals(false, unmatched.matched)
        assertFalse(unmatched.isInvalidPattern)
        assertEquals("", unmatched.content)

        val invalid = WebPageContentFetcher.applyRegexFilterDetailed("Sample text", "[unclosed")
        assertEquals(false, invalid.matched)
        assertTrue(invalid.isInvalidPattern)
        assertEquals("", invalid.content)

        val blank = WebPageContentFetcher.applyRegexFilterDetailed("Sample text", "")
        assertNull(blank.matched)
        assertEquals("Sample text", blank.content)
    }

    @Test
    fun needsJsRenderFallback_triggersWhenCssSelectorMatchedNothing() {
        val pageWithSelector = WebPage(
            name = "SPA",
            url = "https://example.com",
            lastChecked = 1L,
            cssSelector = ".price"
        )

        assertTrue(WebPageContentFetcher.needsJsRenderFallback("", pageWithSelector))
        assertFalse(WebPageContentFetcher.needsJsRenderFallback("$19.99", pageWithSelector))
    }

    @Test
    fun buildPageImportKey_distinguishesMonitorsWithDifferentRulesOnSameUrl() {
        val monitorA = WebPage(
            name = "Monitor A",
            url = "HTTPS://Example.COM/deals",
            lastChecked = 0L,
            triggerType = TriggerType.KEYWORD_APPEARED,
            triggerTypes = "${TriggerType.KEYWORD_APPEARED.code},${TriggerType.PRICE_DROP.code}",
            keywords = "sale",
            ignoreSelector = ".ads"
        )
        val monitorB = monitorA.copy(keywords = "bonus")
        val monitorC = monitorA.copy(ignoreSelector = ".banner")
        val monitorSameNormalized = monitorA.copy(
            name = "Renamed",
            url = "https://example.com/deals",
            triggerTypes = "${TriggerType.PRICE_DROP.code},${TriggerType.KEYWORD_APPEARED.code}"
        )

        val keyA = WebPageRepository.buildPageImportKey(monitorA)
        assertNotEquals(keyA, WebPageRepository.buildPageImportKey(monitorB))
        assertNotEquals(keyA, WebPageRepository.buildPageImportKey(monitorC))
        assertEquals(keyA, WebPageRepository.buildPageImportKey(monitorSameNormalized))
    }

    @Test
    fun regexFilterDetailed_abortsCatastrophicBacktrackingWithinDeadline() = runBlocking {
        val startMs = System.currentTimeMillis()
        val result = WebPageContentFetcher.applyRegexFilterDetailed(
            text = "a".repeat(35) + "!",
            pattern = "(a+)+$",
            timeoutMs = 200L
        )
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals(false, result.matched)
        assertFalse(result.isInvalidPattern)
        assertEquals("", result.content)
        assertTrue("ReDoS guard took too long: ${elapsedMs}ms", elapsedMs < 1500L)
    }

    @Test
    fun computeWorkerIntervalMinutes_halvesForMultipleActivePagesAndRespectsFloor() {
        val page15 = WebPage(name = "A", url = "https://a.example.com", lastChecked = 0L, checkIntervalMin = 15L)
        val page60 = WebPage(name = "B", url = "https://b.example.com", lastChecked = 0L, checkIntervalMin = 60L)
        val pageDaily = WebPage(name = "C", url = "https://c.example.com", lastChecked = 0L, checkIntervalMin = 1440L)

        assertEquals(60L, PageMonitorWorker.computeWorkerIntervalMinutes(listOf(page60)))
        assertEquals(30L, PageMonitorWorker.computeWorkerIntervalMinutes(listOf(page60, pageDaily)))
        assertEquals(720L, PageMonitorWorker.computeWorkerIntervalMinutes(listOf(pageDaily, pageDaily.copy(url = "https://d.example.com"))))
        assertEquals(15L, PageMonitorWorker.computeWorkerIntervalMinutes(listOf(page15, page60)))
    }

    @Test
    fun adaptivePolling_doesNotShortenBaseIntervalLongerThanOneDay() {
        val now = 100 * dayMs
        val twoDayPage = WebPage(
            name = "Slow Site",
            url = "https://example.com",
            lastChecked = now - 60_000L,
            checkIntervalMin = 2880L,
            isAdaptivePolling = true
        )

        assertEquals(2880L, PageMonitorWorker.computeEffectiveIntervalMinutes(twoDayPage, now - 40 * dayMs, now))
    }

    @Test
    fun regexFilterDetailed_capsExcessiveMatches() = runBlocking {
        val result = WebPageContentFetcher.applyRegexFilterDetailed(
            text = "a".repeat(2000),
            pattern = "a"
        )
        assertEquals(true, result.matched)
        assertEquals(500, result.content.lines().size)
    }
}