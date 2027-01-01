package com.serhiizbarazkyi.mutate.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.PageMonitorWorker
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.ui.components.SiteDetailTopControls
import com.serhiizbarazkyi.mutate.ui.theme.LocalRelativeTimeTick
import com.serhiizbarazkyi.mutate.ui.theme.MutateCardSection
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.formatAbsoluteTimestamp
import com.serhiizbarazkyi.mutate.util.formatDataSize
import com.serhiizbarazkyi.mutate.util.formatDurationMinutes
import com.serhiizbarazkyi.mutate.util.formatReadableTimestamp
import com.serhiizbarazkyi.mutate.util.formatSinceTimestamp
import com.serhiizbarazkyi.mutate.util.sanitizeUrl
import kotlinx.coroutines.flow.Flow
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private const val ACTIVITY_CHART_DAYS = 14

private fun formatAvgDelta(value: Double): String {
    val symbols = DecimalFormatSymbols(Locale.US)
    return DecimalFormat("0.#", symbols).format(value.coerceAtLeast(0.0))
}

private fun computeAvgChangeText(snapshots: List<PageSnapshot>): String? {
    if (snapshots.isEmpty() || snapshots.none { it.addedCount > 0 || it.removedCount > 0 }) {
        return null
    }
    val avgAdded = snapshots.sumOf { it.addedCount.toLong() }.toDouble() / snapshots.size
    val avgRemoved = snapshots.sumOf { it.removedCount.toLong() }.toDouble() / snapshots.size
    return "+${formatAvgDelta(avgAdded)} / -${formatAvgDelta(avgRemoved)}"
}

private fun computeDailyActivityCounts(
    snapshots: List<PageSnapshot>,
    today: LocalDate,
    days: Int = ACTIVITY_CHART_DAYS
): List<Int> {
    val counts = IntArray(days)
    val zoneId = ZoneId.systemDefault()
    val startDay = today.minusDays((days - 1).toLong())
    for (snap in snapshots) {
        if (snap.timestamp <= 0L) continue
        val day = Instant.ofEpochMilli(snap.timestamp).atZone(zoneId).toLocalDate()
        val offset = ChronoUnit.DAYS.between(startDay, day).toInt()
        if (offset in 0 until days) {
            counts[offset]++
        }
    }
    return counts.toList()
}

private fun formatErrorDurationText(
    context: Context,
    errorSince: Long,
    now: Long
): String {
    val durationMs = (now - errorSince).coerceAtLeast(0L)
    val totalMinutes = durationMs / 60_000L
    val hoursUnit = context.getString(R.string.hours_short)
    val minutesUnit = context.getString(R.string.minutes_short)
    return when {
        totalMinutes < 1L -> context.getString(R.string.just_now)
        totalMinutes < 48L * 60L -> formatDurationMinutes(totalMinutes, hoursUnit, minutesUnit)
        else -> {
            val days = (totalMinutes / (24L * 60L)).toInt().coerceAtLeast(1)
            context.resources.getQuantityString(
                R.plurals.plurals_analytics_days_count,
                days,
                days,
                formatSinceTimestamp(errorSince)
            )
        }
    }
}

private enum class NextCheckTone {
    NORMAL,
    SLEEP,
    WARNING,
    ERROR
}

private data class NextCheckDisplay(
    val text: String,
    val tone: NextCheckTone
)

private data class RuntimeCheckStatus(
    val hasInternet: Boolean,
    val isUnmeteredWifi: Boolean,
    val isBatteryLow: Boolean
)

private fun readBatteryLow(context: Context): Boolean {
    return try {
        val batteryIntent = context.applicationContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return false
        val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        if (plugged != 0) return false
        val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return false
        (level * 100) / scale <= 15
    } catch (_: Exception) {
        false
    }
}

private fun readNetworkState(connectivityManager: ConnectivityManager?): Pair<Boolean, Boolean> {
    if (connectivityManager == null) return true to true
    return try {
        val network = connectivityManager.activeNetwork ?: return false to false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false to false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isUnmetered = hasInternet && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        hasInternet to isUnmetered
    } catch (_: SecurityException) {
        true to true
    }
}

private fun readRuntimeCheckStatus(context: Context): RuntimeCheckStatus {
    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val [hasInternet, isUnmetered] = readNetworkState(cm)
    return RuntimeCheckStatus(
        hasInternet = hasInternet,
        isUnmeteredWifi = isUnmetered,
        isBatteryLow = readBatteryLow(context)
    )
}

