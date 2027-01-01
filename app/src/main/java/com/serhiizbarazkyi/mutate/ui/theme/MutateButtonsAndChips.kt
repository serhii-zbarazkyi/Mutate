@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Suppress("SameParameterValue")
@Composable
fun MutateUtilityActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    isPrimary: Boolean = false,
    height: Dp = 48.dp,
    fillMaxWidth: Boolean = false
) {
    val haptic = LocalHapticFeedback.current

    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        isPrimary -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val buttonModifier = modifier
        .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
        .height(height)

    val buttonContent: @Composable RowScope.() -> Unit = {
        if (isLoading) {
            LoadingIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    if (isPrimary) {
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            enabled = enabled && !isLoading,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = if (isLoading) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                disabledContentColor = contentColor
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            modifier = buttonModifier,
            content = buttonContent
        )
    } else {
        FilledTonalButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            enabled = enabled && !isLoading,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                disabledContainerColor = if (isLoading) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                disabledContentColor = contentColor
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            modifier = buttonModifier,
            content = buttonContent
        )
    }
}

@Composable
fun <T> MutateSegmentedControl(
    items: List<Pair<T, String>>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = MutateDimens.controlHeight,
    checkedContainerColor: Color = MaterialTheme.colorScheme.primary,
    checkedContentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    if (items.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val interactionSources = remember(items.size) { List(items.size) { MutableInteractionSource() } }
    val buttonShapes = items.indices.map { index ->
        when {
            items.size == 1 -> ToggleButtonDefaults.shapesFor(height)
            index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
            index == items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        }
    }

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        items.forEachIndexed { index, [item, label] ->
            val isSelected = selectedItem == item
            val shapes = buttonShapes[index]
            val interactionSource = interactionSources[index]

            customItem(
                buttonGroupContent = {
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onItemSelected(item)
                            }
                        },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = checkedContainerColor,
                            checkedContentColor = checkedContentColor
                        ),
                        border = if (!isSelected) {
                            BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )
                        } else null,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource)
                            .height(height)
                            .semantics { role = Role.RadioButton }
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onItemSelected(item)
                            }
                            menuState.dismiss()
                        }
                    )
                }
            )
        }
    }
}

@Composable
fun MutateDualActionPill(
    dismissText: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    isConfirmDestructive: Boolean = false,
    height: Dp = 48.dp
) {
    val haptic = LocalHapticFeedback.current
    val dismissInteraction = remember { MutableInteractionSource() }
    val confirmInteraction = remember { MutableInteractionSource() }

    val confirmBgColor = if (isConfirmDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val confirmTextColor = if (isConfirmDestructive) {
        MaterialTheme.colorScheme.onError
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        customItem(
            buttonGroupContent = {
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    interactionSource = dismissInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(dismissInteraction)
                        .height(height)
                ) {
                    Text(
                        text = dismissText,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(dismissText) },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                        menuState.dismiss()
                    }
                )
            }
        )

        customItem(
            buttonGroupContent = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirm()
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = confirmBgColor,
                        contentColor = confirmTextColor
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    interactionSource = confirmInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(confirmInteraction)
                        .height(height)
                ) {
                    Text(
                        text = confirmText,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(confirmText) },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirm()
                        menuState.dismiss()
                    }
                )
            }
        )
    }
}

