package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteFormDraft
import com.serhiizbarazkyi.mutate.util.VisualPickerRequest

@Composable
fun AddWebPageForm(
    scrollState: ScrollState = rememberScrollState(),
    statusBarPadding: Dp,
    bottomIslandPadding: Dp,
    existingCategories: List<String>,
    expandedSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onToggleAllSections: (allKeys: Set<String>, expand: Boolean) -> Unit,
    isActive: Boolean = true,
    initialUrl: String = "",
    isTabVisible: Boolean = true,
    initialName: String = "",
    masterMonitoringEnabled: Boolean = true,
    isSleepModeActiveNow: Boolean = false,
    quietHoursEndHour: Int = 7,
    onlyWifiEnabled: Boolean = false,
    isVisualPickerOpen: Boolean = false,
    resetTrigger: Int = 0,
    onRestoreExpandedSections: (Set<String>) -> Unit = {},
    onHasUnsavedChanges: (Boolean) -> Unit = {},
    pendingPickedTarget: String? = null,
    pendingPickedSelector: String? = null,
    onConsumePickedSelector: () -> Unit = {},
    onSubmit: (SiteFormDraft) -> Unit,
    onNavigateBack: () -> Unit,
    onRequestVisualPicker: (targetKey: String, request: VisualPickerRequest) -> Unit,
    onConsumeSharedIntent: () -> Unit = {}
) {
    SiteFormContent(
        targetPage = null,
        titleText = stringResource(R.string.title_new_site),
        confirmButtonText = stringResource(R.string.action_add),
        discardDialogTitle = stringResource(R.string.dialog_cancel_add_title),
        discardDialogMessage = stringResource(R.string.dialog_cancel_add_msg),
        scrollState = scrollState,
        statusBarPadding = statusBarPadding,
        bottomPadding = bottomIslandPadding,
        existingCategories = existingCategories,
        expandedSections = expandedSections,
        onToggleSection = onToggleSection,
        onToggleAllSections = onToggleAllSections,
        initialUrl = initialUrl,
        initialName = initialName,
        isBackHandlerEnabled = isActive,
        isTabVisible = isTabVisible,
        showMonitoringStatusIcon = true,
        masterMonitoringEnabled = masterMonitoringEnabled,
        isSleepModeActiveNow = isSleepModeActiveNow,
        quietHoursEndHour = quietHoursEndHour,
        onlyWifiEnabled = onlyWifiEnabled,
        resetOnConfirm = true,
        formScope = "add",
        isVisualPickerOpen = isVisualPickerOpen,
        resetTrigger = resetTrigger,
        onRestoreExpandedSections = onRestoreExpandedSections,
        onHasUnsavedChanges = onHasUnsavedChanges,
        pendingPickedTarget = pendingPickedTarget,
        pendingPickedSelector = pendingPickedSelector,
        onConsumePickedSelector = onConsumePickedSelector,
        onConfirm = { draft ->
            onSubmit(draft)
            onNavigateBack()
        },
        onCancel = onNavigateBack,
        onRequestVisualPicker = onRequestVisualPicker,
        onConsumeSharedIntent = onConsumeSharedIntent
    )
}