@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.serhiizbarazkyi.mutate.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

object MutateDimens {
    val screenHorizontal = 16.dp
    val cardPaddingHorizontal = 18.dp
    val cardPaddingVertical = 16.dp
    val cardExpandedBottomPadding = 20.dp
    val sectionSpacing = 12.dp
    val segmentedCardGap = 3.dp
    val iconSize = 20.dp
    val controlHeight = 38.dp
    val actionButtonHeight = 48.dp
    val textFieldMinHeight = 52.dp
}

object MutateShapes {
    val large = RoundedCornerShape(28.dp)
    val medium = RoundedCornerShape(16.dp)
    val small = RoundedCornerShape(12.dp)
    val extraSmall = RoundedCornerShape(8.dp)
    val pill = CircleShape
    val textFieldMultiline = RoundedCornerShape(20.dp)
}

fun mutateSegmentedCardShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 28.dp,
    innerRadius: Dp = 8.dp
): Shape {
    if (count <= 1) return RoundedCornerShape(outerRadius)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = outerRadius,
            topEnd = outerRadius,
            bottomStart = innerRadius,
            bottomEnd = innerRadius
        )
        count - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            topEnd = innerRadius,
            bottomStart = outerRadius,
            bottomEnd = outerRadius
        )
        else -> RoundedCornerShape(innerRadius)
    }
}

object MutateStatusColors {
    val activeLight = Color(0xFF1B6B50)
    val activeDark = Color(0xFF76D6B4)

    val warningLight = Color(0xFFD84315)
    val warningDark = Color(0xFFFFB74D)

    val modifiedLight = Color(0xFF8A5A00)
    val modifiedDark = Color(0xFFF0C667)

    val sleepLight = Color(0xFF6750A4)
    val sleepDark = Color(0xFFCBB2FF)

    val neutralLight = Color(0xFF2B2E35)
    val neutralDark = Color(0xFFD6DAE3)

    @Composable
    fun active(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) activeDark else activeLight

    @Composable
    fun warning(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) warningDark else warningLight

    @Composable
    fun modified(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) modifiedDark else modifiedLight

    @Composable
    fun sleep(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) sleepDark else sleepLight

