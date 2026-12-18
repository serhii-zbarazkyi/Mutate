package com.serhiizbarazkyi.mutate.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class LanguageHelperTest {

    @Test
    fun normalizeTag_handlesLegacyIndonesianAndRegionalVariants() {
        assertEquals("id", LanguageHelper.normalizeTag(Locale.forLanguageTag("id")))
        assertEquals("id", LanguageHelper.normalizeTag(Locale.forLanguageTag("id-ID")))
        @Suppress("DEPRECATION")
        assertEquals("id", LanguageHelper.normalizeTag(Locale("in", "ID")))
        assertEquals("pt-BR", LanguageHelper.normalizeTag(Locale.forLanguageTag("pt-PT")))
        assertEquals("zh-TW", LanguageHelper.normalizeTag(Locale.forLanguageTag("zh-HK")))
        assertEquals("zh-CN", LanguageHelper.normalizeTag(Locale.forLanguageTag("zh-SG")))
        assertEquals("uk", LanguageHelper.normalizeTag(Locale.forLanguageTag("uk-UA")))
    }
}