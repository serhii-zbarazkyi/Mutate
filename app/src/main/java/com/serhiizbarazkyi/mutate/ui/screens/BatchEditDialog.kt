package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage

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
    BulkSiteEditBottomSheet(
        title = stringResource(R.string.title_selected_sites),
        subtitle = stringResource(R.string.batch_editing_sheet_hint),
        pages = selectedPages,
        existingCategories = existingCategories,
        currentGroupCategory = null,
        onHasUnsavedChanges = onHasUnsavedChanges,
        onDismiss = onDismiss,
        onSave = onSave
    )
}