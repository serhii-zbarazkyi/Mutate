package com.serhiizbarazkyi.mutate.util

import android.content.Context
import android.content.res.AssetManager
import java.util.Locale

data class ChangelogEntry(
    val versionCode: Int,
    val title: String,
    val body: String
)

object ChangelogLoader {

    private const val ASSETS_ROOT = "changelogs"
    private const val FALLBACK_LOCALE_DIR = "en-US"
    private const val MAX_VISIBLE_ENTRIES = 5

    private val FASTLANE_LOCALE_DIRS: Map<String, String> = mapOf(
        "de" to "de-DE",
        "en" to "en-US",
        "es" to "es-ES",
        "fr" to "fr-FR",
        "id" to "id",
        "it" to "it-IT",
        "ja" to "ja-JP",
        "ko" to "ko-KR",
        "pl" to "pl-PL",
        "pt-BR" to "pt-BR",
        "tr" to "tr-TR",
        "uk" to "uk",
        "vi" to "vi",
        "zh-CN" to "zh-CN",
        "zh-TW" to "zh-TW"
    )

    internal fun resolveFastlaneDir(locale: Locale): String {
        val normalized = LanguageHelper.normalizeTag(locale)
        return FASTLANE_LOCALE_DIRS[normalized] ?: FALLBACK_LOCALE_DIR
    }

    internal fun parseChangelogText(versionCode: Int, rawText: String): ChangelogEntry? {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        return if (lines.size == 1) {
            ChangelogEntry(
                versionCode = versionCode,
                title = "#$versionCode",
                body = lines.first()
            )
        } else {
            val title = lines.first().trimEnd(':', '：').trim()
            val body = lines.drop(1).joinToString("\n")
            ChangelogEntry(
                versionCode = versionCode,
                title = title,
                body = body
            )
        }
    }

    fun loadChangelogs(context: Context, maxEntries: Int = MAX_VISIBLE_ENTRIES): List<ChangelogEntry> {
        val locale = LanguageHelper.getActiveLocale(context)
        val primaryDir = resolveFastlaneDir(locale)
        val assets = context.assets

        val primaryEntries = loadFromDir(assets, primaryDir, maxEntries)
        if (primaryDir == FALLBACK_LOCALE_DIR) {
            return primaryEntries
        }

        val fallbackEntries = loadFromDir(assets, FALLBACK_LOCALE_DIR, maxEntries)
        if (primaryEntries.isEmpty()) return fallbackEntries

        val byCode = LinkedHashMap<Int, ChangelogEntry>()
        fallbackEntries.forEach { byCode[it.versionCode] = it }
        primaryEntries.forEach { byCode[it.versionCode] = it }
        return byCode.values
            .sortedByDescending { it.versionCode }
            .take(maxEntries)
    }

    private fun loadFromDir(
        assets: AssetManager,
        localeDir: String,
        maxEntries: Int
    ): List<ChangelogEntry> {
        val dirPath = "$ASSETS_ROOT/$localeDir"
        val fileNames = runCatching { assets.list(dirPath).orEmpty() }.getOrDefault(emptyArray())
        return fileNames
            .mapNotNull { fileName ->
                if (!fileName.endsWith(".txt")) return@mapNotNull null
                val code = fileName.removeSuffix(".txt").toIntOrNull() ?: return@mapNotNull null
                code to fileName
            }
            .sortedByDescending { it.first }
            .take(maxEntries)
            .mapNotNull { [code, fileName] ->
                val raw = runCatching {
                    assets.open("$dirPath/$fileName").bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.getOrNull() ?: return@mapNotNull null
                parseChangelogText(code, raw)
            }
    }
}