@Composable
private fun rememberRuntimeCheckStatus(
    context: Context,
    relativeTimeTick: Long
): RuntimeCheckStatus {
    val appContext = context.applicationContext
    val connectivityManager = remember(appContext) {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    var networkState by remember(connectivityManager) {
        mutableStateOf(readNetworkState(connectivityManager))
    }

    DisposableEffect(connectivityManager) {
        networkState = readNetworkState(connectivityManager)
        if (connectivityManager == null) {
            return@DisposableEffect onDispose {}
        }
        val mainHandler = Handler(Looper.getMainLooper())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networkState = readNetworkState(connectivityManager)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                networkState = readNetworkState(connectivityManager)
            }

            override fun onLost(network: Network) {
                networkState = readNetworkState(connectivityManager)
            }

            override fun onUnavailable() {
                networkState = false to false
            }
        }
        val registered = runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback, mainHandler)
            true
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { connectivityManager.unregisterNetworkCallback(callback) }
            }
        }
    }

    val isBatteryLow = remember(appContext, relativeTimeTick) {
        readBatteryLow(appContext)
    }
    val [hasInternet, isUnmeteredWifi] = networkState
    return RuntimeCheckStatus(
        hasInternet = hasInternet,
        isUnmeteredWifi = isUnmeteredWifi,
        isBatteryLow = isBatteryLow
    )
}

private fun isHourInScheduleWindow(hour: Int, startHour: Int, endHour: Int): Boolean = when {
    startHour < endHour -> hour in startHour until endHour
    startHour > endHour -> hour !in endHour until startHour
    else -> false
}

private fun formatNextCustomScheduleStart(
    page: WebPage,
    nowDateTime: LocalDateTime,
    locale: Locale
): String? {
    val today = nowDateTime.toLocalDate()
    for (dayOffset in 0..7) {
        val candidateDate = today.plusDays(dayOffset.toLong())
        val dayMask = 1 shl (candidateDate.dayOfWeek.value - 1)
        if ((page.scheduleDays and dayMask) == 0) continue
        val startHourLoop = if (dayOffset == 0) nowDateTime.hour + 1 else 0
        for (hour in startHourLoop..23) {
            if (isHourInScheduleWindow(hour, page.scheduleStartHour, page.scheduleEndHour)) {
                val timePart = String.format(locale, "%02d:00", hour)
                return if (dayOffset == 0) {
                    timePart
                } else {
                    val dayPart = candidateDate.dayOfWeek
                        .getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                        .replaceFirstChar { it.titlecase(locale) }
                    "$dayPart, $timePart"
                }
            }
        }
    }
    return null
}

private fun resolveNextCheckDisplay(
    context: Context,
    page: WebPage,
    userPreferences: UserPreferences,
    runtimeStatus: RuntimeCheckStatus,
    latestChangeTime: Long?,
    nowMs: Long,
    nowDateTime: LocalDateTime = LocalDateTime.now(),
    locale: Locale = Locale.getDefault()
): NextCheckDisplay {
    if (!userPreferences.masterMonitoringEnabled) {
        return NextCheckDisplay(
            text = context.getString(R.string.widget_monitoring_disabled),
            tone = NextCheckTone.ERROR
        )
    }
    if (!page.isActive) {
        return NextCheckDisplay(
            text = context.getString(R.string.status_paused),
            tone = NextCheckTone.WARNING
        )
    }
    if (LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, page)) {
        return NextCheckDisplay(
            text = context.getString(R.string.site_analytics_local_network_blocked),
            tone = NextCheckTone.ERROR
        )
    }
    if (page.isCustomSchedule && page.scheduleStartHour == page.scheduleEndHour) {
        return NextCheckDisplay(
            text = context.getString(R.string.site_analytics_schedule_zero_window),
            tone = NextCheckTone.WARNING
        )
    }
    if (userPreferences.isQuietHoursActive(nowDateTime.hour)) {
        return NextCheckDisplay(
            text = context.getString(R.string.status_service_sleep, userPreferences.quietEndHour),
            tone = NextCheckTone.SLEEP
        )
    }
    if (!runtimeStatus.hasInternet) {
        return NextCheckDisplay(
            text = context.getString(R.string.site_analytics_waiting_network),
            tone = NextCheckTone.WARNING
        )
    }
    if (userPreferences.onlyWifiEnabled && !runtimeStatus.isUnmeteredWifi) {
        return NextCheckDisplay(
            text = context.getString(R.string.status_service_waiting_wifi),
            tone = NextCheckTone.WARNING
        )
    }
    if (userPreferences.batteryNotLowEnabled && runtimeStatus.isBatteryLow) {
        return NextCheckDisplay(
            text = context.getString(R.string.site_analytics_low_battery),
            tone = NextCheckTone.WARNING
        )
    }
    if (page.isCustomSchedule) {
        val dayMask = 1 shl (nowDateTime.dayOfWeek.value - 1)
        val isAllowedNow = (page.scheduleDays and dayMask) != 0 &&
                isHourInScheduleWindow(nowDateTime.hour, page.scheduleStartHour, page.scheduleEndHour)
        if (!isAllowedNow) {
            val nextWindow = formatNextCustomScheduleStart(page, nowDateTime, locale)
            if (nextWindow != null) {
                return NextCheckDisplay(
                    text = context.getString(R.string.site_analytics_next_schedule_at, nextWindow),
                    tone = NextCheckTone.NORMAL
                )
            }
        }
    }
    if (page.lastChecked == 0L) {
        return NextCheckDisplay(
            text = context.getString(R.string.site_analytics_next_check_pending),
            tone = NextCheckTone.NORMAL
        )
    }

    val effectiveIntervalMin = PageMonitorWorker.computeEffectiveIntervalMinutes(page, latestChangeTime, nowMs)
    val nextCheckAtMs = page.lastChecked + effectiveIntervalMin * 60_000L
    val remainingMs = nextCheckAtMs - nowMs
    if (remainingMs <= 60_000L) {
        return NextCheckDisplay(
            text = context.getString(R.string.site_analytics_next_check_soon),
            tone = NextCheckTone.NORMAL
        )
    }

    val remainingMinutes = (remainingMs + 59_999L) / 60_000L
    val formatted = formatDurationMinutes(
        minutes = remainingMinutes,
        hoursUnit = context.getString(R.string.hours_short),
        minutesUnit = context.getString(R.string.minutes_short)
    )
    return NextCheckDisplay(
        text = context.getString(R.string.site_analytics_next_check_in, formatted),
        tone = NextCheckTone.NORMAL
    )
}

