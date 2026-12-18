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
import java.io.File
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

    fun buildSnapshotsCsv(page: WebPage, snapshots: List<PageSnapshot>): String {
        val sb = StringBuilder()
        sb.appendLine("Timestamp,DateTime,PageName,PageUrl,AddedCount,RemovedCount,AddedText,RemovedText,ArchiveUrl")
        snapshots.sortedByDescending { it.timestamp }.forEach { snap ->
            sb.append(snap.timestamp).append(",")
            sb.append(escapeCsv(formatTimestamp(snap.timestamp))).append(",")
            sb.append(escapeCsv(page.name)).append(",")
            sb.append(escapeCsv(page.url)).append(",")
            sb.append(snap.addedCount).append(",")
            sb.append(snap.removedCount).append(",")
            sb.append(escapeCsv(snap.addedText)).append(",")
            sb.append(escapeCsv(snap.removedText)).append(",")
            sb.append(escapeCsv(snap.archiveUrl))
            sb.appendLine()
        }
        return sb.toString()
    }

    fun buildPriceHistoryCsv(page: WebPage, records: List<PriceRecord>): String {
        val sb = StringBuilder()
        sb.appendLine("Timestamp,DateTime,PageName,PageUrl,Price,Difference,PercentChange")
        val sorted = records.sortedBy { it.timestamp }
        var previousPrice: Double? = null
        val rows = mutableListOf<String>()

        for ((timestamp, price) in sorted) {
            val diff = if (previousPrice != null) price - previousPrice else 0.0
            val percent = if (previousPrice != null && previousPrice > 0.0) (diff / previousPrice) * 100.0 else 0.0
            previousPrice = price

            val row = "${timestamp}," +
                    "${escapeCsv(formatTimestamp(timestamp))}," +
                    "${escapeCsv(page.name)}," +
                    "${escapeCsv(page.url)}," +
                    "${price}," +
                    "${String.format(Locale.US, "%.2f", diff)}," +
                    "${String.format(Locale.US, "%.2f", percent)}%"
            rows.add(row)
        }

        rows.reversed().forEach { sb.appendLine(it) }
        return sb.toString()
    }

    fun shareCsv(
        context: Context,
        title: String,
        csvContent: String,
        onError: () -> Unit = {
            Toast.makeText(context, context.getString(R.string.share_could_not_open), Toast.LENGTH_SHORT).show()
        }
    ) {
        try {
            val exportDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
            val cutoffMs = System.currentTimeMillis() - (60L * 60L * 1000L)
            exportDir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoffMs) {
                    runCatching { file.delete() }
                }
            }

            val safeBaseName = title
                .replace(Regex("""[^\p{L}\p{N}_-]+"""), "_")
                .trim('_')
                .take(48)
                .ifBlank { "mutate_export" }
            val exportFile = File(exportDir, "${safeBaseName}_${System.currentTimeMillis()}.csv")
            // Prefix UTF-8 BOM so spreadsheet apps decode Cyrillic and Unicode characters properly
            exportFile.writeText("\uFEFF$csvContent", Charsets.UTF_8)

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