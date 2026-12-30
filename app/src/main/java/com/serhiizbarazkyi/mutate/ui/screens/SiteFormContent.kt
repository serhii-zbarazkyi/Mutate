package com.serhiizbarazkyi.mutate.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.SiteFormDraft
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.data.AddSiteDraft
import com.serhiizbarazkyi.mutate.data.AddSiteDraftStore
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.LocalSectionExplanationExpanded
import com.serhiizbarazkyi.mutate.ui.theme.MutateCardSection
import com.serhiizbarazkyi.mutate.ui.theme.MutateConfirmDialog
import com.serhiizbarazkyi.mutate.ui.theme.MutateDualActionPill
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpandAllButton
import com.serhiizbarazkyi.mutate.ui.theme.MutateMonitoringStatusIcon
import com.serhiizbarazkyi.mutate.ui.theme.MutateScreenHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateScrollableBody
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusBarProtection
import com.serhiizbarazkyi.mutate.ui.theme.MutateSwitchRow
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipPlacement
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.ui.theme.MutateTopActionIsland
import com.serhiizbarazkyi.mutate.ui.theme.MutateTwoLinePickerRow
import com.serhiizbarazkyi.mutate.ui.theme.MutateTwoLineSwitchRow
import com.serhiizbarazkyi.mutate.ui.theme.mutateSegmentedCardShape
import com.serhiizbarazkyi.mutate.ui.theme.rememberScrollAutoHideState
import com.serhiizbarazkyi.mutate.ui.theme.shouldShowMonitoringStatusIcon
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.VisualPickerRequest
import com.serhiizbarazkyi.mutate.util.WebViewProxyConfig
import com.serhiizbarazkyi.mutate.util.ensureHttpScheme
import com.serhiizbarazkyi.mutate.util.formatScheduleDays
import com.serhiizbarazkyi.mutate.util.getDomain
import com.serhiizbarazkyi.mutate.util.isValidSiteUrlInput
import com.serhiizbarazkyi.mutate.util.sanitizeUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

val SITE_FORM_ALL_SECTIONS = setOf(
    "site",
    "organization",
    "schedule",
    "filters",
    "condition",
    "advanced"
)

private val PRESET_INTERVALS = listOf(15L, 30L, 60L, 120L, 240L, 720L, 1440L)

