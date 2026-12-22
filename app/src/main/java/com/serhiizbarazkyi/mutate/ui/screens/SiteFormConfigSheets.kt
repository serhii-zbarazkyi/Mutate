package com.serhiizbarazkyi.mutate.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NetworkCheck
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.FetchResult
import com.serhiizbarazkyi.mutate.IgnoreRulesInspectionResult
import com.serhiizbarazkyi.mutate.RuleCheckItem
import com.serhiizbarazkyi.mutate.TrackRulesInspectionResult
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.data.NetworkError
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateChipItem
import com.serhiizbarazkyi.mutate.ui.theme.MutateEmptyStatePlaceholder
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpressiveChipFlow
import com.serhiizbarazkyi.mutate.ui.theme.MutateIntervalSelectionBlock
import com.serhiizbarazkyi.mutate.ui.theme.MutateJumpNavigatorPill
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateScheduleDaysSelectionBlock
import com.serhiizbarazkyi.mutate.ui.theme.MutateSegmentedControl
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.ui.theme.mutateCardExpandTransition
import com.serhiizbarazkyi.mutate.ui.theme.MutateTimeRangeSelectionBlock
import com.serhiizbarazkyi.mutate.ui.theme.MutateUtilityActionButton
import com.serhiizbarazkyi.mutate.ui.theme.ProvideMutateTextToolbar
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetPinnedBody
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.isValidSiteUrlInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteGroupPickerSheet(
    existingCategories: List<String>,
    currentCategory: String,
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val generalCategoryText = stringResource(R.string.general_category)
    var isCreatingNewGroup by rememberSaveable { mutableStateOf(false) }
    var tempGroupInput by rememberSaveable { mutableStateOf("") }
    val isNewGroupActive = isCreatingNewGroup || tempGroupInput.isNotBlank()

    val allGroups = remember(existingCategories) {
        val list = mutableListOf("General")
        existingCategories.forEach { if (!it.equals("General", ignoreCase = true)) list.add(it) }
        list
    }

    fun applyNewGroupAndDismiss() {
        if (tempGroupInput.isNotBlank()) {
            val resolved = if (tempGroupInput.trim().equals(generalCategoryText, ignoreCase = true)) {
                "General"
            } else {
                tempGroupInput.trim()
            }
            onSelectCategory(resolved)
        }
        onDismiss()
    }

    MutateModalBottomSheet(onDismissRequest = { applyNewGroupAndDismiss() }) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.label_group),
            subtitle = stringResource(R.string.group_picker_hint),
            hasImeInput = true
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                val groupChipItems = allGroups.map { cat ->
                    val isGeneral = cat.equals("General", ignoreCase = true)
                    val displayName = if (isGeneral) generalCategoryText else cat
                    val isSelected = !isNewGroupActive && (
                            currentCategory.equals(cat, ignoreCase = true) ||
                                    (isGeneral && (currentCategory.isBlank() || currentCategory.equals("General", ignoreCase = true)))
                            )

                    MutateChipItem(
                        key = cat,
                        label = displayName,
                        selected = isSelected,
                        onClick = {
                            focusManager.clearFocus()
                            onSelectCategory(if (isGeneral) "General" else cat)
                            onDismiss()
                        }
                    )
                } + MutateChipItem(
                    key = Unit,
                    label = stringResource(R.string.label_new_group),
                    selected = isNewGroupActive,
                    icon = Icons.Default.Add,
                    iconOnly = true,
                    minWidth = 68.dp,
                    isTonal = true,
                    onClick = {
                        focusManager.clearFocus()
                        if (isNewGroupActive) {
                            isCreatingNewGroup = false
                            tempGroupInput = ""
                        } else {
                            isCreatingNewGroup = true
                        }
                    }
                )
                MutateExpressiveChipFlow(items = groupChipItems)

                AnimatedVisibility(
                    visible = isNewGroupActive,
                    enter = expandVertically(
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                    ) + fadeIn(
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                    ),
                    exit = shrinkVertically(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        MutateTextField(
                            value = tempGroupInput,
                            onValueChange = { tempGroupInput = it },
                            label = stringResource(R.string.label_group_name),
                            trailingIcon = if (tempGroupInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            tempGroupInput = ""
                                        },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_clear),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                focusManager.clearFocus()
                                applyNewGroupAndDismiss()
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteTagPickerSheet(
    selectedColorTag: Int,
    onTagSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.label_tag),
            subtitle = stringResource(R.string.tag_picker_hint)
        ) {

            val tagChipItems = SiteColorTag.entries.map { tag ->
                MutateChipItem(
                    key = tag.id,
                    label = stringResource(tag.labelRes),
                    selected = selectedColorTag == tag.id,
                    dotColor = tag.color.takeIf { tag != SiteColorTag.NONE },
                    hasOutlineDot = tag == SiteColorTag.NONE,
                    onClick = {
                        onTagSelected(tag.id)
                        onDismiss()
                    }
                )
            }
            MutateExpressiveChipFlow(
                items = tagChipItems,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteIntervalPickerSheet(
    selectedInterval: Long,
    isCustomInterval: Boolean,
    customIntervalInput: String,
    fallbackIntervalMin: Long,
    onApply: (intervalMin: Long, isCustom: Boolean, customInput: String) -> Unit,
    onDismiss: () -> Unit
) {
    var tempSelectedInterval by rememberSaveable { mutableStateOf<Long?>(if (isCustomInterval) -1L else selectedInterval) }
    var tempCustomMinutes by rememberSaveable { mutableStateOf(if (isCustomInterval) customIntervalInput else "") }

    fun applyCustomMinutesAndDismiss() {
        if (tempCustomMinutes.isNotBlank()) {
            val parsed = (tempCustomMinutes.toLongOrNull() ?: 15L).coerceAtLeast(15L)
            onApply(parsed, true, parsed.toString())
        } else if (tempSelectedInterval != null && tempSelectedInterval != -1L) {
            onApply(tempSelectedInterval!!.coerceAtLeast(15L), false, "")
        } else if (selectedInterval < 15L) {
            onApply(fallbackIntervalMin.coerceAtLeast(15L), isCustomInterval, customIntervalInput)
        }
        onDismiss()
    }

    MutateModalBottomSheet(onDismissRequest = { applyCustomMinutesAndDismiss() }) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.label_interval_short),
            subtitle = stringResource(R.string.interval_picker_hint),
            hasImeInput = true
        ) {

            MutateIntervalSelectionBlock(
                selectedInterval = tempSelectedInterval,
                customMinutesInput = tempCustomMinutes,
                onIntervalSelected = { tempSelectedInterval = it },
                onCustomMinutesChanged = { tempCustomMinutes = it },
                onPresetSelectedAndDismiss = {
                    if (tempSelectedInterval != null && tempSelectedInterval != -1L) {
                        onApply(tempSelectedInterval!!, false, "")
                        onDismiss()
                    }
                },
                onCustomDone = { applyCustomMinutesAndDismiss() },
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteCustomScheduleSheet(
    scheduleDays: Int,
    scheduleStartHour: Int,
    scheduleEndHour: Int,
    onScheduleDaysChanged: (Int) -> Unit,
    onStartHourChanged: (Int) -> Unit,
    onEndHourChanged: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.label_custom_schedule_short),
            subtitle = stringResource(R.string.custom_schedule_picker_hint)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_schedule_days),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 2.dp)
                    )

                    MutateScheduleDaysSelectionBlock(
                        selectedDaysMask = scheduleDays,
                        onSelectedDaysMaskChanged = onScheduleDaysChanged
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_schedule_hours),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 2.dp)
                    )

                    MutateTimeRangeSelectionBlock(
                        startHour = scheduleStartHour,
                        endHour = scheduleEndHour,
                        onStartHourChanged = onStartHourChanged,
                        onEndHourChanged = onEndHourChanged
                    )

                    AnimatedVisibility(
                        visible = scheduleStartHour == scheduleEndHour,
                        enter = expandVertically(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                        ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                        exit = shrinkVertically(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
                        ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                    ) {
                        Text(
                            text = stringResource(R.string.custom_schedule_zero_window_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutateStatusColors.warning(),
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteJsDelaySheet(
    jsRenderDelaySeconds: Int,
    onDelaySelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val delayOptions = listOf(
        0 to stringResource(R.string.js_delay_seconds, 1),
        3 to stringResource(R.string.js_delay_seconds, 3),
        5 to stringResource(R.string.js_delay_seconds, 5),
        10 to stringResource(R.string.js_delay_seconds, 10)
    )

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.label_js_render),
            subtitle = stringResource(R.string.js_delay_picker_hint)
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                MutateSegmentedControl(
                    items = delayOptions,
                    selectedItem = jsRenderDelaySeconds,
                    onItemSelected = { delaySec ->
                        onDelaySelected(delaySec)
                        onDismiss()
                    }
                )
            }
        }
    }
}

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

    MutateModalBottomSheet(
        onDismissRequest = {
            val finalRules = commitPendingInput()
            onApplyAndDismiss(finalRules.joinToString("\n"))
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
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
                        label = stringResource(R.string.label_css_track),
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocusRequester)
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
                val showEmptyState = rulesList.isEmpty() && fullPagePreview == null && inlineTestErrorText == null
                if (!isCompactHeight && showEmptyState) {
                    MutateEmptyStatePlaceholder(
                        icon = Icons.Outlined.TouchApp,
                        title = stringResource(R.string.track_empty_title),
                        subtitle = stringResource(R.string.track_empty_desc)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isCompactHeight) {
                            item(key = "compact_top_controls") {
                                Box(modifier = Modifier.padding(top = 2.dp)) {
                                    controlsBlock()
                                }
                            }
                            if (showEmptyState) {
                                item(key = "compact_empty_state") {
                                    MutateEmptyStatePlaceholder(
                                        icon = Icons.Outlined.TouchApp,
                                        title = stringResource(R.string.track_empty_title),
                                        subtitle = stringResource(R.string.track_empty_desc),
                                        topPadding = 24.dp
                                    )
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
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 20.sp,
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
                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    }

                    val canScrollList by remember(listState) {
                        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
                    }
                    if (rulesList.size > 1 && canScrollList) {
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
                                .padding(end = 18.dp, bottom = 24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isCompactHeight) 6.dp else 10.dp)
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.label_filter_track),
                        subtitle = stringResource(R.string.filter_track_sheet_hint),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    )
                    if (!isCompactHeight) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            controlsBlock()
                        }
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
                    if (isCompactHeight) {
                        rulesBodyContent()
                    } else {
                        ProvideMutateTextToolbar {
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

    MutateModalBottomSheet(
        onDismissRequest = {
            val finalRules = commitPendingInput()
            onApplyAndDismiss(finalRules.joinToString("\n"))
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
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
                        label = stringResource(R.string.label_css_ignore),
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocusRequester)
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
                if (!isCompactHeight && rulesList.isEmpty() && inlineTestErrorText == null) {
                    MutateEmptyStatePlaceholder(
                        icon = Icons.Outlined.Block,
                        title = stringResource(R.string.ignore_empty_title),
                        subtitle = stringResource(R.string.ignore_empty_desc)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isCompactHeight) {
                            item(key = "compact_top_controls") {
                                Box(modifier = Modifier.padding(top = 2.dp)) {
                                    controlsBlock()
                                }
                            }
                            if (rulesList.isEmpty() && inlineTestErrorText == null) {
                                item(key = "compact_empty_state") {
                                    MutateEmptyStatePlaceholder(
                                        icon = Icons.Outlined.Block,
                                        title = stringResource(R.string.ignore_empty_title),
                                        subtitle = stringResource(R.string.ignore_empty_desc),
                                        topPadding = 24.dp
                                    )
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
                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    }

                    val canScrollList by remember(listState) {
                        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
                    }
                    if (rulesList.size > 1 && canScrollList) {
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
                                .padding(end = 18.dp, bottom = 24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isCompactHeight) 6.dp else 10.dp)
                ) {
                    MutateSheetHeader(
                        title = stringResource(R.string.label_filter_ignore),
                        subtitle = stringResource(R.string.filter_ignore_sheet_hint),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    )
                    if (!isCompactHeight) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            controlsBlock()
                        }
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
                    if (isCompactHeight) {
                        rulesBodyContent()
                    } else {
                        ProvideMutateTextToolbar {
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
    val actionHeight = if (isCompactHeight) 38.dp else 42.dp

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
    val availableControlsWidthPx = with(density) { (sheetMaxWidth - 40.dp).toPx() }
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
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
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
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteRegexFilterSheet(
    initialRegex: String,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String, regexPattern: String) -> WebPage,
    onApplyAndDismiss: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var tempRegexInput by rememberSaveable { mutableStateOf(initialRegex) }
    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestResult by remember { mutableStateOf<FetchResult?>(null) }
    var testedPage by remember { mutableStateOf<WebPage?>(null) }

    LaunchedEffect(inlineTestResult) {
        if (inlineTestResult != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    MutateModalBottomSheet(onDismissRequest = { onApplyAndDismiss(tempRegexInput.trim()) }) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.label_filter_regex),
            subtitle = stringResource(R.string.filter_regex_sheet_hint),
            scrollState = scrollState,
            hasImeInput = true,
            headerBottomPadding = 10.dp,
            bodyTopPadding = 0.dp
        ) {

            MutateTextField(
                value = tempRegexInput,
                onValueChange = { tempRegexInput = it },
                label = stringResource(R.string.label_filter_regex),
                placeholder = stringResource(R.string.label_regex_placeholder),
                trailingIcon = if (tempRegexInput.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tempRegexInput = ""
                                inlineTestResult = null
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.action_test_extraction_short),
                icon = Icons.Outlined.Visibility,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val formattedUrl = onRequireValidUrl()
                    if (formattedUrl != null && !isInlineTesting) {
                        onRunWithLocalNetwork(formattedUrl) {
                            val testPage = onBuildTestPage(formattedUrl, tempRegexInput.trim())
                            coroutineScope.launch {
                                isInlineTesting = true
                                testedPage = testPage
                                val res = withContext(Dispatchers.IO) {
                                    WebPageContentFetcher.fetchContent(testPage, context)
                                }
                                inlineTestResult = res
                                isInlineTesting = false
                            }
                        }
                    }
                }
            )

            if (inlineTestResult != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (val res = inlineTestResult) {
                            is FetchResult.Success -> {
                                when {
                                    res.regexInvalid -> {
                                        Text(
                                            text = stringResource(R.string.regex_invalid_pattern),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    res.regexMatched == false -> {
                                        Text(
                                            text = stringResource(R.string.regex_no_matches),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    else -> {
                                        Text(
                                            text = stringResource(R.string.extraction_preview_title),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val emptyFallback = resolveInlineTestEmptyMessage(testedPage, res)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = res.content.ifBlank { emptyFallback },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (res.content.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                            maxLines = 6,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            is FetchResult.NotModified -> {
                                Text(
                                    text = stringResource(R.string.diff_http_304),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is FetchResult.Failure -> {
                                Text(
                                    text = stringResource(R.string.request_error),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = res.error.localizedMessage(resources),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

private val RFC7230_HEADER_NAME_REGEX = Regex("""^[!#$%&'*+\-.^_`|~0-9A-Za-z]+$""")

private fun isValidHttpHeaderLine(line: String): Boolean {
    val colonIndex = line.indexOf(':')
    if (colonIndex <= 0) return false
    val name = line.substring(0, colonIndex).trim()
    val value = line.substring(colonIndex + 1).trim()
    if (!RFC7230_HEADER_NAME_REGEX.matches(name)) return false
    if (value.isEmpty()) return false
    return value.none { ch ->
        (ch.code <= 0x1F && ch != '\t') || ch.code >= 0x7F
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteHeadersSheet(
    initialHeaders: String,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String) -> WebPage,
    onApplyAndDismiss: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var tempHeadersInput by rememberSaveable { mutableStateOf(initialHeaders) }
    var showHeadersValidationError by rememberSaveable { mutableStateOf(false) }
    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestResult by remember { mutableStateOf<FetchResult?>(null) }
    var testedPage by remember { mutableStateOf<WebPage?>(null) }
    var inlineTestLatency by remember { mutableLongStateOf(0L) }

    LaunchedEffect(inlineTestResult) {
        if (inlineTestResult != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val nonBlankHeaderLines = tempHeadersInput.lines()
        .map { it.trim() }
        .filter { it.isNotBlank() }
    val hasMalformedHeaderLine = nonBlankHeaderLines.any { !isValidHttpHeaderLine(it) }
    val isBlankHeadersError = showHeadersValidationError && nonBlankHeaderLines.isEmpty()
    val isInvalidHeadersFormatError = (showHeadersValidationError || nonBlankHeaderLines.any { it.contains(':') }) &&
            hasMalformedHeaderLine

    MutateModalBottomSheet(onDismissRequest = { onApplyAndDismiss(tempHeadersInput.trim()) }) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.label_http_headers),
            subtitle = stringResource(R.string.http_headers_sheet_hint),
            scrollState = scrollState,
            hasImeInput = true,
            headerBottomPadding = 10.dp,
            bodyTopPadding = 0.dp
        ) {

            MutateTextField(
                value = tempHeadersInput,
                onValueChange = {
                    tempHeadersInput = it
                    showHeadersValidationError = false
                    inlineTestResult = null
                },
                label = stringResource(R.string.label_http_headers),
                placeholder = stringResource(R.string.label_custom_headers_placeholder),
                isError = isBlankHeadersError || isInvalidHeadersFormatError,
                supportingText = when {
                    isBlankHeadersError -> stringResource(R.string.error_headers_required)
                    isInvalidHeadersFormatError -> stringResource(R.string.error_headers_format)
                    else -> null
                },
                trailingIcon = if (tempHeadersInput.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tempHeadersInput = ""
                                showHeadersValidationError = false
                                inlineTestResult = null
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.settings_test_connection),
                icon = Icons.Outlined.NetworkCheck,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val hasValidFormat = nonBlankHeaderLines.isNotEmpty() && !hasMalformedHeaderLine
                    if (!hasValidFormat) {
                        showHeadersValidationError = true
                    } else {
                        showHeadersValidationError = false
                        val formattedUrl = onRequireValidUrl()
                        if (formattedUrl != null && !isInlineTesting) {
                            focusManager.clearFocus()
                            onRunWithLocalNetwork(formattedUrl) {
                                val testPage = onBuildTestPage(formattedUrl).copy(
                                    customHeaders = tempHeadersInput.trim(),
                                    lastEtag = "",
                                    lastModifiedHeader = ""
                                )
                                coroutineScope.launch {
                                    isInlineTesting = true
                                    testedPage = testPage
                                    inlineTestResult = null
                                    val startTime = System.currentTimeMillis()
                                    val res = withContext(Dispatchers.IO) {
                                        WebPageContentFetcher.fetchContent(testPage, context)
                                    }
                                    inlineTestLatency = System.currentTimeMillis() - startTime
                                    inlineTestResult = res
                                    isInlineTesting = false
                                }
                            }
                        }
                    }
                }
            )

            if (inlineTestResult != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (val res = inlineTestResult) {
                            is FetchResult.Success -> {
                                Text(
                                    text = stringResource(R.string.http_ok, res.statusCode) +
                                            " • $inlineTestLatency " +
                                            stringResource(R.string.ms_unit),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MutateStatusColors.active()
                                )
                                if (!res.pageTitle.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.label_site_name) + ": ${res.pageTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                val emptyFallback = resolveInlineTestEmptyMessage(testedPage, res)
                                val hasValidContent = res.content.isNotBlank() && !res.regexInvalid && res.regexMatched != false
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (hasValidContent) res.content else emptyFallback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasValidContent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            is FetchResult.NotModified -> {
                                Text(
                                    text = stringResource(R.string.diff_http_304),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is FetchResult.Failure -> {
                                Text(
                                    text = stringResource(R.string.request_error),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = res.error.localizedMessage(resources),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteProxySheet(
    initialProxyType: Int,
    initialProxyHost: String,
    initialProxyPort: String,
    initialProxyUsername: String,
    initialProxyPassword: String,
    rawSiteUrl: String,
    onFormatUrl: (String) -> String,
    onBuildTestPage: (formattedUrl: String) -> WebPage,
    onApplyAndDismiss: (
        proxyType: Int,
        proxyHost: String,
        proxyPort: String,
        proxyUsername: String,
        proxyPassword: String
    ) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var tempProxyType by rememberSaveable { mutableIntStateOf(initialProxyType) }
    var tempProxyHost by rememberSaveable { mutableStateOf(initialProxyHost) }
    var tempProxyPort by rememberSaveable { mutableStateOf(initialProxyPort) }
    var tempProxyUsername by rememberSaveable { mutableStateOf(initialProxyUsername) }
    var tempProxyPassword by rememberSaveable { mutableStateOf(initialProxyPassword) }

    var showProxyValidationErrors by rememberSaveable { mutableStateOf(false) }
    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestStatusCode by remember { mutableStateOf<Int?>(null) }
    var inlineTestLatencyMs by remember { mutableLongStateOf(0L) }
    var inlineTestErrorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(inlineTestStatusCode, inlineTestErrorText) {
        if (inlineTestStatusCode != null || inlineTestErrorText != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val parsedTempPort = tempProxyPort.trim().toIntOrNull()
    val isHostError = showProxyValidationErrors && tempProxyHost.trim().isBlank()
    val isPortError = showProxyValidationErrors && (parsedTempPort == null || parsedTempPort !in 1..65535)
    val snackbarState = LocalMutateSnackbarState.current
    val localNetworkDeniedMsg = stringResource(R.string.error_local_network_permission)
    var pendingProxyTestAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingProxyTestAction
        pendingProxyTestAction = null
        if (granted) {
            action?.invoke()
        } else {
            snackbarState?.showMessage(
                message = localNetworkDeniedMsg,
                tone = MutateSnackbarTone.ERROR,
                duration = SnackbarDuration.Long
            )
        }
    }

    val navBarPadding = rememberStableNavBarBottomPadding()

    MutateModalBottomSheet(
        onDismissRequest = {
            onApplyAndDismiss(
                tempProxyType,
                tempProxyHost.trim(),
                tempProxyPort.trim(),
                tempProxyUsername.trim(),
                tempProxyPassword.trim()
            )
        }
    ) {
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            // 1. Pinned Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                MutateSheetHeader(
                    title = stringResource(R.string.label_proxy_server),
                    subtitle = stringResource(R.string.section_proxy_hint)
                )
            }

            // 2. Scrollable Body
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(bottom = effectiveBottomPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(bottom = MutateSheetDefaults.bottomPadding)
                ) {
                    Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val proxyOptions = listOf(
                    1 to stringResource(R.string.proxy_type_http),
                    2 to stringResource(R.string.proxy_type_socks5)
                )
                MutateSegmentedControl(
                    items = proxyOptions,
                    selectedItem = tempProxyType,
                    onItemSelected = {
                        tempProxyType = it
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    }
                )

                MutateTextField(
                    value = tempProxyHost,
                    onValueChange = {
                        tempProxyHost = it
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    },
                    label = stringResource(R.string.label_proxy_host),
                    isError = isHostError,
                    supportingText = if (isHostError) stringResource(R.string.error_proxy_host_required) else null,
                    trailingIcon = if (tempProxyHost.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tempProxyHost = ""
                                    inlineTestStatusCode = null
                                    inlineTestErrorText = null
                                },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )

                MutateTextField(
                    value = tempProxyPort,
                    onValueChange = { input ->
                        tempProxyPort = input.filter { it.isDigit() }.take(5)
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    },
                    label = stringResource(R.string.label_proxy_port),
                    isError = isPortError,
                    supportingText = if (isPortError) stringResource(R.string.error_proxy_port_invalid) else null,
                    trailingIcon = if (tempProxyPort.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tempProxyPort = ""
                                    inlineTestStatusCode = null
                                    inlineTestErrorText = null
                                },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                MutateTextField(
                    value = tempProxyUsername,
                    onValueChange = {
                        tempProxyUsername = it
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    },
                    label = stringResource(R.string.label_proxy_username),
                    trailingIcon = if (tempProxyUsername.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tempProxyUsername = ""
                                    inlineTestStatusCode = null
                                    inlineTestErrorText = null
                                },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )

                MutateTextField(
                    value = tempProxyPassword,
                    onValueChange = {
                        tempProxyPassword = it
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    },
                    label = stringResource(R.string.label_proxy_password),
                    trailingIcon = if (tempProxyPassword.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    tempProxyPassword = ""
                                    inlineTestStatusCode = null
                                    inlineTestErrorText = null
                                },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.settings_test_connection),
                icon = Icons.Outlined.NetworkCheck,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val trimmedHost = tempProxyHost.trim()
                    val validPort = parsedTempPort != null && parsedTempPort in 1..65535
                    if (trimmedHost.isBlank() || !validPort) {
                        showProxyValidationErrors = true
                    } else if (!isInlineTesting) {
                        showProxyValidationErrors = false
                        focusManager.clearFocus()
                        val targetTestUrl = if (isValidSiteUrlInput(rawSiteUrl)) {
                            onFormatUrl(rawSiteUrl)
                        } else {
                            "https://example.com"
                        }
                        val testPage = onBuildTestPage(targetTestUrl).copy(
                            proxyType = tempProxyType,
                            proxyHost = trimmedHost,
                            proxyPort = parsedTempPort,
                            proxyUsername = tempProxyUsername.trim(),
                            proxyPassword = tempProxyPassword.trim()
                        )
                        val executeProxyTest: () -> Unit = {
                            coroutineScope.launch {
                                isInlineTesting = true
                                inlineTestStatusCode = null
                                inlineTestErrorText = null
                                val startTime = System.currentTimeMillis()
                                val [code, latency, errorMsg] = withContext(Dispatchers.IO) {
                                    try {
                                        val client = NetworkClient.getClientForPage(testPage)
                                        val request = Request.Builder()
                                            .url(targetTestUrl)
                                            .header("User-Agent", NetworkClient.MOBILE_USER_AGENT)
                                            .get()
                                            .build()
                                        client.newCall(request).execute().use { response ->
                                            val elapsed = System.currentTimeMillis() - startTime
                                            if (response.isSuccessful) {
                                                Triple(response.code, elapsed, null)
                                            } else {
                                                val reason = response.message.trim()
                                                val msg = if (reason.isNotEmpty()) {
                                                    "HTTP ${response.code}: $reason"
                                                } else {
                                                    "HTTP ${response.code}"
                                                }
                                                val netErr = NetworkError.fromThrowable(IOException(msg), targetTestUrl, context)
                                                Triple(response.code, elapsed, netErr.localizedMessage(resources))
                                            }
                                        }
                                    } catch (t: Throwable) {
                                        val elapsed = System.currentTimeMillis() - startTime
                                        val netErr = NetworkError.fromThrowable(t, targetTestUrl, context)
                                        Triple(-1, elapsed, netErr.localizedMessage(resources))
                                    }
                                }
                                inlineTestStatusCode = code
                                inlineTestLatencyMs = latency
                                inlineTestErrorText = errorMsg
                                isInlineTesting = false
                            }
                        }

                        if (Build.VERSION.SDK_INT >= 37 &&
                            LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, testPage)
                        ) {
                            pendingProxyTestAction = executeProxyTest
                            localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                        } else {
                            executeProxyTest()
                        }
                    }
                }
            )

            if (inlineTestStatusCode != null || inlineTestErrorText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (inlineTestErrorText == null && inlineTestStatusCode != null) {
                            Text(
                                text = stringResource(R.string.http_ok, inlineTestStatusCode!!) +
                                        " • $inlineTestLatencyMs " +
                                        stringResource(R.string.ms_unit),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MutateStatusColors.active()
                            )
                        } else if (inlineTestErrorText != null) {
                            Text(
                                text = stringResource(R.string.request_error),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = inlineTestErrorText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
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