package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.ui.theme.MutateDualActionPill
import com.serhiizbarazkyi.mutate.ui.theme.MutateEmptyStatePlaceholder
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun BatchSelectionFloatingToolbar(
    allPages: List<WebPage>,
    processedPages: List<WebPage>,
    selectedPageIds: Set<Long>,
    onClearSelection: () -> Unit,
    onSelectAll: (Set<Long>) -> Unit,
    onRefreshSelected: (List<WebPage>) -> Unit,
    onToggleActive: (Set<Long>, Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val selectedPages = remember(allPages, selectedPageIds) {
        allPages.filter { it.id in selectedPageIds }
    }
    val allActive = selectedPages.isNotEmpty() && selectedPages.all { it.isActive }
    val allSelected = processedPages.isNotEmpty() && selectedPageIds.size == processedPages.size

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val islandColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = islandColor
            ),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier
                .shadow(elevation = 10.dp, shape = CircleShape)
                .clip(CircleShape)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.20f),
                    shape = CircleShape
                )
        ) {
            BatchIslandButton(
                icon = Icons.Default.Check,
                contentDescription = stringResource(
                    if (allSelected) R.string.action_deselect_all else R.string.action_select_all
                ),
                tint = MaterialTheme.colorScheme.primary,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (allSelected) {
                        onClearSelection()
                    } else {
                        onSelectAll(processedPages.map { it.id }.toSet())
                    }
                }
            )

            BatchIslandButton(
                icon = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.action_refresh),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRefreshSelected(selectedPages)
                    onClearSelection()
                }
            )

            BatchIslandButton(
                icon = if (allActive) Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
                contentDescription = if (allActive) stringResource(R.string.action_pause) else stringResource(R.string.action_resume),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleActive(selectedPageIds, !allActive)
                    onClearSelection()
                }
            )

            BatchIslandButton(
                icon = Icons.Default.Edit,
                contentDescription = stringResource(R.string.parameters),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onEdit()
                }
            )

            BatchIslandButton(
                icon = Icons.Default.DeleteOutline,
                contentDescription = stringResource(R.string.action_delete),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun BatchIslandButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    MutateTooltipWrapper(tooltipText = contentDescription) {
        IconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = tint
            ),
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun EmbeddedSiteDetailPane(
    detailPage: WebPage?,
    allPages: List<WebPage>,
    activeTab: SiteDetailTab,
    refreshingPages: Map<Long, Boolean>,
    navBarBottomPadding: Dp,
    getContentFlow: (Long) -> Flow<WebPageContent?>,
    getSnapshotsFlow: (Long) -> Flow<List<PageSnapshot>>,
    onSelectTab: (SiteDetailTab) -> Unit,
    onMarkAsRead: (WebPage) -> Unit,
    onRefresh: (WebPage) -> Unit,
    onToggleActive: (WebPage) -> Unit,
    onTogglePin: (WebPage) -> Unit,
    onClearHistoryRequested: (WebPage) -> Unit,
    onEdit: (WebPage) -> Unit,
    onDelete: (WebPage) -> Unit,
    onIgnoreFragment: (WebPage, String) -> Unit,
    modifier: Modifier = Modifier,
    userPreferences: UserPreferences = UserPreferences(),
    optionsOriginTab: SiteDetailTab? = null,
    onOpenMenuFrom: (SiteDetailTab) -> Unit = {},
    ruleHealthByPageId: Map<Long, PageChecker.RuleMissInfo> = emptyMap()
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .padding(top = 8.dp)
    ) {
        val paneMotionScheme = MaterialTheme.motionScheme
        AnimatedContent(
            targetState = detailPage?.id,
            transitionSpec = {
                fadeIn(animationSpec = paneMotionScheme.defaultEffectsSpec())
                    .togetherWith(fadeOut(animationSpec = paneMotionScheme.fastEffectsSpec()))
            },
            label = "embeddedDetailPaneTransition"
        ) { activeId ->
            val targetPage = remember(activeId, allPages) {
                allPages.find { it.id == activeId }
            }
            if (activeId != null && targetPage != null) {
                key(activeId) {
                    val paneContentFlow = remember(activeId) { getContentFlow(activeId) }
                    val paneContent by paneContentFlow.collectAsState(initial = null)
                    val paneSnapshotsFlow = remember(activeId) { getSnapshotsFlow(activeId) }
                    val paneSnapshots by paneSnapshotsFlow.collectAsState(initial = emptyList())
                    val latestPaneSnapshotTimestamp = paneSnapshots.firstOrNull()?.timestamp

                    SiteDetailContent(
                        page = targetPage,
                        content = paneContent,
                        snapshotsFlow = paneSnapshotsFlow,
                        latestSnapshotTimestamp = latestPaneSnapshotTimestamp,
                        activeTab = activeTab,
                        userPreferences = userPreferences,
                        optionsOriginTab = optionsOriginTab,
                        isRefreshing = refreshingPages[activeId] ?: false,
                        ruleHealth = ruleHealthByPageId[activeId],
                        onSelectTab = onSelectTab,
                        onOpenMenuFrom = onOpenMenuFrom,
                        onDismissSheet = { onSelectTab(optionsOriginTab ?: SiteDetailTab.DIFF) },
                        onMarkAsRead = onMarkAsRead,
                        onRefresh = onRefresh,
                        onToggleActive = onToggleActive,
                        onTogglePin = onTogglePin,
                        onClearHistoryRequested = onClearHistoryRequested,
                        onEdit = { onEdit(targetPage) },
                        onDelete = onDelete,
                        onIgnoreFragment = onIgnoreFragment,
                        bottomPadding = navBarBottomPadding,
                        surfaceBackgroundColor = MaterialTheme.colorScheme.background,
                        isEmbedded = true
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    MutateEmptyStatePlaceholder(
                        icon = Icons.Outlined.Language,
                        title = stringResource(R.string.detail_pane_empty_title),
                        subtitle = stringResource(R.string.detail_pane_empty_desc),
                        topPadding = (maxHeight * 0.28f).coerceAtLeast(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EncryptedBackupPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (password: String) -> Unit
) {
    var inputPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(150.milliseconds)
        try { focusRequester.requestFocus() } catch (_: Exception) {}
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MutateShapes.large,
            color = MaterialTheme.colorScheme.surface,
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
                Text(
                    text = stringResource(R.string.backup_import_password_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.backup_import_password_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MutateTextField(
                    value = inputPassword,
                    onValueChange = { inputPassword = it },
                    label = stringResource(R.string.backup_password_placeholder),
                    isPasswordMasked = !passwordVisible,
                    trailingIcon = {
                        if (inputPassword.isNotEmpty()) {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(
                                        if (passwordVisible) R.string.action_hide_password else R.string.action_show_password
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    MutateDualActionPill(
                        dismissText = stringResource(R.string.action_cancel),
                        onDismiss = onDismiss,
                        confirmText = stringResource(R.string.backup_action_decrypt_import),
                        onConfirm = { onConfirm(inputPassword.trim()) }
                    )
                }
            }
        }
    }
}