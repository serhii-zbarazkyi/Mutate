@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import com.serhiizbarazkyi.mutate.R
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

@Composable
fun MutateSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MutateSheetPinnedBody(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    scrollState: ScrollState = rememberScrollState(),
    hasImeInput: Boolean = false,
    headerBottomPadding: Dp = 10.dp,
    bodyTopPadding: Dp = 4.dp,
    bodyBottomPadding: Dp = MutateSheetDefaults.bottomPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    val navBarPadding = rememberStableNavBarBottomPadding()
    val imeBottom = if (hasImeInput) {
        WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    val effectiveBottomPadding = if (hasImeInput) {
        (navBarPadding - imeBottom).coerceAtLeast(0.dp)
    } else {
        navBarPadding
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (hasImeInput) Modifier.imePadding() else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = headerBottomPadding)
        ) {
            MutateSheetHeader(
                title = title,
                subtitle = subtitle
            )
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
                    .verticalScroll(scrollState)
                    .padding(top = bodyTopPadding, bottom = bodyBottomPadding),
                content = content
            )
        }
    }
}

object MutateSheetDefaults {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val tonalElevation = 0.dp
    val scrimColor = Color.Black.copy(alpha = 0.22f)
    val bottomPadding = 24.dp

    @Composable
    fun containerColor(): Color = MaterialTheme.colorScheme.background
}

