package com.serhiizbarazkyi.mutate.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.IgnoreRulesInspectionResult
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.RuleCheckItem
import com.serhiizbarazkyi.mutate.TrackRulesInspectionResult
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.data.NetworkError
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateJumpNavigatorPill
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.ui.theme.ProvideMutateTextToolbar
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.mutateCardExpandTransition
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteTrackFilterSheet(
    initialCss: String,
    pendingPickedSelector: String? = null,
    onConsumePickedSelector: () -> Unit = {},
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String, cssSelector: String) -> WebPage,
    onRequestVisualPicker: (url: String, title: String, currentInput: String) -> Unit,
    onApplyAndDismiss: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = LocalMutateSnackbarState.current
    val filterTrackTitle = stringResource(R.string.label_filter_track)
    val textCopiedMsg = stringResource(R.string.toast_text_copied)

    var rulesList by rememberSaveable {
        mutableStateOf(WebPageContentFetcher.parseTrackSelectors(initialCss))
    }
    var newRuleInput by rememberSaveable { mutableStateOf("") }
    var expandedRule by rememberSaveable { mutableStateOf<String?>(null) }

    var isInlineTesting by remember { mutableStateOf(false) }
    var inspectionResultsByRule by remember { mutableStateOf<Map<String, RuleCheckItem>>(emptyMap()) }
    var fullPagePreview by remember { mutableStateOf<String?>(null) }
    var fullPageTitle by remember { mutableStateOf<String?>(null) }
    var inlineTestErrorText by remember { mutableStateOf<String?>(null) }
    var inlineTestLatency by remember { mutableLongStateOf(0L) }

    val listState = rememberLazyListState()
    val navBarPadding = rememberStableNavBarBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)
    val sheetBgColor = MutateSheetDefaults.containerColor()

    fun commitPendingInput(): List<String> {
        val pending = WebPageContentFetcher.parseTrackSelectors(newRuleInput)
        if (pending.isEmpty()) return rulesList
        val updated = (rulesList + pending).distinct()
        rulesList = updated
        newRuleInput = ""
        fullPagePreview = null
        fullPageTitle = null
        inlineTestErrorText = null
        return updated
    }

    LaunchedEffect(pendingPickedSelector) {
        if (pendingPickedSelector != null) {
            val pickedRules = WebPageContentFetcher.parseTrackSelectors(pendingPickedSelector)
            if (pickedRules.isNotEmpty()) {
                rulesList = (rulesList + pickedRules).distinct()
                fullPagePreview = null
                fullPageTitle = null
                inlineTestErrorText = null
            }
            onConsumePickedSelector()
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    val allRulesTested = rulesList.isNotEmpty() && rulesList.all { it in inspectionResultsByRule }
    val matchedRulesCount = remember(rulesList, inspectionResultsByRule) {
        rulesList.count { (inspectionResultsByRule[it]?.matchCount ?: 0) > 0 }
    }
    val hasActiveCheckResults = allRulesTested || (rulesList.isEmpty() && fullPagePreview != null)
    val hasListContent = rulesList.isNotEmpty() || fullPagePreview != null || inlineTestErrorText != null
    val canScrollList by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    val showBottomFade by remember(listState) {
        derivedStateOf { listState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 64.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "trackSheetBottomFadeLength"
    )
    val showJumpPill = rulesList.size > 1 && canScrollList

    MutateModalBottomSheet(
        onDismissRequest = {
            val finalRules = commitPendingInput()
            onApplyAndDismiss(finalRules.joinToString("\n"))
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Measure full sheet height before IME padding so keyboard opening never flips isCompactHeight
            val sheetMaxWidth = maxWidth
            val isCompactHeight = maxHeight < 520.dp
            val headerOffset = if (isCompactHeight) 1 else 0

            val controlsBlock: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MutateTextField(
                        value = newRuleInput,
                        onValueChange = { input ->
                            if (input.contains('\n')) {
                                val pastedRules = WebPageContentFetcher.parseTrackSelectors(input)
                                if (pastedRules.isNotEmpty()) {
                                    rulesList = (rulesList + pastedRules).distinct()
                                    fullPagePreview = null
                                    fullPageTitle = null
                                    inlineTestErrorText = null
                                }
                                newRuleInput = ""
                            } else {
                                newRuleInput = input
                            }
                        },
                        label = stringResource(R.string.label_track_field),
                        showLabelAbove = true,
                        trailingIcon = if (newRuleInput.isNotBlank()) {
                            {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        commitPendingInput()
                                        focusManager.clearFocus()
                                    },
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.action_add),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newRuleInput.isNotBlank()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    commitPendingInput()
                                }
                                focusManager.clearFocus()
                            }
                        ),
                        focusRequester = inputFocusRequester,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FilterRuleActionRow(
                        sheetMaxWidth = sheetMaxWidth,
                        isCompactHeight = isCompactHeight,
                        isPickPrimary = rulesList.isEmpty() && fullPagePreview == null,
                        isCheckActive = hasActiveCheckResults,
                        isCheckTonal = rulesList.isNotEmpty() && !allRulesTested,
                        isLoading = isInlineTesting,
                        onPickClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            val currentRules = commitPendingInput()
                            val formattedUrl = onRequireValidUrl()
                            if (formattedUrl != null) {
                                onRequestVisualPicker(
                                    formattedUrl,
                                    filterTrackTitle,
                                    currentRules.joinToString("\n")
                                )
                            }
                        },
                        onCheckClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            val currentRules = commitPendingInput()
                            val formattedUrl = onRequireValidUrl()
                            if (formattedUrl != null && !isInlineTesting) {
                                onRunWithLocalNetwork(formattedUrl) {
                                    coroutineScope.launch {
                                        isInlineTesting = true
                                        inlineTestErrorText = null
                                        val startTime = System.currentTimeMillis()
                                        val testPage = onBuildTestPage(formattedUrl, "")
                                        val result = try {
                                            WebPageContentFetcher.inspectTrackRules(
                                                page = testPage,
                                                rulesText = currentRules.joinToString("\n"),
                                                context = context
                                            )
                                        } catch (e: Exception) {
                                            TrackRulesInspectionResult(
                                                items = emptyList(),
                                                error = NetworkError.fromThrowable(
                                                    e,
                                                    formattedUrl,
                                                    context
                                                )
                                            )
                                        }
                                        inlineTestLatency = System.currentTimeMillis() - startTime
                                        if (result.error != null) {
                                            inlineTestErrorText = result.error.localizedMessage(resources)
                                        } else if (currentRules.isEmpty()) {
                                            fullPagePreview = result.fullPagePreview.orEmpty()
                                            fullPageTitle = result.pageTitle
                                        } else {
                                            fullPagePreview = null
                                            fullPageTitle = null
                                            inspectionResultsByRule = result.items.associateBy { it.rule }
                                        }
                                        isInlineTesting = false
                                    }
                                }
                            }
                        }
                    )
                }
            }

            val rulesBodyContent: @Composable () -> Unit = {
                Box(modifier = Modifier.fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MutateDimens.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isCompactHeight) {
                            item(key = "compact_top_controls") {
                                Box(modifier = Modifier.padding(top = 2.dp)) {
                                    controlsBlock()
                                }
                            }
                        }

                        if (inlineTestErrorText != null) {
                            item(key = "error_card") {
                                FilterErrorCard(errorText = inlineTestErrorText.orEmpty())
                            }
                        }

                        if (rulesList.isEmpty() && fullPagePreview != null) {
                            item(key = "full_page_preview_card") {
                                Surface(
                                    shape = MutateShapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.track_full_page_card_title) +
                                                    " • $inlineTestLatency " + stringResource(R.string.ms_unit),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MutateStatusColors.active()
                                        )
                                        if (!fullPageTitle.isNullOrBlank()) {
                                            Text(
                                                text = stringResource(R.string.label_site_name) + ": $fullPageTitle",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        val previewText = fullPagePreview.orEmpty()
                                        if (previewText.isBlank()) {
                                            Text(
                                                text = stringResource(R.string.extraction_full_page_empty),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        } else {
                                            SelectionContainer {
                                                Text(
                                                    text = previewText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 21.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 12,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (rulesList.isNotEmpty()) {
                            item(key = "rules_section_header") {
                                FilterRulesSectionHeader(
                                    rulesCount = rulesList.size,
                                    allRulesTested = allRulesTested,
                                    matchedRulesCount = matchedRulesCount,
                                    latencyMs = inlineTestLatency,
                                    onClearAll = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        rulesList = emptyList()
                                        inspectionResultsByRule = emptyMap()
                                        fullPagePreview = null
                                        fullPageTitle = null
                                        inlineTestErrorText = null
                                        expandedRule = null
                                    }
                                )
                            }

                            itemsIndexed(rulesList, key = { _, rule -> rule }) { index, rule ->
                                val checkItem = inspectionResultsByRule[rule]
                                val isExpanded = expandedRule == rule
                                FilterRuleCard(
                                    index = index,
                                    rule = rule,
                                    checkItem = checkItem,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        focusManager.clearFocus()
                                        expandedRule = if (isExpanded) null else rule
                                    },
                                    onEdit = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        newRuleInput = rule
                                        rulesList = rulesList - rule
                                        inspectionResultsByRule = inspectionResultsByRule - rule
                                        if (expandedRule == rule) expandedRule = null
                                        coroutineScope.launch {
                                            if (isCompactHeight) {
                                                listState.animateScrollToItem(0)
                                            }
                                            try {
                                                inputFocusRequester.requestFocus()
                                            } catch (_: Exception) {}
                                            keyboardController?.show()
                                        }
                                    },
                                    onCopy = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        @Suppress("UsePropertyAccessSyntax")
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("TrackRule", rule))
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                            snackbarState?.showMessage(textCopiedMsg)
                                        }
                                    },
                                    onRemove = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        rulesList = rulesList - rule
                                        inspectionResultsByRule = inspectionResultsByRule - rule
                                        if (expandedRule == rule) expandedRule = null
                                    }
                                )
                            }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(
                                modifier = Modifier.height(
                                    if (showJumpPill) 72.dp else MutateSheetDefaults.bottomPadding
                                )
                            )
                        }
                    }

                    if (showJumpPill) {
                        val firstRuleItemOffset = headerOffset + (if (inlineTestErrorText != null) 1 else 0) + 1
                        val currentRuleIndex by remember(listState, rulesList, firstRuleItemOffset) {
                            derivedStateOf {
                                if (rulesList.isEmpty()) 0
                                else if (!listState.canScrollForward) rulesList.size - 1
                                else (listState.firstVisibleItemIndex - firstRuleItemOffset).coerceIn(0, rulesList.size - 1)
                            }
                        }

                        MutateJumpNavigatorPill(
                            currentIndex = currentRuleIndex,
                            totalCount = rulesList.size,
                            onPrevious = {
                                coroutineScope.launch {
                                    val target = (currentRuleIndex - 1 + firstRuleItemOffset).coerceAtLeast(firstRuleItemOffset)
                                    listState.animateScrollToItem(target)
                                }
                            },
                            onNext = {
                                coroutineScope.launch {
                                    val target = (currentRuleIndex + 1 + firstRuleItemOffset).coerceAtMost(rulesList.size - 1 + firstRuleItemOffset)
                                    listState.animateScrollToItem(target)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = MutateDimens.screenHorizontal, bottom = 24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            bottom = when {
                                isCompactHeight -> 6.dp
                                hasListContent -> 10.dp
                                else -> 0.dp
                            }
                        )
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.label_filter_track),
                        subtitle = stringResource(R.string.filter_track_sheet_hint),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    )
                    if (!isCompactHeight) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal)) {
                            controlsBlock()
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding)
                        .animateContentSize(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                        )
                        .bottomFadingEdge(
                            bottomFadeLength = bottomFadeLength,
                            backgroundColor = sheetBgColor
                        )
                ) {
                    if (!isCompactHeight && !hasListContent) {
                        Spacer(modifier = Modifier.height(MutateSheetDefaults.bottomPadding))
                    } else if (isCompactHeight) {
                        rulesBodyContent()
                    } else {
                        ProvideMutateTextToolbar(modifier = Modifier.fillMaxWidth()) {
                            rulesBodyContent()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteIgnoreFilterSheet(
    initialIgnore: String,
    pendingPickedSelector: String? = null,
    onConsumePickedSelector: () -> Unit = {},
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String, cssSelector: String) -> WebPage,
    onRequestVisualPicker: (url: String, title: String, currentInput: String) -> Unit,
    onShowError: (Int) -> Unit,
    onApplyAndDismiss: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = LocalMutateSnackbarState.current
    val filterIgnoreTitle = stringResource(R.string.label_filter_ignore)
    val textCopiedMsg = stringResource(R.string.toast_text_copied)

    var rulesList by rememberSaveable {
        mutableStateOf(
            initialIgnore.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
        )
    }
    var newRuleInput by rememberSaveable { mutableStateOf("") }
    var expandedRule by rememberSaveable { mutableStateOf<String?>(null) }

    var isInlineTesting by remember { mutableStateOf(false) }
    var inspectionResultsByRule by remember { mutableStateOf<Map<String, RuleCheckItem>>(emptyMap()) }
    var inlineTestErrorText by remember { mutableStateOf<String?>(null) }
    var inlineTestLatency by remember { mutableLongStateOf(0L) }

    val listState = rememberLazyListState()
    val navBarPadding = rememberStableNavBarBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)
    val sheetBgColor = MutateSheetDefaults.containerColor()

    fun commitPendingInput(): List<String> {
        val pending = newRuleInput.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (pending.isEmpty()) return rulesList
        val updated = (rulesList + pending).distinct()
        rulesList = updated
        newRuleInput = ""
        inlineTestErrorText = null
        return updated
    }

    LaunchedEffect(pendingPickedSelector) {
        if (pendingPickedSelector != null) {
            val pickedRules = pendingPickedSelector.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
            if (pickedRules.isNotEmpty()) {
                rulesList = (rulesList + pickedRules).distinct()
                inlineTestErrorText = null
            }
            onConsumePickedSelector()
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    val allRulesTested = rulesList.isNotEmpty() && rulesList.all { it in inspectionResultsByRule }
    val matchedRulesCount = remember(rulesList, inspectionResultsByRule) {
        rulesList.count { (inspectionResultsByRule[it]?.matchCount ?: 0) > 0 }
    }
    val hasListContent = rulesList.isNotEmpty() || inlineTestErrorText != null
    val canScrollList by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    val showBottomFade by remember(listState) {
        derivedStateOf { listState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 64.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ignoreSheetBottomFadeLength"
    )
    val showJumpPill = rulesList.size > 1 && canScrollList

    MutateModalBottomSheet(
        onDismissRequest = {
            val finalRules = commitPendingInput()
            onApplyAndDismiss(finalRules.joinToString("\n"))
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Measure full sheet height before IME padding so keyboard opening never flips isCompactHeight
            val sheetMaxWidth = maxWidth
            val isCompactHeight = maxHeight < 520.dp
            val headerOffset = if (isCompactHeight) 1 else 0

            val controlsBlock: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MutateTextField(
                        value = newRuleInput,
                        onValueChange = { input ->
                            if (input.contains('\n')) {
                                val pastedLines = input.lines()
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                if (pastedLines.isNotEmpty()) {
                                    rulesList = (rulesList + pastedLines).distinct()
                                    inlineTestErrorText = null
                                }
                                newRuleInput = ""
                            } else {
                                newRuleInput = input
                            }
                        },
                        label = stringResource(R.string.label_ignore_field),
                        showLabelAbove = true,
                        trailingIcon = if (newRuleInput.isNotBlank()) {
                            {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        commitPendingInput()
                                        focusManager.clearFocus()
                                    },
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.action_add),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newRuleInput.isNotBlank()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    commitPendingInput()
                                }
                                focusManager.clearFocus()
                            }
                        ),
                        focusRequester = inputFocusRequester,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FilterRuleActionRow(
                        sheetMaxWidth = sheetMaxWidth,
                        isCompactHeight = isCompactHeight,
                        isPickPrimary = rulesList.isEmpty(),
                        isCheckActive = allRulesTested,
                        isCheckTonal = rulesList.isNotEmpty() && !allRulesTested,
                        isLoading = isInlineTesting,
                        onPickClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            val currentRules = commitPendingInput()
                            val formattedUrl = onRequireValidUrl()
                            if (formattedUrl != null) {
                                onRequestVisualPicker(
                                    formattedUrl,
                                    filterIgnoreTitle,
                                    currentRules.joinToString("\n")
                                )
                            }
                        },
                        onCheckClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            val currentRules = commitPendingInput()
                            val formattedUrl = onRequireValidUrl()
                            if (formattedUrl != null) {
                                if (currentRules.isEmpty()) {
                                    onShowError(R.string.error_ignore_rule_required)
                                } else if (!isInlineTesting) {
                                    onRunWithLocalNetwork(formattedUrl) {
                                        coroutineScope.launch {
                                            isInlineTesting = true
                                            inlineTestErrorText = null
                                            val startTime = System.currentTimeMillis()
                                            val testPage = onBuildTestPage(formattedUrl, "")
                                            val result = try {
                                                WebPageContentFetcher.inspectIgnoreRules(
                                                    page = testPage,
                                                    rulesText = currentRules.joinToString("\n"),
                                                    context = context
                                                )
                                            } catch (e: Exception) {
                                                IgnoreRulesInspectionResult(
                                                    items = emptyList(),
                                                    error = NetworkError.fromThrowable(
                                                        e,
                                                        formattedUrl,
                                                        context
                                                    )
                                                )
                                            }
                                            inlineTestLatency = System.currentTimeMillis() - startTime
                                            if (result.error != null) {
                                                inlineTestErrorText = result.error.localizedMessage(resources)
                                            } else {
                                                inspectionResultsByRule = result.items.associateBy { it.rule }
                                            }
                                            isInlineTesting = false
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }

            val rulesBodyContent: @Composable () -> Unit = {
                Box(modifier = Modifier.fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MutateDimens.screenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isCompactHeight) {
                            item(key = "compact_top_controls") {
                                Box(modifier = Modifier.padding(top = 2.dp)) {
                                    controlsBlock()
                                }
                            }
                        }

                        if (inlineTestErrorText != null) {
                            item(key = "error_card") {
                                FilterErrorCard(errorText = inlineTestErrorText.orEmpty())
                            }
                        }

                        if (rulesList.isNotEmpty()) {
                            item(key = "rules_section_header") {
                                FilterRulesSectionHeader(
                                    rulesCount = rulesList.size,
                                    allRulesTested = allRulesTested,
                                    matchedRulesCount = matchedRulesCount,
                                    latencyMs = inlineTestLatency,
                                    onClearAll = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        rulesList = emptyList()
                                        inspectionResultsByRule = emptyMap()
                                        inlineTestErrorText = null
                                        expandedRule = null
                                    }
                                )
                            }

                            itemsIndexed(rulesList, key = { _, rule -> rule }) { index, rule ->
                                val checkItem = inspectionResultsByRule[rule]
                                val isExpanded = expandedRule == rule
                                FilterRuleCard(
                                    index = index,
                                    rule = rule,
                                    checkItem = checkItem,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        focusManager.clearFocus()
                                        expandedRule = if (isExpanded) null else rule
                                    },
                                    onEdit = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        newRuleInput = rule
                                        rulesList = rulesList - rule
                                        inspectionResultsByRule = inspectionResultsByRule - rule
                                        if (expandedRule == rule) expandedRule = null
                                        coroutineScope.launch {
                                            if (isCompactHeight) {
                                                listState.animateScrollToItem(0)
                                            }
                                            try {
                                                inputFocusRequester.requestFocus()
                                            } catch (_: Exception) {}
                                            keyboardController?.show()
                                        }
                                    },
                                    onCopy = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        @Suppress("UsePropertyAccessSyntax")
                                        clipboard?.setPrimaryClip(
                                            ClipData.newPlainText(
                                                "IgnoreRule",
                                                WebPageContentFetcher.stripTextIgnorePrefix(rule)
                                            )
                                        )
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                            snackbarState?.showMessage(textCopiedMsg)
                                        }
                                    },
                                    onRemove = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        rulesList = rulesList - rule
                                        inspectionResultsByRule = inspectionResultsByRule - rule
                                        if (expandedRule == rule) expandedRule = null
                                    }
                                )
                            }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(
                                modifier = Modifier.height(
                                    if (showJumpPill) 72.dp else MutateSheetDefaults.bottomPadding
                                )
                            )
                        }
                    }

                    if (showJumpPill) {
                        val firstRuleItemOffset = headerOffset + (if (inlineTestErrorText != null) 1 else 0) + 1
                        val currentRuleIndex by remember(listState, rulesList, firstRuleItemOffset) {
                            derivedStateOf {
                                if (rulesList.isEmpty()) 0
                                else if (!listState.canScrollForward) rulesList.size - 1
                                else (listState.firstVisibleItemIndex - firstRuleItemOffset).coerceIn(0, rulesList.size - 1)
                            }
                        }

                        MutateJumpNavigatorPill(
                            currentIndex = currentRuleIndex,
                            totalCount = rulesList.size,
                            onPrevious = {
                                coroutineScope.launch {
                                    val target = (currentRuleIndex - 1 + firstRuleItemOffset).coerceAtLeast(firstRuleItemOffset)
                                    listState.animateScrollToItem(target)
                                }
                            },
                            onNext = {
                                coroutineScope.launch {
                                    val target = (currentRuleIndex + 1 + firstRuleItemOffset).coerceAtMost(rulesList.size - 1 + firstRuleItemOffset)
                                    listState.animateScrollToItem(target)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = MutateDimens.screenHorizontal, bottom = 24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            bottom = when {
                                isCompactHeight -> 6.dp
                                hasListContent -> 10.dp
                                else -> 0.dp
                            }
                        )
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.label_filter_ignore),
                        subtitle = stringResource(R.string.filter_ignore_sheet_hint),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    )
                    if (!isCompactHeight) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal)) {
                            controlsBlock()
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding)
                        .animateContentSize(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                        )
                        .bottomFadingEdge(
                            bottomFadeLength = bottomFadeLength,
                            backgroundColor = sheetBgColor
                        )
                ) {
                    if (!isCompactHeight && !hasListContent) {
                        Spacer(modifier = Modifier.height(MutateSheetDefaults.bottomPadding))
                    } else if (isCompactHeight) {
                        rulesBodyContent()
                    } else {
                        ProvideMutateTextToolbar(modifier = Modifier.fillMaxWidth()) {
                            rulesBodyContent()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilterRuleActionRow(
    sheetMaxWidth: androidx.compose.ui.unit.Dp,
    isCompactHeight: Boolean,
    isPickPrimary: Boolean,
    isCheckActive: Boolean,
    isCheckTonal: Boolean,
    isLoading: Boolean,
    onPickClick: () -> Unit,
    onCheckClick: () -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val motionScheme = MaterialTheme.motionScheme

    val pickLabel = stringResource(R.string.action_pick_on_site)
    val checkLabel = stringResource(R.string.action_refresh)
    val pickInteraction = remember { MutableInteractionSource() }
    val checkInteraction = remember { MutableInteractionSource() }
    val actionHeight = if (isCompactHeight) 40.dp else MutateDimens.actionButtonHeight

    val pickContainerColor by animateColorAsState(
        targetValue = if (isPickPrimary) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "filterPickContainerColor"
    )
    val pickContentColor by animateColorAsState(
        targetValue = if (isPickPrimary) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "filterPickContentColor"
    )

    val checkContainerColor by animateColorAsState(
        targetValue = when {
            isCheckActive -> MaterialTheme.colorScheme.primary
            isCheckTonal -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "filterCheckContainerColor"
    )
    val checkContentColor by animateColorAsState(
        targetValue = when {
            isCheckActive -> MaterialTheme.colorScheme.onPrimary
            isCheckTonal -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "filterCheckContentColor"
    )
    val neutralBorder = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    )

    val buttonLabelStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold
    )
    val buttonChromePx = with(density) { (17.dp + 6.dp + 24.dp + 4.dp).toPx() }
    val buttonGapPx = with(density) { 8.dp.toPx() }
    val pickTextWidthPx = remember(pickLabel, buttonLabelStyle, textMeasurer) {
        textMeasurer.measure(text = pickLabel, style = buttonLabelStyle, maxLines = 1)
            .size.width.toFloat()
    }
    val checkTextWidthPx = remember(checkLabel, buttonLabelStyle, textMeasurer) {
        textMeasurer.measure(text = checkLabel, style = buttonLabelStyle, maxLines = 1)
            .size.width.toFloat()
    }
    val pickNaturalPx = buttonChromePx + pickTextWidthPx
    val checkNaturalPx = buttonChromePx + checkTextWidthPx
    val availableControlsWidthPx = with(density) { (sheetMaxWidth - 32.dp).toPx() }
    val fitsInOneRow = (pickNaturalPx + checkNaturalPx + buttonGapPx) <= availableControlsWidthPx
    val extraEachPx = ((availableControlsWidthPx - pickNaturalPx - checkNaturalPx - buttonGapPx) / 2f)
        .coerceAtLeast(0f)
    val pickWeight = (pickNaturalPx + extraEachPx).coerceAtLeast(1f)
    val checkWeight = (checkNaturalPx + extraEachPx).coerceAtLeast(1f)

    val renderPickButton: @Composable (Modifier) -> Unit = { btnModifier ->
        Button(
            onClick = onPickClick,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.buttonColors(
                containerColor = pickContainerColor,
                contentColor = pickContentColor
            ),
            border = if (!isPickPrimary) neutralBorder else null,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = if (isPickPrimary) 2.dp else 0.dp
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            interactionSource = pickInteraction,
            modifier = btnModifier.height(actionHeight)
        ) {
            Icon(
                imageVector = Icons.Outlined.TouchApp,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = pickLabel,
                style = buttonLabelStyle,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    val renderCheckButton: @Composable (Modifier) -> Unit = { btnModifier ->
        Button(
            onClick = onCheckClick,
            enabled = !isLoading,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.buttonColors(
                containerColor = checkContainerColor,
                contentColor = checkContentColor,
                disabledContainerColor = checkContainerColor,
                disabledContentColor = checkContentColor
            ),
            border = if (!isCheckActive && !isCheckTonal) neutralBorder else null,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = if (isCheckActive) 2.dp else 0.dp
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            interactionSource = checkInteraction,
            modifier = btnModifier.height(actionHeight)
        ) {
            if (isLoading) {
                LoadingIndicator(
                    modifier = Modifier.size(17.dp),
                    color = checkContentColor
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = checkLabel,
                style = buttonLabelStyle,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (fitsInOneRow) {
        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            customItem(
                buttonGroupContent = {
                    renderPickButton(
                        Modifier
                            .weight(pickWeight)
                            .animateWidth(pickInteraction)
                    )
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(pickLabel) },
                        onClick = {
                            onPickClick()
                            menuState.dismiss()
                        }
                    )
                }
            )

            customItem(
                buttonGroupContent = {
                    renderCheckButton(
                        Modifier
                            .weight(checkWeight)
                            .animateWidth(checkInteraction)
                    )
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(checkLabel) },
                        enabled = !isLoading,
                        onClick = {
                            onCheckClick()
                            menuState.dismiss()
                        }
                    )
                }
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            renderPickButton(Modifier.fillMaxWidth())
            renderCheckButton(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun FilterRulesSectionHeader(
    rulesCount: Int,
    allRulesTested: Boolean,
    matchedRulesCount: Int,
    latencyMs: Long,
    onClearAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val headerText = if (allRulesTested) {
            stringResource(
                R.string.ignore_check_summary,
                matchedRulesCount,
                rulesCount
            ) + " • $latencyMs " + stringResource(R.string.ms_unit)
        } else {
            stringResource(R.string.ignore_rules_header, rulesCount)
        }
        val headerColor = when {
            !allRulesTested -> MaterialTheme.colorScheme.onSurface
            matchedRulesCount > 0 -> MutateStatusColors.active()
            else -> MaterialTheme.colorScheme.error
        }

        Text(
            text = headerText,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = headerColor
        )

        TextButton(
            onClick = onClearAll,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                .height(28.dp)
        ) {
            Text(
                text = stringResource(R.string.action_clear),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FilterErrorCard(errorText: String) {
    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.request_error),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun FilterRuleCard(
    index: Int,
    rule: String,
    checkItem: RuleCheckItem?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onRemove: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "filterRuleChevronRotation"
    )

    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MutateShapes.large)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                onClick = onToggleExpand
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            val displayRule = remember(rule) {
                WebPageContentFetcher.stripTextIgnorePrefix(rule)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "#${index + 1} • $displayRule",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp, end = 8.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (checkItem != null) {
                        val badgeText = when {
                            !checkItem.isCss &&
                                    WebPageContentFetcher.stripTextIgnorePrefix(checkItem.rule).length < 2 ->
                                stringResource(R.string.ignore_rule_phrase_too_short)
                            checkItem.matchCount <= 0 ->
                                stringResource(R.string.ignore_rule_not_found)
                            checkItem.isCss ->
                                pluralStringResource(
                                    R.plurals.plurals_ignore_css_blocks,
                                    checkItem.matchCount,
                                    checkItem.matchCount
                                )
                            else ->
                                pluralStringResource(
                                    R.plurals.plurals_ignore_phrase_count,
                                    checkItem.matchCount,
                                    checkItem.matchCount
                                )
                        }
                        val badgeColor = if (checkItem.matchCount > 0) {
                            MutateStatusColors.active()
                        } else {
                            MutateStatusColors.warning()
                        }

                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )

                    val deleteLabel = stringResource(R.string.action_delete)
                    MutateTooltipWrapper(tooltipText = deleteLabel) {
                        IconButton(
                            onClick = onRemove,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = deleteLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = isExpanded,
                transitionSpec = {
                    mutateCardExpandTransition(isExpanding = targetState)
                },
                label = "filterRuleCardExpand"
            ) { expanded ->
                if (!expanded) {
                    if (checkItem != null && checkItem.previewText.isNotBlank()) {
                        Text(
                            text = checkItem.previewText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (checkItem != null && checkItem.previewText.isNotBlank()) {
                            SelectionContainer {
                                Text(
                                    text = checkItem.previewText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 14.5.sp,
                                    lineHeight = 21.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        val editLabel = stringResource(R.string.action_edit)
                        val copyLabel = stringResource(R.string.action_copy)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MutateTooltipWrapper(tooltipText = editLabel) {
                                IconButton(
                                    onClick = onEdit,
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = editLabel,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            MutateTooltipWrapper(tooltipText = copyLabel) {
                                IconButton(
                                    onClick = onCopy,
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = copyLabel,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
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