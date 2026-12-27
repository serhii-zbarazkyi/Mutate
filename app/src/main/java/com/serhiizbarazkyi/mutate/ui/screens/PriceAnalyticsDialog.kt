package com.serhiizbarazkyi.mutate.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.ui.components.SiteDetailTopControls
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateEmptyStatePlaceholder
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.CsvExporter
import com.serhiizbarazkyi.mutate.util.formatAbsoluteTimestamp
import com.serhiizbarazkyi.mutate.util.formatReadableTimestamp
import com.serhiizbarazkyi.mutate.util.sanitizeUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale

data class PriceRecord(
    val timestamp: Long,
    val price: Double
)

private fun sharePriceReport(
    context: Context,
    page: WebPage,
    currentPrice: Double?,
    initialPrice: Double?,
    minPrice: Double?,
    maxPrice: Double?,
    percentChange: Double,
    records: List<PriceRecord>,
    currency: String = "",
    onError: () -> Unit
) {
    try {
        val cleanUrl = sanitizeUrl(page.url)
        val reportTitle = "[${context.getString(R.string.app_name)}] ${context.getString(R.string.price_report_title, page.name)}"
        val report = buildString {
            appendLine(reportTitle)
            appendLine(context.getString(R.string.share_link_line, cleanUrl))
            if (page.lastChecked > 0L) {
                appendLine(context.getString(R.string.report_date, formatAbsoluteTimestamp(page.lastChecked)))
            }
            appendLine()
            appendLine("===============================")
            if (currentPrice != null && currentPrice > 0.0) {
                val isPriceStatic = (minPrice == maxPrice) && (currentPrice == initialPrice)
                if (isPriceStatic) {
                    appendLine("${context.getString(R.string.price_current)}: ${WebPageContentFetcher.formatPrice(currentPrice, currency)} (${context.getString(R.string.price_stable)})")
                } else {
                    appendLine(context.getString(R.string.price_current_value, WebPageContentFetcher.formatPrice(currentPrice, currency)))
                    if (percentChange != 0.0) {
                        val label = if (percentChange < 0) {
                            context.getString(R.string.price_discount)
                        } else {
                            context.getString(R.string.price_increase)
                        }
                        appendLine("$label: ${String.format(Locale.getDefault(), "%.1f", percentChange)}%")
                    }
                    appendLine("${context.getString(R.string.price_metric_min)}: ${WebPageContentFetcher.formatPrice(minPrice, currency)}")
                    appendLine("${context.getString(R.string.price_metric_max)}: ${WebPageContentFetcher.formatPrice(maxPrice, currency)}")
                    appendLine("${context.getString(R.string.price_metric_initial)}: ${WebPageContentFetcher.formatPrice(initialPrice, currency)}")
                }
                appendLine()
                appendLine(context.getString(R.string.price_timeline))
                records.reversed().take(25).forEach { r ->
                    appendLine("  • ${formatAbsoluteTimestamp(r.timestamp)} — ${WebPageContentFetcher.formatPrice(r.price, currency)}")
                }
            } else {
                appendLine(context.getString(R.string.price_not_recorded))
            }
            appendLine()
            appendLine(context.getString(R.string.share_generated_by))
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, reportTitle)
            putExtra(Intent.EXTRA_TEXT, report)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.price_share, page.name)).apply {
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
fun PriceSparklineChart(
    records: List<PriceRecord>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (records.size < 2) return

    val prices = records.map { it.price }
    val min = prices.minOrNull() ?: 0.0
    val max = prices.maxOrNull() ?: 1.0
    val rawRange = max - min
    val hasVariance = rawRange > 1e-6

    val surfaceColor = MaterialTheme.colorScheme.surface

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val verticalPadding = 12.dp.toPx()
        val availableHeight = height - verticalPadding * 2

        val points = records.mapIndexed { index, record ->
            val x = (index.toFloat() / (records.size - 1)) * width
            val normalizedY = if (hasVariance) {
                ((record.price - min) / rawRange).toFloat().coerceIn(0f, 1f)
            } else {
                0.5f
            }
            val y = height - verticalPadding - (normalizedY * availableHeight)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, height)
            lineTo(points.first().x, height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent),
                startY = 0f,
                endY = height
            )
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { point ->
            drawCircle(
                color = surfaceColor,
                radius = 4.dp.toPx(),
                center = point
            )
            drawCircle(
                color = lineColor,
                radius = 2.5.dp.toPx(),
                center = point
            )
        }
    }
}

