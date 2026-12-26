package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Stable
class MutateSnackbarState(
    val hostState: SnackbarHostState,
    private val scope: CoroutineScope? = null,
    val onOverlaySheetVisibilityChanged: (Boolean) -> Unit = {}
) {
    private var currentJob: Job? = null
    private var suppressedData: SnackbarData? = null

    var isDismissedForBackground by mutableStateOf(false)
        private set

    fun isDataSuppressed(data: SnackbarData?): Boolean {
        if (data == null) return true
        if (isDismissedForBackground) return true
        return data === suppressedData
    }

    fun showMessage(
        message: String,
        title: String? = null,
        tone: MutateSnackbarTone = MutateSnackbarTone.NEUTRAL,
        duration: SnackbarDuration = SnackbarDuration.Short
    ) {
        val targetScope = scope ?: return
        if (isDismissedForBackground) return
        currentJob?.cancel()
        suppressedData = null
        hostState.currentSnackbarData?.dismiss()
        currentJob = targetScope.launch {
            hostState.showSnackbar(
                MutateSnackbarVisuals(
                    message = message,
                    title = title,
                    duration = duration,
                    tone = tone
                )
            )
        }
    }

    fun dismiss() {
        currentJob?.cancel()
        currentJob = null
        hostState.currentSnackbarData?.dismiss()
    }

    fun dismissForBackground() {
        isDismissedForBackground = true
        suppressedData = hostState.currentSnackbarData
        dismiss()
    }

    fun onForegroundResumed() {
        isDismissedForBackground = false
        if (hostState.currentSnackbarData !== suppressedData) {
            suppressedData = null
        }
    }
}

val LocalMutateSnackbarState = compositionLocalOf<MutateSnackbarState?> { null }

data class MutateSnackbarVisuals(
    override val message: String,
    val title: String? = null,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    val tone: MutateSnackbarTone = MutateSnackbarTone.NEUTRAL
) : SnackbarVisuals

@Composable
private fun MutateSnackbarAutoDismissEffect(hostState: SnackbarHostState) {
    val currentSnackbarData = hostState.currentSnackbarData
    val accessibilityManager = LocalAccessibilityManager.current

    LaunchedEffect(currentSnackbarData) {
        if (currentSnackbarData != null) {
            val hasAction = currentSnackbarData.visuals.actionLabel != null
            val originalDurationMs = when (currentSnackbarData.visuals.duration) {
                SnackbarDuration.Short -> 4000L
                SnackbarDuration.Long -> 10000L
                SnackbarDuration.Indefinite -> Long.MAX_VALUE
            }
            val durationMs = accessibilityManager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = originalDurationMs,
                containsIcons = true,
                containsText = true,
                containsControls = hasAction
            ) ?: originalDurationMs

            if (durationMs != Long.MAX_VALUE) {
                delay(durationMs.milliseconds)
                currentSnackbarData.dismiss()
            }
        }
    }
}

@Composable
fun MutateSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    isSuppressed: Boolean = false
) {
    val snackbarState = LocalMutateSnackbarState.current
    MutateSnackbarAutoDismissEffect(hostState)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        snackbarState?.onForegroundResumed()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        snackbarState?.dismissForBackground() ?: hostState.currentSnackbarData?.dismiss()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        snackbarState?.dismissForBackground() ?: hostState.currentSnackbarData?.dismiss()
    }

    if (isSuppressed || snackbarState?.isDismissedForBackground == true) return

    val activeSnackbarData = hostState.currentSnackbarData?.takeUnless {
        snackbarState?.isDataSuppressed(it) == true
    }
    val visibilityTransition = updateTransition(
        targetState = activeSnackbarData != null,
        label = "topSnackbarVisibility"
    )
    MutateSnackbarBanner(
        activeSnackbarData = activeSnackbarData,
        visibilityTransition = visibilityTransition,
        modifier = modifier
    )
}

private enum class SnackbarSwipeAxis {
    HORIZONTAL,
    VERTICAL
}

