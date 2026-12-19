@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.serhiizbarazkyi.mutate.ui.theme

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.util.FaviconStore
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.getDomain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

object MutateDimens {
    val screenHorizontal = 16.dp
    val cardPaddingHorizontal = 18.dp
    val cardPaddingVertical = 16.dp
    val cardExpandedBottomPadding = 20.dp
    val sectionSpacing = 12.dp
    val iconSize = 20.dp
    val controlHeight = 38.dp
}

object MutateShapes {
    val large = RoundedCornerShape(28.dp)
    val medium = RoundedCornerShape(16.dp)
    val small = RoundedCornerShape(12.dp)
    val extraSmall = RoundedCornerShape(8.dp)
    val pill = CircleShape
}

object MutateStatusColors {
    val activeLight = Color(0xFF1B6B50)
    val activeDark = Color(0xFF76D6B4)

    val warningLight = Color(0xFFD84315)
    val warningDark = Color(0xFFFFB74D)

    val sleepLight = Color(0xFF3F51B5)
    val sleepDark = Color(0xFFAEC6FF)

    val neutralLight = Color(0xFF2B2E35)
    val neutralDark = Color(0xFFD6DAE3)

    @Composable
    fun active(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) activeDark else activeLight

    @Composable
    fun warning(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) warningDark else warningLight

    @Composable
    fun sleep(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) sleepDark else sleepLight

    @Composable
    fun neutral(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) neutralDark else neutralLight
}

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

object MutateScrollDefaults {
    val bottomFadeLength: Dp = 80.dp
}

fun Modifier.bottomFadingEdge(
    bottomFadeLength: Dp = MutateScrollDefaults.bottomFadeLength,
    backgroundColor: Color? = null
): Modifier = if (backgroundColor != null) {
    this.drawWithContent {
        drawContent()
        val bottomFadePx = bottomFadeLength.toPx()
        val totalHeight = size.height

        if (bottomFadePx > 0f && totalHeight > bottomFadePx) {
            val transparentBg = backgroundColor.copy(alpha = 0f)
            // Keep cards crisp around the top of the floating island, dissolving smoothly into the bottom bar.
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to transparentBg,
                    0.20f to backgroundColor.copy(alpha = 0.05f),
                    0.40f to backgroundColor.copy(alpha = 0.18f),
                    0.60f to backgroundColor.copy(alpha = 0.42f),
                    0.78f to backgroundColor.copy(alpha = 0.70f),
                    0.91f to backgroundColor.copy(alpha = 0.89f),
                    1.00f to backgroundColor.copy(alpha = 0.96f),
                    startY = totalHeight - bottomFadePx,
                    endY = totalHeight
                ),
                topLeft = Offset(0f, totalHeight - bottomFadePx),
                size = Size(size.width, bottomFadePx)
            )
        }
    }
} else {
    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val bottomFadePx = bottomFadeLength.toPx()
            val totalHeight = size.height

            if (bottomFadePx > 0f && totalHeight > bottomFadePx) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Black,
                        0.20f to Color.Black.copy(alpha = 0.95f),
                        0.40f to Color.Black.copy(alpha = 0.82f),
                        0.60f to Color.Black.copy(alpha = 0.58f),
                        0.78f to Color.Black.copy(alpha = 0.30f),
                        0.91f to Color.Black.copy(alpha = 0.11f),
                        1.00f to Color.Transparent,
                        startY = totalHeight - bottomFadePx,
                        endY = totalHeight
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

@Suppress("SameParameterValue")
@Composable
fun MutateScrollableBody(
    scrollState: ScrollState,
    contentTopPadding: Dp,
    bottomIslandPadding: Dp,
    modifier: Modifier = Modifier,
    applyImePadding: Boolean = true,
    horizontalPadding: Dp = MutateDimens.screenHorizontal,
    maxContentWidth: Dp = 720.dp,
    fadeBackgroundColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(if (applyImePadding) Modifier.imePadding() else Modifier)
            .bottomFadingEdge(
                bottomFadeLength = minOf(MutateScrollDefaults.bottomFadeLength, bottomIslandPadding),
                backgroundColor = fadeBackgroundColor
            )
    ) {
        val minContentHeight = this.maxHeight + 1.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .heightIn(min = minContentHeight)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth()
                    .padding(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = contentTopPadding,
                        bottom = bottomIslandPadding
                    ),
                verticalArrangement = Arrangement.spacedBy(MutateDimens.sectionSpacing),
                content = content
            )
        }
    }
}

fun Modifier.verticalFadingEdges(
    topFadeLength: Dp = 0.dp,
    bottomFadeLength: Dp = MutateScrollDefaults.bottomFadeLength,
    backgroundColor: Color
): Modifier = this.drawWithContent {
    drawContent()
    val topFadePx = topFadeLength.toPx()
    val bottomFadePx = bottomFadeLength.toPx()
    val totalHeight = size.height

    val transparentBg = backgroundColor.copy(alpha = 0f)

    if (topFadePx > 0f && totalHeight > topFadePx) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to backgroundColor,
                1f to transparentBg,
                startY = 0f,
                endY = topFadePx
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, topFadePx)
        )
    }

    if (bottomFadePx > 0f && totalHeight > bottomFadePx) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to transparentBg,
                1f to backgroundColor,
                startY = totalHeight - bottomFadePx,
                endY = totalHeight
            ),
            topLeft = Offset(0f, totalHeight - bottomFadePx),
            size = Size(size.width, bottomFadePx)
        )
    }
}

val LocalSectionExplanationExpanded = compositionLocalOf { false }
val LocalInitialExplanationExpanded = compositionLocalOf { false }
val LocalRelativeTimeTick = compositionLocalOf { 0L }

