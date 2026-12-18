package com.serhiizbarazkyi.mutate.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.VerticalFloatingToolbar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.ui.navigation.AppScreen
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipPlacement
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper

data class IslandTabItem(
    val label: String,
    @get:DrawableRes val iconResId: Int,
    val isSelected: Boolean
)

@Composable
private fun rememberIslandTabItems(currentScreen: AppScreen): List<IslandTabItem> {
    return listOf(
        IslandTabItem(
            label = stringResource(R.string.tab_sites),
            iconResId = R.drawable.ic_tab_sites,
            isSelected = (currentScreen is AppScreen.SiteList)
        ),
        IslandTabItem(
            label = stringResource(R.string.tab_search),
            iconResId = R.drawable.ic_tab_search,
            isSelected = (currentScreen is AppScreen.Search)
        ),
        IslandTabItem(
            label = stringResource(R.string.tab_add),
            iconResId = R.drawable.ic_tab_add,
            isSelected = (currentScreen is AppScreen.AddSite)
        ),
        IslandTabItem(
            label = stringResource(R.string.tab_settings),
            iconResId = R.drawable.ic_tab_settings,
            isSelected = (currentScreen is AppScreen.Settings)
        )
    )
}

@Composable
fun MutateFloatingIsland(
    currentScreen: AppScreen,
    onTabSelected: (Int) -> Unit,
    onReselectTab: (Int) -> Unit = {},
    wrapInCenteredContainer: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val items = rememberIslandTabItems(currentScreen)

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val islandColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val defaultShapes = ToggleButtonDefaults.shapesFor(44.dp)

    val toolbar: @Composable () -> Unit = {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = islandColor
            ),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = Modifier
                .shadow(elevation = if (isDark) 8.dp else 4.dp, shape = CircleShape)
                .clip(CircleShape)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.20f),
                    shape = CircleShape
                )
                .selectableGroup()
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item.isSelected
                val checkedShape = when (index) {
                    0 -> RoundedCornerShape(
                        topStart = 22.dp,
                        bottomStart = 22.dp,
                        topEnd = 12.dp,
                        bottomEnd = 12.dp
                    )
                    items.lastIndex -> RoundedCornerShape(
                        topStart = 12.dp,
                        bottomStart = 12.dp,
                        topEnd = 22.dp,
                        bottomEnd = 22.dp
                    )
                    else -> defaultShapes.checkedShape
                }
                val tabShapes = ToggleButtonShapes(
                    shape = defaultShapes.shape,
                    pressedShape = defaultShapes.pressedShape,
                    checkedShape = checkedShape
                )

                MutateTooltipWrapper(tooltipText = item.label) {
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isSelected) {
                                onReselectTab(index)
                            } else {
                                onTabSelected(index)
                            }
                        },
                        shapes = tabShapes,
                        colors = ToggleButtonDefaults.colors(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .width(56.dp)
                            .height(44.dp)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                                contentDescription = item.label
                            }
                    ) {
                        Icon(
                            painter = painterResource(item.iconResId),
                            contentDescription = item.label,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }

    if (wrapInCenteredContainer) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            toolbar()
        }
    } else {
        toolbar()
    }
}

@Composable
fun MutateVerticalFloatingIsland(
    currentScreen: AppScreen,
    onTabSelected: (Int) -> Unit,
    onReselectTab: (Int) -> Unit = {},
    wrapInCenteredContainer: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val items = rememberIslandTabItems(currentScreen)

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val islandColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val defaultShapes = ToggleButtonDefaults.shapesFor(44.dp)

    val toolbar: @Composable () -> Unit = {
        VerticalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = islandColor
            ),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            modifier = Modifier
                .shadow(elevation = if (isDark) 8.dp else 4.dp, shape = CircleShape)
                .clip(CircleShape)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.20f),
                    shape = CircleShape
                )
                .selectableGroup()
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item.isSelected
                val checkedShape = when (index) {
                    0 -> RoundedCornerShape(
                        topStart = 22.dp,
                        topEnd = 22.dp,
                        bottomStart = 12.dp,
                        bottomEnd = 12.dp
                    )
                    items.lastIndex -> RoundedCornerShape(
                        topStart = 12.dp,
                        topEnd = 12.dp,
                        bottomStart = 22.dp,
                        bottomEnd = 22.dp
                    )
                    else -> defaultShapes.checkedShape
                }
                val tabShapes = ToggleButtonShapes(
                    shape = defaultShapes.shape,
                    pressedShape = defaultShapes.pressedShape,
                    checkedShape = checkedShape
                )

                MutateTooltipWrapper(
                    tooltipText = item.label,
                    placement = MutateTooltipPlacement.END
                ) {
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isSelected) {
                                onReselectTab(index)
                            } else {
                                onTabSelected(index)
                            }
                        },
                        shapes = tabShapes,
                        colors = ToggleButtonDefaults.colors(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .width(44.dp)
                            .height(56.dp)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                                contentDescription = item.label
                            }
                    ) {
                        Icon(
                            painter = painterResource(item.iconResId),
                            contentDescription = item.label,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }

    if (wrapInCenteredContainer) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            toolbar()
        }
    } else {
        toolbar()
    }
}