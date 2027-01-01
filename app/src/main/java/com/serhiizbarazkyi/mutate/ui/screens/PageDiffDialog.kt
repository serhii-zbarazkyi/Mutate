package com.serhiizbarazkyi.mutate.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.ui.components.SiteDetailTopControls
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateConfirmDialog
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
import com.serhiizbarazkyi.mutate.ui.theme.buildInlineDiffAnnotatedString
import com.serhiizbarazkyi.mutate.ui.theme.mutateSegmentedCardShape
import com.serhiizbarazkyi.mutate.ui.theme.rememberInlineDiffStyles
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.DiffResult
import com.serhiizbarazkyi.mutate.util.PageStatusTone
import com.serhiizbarazkyi.mutate.util.StructuredDiff
import com.serhiizbarazkyi.mutate.util.buildPageStatusDisplay
import com.serhiizbarazkyi.mutate.util.buildStructuredDiff
import com.serhiizbarazkyi.mutate.util.formatAbsoluteTimestamp
import com.serhiizbarazkyi.mutate.util.formatStatusCodeLabel
import com.serhiizbarazkyi.mutate.util.generateDiff
import com.serhiizbarazkyi.mutate.util.isHttpOrHttpsUrl
import com.serhiizbarazkyi.mutate.util.openExternalHttpUrl
import com.serhiizbarazkyi.mutate.util.sanitizeUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun openTextFragmentInBrowser(
    context: Context,
    pageUrl: String,
    textSnippet: String,
    onError: () -> Unit
) {
    if (!isHttpOrHttpsUrl(pageUrl)) {
        onError()
        return
    }
    val cleanWords = textSnippet.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        .split(Regex("\\s+"))
        .filter { it.length > 2 }
        .take(5)
        .joinToString(" ")

    val baseUrl = pageUrl.substringBefore('#')
    val targetUrl = if (cleanWords.isNotBlank()) {
        "$baseUrl#:~:text=${Uri.encode(cleanWords)}"
    } else {
        pageUrl
    }

    openExternalHttpUrl(context, targetUrl) {
        openExternalHttpUrl(context, pageUrl, onError)
    }
}

internal fun shareDiffReport(
    context: Context,
    page: WebPage,
    diff: DiffResult,
    changeTimestamp: Long?,
    onError: () -> Unit
) {
    try {
        val cleanUrl = sanitizeUrl(page.url)
        val reportTitle = "[${context.getString(R.string.app_name)}] ${context.getString(R.string.share_changes_report_title, page.name)}"
        val rawReport = buildString {
            appendLine(reportTitle)
            appendLine(context.getString(R.string.share_link_line, cleanUrl))
            if (changeTimestamp != null && changeTimestamp > 0L) {
                appendLine(context.getString(R.string.share_last_changed, formatAbsoluteTimestamp(changeTimestamp)))
            } else if (page.lastChecked > 0L) {
                appendLine(context.getString(R.string.share_last_checked, formatAbsoluteTimestamp(page.lastChecked)))
            }
            appendLine()
            appendLine("===============================")
            if (diff.added.isNotEmpty()) {
                appendLine("[+] " + context.getString(R.string.diff_added_short, diff.added.size))
                diff.added.forEach { line ->
                    appendLine("  • $line")
                }
            }
            if (diff.removed.isNotEmpty()) {
                if (diff.added.isNotEmpty()) appendLine()
                appendLine("[-] " + context.getString(R.string.diff_removed_short, diff.removed.size))
                diff.removed.forEach { line ->
                    appendLine("  • $line")
                }
            }
            if (diff.isUnchanged) {
                appendLine(context.getString(R.string.diff_summary_no_changes))
            }
            appendLine()
            appendLine(context.getString(R.string.share_generated_by))
        }
        val report = if (rawReport.length > 80_000) {
            rawReport.take(80_000).trimEnd() + "\n…"
        } else {
            rawReport
        }

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, reportTitle)
            putExtra(Intent.EXTRA_TEXT, report)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_changes, page.name)).apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(shareIntent)
    } catch (_: Exception) {
        onError()
    }
}

private data class ComputedPageDiff(
    val isReady: Boolean,
    val diffResult: DiffResult,
    val structuredDiff: StructuredDiff
)

