@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.R
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

@Composable
fun MutateScheduleDaysSelectionBlock(
    selectedDaysMask: Int,
    onSelectedDaysMaskChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme

    // 1 = day groups, 2 = individual days (always visible)
    var selectedMode by rememberSaveable {
        mutableIntStateOf(
            if (selectedDaysMask == 127 || selectedDaysMask == 31 || selectedDaysMask == 96) 1 else 2
        )
    }

    val modeOptions = listOf(
        1 to stringResource(R.string.schedule_mode_groups),
        2 to stringResource(R.string.schedule_mode_individual)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MutateSegmentedControl(
            items = modeOptions,
            selectedItem = selectedMode,
            onItemSelected = { selectedMode = it },
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )

        AnimatedContent(
            targetState = selectedMode,
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = fadeIn(
                        animationSpec = motionScheme.defaultEffectsSpec()
                    ) + scaleIn(
                        initialScale = 0.98f,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    ),
                    initialContentExit = fadeOut(
                        animationSpec = motionScheme.fastEffectsSpec()
                    ),
                    sizeTransform = SizeTransform(
                        clip = true,
                        sizeAnimationSpec = { _, _ ->
                            motionScheme.defaultSpatialSpec()
                        }
                    )
                )
            },
            label = "scheduleDaysModeSwitch"
        ) { mode ->
            when (mode) {
                1 -> {
                    val dayOptions = listOf(
                        127 to stringResource(R.string.schedule_daily),
                        31 to stringResource(R.string.days_mon_fri),
                        96 to stringResource(R.string.days_sat_sun)
                    )
                    MutateSegmentedControl(
                        items = dayOptions,
                        selectedItem = selectedDaysMask,
                        onItemSelected = onSelectedDaysMaskChanged
                    )
                }

                else -> {
                    val locale = LocalLocale.current.platformLocale
                    val dayLabels = remember(locale) {
                        (1..7).map { dayValue ->
                            DayOfWeek.of(dayValue)
                                .getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                                .replaceFirstChar { ch -> ch.titlecase(locale) }
                        }
                    }
                    val dayInteractionSources = remember { List(7) { MutableInteractionSource() } }
                    val dayShapesList = dayLabels.indices.map { index ->
                        when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            dayLabels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                    }

                    ButtonGroup(
                        overflowIndicator = { menuState ->
                            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                        },
                        horizontalArrangement = Arrangement.spacedBy(
                            ButtonGroupDefaults.ConnectedSpaceBetween
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        dayLabels.forEachIndexed { index, label ->
                            val dayMask = 1 shl index
                            val isDaySelected = (selectedDaysMask and dayMask) != 0
                            val interactionSource = dayInteractionSources[index]
                            val shapes = dayShapesList[index]

                            val onToggleDay = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextMask = if (isDaySelected) {
                                    selectedDaysMask and dayMask.inv()
                                } else {
                                    selectedDaysMask or dayMask
                                }
                                // Guard against clearing all 7 days so checks cannot lock out
                                if (nextMask != 0) {
                                    onSelectedDaysMaskChanged(nextMask)
                                }
                            }

                            customItem(
                                buttonGroupContent = {
                                    ToggleButton(
                                        checked = isDaySelected,
                                        onCheckedChange = { onToggleDay() },
                                        shapes = shapes,
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        border = if (!isDaySelected) {
                                            BorderStroke(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                                            )
                                        } else null,
                                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                                        interactionSource = interactionSource,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                            .animateWidth(interactionSource)
                                            .height(MutateDimens.controlHeight)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Medium,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                },
                                menuContent = { menuState ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            onToggleDay()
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
fun MutateTimeRangeSelectionBlock(
    startHour: Int,
    endHour: Int,
    onStartHourChanged: (Int) -> Unit,
    onEndHourChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isSelectingStart by rememberSaveable { mutableStateOf(true) }

    val currentActiveHour = if (isSelectingStart) startHour else endHour

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isSelectingStart = true
                },
                shape = MutateShapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelectingStart) 2.dp else 1.dp,
                    color = if (isSelectingStart) MaterialTheme.colorScheme.primary else unfocusedBorderColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.label_sleep_start),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.ROOT, "%02d:00", startHour),
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isSelectingStart = false
                },
                shape = MutateShapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (!isSelectingStart) 2.dp else 1.dp,
                    color = if (!isSelectingStart) MaterialTheme.colorScheme.primary else unfocusedBorderColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.label_sleep_end),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.ROOT, "%02d:00", endHour),
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (row in 0..3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0..5) {
                        val hour = row * 6 + col
                        val isSelected = hour == currentActiveHour

                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isSelectingStart) {
                                    onStartHourChanged(hour)
                                    isSelectingStart = false
                                } else {
                                    onEndHourChanged(hour)
                                }
                            },
                            shapes = ToggleButtonDefaults.shapesFor(MutateDimens.controlHeight),
                            colors = ToggleButtonDefaults.colors(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                .height(MutateDimens.controlHeight)
                        ) {
                            Text(
                                text = String.format(Locale.ROOT, "%02d", hour),
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MutateSleepTimeRangeBottomSheet(
    initialStartHour: Int,
    initialEndHour: Int,
    onDismiss: () -> Unit,
    onApply: (startHour: Int, endHour: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var startHour by rememberSaveable { mutableIntStateOf(initialStartHour) }
    var endHour by rememberSaveable { mutableIntStateOf(initialEndHour) }
    var isSelectingStart by rememberSaveable { mutableStateOf(true) }

    var startSliderPos by rememberSaveable { mutableIntStateOf(if (initialStartHour == 0 && initialEndHour > 0) 0 else initialStartHour) }
    var endSliderPos by rememberSaveable { mutableIntStateOf(if (initialEndHour == 0) 24 else initialEndHour) }

    val currentStartPos by rememberUpdatedState(startSliderPos)
    val currentEndPos by rememberUpdatedState(endSliderPos)
    val currentIsSelectingStart by rememberUpdatedState(isSelectingStart)

    val currentStartHour by rememberUpdatedState(startHour)
    val currentEndHour by rememberUpdatedState(endHour)

    fun updateStart(pos: Int): Int {
        startSliderPos = pos
        val hour = if (pos == 24) 0 else pos
        startHour = hour
        return hour
    }

    fun updateEnd(pos: Int): Int {
        endSliderPos = pos
        val hour = if (pos == 24) 0 else pos
        endHour = hour
        return hour
    }

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            MutateSheetHeader(
                title = stringResource(R.string.settings_sleep_mode),
                subtitle = stringResource(R.string.settings_sleep_dialog_hint)
            )

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = MutateSheetDefaults.bottomPadding)
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    val unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MutateDimens.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isSelectingStart = true
                            },
                            shape = MutateShapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelectingStart) 2.dp else 1.dp,
                                color = if (isSelectingStart) MutateStatusColors.sleep() else unfocusedBorderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(76.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bedtime,
                                    contentDescription = null,
                                    tint = if (isSelectingStart) MutateStatusColors.sleep() else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_sleep_start),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = String.format(Locale.ROOT, "%02d:00", startHour),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.size(24.dp))
                            }
                        }

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isSelectingStart = false
                            },
                            shape = MutateShapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (!isSelectingStart) 2.dp else 1.dp,
                                color = if (!isSelectingStart) MutateStatusColors.warning() else unfocusedBorderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(76.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WbSunny,
                                    contentDescription = null,
                                    tint = if (!isSelectingStart) MutateStatusColors.warning() else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_sleep_end),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = String.format(Locale.ROOT, "%02d:00", endHour),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.size(24.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MutateDimens.screenHorizontal)
                    ) {
                        val trackWidth = this.maxWidth
                        val density = LocalDensity.current
                        val fullWidthPx = with(density) { trackWidth.toPx() }
                        val trackHeight = 44.dp
                        val thumbWidth = 38.dp
                        val thumbWidthPx = with(density) { thumbWidth.toPx() }
                        val usableWidthPx = (fullWidthPx - thumbWidthPx).coerceAtLeast(1f)

                        val sleepColor = MutateStatusColors.sleep()
                        val warningColor = MutateStatusColors.warning()
                        val sleepIconTint = if (sleepColor.luminance() > 0.5f) Color(0xFF1A1C20) else Color.White
                        val warningIconTint = if (warningColor.luminance() > 0.5f) Color(0xFF1A1C20) else Color.White
                        val awakeTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh

                        val startOffsetFraction = (startSliderPos / 24f).coerceIn(0f, 1f)
                        val startLeft = (trackWidth - thumbWidth) * startOffsetFraction
                        val startLeftPx = startOffsetFraction * usableWidthPx

                        val endOffsetFraction = (endSliderPos / 24f).coerceIn(0f, 1f)
                        val endLeft = (trackWidth - thumbWidth) * endOffsetFraction
                        val endLeftPx = endOffsetFraction * usableWidthPx

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(trackHeight)
                                .clip(MutateShapes.pill)
                                .background(awakeTrackColor)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val touchX = down.position.x

                                        val moonCenter = (currentStartPos / 24f) * usableWidthPx + (thumbWidthPx / 2f)
                                        val sunCenter = (currentEndPos / 24f) * usableWidthPx + (thumbWidthPx / 2f)

                                        val touchedMoon = abs(touchX - moonCenter) <= thumbWidthPx
                                        val touchedSun = abs(touchX - sunCenter) <= thumbWidthPx

                                        if (!touchedMoon && !touchedSun) return@awaitEachGesture

                                        val moveStart = when {
                                            touchedMoon && !touchedSun -> true
                                            !touchedMoon -> false
                                            else -> currentIsSelectingStart
                                        }
                                        isSelectingStart = moveStart

                                        var gestureStartHour = currentStartHour
                                        var gestureEndHour = currentEndHour
                                        val touchClamped = (touchX - thumbWidthPx / 2f).coerceIn(0f, usableWidthPx)
                                        val initialPos = round((touchClamped / usableWidthPx) * 24f).toInt().coerceIn(0, 24)

                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (moveStart) {
                                            gestureStartHour = updateStart(initialPos)
                                        } else {
                                            gestureEndHour = updateEnd(initialPos)
                                        }

                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) break
                                                change.consume()

                                                val moveClamped = (change.position.x - thumbWidthPx / 2f).coerceIn(0f, usableWidthPx)
                                                val movePos = round((moveClamped / usableWidthPx) * 24f).toInt().coerceIn(0, 24)

                                                val current = if (moveStart) currentStartPos else currentEndPos
                                                if (movePos != current) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (moveStart) {
                                                        gestureStartHour = updateStart(movePos)
                                                    } else {
                                                        gestureEndHour = updateEnd(movePos)
                                                    }
                                                }
                                            }
                                        } finally {
                                            onApply(gestureStartHour, gestureEndHour)
                                        }
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pillRadius = CornerRadius(size.height / 2f, size.height / 2f)

                                if (startSliderPos <= endSliderPos && startSliderPos != 24) {
                                    val width = (endLeftPx + thumbWidthPx - startLeftPx).coerceAtLeast(thumbWidthPx)
                                    drawRoundRect(
                                        color = sleepColor.copy(alpha = 0.32f),
                                        topLeft = Offset(startLeftPx, 0f),
                                        size = Size(width, size.height),
                                        cornerRadius = pillRadius
                                    )
                                } else {
                                    drawRoundRect(
                                        color = sleepColor.copy(alpha = 0.32f),
                                        topLeft = Offset(startLeftPx, 0f),
                                        size = Size(size.width - startLeftPx, size.height),
                                        cornerRadius = pillRadius
                                    )
                                    drawRoundRect(
                                        color = sleepColor.copy(alpha = 0.32f),
                                        topLeft = Offset(0f, 0f),
                                        size = Size(endLeftPx + thumbWidthPx, size.height),
                                        cornerRadius = pillRadius
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isSelectingStart = true
                                },
                                shape = CircleShape,
                                color = sleepColor,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .offset(x = startLeft)
                                    .size(thumbWidth)
                                    .align(Alignment.CenterStart)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Bedtime,
                                        contentDescription = null,
                                        tint = sleepIconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isSelectingStart = false
                                },
                                shape = CircleShape,
                                color = warningColor,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .offset(x = endLeft)
                                    .size(thumbWidth)
                                    .align(Alignment.CenterStart)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.WbSunny,
                                        contentDescription = null,
                                        tint = warningIconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MutateIntervalSelectionBlock(
    selectedInterval: Long?,
    customMinutesInput: String,
    onIntervalSelected: (Long?) -> Unit,
    onCustomMinutesChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surface,
    unselectedBorder: BorderStroke? = null,
    onPresetSelectedAndDismiss: (() -> Unit)? = null,
    onCustomDone: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    val row1 = listOf(
        15L to stringResource(R.string.interval_15_min),
        30L to stringResource(R.string.interval_30_min),
        60L to stringResource(R.string.interval_1_hr),
        120L to stringResource(R.string.interval_2_hr)
    )

    val row2 = listOf(
        240L to stringResource(R.string.interval_4_hr),
        720L to stringResource(R.string.interval_12_hr),
        1440L to stringResource(R.string.interval_24_hr)
    )

    val isCustomActive = selectedInterval == -1L || customMinutesInput.isNotBlank()

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        val row2WithCustom = row2 + (-1L to stringResource(R.string.interval_custom))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IntervalButtonGroupRow(
                items = row1,
                unselectedContainerColor = unselectedContainerColor,
                unselectedBorder = unselectedBorder,
                isItemSelected = { minutes -> !isCustomActive && selectedInterval == minutes },
                onItemClick = { minutes ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (!isCustomActive && selectedInterval == minutes) {
                        onIntervalSelected(null)
                    } else {
                        onIntervalSelected(minutes)
                        onPresetSelectedAndDismiss?.invoke()
                    }
                    onCustomMinutesChanged("")
                    focusManager.clearFocus()
                }
            )

            IntervalButtonGroupRow(
                items = row2WithCustom,
                unselectedContainerColor = unselectedContainerColor,
                unselectedBorder = unselectedBorder,
                isItemSelected = { minutes ->
                    if (minutes == -1L) isCustomActive else (!isCustomActive && selectedInterval == minutes)
                },
                onItemClick = { minutes ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    focusManager.clearFocus()
                    if (minutes == -1L) {
                        if (isCustomActive) {
                            onIntervalSelected(null)
                            onCustomMinutesChanged("")
                        } else {
                            onIntervalSelected(-1L)
                            onCustomMinutesChanged("")
                        }
                    } else {
                        if (!isCustomActive && selectedInterval == minutes) {
                            onIntervalSelected(null)
                        } else {
                            onIntervalSelected(minutes)
                            onPresetSelectedAndDismiss?.invoke()
                        }
                        onCustomMinutesChanged("")
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = isCustomActive,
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
                    value = customMinutesInput,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(5)
                        onCustomMinutesChanged(filtered)
                        val parsed = filtered.toLongOrNull()
                        if (parsed != null) {
                            onIntervalSelected(parsed.coerceAtLeast(15L))
                        } else {
                            onIntervalSelected(-1L)
                        }
                    },
                    label = stringResource(R.string.interval_custom_minutes_hint),
                    showLabelAbove = true,
                    trailingIcon = if (customMinutesInput.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCustomMinutesChanged("")
                                    onIntervalSelected(-1L)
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
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = {
                        focusManager.clearFocus()
                        onCustomDone?.invoke()
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun IntervalButtonGroupRow(
    items: List<Pair<Long, String>>,
    isItemSelected: (Long) -> Boolean,
    onItemClick: (Long) -> Unit,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surface,
    unselectedBorder: BorderStroke? = null
) {
    val effectiveBorder = unselectedBorder
        ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    val interactionSources = remember(items.size) { List(items.size) { MutableInteractionSource() } }
    val buttonShapes = items.indices.map { index ->
        when {
            items.size == 1 -> ToggleButtonDefaults.shapesFor(MutateDimens.controlHeight)
            index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
            index == items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        }
    }

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        items.forEachIndexed { index, [minutes, label] ->
            val isCustomChip = minutes == -1L
            val selected = isItemSelected(minutes)
            val interactionSource = interactionSources[index]

            customItem(
                buttonGroupContent = {
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { onItemClick(minutes) },
                        shapes = buttonShapes[index],
                        colors = ToggleButtonDefaults.colors(
                            containerColor = if (isCustomChip) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                unselectedContainerColor
                            },
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (!selected && !isCustomChip) {
                            effectiveBorder
                        } else null,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                            .animateWidth(interactionSource)
                            .height(MutateDimens.controlHeight)
                            .semantics {
                                role = Role.RadioButton
                                contentDescription = label
                            }
                    ) {
                        if (isCustomChip) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onItemClick(minutes)
                            menuState.dismiss()
                        }
                    )
                }
            )
        }
    }
}