@Composable
fun PriceAnalyticsSheetContent(
    page: WebPage,
    content: WebPageContent?,
    snapshotsFlow: Flow<List<PageSnapshot>>,
    isRefreshing: Boolean = false,
    onRefresh: (WebPage) -> Unit = {},
    onOpenDiff: (() -> Unit)? = null,
    onOpenAnalytics: (() -> Unit)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onToggleActive: ((WebPage) -> Unit)? = null,
    onTogglePin: ((WebPage) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: ((WebPage) -> Unit)? = null,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null
) {
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenShareMsg = stringResource(R.string.share_could_not_open)
    val snapshots by snapshotsFlow.collectAsState(initial = emptyList())

    val priceAnalyticsData by produceState(
        initialValue = emptyList<PriceRecord>() to "",
        key1 = page,
        key2 = content,
        key3 = snapshots
    ) {
        value = withContext(Dispatchers.Default) {
            val list = mutableListOf<PriceRecord>()
            val sortedSnapshots = snapshots.sortedBy { it.timestamp }

            // Prepend the baseline price from the earliest snapshot's removed text so the first price change already has a two-point delta and chart.
            val firstSnap = sortedSnapshots.firstOrNull()
            if (firstSnap != null) {
                val firstAddedPrice = WebPageContentFetcher.extractPrice(firstSnap.addedText)
                val firstRemovedPrice = WebPageContentFetcher.extractPrice(firstSnap.removedText)
                if (firstAddedPrice != null && firstRemovedPrice != null &&
                    firstRemovedPrice > 0.0 && firstRemovedPrice != firstAddedPrice
                ) {
                    val initialTs = if (page.createdAt in 1L until firstSnap.timestamp) {
                        page.createdAt
                    } else {
                        (firstSnap.timestamp - 1000L).coerceAtLeast(1L)
                    }
                    list.add(PriceRecord(initialTs, firstRemovedPrice))
                }
            }

            sortedSnapshots.forEach { snap ->
                val p = WebPageContentFetcher.extractPrice(snap.addedText)
                    ?: WebPageContentFetcher.extractPrice(snap.removedText)
                if (p != null && p > 0.0) {
                    list.add(PriceRecord(snap.timestamp, p))
                }
            }

            val currentP = WebPageContentFetcher.extractPrice(content?.lastContent.orEmpty())
            if (currentP != null && currentP > 0.0 && list.lastOrNull()?.price != currentP) {
                list.add(PriceRecord(if (page.lastChecked > 0L) page.lastChecked else System.currentTimeMillis(), currentP))
            }

            val distinctRecords = list.distinctBy { it.price to it.timestamp }
            val lastText = content?.lastContent?.takeIf { it.isNotBlank() }
            val snapshotText = snapshots.firstOrNull { it.addedText.isNotBlank() }?.addedText
            val detectedCurrency = WebPageContentFetcher.extractCurrencySymbol(lastText ?: snapshotText.orEmpty())
            distinctRecords to detectedCurrency
        }
    }
    val [priceRecords, currency] = priceAnalyticsData

    val currentPrice = priceRecords.lastOrNull()?.price ?: WebPageContentFetcher.extractPrice(content?.lastContent.orEmpty())
    val initialPrice = priceRecords.firstOrNull()?.price ?: currentPrice
    val minPrice = priceRecords.minOfOrNull { it.price } ?: currentPrice
    val maxPrice = priceRecords.maxOfOrNull { it.price } ?: currentPrice
    val latestSnapshotTimestamp = remember(snapshots) { snapshots.maxOfOrNull { it.timestamp } }

    val percentChange = if (currentPrice != null && initialPrice != null && initialPrice > 0.0) {
        ((currentPrice - initialPrice) / initialPrice) * 100.0
    } else 0.0

    val isDiscount = percentChange < 0

    val activeColor = MutateStatusColors.active()
    val trendColor = when {
        percentChange < 0 -> activeColor
        percentChange > 0 -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    val priceRecordsCount = priceRecords.size
    val priceSubtitle = when {
        isRefreshing -> stringResource(R.string.inspector_refreshing)
        priceRecordsCount > 0 -> "${stringResource(R.string.site_price_analytics)} • ${pluralStringResource(R.plurals.plurals_records_count, priceRecordsCount, priceRecordsCount)}"
        else -> stringResource(R.string.site_price_analytics)
    }
    val priceSubtitleColor = if (isRefreshing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    val csvPriceTitle = stringResource(R.string.share_csv_price_title, page.name)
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
                latestSnapshotTimestamp = latestSnapshotTimestamp,
                subtitleText = priceSubtitle,
                subtitleColor = priceSubtitleColor,
                isRefreshing = isRefreshing,
                isPriceTracking = true,
                onRefresh = onRefresh,
                shareLabel = stringResource(R.string.action_share_price),
                onShare = {
                    sharePriceReport(
                        context = context,
                        page = page,
                        currentPrice = currentPrice,
                        initialPrice = initialPrice,
                        minPrice = minPrice,
                        maxPrice = maxPrice,
                        percentChange = percentChange,
                        records = priceRecords,
                        currency = currency,
                        onError = { snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR) }
                    )
                },
                onExportCsv = {
                    CsvExporter.shareCsvStream(
                        context = context,
                        title = csvPriceTitle,
                        writerAction = { writer -> CsvExporter.writePriceHistoryCsv(page, priceRecords, writer) },
                        onError = { snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR) }
                    )
                },
                exportCsvEnabled = priceRecords.isNotEmpty(),
                onTogglePin = onTogglePin,
                onToggleActive = onToggleActive,
                onOpenInspector = onOpenDiff,
                onOpenAnalytics = onOpenAnalytics,
                onOpenHistory = onOpenHistory,
                onEdit = onEdit,
                onDelete = onDelete,
                compactHeader = isCompactHeight,
                maxInfoPanelHeight = maxInfoPanelHeight
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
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
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = effectiveBottomPadding)
                    .bottomFadingEdge(
                        bottomFadeLength = 64.dp,
                        backgroundColor = sheetBgColor
                    )
            ) {
                if (currentPrice != null && currentPrice > 0.0) {
                    val isPriceStatic = (minPrice == maxPrice) && (currentPrice == initialPrice)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isCompactHeight) {
                            item(key = "compact_top_controls") {
                                Box(modifier = Modifier.padding(top = 2.dp)) {
                                    topControlsBlock()
                                }
                            }
                        }
                        item {
                            Surface(
                                shape = MutateShapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = if (isPriceStatic) {
                                                    "${stringResource(R.string.price_current)} • ${stringResource(R.string.price_stable)}"
                                                } else {
                                                    stringResource(R.string.price_current)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = WebPageContentFetcher.formatPrice(currentPrice, currency),
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        if (!isPriceStatic && percentChange != 0.0) {
                                            Surface(
                                                shape = MutateShapes.pill,
                                                color = trendColor.copy(alpha = 0.14f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (isDiscount) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                                                        contentDescription = null,
                                                        tint = trendColor,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "${if (isDiscount) "" else "+"}${String.format(currentLocale, "%.1f", percentChange)}%",
                                                        color = trendColor,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (priceRecords.size >= 2) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        PriceSparklineChart(
                                            records = priceRecords,
                                            lineColor = trendColor,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(84.dp)
                                        )
                                    }

                                    if (!isPriceStatic) {
                                        Spacer(modifier = Modifier.height(16.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.Start
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.price_metric_min),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = WebPageContentFetcher.formatPrice(minPrice, currency),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.price_metric_max),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = WebPageContentFetcher.formatPrice(maxPrice, currency),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.End
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.price_metric_initial),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = WebPageContentFetcher.formatPrice(initialPrice, currency),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = stringResource(R.string.price_timeline),
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }

                        items(priceRecords.reversed()) { record ->
                            Surface(
                                shape = MutateShapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatReadableTimestamp(record.timestamp, context),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .padding(end = 12.dp)
                                    )
                                    Text(
                                        text = WebPageContentFetcher.formatPrice(record.price, currency),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(36.dp))
                        }
                    }
                } else {
                    val emptyTitle = stringResource(R.string.price_empty_title)
                    val emptySubtitle = stringResource(R.string.price_empty_desc)
                    if (isCompactHeight) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                        ) {
                            Spacer(modifier = Modifier.height(2.dp))
                            topControlsBlock()
                            MutateEmptyStatePlaceholder(
                                icon = Icons.AutoMirrored.Filled.TrendingDown,
                                title = emptyTitle,
                                subtitle = emptySubtitle,
                                topPadding = 28.dp
                            )
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    } else {
                        MutateEmptyStatePlaceholder(
                            icon = Icons.AutoMirrored.Filled.TrendingDown,
                            title = emptyTitle,
                            subtitle = emptySubtitle
                        )
                    }
                }
            }
        }
    }
}