@Composable
fun MutateCardSection(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    hasExplanation: Boolean = false,
    isCollapsible: Boolean = false,
    isExpanded: Boolean = true,
    expandedHeaderBottomPadding: Dp = 8.dp,
    collapsedBadgeCount: Int = 0,
    onToggleExpand: (() -> Unit)? = null,
    initialExplanationExpanded: Boolean = LocalInitialExplanationExpanded.current,
    content: @Composable ColumnScope.() -> Unit
) {
    val expandTransition = updateTransition(targetState = isExpanded, label = "cardExpandTransition")

    var isExplanationExpanded by remember(initialExplanationExpanded) {
        mutableStateOf(initialExplanationExpanded)
    }

    LaunchedEffect(expandTransition.currentState, expandTransition.targetState, initialExplanationExpanded) {
        if (isCollapsible && !expandTransition.currentState && !expandTransition.targetState) {
            isExplanationExpanded = initialExplanationExpanded
        }
    }

    Surface(
        shape = MutateShapes.large,
        color = containerColor,
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            val headerBottomPadding by animateDpAsState(
                targetValue = if (isCollapsible && !isExpanded) MutateDimens.cardPaddingVertical else expandedHeaderBottomPadding,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "cardHeaderBottomPadding"
            )

            val headerShape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = if (isCollapsible && !isExpanded) 28.dp else 0.dp,
                bottomEnd = if (isCollapsible && !isExpanded) 28.dp else 0.dp
            )

            val headerModifier = if (isCollapsible && onToggleExpand != null) {
                Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = MaterialTheme.colorScheme.primary),
                        onClick = onToggleExpand
                    )
                    .padding(
                        start = MutateDimens.cardPaddingHorizontal,
                        end = MutateDimens.cardPaddingHorizontal,
                        top = MutateDimens.cardPaddingVertical,
                        bottom = headerBottomPadding
                    )
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = MutateDimens.cardPaddingHorizontal,
                        end = MutateDimens.cardPaddingHorizontal,
                        top = MutateDimens.cardPaddingVertical,
                        bottom = 10.dp
                    )
            }

            Row(
                modifier = headerModifier,
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minHeight = 28.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val showCollapsedBadge = isCollapsible && !isExpanded && collapsedBadgeCount > 0
                var lastVisibleBadgeCount by remember { mutableIntStateOf(collapsedBadgeCount) }
                if (collapsedBadgeCount > 0) {
                    lastVisibleBadgeCount = collapsedBadgeCount
                }

                if (hasExplanation || isCollapsible) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = showCollapsedBadge,
                            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                        ) {
                            Text(
                                text = "$lastVisibleBadgeCount",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }

                        if (hasExplanation) {
                            IconButton(
                                shapes = IconButtonDefaults.shapes(),
                                onClick = {
                                    if (!isExpanded && isCollapsible && onToggleExpand != null) {
                                        onToggleExpand()
                                        isExplanationExpanded = true
                                    } else {
                                        isExplanationExpanded = !isExplanationExpanded
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = if (isExplanationExpanded && (!isCollapsible || isExpanded)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isCollapsible) {
                expandTransition.AnimatedVisibility(
                    visible = { it },
                    enter = expandVertically(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
                    ) + fadeIn(
                        initialAlpha = 0.25f,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                    ),
                    exit = shrinkVertically(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
                    ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                ) {
                    CompositionLocalProvider(
                        LocalSectionExplanationExpanded provides isExplanationExpanded
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = MutateDimens.cardPaddingHorizontal,
                                    end = MutateDimens.cardPaddingHorizontal,
                                    bottom = MutateDimens.cardExpandedBottomPadding
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            content = content
                        )
                    }
                }
            } else {
                CompositionLocalProvider(
                    LocalSectionExplanationExpanded provides isExplanationExpanded
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = MutateDimens.cardPaddingHorizontal,
                                end = MutateDimens.cardPaddingHorizontal,
                                bottom = MutateDimens.cardExpandedBottomPadding
                            ),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun MutateSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        } else null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedBorderColor = Color.Transparent,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.70f),
            uncheckedIconColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledCheckedThumbColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
            disabledCheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledCheckedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            disabledUncheckedThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
            disabledUncheckedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        ),
        modifier = modifier
    )
}

@Composable
fun MutateSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    val isExplanationVisible = LocalSectionExplanationExpanded.current && !description.isNullOrBlank()
    val motionScheme = MaterialTheme.motionScheme
    val titleColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "switchRowTitleColor"
    )
    val descriptionColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "switchRowDescriptionColor"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary)
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor
            )

            AnimatedVisibility(
                visible = isExplanationVisible,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                Text(
                    text = description.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = descriptionColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        MutateSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
fun MutateTwoLineSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    subtitleColor: Color = MutateStatusColors.neutral(),
    onTextClick: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val isExplanationVisible = LocalSectionExplanationExpanded.current && !description.isNullOrBlank()
    val motionScheme = MaterialTheme.motionScheme
    val resolvedTitleColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "twoLineSwitchTitleColor"
    )
    val resolvedSubtitleColor by animateColorAsState(
        targetValue = if (enabled) {
            subtitleColor
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "twoLineSwitchSubtitleColor"
    )
    val resolvedDescriptionColor by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "twoLineSwitchDescriptionColor"
    )

    val rowModifier = if (onTextClick != null) {
        modifier
            .fillMaxWidth()
            .padding(start = 0.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)
    } else {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary)
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val columnModifier = if (onTextClick != null) {
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = MaterialTheme.colorScheme.primary),
                    onClick = onTextClick
                )
                .padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
        } else {
            Modifier
                .weight(1f)
                .padding(bottom = 2.dp, end = 12.dp)
        }

        Column(
            modifier = columnModifier
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = resolvedTitleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = resolvedSubtitleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = isExplanationVisible,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                Text(
                    text = description.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = resolvedDescriptionColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        MutateSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
fun MutateTwoLinePickerRow(
    title: String,
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    leadingValueContent: (@Composable () -> Unit)? = null
) {
    val isExplanationVisible = LocalSectionExplanationExpanded.current && !description.isNullOrBlank()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (leadingValueContent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    leadingValueContent()
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = valueColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(
                visible = isExplanationVisible,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                Text(
                    text = description.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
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

@Composable
fun MutateTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    placeholderContent: (@Composable () -> Unit)? = placeholder?.let { { Text(it) } },
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isPasswordMasked: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = MutateShapes.medium
) {
    val density = LocalDensity.current
    val unfocusedBorder = MaterialTheme.colorScheme.outlineVariant
    val textFieldState = rememberTextFieldState(initialText = value)
    val horizontalScrollState = rememberScrollState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFieldFocused by remember { mutableStateOf(false) }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isFieldFocused, imeBottomPx) {
        if (isFieldFocused && imeBottomPx > 0 && fieldSize.width > 0 && fieldSize.height > 0) {
            val extraBottomPx = with(density) { 16.dp.toPx() }
            val targetRect = Rect(
                left = 0f,
                top = 0f,
                right = fieldSize.width.toFloat(),
                bottom = fieldSize.height.toFloat() + extraBottomPx
            )
            bringIntoViewRequester.bringIntoView(targetRect)
            delay(80.milliseconds)
            bringIntoViewRequester.bringIntoView(targetRect)
        }
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val effectiveKeyboardOptions = remember(keyboardOptions, singleLine) {
        if (singleLine && keyboardOptions.imeAction == ImeAction.Unspecified) {
            keyboardOptions.copy(imeAction = ImeAction.Done)
        } else {
            keyboardOptions
        }
    }
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentKeyboardActions by rememberUpdatedState(keyboardActions)
    val currentImeAction by rememberUpdatedState(effectiveKeyboardOptions.imeAction)
    val currentFocusManager by rememberUpdatedState(focusManager)
    val currentKeyboardController by rememberUpdatedState(keyboardController)

    LaunchedEffect(value) {
        if (textFieldState.text.toString() != value) {
            val prevSelection = textFieldState.selection
            textFieldState.edit {
                replace(0, length, value)
                val clampedStart = prevSelection.start.coerceIn(0, value.length)
                val clampedEnd = prevSelection.end.coerceIn(0, value.length)
                selection = TextRange(clampedStart, clampedEnd)
            }
        }
    }

    LaunchedEffect(textFieldState) {
        val effectScope = this
        var syncJob: Job? = null
        snapshotFlow { textFieldState.text.toString() }.collect { newText ->
            if (newText != currentValue) {
                currentOnValueChange(newText)
                // Reconcile filtered/sanitized parent state without blocking fast keystroke collection.
                syncJob?.cancel()
                syncJob = effectScope.launch {
                    withFrameNanos { }
                    withFrameNanos { }
                    val latestText = textFieldState.text.toString()
                    if (latestText != currentValue) {
                        val prevSelection = textFieldState.selection
                        val clamped = currentValue
                        val delta = latestText.length - clamped.length
                        textFieldState.edit {
                            replace(0, length, clamped)
                            val pos = (prevSelection.end - delta).coerceIn(0, clamped.length)
                            selection = TextRange(pos, pos)
                        }
                    }
                }
            }
        }
    }

    val keyboardActionHandler = remember {
        KeyboardActionHandler { performDefaultAction ->
            val scope = object : KeyboardActionScope {
                override fun defaultKeyboardAction(imeAction: ImeAction) {
                    performDefaultAction()
                }
            }
            when (currentImeAction) {
                ImeAction.Done -> {
                    currentKeyboardActions.onDone?.invoke(scope)
                    performDefaultAction()
                    currentKeyboardController?.hide()
                    currentFocusManager.clearFocus()
                }
                ImeAction.Go -> {
                    if (currentKeyboardActions.onGo?.also { it(scope) } == null) {
                        performDefaultAction()
                    }
                }
                ImeAction.Next -> {
                    if (currentKeyboardActions.onNext?.also { it(scope) } == null) {
                        performDefaultAction()
                    }
                }
                ImeAction.Previous -> {
                    if (currentKeyboardActions.onPrevious?.also { it(scope) } == null) {
                        performDefaultAction()
                    }
                }
                ImeAction.Search -> {
                    if (currentKeyboardActions.onSearch?.also { it(scope) } == null) {
                        performDefaultAction()
                    }
                }
                ImeAction.Send -> {
                    if (currentKeyboardActions.onSend?.also { it(scope) } == null) {
                        performDefaultAction()
                    }
                }
                else -> performDefaultAction()
            }
        }
    }

    val passwordOutputTransformation = remember(isPasswordMasked) {
        if (isPasswordMasked) {
            OutputTransformation {
                val len = length
                if (len > 0) {
                    replace(0, len, "\u2022".repeat(len))
                }
            }
        } else {
            null
        }
    }

    OutlinedTextField(
        state = textFieldState,
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .onSizeChanged { fieldSize = it }
            .onFocusChanged { isFieldFocused = it.isFocused },
        enabled = enabled,
        readOnly = readOnly,
        lineLimits = if (singleLine) {
            TextFieldLineLimits.SingleLine
        } else {
            val safeMin = minLines.coerceAtLeast(1)
            TextFieldLineLimits.MultiLine(
                minHeightInLines = safeMin,
                maxHeightInLines = maxLines.coerceAtLeast(safeMin)
            )
        },
        scrollState = horizontalScrollState,
        isError = isError,
        keyboardOptions = effectiveKeyboardOptions,
        onKeyboardAction = keyboardActionHandler,
        outputTransformation = passwordOutputTransformation,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        label = label?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        placeholder = placeholderContent,
        supportingText = supportingText?.let { { Text(it) } },
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.50f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = unfocusedBorder,
            disabledBorderColor = unfocusedBorder.copy(alpha = 0.40f),
            errorBorderColor = MaterialTheme.colorScheme.error,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f),
            disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        )
    )
}

@Composable
fun MutateJumpNavigatorPill(
    currentIndex: Int,
    totalCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp
) {
    if (totalCount <= 1) return

    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val canGoPrev = currentIndex > 0
    val canGoNext = currentIndex < totalCount - 1
    val prevTint by animateColorAsState(
        targetValue = if (canGoPrev) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "jumpPrevTint"
    )
    val nextTint by animateColorAsState(
        targetValue = if (canGoNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "jumpNextTint"
    )

    Surface(
        shape = MutateShapes.pill,
        color = pillColor,
        shadowElevation = 8.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.22f)
        ),
        modifier = modifier.height(height)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            IconButton(
                onClick = {
                    if (canGoPrev) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPrevious()
                    }
                },
                enabled = canGoPrev,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = prevTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Text(
                text = "${currentIndex + 1}/$totalCount",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            IconButton(
                onClick = {
                    if (canGoNext) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNext()
                    }
                },
                enabled = canGoNext,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = nextTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun MutateConfirmDialog(
    title: String,
    message: String,
    confirmButtonText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
    icon: ImageVector? = null,
    dismissButtonText: String = stringResource(R.string.action_cancel)
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MutateShapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = null,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDestructive) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (message.isNotBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    MutateDualActionPill(
                        dismissText = dismissButtonText,
                        onDismiss = onDismiss,
                        confirmText = confirmButtonText,
                        onConfirm = onConfirm,
                        isConfirmDestructive = isDestructive,
                    )
                }
            }
        }
    }
}

@Composable
fun rememberStableNavBarBottomPadding(): Dp {
    val currentNavPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var stableNavPadding by remember { mutableStateOf(currentNavPadding) }
    if (currentNavPadding > 0.dp) {
        stableNavPadding = currentNavPadding
    }
    return if (currentNavPadding > 0.dp) currentNavPadding else stableNavPadding
}

@Composable
fun MutateStatusBarProtection(
    statusBarPadding: Dp,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null
) {
    val density = LocalDensity.current
    val statusBarPx = with(density) { statusBarPadding.toPx() }
    val maxBelowPx = with(density) { 12.dp.toPx() }
    val topStartPx = with(density) { 4.dp.toPx() }.coerceAtMost(statusBarPx)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(statusBarPadding + 12.dp)
            .zIndex(10f)
            .drawBehind {
                if (size.height <= 0f) return@drawBehind
                val scrollFraction = if (scrollState != null && maxBelowPx > 0f) {
                    (scrollState.value.toFloat() / maxBelowPx).coerceIn(0f, 1f)
                } else {
                    1f
                }
                val extraBelowPx = maxBelowPx * scrollFraction
                val fadeEndPx = (statusBarPx + extraBelowPx).coerceAtMost(size.height)
                if (fadeEndPx <= 1f) return@drawBehind

                val fadeSpanPx = (fadeEndPx - topStartPx).coerceAtLeast(1f)
                val transparentBg = backgroundColor.copy(alpha = 0f)

                fun stopAt(t: Float, alpha: Float): Pair<Float, Color> {
                    val fraction = ((topStartPx + fadeSpanPx * t) / size.height).coerceIn(0f, 1f)
                    return fraction to backgroundColor.copy(alpha = alpha)
                }

                // Translucent top veil starting near the top edge keeps status bar icons legible without shrinking the screen.
                val brush = Brush.verticalGradient(
                    0.0f to backgroundColor.copy(alpha = 0.96f),
                    stopAt(0.00f, 0.96f),
                    stopAt(0.18f, 0.88f),
                    stopAt(0.36f, 0.74f),
                    stopAt(0.54f, 0.56f),
                    stopAt(0.72f, 0.36f),
                    stopAt(0.86f, 0.16f),
                    stopAt(0.95f, 0.05f),
                    stopAt(1.00f, 0.00f),
                    1.0f to transparentBg
                )
                drawRect(brush = brush)
            }
    )
}

