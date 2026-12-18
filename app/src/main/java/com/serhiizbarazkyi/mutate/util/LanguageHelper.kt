package com.serhiizbarazkyi.mutate.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import com.serhiizbarazkyi.mutate.widget.MutateGlanceWidget
import java.util.Locale

object LanguageHelper {

    private const val PREFS_NAME = "mutate_language_prefs"
    private const val KEY_LANGUAGE_TAG = "app_language_tag"

    // Central registry of supported language codes
    val SUPPORTED_LANGUAGES = listOf("de", "en", "es", "fr", "id", "it", "ja", "ko", "pl", "pt-BR", "tr", "uk", "vi", "zh-CN", "zh-TW")

    private fun getSystemDefaultLocale(): Locale {
        val sysLocales = Resources.getSystem().configuration.locales
        return if (!sysLocales.isEmpty) sysLocales[0] else Locale.getDefault()
    }

    private fun getSavedLanguageTag(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE_TAG, "")
            .orEmpty()
    }

    internal fun normalizeTag(locale: Locale): String {
        val tag = locale.toLanguageTag()
        val lang = locale.language
        return when {
            tag.equals("pt-BR", ignoreCase = true) || lang.equals("pt", ignoreCase = true) -> "pt-BR"
            tag.contains("Hant", ignoreCase = true) || tag.equals("zh-TW", ignoreCase = true) || tag.equals("zh-HK", ignoreCase = true) -> "zh-TW"
            lang.equals("zh", ignoreCase = true) -> "zh-CN"
            lang.equals("in", ignoreCase = true) || lang.equals("id", ignoreCase = true) ||
                    tag.equals("id", ignoreCase = true) || tag.startsWith("id-", ignoreCase = true) -> "id"
            else -> lang
        }
    }

    /**
     * Wraps base Context with persisted per-app locale on Android 8-12 (API < 33).
     * Android 13+ handles per-app locales natively via LocaleManager.
     */
    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val savedTag = getSavedLanguageTag(base)
        val locale = if (savedTag.isEmpty()) getSystemDefaultLocale() else Locale.forLanguageTag(savedTag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    /**
     * Checks if the device's default system language is directly supported by the app.
     */
    fun isSystemLanguageSupported(): Boolean {
        val locale = getSystemDefaultLocale()
        val normalized = normalizeTag(locale)
        val lang = locale.language.lowercase(Locale.ROOT)
        val tag = locale.toLanguageTag()
        return SUPPORTED_LANGUAGES.any {
            it.equals(normalized, ignoreCase = true) ||
                    it.equals(lang, ignoreCase = true) ||
                    it.equals(tag, ignoreCase = true)
        }
    }

    /**
     * Retrieves the active language tag ("" for system default, "uk", "en", etc.).
     */
    fun getCurrentLanguageTag(context: Context): String {
        val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (locales == null || locales.isEmpty) return ""
            locales[0]
        } else {
            val savedTag = getSavedLanguageTag(context)
            if (savedTag.isEmpty()) return ""
            Locale.forLanguageTag(savedTag)
        }
        return normalizeTag(locale)
    }

    fun getActiveLocale(context: Context): Locale {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (locales != null && !locales.isEmpty) {
                return locales[0]
            }
            return getSystemDefaultLocale()
        }
        val savedTag = getSavedLanguageTag(context)
        return if (savedTag.isEmpty()) getSystemDefaultLocale() else Locale.forLanguageTag(savedTag)
    }

    fun localizedContext(context: Context): Context {
        val targetLocale = getActiveLocale(context)
        Locale.setDefault(targetLocale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(targetLocale)
        return context.createConfigurationContext(config)
    }

    /**
     * Sets the application language per-app on Android 13+ or persists and applies configuration on older versions.
     */
    fun setLanguage(context: Context, tag: String) {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeList = if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
            context.getSystemService(LocaleManager::class.java)?.applicationLocales = localeList
        } else {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
                putString(KEY_LANGUAGE_TAG, tag)
            }
            val locale = if (tag.isEmpty()) getSystemDefaultLocale() else Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            listOfNotNull(context, appContext.takeIf { it !== context }).forEach { ctx ->
                val config = Configuration(ctx.resources.configuration)
                config.setLocale(locale)
                @Suppress("DEPRECATION")
                ctx.resources.updateConfiguration(config, ctx.resources.displayMetrics)
            }
            (context as? Activity)?.recreate()
        }
        MutateGlanceWidget.updateAllWidgets(appContext)
    }
}