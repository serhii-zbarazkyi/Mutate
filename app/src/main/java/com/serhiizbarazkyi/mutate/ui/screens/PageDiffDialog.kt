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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import com.serhiizbarazkyi.mutate.ui.theme.ProvideMutateTextToolbar
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.DiffResult
import com.serhiizbarazkyi.mutate.util.PageStatusTone
import com.serhiizbarazkyi.mutate.util.buildPageStatusDisplay
import com.serhiizbarazkyi.mutate.util.formatReadableTimestamp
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

private fun shareDiffReport(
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
                appendLine(context.getString(R.string.share_last_changed, formatReadableTimestamp(changeTimestamp, context)))
            } else if (page.lastChecked > 0L) {
                appendLine(context.getString(R.string.share_last_checked, formatReadableTimestamp(page.lastChecked, context)))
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

@Composable
fun PageDiffSheetContent(
    page: WebPage,
    content: WebPageContent?,
    latestSnapshotTimestamp: Long? = null,
    isRefreshing: Boolean,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onRefresh: (WebPage) -> Unit,
    onOpenAnalytics: (() -> Unit)? = null,
    onShowPriceAnalytics: (() -> Unit)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onToggleActive: ((WebPage) -> Unit)? = null,
    onTogglePin: ((WebPage) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: ((WebPage) -> Unit)? = null,
    onIgnoreFragment: ((WebPage, String) -> Unit)? = null,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    val couldNotOpenShareMsg = stringResource(R.string.share_could_not_open)
    val textCopiedMsg = stringResource(R.string.toast_text_copied)
    val activeColor = MutateStatusColors.active()

    var localIgnoredPhrases by remember(page.id, page.ignoreSelector) { mutableStateOf(emptySet<String>()) }

    val totalContentLen = (content?.oldContent?.length ?: 0) + (content?.lastContent?.length ?: 0)
    val diffBundle by produceState(
        initialValue = if (totalContentLen <= 12_000) {
            val d = generateDiff(page, content)
            val f = if (content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()) {
                WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
            } else emptyList()
            d to f
        } else {
            DiffResult(emptyList(), emptyList(), isUnchanged = false, isFirstRun = false) to emptyList()
        },
        key1 = page,
        key2 = content,
        key3 = resources
    ) {
        if (totalContentLen > 12_000) {
            value = withContext(Dispatchers.Default) {
                val d = generateDiff(page, content)
                val f = if (content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()) {
                    WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
                } else emptyList()
                d to f
            }
        } else {
            val d = generateDiff(page, content)
            val f = if (content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()) {
                WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
            } else emptyList()
            value = d to f
        }
    }
    val rawDiffResult = diffBundle.first
    val firedTriggers = diffBundle.second

    val diffResult = remember(rawDiffResult, localIgnoredPhrases) {
        if (localIgnoredPhrases.isEmpty()) {
            rawDiffResult
        } else {
            val filteredAdded = rawDiffResult.added.filterNot { item ->
                localIgnoredPhrases.any { phrase -> item.contains(phrase, ignoreCase = true) }
            }
            val filteredRemoved = rawDiffResult.removed.filterNot { item ->
                localIgnoredPhrases.any { phrase -> item.contains(phrase, ignoreCase = true) }
            }
            rawDiffResult.copy(
                added = filteredAdded,
                removed = filteredRemoved,
                isUnchanged = filteredAdded.isEmpty() && filteredRemoved.isEmpty()
            )
        }
    }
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

    val totalChangesCount = diffResult.added.size + diffResult.removed.size
    val currentChangeIndex by remember(changesListState, diffResult, totalChangesCount) {
        derivedStateOf {
            if (totalChangesCount <= 1) 0
            else if (!changesListState.canScrollForward) totalChangesCount - 1
            else {
                val visible = changesListState.layoutInfo.visibleItemsInfo
                val changeItem = visible.firstOrNull {
                    it.key.toString().startsWith("added_") || it.key.toString().startsWith("removed_")
                }
                if (changeItem != null) {
                    val key = changeItem.key.toString()
                    if (key.startsWith("added_")) {
                        key.removePrefix("added_").toIntOrNull() ?: 0
                    } else if (key.startsWith("removed_")) {
                        val rIdx = key.removePrefix("removed_").toIntOrNull() ?: 0
                        (diffResult.added.size + rIdx).coerceIn(0, totalChangesCount - 1)
                    } else 0
                } else 0
            }
        }
    }

    val totalNewCount = diffResult.added.size

    val navBarPadding = rememberStableNavBarBottomPadding()
    val effectiveBottomPadding = bottomPadding ?: navBarPadding
    val sheetBgColor = surfaceBackgroundColor ?: MutateSheetDefaults.containerColor()

    ProvideMutateTextToolbar {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
        ) {
            val isCompactHeight = maxHeight < 520.dp
            val maxInfoPanelHeight = (maxHeight * 0.40f).coerceIn(140.dp, 280.dp)
            val headerOffset = if (isCompactHeight) 1 else 0
            val currentNewIndex by remember(newOnlyListState, totalNewCount, headerOffset) {
                derivedStateOf {
                    if (totalNewCount <= 1) 0
                    else if (!newOnlyListState.canScrollForward) totalNewCount - 1
                    else (newOnlyListState.firstVisibleItemIndex - headerOffset).coerceIn(0, totalNewCount - 1)
                }
            }

            val topControlsBlock: @Composable () -> Unit = {
                SiteDetailTopControls(
                    page = page,
                    content = content,
                    latestSnapshotTimestamp = latestSnapshotTimestamp,
                    subtitleText = headerSubtitleText,
                    subtitleColor = headerSubtitleColor,
                    secondarySubtitleText = headerSecondarySubtitleText,
                    secondarySubtitleColor = headerSecondarySubtitleColor,
                    isSubtitleHighlighted = statusDisplay.primaryTone != PageStatusTone.NORMAL,
                    isRefreshing = isRefreshing,
                    isPriceTracking = isPriceTracking,
                    diffResultOverride = diffResult,
                    firedTriggersOverride = firedTriggers,
                    ruleHealth = ruleHealth,
                    onRefresh = onRefresh,
                    shareLabel = stringResource(R.string.action_share_changes),
                    onShare = {
                        shareDiffReport(
                            context = context,
                            page = page,
                            diff = diffResult,
                            changeTimestamp = latestSnapshotTimestamp,
                            onError = { snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR) }
                        )
                    },
                    onTogglePin = onTogglePin,
                    onToggleActive = onToggleActive,
                    onOpenAnalytics = onOpenAnalytics,
                    onOpenHistory = onOpenHistory,
                    onShowPriceAnalytics = onShowPriceAnalytics,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    compactHeader = isCompactHeight,
                    maxInfoPanelHeight = maxInfoPanelHeight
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
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(modifier = Modifier.height(2.dp))
                        topControlsBlock()
                        MutateEmptyStatePlaceholder(
                            icon = icon,
                            title = title,
                            subtitle = subtitle,
                            topPadding = 28.dp
                        )
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                } else {
                    MutateEmptyStatePlaceholder(
                        icon = icon,
                        title = title,
                        subtitle = subtitle
                    )
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // ==========================================
                // PINNED HEADER & CONTROLS
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = if (isCompactHeight) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isCompactHeight) {
                        topControlsBlock()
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
                        height = if (isCompactHeight) 34.dp else MutateDimens.controlHeight
                    )
                }

                // ==========================================
                // CONTENT CONTAINER WITH FADING EDGE & JUMP CONTROLS
                // ==========================================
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
                                sizeTransform = SizeTransform(clip = false)
                            )
                        },
                        label = "inspectorTabTransition"
                    ) { activeTab ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (activeTab) {
                                0 -> {
                                    if (currentText.isBlank()) {
                                        val emptyCopy = resolveEmptyContentCopy(page, ruleHealth)
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.Description,
                                            title = emptyCopy.first,
                                            subtitle = emptyCopy.second
                                        )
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
                                        LazyColumn(
                                            state = changesListState,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 20.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (isCompactHeight) {
                                                item(key = "compact_top_controls") {
                                                    Box(modifier = Modifier.padding(top = 2.dp)) {
                                                        topControlsBlock()
                                                    }
                                                }
                                            }
                                            if (diffResult.added.isNotEmpty()) {
                                    item(key = "header_added") {
                                        Text(
                                            text = stringResource(R.string.history_added_title, diffResult.added.size),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                        )
                                    }

                                                itemsIndexed(diffResult.added, key = { index, _ -> "added_$index" }) { _, itemText ->
                                                    Surface(
                                                        shape = MutateShapes.large,
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = null,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(MutateShapes.large)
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
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontSize = 13.5.sp,
                                                        lineHeight = 20.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (diffResult.removed.isNotEmpty()) {
                                    item(key = "header_removed") {
                                        Text(
                                            text = stringResource(R.string.history_removed_title, diffResult.removed.size),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                                        )
                                    }

                                    itemsIndexed(diffResult.removed, key = { index, _ -> "removed_$index" }) { _, itemText ->
                                        Surface(
                                            shape = MutateShapes.large,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(MutateShapes.large)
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
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontSize = 13.5.sp,
                                                        lineHeight = 20.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "bottom_spacer") {
                                    Spacer(modifier = Modifier.height(72.dp))
                                }
                            }

                                        val addedHeaderCount = if (diffResult.added.isNotEmpty()) 1 else 0
                                        MutateJumpNavigatorPill(
                                            currentIndex = currentChangeIndex,
                                            totalCount = totalChangesCount,
                                            onPrevious = {
                                                val targetChange = (currentChangeIndex - 1).coerceAtLeast(0)
                                                val targetScrollItem = if (targetChange < diffResult.added.size) {
                                                    targetChange + 1 + headerOffset
                                                } else {
                                                    targetChange + addedHeaderCount + 1 + headerOffset
                                                }
                                                coroutineScope.launch {
                                                    changesListState.animateScrollToItem(targetScrollItem.coerceAtLeast(headerOffset))
                                                }
                                            },
                                            onNext = {
                                                val targetChange = (currentChangeIndex + 1).coerceAtMost(totalChangesCount - 1)
                                                val targetScrollItem = if (targetChange < diffResult.added.size) {
                                                    targetChange + 1 + headerOffset
                                                } else {
                                                    targetChange + addedHeaderCount + 1 + headerOffset
                                                }
                                                coroutineScope.launch {
                                                    changesListState.animateScrollToItem(targetScrollItem.coerceAtMost(changesListState.layoutInfo.totalItemsCount - 1))
                                                }
                                            },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 18.dp, bottom = 24.dp)
                            )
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
                                    } else if (diffResult.added.isEmpty()) {
                                        CompactOrPinnedEmptyState(
                                            icon = Icons.Outlined.AddCircleOutline,
                                            title = stringResource(R.string.diff_empty_new_title),
                                            subtitle = stringResource(R.string.diff_empty_new_desc)
                                        )
                                    } else {
                                        LazyColumn(
                                            state = newOnlyListState,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 20.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (isCompactHeight) {
                                                item(key = "compact_top_controls") {
                                                    Box(modifier = Modifier.padding(top = 2.dp)) {
                                                        topControlsBlock()
                                                    }
                                                }
                                            }
                                            itemsIndexed(diffResult.added, key = { index, _ -> "new_$index" }) { _, itemText ->
                                                val matchedKw = keywordsList.firstOrNull { itemText.contains(it, ignoreCase = true) }
                                                val hasPrice = isPriceTracking && WebPageContentFetcher.extractPrice(itemText) != null

                                                Surface(
                                                    shape = MutateShapes.large,
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = null,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(MutateShapes.large)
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
                                        Column(modifier = Modifier.padding(18.dp)) {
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
                                                                    text = "${stringResource(R.string.tag_keyword)} $matchedKw",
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
                                                                    text = stringResource(R.string.tag_price),
                                                                    fontSize = 11.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = activeColor
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            SelectionContainer {
                                                Text(
                                                    text = itemText,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 21.sp,
                                                    fontWeight = if (matchedKw != null) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }

                                            if (onIgnoreFragment != null) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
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
                                                            text = stringResource(R.string.action_do_not_track),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Spacer(modifier = Modifier.height(72.dp))
                                }
                            }

                                        MutateJumpNavigatorPill(
                                            currentIndex = currentNewIndex,
                                            totalCount = totalNewCount,
                                            onPrevious = {
                                                coroutineScope.launch {
                                                    newOnlyListState.animateScrollToItem((currentNewIndex - 1 + headerOffset).coerceAtLeast(headerOffset))
                                                }
                                            },
                                            onNext = {
                                                coroutineScope.launch {
                                                    newOnlyListState.animateScrollToItem((currentNewIndex + 1 + headerOffset).coerceAtMost(totalNewCount - 1 + headerOffset))
                                                }
                                            },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 18.dp, bottom = 24.dp)
                            )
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
                                                .fillMaxSize()
                                                .verticalScroll(fullPageScrollState)
                                                .padding(horizontal = 20.dp)
                                                .padding(top = 4.dp, bottom = 84.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (isCompactHeight) {
                                                topControlsBlock()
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

                                            FilledTonalButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    @Suppress("UsePropertyAccessSyntax")
                                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Extracted Content", currentText))
                                                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                                        snackbarState?.showMessage(textCopiedMsg)
                                                    }
                                                },
                                                shapes = ButtonDefaults.shapes(),
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.action_copy),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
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
                                                        lineHeight = 22.sp,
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