    @Composable
    fun neutral(): Color =
        if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) neutralDark else neutralLight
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
    isSegmented: Boolean = false,
    wrapContentInCard: Boolean = true,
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

    val headerInner: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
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
                        val isHelpActive = isExplanationExpanded && (!isCollapsible || isExpanded)
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(
                                if (isHelpActive) R.string.action_hide_help else R.string.action_show_help
                            ),
                            tint = if (isHelpActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (isSegmented) {
        val segmentedBottomCorner by animateDpAsState(
            targetValue = if (!isCollapsible || isExpanded) 8.dp else 28.dp,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "segmentedSectionBottomCorner"
        )
        val segmentedHeaderShape = RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp,
            bottomStart = segmentedBottomCorner,
            bottomEnd = segmentedBottomCorner
        )
        val segmentedBodyShape = RoundedCornerShape(
            topStart = 8.dp,
            topEnd = 8.dp,
            bottomStart = 28.dp,
            bottomEnd = 28.dp
        )

        val renderSegmentedBody: @Composable () -> Unit = {
            CompositionLocalProvider(
                LocalSectionExplanationExpanded provides isExplanationExpanded
            ) {
                if (wrapContentInCard) {
                    Surface(
                        shape = segmentedBodyShape,
                        color = containerColor,
                        border = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = MutateDimens.segmentedCardGap)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = MutateDimens.cardPaddingHorizontal,
                                    vertical = 16.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            content = content
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = MutateDimens.segmentedCardGap),
                        verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap),
                        content = content
                    )
                }
            }
        }

        Column(modifier = modifier.fillMaxWidth()) {
            Surface(
                shape = segmentedHeaderShape,
                color = containerColor,
                border = null,
                modifier = Modifier.fillMaxWidth()
            ) {
                val headerModifier = if (isCollapsible && onToggleExpand != null) {
                    Modifier
                        .fillMaxWidth()
                        .clip(segmentedHeaderShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = MaterialTheme.colorScheme.primary),
                            onClick = onToggleExpand
                        )
                        .padding(
                            horizontal = MutateDimens.cardPaddingHorizontal,
                            vertical = MutateDimens.cardPaddingVertical
                        )
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = MutateDimens.cardPaddingHorizontal,
                            vertical = MutateDimens.cardPaddingVertical
                        )
                }

                Row(
                    modifier = headerModifier,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    headerInner()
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
                    renderSegmentedBody()
                }
            } else {
                renderSegmentedBody()
            }
        }
        return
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
                headerInner()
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
    enabled: Boolean = true,
    cardShape: Shape? = null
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

    val rowContent: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier,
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

    if (cardShape != null) {
        Surface(
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = null,
            modifier = modifier.fillMaxWidth()
        ) {
            rowContent(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = MaterialTheme.colorScheme.primary)
                    ) { onCheckedChange(!checked) }
                    .padding(horizontal = MutateDimens.cardPaddingHorizontal, vertical = 10.dp)
            )
        }
    } else {
        rowContent(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = MaterialTheme.colorScheme.primary)
                ) { onCheckedChange(!checked) }
                .padding(horizontal = 8.dp, vertical = 6.dp)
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
    enabled: Boolean = true,
    cardShape: Shape? = null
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

    val textContent: @Composable (Modifier) -> Unit = { columnModifier ->
        Column(modifier = columnModifier) {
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
    }

    if (cardShape != null) {
        Surface(
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = null,
            modifier = modifier.fillMaxWidth()
        ) {
            if (onTextClick != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    textContent(
                        Modifier
                            .weight(1f)
                            .clickable(
                                enabled = enabled,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = MaterialTheme.colorScheme.primary),
                                onClick = onTextClick
                            )
                            .padding(
                                start = MutateDimens.cardPaddingHorizontal,
                                end = 12.dp,
                                top = 12.dp,
                                bottom = 12.dp
                            )
                    )

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(
                                MaterialTheme.colorScheme.outlineVariant.copy(
                                    alpha = if (enabled) 0.55f else 0.25f
                                )
                            )
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    MutateSwitch(
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        enabled = enabled
                    )

                    Spacer(modifier = Modifier.width(MutateDimens.cardPaddingHorizontal))
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = MaterialTheme.colorScheme.primary)
                        ) { onCheckedChange(!checked) }
                        .padding(horizontal = MutateDimens.cardPaddingHorizontal, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    textContent(Modifier.weight(1f).padding(end = 12.dp))

                    MutateSwitch(
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        enabled = enabled
                    )
                }
            }
        }
        return
    }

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

        textContent(columnModifier)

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
    leadingValueContent: (@Composable () -> Unit)? = null,
    cardShape: Shape? = null
) {
    val isExplanationVisible = LocalSectionExplanationExpanded.current && !description.isNullOrBlank()

    val rowContent: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier,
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

    if (cardShape != null) {
        Surface(
            shape = cardShape,
            color = MaterialTheme.colorScheme.surface,
            border = null,
            modifier = modifier.fillMaxWidth()
        ) {
            rowContent(
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = MaterialTheme.colorScheme.primary),
                        onClick = onClick
                    )
                    .padding(horizontal = MutateDimens.cardPaddingHorizontal, vertical = 12.dp)
            )
        }
    } else {
        rowContent(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = MaterialTheme.colorScheme.primary),
                    onClick = onClick
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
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
    placeholderContent: (@Composable () -> Unit)? = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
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
    showLabelAbove: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    focusRequester: FocusRequester? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape? = null
) {
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.motionScheme
    val textFieldState = rememberTextFieldState(initialText = value)
    val horizontalScrollState = rememberScrollState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFieldFocused by remember { mutableStateOf(false) }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val imeBottomPx = WindowInsets.ime.getBottom(density)

    LaunchedEffect(isFieldFocused, imeBottomPx, supportingText) {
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

    val effectiveShape = shape ?: if (singleLine) MutateShapes.pill else MutateShapes.textFieldMultiline
    val effectiveShowLabelAbove = !label.isNullOrBlank() && (
            showLabelAbove || !placeholder.isNullOrBlank() || placeholderContent != null
            )
    val effectivePlaceholderContent: (@Composable () -> Unit)? = when {
        placeholderContent != null -> placeholderContent
        !effectiveShowLabelAbove && !label.isNullOrBlank() -> {
            { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        else -> null
    }

    val borderWidth by animateDpAsState(
        targetValue = if (isFieldFocused) 2.dp else 1.dp,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "textFieldBorderWidth"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
            isFieldFocused -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "textFieldBorderColor"
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            isFieldFocused -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "textFieldLabelColor"
    )

    val resolvedContainerColor = if (enabled) containerColor else containerColor.copy(alpha = 0.50f)
    val textColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    val placeholderColor = if (enabled) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.60f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }
    val cursorColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor)

    val startPadding = if (leadingIcon != null) 4.dp else if (singleLine) 20.dp else 18.dp
    val endPadding = if (trailingIcon != null) 2.dp else if (singleLine) 20.dp else 18.dp

    Column(
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .onSizeChanged { fieldSize = it }
    ) {
        if (effectiveShowLabelAbove) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
            )
        }

        Surface(
            shape = effectiveShape,
            color = resolvedContainerColor,
            border = BorderStroke(width = borderWidth, color = borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MutateDimens.textFieldMinHeight)
        ) {
            BasicTextField(
                state = textFieldState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { isFieldFocused = it.isFocused },
                enabled = enabled,
                readOnly = readOnly,
                textStyle = textStyle,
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
                keyboardOptions = effectiveKeyboardOptions,
                onKeyboardAction = keyboardActionHandler,
                outputTransformation = passwordOutputTransformation,
                cursorBrush = SolidColor(cursorColor),
                decorator = TextFieldDecorator { innerTextField ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MutateDimens.textFieldMinHeight)
                            .padding(start = startPadding, end = endPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (leadingIcon != null) {
                            CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                leadingIcon()
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = if (singleLine) 12.dp else 14.dp),
                            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                        ) {
                            if (textFieldState.text.isEmpty() && effectivePlaceholderContent != null) {
                                CompositionLocalProvider(
                                    LocalContentColor provides placeholderColor,
                                    LocalTextStyle provides textStyle
                                ) {
                                    effectivePlaceholderContent()
                                }
                            }
                            innerTextField()
                        }

                        if (trailingIcon != null) {
                            Spacer(modifier = Modifier.width(4.dp))
                            CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                trailingIcon()
                            }
                        }
                    }
                }
            )
        }

        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
            )
        }
    }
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
                    contentDescription = stringResource(R.string.action_previous),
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
                    contentDescription = stringResource(R.string.action_next),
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

    val hasVisibleChildren = (!canCollapse || !isCollapsed) && badgeCount > 0
    val headerBottomCorner by animateDpAsState(
        targetValue = if (hasVisibleChildren) 8.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "groupHeaderBottomCorner"
    )
    val headerShape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomStart = headerBottomCorner,
        bottomEnd = headerBottomCorner
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = headerShape,
            color = MaterialTheme.colorScheme.surface,
            border = null,
            modifier = Modifier.fillMaxWidth()
        ) {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = MutateDimens.segmentedCardGap),
                    verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap),
                    content = content
                )
            }
        } else if (badgeCount > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = MutateDimens.segmentedCardGap),
                verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap),
                content = content
            )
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
    centerVertically: Boolean = false,
    actionContent: (@Composable () -> Unit)? = null
) {
    val circleSize = if (compact) 44.dp else 56.dp
    val iconSize = if (compact) 22.dp else 28.dp
    val spacing = if (compact) 8.dp else 12.dp

    Box(
        modifier = modifier
            .then(
                if (centerVertically) {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, start = 24.dp, end = 24.dp)
                }
            ),
        contentAlignment = if (centerVertically) Alignment.Center else Alignment.TopCenter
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