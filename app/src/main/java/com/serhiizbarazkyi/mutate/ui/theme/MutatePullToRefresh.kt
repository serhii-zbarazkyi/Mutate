@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import kotlin.math.sin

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
                    val sinVal = sin(wavePhase + phaseDelays[i])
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
    pullState: PullToRefreshState,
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