private fun filterDiffByIgnoredPhrases(
    raw: DiffResult,
    ignoredPhrases: Set<String>
): DiffResult {
    if (ignoredPhrases.isEmpty()) return raw
    val filteredAdded = raw.added.filterNot { item ->
        ignoredPhrases.any { phrase -> item.contains(phrase, ignoreCase = true) }
    }
    val filteredRemoved = raw.removed.filterNot { item ->
        ignoredPhrases.any { phrase -> item.contains(phrase, ignoreCase = true) }
    }
    return raw.copy(
        added = filteredAdded,
        removed = filteredRemoved,
        isUnchanged = filteredAdded.isEmpty() && filteredRemoved.isEmpty()
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PageDiffSheetContent(
    page: WebPage,
    content: WebPageContent?,
    isRefreshing: Boolean,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onOpenMenu: () -> Unit,
    onIgnoreFragment: ((WebPage, String) -> Unit)? = null,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null,
    isEmbedded: Boolean = false
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    val textCopiedMsg = stringResource(R.string.toast_text_copied)
    val activeColor = MutateStatusColors.active()

    var localIgnoredPhrases by remember(page.id, page.ignoreSelector) { mutableStateOf(emptySet<String>()) }

    val totalContentLen = (content?.oldContent?.length ?: 0) + (content?.lastContent?.length ?: 0)
    val computedDiff by produceState(
        initialValue = if (totalContentLen <= 12_000) {
            val initialRaw = generateDiff(page, content)
            val initialFiltered = filterDiffByIgnoredPhrases(initialRaw, localIgnoredPhrases)
            ComputedPageDiff(
                isReady = true,
                diffResult = initialFiltered,
                structuredDiff = buildStructuredDiff(initialFiltered)
            )
        } else {
            ComputedPageDiff(
                isReady = false,
                diffResult = DiffResult(emptyList(), emptyList(), isUnchanged = false, isFirstRun = false),
                structuredDiff = StructuredDiff(
                    modified = emptyList(),
                    addedOnly = emptyList(),
                    removedOnly = emptyList(),
                    addedHighlightsByIndex = emptyMap(),
                    removedHighlightsByIndex = emptyMap()
                )
            )
        },
        key1 = page,
        key2 = content,
        key3 = localIgnoredPhrases
    ) {
        value = withContext(Dispatchers.Default) {
            val raw = generateDiff(page, content)
            val filtered = filterDiffByIgnoredPhrases(raw, localIgnoredPhrases)
            ComputedPageDiff(
                isReady = true,
                diffResult = filtered,
                structuredDiff = buildStructuredDiff(filtered)
            )
        }
    }
    val diffResult = computedDiff.diffResult
    val structuredDiff = computedDiff.structuredDiff
    var fragmentToIgnoreConfirm by rememberSaveable { mutableStateOf<String?>(null) }

    var selectedInspectorTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(selectedInspectorTab) {
        focusManager.clearFocus(force = true)
    }

    val changesListState = rememberLazyListState()
    val newOnlyListState = rememberLazyListState()
    val fullPageScrollState = rememberScrollState()

    val currentText = content?.lastContent.orEmpty()

    val isPriceTracking = remember(page.triggerType, page.triggerTypes) {
        page.isPriceTracking()
    }

    val statusDisplay = remember(
        page.lastChecked,
        page.lastStatusCode,
        page.hasChanges,
        page.hasUnreadError,
        page.isActive,
        page.lastChangedAt,
        page.errorSince,
        resources
    ) {
        buildPageStatusDisplay(page, resources)
    }
    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    val activeRuleWarningText = if (!hasNetworkError && ruleHealth?.isActive == true) {
        when (ruleHealth.status) {
            PageChecker.RuleMissStatus.SELECTOR_NOT_FOUND -> stringResource(R.string.rule_miss_selector_short)
            PageChecker.RuleMissStatus.REGEX_NO_MATCH -> stringResource(R.string.rule_miss_regex_no_match_short)
            PageChecker.RuleMissStatus.REGEX_INVALID -> stringResource(R.string.rule_miss_regex_invalid_short)
        }
    } else {
        null
    }
    val headerSubtitleText = when {
        isRefreshing -> stringResource(R.string.inspector_refreshing)
        activeRuleWarningText != null -> activeRuleWarningText
        else -> statusDisplay.primaryText
    }
    val headerSubtitleColor = when {
        isRefreshing -> MaterialTheme.colorScheme.primary
        statusDisplay.primaryTone == PageStatusTone.ERROR -> MaterialTheme.colorScheme.error
        activeRuleWarningText != null -> MutateStatusColors.warning()
        statusDisplay.primaryTone == PageStatusTone.CHANGED -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val headerSecondarySubtitleText = when {
        isRefreshing -> null
        activeRuleWarningText != null -> statusDisplay.primaryText
        else -> statusDisplay.secondaryText
    }
    val headerSecondarySubtitleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)

    val keywordsList = remember(page.keywords, page.keywordDisappeared) {
        (page.keywords.split(",", ";") + page.keywordDisappeared.split(",", ";"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    val totalChangesCount = structuredDiff.totalCardsCount
    val currentChangeIndex by remember(changesListState, structuredDiff, totalChangesCount) {
        derivedStateOf {
            if (totalChangesCount <= 1) 0
            else if (!changesListState.canScrollForward) totalChangesCount - 1
            else {
                val visible = changesListState.layoutInfo.visibleItemsInfo
                val changeItem = visible.firstOrNull {
                    val k = it.key.toString()
                    k.startsWith("modified_") || k.startsWith("added_") || k.startsWith("removed_")
                }
                if (changeItem != null) {
                    val key = changeItem.key.toString()
                    when {
                        key.startsWith("modified_") ->
                            key.removePrefix("modified_").toIntOrNull() ?: 0
                        key.startsWith("added_") ->
                            (structuredDiff.modified.size + (key.removePrefix("added_").toIntOrNull() ?: 0))
                                .coerceIn(0, totalChangesCount - 1)
                        key.startsWith("removed_") ->
                            (structuredDiff.modified.size + structuredDiff.addedOnly.size +
                                    (key.removePrefix("removed_").toIntOrNull() ?: 0))
                                .coerceIn(0, totalChangesCount - 1)
                        else -> 0
                    }
                } else 0
            }
        }
    }

    val totalNewCount = diffResult.added.size

    val navBarPadding = rememberStableNavBarBottomPadding()
    val effectiveBottomPadding = bottomPadding ?: navBarPadding
    val sheetBgColor = surfaceBackgroundColor ?: MutateSheetDefaults.containerColor()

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
            val currentNewIndex by remember(newOnlyListState, totalNewCount, headerOffset) {
                derivedStateOf {
                    if (totalNewCount <= 1) 0
                    else if (!newOnlyListState.canScrollForward) totalNewCount - 1
                    else (newOnlyListState.firstVisibleItemIndex - headerOffset).coerceIn(0, totalNewCount - 1)
                }
            }
            val canScrollChanges by remember(changesListState) {
                derivedStateOf { changesListState.canScrollForward || changesListState.canScrollBackward }
            }
            val showChangesJumpPill = totalChangesCount > 1 && canScrollChanges
            val showChangesFade by remember(changesListState) {
                derivedStateOf { changesListState.canScrollForward }
            }
            val changesFadeLength by animateDpAsState(
                targetValue = if (showChangesFade) 64.dp else 0.dp,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "diffChangesBottomFade"
            )
            val canScrollNew by remember(newOnlyListState) {
                derivedStateOf { newOnlyListState.canScrollForward || newOnlyListState.canScrollBackward }
            }
            val showNewJumpPill = totalNewCount > 1 && canScrollNew
            val showNewFade by remember(newOnlyListState) {
                derivedStateOf { newOnlyListState.canScrollForward }
            }
            val newFadeLength by animateDpAsState(
                targetValue = if (showNewFade) 64.dp else 0.dp,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "diffNewBottomFade"
            )
            val showFullTextFade by remember(fullPageScrollState) {
                derivedStateOf { fullPageScrollState.canScrollForward }
            }
            val fullTextFadeLength by animateDpAsState(
                targetValue = if (showFullTextFade) 48.dp else 0.dp,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "diffFullTextBottomFade"
            )

            val topControlsBlock: @Composable () -> Unit = {
                SiteDetailTopControls(
                    page = page,
                    subtitleText = headerSubtitleText,
                    subtitleColor = headerSubtitleColor,
                    secondarySubtitleText = headerSecondarySubtitleText,
                    secondarySubtitleColor = headerSecondarySubtitleColor,
                    isSubtitleHighlighted = statusDisplay.primaryTone != PageStatusTone.NORMAL,
                    isRefreshing = isRefreshing,
                    onOpenMenu = onOpenMenu,
                    compactHeader = isCompactHeight
                )
            }

            @Composable
            fun CompactOrPinnedEmptyState(
                icon: ImageVector,
                title: String,
                subtitle: String
            ) {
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
                            icon = icon,
                            title = title,
                            subtitle = subtitle,
                            centerVertically = !isEmbedded,
                            topPadding = 28.dp
                        )
                        Spacer(modifier = Modifier.height(MutateSheetDefaults.bottomPadding))
                    }
                } else {
                    MutateEmptyStatePlaceholder(
                        icon = icon,
                        title = title,
                        subtitle = subtitle,
                        centerVertically = !isEmbedded
                    )
                }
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

                    val inspectorTabs = listOf(
                        0 to stringResource(R.string.diff_tab_changes),
                        1 to stringResource(R.string.diff_tab_new_only),
                        2 to stringResource(R.string.diff_tab_full_text)
                    )
                    MutateSegmentedControl(
                        items = inspectorTabs,
                        selectedItem = selectedInspectorTab,
                        onItemSelected = { selectedInspectorTab = it },
                        height = if (isCompactHeight) 34.dp else MutateDimens.controlHeight,
                        modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal)
                    )
                }

                // ==========================================
                // CONTENT CONTAINER WITH FADING EDGE & JUMP CONTROLS
                // ==========================================
                Box(
                    modifier = Modifier
                        .weight(1f, fill = isEmbedded)
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding)
                ) {
                    val motionScheme = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = selectedInspectorTab,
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
                        label = "inspectorTabTransition"
                    ) { activeTab ->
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
                            when (activeTab) {
                                0 -> {
                                    if (currentText.isBlank()) {
                                        val emptyCopy = resolveEmptyContentCopy(page, ruleHealth)
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.Description,
                                            title = emptyCopy.first,
                                            subtitle = emptyCopy.second
                                        )
                                    } else if (!computedDiff.isReady) {
                                        Box(
                                            modifier = if (isEmbedded) {
                                                Modifier.fillMaxSize()
                                            } else {
                                                Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = minBodyHeight)
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LoadingIndicator(
                                                modifier = Modifier.size(40.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else if (diffResult.isFirstRun) {
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.Layers,
                                            title = stringResource(R.string.diff_empty_changes_title),
                                            subtitle = stringResource(R.string.diff_empty_changes_desc)
                                        )
                                    } else if (diffResult.isUnchanged) {
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.CheckCircle,
                                            title = stringResource(R.string.diff_unchanged_title),
                                            subtitle = if (page.lastStatusCode == 304) {
                                                stringResource(R.string.diff_unchanged_304_desc)
                                            } else {
                                                stringResource(R.string.diff_unchanged_desc)
                                            }
                                        )
                                    } else {
                                        val [addedSpanStyle, removedSpanStyle] = rememberInlineDiffStyles()
                                        val copyLabel = stringResource(R.string.action_copy)
                                        val cardScrollIndices = remember(headerOffset, structuredDiff) {
                                            buildList {
                                                var cursor = headerOffset
                                                if (structuredDiff.modified.isNotEmpty()) {
                                                    cursor++
                                                    repeat(structuredDiff.modified.size) { add(cursor++) }
                                                }
                                                if (structuredDiff.addedOnly.isNotEmpty()) {
                                                    cursor++
                                                    repeat(structuredDiff.addedOnly.size) { add(cursor++) }
                                                }
                                                if (structuredDiff.removedOnly.isNotEmpty()) {
                                                    cursor++
                                                    repeat(structuredDiff.removedOnly.size) { add(cursor++) }
                                                }
                                            }
                                        }

                                        LazyColumn(
                                            state = changesListState,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
                                                .then(if (isEmbedded || isCompactHeight) Modifier else Modifier.align(Alignment.TopCenter))
                                                .bottomFadingEdge(
                                                    bottomFadeLength = changesFadeLength,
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

                                            if (structuredDiff.modified.isNotEmpty()) {
                                                item(key = "header_modified") {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.diff_modified_title,
                                                            structuredDiff.modified.size
                                                        ),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MutateStatusColors.modified(),
                                                        modifier = Modifier.padding(top = 6.dp, bottom = 5.dp)
                                                    )
                                                }

                                                itemsIndexed(
                                                    structuredDiff.modified,
                                                    key = { index, _ -> "modified_$index" }
                                                ) { index, pair ->
                                                    val cardShape = mutateSegmentedCardShape(
                                                        index = index,
                                                        count = structuredDiff.modified.size
                                                    )
                                                    val annotatedText = remember(
                                                        pair.segments,
                                                        addedSpanStyle,
                                                        removedSpanStyle
                                                    ) {
                                                        buildInlineDiffAnnotatedString(
                                                            segments = pair.segments,
                                                            addedStyle = addedSpanStyle,
                                                            removedStyle = removedSpanStyle
                                                        )
                                                    }

                                                    Surface(
                                                        shape = cardShape,
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = null,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(cardShape)
                                                            .clickable(
                                                                interactionSource = remember { MutableInteractionSource() },
                                                                indication = ripple(color = MaterialTheme.colorScheme.primary)
                                                            ) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                focusManager.clearFocus(force = true)
                                                                openTextFragmentInBrowser(context, page.url, pair.addedText) {
                                                                    snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                                                }
                                                            }
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            SelectionContainer {
                                                                Text(
                                                                    text = annotatedText,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontSize = 14.5.sp,
                                                                    lineHeight = 21.sp,
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    modifier = Modifier.fillMaxWidth()
                                                                )
                                                            }

                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.End,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                MutateTooltipWrapper(tooltipText = copyLabel) {
                                                                    IconButton(
                                                                        shapes = IconButtonDefaults.shapes(),
                                                                        onClick = {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                                            @Suppress("UsePropertyAccessSyntax")
                                                                            clipboard?.setPrimaryClip(ClipData.newPlainText("Updated Text", pair.addedText))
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

                                            if (structuredDiff.addedOnly.isNotEmpty()) {
                                                item(key = "header_added") {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.history_added_title,
                                                            structuredDiff.addedOnly.size
                                                        ),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = activeColor,
                                                        modifier = Modifier.padding(
                                                            top = if (structuredDiff.modified.isNotEmpty()) 14.dp else 6.dp,
                                                            bottom = 5.dp
                                                        )
                                                    )
                                                }

                                                itemsIndexed(
                                                    structuredDiff.addedOnly,
                                                    key = { index, _ -> "added_$index" }
                                                ) { index, itemText ->
                                                    val cardShape = mutateSegmentedCardShape(
                                                        index = index,
                                                        count = structuredDiff.addedOnly.size
                                                    )
                                                    Surface(
                                                        shape = cardShape,
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = null,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(cardShape)
                                                            .clickable(
                                                                interactionSource = remember { MutableInteractionSource() },
                                                                indication = ripple(color = MaterialTheme.colorScheme.primary)
                                                            ) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                focusManager.clearFocus(force = true)
                                                                openTextFragmentInBrowser(context, page.url, itemText) {
                                                                    snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                                                }
                                                            }
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                                        ) {
                                                            SelectionContainer {
                                                                Text(
                                                                    text = itemText,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontSize = 14.5.sp,
                                                                    lineHeight = 21.sp,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (structuredDiff.removedOnly.isNotEmpty()) {
                                                item(key = "header_removed") {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.history_removed_title,
                                                            structuredDiff.removedOnly.size
                                                        ),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.padding(top = 14.dp, bottom = 5.dp)
                                                    )
                                                }

                                                itemsIndexed(
                                                    structuredDiff.removedOnly,
                                                    key = { index, _ -> "removed_$index" }
                                                ) { index, itemText ->
                                                    val cardShape = mutateSegmentedCardShape(
                                                        index = index,
                                                        count = structuredDiff.removedOnly.size
                                                    )
                                                    Surface(
                                                        shape = cardShape,
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = null,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                                        ) {
                                                            SelectionContainer {
                                                                Text(
                                                                    text = itemText,
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontSize = 14.5.sp,
                                                                    lineHeight = 21.sp,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            item(key = "bottom_spacer") {
                                                Spacer(
                                                    modifier = Modifier.height(
                                                        if (showChangesJumpPill) 72.dp else MutateSheetDefaults.bottomPadding
                                                    )
                                                )
                                            }
                                        }

                                        if (showChangesJumpPill) {
                                            MutateJumpNavigatorPill(
                                                currentIndex = currentChangeIndex,
                                                totalCount = totalChangesCount,
                                                onPrevious = {
                                                    val targetChange = (currentChangeIndex - 1).coerceAtLeast(0)
                                                    val targetScrollItem = cardScrollIndices.getOrNull(targetChange) ?: headerOffset
                                                    coroutineScope.launch {
                                                        changesListState.animateScrollToItem(targetScrollItem)
                                                    }
                                                },
                                                onNext = {
                                                    val targetChange = (currentChangeIndex + 1).coerceAtMost(totalChangesCount - 1)
                                                    val targetScrollItem = cardScrollIndices.getOrNull(targetChange)
                                                        ?: (changesListState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                                                    coroutineScope.launch {
                                                        changesListState.animateScrollToItem(targetScrollItem)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(end = MutateDimens.screenHorizontal, bottom = 24.dp)
                                            )
                                        }
                                    }
                                }

                                1 -> {
                                    if (currentText.isBlank()) {
                                        val emptyCopy = resolveEmptyContentCopy(page, ruleHealth)
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.Description,
                                            title = emptyCopy.first,
                                            subtitle = emptyCopy.second
                                        )
                                    } else if (!computedDiff.isReady) {
                                        Box(
                                            modifier = if (isEmbedded) {
                                                Modifier.fillMaxSize()
                                            } else {
                                                Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = minBodyHeight)
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LoadingIndicator(
                                                modifier = Modifier.size(40.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else if (diffResult.added.isEmpty()) {
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.AddCircleOutline,
                                            title = stringResource(R.string.diff_empty_new_title),
                                            subtitle = stringResource(R.string.diff_empty_new_desc)
                                        )
                                    } else {
                                        val addedSpanStyle = rememberInlineDiffStyles().first
                                        val keywordTagLabel = stringResource(R.string.tag_keyword)
                                        val priceTagLabel = stringResource(R.string.tag_price)
                                        val ignoreActionLabel = stringResource(R.string.action_do_not_track)
                                        val copyLabel = stringResource(R.string.action_copy)

                                        Box(
                                            modifier = if (isEmbedded) {
                                                Modifier.fillMaxSize()
                                            } else {
                                                Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = minBodyHeight)
                                            }
                                        ) {
                                            LazyColumn(
                                                state = newOnlyListState,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
                                                    .bottomFadingEdge(
                                                        bottomFadeLength = newFadeLength,
                                                        backgroundColor = sheetBgColor
                                                    )
                                                    .padding(horizontal = MutateDimens.screenHorizontal),
                                                contentPadding = PaddingValues(
                                                    bottom = if (showNewJumpPill) 84.dp else MutateSheetDefaults.bottomPadding
                                                ),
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
                                                itemsIndexed(
                                                    items = diffResult.added,
                                                    key = { index, _ -> "new_$index" }
                                                ) { index, itemText ->
                                                    val cardShape = mutateSegmentedCardShape(
                                                        index = index,
                                                        count = diffResult.added.size
                                                    )
                                                    val matchedKw = keywordsList.firstOrNull { itemText.contains(it, ignoreCase = true) }
                                                    val hasPrice = isPriceTracking && WebPageContentFetcher.extractPrice(itemText) != null

                                                    Surface(
                                                        shape = cardShape,
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = null,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(cardShape)
                                                            .clickable(
                                                                interactionSource = remember { MutableInteractionSource() },
                                                                indication = ripple(color = MaterialTheme.colorScheme.primary)
                                                            ) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                focusManager.clearFocus(force = true)
                                                                openTextFragmentInBrowser(context, page.url, itemText) {
                                                                    snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                                                }
                                                            }
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(
                                                                start = 18.dp,
                                                                end = 18.dp,
                                                                top = 16.dp,
                                                                bottom = 10.dp
                                                            )
                                                        ) {
                                                            if (matchedKw != null || hasPrice) {
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    modifier = Modifier.padding(bottom = 10.dp)
                                                                ) {
                                                                    if (matchedKw != null) {
                                                                        Surface(
                                                                            shape = MutateShapes.pill,
                                                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                                            modifier = Modifier.height(24.dp)
                                                                        ) {
                                                                            Box(
                                                                                modifier = Modifier.padding(horizontal = 9.dp),
                                                                                contentAlignment = Alignment.Center
                                                                            ) {
                                                                                Text(
                                                                                    text = "$keywordTagLabel $matchedKw",
                                                                                    fontSize = 11.5.sp,
                                                                                    fontWeight = FontWeight.Bold,
                                                                                    color = MaterialTheme.colorScheme.primary
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                    if (hasPrice) {
                                                                        Surface(
                                                                            shape = MutateShapes.pill,
                                                                            color = activeColor.copy(alpha = 0.14f),
                                                                            modifier = Modifier.height(24.dp)
                                                                        ) {
                                                                            Box(
                                                                                modifier = Modifier.padding(horizontal = 9.dp),
                                                                                contentAlignment = Alignment.Center
                                                                            ) {
                                                                                Text(
                                                                                    text = priceTagLabel,
                                                                                    fontSize = 11.5.sp,
                                                                                    fontWeight = FontWeight.Bold,
                                                                                    color = activeColor
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }

                                                            val highlightSegments = structuredDiff.addedHighlightsByIndex[index]
                                                            val textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                                fontSize = 14.5.sp,
                                                                lineHeight = 21.sp,
                                                                fontWeight = if (matchedKw != null) FontWeight.SemiBold else FontWeight.Normal
                                                            )

                                                            SelectionContainer {
                                                                if (highlightSegments != null) {
                                                                    val annotatedNew = remember(highlightSegments, addedSpanStyle) {
                                                                        buildAddedOnlyAnnotatedString(
                                                                            segments = highlightSegments,
                                                                            addedStyle = addedSpanStyle
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = annotatedNew,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                        style = textStyle
                                                                    )
                                                                } else {
                                                                    Text(
                                                                        text = itemText,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                        style = textStyle
                                                                    )
                                                                }
                                                            }

                                                            Spacer(modifier = Modifier.height(8.dp))
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = if (onIgnoreFragment != null) Arrangement.SpaceBetween else Arrangement.End,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                if (onIgnoreFragment != null) {
                                                                    FilledTonalButton(
                                                                        onClick = {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                            fragmentToIgnoreConfirm = itemText
                                                                        },
                                                                        shapes = ButtonDefaults.shapes(),
                                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                                                            contentColor = MaterialTheme.colorScheme.error
                                                                        ),
                                                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                                        modifier = Modifier.height(32.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = ignoreActionLabel,
                                                                            fontSize = 12.sp,
                                                                            fontWeight = FontWeight.Bold
                                                                        )
                                                                    }
                                                                }

                                                                MutateTooltipWrapper(tooltipText = copyLabel) {
                                                                    IconButton(
                                                                        shapes = IconButtonDefaults.shapes(),
                                                                        onClick = {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                                            @Suppress("UsePropertyAccessSyntax")
                                                                            clipboard?.setPrimaryClip(ClipData.newPlainText("New Text", itemText))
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

                                            if (showNewJumpPill) {
                                                MutateJumpNavigatorPill(
                                                    currentIndex = currentNewIndex,
                                                    totalCount = totalNewCount,
                                                    onPrevious = {
                                                        coroutineScope.launch {
                                                            newOnlyListState.animateScrollToItem(
                                                                (currentNewIndex - 1 + headerOffset).coerceAtLeast(headerOffset)
                                                            )
                                                        }
                                                    },
                                                    onNext = {
                                                        coroutineScope.launch {
                                                            newOnlyListState.animateScrollToItem(
                                                                (currentNewIndex + 1 + headerOffset).coerceAtMost(totalNewCount - 1 + headerOffset)
                                                            )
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

                                2 -> {
                                    if (currentText.isBlank()) {
                                        val emptyCopy = resolveEmptyContentCopy(page, ruleHealth)
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.Description,
                                            title = emptyCopy.first,
                                            subtitle = emptyCopy.second
                                        )
                                    } else {
                                        val wordCount = remember(currentText) {
                                            currentText.split(Regex("""\s+""")).count { it.isNotBlank() }
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier.heightIn(min = minBodyHeight))
                                                .bottomFadingEdge(
                                                    bottomFadeLength = fullTextFadeLength,
                                                    backgroundColor = sheetBgColor
                                                )
                                                .verticalScroll(fullPageScrollState)
                                                .padding(horizontal = MutateDimens.screenHorizontal)
                                                .padding(top = 4.dp, bottom = MutateSheetDefaults.bottomPadding),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (isCompactHeight) {
                                                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                                                    topControlsBlock()
                                                }
                                            }
                                            Surface(
                                    shape = MutateShapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val wordsText = pluralStringResource(R.plurals.plurals_words_count, wordCount, wordCount)
                                            val charsText = pluralStringResource(R.plurals.plurals_chars_count, currentText.length, currentText.length)
                                            val copyLabel = stringResource(R.string.action_copy)
                                            Text(
                                                text = "$wordsText • $charsText",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .padding(end = 8.dp)
                                            )

                                            MutateTooltipWrapper(tooltipText = copyLabel) {
                                                IconButton(
                                                    shapes = IconButtonDefaults.shapes(),
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        @Suppress("UsePropertyAccessSyntax")
                                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Extracted Content", currentText))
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

                                        val paragraphs = remember(currentText) {
                                            currentText.lines().filter { it.isNotBlank() }
                                        }

                                        SelectionContainer {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                paragraphs.forEach { paragraph ->
                                                    Text(
                                                        text = paragraph,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontSize = 14.5.sp,
                                                        lineHeight = 21.sp,
                                                        fontFamily = FontFamily.Default,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(MutateShapes.small)
                                                            .clickable(
                                                                interactionSource = remember { MutableInteractionSource() },
                                                                indication = ripple(color = MaterialTheme.colorScheme.primary)
                                                            ) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                focusManager.clearFocus(force = true)
                                                                openTextFragmentInBrowser(context, page.url, paragraph) {
                                                                    snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                                                                }
                                                            }
                                                            .padding(horizontal = 8.dp, vertical = 6.dp)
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
                        }
                    }
                }
            }
        }
    }

    if (fragmentToIgnoreConfirm != null) {
        val snippet = fragmentToIgnoreConfirm!!.trim().take(70).let { if (fragmentToIgnoreConfirm!!.length > 70) "$it…" else it }
        MutateConfirmDialog(
            title = stringResource(R.string.dialog_do_not_track_title),
            message = stringResource(R.string.dialog_do_not_track_msg, snippet),
            confirmButtonText = stringResource(R.string.action_do_not_track),
            isDestructive = true,
            onConfirm = {
                val phrases = fragmentToIgnoreConfirm!!.lines()
                    .map { it.trim().take(400) }
                    .filter { it.length >= 2 }
                localIgnoredPhrases = localIgnoredPhrases + phrases
                onIgnoreFragment?.invoke(page, fragmentToIgnoreConfirm!!)
                fragmentToIgnoreConfirm = null
            },
            onDismiss = { fragmentToIgnoreConfirm = null }
        )
    }
}

@Composable
private fun resolveEmptyContentCopy(
    page: WebPage,
    ruleHealth: PageChecker.RuleMissInfo?
): Pair<String, String> {
    val resources = LocalResources.current
    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    return when {
        page.lastChecked == 0L -> stringResource(R.string.diff_empty_not_checked_title) to
                stringResource(R.string.diff_empty_not_checked_desc)
        hasNetworkError && page.lastStatusCode == -1 -> stringResource(R.string.diff_empty_offline_title) to
                stringResource(R.string.diff_empty_offline_desc)
        hasNetworkError && (page.lastStatusCode == 403 || page.lastStatusCode == 429) ->
            stringResource(R.string.diff_empty_blocked_title) to
                    stringResource(R.string.diff_empty_blocked_desc)
        hasNetworkError -> stringResource(
            R.string.diff_empty_http_error_title,
            formatStatusCodeLabel(page.lastStatusCode, resources)
        ) to stringResource(R.string.diff_empty_http_error_desc)
        ruleHealth?.isActive == true && ruleHealth.status == PageChecker.RuleMissStatus.SELECTOR_NOT_FOUND ->
            stringResource(R.string.diff_empty_selector_title) to
                    stringResource(R.string.diff_empty_selector_desc)
        ruleHealth?.isActive == true && ruleHealth.status == PageChecker.RuleMissStatus.REGEX_NO_MATCH ->
            stringResource(R.string.diff_empty_regex_title) to
                    stringResource(R.string.diff_empty_regex_desc)
        ruleHealth?.isActive == true && ruleHealth.status == PageChecker.RuleMissStatus.REGEX_INVALID ->
            stringResource(R.string.regex_invalid_pattern) to
                    stringResource(R.string.diff_empty_regex_desc)
        else -> stringResource(R.string.diff_content_empty_title) to
                stringResource(R.string.diff_content_empty)
    }
}