private fun formatRuleWarningValue(
    context: Context,
    ruleHealth: PageChecker.RuleMissInfo
): String {
    val reasonRes = when (ruleHealth.status) {
        PageChecker.RuleMissStatus.SELECTOR_NOT_FOUND -> R.string.rule_miss_selector_short
        PageChecker.RuleMissStatus.REGEX_NO_MATCH -> R.string.rule_miss_regex_no_match_short
        PageChecker.RuleMissStatus.REGEX_INVALID -> R.string.rule_miss_regex_invalid_short
    }
    val reason = context.getString(reasonRes)
    return if (ruleHealth.missCount > 1) "$reason (×${ruleHealth.missCount})" else reason
}

private fun formatUptimeData(page: WebPage): Pair<String, Double>? {
    if (page.totalChecks <= 0L) return null
    val percent = (page.successChecks.toDouble() / page.totalChecks.toDouble() * 100.0)
        .coerceIn(0.0, 100.0)
    val formattedPercent = DecimalFormat("0.#", DecimalFormatSymbols(Locale.US)).format(percent)
    return "$formattedPercent% (${page.successChecks}/${page.totalChecks})" to percent
}

private fun formatLatencyValue(
    latencyMs: Long,
    secondsUnit: String,
    msUnit: String,
    locale: Locale
): String = when {
    latencyMs <= 0L -> "—"
    latencyMs < 1000L -> "$latencyMs $msUnit"
    else -> String.format(locale, "%.1f %s", latencyMs / 1000.0, secondsUnit)
}