@Composable
fun MutateScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actionsReservedWidth: Dp = 0.dp,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .defaultMinSize(minHeight = 38.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            if (navigationIcon != null) {
                navigationIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (actions != null) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = actions
                )
            }
        } else if (actionsReservedWidth > 0.dp) {
            Spacer(modifier = Modifier.width((actionsReservedWidth - 4.dp).coerceAtLeast(0.dp) + 8.dp))
        }
    }
}

@Composable
private fun rememberIsUnmeteredWifiConnected(enabled: Boolean): Boolean {
    if (!enabled) return true
    val context = LocalContext.current.applicationContext
    val connectivityManager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    } ?: return true

    fun checkCurrent(): Boolean {
        return try {
            val network = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        } catch (_: SecurityException) {
            true
        }
    }

    var isUnmetered by remember(connectivityManager) { mutableStateOf(checkCurrent()) }

    DisposableEffect(connectivityManager) {
        isUnmetered = checkCurrent()
        val mainHandler = Handler(Looper.getMainLooper())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isUnmetered = checkCurrent()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                isUnmetered = checkCurrent()
            }

            override fun onLost(network: Network) {
                isUnmetered = checkCurrent()
            }

            override fun onUnavailable() {
                isUnmetered = false
            }
        }
        val registered = runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback, mainHandler)
            true
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { connectivityManager.unregisterNetworkCallback(callback) }
            }
        }
    }

    return isUnmetered
}

