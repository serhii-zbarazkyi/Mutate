package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteFormDraft
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.util.VisualPickerRequest

@Composable
fun EditWebPageDialog(
    targetPage: WebPage,
    existingCategories: List<String>,
    appBlocksMode: Int = 0,
    isBackHandlerEnabled: Boolean = true,
    isDialogVisible: Boolean = true,
    isVisualPickerOpen: Boolean = false,
    pendingPickedTarget: String? = null,
    pendingPickedSelector: String? = null,
    onConsumePickedSelector: () -> Unit = {},
    onHasUnsavedChanges: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (webPage: WebPage, draft: SiteFormDraft) -> Unit,
    onRequestVisualPicker: (targetKey: String, request: VisualPickerRequest) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var expandedSections by rememberSaveable(
        appBlocksMode,
        stateSaver = listSaver(
            save = { it.toList() },
            restore = { it.toSet() }
        )
    ) {
        mutableStateOf(if (appBlocksMode != 0) SITE_FORM_ALL_SECTIONS else emptySet())
    }

    val currentStatusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var stableStatusBarPadding by remember { mutableStateOf(currentStatusBarPadding) }
    if (currentStatusBarPadding > 0.dp) {
        stableStatusBarPadding = currentStatusBarPadding
    }
    val statusBarPadding = if (currentStatusBarPadding > 0.dp) currentStatusBarPadding else stableStatusBarPadding
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    SiteFormContent(
        targetPage = targetPage,
        titleText = stringResource(R.string.title_edit_site),
        confirmButtonText = stringResource(R.string.action_save),
        discardDialogTitle = stringResource(R.string.dialog_cancel_edit_title),
        discardDialogMessage = stringResource(R.string.dialog_cancel_edit_msg),
        statusBarPadding = statusBarPadding,
        bottomPadding = navBarPadding + 64.dp,
        existingCategories = existingCategories,
        expandedSections = expandedSections,
        onToggleSection = { key ->
            expandedSections = if (key in expandedSections) {
                expandedSections - key
            } else {
                expandedSections + key
            }
        },
        onToggleAllSections = { allKeys, expand ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            expandedSections = if (expand) allKeys else emptySet()
        },
        isBackHandlerEnabled = isBackHandlerEnabled,
        isTabVisible = isDialogVisible,
        showMonitoringStatusIcon = false,
        resetOnConfirm = false,
        formScope = "edit",
        isVisualPickerOpen = isVisualPickerOpen,
        onHasUnsavedChanges = onHasUnsavedChanges,
        pendingPickedTarget = pendingPickedTarget,
        pendingPickedSelector = pendingPickedSelector,
        onConsumePickedSelector = onConsumePickedSelector,
        onConfirm = { draft ->
            onSave(targetPage, draft)
            onDismiss()
        },
        onCancel = onDismiss,
        onRequestVisualPicker = onRequestVisualPicker
    )
}