internal fun shareSiteAnalytics(
    context: Context,
    page: WebPage,
    snapshots: List<PageSnapshot>,
    userPreferences: UserPreferences = UserPreferences(),
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onError: () -> Unit
) {
    val resources = context.resources
    val currentLocale = Locale.getDefault()
    val now = System.currentTimeMillis()
    val effectiveStartTime = when {
        page.createdAt > 0L -> page.createdAt
        snapshots.isNotEmpty() -> snapshots.minOf { it.timestamp }
        page.lastChecked > 0L -> page.lastChecked
        else -> now
    }
    val daysTracked = ((now - effectiveStartTime) / (24L * 60 * 60 * 1000L)).toInt().coerceAtLeast(0)
    val totalUpdatesCount = snapshots.size
    val updates24h = snapshots.count { it.timestamp >= (now - 24L * 60 * 60 * 1000L) }
    val updates7d = snapshots.count { it.timestamp >= (now - 7L * 24 * 60 * 60 * 1000L) }
    val updates30d = snapshots.count { it.timestamp >= (now - 30L * 24 * 60 * 60 * 1000L) }
    val avgChangeText = computeAvgChangeText(snapshots)

    val activeWindowDays = (daysTracked + 1).coerceIn(1, 30)
    val perDayRate = updates30d.toDouble() / activeWindowDays
    val perWeekRate = perDayRate * 7.0

    val estimatedRhythmText = when {
        snapshots.isEmpty() -> context.getString(R.string.site_analytics_never)
        daysTracked == 0 && totalUpdatesCount <= 1 -> context.getString(R.string.site_analytics_collecting)
        perDayRate >= 1.0 -> {
            val daily = perDayRate.roundToInt().coerceAtLeast(1)
            resources.getQuantityString(R.plurals.plurals_analytics_rhythm_daily, daily, daily)
        }
        (daysTracked >= 6 || updates30d >= 2) && perWeekRate >= 1.0 -> {
            val weekly = perWeekRate.roundToInt().coerceAtLeast(1)
            resources.getQuantityString(R.plurals.plurals_analytics_rhythm_weekly, weekly, weekly)
        }
        daysTracked >= 30 && updates30d > 0 -> {
            resources.getQuantityString(R.plurals.plurals_analytics_rhythm_monthly, updates30d, updates30d)
        }
        else -> context.getString(R.string.site_analytics_frequency_rare)
    }

    val startDateFormatted = DateTimeFormatter.ofPattern("d MMM", currentLocale)
        .format(Instant.ofEpochMilli(effectiveStartTime).atZone(ZoneId.systemDefault()))
    val trackingDurationText = if (daysTracked <= 0) {
        context.getString(R.string.site_analytics_today)
    } else {
        resources.getQuantityString(R.plurals.plurals_analytics_days_count, daysTracked, daysTracked, startDateFormatted)
    }

    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    val statusDisplayText = when {
        page.lastChecked == 0L -> "—"
        page.lastStatusCode == -1 -> context.getString(R.string.status_offline)
        page.lastStatusCode == 304 -> context.getString(R.string.summary_unchanged_304)
        page.lastStatusCode in 200..299 -> context.getString(R.string.status_tile_ok, page.lastStatusCode)
        else -> context.getString(R.string.status_tile_error, page.lastStatusCode)
    }

    val errorDurationText = if (hasNetworkError && page.errorSince > 0L) {
        formatErrorDurationText(context, page.errorSince, now)
    } else {
        null
    }

    val ruleWarningText = if (!hasNetworkError && ruleHealth?.isActive == true) {
        formatRuleWarningValue(context, ruleHealth)
    } else {
        null
    }

    val secondsUnit = context.getString(R.string.seconds_short)
    val msUnit = context.getString(R.string.ms_unit)
    val latencyDisplayText = when {
        page.lastResponseTimeMs <= 0L -> "—"
        page.lastResponseTimeMs < 1000L -> "${page.lastResponseTimeMs} $msUnit"
        else -> String.format(currentLocale, "%.1f %s", page.lastResponseTimeMs / 1000.0, secondsUnit)
    }

    val isCachingSupported = page.lastEtag.isNotBlank() || page.lastModifiedHeader.isNotBlank() ||
            page.lastStatusCode == 304 || page.notModifiedCount > 0L
    val payloadDisplayText = if (page.lastContentLengthBytes > 0) formatDataSize(page.lastContentLengthBytes) else "—"
    val baseCacheText = context.getString(
        if (isCachingSupported) R.string.site_analytics_cache_supported else R.string.site_analytics_cache_not_supported
    )
    val cacheSupportText = if (page.notModifiedCount > 0L && page.successChecks > 0L) {
        "$baseCacheText • ${page.notModifiedCount}/${page.successChecks}"
    } else {
        baseCacheText
    }
    val uptimeText = formatUptimeData(page)?.first
    val avgLatencyText = if (page.successChecks > 0L && page.totalResponseTimeMs > 0L) {
        formatLatencyValue(page.totalResponseTimeMs / page.successChecks, secondsUnit, msUnit, currentLocale)
    } else {
        null
    }

    val latestChangeTime = snapshots.maxOfOrNull { it.timestamp }
    val runtimeStatus = readRuntimeCheckStatus(context)
    val nextCheckText = resolveNextCheckDisplay(
        context = context,
        page = page,
        userPreferences = userPreferences,
        runtimeStatus = runtimeStatus,
        latestChangeTime = latestChangeTime,
        nowMs = now,
        locale = currentLocale
    ).text

    shareAnalyticsReport(
        context = context,
        page = page,
        daysTracked = daysTracked,
        totalUpdatesCount = totalUpdatesCount,
        updates24h = updates24h,
        updates7d = updates7d,
        updates30d = updates30d,
        estimatedRhythmText = estimatedRhythmText,
        avgChangeText = avgChangeText,
        statusDisplayText = statusDisplayText,
        uptimeText = uptimeText,
        latencyDisplayText = latencyDisplayText,
        payloadDisplayText = payloadDisplayText,
        cacheSupportText = cacheSupportText,
        errorDurationText = errorDurationText,
        ruleWarningText = ruleWarningText,
        trackingDurationText = trackingDurationText,
        latestChangeTime = latestChangeTime,
        avgLatencyText = avgLatencyText,
        nextCheckText = nextCheckText,
        onError = onError
    )
}

