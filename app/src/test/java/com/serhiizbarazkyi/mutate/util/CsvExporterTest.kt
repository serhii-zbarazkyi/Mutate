package com.serhiizbarazkyi.mutate.util

import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.screens.PriceRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    @Test
    fun buildSnapshotsCsv_escapesQuotesNeutralizesFormulasAndSortsNewestFirst() {
        val page = WebPage(
            name = "=Store, \"Main\"",
            url = "https://example.com/item",
            lastChecked = 0L
        )
        val snapshots = listOf(
            PageSnapshot(
                pageId = 1L,
                timestamp = 1_700_000_000_000L,
                addedCount = 1,
                removedCount = 0,
                addedText = "@SUM(1,2)",
                removedText = "",
                archiveUrl = "https://web.archive.org/web/2026/https://example.com/item"
            ),
            PageSnapshot(
                pageId = 1L,
                timestamp = 1_700_000_060_000L,
                addedCount = 2,
                removedCount = 1,
                addedText = "+100%\nLine 2",
                removedText = "-old",
                archiveUrl = ""
            )
        )

        val csv = CsvExporter.buildSnapshotsCsv(page, snapshots)
        val lines = csv.trimEnd().lines()

        assertEquals(
            "Timestamp,DateTime,PageName,PageUrl,AddedCount,RemovedCount,AddedText,RemovedText,ArchiveUrl",
            lines[0]
        )
        assertTrue(lines[1].startsWith("1700000060000,"))
        assertTrue(csv.contains("\"'=Store, \"\"Main\"\"\""))
        assertTrue(csv.contains("\"'@SUM(1,2)\""))
        assertTrue(csv.contains("\"'+100%\nLine 2\""))
        assertTrue(csv.contains("\"'-old\""))
    }

    @Test
    fun buildPriceHistoryCsv_computesDifferencesAndPercentagesInReverseOrder() {
        val page = WebPage(
            name = "Laptop",
            url = "https://example.com/laptop",
            lastChecked = 0L
        )
        val records = listOf(
            PriceRecord(timestamp = 1_700_000_000_000L, price = 1000.0),
            PriceRecord(timestamp = 1_700_000_060_000L, price = 800.0)
        )

        val csv = CsvExporter.buildPriceHistoryCsv(page, records)
        val lines = csv.trimEnd().lines()

        assertEquals(3, lines.size)
        assertTrue(lines[1].startsWith("1700000060000,"))
        assertTrue(lines[1].endsWith(",800.0,-200.00,-20.00%"))
        assertTrue(lines[2].startsWith("1700000000000,"))
        assertTrue(lines[2].endsWith(",1000.0,0.00,0.00%"))
    }
}