@Composable
fun SiteFormContent(
    targetPage: WebPage?,
    titleText: String,
    confirmButtonText: String,
    discardDialogTitle: String,
    discardDialogMessage: String,
    scrollState: ScrollState = rememberScrollState(),
    statusBarPadding: Dp,
    bottomPadding: Dp,
    existingCategories: List<String>,
    expandedSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onToggleAllSections: (allKeys: Set<String>, expand: Boolean) -> Unit,
    initialUrl: String = "",
    initialName: String = "",
    isBackHandlerEnabled: Boolean = true,
    isTabVisible: Boolean = true,
    showMonitoringStatusIcon: Boolean = false,
    masterMonitoringEnabled: Boolean = true,
    isSleepModeActiveNow: Boolean = false,
    quietHoursEndHour: Int = 7,
    onlyWifiEnabled: Boolean = false,
    resetOnConfirm: Boolean = false,
    onConfirm: (SiteFormDraft) -> Unit,
    formScope: String = "add",
    isVisualPickerOpen: Boolean = false,
    resetTrigger: Int = 0,
    onRestoreExpandedSections: (Set<String>) -> Unit = {},
    onHasUnsavedChanges: (Boolean) -> Unit = {},
    pendingPickedTarget: String? = null,
    pendingPickedSelector: String? = null,
    onConsumePickedSelector: () -> Unit = {},
    onCancel: () -> Unit,
    onRequestVisualPicker: (targetKey: String, request: VisualPickerRequest) -> Unit,
    onConsumeSharedIntent: () -> Unit = {}
) {
    val appContext = LocalContext.current.applicationContext
    val resources = LocalResources.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val defaultTestSiteName = stringResource(R.string.settings_webhook_test_site)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = LocalMutateSnackbarState.current
    val urlFocusRequester = remember { FocusRequester() }

    val isEditMode = targetPage != null
    val persistedAddDraft = remember {
        if (!isEditMode) AddSiteDraftStore.loadDraft(appContext) else null
    }
    val initialDraft = remember(targetPage, initialUrl, initialName, persistedAddDraft) {
        when {
            targetPage != null -> SiteFormDraft.fromWebPage(targetPage)
            persistedAddDraft != null -> SiteFormDraft(
                name = persistedAddDraft.name,
                url = persistedAddDraft.url,
                intervalMin = persistedAddDraft.selectedInterval,
                cssSelector = persistedAddDraft.cssSelector,
                ignoreSelector = persistedAddDraft.ignoreSelector,
                regexPattern = persistedAddDraft.regexPattern,
                keywords = persistedAddDraft.keywords,
                category = persistedAddDraft.category,
                colorTag = persistedAddDraft.colorTag,
                autoArchive = persistedAddDraft.autoArchive,
                isDesktopMode = persistedAddDraft.isDesktopMode,
                isCustomSchedule = persistedAddDraft.isCustomSchedule,
                scheduleDays = persistedAddDraft.scheduleDays,
                scheduleStartHour = persistedAddDraft.scheduleStartHour,
                scheduleEndHour = persistedAddDraft.scheduleEndHour,
                notifyOnErrors = persistedAddDraft.notifyOnErrors,
                proxyType = persistedAddDraft.proxyType,
                proxyHost = persistedAddDraft.proxyHost,
                proxyPort = persistedAddDraft.proxyPort.toIntOrNull() ?: 0,
                proxyUsername = persistedAddDraft.proxyUsername,
                proxyPassword = persistedAddDraft.proxyPassword,
                customHeaders = persistedAddDraft.customHeaders,
                isAdaptivePolling = persistedAddDraft.isAdaptivePolling,
                useJsRender = persistedAddDraft.useJsRender,
                numericThreshold = persistedAddDraft.numericThreshold,
                keywordDisappeared = persistedAddDraft.keywordDisappeared,
                numericGreaterThan = persistedAddDraft.numericGreaterThan,
                jsRenderDelaySeconds = persistedAddDraft.jsRenderDelaySeconds,
                minChangeWords = persistedAddDraft.minChangeWords
            )
            else -> SiteFormDraft(name = initialName, url = initialUrl)
        }
    }

    val hasAnyExpanded = expandedSections.isNotEmpty()

    fun toggleSection(key: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onToggleSection(key)
    }

    var nameInput by rememberSaveable { mutableStateOf(initialDraft.name) }
    var urlInput by rememberSaveable { mutableStateOf(initialDraft.url) }
    var urlErrorResId by rememberSaveable { mutableStateOf<Int?>(null) }

    val interval15 = stringResource(R.string.interval_15_min)
    val interval30 = stringResource(R.string.interval_30_min)
    val interval60 = stringResource(R.string.interval_1_hr)
    val interval120 = stringResource(R.string.interval_2_hr)
    val interval240 = stringResource(R.string.interval_4_hr)
    val interval720 = stringResource(R.string.interval_12_hr)
    val interval1440 = stringResource(R.string.interval_24_hr)
    val minutesUnit = stringResource(R.string.minutes_short)
    val hoursUnit = stringResource(R.string.hours_short)

    val isInitiallyCustom = when {
        isEditMode -> initialDraft.intervalMin !in PRESET_INTERVALS
        persistedAddDraft != null -> persistedAddDraft.isCustomInterval
        else -> false
    }
    var selectedInterval by rememberSaveable { mutableLongStateOf(initialDraft.intervalMin) }
    var isCustomInterval by rememberSaveable { mutableStateOf(isInitiallyCustom) }
    var customIntervalInput by rememberSaveable {
        mutableStateOf(
            when {
                isEditMode && isInitiallyCustom -> initialDraft.intervalMin.toString()
                !isEditMode && persistedAddDraft != null -> persistedAddDraft.customIntervalInput
                else -> ""
            }
        )
    }

    var isCustomScheduleInput by rememberSaveable { mutableStateOf(initialDraft.isCustomSchedule) }
    var scheduleDaysInput by rememberSaveable { mutableIntStateOf(initialDraft.scheduleDays) }
    var scheduleStartHourInput by rememberSaveable { mutableIntStateOf(initialDraft.scheduleStartHour) }
    var scheduleEndHourInput by rememberSaveable { mutableIntStateOf(initialDraft.scheduleEndHour) }

    var selectedTriggerTypes by rememberSaveable {
        mutableStateOf(
            targetPage?.getActiveTriggerTypes()
                ?: persistedAddDraft?.selectedTriggerTypes
                ?: emptySet()
        )
    }
    var selectedColorTag by rememberSaveable { mutableIntStateOf(initialDraft.colorTag) }
    var cssInput by rememberSaveable { mutableStateOf(initialDraft.cssSelector) }
    var ignoreCssInput by rememberSaveable { mutableStateOf(initialDraft.ignoreSelector) }
    var regexInput by rememberSaveable { mutableStateOf(initialDraft.regexPattern) }
    var keywordsInput by rememberSaveable { mutableStateOf(initialDraft.keywords) }
    var keywordDisappearedInput by rememberSaveable { mutableStateOf(initialDraft.keywordDisappeared) }
    var numericThresholdInput by rememberSaveable { mutableStateOf(initialDraft.numericThreshold) }
    var numericGreaterThanInput by rememberSaveable { mutableStateOf(initialDraft.numericGreaterThan) }
    var categoryInput by rememberSaveable { mutableStateOf(initialDraft.category) }
    var autoArchiveInput by rememberSaveable { mutableStateOf(initialDraft.autoArchive) }
    var isDesktopModeInput by rememberSaveable { mutableStateOf(initialDraft.isDesktopMode) }
    var notifyOnErrorsInput by rememberSaveable { mutableStateOf(initialDraft.notifyOnErrors) }
    var isCustomHeadersEnabled by rememberSaveable {
        mutableStateOf(
            if (isEditMode) initialDraft.customHeaders.isNotBlank()
            else persistedAddDraft?.isCustomHeadersEnabled ?: false
        )
    }
    var customHeadersInput by rememberSaveable { mutableStateOf(initialDraft.customHeaders) }
    var isAdaptivePollingInput by rememberSaveable { mutableStateOf(initialDraft.isAdaptivePolling) }
    var useJsRenderInput by rememberSaveable { mutableStateOf(initialDraft.useJsRender) }

    val initialProxyEnabled = if (isEditMode) {
        initialDraft.proxyType != 0 && initialDraft.proxyHost.isNotBlank()
    } else {
        persistedAddDraft?.isProxyEnabled ?: false
    }
    var isProxyEnabled by rememberSaveable { mutableStateOf(initialProxyEnabled) }
    var proxyTypeInput by rememberSaveable {
        mutableIntStateOf(
            if (isEditMode) {
                if (initialDraft.proxyType != 0) initialDraft.proxyType else 1
            } else {
                persistedAddDraft?.proxyType ?: 1
            }
        )
    }
    var proxyHostInput by rememberSaveable { mutableStateOf(initialDraft.proxyHost) }
    var proxyPortInput by rememberSaveable {
        mutableStateOf(
            if (isEditMode) {
                if (initialDraft.proxyPort > 0) initialDraft.proxyPort.toString() else ""
            } else {
                persistedAddDraft?.proxyPort.orEmpty()
            }
        )
    }
    var proxyUsernameInput by rememberSaveable { mutableStateOf(initialDraft.proxyUsername) }
    var proxyPasswordInput by rememberSaveable { mutableStateOf(initialDraft.proxyPassword) }

    var jsRenderDelaySecondsInput by rememberSaveable { mutableIntStateOf(initialDraft.jsRenderDelaySeconds) }
    var minChangeWordsInput by rememberSaveable { mutableIntStateOf(initialDraft.minChangeWords) }

    if (!isEditMode) {
        LaunchedEffect(Unit) {
            if (persistedAddDraft != null && persistedAddDraft.expandedSections.isNotEmpty()) {
                onRestoreExpandedSections(persistedAddDraft.expandedSections)
            }
        }
    }

    val hasUserModifications = remember(
        nameInput, urlInput, categoryInput, selectedColorTag,
        selectedInterval, isCustomInterval, customIntervalInput,
        isCustomScheduleInput, scheduleDaysInput, scheduleStartHourInput,
        scheduleEndHourInput, cssInput, ignoreCssInput, regexInput,
        selectedTriggerTypes, keywordsInput, keywordDisappearedInput,
        numericThresholdInput, numericGreaterThanInput, minChangeWordsInput,
        autoArchiveInput, isDesktopModeInput, notifyOnErrorsInput,
        isCustomHeadersEnabled, customHeadersInput, isAdaptivePollingInput,
        useJsRenderInput, jsRenderDelaySecondsInput,
        isProxyEnabled, proxyTypeInput, proxyHostInput, proxyPortInput,
        proxyUsernameInput, proxyPasswordInput, targetPage
    ) {
        if (targetPage == null) {
            nameInput.isNotBlank() ||
                    urlInput.isNotBlank() ||
                    (categoryInput.isNotBlank() && !categoryInput.equals("General", ignoreCase = true)) ||
                    selectedColorTag != 0 ||
                    selectedInterval != 15L ||
                    isCustomInterval ||
                    customIntervalInput.isNotBlank() ||
                    isCustomScheduleInput ||
                    scheduleDaysInput != 127 ||
                    scheduleStartHourInput != 9 ||
                    scheduleEndHourInput != 18 ||
                    cssInput.isNotBlank() ||
                    ignoreCssInput.isNotBlank() ||
                    regexInput.isNotBlank() ||
                    selectedTriggerTypes.isNotEmpty() ||
                    keywordsInput.isNotBlank() ||
                    keywordDisappearedInput.isNotBlank() ||
                    numericThresholdInput.isNotBlank() ||
                    numericGreaterThanInput.isNotBlank() ||
                    minChangeWordsInput != 0 ||
                    autoArchiveInput ||
                    isDesktopModeInput ||
                    !notifyOnErrorsInput ||
                    !isAdaptivePollingInput ||
                    !useJsRenderInput ||
                    jsRenderDelaySecondsInput != 0 ||
                    (isCustomHeadersEnabled && customHeadersInput.isNotBlank()) ||
                    (isProxyEnabled && (proxyHostInput.isNotBlank() || proxyPortInput.isNotBlank()))
        } else {
            val effectiveInterval = if (isCustomInterval) {
                customIntervalInput.toLongOrNull() ?: selectedInterval
            } else {
                selectedInterval
            }
            val effectiveProxyType = if (isProxyEnabled) proxyTypeInput else 0
            val effectiveProxyPort = if (isProxyEnabled) (proxyPortInput.toIntOrNull() ?: 0) else 0

            nameInput.trim() != targetPage.name ||
                    urlInput.trim() != targetPage.url ||
                    categoryInput.trim().ifBlank { "General" } != targetPage.category.trim().ifBlank { "General" } ||
                    selectedColorTag != targetPage.colorTag ||
                    effectiveInterval != targetPage.checkIntervalMin.coerceAtLeast(15L) ||
                    isCustomScheduleInput != targetPage.isCustomSchedule ||
                    scheduleDaysInput != targetPage.scheduleDays ||
                    scheduleStartHourInput != targetPage.scheduleStartHour ||
                    scheduleEndHourInput != targetPage.scheduleEndHour ||
                    cssInput.trim() != targetPage.cssSelector ||
                    ignoreCssInput.trim() != targetPage.ignoreSelector ||
                    regexInput.trim() != targetPage.regexPattern ||
                    selectedTriggerTypes != targetPage.getActiveTriggerTypes() ||
                    keywordsInput.trim() != targetPage.keywords ||
                    keywordDisappearedInput.trim() != targetPage.keywordDisappeared ||
                    numericThresholdInput.trim() != targetPage.numericThreshold ||
                    numericGreaterThanInput.trim() != targetPage.numericGreaterThan ||
                    minChangeWordsInput != targetPage.minChangeWords ||
                    autoArchiveInput != targetPage.autoArchive ||
                    isDesktopModeInput != targetPage.isDesktopMode ||
                    notifyOnErrorsInput != targetPage.notifyOnErrors ||
                    (if (isCustomHeadersEnabled) customHeadersInput.trim() else "") != targetPage.customHeaders ||
                    isAdaptivePollingInput != targetPage.isAdaptivePolling ||
                    useJsRenderInput != targetPage.useJsRender ||
                    jsRenderDelaySecondsInput != targetPage.jsRenderDelaySeconds ||
                    effectiveProxyType != (if (targetPage.proxyType != 0 && targetPage.proxyHost.isNotBlank()) targetPage.proxyType else 0) ||
                    (isProxyEnabled && proxyHostInput.trim() != targetPage.proxyHost) ||
                    effectiveProxyPort != (if (targetPage.proxyType != 0 && targetPage.proxyHost.isNotBlank()) targetPage.proxyPort else 0) ||
                    (isProxyEnabled && proxyUsernameInput.trim() != targetPage.proxyUsername) ||
                    (isProxyEnabled && proxyPasswordInput.trim() != targetPage.proxyPassword)
        }
    }

    fun formatMinutesToDisplay(totalMinutes: Long): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "$h $hoursUnit $m $minutesUnit"
            h > 0 -> "$h $hoursUnit"
            else -> "$m $minutesUnit"
        }
    }

    val currentIntervalDisplayText = remember(
        selectedInterval, isCustomInterval, customIntervalInput,
        interval15, interval30, interval60, interval120, interval240, interval720, interval1440,
        minutesUnit, hoursUnit
    ) {
        val effectiveInterval = if (isCustomInterval && customIntervalInput.isNotBlank()) {
            (customIntervalInput.toLongOrNull() ?: 15L).coerceAtLeast(15L)
        } else {
            selectedInterval.coerceAtLeast(15L)
        }

        when (effectiveInterval) {
            15L -> interval15
            30L -> interval30
            60L -> interval60
            120L -> interval120
            240L -> interval240
            720L -> interval720
            1440L -> interval1440
            else -> formatMinutesToDisplay(effectiveInterval)
        }
    }

    val customScheduleDisplayText = remember(
        scheduleDaysInput, scheduleStartHourInput, scheduleEndHourInput, resources
    ) {
        val daysStr = formatScheduleDays(scheduleDaysInput, resources)
        "$daysStr, ${String.format(Locale.getDefault(), "%02d:00", scheduleStartHourInput)}–${String.format(Locale.getDefault(), "%02d:00", scheduleEndHourInput)}"
    }

    fun resetFields() {
        nameInput = ""
        urlInput = ""
        urlErrorResId = null
        cssInput = ""
        ignoreCssInput = ""
        regexInput = ""
        keywordsInput = ""
        keywordDisappearedInput = ""
        numericThresholdInput = ""
        numericGreaterThanInput = ""
        selectedTriggerTypes = emptySet()
        categoryInput = ""
        selectedColorTag = 0
        selectedInterval = 15L
        isCustomInterval = false
        customIntervalInput = ""
        autoArchiveInput = false
        isDesktopModeInput = false
        isCustomScheduleInput = false
        scheduleDaysInput = 127
        scheduleStartHourInput = 9
        scheduleEndHourInput = 18
        notifyOnErrorsInput = true
        isCustomHeadersEnabled = false
        customHeadersInput = ""
        isProxyEnabled = false
        proxyTypeInput = 1
        proxyHostInput = ""
        proxyPortInput = ""
        proxyUsernameInput = ""
        proxyPasswordInput = ""
        isAdaptivePollingInput = true
        useJsRenderInput = true
        jsRenderDelaySecondsInput = 0
        minChangeWordsInput = 0
    }

    var pendingIncomingUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingIncomingName by rememberSaveable { mutableStateOf<String?>(null) }
    var showOverwriteConfirmDialog by rememberSaveable { mutableStateOf(false) }

    if (!isEditMode) {
        LaunchedEffect(initialUrl, initialName) {
            if (initialUrl.isNotBlank()) {
                val isDifferent = (urlInput.isNotBlank() && urlInput != initialUrl) ||
                        (nameInput.isNotBlank() && initialName.isNotBlank() && nameInput != initialName)

                if (hasUserModifications && isDifferent) {
                    pendingIncomingUrl = initialUrl
                    pendingIncomingName = initialName
                    showOverwriteConfirmDialog = true
                } else {
                    urlInput = initialUrl
                    urlErrorResId = null
                    if (initialName.isNotBlank()) nameInput = initialName
                    onConsumeSharedIntent()
                }
            }
        }
    }

    val currentAddDraft = if (!isEditMode) {
        AddSiteDraft(
            name = nameInput,
            url = urlInput,
            selectedInterval = selectedInterval,
            isCustomInterval = isCustomInterval,
            customIntervalInput = customIntervalInput,
            isCustomSchedule = isCustomScheduleInput,
            scheduleDays = scheduleDaysInput,
            scheduleStartHour = scheduleStartHourInput,
            scheduleEndHour = scheduleEndHourInput,
            selectedTriggerTypes = selectedTriggerTypes,
            colorTag = selectedColorTag,
            cssSelector = cssInput,
            ignoreSelector = ignoreCssInput,
            regexPattern = regexInput,
            keywords = keywordsInput,
            keywordDisappeared = keywordDisappearedInput,
            numericThreshold = numericThresholdInput,
            numericGreaterThan = numericGreaterThanInput,
            category = categoryInput,
            autoArchive = autoArchiveInput,
            isDesktopMode = isDesktopModeInput,
            notifyOnErrors = notifyOnErrorsInput,
            isCustomHeadersEnabled = isCustomHeadersEnabled,
            customHeaders = customHeadersInput,
            isAdaptivePolling = isAdaptivePollingInput,
            useJsRender = useJsRenderInput,
            isProxyEnabled = isProxyEnabled,
            proxyType = proxyTypeInput,
            proxyHost = proxyHostInput,
            proxyPort = proxyPortInput,
            proxyUsername = proxyUsernameInput,
            proxyPassword = proxyPasswordInput,
            jsRenderDelaySeconds = jsRenderDelaySecondsInput,
            minChangeWords = minChangeWordsInput,
            expandedSections = expandedSections
        )
    } else null
    val latestAddDraft by rememberUpdatedState(currentAddDraft)
    var draftExplicitlyCleared by remember { mutableStateOf(false) }

    if (!isEditMode) {
        LaunchedEffect(currentAddDraft) {
            val draft = currentAddDraft ?: return@LaunchedEffect
            if (draft.hasAnyContent()) {
                draftExplicitlyCleared = false
            }
            delay(250.milliseconds)
            if (!draftExplicitlyCleared) {
                AddSiteDraftStore.saveDraft(appContext, draft)
            }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
            if (!draftExplicitlyCleared) {
                latestAddDraft?.let { draft ->
                    if (draft.hasAnyContent()) {
                        AddSiteDraftStore.saveDraft(appContext, draft)
                    }
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                if (!draftExplicitlyCleared) {
                    latestAddDraft?.let { draft ->
                        if (draft.hasAnyContent()) {
                            AddSiteDraftStore.saveDraft(appContext, draft)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(hasUserModifications) {
        onHasUnsavedChanges(hasUserModifications)
    }

    LaunchedEffect(resetTrigger) {
        if (resetTrigger > 0) {
            draftExplicitlyCleared = true
            resetFields()
            if (!isEditMode) {
                AddSiteDraftStore.clearDraft(appContext)
            }
        }
    }

    var showGroupBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showTagBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showIntervalBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomScheduleBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showJsDelayBottomSheet by rememberSaveable { mutableStateOf(false) }

    var showTrackBottomSheet by rememberSaveable { mutableStateOf(false) }
    var trackSheetDraft by rememberSaveable { mutableStateOf("") }
    var showIgnoreBottomSheet by rememberSaveable { mutableStateOf(false) }
    var ignoreSheetDraft by rememberSaveable { mutableStateOf("") }
    var showRegexBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showHeadersBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showProxyBottomSheet by rememberSaveable { mutableStateOf(false) }

    var showBaseChangesSheet by rememberSaveable { mutableStateOf(false) }
    var showGoodsPricesSheet by rememberSaveable { mutableStateOf(false) }
    var showKeywordsSheet by rememberSaveable { mutableStateOf(false) }
    var showNumericSheet by rememberSaveable { mutableStateOf(false) }
    var showElementsFilesSheet by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirmDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isTabVisible) {
        if (!isTabVisible) {
            showDiscardConfirmDialog = false
            showOverwriteConfirmDialog = false
            showGroupBottomSheet = false
            showTagBottomSheet = false
            showIntervalBottomSheet = false
            showCustomScheduleBottomSheet = false
            showJsDelayBottomSheet = false
            showTrackBottomSheet = false
            showIgnoreBottomSheet = false
            showRegexBottomSheet = false
            showHeadersBottomSheet = false
            showProxyBottomSheet = false
            showBaseChangesSheet = false
            showGoodsPricesSheet = false
            showKeywordsSheet = false
            showNumericSheet = false
            showElementsFilesSheet = false
        }
    }

    LaunchedEffect(scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    LaunchedEffect(
        showGroupBottomSheet, showTagBottomSheet, showIntervalBottomSheet,
        showCustomScheduleBottomSheet, showTrackBottomSheet,
        showIgnoreBottomSheet, showRegexBottomSheet, showHeadersBottomSheet,
        showProxyBottomSheet, showBaseChangesSheet, showGoodsPricesSheet,
        showKeywordsSheet, showNumericSheet, showElementsFilesSheet,
        showJsDelayBottomSheet
    ) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    fun formatUrlForTest(raw: String): String = ensureHttpScheme(raw)

    fun buildTestPage(
        formattedUrl: String,
        cssSelector: String = cssInput.trim(),
        ignoreSelector: String = ignoreCssInput.trim(),
        regexPattern: String = regexInput.trim(),
        keywords: String = keywordsInput.trim(),
        keywordDisappeared: String = keywordDisappearedInput.trim(),
        numericLess: String = numericThresholdInput.trim(),
        numericGreater: String = numericGreaterThanInput.trim()
    ): WebPage {
        val base = targetPage ?: WebPage(
            name = defaultTestSiteName,
            url = formattedUrl,
            lastChecked = 0L
        )
        return base.copy(
            name = nameInput.ifBlank { base.name },
            url = formattedUrl,
            cssSelector = cssSelector,
            ignoreSelector = ignoreSelector,
            regexPattern = regexPattern,
            keywords = keywords,
            keywordDisappeared = keywordDisappeared,
            numericThreshold = numericLess,
            numericGreaterThan = numericGreater,
            triggerType = selectedTriggerTypes.firstOrNull() ?: TriggerType.ANY_CHANGE,
            triggerTypes = selectedTriggerTypes.joinToString(",") { it.code.toString() },
            isDesktopMode = isDesktopModeInput,
            isCustomSchedule = isCustomScheduleInput,
            scheduleDays = scheduleDaysInput,
            scheduleStartHour = scheduleStartHourInput,
            scheduleEndHour = scheduleEndHourInput,
            proxyType = if (isProxyEnabled) proxyTypeInput else 0,
            proxyHost = if (isProxyEnabled) proxyHostInput.trim() else "",
            proxyPort = if (isProxyEnabled) (proxyPortInput.toIntOrNull() ?: 0) else 0,
            proxyUsername = if (isProxyEnabled) proxyUsernameInput.trim() else "",
            proxyPassword = if (isProxyEnabled) proxyPasswordInput.trim() else "",
            customHeaders = if (isCustomHeadersEnabled) customHeadersInput.trim() else "",
            isAdaptivePolling = isAdaptivePollingInput,
            useJsRender = useJsRenderInput,
            jsRenderDelaySeconds = jsRenderDelaySecondsInput,
            minChangeWords = minChangeWordsInput
        )
    }

    fun validateUrl(scrollAndFocusOnForm: Boolean): String? {
        val cleanedUrl = sanitizeUrl(urlInput.trim())
        val errorRes = when {
            cleanedUrl.isBlank() -> R.string.error_enter_valid_url
            !isValidSiteUrlInput(cleanedUrl) -> R.string.error_invalid_url_format
            else -> null
        }

        if (errorRes != null) {
            urlErrorResId = errorRes
            if (scrollAndFocusOnForm) {
                val wasSiteCollapsed = "site" !in expandedSections
                if (wasSiteCollapsed) {
                    toggleSection("site")
                }
                coroutineScope.launch {
                    scrollState.animateScrollTo(0)
                    if (wasSiteCollapsed) {
                        delay(220.milliseconds)
                    }
                    try {
                        urlFocusRequester.requestFocus()
                    } catch (_: Exception) {}
                }
            }
            return null
        }

        urlErrorResId = null
        return cleanedUrl
    }

    fun showSheetMessage(resId: Int) {
        snackbarState?.showMessage(resources.getString(resId), tone = MutateSnackbarTone.ERROR)
    }

    fun requireValidUrlFromSheet(): String? {
        val cleaned = validateUrl(scrollAndFocusOnForm = false)
        if (cleaned == null) {
            showSheetMessage(urlErrorResId ?: R.string.error_enter_valid_url)
            return null
        }
        return formatUrlForTest(cleaned)
    }

    val localNetworkDeniedMsg = stringResource(R.string.error_local_network_permission)
    var pendingLocalNetworkAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingLocalNetworkProceedOnDeny by remember { mutableStateOf(false) }

    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingLocalNetworkAction
        val proceedOnDeny = pendingLocalNetworkProceedOnDeny
        pendingLocalNetworkAction = null
        pendingLocalNetworkProceedOnDeny = false

        if (granted) {
            action?.invoke()
        } else {
            snackbarState?.showMessage(
                message = localNetworkDeniedMsg,
                tone = MutateSnackbarTone.ERROR,
                duration = SnackbarDuration.Long
            )
            if (proceedOnDeny) {
                action?.invoke()
            }
        }
    }

    fun runWithLocalNetworkIfNeeded(
        targetUrl: String,
        proxyEnabled: Boolean = isProxyEnabled,
        proxyHost: String = proxyHostInput.trim(),
        allowProceedOnDeny: Boolean = false,
        action: () -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= 37 &&
            LocalNetworkHelper.isBlockedByLocalNetworkPermission(
                context = context,
                url = targetUrl,
                proxyHost = proxyHost,
                proxyEnabled = proxyEnabled
            )
        ) {
            pendingLocalNetworkAction = action
            pendingLocalNetworkProceedOnDeny = allowProceedOnDeny
            localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            action()
        }
    }

    fun performSubmit() {
        val cleanedUrl = validateUrl(scrollAndFocusOnForm = true) ?: return

        val finalName = nameInput.trim().ifBlank { getDomain(cleanedUrl) }
        val finalInterval = if (isCustomInterval) {
            val parsed = customIntervalInput.toLongOrNull() ?: 15L
            parsed.coerceAtLeast(15L)
        } else {
            selectedInterval.coerceAtLeast(15L)
        }

        if (isProxyEnabled) {
            val trimmedProxyHost = proxyHostInput.trim()
            val parsedProxyPort = proxyPortInput.trim().toIntOrNull()
            if (trimmedProxyHost.isBlank()) {
                if ("advanced" !in expandedSections) {
                    toggleSection("advanced")
                }
                showSheetMessage(R.string.error_proxy_host_required)
                showProxyBottomSheet = true
                return
            }
            if (parsedProxyPort == null || parsedProxyPort !in 1..65535) {
                if ("advanced" !in expandedSections) {
                    toggleSection("advanced")
                }
                showSheetMessage(R.string.error_proxy_port_invalid)
                showProxyBottomSheet = true
                return
            }
        }

        val finalProxyType = if (isProxyEnabled) proxyTypeInput else 0
        val finalProxyPort = if (isProxyEnabled) (proxyPortInput.trim().toIntOrNull() ?: 0) else 0

        val effectiveTriggerTypes = selectedTriggerTypes.ifEmpty { setOf(TriggerType.ANY_CHANGE) }
        val finalTriggerType = effectiveTriggerTypes.first()
        val finalTriggerTypes = effectiveTriggerTypes.joinToString(",") { it.code.toString() }

        val draft = SiteFormDraft(
            name = finalName,
            url = cleanedUrl,
            intervalMin = finalInterval,
            cssSelector = cssInput.trim(),
            ignoreSelector = ignoreCssInput.trim(),
            regexPattern = regexInput.trim(),
            keywords = keywordsInput.trim(),
            triggerType = finalTriggerType,
            category = categoryInput.trim(),
            colorTag = selectedColorTag,
            autoArchive = autoArchiveInput,
            isDesktopMode = isDesktopModeInput,
            isCustomSchedule = isCustomScheduleInput,
            scheduleDays = scheduleDaysInput,
            scheduleStartHour = scheduleStartHourInput,
            scheduleEndHour = scheduleEndHourInput,
            notifyOnErrors = notifyOnErrorsInput,
            proxyType = finalProxyType,
            proxyHost = if (isProxyEnabled) proxyHostInput.trim() else "",
            proxyPort = finalProxyPort,
            proxyUsername = if (isProxyEnabled) proxyUsernameInput.trim() else "",
            proxyPassword = if (isProxyEnabled) proxyPasswordInput.trim() else "",
            customHeaders = if (isCustomHeadersEnabled) customHeadersInput.trim() else "",
            isAdaptivePolling = isAdaptivePollingInput,
            useJsRender = useJsRenderInput,
            triggerTypes = finalTriggerTypes,
            numericThreshold = numericThresholdInput.trim(),
            keywordDisappeared = keywordDisappearedInput.trim(),
            numericGreaterThan = numericGreaterThanInput.trim(),
            jsRenderDelaySeconds = jsRenderDelaySecondsInput,
            minChangeWords = minChangeWordsInput
        )

        runWithLocalNetworkIfNeeded(
            targetUrl = formatUrlForTest(cleanedUrl),
            proxyEnabled = isProxyEnabled,
            proxyHost = proxyHostInput.trim(),
            allowProceedOnDeny = true
        ) {
            onConfirm(draft)
            if (resetOnConfirm) {
                draftExplicitlyCleared = true
                resetFields()
                if (!isEditMode) {
                    AddSiteDraftStore.clearDraft(appContext)
                }
            }
        }
    }

    fun requestDismiss() {
        if (hasUserModifications) {
            showDiscardConfirmDialog = true
        } else {
            if (resetOnConfirm) {
                draftExplicitlyCleared = true
                resetFields()
                if (!isEditMode) {
                    AddSiteDraftStore.clearDraft(appContext)
                }
            }
            onCancel()
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background

    val density = LocalDensity.current
    val showStatusIcon = showMonitoringStatusIcon && shouldShowMonitoringStatusIcon(
        masterMonitoringEnabled = masterMonitoringEnabled,
        isSleepModeActiveNow = isSleepModeActiveNow,
        onlyWifiEnabled = onlyWifiEnabled
    )
    val isTopActionsHidden = rememberScrollAutoHideState(
        scrollState = scrollState,
        enabled = true,
        resetKey = isTabVisible
    )
    var topActionsWidthPx by remember { mutableIntStateOf(0) }
    val topActionsReservedWidth = with(density) { topActionsWidthPx.toDp() }

    var backGestureProgress by remember { mutableFloatStateOf(0f) }
    val predictiveScale = 1f - (backGestureProgress * 0.08f)
    val predictiveCornerRadius = (backGestureProgress * 28).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = predictiveScale
                scaleY = predictiveScale
            }
            .clip(RoundedCornerShape(predictiveCornerRadius))
            .background(backgroundColor)
    ) {
        MutateScrollableBody(
            scrollState = scrollState,
            contentTopPadding = statusBarPadding + 4.dp,
            bottomIslandPadding = bottomPadding,
            applyImePadding = true,
            fadeBackgroundColor = backgroundColor
        ) {
            MutateScreenHeader(
                title = titleText,
                navigationIcon = if (isEditMode) {
                    {
                        val backLabel = stringResource(R.string.action_back)
                        MutateTooltipWrapper(
                            tooltipText = backLabel,
                            placement = MutateTooltipPlacement.BELOW
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    requestDismiss()
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                                    contentDescription = backLabel,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else null,
                actionsReservedWidth = topActionsReservedWidth
            )

            // 1. SITE
            MutateCardSection(
                title = stringResource(R.string.section_site),
                icon = Icons.Outlined.Language,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "site" in expandedSections,
                onToggleExpand = { toggleSection("site") },
                isSegmented = true
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MutateTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = stringResource(R.string.label_site_name),
                            showLabelAbove = true,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            trailingIcon = if (nameInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            nameInput = ""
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
                        AnimatedVisibility(
                            visible = LocalSectionExplanationExpanded.current,
                            enter = expandVertically(
                                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                expandFrom = Alignment.Top
                            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                            exit = shrinkVertically(
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                shrinkTowards = Alignment.Top
                            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                        ) {
                            Text(
                                text = stringResource(R.string.form_site_name_desc),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        MutateTextField(
                            value = urlInput,
                            onValueChange = { newText ->
                                urlInput = if (newText.length - urlInput.length > 5) sanitizeUrl(newText) else newText
                                if (urlErrorResId != null) {
                                    urlErrorResId = null
                                }
                            },
                            label = stringResource(R.string.label_url),
                            showLabelAbove = true,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusRequester = urlFocusRequester,
                            isError = urlErrorResId != null,
                            supportingText = urlErrorResId?.let { stringResource(it) },
                            trailingIcon = if (urlInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            urlInput = ""
                                            urlErrorResId = null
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
                        AnimatedVisibility(
                            visible = LocalSectionExplanationExpanded.current,
                            enter = expandVertically(
                                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                expandFrom = Alignment.Top
                            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                            exit = shrinkVertically(
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                shrinkTowards = Alignment.Top
                            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                        ) {
                            Text(
                                text = stringResource(R.string.form_site_url_desc),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                    }
                }
            }

            // 2. ORGANIZATION
            val generalCategoryText = stringResource(R.string.general_category)
            val currentGroupDisplayText = remember(categoryInput, generalCategoryText) {
                if (categoryInput.isBlank() || categoryInput.equals("General", ignoreCase = true)) {
                    generalCategoryText
                } else {
                    categoryInput
                }
            }

            val selectedTag = remember(selectedColorTag) { SiteColorTag.fromId(selectedColorTag) }
            val currentTagDisplayText = stringResource(selectedTag.labelRes)

            MutateCardSection(
                title = stringResource(R.string.section_organization),
                icon = Icons.Outlined.Folder,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "organization" in expandedSections,
                onToggleExpand = { toggleSection("organization") },
                isSegmented = true,
                wrapContentInCard = false
            ) {
                MutateTwoLinePickerRow(
                    title = stringResource(R.string.label_group),
                    valueText = currentGroupDisplayText,
                    description = stringResource(R.string.form_group_desc),
                    cardShape = mutateSegmentedCardShape(1, 3),
                    onClick = { showGroupBottomSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.label_tag),
                    valueText = currentTagDisplayText,
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_tag_desc),
                    cardShape = mutateSegmentedCardShape(2, 3),
                    leadingValueContent = {
                        if (selectedTag.id != 0) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(selectedTag.color)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .border(1.2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            )
                        }
                    },
                    onClick = { showTagBottomSheet = true }
                )
            }

            // 3. SCHEDULE
            val effectiveIntervalMinutes = remember(selectedInterval, isCustomInterval, customIntervalInput) {
                if (isCustomInterval && customIntervalInput.isNotBlank()) {
                    (customIntervalInput.toLongOrNull() ?: 15L).coerceAtLeast(15L)
                } else {
                    selectedInterval.coerceAtLeast(15L)
                }
            }
            val canUseAdaptivePolling = effectiveIntervalMinutes < 1440L

            MutateCardSection(
                title = stringResource(R.string.section_schedule),
                icon = Icons.Outlined.Schedule,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "schedule" in expandedSections,
                onToggleExpand = { toggleSection("schedule") },
                isSegmented = true,
                wrapContentInCard = false
            ) {
                MutateTwoLinePickerRow(
                    title = stringResource(R.string.label_interval_short),
                    valueText = currentIntervalDisplayText,
                    description = stringResource(R.string.form_interval_desc),
                    cardShape = mutateSegmentedCardShape(1, 4),
                    onClick = { showIntervalBottomSheet = true }
                )

                MutateSwitchRow(
                    label = stringResource(R.string.label_adaptive_short),
                    checked = canUseAdaptivePolling && isAdaptivePollingInput,
                    enabled = canUseAdaptivePolling,
                    description = stringResource(R.string.form_adaptive_desc),
                    cardShape = mutateSegmentedCardShape(2, 4),
                    onCheckedChange = { isChecked ->
                        if (canUseAdaptivePolling) {
                            isAdaptivePollingInput = isChecked
                        }
                    }
                )

                MutateTwoLineSwitchRow(
                    title = stringResource(R.string.label_custom_schedule_short),
                    subtitle = customScheduleDisplayText,
                    subtitleColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_custom_schedule_desc),
                    checked = isCustomScheduleInput,
                    cardShape = mutateSegmentedCardShape(3, 4),
                    onCheckedChange = { isChecked -> isCustomScheduleInput = isChecked },
                    onTextClick = { showCustomScheduleBottomSheet = true }
                )
            }

            // 4. FILTERS
            val notSelectedText = stringResource(R.string.filter_not_selected)

            MutateCardSection(
                title = stringResource(R.string.section_filters),
                icon = Icons.Outlined.TouchApp,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "filters" in expandedSections,
                onToggleExpand = { toggleSection("filters") },
                isSegmented = true,
                wrapContentInCard = false
            ) {
                MutateTwoLinePickerRow(
                    title = stringResource(R.string.label_filter_track),
                    valueText = cssInput.ifBlank { notSelectedText },
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_filter_track_desc),
                    cardShape = mutateSegmentedCardShape(1, 4),
                    onClick = {
                        trackSheetDraft = cssInput
                        showTrackBottomSheet = true
                    }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.label_filter_ignore),
                    valueText = ignoreCssInput.ifBlank { notSelectedText },
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_filter_ignore_desc),
                    cardShape = mutateSegmentedCardShape(2, 4),
                    onClick = {
                        ignoreSheetDraft = ignoreCssInput
                        showIgnoreBottomSheet = true
                    }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.label_filter_regex),
                    valueText = regexInput.ifBlank { notSelectedText },
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_filter_regex_desc),
                    cardShape = mutateSegmentedCardShape(3, 4),
                    onClick = { showRegexBottomSheet = true }
                )
            }

            // 5. CONDITION
            val notSelectedConditionText = stringResource(R.string.filter_not_selected)

            val triggerAnyChangeWords5 = stringResource(R.string.trigger_name_any_change_words_5)
            val triggerAnyChangeWords20 = stringResource(R.string.trigger_name_any_change_words_20)
            val triggerAnyChange = stringResource(R.string.trigger_name_any_change)
            val triggerTitle = stringResource(R.string.trigger_name_title)
            val triggerPageAvailable = stringResource(R.string.trigger_name_page_available)
            val triggerStock = stringResource(R.string.trigger_name_stock)
            val triggerPriceDrop = stringResource(R.string.trigger_name_price_drop)
            val triggerPriceIncrease = stringResource(R.string.trigger_name_price_increase)
            val triggerPriceAnyChange = stringResource(R.string.trigger_name_price_any_change)
            val triggerKeywordAppeared = stringResource(R.string.trigger_name_keyword_appeared)
            val triggerKeywordDisappeared = stringResource(R.string.trigger_name_keyword_disappeared)
            val triggerNumericLess = stringResource(R.string.trigger_name_numeric_less)
            val triggerNumericGreater = stringResource(R.string.trigger_name_numeric_greater)
            val triggerNumericIncreased = stringResource(R.string.trigger_name_numeric_increased)
            val triggerItemCount = stringResource(R.string.trigger_name_item_count)
            val triggerNewFile = stringResource(R.string.trigger_name_new_file)

            val baseText = remember(
                selectedTriggerTypes, minChangeWordsInput, notSelectedConditionText,
                triggerAnyChangeWords5, triggerAnyChangeWords20, triggerAnyChange, triggerTitle, triggerPageAvailable
            ) {
                val list = mutableListOf<String>()
                if (TriggerType.ANY_CHANGE in selectedTriggerTypes) {
                    val label = when (minChangeWordsInput) {
                        5 -> triggerAnyChangeWords5
                        20 -> triggerAnyChangeWords20
                        else -> triggerAnyChange
                    }
                    list.add(label)
                }
                if (TriggerType.TITLE in selectedTriggerTypes) list.add(triggerTitle)
                if (TriggerType.PAGE_AVAILABLE in selectedTriggerTypes) list.add(triggerPageAvailable)
                if (list.isEmpty()) notSelectedConditionText else list.joinToString(", ")
            }

            val goodsText = remember(
                selectedTriggerTypes, notSelectedConditionText,
                triggerStock, triggerPriceDrop, triggerPriceIncrease, triggerPriceAnyChange
            ) {
                val list = mutableListOf<String>()
                if (TriggerType.STOCK_STATUS in selectedTriggerTypes) list.add(triggerStock)
                if (TriggerType.PRICE_DROP in selectedTriggerTypes) list.add(triggerPriceDrop)
                if (TriggerType.PRICE_INCREASE in selectedTriggerTypes) list.add(triggerPriceIncrease)
                if (TriggerType.PRICE_ANY_CHANGE in selectedTriggerTypes) list.add(triggerPriceAnyChange)
                if (list.isEmpty()) notSelectedConditionText else list.joinToString(", ")
            }

            val keywordsText = remember(
                selectedTriggerTypes, keywordsInput, keywordDisappearedInput, notSelectedConditionText,
                triggerKeywordAppeared, triggerKeywordDisappeared
            ) {
                val list = mutableListOf<String>()
                if (TriggerType.KEYWORD_APPEARED in selectedTriggerTypes && keywordsInput.isNotBlank()) {
                    list.add("$triggerKeywordAppeared: $keywordsInput")
                }
                if (TriggerType.KEYWORD_DISAPPEARED in selectedTriggerTypes && keywordDisappearedInput.isNotBlank()) {
                    list.add("$triggerKeywordDisappeared: $keywordDisappearedInput")
                }
                if (list.isEmpty()) notSelectedConditionText else list.joinToString(", ")
            }

            val numericText = remember(
                selectedTriggerTypes, numericThresholdInput, numericGreaterThanInput, notSelectedConditionText,
                triggerNumericLess, triggerNumericGreater, triggerNumericIncreased
            ) {
                val list = mutableListOf<String>()
                if (TriggerType.NUMERIC_LESS_THAN in selectedTriggerTypes && numericThresholdInput.isNotBlank()) {
                    list.add("$triggerNumericLess: $numericThresholdInput")
                }
                if (TriggerType.NUMERIC_GREATER_THAN in selectedTriggerTypes && numericGreaterThanInput.isNotBlank()) {
                    list.add("$triggerNumericGreater: $numericGreaterThanInput")
                }
                if (TriggerType.NUMERIC_INCREASED in selectedTriggerTypes) {
                    list.add(triggerNumericIncreased)
                }
                if (list.isEmpty()) notSelectedConditionText else list.joinToString(", ")
            }

            val elementsText = remember(
                selectedTriggerTypes, notSelectedConditionText,
                triggerItemCount, triggerNewFile
            ) {
                val list = mutableListOf<String>()
                if (TriggerType.ITEM_COUNT in selectedTriggerTypes) list.add(triggerItemCount)
                if (TriggerType.NEW_FILE in selectedTriggerTypes) list.add(triggerNewFile)
                if (list.isEmpty()) notSelectedConditionText else list.joinToString(", ")
            }

            MutateCardSection(
                title = stringResource(R.string.section_condition),
                icon = Icons.Outlined.Notifications,
                hasExplanation = true,
                isCollapsible = true,
                isExpanded = "condition" in expandedSections,
                onToggleExpand = { toggleSection("condition") },
                isSegmented = true,
                wrapContentInCard = false
            ) {
                MutateTwoLinePickerRow(
                    title = stringResource(R.string.condition_group_base),
                    valueText = baseText,
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_cond_base_desc),
                    cardShape = mutateSegmentedCardShape(1, 6),
                    onClick = { showBaseChangesSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.condition_group_goods),
                    valueText = goodsText,
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_cond_goods_desc),
                    cardShape = mutateSegmentedCardShape(2, 6),
                    onClick = { showGoodsPricesSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.condition_group_keywords),
                    valueText = keywordsText,
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_cond_keywords_desc),
                    cardShape = mutateSegmentedCardShape(3, 6),
                    onClick = { showKeywordsSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.condition_group_numeric),
                    valueText = numericText,
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_cond_numeric_desc),
                    cardShape = mutateSegmentedCardShape(4, 6),
                    onClick = { showNumericSheet = true }
                )

                MutateTwoLinePickerRow(
                    title = stringResource(R.string.condition_group_elements),
                    valueText = elementsText,
                    valueColor = MaterialTheme.colorScheme.primary,
                    description = stringResource(R.string.form_cond_elements_desc),
                    cardShape = mutateSegmentedCardShape(5, 6),
                    onClick = { showElementsFilesSheet = true }
                )
            }

            // 6. ADVANCED
            val customHeadersDisplayText = remember(customHeadersInput, notSelectedText) {
                val lines = customHeadersInput.lines().filter { it.isNotBlank() }
                when {
                    lines.isEmpty() -> notSelectedText
                    lines.size == 1 -> lines.first().trim()
                    else -> "${lines.first().trim()} (+${lines.size - 1})"
                }
            }

            val proxyDisplayText = remember(proxyTypeInput, proxyHostInput, proxyPortInput, notSelectedText) {
                if (proxyHostInput.isBlank()) {
                    notSelectedText
                } else {
                    val typeStr = if (proxyTypeInput == 2) "SOCKS5" else "HTTP"
                    val portStr = if (proxyPortInput.isNotBlank()) ":$proxyPortInput" else ""
                    "$typeStr • ${proxyHostInput.trim()}$portStr"
                }
            }

            val effectiveJsDelaySec = if (jsRenderDelaySecondsInput > 0) jsRenderDelaySecondsInput else 1
            val jsDelayDisplayText = stringResource(R.string.js_delay_sub_val, effectiveJsDelaySec)

            Column(modifier = Modifier.fillMaxWidth()) {
                MutateCardSection(
                    title = stringResource(R.string.advanced),
                    icon = Icons.Outlined.Tune,
                    hasExplanation = true,
                    isCollapsible = true,
                    isExpanded = "advanced" in expandedSections,
                    onToggleExpand = { toggleSection("advanced") },
                    isSegmented = true,
                    wrapContentInCard = false
                ) {
                    MutateSwitchRow(
                        label = stringResource(R.string.label_notify_failures),
                        checked = notifyOnErrorsInput,
                        description = stringResource(R.string.form_notify_errors_desc),
                        cardShape = mutateSegmentedCardShape(1, 7),
                        onCheckedChange = { notifyOnErrorsInput = it }
                    )

                    MutateTwoLineSwitchRow(
                        title = stringResource(R.string.label_js_render),
                        subtitle = jsDelayDisplayText,
                        subtitleColor = MaterialTheme.colorScheme.primary,
                        description = stringResource(R.string.form_js_render_desc),
                        checked = useJsRenderInput,
                        cardShape = mutateSegmentedCardShape(2, 7),
                        onCheckedChange = { isChecked -> useJsRenderInput = isChecked },
                        onTextClick = { showJsDelayBottomSheet = true }
                    )

                    MutateSwitchRow(
                        label = stringResource(R.string.label_desktop_mode_short),
                        checked = isDesktopModeInput,
                        description = stringResource(R.string.form_desktop_desc),
                        cardShape = mutateSegmentedCardShape(3, 7),
                        onCheckedChange = { isDesktopModeInput = it }
                    )

                    MutateSwitchRow(
                        label = stringResource(R.string.label_wayback_machine),
                        checked = autoArchiveInput,
                        description = stringResource(R.string.form_wayback_desc),
                        cardShape = mutateSegmentedCardShape(4, 7),
                        onCheckedChange = { autoArchiveInput = it }
                    )

                    MutateTwoLineSwitchRow(
                        title = stringResource(R.string.label_http_headers),
                        subtitle = customHeadersDisplayText,
                        subtitleColor = MaterialTheme.colorScheme.primary,
                        description = stringResource(R.string.form_headers_desc),
                        checked = isCustomHeadersEnabled,
                        cardShape = mutateSegmentedCardShape(5, 7),
                        onCheckedChange = { isChecked ->
                            isCustomHeadersEnabled = isChecked
                            if (isChecked && customHeadersInput.isBlank()) {
                                showHeadersBottomSheet = true
                            }
                        },
                        onTextClick = { showHeadersBottomSheet = true }
                    )

                    MutateTwoLineSwitchRow(
                        title = stringResource(R.string.label_proxy_server),
                        subtitle = proxyDisplayText,
                        subtitleColor = MaterialTheme.colorScheme.primary,
                        description = stringResource(R.string.form_proxy_desc),
                        checked = isProxyEnabled,
                        cardShape = mutateSegmentedCardShape(6, 7),
                        onCheckedChange = { isChecked ->
                            isProxyEnabled = isChecked
                            val parsedPort = proxyPortInput.trim().toIntOrNull()
                            if (isChecked && (proxyHostInput.isBlank() || parsedPort == null || parsedPort !in 1..65535)) {
                                showProxyBottomSheet = true
                            }
                        },
                        onTextClick = { showProxyBottomSheet = true }
                    )
                }

                AnimatedVisibility(
                    visible = expandedSections.isNotEmpty() && hasUserModifications,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(
                        MaterialTheme.motionScheme.defaultSpatialSpec()
                    ),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(
                        MaterialTheme.motionScheme.fastSpatialSpec()
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MutateDualActionPill(
                            dismissText = stringResource(R.string.action_cancel),
                            onDismiss = { requestDismiss() },
                            confirmText = confirmButtonText,
                            onConfirm = { performSubmit() },
                            modifier = Modifier.widthIn(max = 420.dp),
                            height = 48.dp,
                        )
                    }
                }
            }
        }

        MutateStatusBarProtection(
            statusBarPadding = statusBarPadding,
            backgroundColor = backgroundColor,
            scrollState = scrollState,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        MutateTopActionIsland(
            scrollState = scrollState,
            statusBarPadding = statusBarPadding,
            isHidden = isTopActionsHidden,
            showDivider = showStatusIcon,
            isSingleAction = !showStatusIcon,
            onMeasuredWidthPx = { topActionsWidthPx = it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(15f),
            statusContent = if (showStatusIcon) {
                {
                    MutateMonitoringStatusIcon(
                        masterMonitoringEnabled = masterMonitoringEnabled,
                        isSleepModeActiveNow = isSleepModeActiveNow,
                        quietHoursEndHour = quietHoursEndHour,
                        onlyWifiEnabled = onlyWifiEnabled
                    )
                }
            } else null,
            actionContent = {
                MutateExpandAllButton(
                    isExpanded = hasAnyExpanded,
                    onClick = {
                        onToggleAllSections(SITE_FORM_ALL_SECTIONS, !hasAnyExpanded)
                    }
                )
            }
        )
    }

    fun buildPickerRequest(
        formattedUrl: String,
        title: String,
        allowMultiSelect: Boolean = false,
        initialSelectedSelectors: List<String> = emptyList(),
        hideQueuedOnAdd: Boolean = true
    ) = VisualPickerRequest(
        url = formattedUrl,
        title = title,
        isDesktopMode = isDesktopModeInput,
        customHeaders = if (isCustomHeadersEnabled) customHeadersInput.trim() else "",
        proxyConfig = if (isProxyEnabled) {
            WebViewProxyConfig(
                proxyType = proxyTypeInput,
                proxyHost = proxyHostInput.trim(),
                proxyPort = proxyPortInput.toIntOrNull() ?: 0,
                proxyUsername = proxyUsernameInput.trim(),
                proxyPassword = proxyPasswordInput.trim()
            )
        } else WebViewProxyConfig(),
        allowMultiSelect = allowMultiSelect,
        initialSelectedSelectors = initialSelectedSelectors,
        hideQueuedOnAdd = hideQueuedOnAdd
    )

    if (showGroupBottomSheet) {
        SiteGroupPickerSheet(
            existingCategories = existingCategories,
            currentCategory = categoryInput,
            onSelectCategory = { categoryInput = it },
            onDismiss = { showGroupBottomSheet = false }
        )
    }

    if (showTagBottomSheet) {
        SiteTagPickerSheet(
            selectedColorTag = selectedColorTag,
            onTagSelected = { selectedColorTag = it },
            onDismiss = { showTagBottomSheet = false }
        )
    }

    if (showIntervalBottomSheet) {
        SiteIntervalPickerSheet(
            selectedInterval = selectedInterval,
            isCustomInterval = isCustomInterval,
            customIntervalInput = customIntervalInput,
            fallbackIntervalMin = targetPage?.checkIntervalMin ?: 15L,
            onApply = { intervalMin, isCustom, customInput ->
                selectedInterval = intervalMin
                isCustomInterval = isCustom
                customIntervalInput = customInput
            },
            onDismiss = { showIntervalBottomSheet = false }
        )
    }

    if (showCustomScheduleBottomSheet) {
        SiteCustomScheduleSheet(
            scheduleDays = scheduleDaysInput,
            scheduleStartHour = scheduleStartHourInput,
            scheduleEndHour = scheduleEndHourInput,
            onScheduleDaysChanged = {
                scheduleDaysInput = it
                isCustomScheduleInput = true
            },
            onStartHourChanged = {
                scheduleStartHourInput = it
                isCustomScheduleInput = true
            },
            onEndHourChanged = {
                scheduleEndHourInput = it
                isCustomScheduleInput = true
            },
            onDismiss = { showCustomScheduleBottomSheet = false }
        )
    }

    if (showTrackBottomSheet && !isVisualPickerOpen) {
        val trackTargetKey = "${formScope}_track"
        SiteTrackFilterSheet(
            initialCss = trackSheetDraft,
            pendingPickedSelector = if (pendingPickedTarget == trackTargetKey) pendingPickedSelector else null,
            onConsumePickedSelector = onConsumePickedSelector,
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl, selector ->
                buildTestPage(formattedUrl = formattedUrl, cssSelector = selector)
            },
            onRequestVisualPicker = { formattedUrl, title, currentInput ->
                trackSheetDraft = currentInput
                val existingCss = WebPageContentFetcher.parseTrackSelectors(currentInput)
                runWithLocalNetworkIfNeeded(targetUrl = formattedUrl) {
                    onRequestVisualPicker(
                        trackTargetKey,
                        buildPickerRequest(
                            formattedUrl = formattedUrl,
                            title = title,
                            allowMultiSelect = true,
                            initialSelectedSelectors = existingCss,
                            hideQueuedOnAdd = false
                        )
                    )
                }
            },
            onApplyAndDismiss = {
                cssInput = it
                showTrackBottomSheet = false
            }
        )
    }

    if (showIgnoreBottomSheet && !isVisualPickerOpen) {
        val ignoreTargetKey = "${formScope}_ignore"
        SiteIgnoreFilterSheet(
            initialIgnore = ignoreSheetDraft,
            pendingPickedSelector = if (pendingPickedTarget == ignoreTargetKey) pendingPickedSelector else null,
            onConsumePickedSelector = onConsumePickedSelector,
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl, ignoreRule ->
                buildTestPage(formattedUrl = formattedUrl, cssSelector = ignoreRule, ignoreSelector = "")
            },
            onRequestVisualPicker = { formattedUrl, title, currentInput ->
                ignoreSheetDraft = currentInput
                val existingCss = WebPageContentFetcher
                    .parseIgnoreRules(currentInput)
                    .cssSelectors
                runWithLocalNetworkIfNeeded(targetUrl = formattedUrl) {
                    onRequestVisualPicker(
                        ignoreTargetKey,
                        buildPickerRequest(
                            formattedUrl = formattedUrl,
                            title = title,
                            allowMultiSelect = true,
                            initialSelectedSelectors = existingCss
                        )
                    )
                }
            },
            onShowError = { resId -> showSheetMessage(resId) },
            onApplyAndDismiss = {
                ignoreCssInput = it
                showIgnoreBottomSheet = false
            }
        )
    }

    if (showJsDelayBottomSheet) {
        SiteJsDelaySheet(
            jsRenderDelaySeconds = jsRenderDelaySecondsInput,
            onDelaySelected = {
                jsRenderDelaySecondsInput = it
                useJsRenderInput = true
            },
            onDismiss = { showJsDelayBottomSheet = false }
        )
    }

    if (showRegexBottomSheet) {
        SiteRegexFilterSheet(
            initialRegex = regexInput,
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl, pattern ->
                buildTestPage(formattedUrl = formattedUrl, regexPattern = pattern)
            },
            onApplyAndDismiss = {
                regexInput = it
                showRegexBottomSheet = false
            }
        )
    }

    if (showHeadersBottomSheet) {
        SiteHeadersSheet(
            initialHeaders = customHeadersInput,
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl -> buildTestPage(formattedUrl = formattedUrl) },
            onApplyAndDismiss = { headers ->
                val changed = headers != customHeadersInput
                customHeadersInput = headers
                if (customHeadersInput.isBlank()) {
                    isCustomHeadersEnabled = false
                } else if (changed) {
                    isCustomHeadersEnabled = true
                }
                showHeadersBottomSheet = false
            }
        )
    }

    if (showProxyBottomSheet) {
        SiteProxySheet(
            initialProxyType = proxyTypeInput,
            initialProxyHost = proxyHostInput,
            initialProxyPort = proxyPortInput,
            initialProxyUsername = proxyUsernameInput,
            initialProxyPassword = proxyPasswordInput,
            rawSiteUrl = urlInput,
            onFormatUrl = { formatUrlForTest(it) },
            onBuildTestPage = { formattedUrl -> buildTestPage(formattedUrl = formattedUrl) },
            onApplyAndDismiss = { type, host, port, username, password ->
                val changed = type != proxyTypeInput ||
                        host != proxyHostInput ||
                        port != proxyPortInput ||
                        username != proxyUsernameInput ||
                        password != proxyPasswordInput
                proxyTypeInput = type
                proxyHostInput = host
                proxyPortInput = port
                proxyUsernameInput = username
                proxyPasswordInput = password
                val parsedPort = proxyPortInput.trim().toIntOrNull()
                if (proxyHostInput.isBlank() || parsedPort == null || parsedPort !in 1..65535) {
                    isProxyEnabled = false
                } else if (changed) {
                    isProxyEnabled = true
                }
                showProxyBottomSheet = false
            }
        )
    }

    if (showBaseChangesSheet) {
        SiteBaseConditionsSheet(
            selectedTriggerTypes = selectedTriggerTypes,
            minChangeWords = minChangeWordsInput,
            onUpdate = { triggers, minWords ->
                selectedTriggerTypes = triggers
                minChangeWordsInput = minWords
            },
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl -> buildTestPage(formattedUrl = formattedUrl) },
            onDismiss = { showBaseChangesSheet = false }
        )
    }

    if (showGoodsPricesSheet) {
        SiteGoodsConditionsSheet(
            selectedTriggerTypes = selectedTriggerTypes,
            onUpdateTriggers = { selectedTriggerTypes = it },
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl -> buildTestPage(formattedUrl = formattedUrl) },
            onDismiss = { showGoodsPricesSheet = false }
        )
    }

    if (showKeywordsSheet) {
        SiteKeywordsConditionsSheet(
            initialKeywords = keywordsInput,
            initialKeywordDisappeared = keywordDisappearedInput,
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl, appeared, disappeared ->
                buildTestPage(
                    formattedUrl = formattedUrl,
                    keywords = appeared,
                    keywordDisappeared = disappeared
                )
            },
            onApplyAndDismiss = { appeared, disappeared ->
                keywordsInput = appeared
                keywordDisappearedInput = disappeared
                val updated = selectedTriggerTypes.toMutableSet()
                if (appeared.isNotBlank()) {
                    updated.add(TriggerType.KEYWORD_APPEARED)
                    updated.remove(TriggerType.ANY_CHANGE)
                } else {
                    updated.remove(TriggerType.KEYWORD_APPEARED)
                }
                if (disappeared.isNotBlank()) {
                    updated.add(TriggerType.KEYWORD_DISAPPEARED)
                    updated.remove(TriggerType.ANY_CHANGE)
                } else {
                    updated.remove(TriggerType.KEYWORD_DISAPPEARED)
                }
                selectedTriggerTypes = updated
                showKeywordsSheet = false
            }
        )
    }

    if (showNumericSheet) {
        SiteNumericConditionsSheet(
            initialLessThan = numericThresholdInput,
            initialGreaterThan = numericGreaterThanInput,
            selectedTriggerTypes = selectedTriggerTypes,
            onToggleIncreased = {
                selectedTriggerTypes = if (TriggerType.NUMERIC_INCREASED in selectedTriggerTypes) {
                    selectedTriggerTypes - TriggerType.NUMERIC_INCREASED
                } else {
                    (selectedTriggerTypes - TriggerType.ANY_CHANGE) + TriggerType.NUMERIC_INCREASED
                }
            },
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl, less, greater ->
                buildTestPage(
                    formattedUrl = formattedUrl,
                    numericLess = less,
                    numericGreater = greater
                )
            },
            onApplyAndDismiss = { less, greater ->
                numericThresholdInput = less
                numericGreaterThanInput = greater
                val updated = selectedTriggerTypes.toMutableSet()
                if (less.isNotBlank()) {
                    updated.add(TriggerType.NUMERIC_LESS_THAN)
                    updated.remove(TriggerType.ANY_CHANGE)
                } else {
                    updated.remove(TriggerType.NUMERIC_LESS_THAN)
                }
                if (greater.isNotBlank()) {
                    updated.add(TriggerType.NUMERIC_GREATER_THAN)
                    updated.remove(TriggerType.ANY_CHANGE)
                } else {
                    updated.remove(TriggerType.NUMERIC_GREATER_THAN)
                }
                selectedTriggerTypes = updated
                showNumericSheet = false
            }
        )
    }

    if (showElementsFilesSheet) {
        SiteElementsConditionsSheet(
            selectedTriggerTypes = selectedTriggerTypes,
            onUpdateTriggers = { selectedTriggerTypes = it },
            onRequireValidUrl = { requireValidUrlFromSheet() },
            onRunWithLocalNetwork = { url, action ->
                runWithLocalNetworkIfNeeded(targetUrl = url, action = action)
            },
            onBuildTestPage = { formattedUrl -> buildTestPage(formattedUrl = formattedUrl) },
            onDismiss = { showElementsFilesSheet = false }
        )
    }

    PredictiveBackHandler(enabled = isBackHandlerEnabled) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                backGestureProgress = backEvent.progress
            }
            requestDismiss()
        } catch (_: CancellationException) {
        } finally {
            backGestureProgress = 0f
        }
    }

    if (showDiscardConfirmDialog) {
        MutateConfirmDialog(
            title = discardDialogTitle,
            message = discardDialogMessage,
            dismissButtonText = stringResource(R.string.action_stay),
            confirmButtonText = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                showDiscardConfirmDialog = false
                if (resetOnConfirm) {
                    draftExplicitlyCleared = true
                    resetFields()
                    if (!isEditMode) {
                        AddSiteDraftStore.clearDraft(appContext)
                    }
                }
                onCancel()
            },
            onDismiss = { showDiscardConfirmDialog = false }
        )
    }

    if (!isEditMode && showOverwriteConfirmDialog) {
        MutateConfirmDialog(
            title = stringResource(R.string.dialog_unsaved_shared_title),
            message = stringResource(R.string.dialog_unsaved_shared_msg),
            dismissButtonText = stringResource(R.string.dialog_unsaved_keep),
            confirmButtonText = stringResource(R.string.dialog_unsaved_replace),
            isDestructive = true,
            onConfirm = {
                draftExplicitlyCleared = true
                resetFields()
                AddSiteDraftStore.clearDraft(appContext)
                urlInput = pendingIncomingUrl.orEmpty()
                nameInput = pendingIncomingName.orEmpty()
                pendingIncomingUrl = null
                pendingIncomingName = null
                showOverwriteConfirmDialog = false
                onConsumeSharedIntent()
            },
            onDismiss = {
                pendingIncomingUrl = null
                pendingIncomingName = null
                showOverwriteConfirmDialog = false
                onConsumeSharedIntent()
            }
        )
    }
}