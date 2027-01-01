package com.serhiizbarazkyi.mutate.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.components.SiteDetailTopControls
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateEmptyStatePlaceholder
import com.serhiizbarazkyi.mutate.ui.theme.MutateJumpNavigatorPill
import com.serhiizbarazkyi.mutate.ui.theme.MutateSegmentedControl
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.ui.theme.ProvideMutateTextToolbar
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.buildAddedOnlyAnnotatedString
import com.serhiizbarazkyi.mutate.ui.theme.buildRemovedOnlyAnnotatedString
import com.serhiizbarazkyi.mutate.ui.theme.mutateCardExpandTransition
import com.serhiizbarazkyi.mutate.ui.theme.mutateSegmentedCardShape
import com.serhiizbarazkyi.mutate.ui.theme.rememberInlineDiffStyles
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.StructuredDiff
import com.serhiizbarazkyi.mutate.util.WaybackArchiver
import com.serhiizbarazkyi.mutate.util.buildStructuredDiff
import com.serhiizbarazkyi.mutate.util.formatAbsoluteTimestamp
import com.serhiizbarazkyi.mutate.util.formatReadableTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_HISTORY_SHARE_CHARS = 80_000
private const val MAX_HISTORY_SHARE_LINE_CHARS = 300

private fun clipHistoryLine(line: String): String {
    val trimmed = line.trim()
    return if (trimmed.length > MAX_HISTORY_SHARE_LINE_CHARS) {
        trimmed.take(MAX_HISTORY_SHARE_LINE_CHARS).trimEnd() + "…"
    } else {
        trimmed
    }
}