@Composable
private fun MutateSnackbarBanner(
    activeSnackbarData: SnackbarData?,
    visibilityTransition: Transition<Boolean>,
    modifier: Modifier = Modifier,
    showShadow: Boolean = true
) {
    var visibleSnackbar by remember { mutableStateOf(activeSnackbarData) }
    if (activeSnackbarData != null) {
        visibleSnackbar = activeSnackbarData
    }

    val density = LocalDensity.current
    val motionScheme = MaterialTheme.motionScheme
    val coroutineScope = rememberCoroutineScope()
    val dismissThresholdPx = remember(density) { with(density) { 24.dp.toPx() } }
    val horizontalDismissThresholdPx = remember(density) { with(density) { 76.dp.toPx() } }
    val horizontalFlyOutPx = remember(density) { with(density) { 260.dp.toPx() } }
    val maxDownDragPx = remember(density) { with(density) { 14.dp.toPx() } }
    val swipeOffsetX = remember { Animatable(0f) }
    val swipeOffsetY = remember { Animatable(0f) }
    var rawDragY by remember { mutableFloatStateOf(0f) }
    var isHorizontalDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(visibleSnackbar) {
        rawDragY = 0f
        isHorizontalDismissing = false
        swipeOffsetX.snapTo(0f)
        swipeOffsetY.snapTo(0f)
    }

    val springEnterSpec = remember {
        spring<IntOffset>(
            dampingRatio = 0.46f,
            stiffness = 400f
        )
    }
    val scaleEnterSpec = remember {
        spring<Float>(
            dampingRatio = 0.50f,
            stiffness = 400f
        )
    }

    visibilityTransition.AnimatedVisibility(
        visible = { it },
        enter = slideInVertically(
            animationSpec = springEnterSpec,
            initialOffsetY = { fullHeight -> -(fullHeight * 0.65f).roundToInt() }
        ) + scaleIn(
            initialScale = 0.84f,
            transformOrigin = TransformOrigin(0.5f, 0f),
            animationSpec = scaleEnterSpec
        ),
        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                slideOutVertically(
                    animationSpec = motionScheme.fastEffectsSpec(),
                    targetOffsetY = { fullHeight -> -(fullHeight * 0.45f).roundToInt() }
                ) +
                scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = motionScheme.fastEffectsSpec()
                ),
        modifier = modifier
    ) {
        val data = visibleSnackbar
        if (data != null) {
            val visuals = data.visuals as? MutateSnackbarVisuals
            val tone = visuals?.tone ?: MutateSnackbarTone.NEUTRAL
            val title = visuals?.title?.takeIf { it.isNotBlank() }
            val actionLabel = data.visuals.actionLabel
            val palettes = LocalMutateSnackbarPalettes.current
            val toneColors = palettes.forTone(tone)
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

            val toneIcon = when (tone) {
                MutateSnackbarTone.UPDATE -> Icons.Outlined.NotificationsActive
                MutateSnackbarTone.SUCCESS -> Icons.Outlined.CheckCircle
                MutateSnackbarTone.NEUTRAL -> Icons.Outlined.Info
                MutateSnackbarTone.WARNING -> Icons.Outlined.WarningAmber
                MutateSnackbarTone.ERROR -> Icons.Outlined.ErrorOutline
            }

            val bannerShape = remember {
                RoundedCornerShape(
                    topStart = 24.dp,
                    topEnd = 10.dp,
                    bottomStart = 10.dp,
                    bottomEnd = 24.dp
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    onClick = { data.dismiss() },
                    shape = bannerShape,
                    color = toneColors.container,
                    contentColor = toneColors.content,
                    shadowElevation = if (!showShadow) 0.dp else if (isDark) 12.dp else 10.dp,
                    border = BorderStroke(1.dp, toneColors.border),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 60.dp)
                        .graphicsLayer {
                            translationX = swipeOffsetX.value
                            translationY = swipeOffsetY.value
                            alpha = (1f - (abs(swipeOffsetX.value) / horizontalFlyOutPx)).coerceIn(0f, 1f)
                        }
                        .drawBehind {
                            val radiusPx = minOf(28.dp.toPx(), size.height / 2f)
                            drawRoundRect(
                                color = toneColors.container,
                                cornerRadius = CornerRadius(radiusPx, radiusPx)
                            )
                        }
                        .pointerInput(data) {
                            val velocityTracker = VelocityTracker()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isHorizontalDismissing) return@awaitEachGesture

                                coroutineScope.launch {
                                    swipeOffsetX.stop()
                                    swipeOffsetY.stop()
                                }

                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(
                                    down.uptimeMillis,
                                    Offset(
                                        down.position.x + swipeOffsetX.value,
                                        down.position.y + swipeOffsetY.value
                                    )
                                )

                                var lockedAxis: SnackbarSwipeAxis? = null
                                val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                                    lockedAxis = if (abs(overSlop.x) > abs(overSlop.y)) {
                                        SnackbarSwipeAxis.HORIZONTAL
                                    } else {
                                        SnackbarSwipeAxis.VERTICAL
                                    }
                                    rawDragY = swipeOffsetY.value
                                    velocityTracker.addPosition(
                                        change.uptimeMillis,
                                        Offset(
                                            change.position.x + swipeOffsetX.value,
                                            change.position.y + swipeOffsetY.value
                                        )
                                    )
                                    change.consume()
                                }

                                if (dragStart != null && lockedAxis != null) {
                                    drag(dragStart.id) { change ->
                                        val delta = change.positionChange()
                                        change.consume()
                                        coroutineScope.launch {
                                            if (lockedAxis == SnackbarSwipeAxis.HORIZONTAL) {
                                                swipeOffsetX.snapTo(swipeOffsetX.value + delta.x)
                                            } else {
                                                rawDragY += delta.y
                                                val damped = if (rawDragY <= 0f) {
                                                    rawDragY
                                                } else {
                                                    maxDownDragPx * (rawDragY / (rawDragY + maxDownDragPx * 2f))
                                                }
                                                swipeOffsetY.snapTo(damped)
                                            }
                                        }
                                        velocityTracker.addPosition(
                                            change.uptimeMillis,
                                            Offset(
                                                change.position.x + swipeOffsetX.value,
                                                change.position.y + swipeOffsetY.value
                                            )
                                        )
                                    }

                                    val velocity = velocityTracker.calculateVelocity()
                                    if (lockedAxis == SnackbarSwipeAxis.HORIZONTAL) {
                                        val offsetX = swipeOffsetX.value
                                        if (abs(offsetX) >= horizontalDismissThresholdPx || abs(velocity.x) >= 750f) {
                                            isHorizontalDismissing = true
                                            val direction = when {
                                                abs(velocity.x) >= 200f -> if (velocity.x >= 0f) 1f else -1f
                                                offsetX >= 0f -> 1f
                                                else -> -1f
                                            }
                                            coroutineScope.launch {
                                                swipeOffsetX.animateTo(
                                                    targetValue = direction * horizontalFlyOutPx,
                                                    initialVelocity = velocity.x,
                                                    animationSpec = tween(durationMillis = 140)
                                                )
                                                data.dismiss()
                                            }
                                        } else {
                                            coroutineScope.launch {
                                                swipeOffsetX.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = motionScheme.fastSpatialSpec()
                                                )
                                            }
                                        }
                                    } else {
                                        if (swipeOffsetY.value <= -dismissThresholdPx || velocity.y < -600f) {
                                            data.dismiss()
                                        } else {
                                            rawDragY = 0f
                                            coroutineScope.launch {
                                                swipeOffsetY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = motionScheme.fastSpatialSpec()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 14.dp,
                            end = if (actionLabel != null) 8.dp else 18.dp,
                            top = 10.dp,
                            bottom = 10.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(toneColors.iconContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = toneIcon,
                                contentDescription = null,
                                tint = toneColors.icon,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (title != null) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = toneColors.content,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = data.visuals.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = toneColors.secondaryContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = data.visuals.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = toneColors.content,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (actionLabel != null) {
                            TextButton(
                                onClick = { data.performAction() },
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = toneColors.action
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                    .height(34.dp)
                            ) {
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MutateTopOverlaySnackbarPopup(
    hostState: SnackbarHostState,
    statusBarTopPx: Int,
    showShadow: Boolean = true,
    onPopupSettled: () -> Unit = {}
) {
    val snackbarState = LocalMutateSnackbarState.current
    if (snackbarState?.isDismissedForBackground == true) return

    val activeSnackbarData = hostState.currentSnackbarData?.takeUnless {
        snackbarState?.isDataSuppressed(it) == true
    }
    val visibilityTransition = updateTransition(
        targetState = activeSnackbarData != null,
        label = "modalTopSnackbarVisibility"
    )
    val shouldShowPopup = activeSnackbarData != null ||
            visibilityTransition.currentState ||
            visibilityTransition.targetState

    if (!shouldShowPopup) return

    val density = LocalDensity.current
    val topGapPx = remember(density) { with(density) { 8.dp.roundToPx() } }

    val positionProvider = remember(statusBarTopPx, topGapPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset = IntOffset(x = 0, y = statusBarTopPx + topGapPx)
        }
    }

    val currentOnPopupSettled by rememberUpdatedState(onPopupSettled)

    Popup(
        popupPositionProvider = positionProvider,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            clippingEnabled = false
        )
    ) {
        LaunchedEffect(Unit) {
            repeat(3) {
                withFrameNanos { }
            }
            currentOnPopupSettled()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(bottom = 24.dp)
        ) {
            MutateSnackbarBanner(
                activeSnackbarData = activeSnackbarData,
                visibilityTransition = visibilityTransition,
                showShadow = showShadow,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}