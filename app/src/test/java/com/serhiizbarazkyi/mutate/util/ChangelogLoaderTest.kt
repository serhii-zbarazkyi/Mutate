package com.serhiizbarazkyi.mutate.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class ChangelogLoaderTest {

    @Test
    fun resolveFastlaneDir_mapsSupportedLocalesAndFallsBackToEnglish() {
        assertEquals("uk", ChangelogLoader.resolveFastlaneDir(Locale.forLanguageTag("uk-UA")))
        assertEquals("de-DE", ChangelogLoader.resolveFastlaneDir(Locale.forLanguageTag("de")))
        assertEquals("en-US", ChangelogLoader.resolveFastlaneDir(Locale.forLanguageTag("en")))
        assertEquals("pt-BR", ChangelogLoader.resolveFastlaneDir(Locale.forLanguageTag("pt-PT")))
        assertEquals("zh-TW", ChangelogLoader.resolveFastlaneDir(Locale.forLanguageTag("zh-HK")))
        assertEquals("zh-CN", ChangelogLoader.resolveFastlaneDir(Locale.forLanguageTag("zh-SG")))
        @Suppress("DEPRECATION")
        assertEquals("id", ChangelogLoader.resolveFastlaneDir(Locale("in", "ID")))
        assertEquals("en-US", ChangelogLoader.resolveFastlaneDir(Locale.forLanguageTag("sv-SE")))
    }

    @Test
    fun parseChangelogText_splitsTitleAndBodyAndHandlesEdgeCases() {
        val parsed = ChangelogLoader.parseChangelogText(
            versionCode = 4,
            rawText = "What's new in v2026.12.26:\n• First change\n• Second change\n"
        )
        val expected = ChangelogEntry(
            versionCode = 4,
            title = "What's new in v2026.12.26",
            body = "• First change\n• Second change"
        )
        assertEquals(expected, parsed)

        val cjkParsed = ChangelogLoader.parseChangelogText(
            versionCode = 4,
            rawText = "v2026.12.26 更新内容：\n• 提速"
        )
        assertEquals("v2026.12.26 更新内容", cjkParsed?.title)
        assertEquals("• 提速", cjkParsed?.body)

        val singleLine = ChangelogLoader.parseChangelogText(1, "Initial release")
        assertEquals("#1", singleLine?.title)
        assertEquals("Initial release", singleLine?.body)

        assertNull(ChangelogLoader.parseChangelogText(1, "   \n  "))
    }
}