internal fun shareHistoryReport(
    context: Context,
    page: WebPage,
    snapshots: List<PageSnapshot>,
    onError: () -> Unit
) {
    try {
        val cleanUrl = com.serhiizbarazkyi.mutate.util.sanitizeUrl(page.url)
        val latestSnapshotTime = snapshots.maxOfOrNull { it.timestamp }
        val reportTitle = "[${context.getString(R.string.app_name)}] ${context.getString(R.string.share_history_report_title, page.name)}"
        val rawReport = buildString {
            appendLine(reportTitle)
            appendLine(context.getString(R.string.share_link_line, cleanUrl))
            if (latestSnapshotTime != null && latestSnapshotTime > 0L) {
                appendLine(context.getString(R.string.share_last_changed, formatAbsoluteTimestamp(latestSnapshotTime)))
            } else if (page.lastChecked > 0L) {
                appendLine(context.getString(R.string.share_last_checked, formatAbsoluteTimestamp(page.lastChecked)))
            }
            appendLine(context.getString(R.string.share_records_count, snapshots.size))
            appendLine()
            appendLine("===============================")

            if (snapshots.isEmpty()) {
                appendLine(context.getString(R.string.history_empty))
            } else {
                val exportSnapshots = snapshots.sortedByDescending { it.timestamp }.take(25)
                var truncatedBySize = false
                for (snap in exportSnapshots) {
                    if (length >= MAX_HISTORY_SHARE_CHARS) {
                        truncatedBySize = true
                        break
                    }
                    appendLine()
                    appendLine("${formatAbsoluteTimestamp(snap.timestamp)} (+${snap.addedCount} / -${snap.removedCount})")
                    if (snap.addedText.isNotBlank()) {
                        appendLine("[+]")
                        snap.addedText.lines().filter { it.isNotBlank() }.take(10).forEach { line ->
                            appendLine("  • ${clipHistoryLine(line)}")
                        }
                    }
                    if (snap.removedText.isNotBlank()) {
                        appendLine("[-]")
                        snap.removedText.lines().filter { it.isNotBlank() }.take(10).forEach { line ->
                            appendLine("  • ${clipHistoryLine(line)}")
                        }
                    }
                }
                if (snapshots.size > 25 || truncatedBySize) {
                    appendLine()
                    appendLine(context.getString(R.string.share_history_truncated))
                }
            }
            appendLine()
            appendLine(context.getString(R.string.share_generated_by))
        }
        val report = if (rawReport.length > MAX_HISTORY_SHARE_CHARS) {
            rawReport.take(MAX_HISTORY_SHARE_CHARS).trimEnd() + "\n…"
        } else {
            rawReport
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_SUBJECT, reportTitle)
            putExtra(Intent.EXTRA_TEXT, report)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_history, page.name)).apply {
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
fun PageHistorySheetContent(
    page: WebPage,
    snapshotsFlow: Flow<List<PageSnapshot>>,
    isRefreshing: Boolean = false,
    onOpenMenu: () -> Unit,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null,
    isEmbedded: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snapshots by snapshotsFlow.collectAsState(initial = emptyList())

    var selectedHistoryFilter by rememberSaveable { mutableIntStateOf(0) }
    var expandedSnapshotId by rememberSaveable { mutableStateOf<Long?>(null) }

    val totalSnapshotsCount = snapshots.size

    val historySubtitle = when {
        isRefreshing -> stringResource(R.string.inspector_refreshing)
        totalSnapshotsCount > 0 -> "${stringResource(R.string.title_change_history)} • ${pluralStringResource(R.plurals.plurals_records_count, totalSnapshotsCount, totalSnapshotsCount)}"
        else -> stringResource(R.string.title_change_history)
    }
    val historySubtitleColor = if (isRefreshing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    val sheetBgColor = surfaceBackgroundColor ?: MutateSheetDefaults.containerColor()
    val navBarPadding = rememberStableNavBarBottomPadding()
    val effectiveBottomPadding = bottomPadding ?: navBarPadding

    ProvideMutateTextToolbar(
        modifier = if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
        ) {
            val isCompactHeight = maxHeight < 520.dp
            val minBodyHeight = if (!isEmbedded && !isCompactHeight) {
                (maxHeight * 0.34f).coerceIn(220.dp, 320.dp)
            } else {
                0.dp
            }
            val headerOffset = if (isCompactHeight) 1 else 0

            val topControlsBlock: @Composable () -> Unit = {
                SiteDetailTopControls(
                    page = page,
                    subtitleText = historySubtitle,
                    subtitleColor = historySubtitleColor,
                    isRefreshing = isRefreshing,
                    onOpenMenu = onOpenMenu,
                    compactHeader = isCompactHeight
                )
            }

            Column(
                modifier = if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
            ) {
                // ==========================================
                // PINNED HEADER & CONTROLS
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isCompactHeight) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isCompactHeight) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            topControlsBlock()
                        }
                    }

                    // Unified 4-Segment Controller
                    val historyTabs = listOf(
                        0 to stringResource(R.string.history_filter_all),
                        1 to stringResource(R.string.history_filter_7d),
                        2 to stringResource(R.string.history_filter_30d),
                        3 to stringResource(R.string.history_filter_90d)
                    )
                    MutateSegmentedControl(
                        items = historyTabs,
                        selectedItem = selectedHistoryFilter,
                        onItemSelected = { selectedHistoryFilter = it },
                        height = if (isCompactHeight) 34.dp else MutateDimens.controlHeight,
                        modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal)
                    )
                }

                // ==========================================
                // SNAPSHOT LIST WITH SMOOTH FADING EDGE & JUMP PILL
                // ==========================================
                Box(
                    modifier = Modifier
                        .weight(1f, fill = isEmbedded)
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding)
                ) {
                    val motionScheme = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = selectedHistoryFilter,
                        transitionSpec = {
                            ContentTransform(
                                targetContentEnter = fadeIn(
                                    animationSpec = motionScheme.defaultEffectsSpec()
                                ) + scaleIn(
                                    initialScale = 0.98f,
                                    animationSpec = motionScheme.defaultSpatialSpec()
                                ),
                                initialContentExit = fadeOut(
                                    animationSpec = motionScheme.fastEffectsSpec()
                                ),
                                sizeTransform = SizeTransform(
                                    clip = true,
                                    sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() }
                                )
                            )
                        },
                        label = "historyFilterTransition"
                    ) { filterMode ->
                        val displaySnapshots = remember(snapshots, filterMode) {
                            val now = System.currentTimeMillis()
                            when (filterMode) {
                                1 -> snapshots.filter { it.timestamp >= (now - 7 * 24 * 60 * 60 * 1000L) }
                                2 -> snapshots.filter { it.timestamp >= (now - 30L * 24 * 60 * 60 * 1000L) }
                                3 -> snapshots.filter { it.timestamp >= (now - 90L * 24 * 60 * 60 * 1000L) }
                                else -> snapshots
                            }
                        }
                        val filterListState = rememberLazyListState()
                        val currentVisibleIndex by remember(filterListState, displaySnapshots, headerOffset) {
                            derivedStateOf {
                                if (displaySnapshots.isEmpty()) 0
                                else (filterListState.firstVisibleItemIndex - headerOffset).coerceIn(0, displaySnapshots.size - 1)
                            }
                        }
                        val canScrollList by remember(filterListState) {
                            derivedStateOf { filterListState.canScrollForward || filterListState.canScrollBackward }
                        }
                        val showJumpPill = displaySnapshots.size > 1 && canScrollList
                        val showBottomFade by remember(filterListState) {
                            derivedStateOf { filterListState.canScrollForward }
                        }
                        val bottomFadeLength by animateDpAsState(
                            targetValue = if (showBottomFade) 64.dp else 0.dp,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "historyBottomFadeLength"
                        )

                        Box(
                            modifier = if (isEmbedded) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = minBodyHeight)
                            },
                            contentAlignment = if (isEmbedded) Alignment.TopStart else Alignment.Center
                        ) {
                            if (displaySnapshots.isEmpty()) {
                                val emptyTitle = if (snapshots.isEmpty()) stringResource(R.string.history_empty_title) else stringResource(R.string.history_empty_filter)
                                val emptySubtitle = stringResource(R.string.history_empty_desc)
                                if (isCompactHeight) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = MutateDimens.screenHorizontal)
                                    ) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                                            topControlsBlock()
                                        }
                                        MutateEmptyStatePlaceholder(
                                            icon = Icons.Default.History,
                                            title = emptyTitle,
                                            subtitle = emptySubtitle,
                                            centerVertically = !isEmbedded,
                                            topPadding = 28.dp
                                        )
                                        Spacer(modifier = Modifier.height(MutateSheetDefaults.bottomPadding))
                                    }
                                } else {
                                    MutateEmptyStatePlaceholder(
                                        icon = Icons.Default.History,
                                        title = emptyTitle,
                                        subtitle = emptySubtitle,
                                        centerVertically = !isEmbedded
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = filterListState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
                                        .then(if (isEmbedded || isCompactHeight) Modifier else Modifier.align(Alignment.TopCenter))
                                        .bottomFadingEdge(
                                            bottomFadeLength = bottomFadeLength,
                                            backgroundColor = sheetBgColor
                                        )
                                        .padding(horizontal = MutateDimens.screenHorizontal),
                                    verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap)
                                ) {
                                    if (isCompactHeight) {
                                        item(key = "compact_top_controls") {
                                            Column(modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp)) {
                                                topControlsBlock()
                                                Spacer(modifier = Modifier.height(7.dp))
                                            }
                                        }
                                    }
                                    itemsIndexed(displaySnapshots, key = { _, snap -> snap.id }) { index, snap ->
                                        val isExpanded = expandedSnapshotId == snap.id
                                        SnapshotItemCard(
                                            snap = snap,
                                            pageUrl = page.url,
                                            isExpanded = isExpanded,
                                            shape = mutateSegmentedCardShape(index, displaySnapshots.size),
                                            onToggleExpand = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                expandedSnapshotId = if (isExpanded) null else snap.id
                                            }
                                        )
                                    }
                                    item {
                                        Spacer(
                                            modifier = Modifier.height(
                                                if (showJumpPill) 72.dp else MutateSheetDefaults.bottomPadding
                                            )
                                        )
                                    }
                                }

                                if (showJumpPill) {
                                    MutateJumpNavigatorPill(
                                        currentIndex = currentVisibleIndex,
                                        totalCount = displaySnapshots.size,
                                        onPrevious = {
                                            coroutineScope.launch {
                                                filterListState.animateScrollToItem((currentVisibleIndex - 1 + headerOffset).coerceAtLeast(headerOffset))
                                            }
                                        },
                                        onNext = {
                                            coroutineScope.launch {
                                                filterListState.animateScrollToItem((currentVisibleIndex + 1 + headerOffset).coerceAtMost(displaySnapshots.size - 1 + headerOffset))
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = MutateDimens.screenHorizontal, bottom = 24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotItemCard(
    snap: PageSnapshot,
    pageUrl: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    shape: Shape = MutateShapes.large
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenBrowserMsg = stringResource(R.string.share_could_not_open_browser)
    val textCopiedMsg = stringResource(R.string.toast_text_copied)

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "snapshotChevronRotation"
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                onClick = onToggleExpand
            )
    ) {
        val previewLine = remember(snap.addedText, snap.removedText) {
            snap.addedText.lines().firstOrNull { it.isNotBlank() }
                ?: snap.removedText.lines().firstOrNull { it.isNotBlank() }
        }

        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatReadableTimestamp(snap.timestamp, context),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (snap.addedCount > 0 || snap.removedCount > 0) {
                        val deltaText = buildString {
                            if (snap.addedCount > 0) append("+${snap.addedCount}")
                            if (snap.addedCount > 0 && snap.removedCount > 0) append(" / ")
                            if (snap.removedCount > 0) append("-${snap.removedCount}")
                        }

                        Text(
                            text = deltaText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            // Preview Text when collapsed
            AnimatedContent(
                targetState = isExpanded,
                transitionSpec = {
                    mutateCardExpandTransition(isExpanding = targetState)
                },
                label = "snapshotCardExpand"
            ) { expanded ->
                if (!expanded) {
                    if (!previewLine.isNullOrBlank()) {
                        Text(
                            text = previewLine,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    val [addedSpanStyle, removedSpanStyle] = rememberInlineDiffStyles()
                    val addedLines = remember(snap.addedText) {
                        snap.addedText.lines().filter { it.isNotBlank() }
                    }
                    val removedLines = remember(snap.removedText) {
                        snap.removedText.lines().filter { it.isNotBlank() }
                    }
                    val snapDiff by produceState<StructuredDiff?>(
                        initialValue = null,
                        key1 = snap.id,
                        key2 = snap.addedText,
                        key3 = snap.removedText
                    ) {
                        if (addedLines.isNotEmpty() && removedLines.isNotEmpty()) {
                            value = withContext(Dispatchers.Default) {
                                buildStructuredDiff(removed = removedLines, added = addedLines)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (snap.addedText.isNotBlank()) {
                            val highlightedAdded: AnnotatedString = remember(
                                addedLines,
                                snapDiff,
                                addedSpanStyle
                            ) {
                                buildAnnotatedString {
                                    addedLines.forEachIndexed { idx, line ->
                                        if (idx > 0) append('\n')
                                        val segs = snapDiff?.addedHighlightsByIndex?.get(idx)
                                        if (segs != null) {
                                            append(
                                                buildAddedOnlyAnnotatedString(
                                                    segments = segs,
                                                    addedStyle = addedSpanStyle
                                                )
                                            )
                                        } else {
                                            append(line)
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.history_added_title, snap.addedCount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MutateStatusColors.active()
                                )

                                SelectionContainer {
                                    Text(
                                        text = highlightedAdded,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 14.5.sp,
                                        lineHeight = 21.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        if (snap.removedText.isNotBlank()) {
                            val highlightedRemoved: AnnotatedString = remember(
                                removedLines,
                                snapDiff,
                                removedSpanStyle
                            ) {
                                buildAnnotatedString {
                                    removedLines.forEachIndexed { idx, line ->
                                        if (idx > 0) append('\n')
                                        val segs = snapDiff?.removedHighlightsByIndex?.get(idx)
                                        if (segs != null) {
                                            append(
                                                buildRemovedOnlyAnnotatedString(
                                                    segments = segs,
                                                    removedStyle = removedSpanStyle
                                                )
                                            )
                                        } else {
                                            append(line)
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.history_removed_title, snap.removedCount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )

                                SelectionContainer {
                                    Text(
                                        text = highlightedRemoved,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 14.5.sp,
                                        lineHeight = 21.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val targetArchiveUrl = snap.archiveUrl.ifBlank {
                                WaybackArchiver.getWaybackCalendarUrl(pageUrl)
                            }

                            FilledTonalButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    WaybackArchiver.openInBrowser(context, targetArchiveUrl) {
                                        snackbarState?.showMessage(couldNotOpenBrowserMsg, tone = MutateSnackbarTone.ERROR)
                                    }
                                },
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = if (snap.archiveUrl.isNotBlank()) stringResource(R.string.history_archive_copy) else stringResource(R.string.history_search_archive),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            val copyLabel = stringResource(R.string.action_copy)
                            MutateTooltipWrapper(tooltipText = copyLabel) {
                                IconButton(
                                    shapes = IconButtonDefaults.shapes(),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val combined = buildString {
                                            if (snap.addedText.isNotBlank()) {
                                                appendLine(snap.addedText)
                                            }
                                            if (snap.removedText.isNotBlank()) {
                                                appendLine()
                                                appendLine(snap.removedText)
                                            }
                                        }.trim()
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        @Suppress("UsePropertyAccessSyntax")
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Snapshot", combined))
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                            snackbarState?.showMessage(textCopiedMsg)
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = copyLabel,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}