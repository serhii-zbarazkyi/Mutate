package com.serhiizbarazkyi.mutate.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.serhiizbarazkyi.mutate.PageMonitorWorker
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.ui.components.SiteDetailTopControls
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateCardSection
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.formatDataSize
import com.serhiizbarazkyi.mutate.util.formatReadableTimestamp
import com.serhiizbarazkyi.mutate.util.formatScheduleDays
import com.serhiizbarazkyi.mutate.util.sanitizeUrl
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private fun shareAnalyticsReport(
    context: Context,
    page: WebPage,
    daysTracked: Int,
    totalUpdatesCount: Int,
    updates24h: Int,
    updates7d: Int,
    updates30d: Int,
    estimatedRhythmText: String,
    statusDisplayText: String,
    latencyDisplayText: String,
    payloadDisplayText: String,
    cacheSupportText: String,
    trackingDurationText: String,
    latestChangeTime: Long?,
    baseIntervalText: String,
    smartIntervalText: String,
    customScheduleText: String?,
    onError: () -> Unit
) {
    try {
        val cleanUrl = sanitizeUrl(page.url)
        val report = buildString {
            appendLine(context.getString(R.string.share_analytics_title, page.name))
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
            appendLine()
            appendLine(context.getString(R.string.site_analytics_health_title))
            appendLine("  • ${context.getString(R.string.site_analytics_status_label)}: $statusDisplayText")
            appendLine("  • ${context.getString(R.string.site_analytics_latency_label)}: $latencyDisplayText")
            appendLine("  • ${context.getString(R.string.site_analytics_size_label)}: $payloadDisplayText")
            appendLine("  • ${context.getString(R.string.site_analytics_cache_label)}: $cacheSupportText")
            appendLine()
            appendLine(context.getString(R.string.site_analytics_timeline_title))
            appendLine("  • ${context.getString(R.string.site_analytics_tracking_since)}: $trackingDurationText")
            val lastCheckStr = if (page.lastChecked > 0L) {
                formatReadableTimestamp(page.lastChecked, context)
            } else {
                context.getString(R.string.status_not_checked_yet)
            }
            appendLine("  • ${context.getString(R.string.site_analytics_last_check)}: $lastCheckStr")
            val lastChangeStr = if (latestChangeTime != null && latestChangeTime > 0L) {
                formatReadableTimestamp(latestChangeTime, context)
            } else {
                context.getString(R.string.site_analytics_never)
            }
            appendLine("  • ${context.getString(R.string.site_analytics_last_change)}: $lastChangeStr")
            appendLine("  • ${context.getString(R.string.site_analytics_check_interval)}: $baseIntervalText")
            appendLine("  • ${context.getString(R.string.label_adaptive_short)}: $smartIntervalText")
            if (customScheduleText != null) {
                appendLine("  • ${context.getString(R.string.label_custom_schedule_short)}: $customScheduleText")
            }
            appendLine()
            appendLine(context.getString(R.string.share_generated_by))
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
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
    content: WebPageContent? = null,
    snapshotsFlow: Flow<List<PageSnapshot>>,
    isRefreshing: Boolean = false,
    onRefresh: (WebPage) -> Unit = {},
    onOpenDiff: (() -> Unit)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onShowPriceAnalytics: (() -> Unit)? = null,
    onToggleActive: ((WebPage) -> Unit)? = null,
    onTogglePin: ((WebPage) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: ((WebPage) -> Unit)? = null,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenShareMsg = stringResource(R.string.share_could_not_open)
    val snapshots by snapshotsFlow.collectAsState(initial = emptyList())

    val effectiveStartTime = remember(page.createdAt, snapshots, page.lastChecked) {
        when {
            page.createdAt > 0L -> page.createdAt
            snapshots.isNotEmpty() -> snapshots.minOf { it.timestamp }
            page.lastChecked > 0L -> page.lastChecked
            else -> System.currentTimeMillis()
        }
    }

    val daysTracked = remember(effectiveStartTime, page.lastChecked) {
        ((System.currentTimeMillis() - effectiveStartTime) / (24L * 60 * 60 * 1000L))
            .toInt()
            .coerceAtLeast(0)
    }

    val totalUpdatesCount = snapshots.size
    val updates24h = remember(snapshots, page.lastChecked) {
        val currentMs = System.currentTimeMillis()
        snapshots.count { it.timestamp >= (currentMs - 24L * 60 * 60 * 1000L) }
    }
    val updates7d = remember(snapshots, page.lastChecked) {
        val currentMs = System.currentTimeMillis()
        snapshots.count { it.timestamp >= (currentMs - 7L * 24 * 60 * 60 * 1000L) }
    }
    val updates30d = remember(snapshots, page.lastChecked) {
        val currentMs = System.currentTimeMillis()
        snapshots.count { it.timestamp >= (currentMs - 30L * 24 * 60 * 60 * 1000L) }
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
    val startDateFormatted = remember(effectiveStartTime) {
        val dateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        Instant.ofEpochMilli(effectiveStartTime).atZone(ZoneId.systemDefault()).format(dateFormatter)
    }
    val trackingDurationText = if (daysTracked <= 0) {
        stringResource(R.string.site_analytics_today)
    } else {
        pluralStringResource(R.plurals.plurals_analytics_days_count, daysTracked, daysTracked, startDateFormatted)
    }

    val latestChangeTime = snapshots.maxOfOrNull { it.timestamp }

    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    val statusColor = if (hasNetworkError) MaterialTheme.colorScheme.error else MutateStatusColors.active()

    val statusDisplayText = when {
        page.lastChecked == 0L -> "—"
        page.lastStatusCode == -1 -> stringResource(R.string.status_offline)
        page.lastStatusCode == 304 -> stringResource(R.string.summary_unchanged_304)
        page.lastStatusCode in 200..299 -> stringResource(R.string.status_tile_ok, page.lastStatusCode)
        else -> stringResource(R.string.status_tile_error, page.lastStatusCode)
    }

    val isCachingSupported = page.lastEtag.isNotBlank() || page.lastModifiedHeader.isNotBlank() || page.lastStatusCode == 304
    val payloadDisplayText = if (page.lastContentLengthBytes > 0) formatDataSize(page.lastContentLengthBytes) else "—"
    val cacheSupportText = if (isCachingSupported) {
        stringResource(R.string.site_analytics_cache_supported)
    } else {
        stringResource(R.string.site_analytics_cache_not_supported)
    }

    val hoursUnit = stringResource(R.string.hours_short)
    val minutesUnit = stringResource(R.string.minutes_short)
    val safeBaseIntervalMin = page.checkIntervalMin.coerceAtLeast(15L)
    val effectiveIntervalMin = remember(page, latestChangeTime) {
        PageMonitorWorker.computeEffectiveIntervalMinutes(page, latestChangeTime)
    }
    val multiplier = remember(effectiveIntervalMin, safeBaseIntervalMin) {
        (effectiveIntervalMin / safeBaseIntervalMin).toInt().coerceAtLeast(1)
    }

    fun formatDuration(minutes: Long): String {
        val h = minutes / 60L
        val m = minutes % 60L
        return when {
            h > 0L && m > 0L -> "$h $hoursUnit $m $minutesUnit"
            h > 0L -> "$h $hoursUnit"
            else -> "$m $minutesUnit"
        }
    }

    val baseIntervalText = remember(safeBaseIntervalMin, hoursUnit, minutesUnit) {
        formatDuration(safeBaseIntervalMin)
    }
    val smartDisabledText = stringResource(R.string.inspector_smart_disabled)
    val formattedEffectiveInterval = formatDuration(effectiveIntervalMin)
    val smartMultipliedText = stringResource(
        R.string.inspector_smart_multiplied,
        formattedEffectiveInterval,
        multiplier
    )
    val smartIntervalText = remember(
        page.isAdaptivePolling, multiplier, smartDisabledText, smartMultipliedText, formattedEffectiveInterval
    ) {
        when {
            !page.isAdaptivePolling -> smartDisabledText
            multiplier > 1 -> smartMultipliedText
            else -> formattedEffectiveInterval
        }
    }
    val customScheduleText = remember(
        page.isCustomSchedule, page.scheduleDays, page.scheduleStartHour, page.scheduleEndHour, resources
    ) {
        if (!page.isCustomSchedule) {
            null
        } else {
            val daysStr = formatScheduleDays(page.scheduleDays, resources)
            val startStr = String.format(Locale.getDefault(), "%02d:00", page.scheduleStartHour)
            val endStr = String.format(Locale.getDefault(), "%02d:00", page.scheduleEndHour)
            "$daysStr, $startStr–$endStr"
        }
    }

    val secondsUnit = stringResource(R.string.seconds_short)
    val msUnit = stringResource(R.string.ms_unit)
    val latencyDisplayText = remember(page.lastResponseTimeMs, secondsUnit, msUnit) {
        when {
            page.lastResponseTimeMs <= 0L -> "—"
            page.lastResponseTimeMs < 1000L -> "${page.lastResponseTimeMs} $msUnit"
            else -> String.format(Locale.US, "%.1f %s", page.lastResponseTimeMs / 1000.0, secondsUnit)
        }
    }

    val isPriceTracking = page.triggerType in setOf(TriggerType.PRICE_DROP, TriggerType.PRICE_INCREASE, TriggerType.PRICE_ANY_CHANGE) ||
            page.getActiveTriggerTypes().any { it in setOf(TriggerType.PRICE_DROP, TriggerType.PRICE_INCREASE, TriggerType.PRICE_ANY_CHANGE) }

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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
    ) {
        val isCompactHeight = maxHeight < 520.dp
        val maxInfoPanelHeight = (maxHeight * 0.40f).coerceIn(140.dp, 280.dp)

        val topControlsBlock: @Composable () -> Unit = {
            SiteDetailTopControls(
                page = page,
                content = content,
                latestSnapshotTimestamp = latestChangeTime,
                subtitleText = analyticsSubtitle,
                subtitleColor = analyticsSubtitleColor,
                isRefreshing = isRefreshing,
                isPriceTracking = isPriceTracking,
                onRefresh = onRefresh,
                shareLabel = stringResource(R.string.action_share_statistics),
                onShare = {
                    shareAnalyticsReport(
                        context = context,
                        page = page,
                        daysTracked = daysTracked,
                        totalUpdatesCount = totalUpdatesCount,
                        updates24h = updates24h,
                        updates7d = updates7d,
                        updates30d = updates30d,
                        estimatedRhythmText = estimatedRhythmText,
                        statusDisplayText = statusDisplayText,
                        latencyDisplayText = latencyDisplayText,
                        payloadDisplayText = payloadDisplayText,
                        cacheSupportText = cacheSupportText,
                        trackingDurationText = trackingDurationText,
                        latestChangeTime = latestChangeTime,
                        baseIntervalText = baseIntervalText,
                        smartIntervalText = smartIntervalText,
                        customScheduleText = customScheduleText,
                        onError = { snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR) }
                    )
                },
                onTogglePin = onTogglePin,
                onToggleActive = onToggleActive,
                onOpenInspector = onOpenDiff,
                onOpenHistory = onOpenHistory,
                onShowPriceAnalytics = onShowPriceAnalytics,
                onEdit = onEdit,
                onDelete = onDelete,
                compactHeader = isCompactHeight,
                maxInfoPanelHeight = maxInfoPanelHeight
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            if (!isCompactHeight) {
                // Unified Header & Top Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 12.dp)
                ) {
                    topControlsBlock()
                }
            }

            // Scrollable Dashboard Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = effectiveBottomPadding)
                    .bottomFadingEdge(
                        bottomFadeLength = 64.dp,
                        backgroundColor = sheetBgColor
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isCompactHeight) {
                        Spacer(modifier = Modifier.height(2.dp))
                        topControlsBlock()
                    }
                    // 1. Activity & Rhythm Card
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

                    Spacer(modifier = Modifier.height(10.dp))

                    AnalyticsDataRow(
                        title = stringResource(R.string.site_analytics_rhythm),
                        value = estimatedRhythmText
                    )
                }

                // 2. Connection Card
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
                }

                // 3. Timeline & Schedule Card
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
                        title = stringResource(R.string.site_analytics_check_interval),
                        value = baseIntervalText
                    )
                    AnalyticsDataRow(
                        title = stringResource(R.string.label_adaptive_short),
                        value = smartIntervalText
                    )
                    if (customScheduleText != null) {
                        AnalyticsDataRow(
                            title = stringResource(R.string.label_custom_schedule_short),
                            value = customScheduleText
                        )
                    }
                }

                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }
}

/**
 * Compact Stat Tile for KPI Metrics (Activity counts, latency, size).
 */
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

/**
 * Clean Single-Line Key-Value Row for supporting analytics data.
 */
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