private fun shareAnalyticsReport(
    context: Context,
    page: WebPage,
    daysTracked: Int,
    totalUpdatesCount: Int,
    updates24h: Int,
    updates7d: Int,
    updates30d: Int,
    estimatedRhythmText: String,
    avgChangeText: String?,
    statusDisplayText: String,
    uptimeText: String?,
    latencyDisplayText: String,
    avgLatencyText: String?,
    payloadDisplayText: String,
    cacheSupportText: String,
    errorDurationText: String?,
    ruleWarningText: String?,
    trackingDurationText: String,
    latestChangeTime: Long?,
    nextCheckText: String,
    onError: () -> Unit
) {
    try {
        val cleanUrl = sanitizeUrl(page.url)
        val reportTitle = "[${context.getString(R.string.app_name)}] ${context.getString(R.string.share_analytics_title, page.name)}"
        val report = buildString {
            appendLine(reportTitle)
            appendLine(context.getString(R.string.share_link_line, cleanUrl))
            appendLine()
            appendLine("===============================")
            appendLine(context.getString(R.string.site_analytics_activity_title))
            appendLine("  • ${context.getString(R.string.site_analytics_total_short)}: $totalUpdatesCount")
            if (daysTracked < 30) {
                appendLine("  • ${context.getString(R.string.site_analytics_24h_short)}: $updates24h")
            }
            if (daysTracked >= 7) {
                appendLine("  • ${context.getString(R.string.site_analytics_7d_short)}: $updates7d")
            }
            if (daysTracked >= 30) {
                appendLine("  • ${context.getString(R.string.site_analytics_30d_short)}: $updates30d")
            }
            appendLine("  • ${context.getString(R.string.site_analytics_rhythm)}: $estimatedRhythmText")
            if (avgChangeText != null) {
                appendLine("  • ${context.getString(R.string.site_analytics_avg_change)}: $avgChangeText")
            }
            appendLine()
            appendLine(context.getString(R.string.site_analytics_health_title))
            appendLine("  • ${context.getString(R.string.site_analytics_status_label)}: $statusDisplayText")
            appendLine("  • ${context.getString(R.string.site_analytics_latency_label)}: $latencyDisplayText")
            appendLine("  • ${context.getString(R.string.site_analytics_size_label)}: $payloadDisplayText")
            appendLine("  • ${context.getString(R.string.site_analytics_cache_label)}: $cacheSupportText")
            if (uptimeText != null) {
                appendLine("  • ${context.getString(R.string.site_analytics_uptime_label)}: $uptimeText")
            }
            if (avgLatencyText != null) {
                appendLine("  • ${context.getString(R.string.site_analytics_avg_latency_label)}: $avgLatencyText")
            }
            if (errorDurationText != null) {
                appendLine("  • ${context.getString(R.string.site_analytics_error_duration)}: $errorDurationText")
            }
            if (ruleWarningText != null) {
                appendLine("  • ${context.getString(R.string.site_analytics_rule_health)}: $ruleWarningText")
            }
            appendLine()
            appendLine(context.getString(R.string.site_analytics_timeline_title))
            appendLine("  • ${context.getString(R.string.site_analytics_tracking_since)}: $trackingDurationText")
            val lastCheckStr = if (page.lastChecked > 0L) {
                formatAbsoluteTimestamp(page.lastChecked)
            } else {
                context.getString(R.string.status_not_checked_yet)
            }
            appendLine("  • ${context.getString(R.string.site_analytics_last_check)}: $lastCheckStr")
            val lastChangeStr = if (latestChangeTime != null && latestChangeTime > 0L) {
                formatAbsoluteTimestamp(latestChangeTime)
            } else {
                context.getString(R.string.site_analytics_never)
            }
            appendLine("  • ${context.getString(R.string.site_analytics_last_change)}: $lastChangeStr")
            appendLine("  • ${context.getString(R.string.site_analytics_next_check)}: $nextCheckText")
            appendLine()
            appendLine(context.getString(R.string.share_generated_by))
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, reportTitle)
            putExtra(Intent.EXTRA_TEXT, report)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_analytics, page.name)).apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(shareIntent)
    } catch (_: Exception) {
        onError()
    }
}

