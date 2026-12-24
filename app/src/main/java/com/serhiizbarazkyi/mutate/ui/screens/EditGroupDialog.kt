package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage

@Composable
fun EditGroupDialog(
    categoryName: String,
    pagesInGroup: List<WebPage> = emptyList(),
    existingCategories: List<String> = emptyList(),
    onHasUnsavedChanges: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        newCategoryName: String,
        newIntervalMin: Long?,
        newColorTag: Int?,
        newActive: Boolean?
    ) -> Unit
) {
    val fallbackCategory = categoryName.trim().ifBlank { "General" }
    BulkSiteEditBottomSheet(
        title = stringResource(R.string.title_group_editing),
        subtitle = stringResource(R.string.group_editing_sheet_hint),
        pages = pagesInGroup,
        existingCategories = existingCategories,
        currentGroupCategory = categoryName,
        onHasUnsavedChanges = onHasUnsavedChanges,
        onDismiss = onDismiss,
        onSave = { newCategory, newIntervalMin, newColorTag, newActive ->
            onSave(newCategory ?: fallbackCategory, newIntervalMin, newColorTag, newActive)
        }
    )
}