@Composable
fun MutateModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState? = null,
    canDismissImmediately: Boolean = true,
    onAttemptDismiss: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val snackbarState = LocalMutateSnackbarState.current
    val coroutineScope = rememberCoroutineScope()
    var isPendingDismiss by remember { mutableStateOf(false) }
    var isOverlayPopupSettled by remember { mutableStateOf(false) }

    var isOverlayRegistered by remember { mutableStateOf(false) }

    fun notifyOverlayVisible(visible: Boolean) {
        if (visible && !isOverlayRegistered) {
            isOverlayRegistered = true
            snackbarState?.onOverlaySheetVisibilityChanged(true)
        } else if (!visible && isOverlayRegistered) {
            isOverlayRegistered = false
            snackbarState?.onOverlaySheetVisibilityChanged(false)
        }
    }

    val hasActiveSnackbar = snackbarState?.hostState?.currentSnackbarData != null
    LaunchedEffect(snackbarState, hasActiveSnackbar, isPendingDismiss) {
        if (snackbarState != null && !hasActiveSnackbar && !isPendingDismiss) {
            isOverlayPopupSettled = true
            notifyOverlayVisible(true)
        }
    }

    DisposableEffect(snackbarState) {
        onDispose {
            notifyOverlayVisible(false)
        }
    }

    var sheetHeightPx by remember { mutableFloatStateOf(0f) }

    val targetThresholdPx = with(density) { 100.dp.toPx() }
    val minFlingTravelPx = with(density) { 16.dp.toPx() }
    val minSheetDragPx = with(density) { 4.dp.toPx() }
    val scrollFlingGuardDragPx = with(density) { 64.dp.toPx() }

    var isPointerDownOnSheet by remember { mutableStateOf(false) }
    var dragStartOffset by remember { mutableFloatStateOf(0f) }
    var lastGestureDragDistance by remember { mutableFloatStateOf(0f) }
    var lastSheetTouchReleaseMs by remember { mutableLongStateOf(0L) }
    var innerScrollConsumed by remember { mutableStateOf(false) }

    var pointerVelocityY by remember { mutableFloatStateOf(0f) }
    var nestedFlingVelocityY by remember { mutableFloatStateOf(0f) }
    var lastFlingTimestamp by remember { mutableLongStateOf(0L) }

    val velocityTracker = remember { VelocityTracker() }
    val internalStateRef = remember { AtomicReference<SheetState?>(null) }
    val currentKeyboardController by rememberUpdatedState(keyboardController)
    val currentFocusManager by rememberUpdatedState(focusManager)
    val currentTargetThresholdPx by rememberUpdatedState(targetThresholdPx)
    val currentMinFlingTravelPx by rememberUpdatedState(minFlingTravelPx)
    val currentMinSheetDragPx by rememberUpdatedState(minSheetDragPx)
    val currentScrollFlingGuardDragPx by rememberUpdatedState(scrollFlingGuardDragPx)
    val currentCanDismissImmediately by rememberUpdatedState(canDismissImmediately)
    val currentOnAttemptDismiss by rememberUpdatedState(onAttemptDismiss)

    val stableConfirmValueChange = remember<(SheetValue) -> Boolean> {
        { targetValue ->
            if (targetValue == SheetValue.Hidden) {
                val nowMs = System.currentTimeMillis()
                val activeState = internalStateRef.get()
                val currentOffset = try { activeState?.requireOffset() ?: 0f } catch (_: Exception) { 0f }
                val isFreshSheetGesture = isPointerDownOnSheet || (nowMs - lastSheetTouchReleaseMs) < 250L
                val dragDistance = when {
                    isPointerDownOnSheet -> (currentOffset - dragStartOffset).coerceAtLeast(0f)
                    isFreshSheetGesture -> lastGestureDragDistance
                    else -> 0f
                }

                val isFreshNestedFling = (nowMs - lastFlingTimestamp) < 150L
                val activeNestedVel = if (isFreshNestedFling) nestedFlingVelocityY else 0f
                val effectivePointerVel = if (isFreshSheetGesture) pointerVelocityY else 0f
                val maxVel = maxOf(effectivePointerVel, activeNestedVel)

                // Clear cached gesture metrics once consumed so a subsequent scrim tap is never vetoed
                // after an internal layout resize shifts the sheet anchor offset.
                if (!isPointerDownOnSheet) {
                    lastGestureDragDistance = 0f
                    pointerVelocityY = 0f
                }
                nestedFlingVelocityY = 0f

                // Only treat this as a vertical sheet drag/fling if the sheet actually translated downward
                // or a fresh vertical scroll fling was just dispatched; never veto predictive back or scrim taps.
                val isVerticalDragOrFling = dragDistance >= currentMinSheetDragPx || activeNestedVel > 125f

                if (!isVerticalDragOrFling) {
                    if (!currentCanDismissImmediately) {
                        currentOnAttemptDismiss?.invoke()
                        false
                    } else {
                        currentKeyboardController?.hide()
                        currentFocusManager.clearFocus(force = true)
                        true
                    }
                } else if (innerScrollConsumed && dragDistance < currentScrollFlingGuardDragPx) {
                    // Guard against accidental dismissal when fast-scrolling an inner list back to the top
                    false
                } else {
                    val dismissThreshold = if (sheetHeightPx > 0f) {
                        minOf(currentTargetThresholdPx, sheetHeightPx * 0.28f)
                    } else {
                        currentTargetThresholdPx
                    }

                    val isFastFlick = maxVel > 450f && (dragDistance >= currentMinFlingTravelPx || !innerScrollConsumed)
                    val isDeepDrag = dragDistance >= dismissThreshold

                    when {
                        !(isFastFlick || isDeepDrag) -> false
                        !currentCanDismissImmediately -> {
                            currentOnAttemptDismiss?.invoke()
                            false
                        }
                        else -> {
                            currentKeyboardController?.hide()
                            currentFocusManager.clearFocus(force = true)
                            true
                        }
                    }
                }
            } else {
                true
            }
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && abs(consumed.y) > 0.5f) {
                    innerScrollConsumed = true
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (available.y > 0f) {
                    nestedFlingVelocityY = available.y
                    lastFlingTimestamp = System.currentTimeMillis()
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity
            ): androidx.compose.ui.unit.Velocity {
                if (available.y > 0f) {
                    nestedFlingVelocityY = maxOf(nestedFlingVelocityY, available.y)
                    lastFlingTimestamp = System.currentTimeMillis()
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    val sheetGestureModifier = Modifier
        .nestedScroll(nestedScrollConnection)
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val startOffset = try { internalStateRef.get()?.requireOffset() ?: 0f } catch (_: Exception) { 0f }
                isPointerDownOnSheet = true
                dragStartOffset = startOffset
                lastGestureDragDistance = 0f
                innerScrollConsumed = false
                pointerVelocityY = 0f
                nestedFlingVelocityY = 0f

                velocityTracker.resetTracking()
                // Add the sheet's translation offset so velocity is computed in stationary container space
                velocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, down.position.y + startOffset))

                try {
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        val currentSheetOffset = try { internalStateRef.get()?.requireOffset() ?: startOffset } catch (_: Exception) { startOffset }

                        if (change == null || !change.pressed) {
                            val calculated = velocityTracker.calculateVelocity()
                            pointerVelocityY = calculated.y.coerceAtLeast(0f)
                            lastGestureDragDistance = (currentSheetOffset - startOffset).coerceAtLeast(0f)
                            lastSheetTouchReleaseMs = System.currentTimeMillis()
                            break
                        }

                        velocityTracker.addPosition(
                            change.uptimeMillis,
                            Offset(change.position.x, change.position.y + currentSheetOffset)
                        )
                    }
                } finally {
                    isPointerDownOnSheet = false
                }
            }
        }

    val effectiveSheetState = (sheetState ?: rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = stableConfirmValueChange
    )).also { internalStateRef.set(it) }

    val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    ModalBottomSheet(
        onDismissRequest = {
            if (!isPendingDismiss) {
                isPendingDismiss = true
                keyboardController?.hide()
                focusManager.clearFocus(force = true)
                notifyOverlayVisible(false)
                coroutineScope.launch {
                    // Wait 3 frames so MainActivity commits MutateSnackbarHost before Dialog/Popup closes.
                    try {
                        repeat(3) {
                            withFrameNanos { }
                        }
                        onDismissRequest()
                    } finally {
                        isPendingDismiss = false
                    }
                }
            }
        },
        sheetState = effectiveSheetState,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = canDismissImmediately,
            isAppearanceLightStatusBars = !isDarkTheme,
            isAppearanceLightNavigationBars = !isDarkTheme
        ),
        shape = MutateSheetDefaults.shape,
        containerColor = MutateSheetDefaults.containerColor(),
        tonalElevation = MutateSheetDefaults.tonalElevation,
        scrimColor = MutateSheetDefaults.scrimColor,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = {
            val dragHandleLabel = stringResource(R.string.sheet_drag_handle)
            Surface(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .semantics { contentDescription = dragHandleLabel },
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(width = 36.dp, height = 4.dp))
            }
        },
        // Keep status bar clearance fixed outside the sheet surface so anchors never resize mid-drag
        modifier = modifier.statusBarsPadding(),
        content = {
            BackHandler(enabled = !canDismissImmediately) {
                currentOnAttemptDismiss?.invoke()
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(sheetGestureModifier)
                    .onGloballyPositioned { coordinates ->
                        sheetHeightPx = coordinates.size.height.toFloat()
                    }
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        content()
                    }

                    if (snackbarState != null) {
                        MutateTopOverlaySnackbarPopup(
                            hostState = snackbarState.hostState,
                            statusBarTopPx = statusBarTopPx,
                            showShadow = isOverlayPopupSettled && !isPendingDismiss,
                            onPopupSettled = {
                                if (!isPendingDismiss) {
                                    isOverlayPopupSettled = true
                                    notifyOverlayVisible(true)
                                }
                            }
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun <T> MutatePickerBottomSheetContent(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    fillMaxHeight: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val showBottomFade by remember(scrollState) {
        derivedStateOf { scrollState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 48.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pickerSheetBottomFadeLength"
    )
    val sheetBgColor = MutateSheetDefaults.containerColor()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = MutateSheetDefaults.bottomPadding)
    ) {
        MutateSheetHeader(
            title = title,
            subtitle = hint
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .then(if (fillMaxHeight) Modifier else Modifier.heightIn(max = 440.dp))
                .bottomFadingEdge(
                    bottomFadeLength = bottomFadeLength,
                    backgroundColor = sheetBgColor
                )
                .verticalScroll(scrollState)
                .padding(horizontal = MutateDimens.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap)
        ) {
            options.forEachIndexed { index, [value, label] ->
                val isSelected = selected == value
                val cardShape = mutateSegmentedCardShape(index, options.size)

                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(value)
                    },
                    shapes = ToggleButtonShapes(
                        shape = cardShape,
                        pressedShape = cardShape,
                        checkedShape = cardShape
                    ),
                    colors = ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = MutateDimens.cardPaddingHorizontal, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .semantics { role = Role.RadioButton }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

        }
    }
}