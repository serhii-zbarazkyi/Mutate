package com.serhiizbarazkyi.mutate.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.screens.PriceRecord
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.io.Writer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object CsvExporter {

    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val FORMULA_PREFIX_CHARS = charArrayOf('=', '+', '-', '@', '\t', '\r')

    private fun formatTimestamp(timestamp: Long): String {
        return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(isoFormatter)
    }

    internal fun neutralizeCsvFormula(value: String): String {
        if (value.isEmpty()) return value
        val firstNonSpace = value.trimStart().firstOrNull()
        return if (value[0] in FORMULA_PREFIX_CHARS || (firstNonSpace != null && firstNonSpace in FORMULA_PREFIX_CHARS)) {
            "'$value"
        } else {
            value
        }
    }

    internal fun escapeCsv(value: String): String {
        val safeValue = neutralizeCsvFormula(value)
        val needsQuotes = safeValue.startsWith("'") ||
                safeValue.contains(",") ||
                safeValue.contains("\"") ||
                safeValue.contains("\n") ||
                safeValue.contains("\r")
        return if (needsQuotes) {
            "\"" + safeValue.replace("\"", "\"\"") + "\""
        } else {
            safeValue
        }
    }

    fun writeSnapshotsCsv(page: WebPage, snapshots: List<PageSnapshot>, out: Appendable) {
        val escapedName = escapeCsv(page.name)
        val escapedUrl = escapeCsv(page.url)
        out.append("Timestamp,DateTime,PageName,PageUrl,AddedCount,RemovedCount,AddedText,RemovedText,ArchiveUrl\n")
        snapshots.sortedByDescending { it.timestamp }.forEach { snap ->
            out.append(snap.timestamp.toString()).append(',')
            out.append(escapeCsv(formatTimestamp(snap.timestamp))).append(',')
            out.append(escapedName).append(',')
            out.append(escapedUrl).append(',')
            out.append(snap.addedCount.toString()).append(',')
            out.append(snap.removedCount.toString()).append(',')
            out.append(escapeCsv(snap.addedText)).append(',')
            out.append(escapeCsv(snap.removedText)).append(',')
            out.append(escapeCsv(snap.archiveUrl)).append('\n')
        }
    }

    fun buildSnapshotsCsv(page: WebPage, snapshots: List<PageSnapshot>): String =
        buildString { writeSnapshotsCsv(page, snapshots, this) }

    fun writePriceHistoryCsv(page: WebPage, records: List<PriceRecord>, out: Appendable) {
        val escapedName = escapeCsv(page.name)
        val escapedUrl = escapeCsv(page.url)
        out.append("Timestamp,DateTime,PageName,PageUrl,Price,Difference,PercentChange\n")
        val sorted = records.sortedBy { it.timestamp }
        val diffs = DoubleArray(sorted.size)
        val percents = DoubleArray(sorted.size)
        var previousPrice: Double? = null

        for (i in sorted.indices) {
            val price = sorted[i].price
            val diff = if (previousPrice != null) price - previousPrice else 0.0
            val percent = if (previousPrice != null && previousPrice > 0.0) (diff / previousPrice) * 100.0 else 0.0
            diffs[i] = diff
            percents[i] = percent
            previousPrice = price
        }

        for (i in sorted.indices.reversed()) {
            val record = sorted[i]
            out.append(record.timestamp.toString()).append(',')
            out.append(escapeCsv(formatTimestamp(record.timestamp))).append(',')
            out.append(escapedName).append(',')
            out.append(escapedUrl).append(',')
            out.append(record.price.toString()).append(',')
            out.append(String.format(Locale.US, "%.2f", diffs[i])).append(',')
            out.append(String.format(Locale.US, "%.2f", percents[i])).append("%\n")
        }
    }

    fun buildPriceHistoryCsv(page: WebPage, records: List<PriceRecord>): String =
        buildString { writePriceHistoryCsv(page, records, this) }

    fun shareCsvStream(
        context: Context,
        title: String,
        writerAction: (Writer) -> Unit,
        onError: () -> Unit = {
            Toast.makeText(context, context.getString(R.string.share_could_not_open), Toast.LENGTH_SHORT).show()
        }
    ) {
        try {
            val exportDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
            val cutoffMs = System.currentTimeMillis() - (60L * 60L * 1000L)
            exportDir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoffMs) {
                    try {
                        file.delete()
                    } catch (_: Exception) {}
                }
            }

            val safeBaseName = title
                .replace(Regex("""[^\p{L}\p{N}_-]+"""), "_")
                .trim('_')
                .take(48)
                .ifBlank { "mutate_export" }
            val exportFile = File(exportDir, "${safeBaseName}_${System.currentTimeMillis()}.csv")
            // Prefix UTF-8 BOM so spreadsheet apps decode Cyrillic and Unicode characters properly
            BufferedWriter(OutputStreamWriter(FileOutputStream(exportFile), Charsets.UTF_8), 32 * 1024).use { writer ->
                writer.write('\uFEFF'.code)
                writerAction(writer)
                writer.flush()
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                exportFile
            )

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                clipData = ClipData.newRawUri(title, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val shareIntent = Intent.createChooser(sendIntent, title).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(shareIntent)
        } catch (_: Exception) {
            onError()
        }
    }
}