@Immutable
data class MutateChipItem(
    val key: Any,
    val label: String,
    val selected: Boolean,
    val icon: ImageVector? = null,
    val iconOnly: Boolean = false,
    val minWidth: Dp = 0.dp,
    val isTonal: Boolean = false,
    val dotColor: Color? = null,
    val hasOutlineDot: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun MutateExpressiveChipFlow(
    items: List<MutateChipItem>,
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surface,
    unselectedBorder: BorderStroke? = null
) {
    if (items.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    // Measure with selected Bold style so row wrapping stays stable when toggling chips
    val boldChipTextStyle = LocalTextStyle.current.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold
    )

    val interactionSources = remember { mutableMapOf<Any, MutableInteractionSource>() }
    val activeKeys = remember(items) { items.map { it.key }.toSet() }
    LaunchedEffect(activeKeys) {
        interactionSources.keys.retainAll(activeKeys)
    }

    fun interactionSourceFor(key: Any): MutableInteractionSource =
        interactionSources.getOrPut(key) { MutableInteractionSource() }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE
        val hSpacingPx = with(density) { horizontalSpacing.roundToPx() }
        // ToggleButton horizontal padding (8.dp) + VectorFilterChip inner padding (20.dp) + 2.dp safety margin
        val chipHorizontalChromePx = with(density) { 30.dp.roundToPx() }
        val dotLeadingPx = with(density) { (9.dp + 6.dp).roundToPx() }
        val iconLeadingPx = with(density) { (15.dp + 6.dp).roundToPx() }
        val iconOnlyPx = with(density) { 18.dp.roundToPx() }

        val rows = remember(
            items,
            maxWidthPx,
            hSpacingPx,
            chipHorizontalChromePx,
            dotLeadingPx,
            iconLeadingPx,
            iconOnlyPx,
            boldChipTextStyle,
            textMeasurer,
            density
        ) {
            val measuredRows = mutableListOf<List<MutateChipItem>>()
            var currentRow = mutableListOf<MutateChipItem>()
            var currentRowWidth = 0

            items.forEach { item ->
                val textWidth = if (item.iconOnly) {
                    0
                } else {
                    textMeasurer.measure(
                        text = item.label,
                        style = boldChipTextStyle,
                        maxLines = 1
                    ).size.width
                }
                val leadingWidth = when {
                    item.iconOnly -> if (item.icon != null) iconOnlyPx else 0
                    item.hasOutlineDot || item.dotColor != null -> dotLeadingPx
                    item.icon != null -> iconLeadingPx
                    else -> 0
                }
                val minWidthPx = with(density) { item.minWidth.roundToPx() }
                val itemWidth = maxOf(chipHorizontalChromePx + leadingWidth + textWidth, minWidthPx)
                val widthWithItem = if (currentRow.isEmpty()) {
                    itemWidth
                } else {
                    currentRowWidth + hSpacingPx + itemWidth
                }
                if (currentRow.isNotEmpty() && widthWithItem > maxWidthPx) {
                    measuredRows.add(currentRow)
                    currentRow = mutableListOf(item)
                    currentRowWidth = itemWidth
                } else {
                    currentRow.add(item)
                    currentRowWidth = widthWithItem
                }
            }
            if (currentRow.isNotEmpty()) {
                measuredRows.add(currentRow)
            }
            measuredRows
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            rows.forEach { rowItems ->
                key(rowItems.first().key) {
                    ButtonGroup(
                        overflowIndicator = {},
                        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEach { item ->
                            val interactionSource = interactionSourceFor(item.key)
                            customItem(
                                buttonGroupContent = {
                                    VectorFilterChip(
                                        label = item.label,
                                        selected = item.selected,
                                        onClick = item.onClick,
                                        icon = item.icon,
                                        iconOnly = item.iconOnly,
                                        minWidth = item.minWidth,
                                        isTonal = item.isTonal,
                                        dotColor = item.dotColor,
                                        hasOutlineDot = item.hasOutlineDot,
                                        unselectedContainerColor = unselectedContainerColor,
                                        unselectedBorder = unselectedBorder,
                                        interactionSource = interactionSource,
                                        modifier = Modifier.animateWidth(
                                            interactionSource = interactionSource,
                                            compressionLimit = 8.dp
                                        )
                                    )
                                },
                                menuContent = { menuState ->
                                    DropdownMenuItem(
                                        text = { Text(item.label) },
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            item.onClick()
                                            menuState.dismiss()
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VectorFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconOnly: Boolean = false,
    minWidth: Dp = 0.dp,
    isTonal: Boolean = false,
    dotColor: Color? = null,
    hasOutlineDot: Boolean = false,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surface,
    unselectedBorder: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null
) {
    val haptic = LocalHapticFeedback.current
    val effectiveInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

    val effectiveUnselectedContainer = if (isTonal) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        unselectedContainerColor
    }

    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        effectiveUnselectedContainer
    }

    val labelColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    ToggleButton(
        checked = selected,
        onCheckedChange = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shapes = ToggleButtonDefaults.shapesFor(MutateDimens.controlHeight),
        colors = ToggleButtonDefaults.colors(
            containerColor = containerColor,
            contentColor = labelColor,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        border = if (!selected && !isTonal) unselectedBorder else null,
        // Keep only minimal safety padding on ToggleButton so ButtonGroup compression
        // and spring undershoot are absorbed by elastic inner padding without ellipsizing text.
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        interactionSource = effectiveInteractionSource,
        modifier = modifier
            .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
            .height(MutateDimens.controlHeight)
            .then(
                if (iconOnly) Modifier.semantics { contentDescription = label } else Modifier
            )
    ) {
        Layout(
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (iconOnly) 0.dp else 6.dp)
                ) {
                    if (hasOutlineDot) {
                        val ringColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outlineVariant
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .border(width = 1.3.dp, color = ringColor, shape = CircleShape)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLine(
                                    color = ringColor,
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, 0f),
                                    strokeWidth = 1.3.dp.toPx()
                                )
                            }
                        }
                    } else if (dotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .then(
                                    if (selected) Modifier.border(1.dp, MaterialTheme.colorScheme.onPrimary, CircleShape)
                                    else Modifier
                                )
                        )
                    } else if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(if (iconOnly) 18.dp else 15.dp),
                            tint = labelColor
                        )
                    }
                    if (!iconOnly) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        ) { measurables, constraints ->
            val extraPaddingPx = 20.dp.roundToPx() // 10.dp each side + 4.dp ToggleButton = 14.dp total
            val minInnerWidthPx = (minWidth - 8.dp).coerceAtLeast(0.dp).roundToPx()
            val contentPlaceable = measurables.first().measure(
                constraints.copy(minWidth = 0, minHeight = 0)
            )
            val desiredWidth = maxOf(contentPlaceable.width + extraPaddingPx, minInnerWidthPx)
            val width = desiredWidth.coerceIn(
                constraints.minWidth,
                constraints.maxWidth.coerceAtLeast(constraints.minWidth)
            )
            val height = contentPlaceable.height.coerceIn(
                constraints.minHeight,
                constraints.maxHeight.coerceAtLeast(constraints.minHeight)
            )
            layout(width, height) {
                val x = (width - contentPlaceable.width) / 2
                val y = (height - contentPlaceable.height) / 2
                contentPlaceable.placeRelative(x, y)
            }
        }
    }
}