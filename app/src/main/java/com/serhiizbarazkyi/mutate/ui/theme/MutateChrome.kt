package com.serhiizbarazkyi.mutate.ui.theme

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.serhiizbarazkyi.mutate.R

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
                try {
                    connectivityManager.unregisterNetworkCallback(callback)
                } catch (_: Exception) {}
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

    val snackbarState = LocalMutateSnackbarState.current
    val isTopSnackbarVisible = snackbarState != null &&
            !snackbarState.isDataSuppressed(snackbarState.hostState.currentSnackbarData)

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