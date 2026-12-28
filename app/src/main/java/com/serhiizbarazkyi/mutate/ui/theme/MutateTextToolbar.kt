package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.serhiizbarazkyi.mutate.R
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

data class MutateTextToolbarData(
    val rect: Rect,
    val onCopy: (() -> Unit)?,
    val onSelectAll: (() -> Unit)?
)

class MutateTextToolbar(
    private val onShow: (MutateTextToolbarData) -> Unit,
    private val onHide: () -> Unit
) : TextToolbar {
    override var status: TextToolbarStatus = TextToolbarStatus.Hidden
        private set

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        status = TextToolbarStatus.Shown
        onShow(MutateTextToolbarData(rect, onCopyRequested, onSelectAllRequested))
    }

    override fun hide() {
        status = TextToolbarStatus.Hidden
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
    var hasActiveSelection by remember { mutableStateOf(false) }
    var containerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val customTextToolbar = remember {
        MutateTextToolbar(
            onShow = {
                hasActiveSelection = true
                legacyToolbarData = it
            },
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
                    hasActiveSelection = true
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

    fun hideToolbarOnly() {
        activeContextMenu?.session?.close()
        customTextToolbar.hide()
    }

    fun clearSelection() {
        hasActiveSelection = false
        focusManager.clearFocus(force = true)
        hideToolbarOnly()
    }

    val currentActiveContextMenu by rememberUpdatedState(activeContextMenu)
    val currentLegacyToolbarData by rememberUpdatedState(legacyToolbarData)

    val scrollDismissConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if ((abs(consumed.y) > 0.5f || abs(consumed.x) > 0.5f) &&
                    (currentActiveContextMenu != null || currentLegacyToolbarData != null)
                ) {
                    hideToolbarOnly()
                }
                return Offset.Zero
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        clearSelection()
    }

    CompositionLocalProvider(
        LocalTextContextMenuToolbarProvider provides contextMenuProvider,
        LocalTextToolbar provides customTextToolbar
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { containerCoordinates = it }
                .nestedScroll(scrollDismissConnection)
                .pointerInput(hasActiveSelection) {
                    if (!hasActiveSelection) return@pointerInput
                    val touchSlop = viewConfiguration.touchSlop
                    val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        val downTime = down.uptimeMillis
                        val downPos = down.position

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } > 1) {
                                break
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if ((change.position - downPos).getDistance() > touchSlop) {
                                break
                            }
                            if (change.changedToUpIgnoreConsumed()) {
                                val elapsed = change.uptimeMillis - downTime
                                if (elapsed < longPressTimeoutMs) {
                                    clearSelection()
                                }
                                break
                            }
                            if (!change.pressed) {
                                break
                            }
                        }
                    }
                }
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
                                hasActiveSelection = false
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
                        onDismissRequest = { clearSelection() }
                    )
                }
            } else {
                legacyToolbarData?.let { data ->
                    MutateSelectionToolbarPopup(
                        selectionBounds = data.rect,
                        onCopy = data.onCopy?.let { cb ->
                            {
                                clearSelection()
                                cb.invoke()
                            }
                        },
                        onSelectAll = data.onSelectAll,
                        onDismissRequest = { clearSelection() }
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