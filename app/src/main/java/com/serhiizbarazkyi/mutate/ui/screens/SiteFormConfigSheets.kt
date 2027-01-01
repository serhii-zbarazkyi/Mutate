package com.serhiizbarazkyi.mutate.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.FetchResult
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.data.NetworkError
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateChipItem
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpressiveChipFlow
import com.serhiizbarazkyi.mutate.ui.theme.MutateIntervalSelectionBlock
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateScheduleDaysSelectionBlock
import com.serhiizbarazkyi.mutate.ui.theme.MutateSegmentedControl
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetPinnedBody
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateTimeRangeSelectionBlock
import com.serhiizbarazkyi.mutate.ui.theme.MutateUtilityActionButton
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.isValidSiteUrlInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException

@Composable
internal fun mutateClearTrailingIcon(
    visible: Boolean,
    onClear: () -> Unit
): (@Composable () -> Unit)? = if (visible) {
    {
        val haptic = LocalHapticFeedback.current
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClear()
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
} else null

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteGroupPickerSheet(
    existingCategories: List<String>,
    currentCategory: String,
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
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
                    .padding(horizontal = MutateDimens.screenHorizontal)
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
                            showLabelAbove = true,
                            trailingIcon = mutateClearTrailingIcon(tempGroupInput.isNotEmpty()) {
                                tempGroupInput = ""
                            },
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
                modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal)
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
                modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal)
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
                    .padding(horizontal = MutateDimens.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_schedule_days),
                        style = MaterialTheme.typography.titleSmall,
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
                        style = MaterialTheme.typography.titleSmall,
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
                    .padding(horizontal = MutateDimens.screenHorizontal)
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
fun SiteRegexFilterSheet(
    initialRegex: String,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String, regexPattern: String) -> WebPage,
    onApplyAndDismiss: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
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
                label = stringResource(R.string.label_regex_field),
                showLabelAbove = true,
                trailingIcon = mutateClearTrailingIcon(tempRegexInput.isNotEmpty()) {
                    tempRegexInput = ""
                    inlineTestResult = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MutateDimens.screenHorizontal)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.action_test_extraction_short),
                icon = Icons.Outlined.Visibility,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal),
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
                        .padding(horizontal = MutateDimens.screenHorizontal)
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
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 13.5.sp,
                                            lineHeight = 20.sp,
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
                label = stringResource(R.string.label_headers_field),
                showLabelAbove = true,
                isError = isBlankHeadersError || isInvalidHeadersFormatError,
                supportingText = when {
                    isBlankHeadersError -> stringResource(R.string.error_headers_required)
                    isInvalidHeadersFormatError -> stringResource(R.string.error_headers_format)
                    else -> null
                },
                trailingIcon = mutateClearTrailingIcon(tempHeadersInput.isNotEmpty()) {
                    tempHeadersInput = ""
                    showHeadersValidationError = false
                    inlineTestResult = null
                },
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MutateDimens.screenHorizontal)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.settings_test_connection),
                icon = Icons.Outlined.NetworkCheck,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal),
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
                        .padding(horizontal = MutateDimens.screenHorizontal)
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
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
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var tempProxyType by rememberSaveable { mutableIntStateOf(initialProxyType) }
    var tempProxyHost by rememberSaveable { mutableStateOf(initialProxyHost) }
    var tempProxyPort by rememberSaveable { mutableStateOf(initialProxyPort) }
    var tempProxyUsername by rememberSaveable { mutableStateOf(initialProxyUsername) }
    var tempProxyPassword by rememberSaveable { mutableStateOf(initialProxyPassword) }
    var proxyPasswordVisible by rememberSaveable { mutableStateOf(false) }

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
                    .padding(horizontal = MutateDimens.screenHorizontal),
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
                    showLabelAbove = true,
                    isError = isHostError,
                    supportingText = if (isHostError) stringResource(R.string.error_proxy_host_required) else null,
                    trailingIcon = mutateClearTrailingIcon(tempProxyHost.isNotEmpty()) {
                        tempProxyHost = ""
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    },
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
                    showLabelAbove = true,
                    isError = isPortError,
                    supportingText = if (isPortError) stringResource(R.string.error_proxy_port_invalid) else null,
                    trailingIcon = mutateClearTrailingIcon(tempProxyPort.isNotEmpty()) {
                        tempProxyPort = ""
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    },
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
                    showLabelAbove = true,
                    trailingIcon = mutateClearTrailingIcon(tempProxyUsername.isNotEmpty()) {
                        tempProxyUsername = ""
                        inlineTestStatusCode = null
                        inlineTestErrorText = null
                    },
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
                            showLabelAbove = true,
                            isPasswordMasked = !proxyPasswordVisible,
                            trailingIcon = if (tempProxyPassword.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { proxyPasswordVisible = !proxyPasswordVisible },
                                        shapes = IconButtonDefaults.shapes()
                                    ) {
                                        Icon(
                                            imageVector = if (proxyPasswordVisible) {
                                                Icons.Outlined.VisibilityOff
                                            } else {
                                                Icons.Outlined.Visibility
                                            },
                                            contentDescription = stringResource(
                                                if (proxyPasswordVisible) R.string.action_hide_password else R.string.action_show_password
                                            ),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                modifier = Modifier.padding(horizontal = MutateDimens.screenHorizontal),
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
                        .padding(horizontal = MutateDimens.screenHorizontal)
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