@Composable
fun SiteAnalyticsSheetContent(
    page: WebPage,
    snapshotsFlow: Flow<List<PageSnapshot>>,
    userPreferences: UserPreferences = UserPreferences(),
    isRefreshing: Boolean = false,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onOpenMenu: () -> Unit,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null,
    isEmbedded: Boolean = false
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentLocale = LocalLocale.current.platformLocale
    val relativeTimeTick = LocalRelativeTimeTick.current
    val nowMs = remember(relativeTimeTick) { System.currentTimeMillis() }
    val today = remember(relativeTimeTick) { LocalDate.now(ZoneId.systemDefault()) }
    val snapshots by snapshotsFlow.collectAsState(initial = emptyList())

    val effectiveStartTime = remember(page.createdAt, snapshots, page.lastChecked) {
        when {
            page.createdAt > 0L -> page.createdAt
            snapshots.isNotEmpty() -> snapshots.minOf { it.timestamp }
            page.lastChecked > 0L -> page.lastChecked
            else -> nowMs
        }
    }

    val daysTracked = remember(effectiveStartTime, nowMs) {
        ((nowMs - effectiveStartTime) / (24L * 60 * 60 * 1000L))
            .toInt()
            .coerceAtLeast(0)
    }

    val totalUpdatesCount = snapshots.size
    val updates24h = remember(snapshots, nowMs) {
        snapshots.count { it.timestamp >= (nowMs - 24L * 60 * 60 * 1000L) }
    }
    val updates7d = remember(snapshots, nowMs) {
        snapshots.count { it.timestamp >= (nowMs - 7L * 24 * 60 * 60 * 1000L) }
    }
    val updates30d = remember(snapshots, nowMs) {
        snapshots.count { it.timestamp >= (nowMs - 30L * 24 * 60 * 60 * 1000L) }
    }
    val avgChangeText = remember(snapshots) { computeAvgChangeText(snapshots) }
    val dailyActivityCounts = remember(snapshots, today) {
        computeDailyActivityCounts(snapshots, today)
    }
    val hasRecentActivity = remember(dailyActivityCounts) {
        dailyActivityCounts.any { it > 0 }
    }
    val activityStartLabel = remember(today, currentLocale) {
        today.minusDays((ACTIVITY_CHART_DAYS - 1).toLong())
            .format(DateTimeFormatter.ofPattern("d MMM", currentLocale))
    }

    val activeWindowDays = (daysTracked + 1).coerceIn(1, 30)
    val perDayRate = updates30d.toDouble() / activeWindowDays
    val perWeekRate = perDayRate * 7.0

    val estimatedRhythmText = when {
        snapshots.isEmpty() -> stringResource(R.string.site_analytics_never)
        daysTracked == 0 && totalUpdatesCount <= 1 -> stringResource(R.string.site_analytics_collecting)
        perDayRate >= 1.0 -> {
            val daily = perDayRate.roundToInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.plurals_analytics_rhythm_daily, daily, daily)
        }
        (daysTracked >= 6 || updates30d >= 2) && perWeekRate >= 1.0 -> {
            val weekly = perWeekRate.roundToInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.plurals_analytics_rhythm_weekly, weekly, weekly)
        }
        daysTracked >= 30 && updates30d > 0 -> {
            pluralStringResource(R.plurals.plurals_analytics_rhythm_monthly, updates30d, updates30d)
        }
        else -> stringResource(R.string.site_analytics_frequency_rare)
    }
    val startDateFormatted = remember(effectiveStartTime, currentLocale) {
        val dateFormatter = DateTimeFormatter.ofPattern("d MMM", currentLocale)
        Instant.ofEpochMilli(effectiveStartTime).atZone(ZoneId.systemDefault()).format(dateFormatter)
    }
    val trackingDurationText = if (daysTracked <= 0) {
        stringResource(R.string.site_analytics_today)
    } else {
        pluralStringResource(R.plurals.plurals_analytics_days_count, daysTracked, daysTracked, startDateFormatted)
    }

    val latestChangeTime = remember(snapshots) { snapshots.maxOfOrNull { it.timestamp } }

    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    val statusColor = if (hasNetworkError) MaterialTheme.colorScheme.error else MutateStatusColors.active()

    val statusDisplayText = when {
        page.lastChecked == 0L -> "—"
        page.lastStatusCode == -1 -> stringResource(R.string.status_offline)
        page.lastStatusCode == 304 -> stringResource(R.string.summary_unchanged_304)
        page.lastStatusCode in 200..299 -> stringResource(R.string.status_tile_ok, page.lastStatusCode)
        else -> stringResource(R.string.status_tile_error, page.lastStatusCode)
    }

    val errorDurationText = remember(hasNetworkError, page.errorSince, nowMs, context) {
        if (hasNetworkError && page.errorSince > 0L) {
            formatErrorDurationText(context, page.errorSince, nowMs)
        } else {
            null
        }
    }

    val ruleWarningText = remember(hasNetworkError, ruleHealth, context) {
        if (!hasNetworkError && ruleHealth?.isActive == true) {
            formatRuleWarningValue(context, ruleHealth)
        } else {
            null
        }
    }

    val isCachingSupported = page.lastEtag.isNotBlank() || page.lastModifiedHeader.isNotBlank() ||
            page.lastStatusCode == 304 || page.notModifiedCount > 0L
    val payloadDisplayText = if (page.lastContentLengthBytes > 0) formatDataSize(page.lastContentLengthBytes) else "—"
    val baseCacheText = if (isCachingSupported) {
        stringResource(R.string.site_analytics_cache_supported)
    } else {
        stringResource(R.string.site_analytics_cache_not_supported)
    }
    val cacheSupportText = if (page.notModifiedCount > 0L && page.successChecks > 0L) {
        "$baseCacheText • ${page.notModifiedCount}/${page.successChecks}"
    } else {
        baseCacheText
    }

    val secondsUnit = stringResource(R.string.seconds_short)
    val msUnit = stringResource(R.string.ms_unit)
    val latencyDisplayText = remember(page.lastResponseTimeMs, secondsUnit, msUnit, currentLocale) {
        formatLatencyValue(page.lastResponseTimeMs, secondsUnit, msUnit, currentLocale)
    }
    val avgLatencyText = remember(page.totalResponseTimeMs, page.successChecks, secondsUnit, msUnit, currentLocale) {
        if (page.successChecks > 0L && page.totalResponseTimeMs > 0L) {
            formatLatencyValue(page.totalResponseTimeMs / page.successChecks, secondsUnit, msUnit, currentLocale)
        } else {
            null
        }
    }
    val uptimeData = remember(page.totalChecks, page.successChecks) {
        formatUptimeData(page)
    }

    val runtimeStatus = rememberRuntimeCheckStatus(context, relativeTimeTick)
    val nextCheckDisplay = remember(
        page,
        userPreferences,
        runtimeStatus,
        latestChangeTime,
        nowMs,
        currentLocale,
        resources,
        context
    ) {
        resolveNextCheckDisplay(
            context = context,
            page = page,
            userPreferences = userPreferences,
            runtimeStatus = runtimeStatus,
            latestChangeTime = latestChangeTime,
            nowMs = nowMs,
            locale = currentLocale
        )
    }
    val nextCheckColor = when (nextCheckDisplay.tone) {
        NextCheckTone.NORMAL -> MaterialTheme.colorScheme.onSurface
        NextCheckTone.SLEEP -> MutateStatusColors.sleep()
        NextCheckTone.WARNING -> MutateStatusColors.warning()
        NextCheckTone.ERROR -> MaterialTheme.colorScheme.error
    }

    val analyticsSubtitle = if (isRefreshing) {
        stringResource(R.string.inspector_refreshing)
    } else {
        stringResource(R.string.site_analytics)
    }
    val analyticsSubtitleColor = if (isRefreshing) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val sheetBgColor = surfaceBackgroundColor ?: MutateSheetDefaults.containerColor()
    val navBarPadding = rememberStableNavBarBottomPadding()
    val effectiveBottomPadding = bottomPadding ?: navBarPadding

    val scrollState = rememberScrollState()
    val showBottomFade by remember(scrollState) {
        derivedStateOf { scrollState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 48.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "analyticsBottomFadeLength"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
    ) {
        val isCompactHeight = maxHeight < 520.dp

        val topControlsBlock: @Composable () -> Unit = {
            SiteDetailTopControls(
                page = page,
                subtitleText = analyticsSubtitle,
                subtitleColor = analyticsSubtitleColor,
                isRefreshing = isRefreshing,
                onOpenMenu = onOpenMenu,
                compactHeader = isCompactHeight
            )
        }

        Column(
            modifier = if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        ) {
            if (!isCompactHeight) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 12.dp)
                ) {
                    topControlsBlock()
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = isEmbedded)
                    .fillMaxWidth()
                    .padding(bottom = effectiveBottomPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
                        .bottomFadingEdge(
                            bottomFadeLength = bottomFadeLength,
                            backgroundColor = sheetBgColor
                        )
                        .verticalScroll(scrollState)
                        .padding(horizontal = MutateDimens.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(MutateDimens.sectionSpacing)
                ) {
                    if (isCompactHeight) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                            topControlsBlock()
                        }
                    }

                    MutateCardSection(
                        title = stringResource(R.string.site_analytics_activity_title),
                        icon = Icons.Outlined.Timeline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsKpiTile(
                                value = "$totalUpdatesCount",
                                label = stringResource(R.string.site_analytics_total_short),
                                modifier = Modifier.weight(1f)
                            )
                            if (daysTracked < 30) {
                                AnalyticsKpiTile(
                                    value = "$updates24h",
                                    label = stringResource(R.string.site_analytics_24h_short),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (daysTracked >= 7) {
                                AnalyticsKpiTile(
                                    value = "$updates7d",
                                    label = stringResource(R.string.site_analytics_7d_short),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (daysTracked >= 30) {
                                AnalyticsKpiTile(
                                    value = "$updates30d",
                                    label = stringResource(R.string.site_analytics_30d_short),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (hasRecentActivity) {
                            Spacer(modifier = Modifier.height(14.dp))
                            ActivityBarChart(
                                dailyCounts = dailyActivityCounts,
                                startLabel = activityStartLabel,
                                centerLabel = stringResource(R.string.site_analytics_activity_14d),
                                endLabel = stringResource(R.string.today)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        AnalyticsDataRow(
                            title = stringResource(R.string.site_analytics_rhythm),
                            value = estimatedRhythmText
                        )

                        if (avgChangeText != null) {
                            AnalyticsDataRow(
                                title = stringResource(R.string.site_analytics_avg_change),
                                value = avgChangeText
                            )
                        }
                    }

                    MutateCardSection(
                        title = stringResource(R.string.site_analytics_health_title),
                        icon = Icons.Outlined.Speed
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsKpiTile(
                                value = statusDisplayText,
                                label = stringResource(R.string.site_analytics_status_label),
                                valueColor = statusColor,
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsKpiTile(
                                value = latencyDisplayText,
                                label = stringResource(R.string.site_analytics_latency_label),
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsKpiTile(
                                value = payloadDisplayText,
                                label = stringResource(R.string.site_analytics_size_label),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        AnalyticsDataRow(
                            title = stringResource(R.string.site_analytics_cache_label),
                            value = cacheSupportText,
                            valueColor = if (isCachingSupported) MutateStatusColors.active() else MaterialTheme.colorScheme.onSurfaceVariant,
                            leadingValueIcon = if (isCachingSupported) Icons.Default.Bolt else null,
                            leadingValueIconTint = MutateStatusColors.active()
                        )

                        if (uptimeData != null) {
                            val [uptimeText, uptimePercent] = uptimeData
                            val uptimeColor = when {
                                uptimePercent >= 95.0 -> MutateStatusColors.active()
                                uptimePercent >= 80.0 -> MutateStatusColors.warning()
                                else -> MaterialTheme.colorScheme.error
                            }
                            AnalyticsDataRow(
                                title = stringResource(R.string.site_analytics_uptime_label),
                                value = uptimeText,
                                valueColor = uptimeColor
                            )
                        }

                        if (avgLatencyText != null) {
                            AnalyticsDataRow(
                                title = stringResource(R.string.site_analytics_avg_latency_label),
                                value = avgLatencyText
                            )
                        }

                        if (errorDurationText != null) {
                            AnalyticsDataRow(
                                title = stringResource(R.string.site_analytics_error_duration),
                                value = errorDurationText,
                                valueColor = MaterialTheme.colorScheme.error
                            )
                        }

                        if (ruleWarningText != null) {
                            AnalyticsDataRow(
                                title = stringResource(R.string.site_analytics_rule_health),
                                value = ruleWarningText,
                                valueColor = MutateStatusColors.warning()
                            )
                        }
                    }

                    MutateCardSection(
                        title = stringResource(R.string.site_analytics_timeline_title),
                        icon = Icons.Outlined.Schedule
                    ) {
                        AnalyticsDataRow(
                            title = stringResource(R.string.site_analytics_tracking_since),
                            value = trackingDurationText
                        )
                        AnalyticsDataRow(
                            title = stringResource(R.string.site_analytics_last_check),
                            value = if (page.lastChecked > 0L) formatReadableTimestamp(page.lastChecked, context) else stringResource(R.string.status_not_checked_yet)
                        )
                        AnalyticsDataRow(
                            title = stringResource(R.string.site_analytics_last_change),
                            value = if (latestChangeTime != null && latestChangeTime > 0L) formatReadableTimestamp(latestChangeTime, context) else stringResource(R.string.site_analytics_never)
                        )
                        AnalyticsDataRow(
                            title = stringResource(R.string.site_analytics_next_check),
                            value = nextCheckDisplay.text,
                            valueColor = nextCheckColor
                        )
                    }

                    Spacer(modifier = Modifier.height(MutateSheetDefaults.bottomPadding))
                }
            }
        }
    }
}

@Composable
private fun ActivityBarChart(
    dailyCounts: List<Int>,
    startLabel: String,
    centerLabel: String,
    endLabel: String,
    modifier: Modifier = Modifier
) {
    if (dailyCounts.isEmpty()) return
    val maxCount = dailyCounts.maxOrNull()?.coerceAtLeast(1) ?: 1
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = primaryColor.copy(alpha = 0.65f)
    val emptyColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            val barCount = dailyCounts.size
            val gapPx = 5.dp.toPx()
            val totalGapPx = gapPx * (barCount - 1)
            val barWidthPx = ((size.width - totalGapPx) / barCount).coerceAtLeast(3.dp.toPx())
            val corner = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)

            for (i in 0 until barCount) {
                val count = dailyCounts[i]
                val x = i * (barWidthPx + gapPx)
                if (count <= 0) {
                    val dotHeight = barWidthPx.coerceAtMost(size.height * 0.25f)
                    drawRoundRect(
                        color = emptyColor,
                        topLeft = Offset(x, size.height - dotHeight),
                        size = Size(barWidthPx, dotHeight),
                        cornerRadius = corner
                    )
                } else {
                    val fraction = count.toFloat() / maxCount.toFloat()
                    val minBarHeight = barWidthPx.coerceAtLeast(8.dp.toPx())
                    val barHeight = (size.height * fraction).coerceIn(minBarHeight, size.height)
                    val isPeakOrToday = (i == barCount - 1) || (count == maxCount)
                    drawRoundRect(
                        color = if (isPeakOrToday) primaryColor else secondaryColor,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidthPx, barHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = startLabel,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 1
            )
            Text(
                text = centerLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = endLabel,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AnalyticsKpiTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = MutateShapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.height(72.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (value.length > 7) 15.sp else 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnalyticsDataRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    leadingValueIcon: ImageVector? = null,
    leadingValueIconTint: Color? = null
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val baseTextStyle = LocalTextStyle.current
        val titleStyle = remember(baseTextStyle) {
            baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Normal)
        }
        val inlineValueStyle = remember(baseTextStyle) {
            baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }

        val isStacked = remember(
            title, value, leadingValueIcon, maxWidth, density, textMeasurer, titleStyle, inlineValueStyle
        ) {
            val availablePx = with(density) { maxWidth.toPx() }
            val gapPx = with(density) { 16.dp.toPx() }
            val iconPx = if (leadingValueIcon != null) with(density) { 18.dp.toPx() } else 0f
            val titleWidth = textMeasurer.measure(
                text = title,
                style = titleStyle,
                maxLines = 1
            ).size.width.toFloat()
            val maxValueLineWidth = value.lines().maxOfOrNull { line ->
                textMeasurer.measure(
                    text = line,
                    style = inlineValueStyle,
                    maxLines = 1
                ).size.width.toFloat()
            } ?: 0f
            (titleWidth + gapPx + iconPx + maxValueLineWidth) > availablePx
        }

        if (isStacked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leadingValueIcon != null) {
                        Icon(
                            imageVector = leadingValueIcon,
                            contentDescription = null,
                            tint = leadingValueIconTint ?: valueColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = value,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = valueColor,
                        textAlign = TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    if (leadingValueIcon != null) {
                        Icon(
                            imageVector = leadingValueIcon,
                            contentDescription = null,
                            tint = leadingValueIconTint ?: valueColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = value,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = valueColor,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}