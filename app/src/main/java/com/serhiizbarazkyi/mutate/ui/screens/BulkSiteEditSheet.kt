package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.abs

private val BULK_PRESET_INTERVALS = setOf(15L, 30L, 60L, 120L, 240L, 720L, 1440L)

private fun normalizeCategoryInput(raw: String, generalCategoryText: String): String {
    val trimmed = raw.trim()
    return if (trimmed.equals(generalCategoryText, ignoreCase = true) ||
        trimmed.equals("General", ignoreCase = true)
    ) {
        "General"
    } else {
        trimmed
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BulkSiteEditBottomSheet(
    title: String,
    subtitle: String,
    pages: List<WebPage>,
    existingCategories: List<String>,
    currentGroupCategory: String? = null,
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
    val isGroupMode = currentGroupCategory != null

    val allCategories = remember(existingCategories, currentGroupCategory) {
        val list = mutableListOf("General")
        existingCategories.forEach { cat ->
            if (!cat.equals("General", ignoreCase = true) && cat.isNotBlank()) {
                list.add(cat)
            }
        }
        if (!currentGroupCategory.isNullOrBlank() &&
            !currentGroupCategory.equals("General", ignoreCase = true) &&
            list.none { it.equals(currentGroupCategory, ignoreCase = true) }
        ) {
            list.add(currentGroupCategory)
        }
        list
    }

    val normalizedCurrentCategory = remember(currentGroupCategory) {
        currentGroupCategory?.trim()?.ifBlank { "General" }
    }
    val normalizedCategories = remember(pages) {
        pages.map { it.category.trim().ifBlank { "General" } }
    }
    val firstCategory = normalizedCategories.firstOrNull()
    val allSameCategory = pages.isNotEmpty() &&
            firstCategory != null &&
            normalizedCategories.all { it.equals(firstCategory, ignoreCase = true) }
    val initialSelectedCategory = remember(isGroupMode, normalizedCurrentCategory, allSameCategory, firstCategory) {
        when {
            isGroupMode -> normalizedCurrentCategory
            allSameCategory -> firstCategory
            else -> null
        }
    }

    var selectedExistingCategory by rememberSaveable { mutableStateOf(initialSelectedCategory) }
    var newCategoryInput by rememberSaveable { mutableStateOf("") }
    var hasUserChangedCategory by rememberSaveable { mutableStateOf(false) }
    var isCreatingNewGroup by rememberSaveable { mutableStateOf(false) }
    val isNewGroupActive = isCreatingNewGroup || newCategoryInput.isNotBlank()

    val firstTag = pages.firstOrNull()?.colorTag ?: 0
    val allSameTag = pages.isNotEmpty() && pages.all { it.colorTag == firstTag }
    var selectedColorTag by rememberSaveable { mutableIntStateOf(if (allSameTag) firstTag else -1) }
    var hasUserChangedTag by rememberSaveable { mutableStateOf(false) }

    val allActiveInitially = pages.isNotEmpty() && pages.all { it.isActive }
    var isActiveState by rememberSaveable { mutableStateOf(allActiveInitially) }
    var hasUserChangedActive by rememberSaveable { mutableStateOf(false) }

    val firstInterval = pages.firstOrNull()?.checkIntervalMin?.coerceAtLeast(15L)
    val allSameInterval = pages.isNotEmpty() &&
            pages.all { it.checkIntervalMin.coerceAtLeast(15L) == firstInterval }
    val isInitialCustomInterval = allSameInterval && firstInterval != null && firstInterval !in BULK_PRESET_INTERVALS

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

    val allSameActive = pages.isNotEmpty() && pages.all { it.isActive == allActiveInitially }
    var showDiscardConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val resolvedCategory = when {
        isGroupMode -> {
            if (newCategoryInput.isNotBlank()) {
                normalizeCategoryInput(newCategoryInput, generalCategoryText)
            } else {
                selectedExistingCategory ?: normalizedCurrentCategory
            }
        }
        !hasUserChangedCategory -> null
        newCategoryInput.isNotBlank() -> normalizeCategoryInput(newCategoryInput, generalCategoryText)
        else -> selectedExistingCategory
    }

    val resolvedInterval = if (!hasUserChangedInterval) {
        null
    } else if (customMinutesInput.isNotBlank()) {
        customMinutesInput.toLongOrNull()?.coerceAtLeast(15L)
    } else if (selectedInterval != null && selectedInterval != -1L) {
        selectedInterval
    } else {
        null
    }

    val resolvedColorTag = if (hasUserChangedTag && selectedColorTag != -1) selectedColorTag else null
    val resolvedActive = if (hasUserChangedActive) isActiveState else null

    val hasCategoryChanged = if (isGroupMode) {
        resolvedCategory != normalizedCurrentCategory
    } else {
        resolvedCategory != null &&
                (!allSameCategory || !resolvedCategory.equals(firstCategory, ignoreCase = false))
    }

    val hasUnsavedChanges =
        hasCategoryChanged ||
                (resolvedInterval != null && (!allSameInterval || resolvedInterval != firstInterval)) ||
                (resolvedColorTag != null && (!allSameTag || resolvedColorTag != firstTag)) ||
                (resolvedActive != null && (!allSameActive || resolvedActive != allActiveInitially))

    LaunchedEffect(hasUnsavedChanges) {
        onHasUnsavedChanges(hasUnsavedChanges)
    }

    fun saveAndDismiss() {
        val shouldSave = if (isGroupMode) {
            resolvedCategory != currentGroupCategory ||
                    resolvedInterval != null ||
                    resolvedColorTag != null ||
                    resolvedActive != null
        } else {
            resolvedCategory != null ||
                    resolvedInterval != null ||
                    resolvedColorTag != null ||
                    resolvedActive != null
        }
        if (shouldSave) {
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
    val chipUnselectedColor = Color.Transparent
    val chipUnselectedBorder = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )

    MutateModalBottomSheet(
        onDismissRequest = onDismiss,
        canDismissImmediately = !hasUnsavedChanges,
        onAttemptDismiss = { showDiscardConfirmDialog = true }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            MutateSheetHeader(
                title = title,
                subtitle = subtitle,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            )

            val scrollState = rememberScrollState()
            val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
            val effectiveBottomPadding = (navBarPadding - imeBottom).coerceAtLeast(0.dp)
            val clearFocusOnUserScroll = remember(focusManager) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (source == NestedScrollSource.UserInput && abs(available.y) > 2f) {
                            focusManager.clearFocus()
                        }
                        return Offset.Zero
                    }
                }
            }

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
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp, bottom = MutateSheetDefaults.bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BulkEditCard(
                        title = stringResource(R.string.label_interval_short),
                        icon = Icons.Outlined.Schedule
                    ) {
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
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder,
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

                    BulkEditCard(
                        title = stringResource(R.string.label_group),
                        icon = Icons.Outlined.Folder
                    ) {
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
                                    if (!isGroupMode) {
                                        hasUserChangedCategory = nextSelected != null
                                    }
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
                                    if (!isGroupMode) {
                                        hasUserChangedCategory = false
                                    }
                                } else {
                                    isCreatingNewGroup = true
                                    selectedExistingCategory = null
                                    if (!isGroupMode) {
                                        hasUserChangedCategory = false
                                    }
                                }
                            }
                        )
                        MutateExpressiveChipFlow(
                            items = categoryChipItems,
                            verticalSpacing = 6.dp,
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder
                        )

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
                                    .padding(top = 4.dp)
                            ) {
                                MutateTextField(
                                    value = newCategoryInput,
                                    onValueChange = { input ->
                                        newCategoryInput = input
                                        if (!isGroupMode) {
                                            hasUserChangedCategory = input.isNotBlank() || selectedExistingCategory != null
                                        }
                                        if (input.isNotBlank()) {
                                            selectedExistingCategory = null
                                        }
                                    },
                                    label = stringResource(R.string.label_group_name),
                                    showLabelAbove = true,
                                    trailingIcon = mutateClearTrailingIcon(newCategoryInput.isNotEmpty()) {
                                        newCategoryInput = ""
                                        if (!isGroupMode) {
                                            hasUserChangedCategory = selectedExistingCategory != null
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    BulkEditCard(
                        title = stringResource(R.string.label_tag),
                        icon = Icons.AutoMirrored.Outlined.Label
                    ) {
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
                        MutateExpressiveChipFlow(
                            items = tagChipItems,
                            verticalSpacing = 6.dp,
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    MutateDualActionPill(
                        dismissText = stringResource(R.string.action_cancel),
                        onDismiss = { requestDismiss() },
                        confirmText = stringResource(R.string.action_save),
                        onConfirm = { saveAndDismiss() },
                        modifier = Modifier.padding(horizontal = 4.dp),
                        height = 48.dp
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

@Composable
private fun BulkEditCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 2.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            content()
        }
    }
}