@Composable
fun MutateMonitoringStatusIcon(
    masterMonitoringEnabled: Boolean,
    isSleepModeActiveNow: Boolean,
    quietHoursEndHour: Int,
    modifier: Modifier = Modifier,
    onlyWifiEnabled: Boolean = false
) {
    val snackbarState = LocalMutateSnackbarState.current
    val hintDisabled = stringResource(R.string.status_hint_disabled)
    val hintSleep = stringResource(R.string.status_hint_sleep, quietHoursEndHour)
    val hintWifiOnly = stringResource(R.string.status_hint_wifi_only)
    val hintWaitingWifi = stringResource(R.string.status_hint_waiting_wifi)
    val isUnmeteredWifi = rememberIsUnmeteredWifiConnected(
        enabled = masterMonitoringEnabled && !isSleepModeActiveNow && onlyWifiEnabled
    )

    if (!masterMonitoringEnabled) {
        val disabledLabel = stringResource(R.string.status_service_disabled)
        MutateTooltipWrapper(
            tooltipText = disabledLabel,
            placement = MutateTooltipPlacement.BELOW,
            modifier = modifier
        ) {
            IconButton(
                onClick = {
                    snackbarState?.showMessage(hintDisabled, tone = MutateSnackbarTone.WARNING)
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = disabledLabel,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    } else if (isSleepModeActiveNow) {
        val sleepLabel = stringResource(R.string.status_service_sleep, quietHoursEndHour)
        MutateTooltipWrapper(
            tooltipText = sleepLabel,
            placement = MutateTooltipPlacement.BELOW,
            modifier = modifier
        ) {
            IconButton(
                onClick = {
                    snackbarState?.showMessage(hintSleep, tone = MutateSnackbarTone.NEUTRAL)
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bedtime,
                    contentDescription = sleepLabel,
                    tint = MutateStatusColors.sleep(),
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    } else if (onlyWifiEnabled) {
        val wifiLabel = stringResource(
            if (isUnmeteredWifi) R.string.status_service_wifi_only else R.string.status_service_waiting_wifi
        )
        val wifiTint = if (isUnmeteredWifi) {
            MaterialTheme.colorScheme.primary
        } else {
            MutateStatusColors.warning()
        }
        MutateTooltipWrapper(
            tooltipText = wifiLabel,
            placement = MutateTooltipPlacement.BELOW,
            modifier = modifier
        ) {
            IconButton(
                onClick = {
                    snackbarState?.showMessage(
                        message = if (isUnmeteredWifi) hintWifiOnly else hintWaitingWifi,
                        tone = if (isUnmeteredWifi) MutateSnackbarTone.NEUTRAL else MutateSnackbarTone.WARNING
                    )
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(38.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .size(21.dp)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .semantics {
                            role = Role.Image
                            contentDescription = wifiLabel
                        }
                ) {
                    val scale = size.width / 24f
                    val strokePx = 2.0f * scale
                    val clearPx = 4.0f * scale
                    val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val cx = 12f * scale
                    val cy = 17.5f * scale

                    listOf(12.5f, 8.2f, 4.1f).forEach { r ->
                        val radius = r * scale
                        drawArc(
                            color = wifiTint,
                            startAngle = -135f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(cx - radius, cy - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = strokeStyle
                        )
                    }
                    drawCircle(
                        color = wifiTint,
                        radius = 1.25f * scale,
                        center = Offset(cx, cy)
                    )

                    if (!isUnmeteredWifi) {
                        val start = Offset(4.0f * scale, 4.0f * scale)
                        val end = Offset(20.0f * scale, 20.0f * scale)
                        drawLine(
                            color = Color.Transparent,
                            start = start,
                            end = end,
                            strokeWidth = clearPx,
                            cap = StrokeCap.Round,
                            blendMode = BlendMode.Clear
                        )
                        drawLine(
                            color = wifiTint,
                            start = start,
                            end = end,
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

fun shouldShowMonitoringStatusIcon(
    masterMonitoringEnabled: Boolean,
    isSleepModeActiveNow: Boolean,
    onlyWifiEnabled: Boolean
): Boolean = !masterMonitoringEnabled || isSleepModeActiveNow || onlyWifiEnabled

@Composable
fun MutateExpandAllButton(
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val label = stringResource(
        if (isExpanded) R.string.action_collapse_all else R.string.action_expand_all
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expandAllChevronRotation"
    )
    val iconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)

    MutateTooltipWrapper(
        tooltipText = label,
        placement = MutateTooltipPlacement.BELOW,
        modifier = modifier
    ) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier
                .size(38.dp)
                .semantics { contentDescription = label }
        ) {
            Canvas(
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            ) {
                val strokePx = 1.75.dp.toPx()
                val halfW = size.width * 0.31f
                val halfH = size.height * 0.165f
                val cx = size.width / 2f
                val cy = size.height / 2f

                val path = Path().apply {
                    moveTo(cx - halfW, cy - halfH)
                    lineTo(cx, cy + halfH)
                    lineTo(cx + halfW, cy - halfH)
                }
                drawPath(
                    path = path,
                    color = iconColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
fun rememberScrollAutoHideState(
    scrollState: ScrollState,
    enabled: Boolean = true,
    forceVisible: Boolean = false,
    resetKey: Any? = Unit
): Boolean {
    val density = LocalDensity.current
    var isScrollHidden by remember(scrollState) { mutableStateOf(false) }

    LaunchedEffect(forceVisible) {
        if (forceVisible) {
            isScrollHidden = false
        }
    }

    LaunchedEffect(scrollState, enabled, resetKey) {
        isScrollHidden = false
        if (!enabled) return@LaunchedEffect

        val minScrollablePx = with(density) { 48.dp.toPx() }
        val topSafeZonePx = with(density) { 24.dp.toPx() }
        val hideThresholdPx = with(density) { 18.dp.toPx() }
        val showThresholdPx = with(density) { 12.dp.toPx() }

        var lastValue = scrollState.value
        var deltaAccumulator = 0f

        snapshotFlow {
            Triple(
                scrollState.value,
                scrollState.maxValue,
                scrollState.isScrollInProgress
            )
        }.collect { [value, maxValue, inProgress] ->
            if (maxValue <= minScrollablePx || value <= topSafeZonePx) {
                isScrollHidden = false
                deltaAccumulator = 0f
                lastValue = value
                return@collect
            }

            val delta = value - lastValue
            lastValue = value

            if (delta == 0) return@collect

            if (!inProgress) {
                deltaAccumulator = 0f
                return@collect
            }

            if ((delta > 0 && deltaAccumulator < 0f) || (delta < 0 && deltaAccumulator > 0f)) {
                deltaAccumulator = 0f
            }
            deltaAccumulator += delta

            if (deltaAccumulator >= hideThresholdPx) {
                isScrollHidden = true
                deltaAccumulator = 0f
            } else if (deltaAccumulator <= -showThresholdPx) {
                isScrollHidden = false
                deltaAccumulator = 0f
            }
        }
    }

    return enabled && isScrollHidden && !forceVisible
}

@Composable
fun MutateTopActionIsland(
    scrollState: ScrollState,
    statusBarPadding: Dp,
    isHidden: Boolean,
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 720.dp,
    horizontalPadding: Dp = MutateDimens.screenHorizontal,
    showDivider: Boolean = false,
    isSingleAction: Boolean = false,
    onMeasuredWidthPx: (Int) -> Unit = {},
    statusContent: (@Composable RowScope.() -> Unit)? = null,
    actionContent: (@Composable RowScope.() -> Unit)? = null
) {
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.motionScheme
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val islandColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val isTopSnackbarVisible =
        LocalMutateSnackbarState.current?.hostState?.currentSnackbarData != null

    val pillThresholdPx = remember(density) { with(density) { 24.dp.toPx() } }
    val isFloatingPill by remember(scrollState, pillThresholdPx) {
        derivedStateOf { scrollState.value > pillThresholdPx }
    }

    val pillProgress by animateFloatAsState(
        targetValue = if (isFloatingPill) 1f else 0f,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "topIslandPillProgress"
    )
    val pillColor = islandColor.copy(alpha = pillProgress)
    val pillBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = (if (isDark) 0.35f else 0.20f) * pillProgress
    )
    val shadowFraction = ((pillProgress - 0.70f) / 0.30f).coerceIn(0f, 1f)
    val pillElevation = (if (isDark) 8.dp else 4.dp) * shadowFraction

    val hideProgress by animateFloatAsState(
        targetValue = if (isHidden) 1f else 0f,
        animationSpec = if (isHidden) {
            motionScheme.fastSpatialSpec()
        } else {
            motionScheme.defaultSpatialSpec()
        },
        label = "topIslandScrollHideProgress"
    )

    var islandHeightPx by remember { mutableFloatStateOf(0f) }
    val statusBarTopPx = with(density) { statusBarPadding.toPx() }
    val topGapPx = with(density) { 6.dp.toPx() }
    val shadowMarginPx = with(density) { 24.dp.toPx() }

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .widthIn(max = maxContentWidth)
            .fillMaxWidth()
            .padding(top = statusBarPadding + 6.dp, end = horizontalPadding),
        contentAlignment = Alignment.TopEnd
    ) {
        AnimatedVisibility(
            visible = !isTopSnackbarVisible,
            enter = fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                    scaleIn(
                        initialScale = 0.90f,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    ),
            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                    scaleOut(
                        targetScale = 0.90f,
                        animationSpec = motionScheme.fastEffectsSpec()
                    )
        ) {
            Surface(
                shape = CircleShape,
                color = pillColor,
                tonalElevation = 0.dp,
                shadowElevation = pillElevation,
                border = BorderStroke(1.dp, pillBorderColor),
                modifier = Modifier
                    .onSizeChanged { size ->
                        islandHeightPx = size.height.toFloat()
                        onMeasuredWidthPx(size.width)
                    }
                    .graphicsLayer {
                        val hideDistance = if (islandHeightPx > 0f) {
                            statusBarTopPx + topGapPx + islandHeightPx + shadowMarginPx
                        } else {
                            0f
                        }
                        translationY = -hideProgress * hideDistance
                        alpha = (1f - hideProgress * 1.15f).coerceIn(0f, 1f)
                    }
            ) {
                val horizontalPillPadding = if (isSingleAction) 4.dp else 6.dp

                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Row(
                        modifier = Modifier
                            .animateContentSize(animationSpec = motionScheme.fastSpatialSpec())
                            .padding(horizontal = horizontalPillPadding, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        statusContent?.invoke(this)
                        if (showDivider && statusContent != null && actionContent != null) {
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        actionContent?.invoke(this)
                    }
                }
            }
        }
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
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surface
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
        border = null,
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

@Composable
fun MutateGroupCard(
    title: String,
    badgeCount: Int,
    unreadCount: Int,
    isCollapsed: Boolean,
    canCollapse: Boolean,
    modifier: Modifier = Modifier,
    errorCount: Int = 0,
    hasErrors: Boolean = errorCount > 0,
    isAllPaused: Boolean = false,
    icon: ImageVector = Icons.Outlined.Folder,
    onToggleCollapse: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .clip(MutateShapes.large)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val headerShape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = if (canCollapse && isCollapsed) 28.dp else 0.dp,
                bottomEnd = if (canCollapse && isCollapsed) 28.dp else 0.dp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = MaterialTheme.colorScheme.primary),
                        onClick = {
                            if (canCollapse) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCollapse()
                            }
                        },
                        onLongClick = if (onLongClick != null) {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongClick()
                            }
                        } else null
                    )
                    .padding(
                        horizontal = MutateDimens.cardPaddingHorizontal,
                        vertical = MutateDimens.cardPaddingVertical
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val displayIcon = if (icon == Icons.Outlined.Folder && canCollapse && !isCollapsed) {
                    Icons.Outlined.FolderOpen
                } else {
                    icon
                }

                val iconTint = if (unreadCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                val titleColor = if (unreadCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = displayIcon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(MutateDimens.iconSize)
                        )

                        if (isAllPaused) {
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PauseCircle,
                                    contentDescription = stringResource(R.string.status_badge_paused),
                                    tint = MutateStatusColors.warning(),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val actualErrorCount = if (errorCount > 0) errorCount else if (hasErrors) 1 else 0

                    if (actualErrorCount > 0) {
                        Text(
                            text = "$actualErrorCount",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                        MutateDotSeparator()
                    }

                    if (unreadCount > 0) {
                        Text(
                            text = "$unreadCount",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            if (canCollapse) {
                AnimatedVisibility(
                    visible = !isCollapsed,
                    enter = expandVertically(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
                    ) + fadeIn(
                        initialAlpha = 0.25f,
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                    ),
                    exit = shrinkVertically(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
                    ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        content = content
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = content
                )
            }
        }
    }
}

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
                    .padding(horizontal = 24.dp),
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
                    .padding(horizontal = 24.dp)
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
                                val initialPos = kotlin.math.round((touchClamped / usableWidthPx) * 24f).toInt().coerceIn(0, 24)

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
                                        val movePos = kotlin.math.round((moveClamped / usableWidthPx) * 24f).toInt().coerceIn(0, 24)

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
                    .padding(horizontal = 28.dp),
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
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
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
    onItemClick: (Long) -> Unit
) {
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
                                MaterialTheme.colorScheme.surface
                            },
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = if (!selected && !isCustomChip) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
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

@Composable
fun MutateSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 6.dp)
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

@Stable
class MutateSnackbarState(
    val hostState: SnackbarHostState,
    private val scope: CoroutineScope? = null,
    val onOverlaySheetVisibilityChanged: (Boolean) -> Unit = {}
) {
    private var currentJob: Job? = null

    fun showMessage(
        message: String,
        title: String? = null,
        tone: MutateSnackbarTone = MutateSnackbarTone.NEUTRAL,
        duration: SnackbarDuration = SnackbarDuration.Short
    ) {
        val targetScope = scope ?: return
        currentJob?.cancel()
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
    MutateSnackbarAutoDismissEffect(hostState)
    if (isSuppressed) return

    val visibilityTransition = updateTransition(
        targetState = hostState.currentSnackbarData != null,
        label = "topSnackbarVisibility"
    )
    MutateSnackbarBanner(
        hostState = hostState,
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
    hostState: SnackbarHostState,
    visibilityTransition: Transition<Boolean>,
    modifier: Modifier = Modifier,
    showShadow: Boolean = true
) {
    val currentSnackbarData = hostState.currentSnackbarData
    var visibleSnackbar by remember { mutableStateOf(currentSnackbarData) }
    if (currentSnackbarData != null) {
        visibleSnackbar = currentSnackbarData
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
private fun MutateTopOverlaySnackbarPopup(
    hostState: SnackbarHostState,
    statusBarTopPx: Int,
    showShadow: Boolean = true,
    onPopupSettled: () -> Unit = {}
) {
    val currentSnackbarData = hostState.currentSnackbarData
    val visibilityTransition = updateTransition(
        targetState = currentSnackbarData != null,
        label = "modalTopSnackbarVisibility"
    )
    val shouldShowPopup = currentSnackbarData != null ||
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
                hostState = hostState,
                visibilityTransition = visibilityTransition,
                showShadow = showShadow,
                modifier = Modifier.align(Alignment.TopCenter)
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

    var dragStartOffset by remember { mutableFloatStateOf(0f) }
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
                val activeState = internalStateRef.get()
                val currentOffset = try { activeState?.requireOffset() ?: 0f } catch (_: Exception) { 0f }
                val dragDistance = (currentOffset - dragStartOffset).coerceAtLeast(0f)

                val isFreshNestedFling = (System.currentTimeMillis() - lastFlingTimestamp) < 150L
                val activeNestedVel = if (isFreshNestedFling) nestedFlingVelocityY else 0f
                val maxVel = maxOf(pointerVelocityY, activeNestedVel)

                // Only treat this as a vertical sheet drag/fling if the sheet actually translated downward
                // or a fresh vertical scroll fling was just dispatched; never veto predictive back or scrim taps.
                val isVerticalDragOrFling = dragDistance >= currentMinSheetDragPx || activeNestedVel > 125f

                if (!isVerticalDragOrFling) {
                    pointerVelocityY = 0f
                    nestedFlingVelocityY = 0f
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
                    pointerVelocityY = 0f
                    nestedFlingVelocityY = 0f
                    false
                } else {
                    val dismissThreshold = if (sheetHeightPx > 0f) {
                        minOf(currentTargetThresholdPx, sheetHeightPx * 0.28f)
                    } else {
                        currentTargetThresholdPx
                    }

                    val isFastFlick = maxVel > 450f && (dragDistance >= currentMinFlingTravelPx || !innerScrollConsumed)
                    val isDeepDrag = dragDistance >= dismissThreshold

                    pointerVelocityY = 0f
                    nestedFlingVelocityY = 0f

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
                dragStartOffset = startOffset
                innerScrollConsumed = false
                pointerVelocityY = 0f
                nestedFlingVelocityY = 0f

                velocityTracker.resetTracking()
                // Add the sheet's translation offset so velocity is computed in stationary container space
                velocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, down.position.y + startOffset))

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    val currentSheetOffset = try { internalStateRef.get()?.requireOffset() ?: startOffset } catch (_: Exception) { startOffset }

                    if (change == null || !change.pressed) {
                        val calculated = velocityTracker.calculateVelocity()
                        pointerVelocityY = calculated.y.coerceAtLeast(0f)
                        break
                    }

                    velocityTracker.addPosition(
                        change.uptimeMillis,
                        Offset(change.position.x, change.position.y + currentSheetOffset)
                    )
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
            Surface(
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (fillMaxHeight) Modifier.fillMaxHeight() else Modifier)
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
                .then(
                    if (fillMaxHeight) Modifier.weight(1f)
                    else Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 440.dp)
                )
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { [value, label] ->
                val isSelected = selected == value

                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(value)
                    },
                    shapes = ToggleButtonDefaults.shapesFor(52.dp),
                    colors = ToggleButtonDefaults.colors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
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
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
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

private val FAVICON_BG_LIGHT = listOf(Color(0xFFE3F2FD), Color(0xFFF3E5F5), Color(0xFFE8F5E9), Color(0xFFFFF3E0), Color(0xFFFFEBEE), Color(0xFFE0F2F1))
private val FAVICON_TEXT_LIGHT = listOf(Color(0xFF1565C0), Color(0xFF6A1B9A), Color(0xFF2E7D32), Color(0xFFEF6C00), Color(0xFFC62828), Color(0xFF00695C))
private val FAVICON_BG_DARK = listOf(Color(0xFF0D47A1), Color(0xFF4A148C), Color(0xFF1B5E20), Color(0xFFE65100), Color(0xFFB71C1C), Color(0xFF004D40))
private val FAVICON_TEXT_DARK = listOf(Color(0xFFBBDEFB), Color(0xFFE1BEE7), Color(0xFFC8E6C9), Color(0xFFFFE0B2), Color(0xFFFFCDD2), Color(0xFFB2DFDB))
private val GrayscaleColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun MutateFavicon(
    url: String,
    modifier: Modifier = Modifier,
    name: String = "",
    containerSize: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = MutateShapes.extraSmall,
    isActive: Boolean = true,
    allowNetworkFetch: Boolean = true
) {
    val domain = remember(url) { getDomain(url) }
    val letter = remember(name, domain) {
        name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase()
            ?: domain.removePrefix("www.").firstOrNull { it.isLetterOrDigit() }?.uppercase()
            ?: "🌐"
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val colorIndex = remember(domain) { abs(domain.hashCode()) % FAVICON_BG_LIGHT.size }

    val activeBgColor = if (isDark) FAVICON_BG_DARK[colorIndex].copy(alpha = 0.5f) else FAVICON_BG_LIGHT[colorIndex]
    val activeTextColor = if (isDark) FAVICON_TEXT_DARK[colorIndex] else FAVICON_TEXT_LIGHT[colorIndex]

    val bgColor = if (isActive) activeBgColor else MaterialTheme.colorScheme.surfaceContainer
    val textColor = if (isActive) activeTextColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    val context = LocalContext.current
    val density = LocalDensity.current
    val iconSizePx = remember(iconSize, density) { with(density) { iconSize.roundToPx() } }
    val faviconUrls by FaviconStore.observeUrls(context).collectAsState()
    val originKey = remember(url) { FaviconStore.normalizeOrigin(url) }
    val storedIconUrl = originKey?.let { faviconUrls[it] }

    val iconUrl = remember(url, storedIconUrl, context) {
        val candidate = storedIconUrl ?: FaviconStore.buildDefaultFaviconUrl(url)
        when {
            candidate == null -> null
            !FaviconStore.isSupportedFaviconUrl(candidate) -> null
            !FaviconStore.isSafeIconTarget(pageUrl = url, iconUrl = candidate) -> null
            LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, url) -> null
            LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, candidate) -> null
            FaviconStore.isTemporarilyFailed(candidate) -> null
            else -> candidate
        }
    }

    val imageRequest = remember(iconUrl, context, iconSizePx, allowNetworkFetch) {
        iconUrl?.let { targetUrl ->
            ImageRequest.Builder(context)
                .data(targetUrl)
                .size(iconSizePx)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(
                    if (allowNetworkFetch) CachePolicy.ENABLED else CachePolicy.DISABLED
                )
                .build()
        }
    }
    var isFaviconLoaded by remember(iconUrl) { mutableStateOf(false) }

    Surface(
        shape = shape,
        color = bgColor,
        border = null,
        modifier = modifier.size(containerSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!isFaviconLoaded || imageRequest == null) {
                Text(
                    text = letter,
                    fontSize = (containerSize.value * 0.45f).sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }

            if (imageRequest != null && iconUrl != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    alpha = if (isActive) 1f else 0.58f,
                    colorFilter = if (isActive) null else GrayscaleColorFilter,
                    onLoading = { isFaviconLoaded = false },
                    onSuccess = { isFaviconLoaded = true },
                    onError = { state ->
                        isFaviconLoaded = false
                        FaviconStore.markFailed(iconUrl, state.result.throwable)
                    },
                    modifier = Modifier
                        .size(iconSize)
                        .clip(shape)
                )
            }
        }
    }
}

@Composable
fun MutateBadgedFavicon(
    url: String,
    colorTag: Int,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    name: String = "",
    containerSize: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = MutateShapes.extraSmall,
    allowNetworkFetch: Boolean = true
) {
    val tagColor = remember(colorTag) { SiteColorTag.fromId(colorTag).color }
    val dotSize = if (containerSize >= 44.dp) 11.dp else 10.dp
    val badgeSize = if (containerSize >= 44.dp) 15.dp else 13.dp

    Box(
        modifier = modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        MutateFavicon(
            url = url,
            name = name,
            containerSize = containerSize,
            iconSize = iconSize,
            shape = shape,
            isActive = isActive,
            allowNetworkFetch = allowNetworkFetch
        )

        if (colorTag != 0) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .align(Alignment.TopStart)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(tagColor)
            )
        }

        if (!isActive) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PauseCircle,
                    contentDescription = stringResource(R.string.status_badge_paused),
                    tint = MutateStatusColors.warning(),
                    modifier = Modifier.size(badgeSize)
                )
            }
        }
    }
}

@Composable
fun MutateEmptyStatePlaceholder(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 60.dp,
    compact: Boolean = false,
    actionContent: (@Composable () -> Unit)? = null
) {
    val circleSize = if (compact) 44.dp else 56.dp
    val iconSize = if (compact) 22.dp else 28.dp
    val spacing = if (compact) 8.dp else 12.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPadding, start = 24.dp, end = 24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(circleSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
                modifier = Modifier.fillMaxWidth(0.88f)
            )
            if (actionContent != null) {
                if (!compact) {
                    Spacer(modifier = Modifier.height(4.dp))
                }
                actionContent()
            }
        }
    }
}

@Composable
fun MutateDotSeparator(
    modifier: Modifier = Modifier,
    alpha: Float = 0.48f
) {
    Text(
        text = "•",
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
        modifier = modifier
    )
}

data class MutateTextToolbarData(
    val rect: Rect,
    val onCopy: (() -> Unit)?,
    val onSelectAll: (() -> Unit)?
)

class MutateTextToolbar(
    private val onShow: (MutateTextToolbarData) -> Unit,
    private val onHide: () -> Unit
) : androidx.compose.ui.platform.TextToolbar {
    override var status: androidx.compose.ui.platform.TextToolbarStatus = androidx.compose.ui.platform.TextToolbarStatus.Hidden
        private set

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        status = androidx.compose.ui.platform.TextToolbarStatus.Shown
        onShow(MutateTextToolbarData(rect, onCopyRequested, onSelectAllRequested))
    }

    override fun hide() {
        status = androidx.compose.ui.platform.TextToolbarStatus.Hidden
        onHide()
    }
}

private class ActiveContextMenuRequest(
    val dataProvider: TextContextMenuDataProvider,
    val session: TextContextMenuSession
)

@Composable
fun ProvideMutateTextToolbar(
    content: @Composable () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var legacyToolbarData by remember { mutableStateOf<MutateTextToolbarData?>(null) }
    var activeContextMenu by remember { mutableStateOf<ActiveContextMenuRequest?>(null) }
    var containerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val customTextToolbar = remember {
        MutateTextToolbar(
            onShow = { legacyToolbarData = it },
            onHide = { legacyToolbarData = null }
        )
    }

    val contextMenuProvider = remember {
        object : TextContextMenuProvider {
            override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
                activeContextMenu?.session?.close()
                suspendCancellableCoroutine { continuation ->
                    val session = object : TextContextMenuSession {
                        override fun close() {
                            if (activeContextMenu?.session === this) {
                                activeContextMenu = null
                            }
                            if (continuation.isActive) {
                                continuation.resume(Unit)
                            }
                        }
                    }
                    val request = ActiveContextMenuRequest(dataProvider, session)
                    activeContextMenu = request
                    continuation.invokeOnCancellation {
                        if (activeContextMenu === request) {
                            activeContextMenu = null
                        }
                    }
                }
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        focusManager.clearFocus(force = true)
        activeContextMenu?.session?.close()
        customTextToolbar.hide()
    }

    CompositionLocalProvider(
        LocalTextContextMenuToolbarProvider provides contextMenuProvider,
        androidx.compose.ui.platform.LocalTextToolbar provides customTextToolbar
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { containerCoordinates = it }
        ) {
            content()

            val activeRequest = activeContextMenu
            val activeBounds = remember(activeRequest, containerCoordinates) {
                val coords = containerCoordinates
                if (activeRequest != null && coords != null && coords.isAttached) {
                    runCatching { activeRequest.dataProvider.contentBounds(coords) }.getOrNull()
                } else {
                    null
                }
            }

            if (activeRequest != null) {
                val menuData = activeRequest.dataProvider.data()
                val copyItem = menuData.components
                    .filterIsInstance<TextContextMenuItem>()
                    .firstOrNull { it.key == TextContextMenuKeys.CopyKey }
                val selectAllItem = menuData.components
                    .filterIsInstance<TextContextMenuItem>()
                    .firstOrNull { it.key == TextContextMenuKeys.SelectAllKey }

                if (copyItem != null || selectAllItem != null) {
                    MutateSelectionToolbarPopup(
                        selectionBounds = activeBounds,
                        onCopy = copyItem?.let { item ->
                            {
                                // Close session before invoking Copy so selection reset never flashes a lone Select All button
                                val session = activeRequest.session
                                session.close()
                                item.onClick(session)
                            }
                        },
                        onSelectAll = selectAllItem?.let { item ->
                            {
                                item.onClick(activeRequest.session)
                            }
                        },
                        onDismissRequest = { activeRequest.session.close() }
                    )
                }
            } else {
                legacyToolbarData?.let { data ->
                    MutateSelectionToolbarPopup(
                        selectionBounds = data.rect,
                        onCopy = data.onCopy?.let { cb ->
                            {
                                customTextToolbar.hide()
                                cb.invoke()
                            }
                        },
                        onSelectAll = data.onSelectAll,
                        onDismissRequest = { customTextToolbar.hide() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MutateSelectionToolbarPopup(
    selectionBounds: Rect?,
    onCopy: (() -> Unit)?,
    onSelectAll: (() -> Unit)?,
    onDismissRequest: () -> Unit
) {
    if (onCopy == null && onSelectAll == null) return

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val palette = LocalMutateSnackbarPalette.current
    val capsuleBgColor = palette.container
    val contentColor = palette.content
    val dividerColor = contentColor.copy(alpha = 0.22f)

    val positionProvider = remember(selectionBounds) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                layoutDirection.hashCode()

                val validBounds = selectionBounds?.takeIf { it.width > 0f || it.height > 0f }

                val selLeft = if (validBounds != null) anchorBounds.left + validBounds.left.roundToInt() else anchorBounds.left
                val selRight = if (validBounds != null) anchorBounds.left + validBounds.right.roundToInt() else anchorBounds.right
                val selTop = if (validBounds != null) anchorBounds.top + validBounds.top.roundToInt() else anchorBounds.top
                val selBottom = if (validBounds != null) anchorBounds.top + validBounds.bottom.roundToInt() else anchorBounds.bottom

                val centerX = (selLeft + selRight) / 2
                var x = centerX - (popupContentSize.width / 2)
                x = x.coerceIn(16, (windowSize.width - popupContentSize.width - 16).coerceAtLeast(16))

                // Inner 10.dp shadow margin already provides visual spacing around the pill
                val spacingPx = with(density) { 2.dp.roundToPx() }
                var y = selTop - popupContentSize.height - spacingPx
                if (y < with(density) { 36.dp.roundToPx() }) {
                    y = selBottom + spacingPx
                }
                y = y.coerceIn(16, (windowSize.height - popupContentSize.height - 16).coerceAtLeast(16))

                return IntOffset(x, y)
            }
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        ),
        onDismissRequest = onDismissRequest
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            Surface(
                shape = MutateShapes.pill,
                color = capsuleBgColor,
                shadowElevation = 4.dp,
                border = null
            ) {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onCopy != null) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopy()
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = contentColor
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                .height(34.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_copy),
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (onCopy != null && onSelectAll != null) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(14.dp)
                                .background(dividerColor)
                        )
                    }

                    if (onSelectAll != null) {
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectAll()
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = contentColor
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                .height(34.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_select_all),
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MutatePullToRefreshIndicator(
    pullProgress: Float,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val capsuleColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val blueColor = Color(0xFF1A73E8)
    val redColor = Color(0xFFE53935)
    val yellowColor = Color(0xFFFBC02D)

    val wavePhase = if (isRefreshing) {
        val infiniteTransition = rememberInfiniteTransition(label = "mutateWave")
        val phase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 950, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhaseAngle"
        )
        phase
    } else {
        0f
    }

    val clampedProgress = pullProgress.coerceIn(0f, 1f)
    val scale = if (isRefreshing) {
        1f
    } else {
        (0.70f + 0.30f * clampedProgress).coerceIn(0.70f, 1f)
    }
    val contentAlpha = if (isRefreshing) {
        1f
    } else {
        (0.35f + 0.65f * clampedProgress).coerceIn(0f, 1f)
    }

    Surface(
        shape = CircleShape,
        color = capsuleColor,
        shadowElevation = 6.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.18f)
        ),
        modifier = modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            val strokeWidth = 7.0.dp.toPx()
            val spacing = 10.5.dp.toPx()

            val xPositions = listOf(cx - spacing, cx, cx + spacing)
            val colors = listOf(
                blueColor.copy(alpha = contentAlpha),
                redColor.copy(alpha = contentAlpha),
                yellowColor.copy(alpha = contentAlpha)
            )

            val phaseDelays = listOf(0f, -0.85f, -1.70f)
            val minHeight = 11.0.dp.toPx()
            val maxHeight = 24.0.dp.toPx()

            for (i in 0..2) {
                val currentHeight = if (isRefreshing) {
                    val sinVal = kotlin.math.sin(wavePhase + phaseDelays[i])
                    val normalized = (sinVal + 1f) / 2f
                    minHeight + (maxHeight - minHeight) * normalized
                } else {
                    val startThreshold = i * 0.15f
                    val progressForPill = ((clampedProgress - startThreshold) / (1f - startThreshold)).coerceIn(0f, 1f)
                    strokeWidth + (maxHeight - strokeWidth) * progressForPill
                }

                val lineLength = (currentHeight - strokeWidth).coerceAtLeast(0f)
                val y1 = cy - lineLength / 2f
                val y2 = cy + lineLength / 2f

                drawLine(
                    color = colors[i],
                    start = Offset(xPositions[i], y1),
                    end = Offset(xPositions[i], y2),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun MutatePullToRefreshLayout(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    statusBarPadding: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val pullState = rememberPullToRefreshState()
    val thresholdDp = 90.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .pullToRefresh(
                isRefreshing = isRefreshing,
                state = pullState,
                enabled = enabled,
                threshold = thresholdDp,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRefresh()
                }
            )
    ) {
        content()

        MutatePullToRefreshOverlay(
            pullState = pullState,
            isRefreshing = isRefreshing,
            statusBarPadding = statusBarPadding,
            thresholdDp = thresholdDp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(5f)
        )
    }
}

@Composable
private fun MutatePullToRefreshOverlay(
    pullState: androidx.compose.material3.pulltorefresh.PullToRefreshState,
    isRefreshing: Boolean,
    statusBarPadding: Dp,
    thresholdDp: Dp,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pullFraction = pullState.distanceFraction
    val isThresholdReached = pullFraction >= 1f

    LaunchedEffect(isThresholdReached) {
        if (isThresholdReached && !isRefreshing) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    if (isRefreshing || pullFraction > 0.01f) {
        val restingTopDp = statusBarPadding + 12.dp
        val startTopDp = (-46).dp
        val currentTopDp = if (pullFraction <= 1f) {
            lerp(startTopDp, restingTopDp, pullFraction.coerceIn(0f, 1f))
        } else {
            restingTopDp + thresholdDp * ((pullFraction - 1f) * 0.35f)
        }

        MutatePullToRefreshIndicator(
            pullProgress = pullFraction,
            isRefreshing = isRefreshing,
            modifier = modifier.offset { IntOffset(x = 0, y = currentTopDp.roundToPx()) }
        )
    }
}

enum class MutateTooltipPlacement {
    ABOVE,
    BELOW,
    START,
    END
}

@Composable
fun MutateTooltipWrapper(
    tooltipText: String,
    modifier: Modifier = Modifier,
    placement: MutateTooltipPlacement = MutateTooltipPlacement.ABOVE,
    content: @Composable () -> Unit
) {
    val anchorPosition = when (placement) {
        MutateTooltipPlacement.ABOVE -> TooltipAnchorPosition.Above
        MutateTooltipPlacement.BELOW -> TooltipAnchorPosition.Below
        MutateTooltipPlacement.START -> TooltipAnchorPosition.Start
        MutateTooltipPlacement.END -> TooltipAnchorPosition.End
    }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = anchorPosition,
            spacingBetweenTooltipAndAnchor = 12.dp
        ),
        tooltip = {
            Surface(
                shape = MutateShapes.pill,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shadowElevation = 6.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.24f)
                )
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 64.dp, max = 220.dp)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tooltipText,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        },
        state = rememberTooltipState(),
        modifier = modifier,
        content = content
    )
}

internal fun mutateCardExpandTransition(isExpanding: Boolean): ContentTransform =
    ContentTransform(
        targetContentEnter = fadeIn(
            animationSpec = tween(durationMillis = if (isExpanding) 110 else 95)
        ),
        initialContentExit = fadeOut(
            animationSpec = tween(durationMillis = if (isExpanding) 65 else 85)
        ),
        sizeTransform = SizeTransform(
            clip = true,
            sizeAnimationSpec = { _, _ ->
                val spatialSpring = spring(
                    dampingRatio = 0.62f,
                    stiffness = 1400f,
                    visibilityThreshold = IntSize(1, 1)
                )
                if (isExpanding) {
                    spatialSpring
                } else {
                    FloorBounceIntSizeSpec(spatialSpring)
                }
            }
        )
    )

private class FloorBounceIntSizeSpec(
    private val baseSpec: FiniteAnimationSpec<IntSize>
) : FiniteAnimationSpec<IntSize> {
    override fun <V : AnimationVector> vectorize(
        converter: TwoWayConverter<IntSize, V>
    ): VectorizedFiniteAnimationSpec<V> {
        val baseVectorized = baseSpec.vectorize(converter)

        @Suppress("UNCHECKED_CAST")
        fun sanitizedVelocity(
            initialValue: V,
            targetValue: V,
            initialVelocity: V
        ): V {
            if (initialValue is AnimationVector2D &&
                targetValue is AnimationVector2D &&
                initialVelocity is AnimationVector2D &&
                initialValue.v2 > targetValue.v2 &&
                initialVelocity.v2 > 0f
            ) {
                return AnimationVector2D(initialVelocity.v1, 0f) as V
            }
            return initialVelocity
        }

        return object : VectorizedFiniteAnimationSpec<V> {
            override fun getValueFromNanos(
                playTimeNanos: Long,
                initialValue: V,
                targetValue: V,
                initialVelocity: V
            ): V {
                val effectiveVel = sanitizedVelocity(initialValue, targetValue, initialVelocity)
                val value = baseVectorized.getValueFromNanos(
                    playTimeNanos, initialValue, targetValue, effectiveVel
                )
                if (value is AnimationVector2D &&
                    initialValue is AnimationVector2D &&
                    targetValue is AnimationVector2D &&
                    initialValue.v2 > targetValue.v2 &&
                    value.v2 < targetValue.v2
                ) {
                    @Suppress("UNCHECKED_CAST")
                    return AnimationVector2D(
                        value.v1,
                        targetValue.v2 + (targetValue.v2 - value.v2)
                    ) as V
                }
                return value
            }

            override fun getVelocityFromNanos(
                playTimeNanos: Long,
                initialValue: V,
                targetValue: V,
                initialVelocity: V
            ): V {
                val effectiveVel = sanitizedVelocity(initialValue, targetValue, initialVelocity)
                val value = baseVectorized.getValueFromNanos(
                    playTimeNanos, initialValue, targetValue, effectiveVel
                )
                val vel = baseVectorized.getVelocityFromNanos(
                    playTimeNanos, initialValue, targetValue, effectiveVel
                )
                if (value is AnimationVector2D &&
                    vel is AnimationVector2D &&
                    initialValue is AnimationVector2D &&
                    targetValue is AnimationVector2D &&
                    initialValue.v2 > targetValue.v2 &&
                    value.v2 < targetValue.v2
                ) {
                    @Suppress("UNCHECKED_CAST")
                    return AnimationVector2D(vel.v1, -vel.v2) as V
                }
                return vel
            }

            override fun getDurationNanos(
                initialValue: V,
                targetValue: V,
                initialVelocity: V
            ): Long {
                val effectiveVel = sanitizedVelocity(initialValue, targetValue, initialVelocity)
                return baseVectorized.getDurationNanos(
                    initialValue, targetValue, effectiveVel
                )
            }
        }
    }
}