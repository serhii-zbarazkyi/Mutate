package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.SearchFilterType
import com.serhiizbarazkyi.mutate.ui.theme.MutateChipItem
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpressiveChipFlow
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetHeader
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import java.util.Locale

private val SHEET_SITE_FILTERS = listOf(
    SearchFilterType.UPDATED,
    SearchFilterType.UNCHANGED,
    SearchFilterType.ACTIVE,
    SearchFilterType.PAUSED,
    SearchFilterType.OFFLINE,
    SearchFilterType.PINNED
)
private val SHEET_TAG_FILTERS = listOf(
    SearchFilterType.NO_TAG,
    SearchFilterType.RED_TAG,
    SearchFilterType.YELLOW_TAG,
    SearchFilterType.BLUE_TAG,
    SearchFilterType.GREEN_TAG,
    SearchFilterType.PURPLE_TAG
)
private val SHEET_SCHEDULE_FILTERS = listOf(
    SearchFilterType.ADAPTIVE,
    SearchFilterType.CUSTOM_SCHEDULE
)
private val SHEET_RULE_FILTERS = listOf(
    SearchFilterType.SELECTOR,
    SearchFilterType.IGNORE,
    SearchFilterType.REGEX
)
private val SHEET_CONDITION_FILTERS = listOf(
    SearchFilterType.COND_BASE,
    SearchFilterType.COND_GOODS,
    SearchFilterType.COND_KEYWORDS,
    SearchFilterType.COND_NUMERIC,
    SearchFilterType.COND_ELEMENTS
)
private val SHEET_ADVANCED_FILTERS = listOf(
    SearchFilterType.JS_RENDER,
    SearchFilterType.DESKTOP,
    SearchFilterType.AUTO_ARCHIVE,
    SearchFilterType.HEADERS,
    SearchFilterType.PROXY,
    SearchFilterType.NOTIFY_ERRORS
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchFiltersBottomSheet(
    webPageList: List<WebPage>,
    selectedSearchFilters: Set<SearchFilterType>,
    selectedCategoryFilters: Set<String>,
    onToggleSearchFilter: (SearchFilterType) -> Unit,
    onToggleCategoryFilter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val navBarPadding = rememberStableNavBarBottomPadding()
    val scrollState = rememberScrollState()
    val showBottomFade by remember(scrollState) {
        derivedStateOf { scrollState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 48.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "searchFiltersBottomFade"
    )
    val sheetBgColor = MutateSheetDefaults.containerColor()

    val sortedCategories = remember(webPageList) {
        val canonicalNames = mutableMapOf<String, String>()
        webPageList.forEach { page ->
            val trimmed = page.category.trim().ifBlank { "General" }
            val normalizedKey = trimmed.lowercase(Locale.ROOT)
            canonicalNames.getOrPut(normalizedKey) {
                if (normalizedKey == "general") "General" else trimmed
            }
        }
        val general = canonicalNames["general"]
        val others = canonicalNames.entries
            .filterNot { it.key == "general" }
            .map { it.value }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
        buildList {
            if (general != null) add(general)
            addAll(others)
        }
    }

    val generalCategoryText = stringResource(R.string.general_category)
    val chipUnselectedColor = Color.Transparent
    val chipUnselectedBorder = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBarPadding)
        ) {
            MutateSheetHeader(
                title = stringResource(R.string.search_filters_button),
                subtitle = stringResource(R.string.search_filters_sheet_hint),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .bottomFadingEdge(
                        bottomFadeLength = bottomFadeLength,
                        backgroundColor = sheetBgColor
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp, bottom = MutateSheetDefaults.bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterSheetCard(
                        title = stringResource(R.string.section_site),
                        icon = Icons.Outlined.Language
                    ) {
                        MutateExpressiveChipFlow(
                            items = SHEET_SITE_FILTERS.map { filterType ->
                                MutateChipItem(
                                    key = filterType,
                                    label = stringResource(filterType.labelRes),
                                    selected = filterType in selectedSearchFilters,
                                    onClick = { onToggleSearchFilter(filterType) }
                                )
                            },
                            verticalSpacing = 6.dp,
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder
                        )
                    }

                    FilterSheetCard(
                        title = stringResource(R.string.section_organization),
                        icon = Icons.Outlined.Folder
                    ) {
                        if (sortedCategories.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.label_group),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 2.dp)
                                )
                                MutateExpressiveChipFlow(
                                    items = sortedCategories.map { catName ->
                                        val displayCat = if (catName.equals("General", ignoreCase = true)) {
                                            generalCategoryText
                                        } else {
                                            catName
                                        }
                                        MutateChipItem(
                                            key = "cat_$catName",
                                            label = displayCat,
                                            selected = selectedCategoryFilters.any {
                                                it.equals(catName, ignoreCase = true)
                                            },
                                            onClick = { onToggleCategoryFilter(catName) }
                                        )
                                    },
                                    verticalSpacing = 6.dp,
                                    unselectedContainerColor = chipUnselectedColor,
                                    unselectedBorder = chipUnselectedBorder
                                )
                            }

                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.label_tag),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 2.dp)
                            )
                            MutateExpressiveChipFlow(
                                items = SHEET_TAG_FILTERS.map { filterType ->
                                    MutateChipItem(
                                        key = filterType,
                                        label = stringResource(filterType.labelRes),
                                        selected = filterType in selectedSearchFilters,
                                        dotColor = filterType.dotColor,
                                        hasOutlineDot = filterType.hasOutlineDot,
                                        onClick = { onToggleSearchFilter(filterType) }
                                    )
                                },
                                verticalSpacing = 6.dp,
                                unselectedContainerColor = chipUnselectedColor,
                                unselectedBorder = chipUnselectedBorder
                            )
                        }
                    }

                    FilterSheetCard(
                        title = stringResource(R.string.section_schedule),
                        icon = Icons.Outlined.Schedule
                    ) {
                        MutateExpressiveChipFlow(
                            items = SHEET_SCHEDULE_FILTERS.map { filterType ->
                                MutateChipItem(
                                    key = filterType,
                                    label = stringResource(filterType.labelRes),
                                    selected = filterType in selectedSearchFilters,
                                    onClick = { onToggleSearchFilter(filterType) }
                                )
                            },
                            verticalSpacing = 6.dp,
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder
                        )
                    }

                    FilterSheetCard(
                        title = stringResource(R.string.section_filters),
                        icon = Icons.Outlined.TouchApp
                    ) {
                        MutateExpressiveChipFlow(
                            items = SHEET_RULE_FILTERS.map { filterType ->
                                MutateChipItem(
                                    key = filterType,
                                    label = stringResource(filterType.labelRes),
                                    selected = filterType in selectedSearchFilters,
                                    onClick = { onToggleSearchFilter(filterType) }
                                )
                            },
                            verticalSpacing = 6.dp,
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder
                        )
                    }

                    FilterSheetCard(
                        title = stringResource(R.string.section_condition),
                        icon = Icons.Outlined.Notifications
                    ) {
                        MutateExpressiveChipFlow(
                            items = SHEET_CONDITION_FILTERS.map { filterType ->
                                MutateChipItem(
                                    key = filterType,
                                    label = stringResource(filterType.labelRes),
                                    selected = filterType in selectedSearchFilters,
                                    onClick = { onToggleSearchFilter(filterType) }
                                )
                            },
                            verticalSpacing = 6.dp,
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder
                        )
                    }

                    FilterSheetCard(
                        title = stringResource(R.string.advanced),
                        icon = Icons.Outlined.Tune
                    ) {
                        MutateExpressiveChipFlow(
                            items = SHEET_ADVANCED_FILTERS.map { filterType ->
                                MutateChipItem(
                                    key = filterType,
                                    label = stringResource(filterType.labelRes),
                                    selected = filterType in selectedSearchFilters,
                                    onClick = { onToggleSearchFilter(filterType) }
                                )
                            },
                            verticalSpacing = 6.dp,
                            unselectedContainerColor = chipUnselectedColor,
                            unselectedBorder = chipUnselectedBorder
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSheetCard(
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