package com.serhiizbarazkyi.mutate

import androidx.compose.runtime.Immutable

@Immutable
data class SiteFormDraft(
    val name: String = "",
    val url: String = "",
    val intervalMin: Long = 15L,
    val cssSelector: String = "",
    val ignoreSelector: String = "",
    val regexPattern: String = "",
    val keywords: String = "",
    val triggerType: TriggerType = TriggerType.ANY_CHANGE,
    val category: String = "",
    val colorTag: Int = 0,
    val autoArchive: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isCustomSchedule: Boolean = false,
    val scheduleDays: Int = 127,
    val scheduleStartHour: Int = 9,
    val scheduleEndHour: Int = 18,
    val notifyOnErrors: Boolean = true,
    val proxyType: Int = 0,
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val customHeaders: String = "",
    val isAdaptivePolling: Boolean = true,
    val useJsRender: Boolean = true,
    val triggerTypes: String = "",
    val numericThreshold: String = "",
    val keywordDisappeared: String = "",
    val numericGreaterThan: String = "",
    val jsRenderDelaySeconds: Int = 0,
    val minChangeWords: Int = 0
) {
    companion object {
        fun fromWebPage(page: WebPage): SiteFormDraft {
            val isProxyActive = page.proxyType != 0 && page.proxyHost.isNotBlank()
            val activeTriggers = page.getActiveTriggerTypes()
            return SiteFormDraft(
                name = page.name,
                url = page.url,
                intervalMin = page.checkIntervalMin.coerceAtLeast(15L),
                cssSelector = page.cssSelector,
                ignoreSelector = page.ignoreSelector,
                regexPattern = page.regexPattern,
                keywords = page.keywords,
                triggerType = activeTriggers.firstOrNull() ?: page.triggerType,
                category = page.category,
                colorTag = page.colorTag,
                autoArchive = page.autoArchive,
                isDesktopMode = page.isDesktopMode,
                isCustomSchedule = page.isCustomSchedule,
                scheduleDays = page.scheduleDays,
                scheduleStartHour = page.scheduleStartHour,
                scheduleEndHour = page.scheduleEndHour,
                notifyOnErrors = page.notifyOnErrors,
                proxyType = if (isProxyActive) page.proxyType else 0,
                proxyHost = if (isProxyActive) page.proxyHost else "",
                proxyPort = if (isProxyActive) page.proxyPort else 0,
                proxyUsername = if (isProxyActive) page.proxyUsername else "",
                proxyPassword = if (isProxyActive) page.proxyPassword else "",
                customHeaders = page.customHeaders,
                isAdaptivePolling = page.isAdaptivePolling,
                useJsRender = page.useJsRender,
                triggerTypes = activeTriggers.joinToString(",") { it.code.toString() },
                numericThreshold = page.numericThreshold,
                keywordDisappeared = page.keywordDisappeared,
                numericGreaterThan = page.numericGreaterThan,
                jsRenderDelaySeconds = page.jsRenderDelaySeconds,
                minChangeWords = page.minChangeWords
            )
        }
    }
}