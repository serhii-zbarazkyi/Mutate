package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.theme.MutateChipItem
import com.serhiizbarazkyi.mutate.ui.theme.MutateConfirmDialog
import com.serhiizbarazkyi.mutate.ui.theme.MutateDualActionPill
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpressiveChipFlow
import com.serhiizbarazkyi.mutate.ui.theme.MutateIntervalSelectionBlock
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateSwitch
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding

private val BATCH_PRESET_INTERVALS = setOf(15L, 30L, 60L, 120L, 240L, 720L, 1440L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchEditDialog(
    selectedPages: List<WebPage> = emptyList(),
    existingCategories: List<String>,
    onHasUnsavedChanges: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        newCategory: String?,
        newIntervalMin: Long?,
        newColorTag: Int?,
        newActive: Boolean?
    ) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val generalCategoryText = stringResource(R.string.general_category)

    val allCategories = remember(existingCategories) {
        val list = mutableListOf("General")
        existingCategories.forEach { cat ->
            if (!cat.equals("General", ignoreCase = true) && cat.isNotBlank()) {
                list.add(cat)
            }
        }
        list
    }

    val normalizedCategories = remember(selectedPages) {
        selectedPages.map { it.category.trim().ifBlank { "General" } }
    }
    val firstCategory = normalizedCategories.firstOrNull()
    val allSameCategory = selectedPages.isNotEmpty() &&
            firstCategory != null &&
            normalizedCategories.all { it.equals(firstCategory, ignoreCase = true) }

    var selectedExistingCategory by rememberSaveable {
        mutableStateOf(if (allSameCategory) firstCategory else null)
    }
    var newCategoryInput by rememberSaveable { mutableStateOf("") }
    var hasUserChangedCategory by rememberSaveable { mutableStateOf(false) }
    val initialSelectedCategory = remember(allSameCategory, firstCategory) {
        if (allSameCategory) firstCategory else null
    }
    var isCreatingNewGroup by rememberSaveable { mutableStateOf(false) }
    val isNewGroupActive = isCreatingNewGroup || newCategoryInput.isNotBlank()

    val firstTag = selectedPages.firstOrNull()?.colorTag ?: 0
    val allSameTag = selectedPages.isNotEmpty() && selectedPages.all { it.colorTag == firstTag }
    var selectedColorTag by rememberSaveable { mutableIntStateOf(if (allSameTag) firstTag else -1) }
    var hasUserChangedTag by rememberSaveable { mutableStateOf(false) }

    val allActiveInitially = selectedPages.isNotEmpty() && selectedPages.all { it.isActive }
    var isActiveState by rememberSaveable { mutableStateOf(allActiveInitially) }
    var hasUserChangedActive by rememberSaveable { mutableStateOf(false) }

    val firstInterval = selectedPages.firstOrNull()?.checkIntervalMin?.coerceAtLeast(15L)
    val allSameInterval = selectedPages.isNotEmpty() &&
            selectedPages.all { it.checkIntervalMin.coerceAtLeast(15L) == firstInterval }
    val isInitialCustomInterval = allSameInterval && firstInterval != null && firstInterval !in BATCH_PRESET_INTERVALS

    var selectedInterval by rememberSaveable {
        mutableStateOf(
            when {
                !allSameInterval || firstInterval == null -> null
                isInitialCustomInterval -> -1L
                else -> firstInterval
            }
        )
    }
    var customMinutesInput by rememberSaveable {
        mutableStateOf(if (isInitialCustomInterval) firstInterval.toString() else "")
    }
    var hasUserChangedInterval by rememberSaveable { mutableStateOf(false) }

    val allSameActive = selectedPages.isNotEmpty() && selectedPages.all { it.isActive == allActiveInitially }
    var showDiscardConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val resolvedCategory = if (!hasUserChangedCategory) {
        null
    } else if (newCategoryInput.isNotBlank()) {
        val trimmed = newCategoryInput.trim()
        if (trimmed.equals(generalCategoryText, ignoreCase = true) || trimmed.equals("General", ignoreCase = true)) {
            "General"
        } else {
            trimmed
        }
    } else {
        selectedExistingCategory
    }

    val resolvedInterval = if (!hasUserChangedInterval) {
        null
    } else if (customMinutesInput.isNotBlank()) {
        customMinutesInput.toLongOrNull()?.coerceAtLeast(15L)
    } else if (selectedInterval != null && selectedInterval != -1L) {
        selectedInterval
    } else null

    val resolvedColorTag = if (hasUserChangedTag && selectedColorTag != -1) selectedColorTag else null
    val resolvedActive = if (hasUserChangedActive) isActiveState else null

    val hasUnsavedChanges =
        (resolvedCategory != null && (!allSameCategory || !resolvedCategory.equals(firstCategory, ignoreCase = false))) ||
                (resolvedInterval != null && (!allSameInterval || resolvedInterval != firstInterval)) ||
                (resolvedColorTag != null && (!allSameTag || resolvedColorTag != firstTag)) ||
                (resolvedActive != null && (!allSameActive || resolvedActive != allActiveInitially))

    LaunchedEffect(hasUnsavedChanges) {
        onHasUnsavedChanges(hasUnsavedChanges)
    }

    fun saveAndDismiss() {
        // Save only if user explicitly modified at least one parameter
        if (resolvedCategory != null || resolvedInterval != null || resolvedColorTag != null || resolvedActive != null) {
            onSave(resolvedCategory, resolvedInterval, resolvedColorTag, resolvedActive)
        }
        onDismiss()
    }

    fun requestDismiss() {
        if (hasUnsavedChanges) {
            showDiscardConfirmDialog = true
        } else {
            onDismiss()
        }
    }

    val navBarPadding = rememberStableNavBarBottomPadding()

    MutateModalBottomSheet(
        onDismissRequest = onDismiss,
        canDismissImmediately = !hasUnsavedChanges,
        onAttemptDismiss = { showDiscardConfirmDialog = true }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            // 1. Pinned header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                MutateSheetHeader(
                    title = stringResource(R.string.title_selected_sites),
                    subtitle = stringResource(R.string.batch_editing_sheet_hint)
                )
            }

            val scrollState = rememberScrollState()
            val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
            val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)
            val clearFocusOnUserScroll = remember(focusManager) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (source == NestedScrollSource.UserInput && kotlin.math.abs(available.y) > 2f) {
                            focusManager.clearFocus()
                        }
                        return Offset.Zero
                    }
                }
            }

            // 2. Scrollable body
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(bottom = effectiveBottomPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .nestedScroll(clearFocusOnUserScroll)
                        .verticalScroll(scrollState)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            focusManager.clearFocus()
                        }
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            bottom = MutateSheetDefaults.bottomPadding
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Folder Section
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.label_group),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                        )

                        val categoryChipItems = allCategories.map { cat ->
                            val isGeneral = cat.equals("General", ignoreCase = true)
                            val displayName = if (isGeneral) generalCategoryText else cat
                            val isSelected = !isNewGroupActive &&
                                    selectedExistingCategory?.equals(cat, ignoreCase = true) == true

                            MutateChipItem(
                                key = cat,
                                label = displayName,
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    focusManager.clearFocus()
                                    isCreatingNewGroup = false
                                    newCategoryInput = ""
                                    val nextSelected = if (isSelected) null else cat
                                    selectedExistingCategory = nextSelected
                                    hasUserChangedCategory = nextSelected != null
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
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                focusManager.clearFocus()
                                if (isNewGroupActive) {
                                    isCreatingNewGroup = false
                                    newCategoryInput = ""
                                    selectedExistingCategory = initialSelectedCategory
                                    hasUserChangedCategory = false
                                } else {
                                    isCreatingNewGroup = true
                                    selectedExistingCategory = null
                                    hasUserChangedCategory = false
                                }
                            }
                        )
                        MutateExpressiveChipFlow(items = categoryChipItems)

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
                                    value = newCategoryInput,
                                    onValueChange = { input ->
                                        newCategoryInput = input
                                        hasUserChangedCategory = input.isNotBlank() || selectedExistingCategory != null
                                        if (input.isNotBlank()) {
                                            selectedExistingCategory = null
                                        }
                                    },
                                    label = stringResource(R.string.label_group_name),
                                    trailingIcon = if (newCategoryInput.isNotEmpty()) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    newCategoryInput = ""
                                                    hasUserChangedCategory = selectedExistingCategory != null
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
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 2. Tag Section
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_tag),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 2.dp)
                        )

                        val tagChipItems = SiteColorTag.entries.map { tag ->
                            MutateChipItem(
                                key = tag.id,
                                label = stringResource(tag.labelRes),
                                selected = selectedColorTag == tag.id,
                                dotColor = tag.color.takeIf { tag != SiteColorTag.NONE },
                                hasOutlineDot = tag == SiteColorTag.NONE,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    focusManager.clearFocus()
                                    val nextTag = if (selectedColorTag == tag.id) -1 else tag.id
                                    selectedColorTag = nextTag
                                    hasUserChangedTag = nextTag != -1
                                }
                            )
                        }
                        MutateExpressiveChipFlow(items = tagChipItems)
                    }

                    // 3. Auto-check Section
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_interval_short),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 2.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MutateShapes.small)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    focusManager.clearFocus()
                                    hasUserChangedActive = true
                                    isActiveState = !isActiveState
                                }
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_sites_auto_check),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 2.dp)
                            )

                            MutateSwitch(
                                checked = isActiveState,
                                onCheckedChange = { isChecked ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    focusManager.clearFocus()
                                    hasUserChangedActive = true
                                    isActiveState = isChecked
                                }
                            )
                        }

                        MutateIntervalSelectionBlock(
                            selectedInterval = selectedInterval,
                            customMinutesInput = customMinutesInput,
                            onIntervalSelected = {
                                hasUserChangedInterval = true
                                selectedInterval = it
                            },
                            onCustomMinutesChanged = {
                                hasUserChangedInterval = true
                                customMinutesInput = it
                            },
                            onCustomDone = { focusManager.clearFocus() }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    MutateDualActionPill(
                        dismissText = stringResource(R.string.action_cancel),
                        onDismiss = { requestDismiss() },
                        confirmText = stringResource(R.string.action_save),
                        onConfirm = { saveAndDismiss() },
                        height = 48.dp,
                    )
                }
            }
        }
    }

    if (showDiscardConfirmDialog) {
        MutateConfirmDialog(
            title = stringResource(R.string.dialog_cancel_edit_title),
            message = stringResource(R.string.dialog_cancel_edit_msg),
            dismissButtonText = stringResource(R.string.action_stay),
            confirmButtonText = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                showDiscardConfirmDialog = false
                focusManager.clearFocus(force = true)
                onDismiss()
            },
            onDismiss = { showDiscardConfirmDialog = false }
        )
    }
}