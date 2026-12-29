package com.serhiizbarazkyi.mutate.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InlineDiffUtilsTest {

    @Test
    fun tokenizeForWordDiff_keepsFormattedNumbersAndVersionsIntact() {
        val tokens = tokenizeForWordDiff("Wikipedia 7,281,546 articles • 1 299,99 грн • v2.4.1")
        assertTrue("7,281,546" in tokens)
        assertTrue("1 299,99" in tokens)
        assertTrue("v2.4.1" in tokens)
    }

    @Test
    fun buildStructuredDiff_pairsWikipediaEditAndHighlightsWholeNumber() {
        val oldLine = "240,337 active editors 7,281,543 articles in English"
        val newLine = "240,337 active editors 7,281,546 articles in English"

        val structured = buildStructuredDiff(
            removed = listOf(oldLine),
            added = listOf(newLine)
        )

        assertEquals(1, structured.modified.size)
        assertTrue(structured.addedOnly.isEmpty())
        assertTrue(structured.removedOnly.isEmpty())

        val segments = structured.modified.first().segments
        assertTrue(segments.any { it.kind == InlineDiffKind.REMOVED && it.text == "7,281,543" })
        assertTrue(segments.any { it.kind == InlineDiffKind.ADDED && it.text == "7,281,546" })
    }

    @Test
    fun buildStructuredDiff_mergesAdjacentChangedWordsAcrossWhitespace() {
        val oldLine = "Купити iPhone 15 Pro в Києві за вигідною ціною"
        val newLine = "Купити Samsung S24 Ultra в Києві за вигідною ціною"

        val structured = buildStructuredDiff(
            removed = listOf(oldLine),
            added = listOf(newLine)
        )

        assertEquals(1, structured.modified.size)
        val segments = structured.modified.first().segments
        assertTrue(segments.any { it.kind == InlineDiffKind.REMOVED && it.text == "iPhone 15 Pro" })
        assertTrue(segments.any { it.kind == InlineDiffKind.ADDED && it.text == "Samsung S24 Ultra" })
    }

    @Test
    fun buildStructuredDiff_doesNotPairUnrelatedSentences() {
        val structured = buildStructuredDiff(
            removed = listOf("Weather forecast sunny tomorrow"),
            added = listOf("Apple announces new MacBook Pro laptop")
        )

        assertTrue(structured.modified.isEmpty())
        assertEquals(1, structured.addedOnly.size)
        assertEquals(1, structured.removedOnly.size)
    }

    @Test
    fun buildStructuredDiff_pairsShortPriceLineWithOneAnchor() {
        val structured = buildStructuredDiff(
            removed = listOf("Price: $299"),
            added = listOf("Price: $249")
        )

        assertEquals(1, structured.modified.size)
        val segments = structured.modified.first().segments
        assertTrue(segments.any { it.kind == InlineDiffKind.REMOVED && it.text == "299" })
        assertTrue(segments.any { it.kind == InlineDiffKind.ADDED && it.text == "249" })
    }

    @Test
    fun computeInlineWordDiff_returnsNullWhenExceedingTokenLimit() {
        val hugeOld = (1..460).joinToString(" ") { "word$it" }
        val hugeNew = "$hugeOld extra"
        assertNull(computeInlineWordDiff(hugeOld, hugeNew))

        val normal = computeInlineWordDiff("Version 1.0 released", "Version 2.0 released")
        assertNotNull(normal)
    }
}