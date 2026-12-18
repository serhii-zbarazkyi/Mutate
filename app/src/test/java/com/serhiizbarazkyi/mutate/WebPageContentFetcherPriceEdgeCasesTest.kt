package com.serhiizbarazkyi.mutate

import org.junit.Assert.*
import org.junit.Test

/**
 * Extra edge cases for WebPageContentFetcher.extractPrice /
 * extractPriceCandidates not covered by the basic tests in WebPageTriggersAndPriceTest.
 * This logic (regex + scoring) breaks easily and silently during refactoring,
 * so keep explicit examples for each number format and for each case where
 * a candidate must be REJECTED.
 */
class WebPageContentFetcherPriceEdgeCasesTest {

    @Test
    fun euThousandsWithDot() {
        // 1.299,99 — EU format: dot = thousands separator, comma = decimal
        assertEquals(1299.99, WebPageContentFetcher.extractPrice("Ціна: 1.299,99 грн")!!, 0.01)
    }

    @Test
    fun usThousandsWithComma() {
        // 1,299.99 — US format: comma = thousands separator, dot = decimal
        assertEquals(1299.99, WebPageContentFetcher.extractPrice("Price: 1,299.99 USD")!!, 0.01)
    }

    @Test
    fun ambiguousCommaAsThousandsSeparator() {
        // "1,299" with price keyword but without nearby currency hint
        // — treat comma as thousands separator (exactly 3 digits after the comma).
        assertEquals(1299.0, WebPageContentFetcher.extractPrice("Ціна: 1,299 в наявності")!!, 0.01)
    }

    @Test
    fun bareYearWithoutCurrency_isIgnored() {
        // "2024" without nearby currency/keyword must not be treated as a price.
        assertNull(WebPageContentFetcher.extractPrice("Модель 2024 року випуску"))
    }

    @Test
    fun yearNextToCurrency_isNotAutomaticallyExcluded() {
        // If explicit currency is nearby, a year-range number can still be a price
        // (artificial but possible) — main point is that clear price text still works.
        assertEquals(500.0, WebPageContentFetcher.extractPrice("Знижка! Було 2024 грн, стало 500 грн")!!, 0.01)
    }

    @Test
    fun largeArticleNumberWithoutContext_isIgnored() {
        // Large bare number (barcode/SKU) without currency or keyword
        // must not be recognized as a price.
        assertNull(WebPageContentFetcher.extractPrice("Артикул: 4780123456789"))
    }

    @Test
    fun percentSignImmediatelyAfterNumber_isIgnored() {
        assertEquals(1000.0, WebPageContentFetcher.extractPrice("−15% Ціна 1000 грн")!!, 0.01)
    }

    @Test
    fun noNumbersAtAll_returnsNull() {
        assertNull(WebPageContentFetcher.extractPrice("Немає жодних цифр у цьому тексті"))
    }

    @Test
    fun blankText_returnsNull() {
        assertNull(WebPageContentFetcher.extractPrice(""))
        assertNull(WebPageContentFetcher.extractPrice("   "))
    }

    @Test
    fun nonBreakingSpaceAsThousandsSeparator() {
        // Real sites often use NBSP (\u00A0) instead of a regular space.
        assertEquals(12999.0, WebPageContentFetcher.extractPrice("Ціна: 12\u00A0999 грн")!!, 0.01)
    }

    @Test
    fun keywordAloneWithoutCurrency_stillBoostsScore() {
        // "price" near a number should boost score even without a currency symbol.
        assertEquals(350.0, WebPageContentFetcher.extractPrice("артикул 999999, ціна 350")!!, 0.01)
    }

    @Test
    fun yearNearPriceKeywordWithoutCurrency_isExcludedInFavorOfRealPrice() {
        // "2024" is near keyword "ціна", but lacks currency symbol and must be discarded as year.
        assertEquals(2500.0, WebPageContentFetcher.extractPrice("Модель 2024 року, ціна 2500")!!, 0.01)
    }

    @Test
    fun usMillionsWithCommas() {
        assertEquals(1250000.0, WebPageContentFetcher.extractPrice("Price: $1,250,000")!!, 0.01)
        assertEquals(1250000.50, WebPageContentFetcher.extractPrice("Price: 1,250,000.50 USD")!!, 0.01)
    }

    @Test
    fun euMillionsWithDots() {
        assertEquals(1250000.0, WebPageContentFetcher.extractPrice("Ціна: 1.250.000 грн")!!, 0.01)
        assertEquals(1250000.50, WebPageContentFetcher.extractPrice("Ціна: 1.250.000,50 грн")!!, 0.01)
    }

    @Test
    fun smallDecimalsWithThreeDigitsNotTreatedAsThousands() {
        assertEquals(0.005, WebPageContentFetcher.extractPrice("Price: 0.005 USD")!!, 0.0001)
        assertEquals(0.5, WebPageContentFetcher.extractPrice("Price: 0.500 USD")!!, 0.0001)
        assertEquals(0.005, WebPageContentFetcher.extractPrice("Ціна: 0,005 грн")!!, 0.0001)
    }

    @Test
    fun newlineBetweenNumbers_doesNotMergeIntoSinglePrice() {
        assertEquals(
            900.0,
            WebPageContentFetcher.extractPrice("Quantity: 29 units in stock\nPrice: 900 USD")!!,
            0.01
        )
        val price = WebPageContentFetcher.extractPrice("29\n900 USD")!!
        assertNotEquals(29900.0, price, 0.01)
    }

    @Test
    fun shortLineWithNumberBeforePriceLine_doesNotStealCurrencyContext() {
        assertEquals(
            1000.0,
            WebPageContentFetcher.extractPrice("Items found: 1\nPhone A - 1000 USD")!!,
            0.01
        )
        assertEquals(
            850.0,
            WebPageContentFetcher.extractPrice("Qty: 2\n850 USD")!!,
            0.01
        )
    }

    @Test
    fun deliveryDateNumbers_doNotStealCurrencyAndProductPriceBeatsDeliveryFee() {
        val amazonText = "$53.00\n$26.30 delivery January 4 - 19. Details"
        assertEquals(53.0, WebPageContentFetcher.extractPrice(amazonText)!!, 0.01)

        val deliveryOnly = "$26.30 delivery January 4 - 19. Details"
        assertEquals(26.30, WebPageContentFetcher.extractPrice(deliveryOnly)!!, 0.01)
    }
}
