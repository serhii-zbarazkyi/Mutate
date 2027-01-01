package com.serhiizbarazkyi.mutate.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.screens.SiteDetailTab
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateBadgedFavicon
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipPlacement
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.mutateSegmentedCardShape
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.WaybackArchiver
import com.serhiizbarazkyi.mutate.util.openExternalHttpUrl

private data class SiteQuickAction(
    val icon: ImageVector,
    val label: String,
    val tooltip: String = label,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

private data class SiteOptionEntry(
    val icon: ImageVector,
    val text: String,
    val iconTint: Color,
    val textColor: Color,
    val isCurrent: Boolean = false,
    val enabled: Boolean = true,
    val trailingIcon: ImageVector? = null,
    val onClick: () -> Unit
)

private fun mutateSegmentedHorizontalShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 28.dp,
    innerRadius: Dp = 8.dp
): Shape {
    if (count <= 1) return RoundedCornerShape(outerRadius)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = outerRadius,
            bottomStart = outerRadius,
            topEnd = innerRadius,
            bottomEnd = innerRadius
        )
        count - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            bottomStart = innerRadius,
            topEnd = outerRadius,
            bottomEnd = outerRadius
        )
        else -> RoundedCornerShape(innerRadius)
    }
}

@Composable
fun SiteOptionsBottomSheet(
    page: WebPage,
    highlightedTab: SiteDetailTab? = null,
    shareLabel: String = stringResource(R.string.action_share),
    shareEnabled: Boolean = true,
    onShare: (() -> Unit)? = null,
    onExportCsv: (() -> Unit)? = null,
    exportCsvEnabled: Boolean = true,
    onClearHistory: (() -> Unit)? = null,
    clearHistoryEnabled: Boolean = true,
    onOpenDiff: () -> Unit,
    onMarkAsRead: (() -> Unit)? = null,
    onRefresh: () -> Unit,
    onToggleActive: () -> Unit,
    onTogglePin: () -> Unit,
    onShowParameters: () -> Unit,
    onShowAnalytics: () -> Unit,
    onShowHistory: () -> Unit,
    onShowPriceAnalytics: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    val couldNotOpenShareMsg = stringResource(R.string.share_could_not_open)
    val couldNotOpenBrowserMsg = stringResource(R.string.share_could_not_open_browser)
    val linkCopiedMsg = stringResource(R.string.toast_link_copied)

    val isPriceTracking = remember(page.triggerType, page.triggerTypes) {
        page.isPriceTracking()
    }

    val navBarPadding = rememberStableNavBarBottomPadding()
    val scrollState = rememberScrollState()
    val showBottomFade by remember(scrollState) {
        derivedStateOf { scrollState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 48.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "siteOptionsBottomFade"
    )
    val sheetBgColor = MutateSheetDefaults.containerColor()

    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val activeColor = MutateStatusColors.active()
    val warningColor = MutateStatusColors.warning()
    val errorColor = MaterialTheme.colorScheme.error

    val quickActions = listOf(
        SiteQuickAction(
            icon = Icons.Default.Refresh,
            label = stringResource(R.string.action_check_now),
            onClick = onRefresh
        ),
        SiteQuickAction(
            icon = Icons.AutoMirrored.Filled.OpenInNew,
            label = stringResource(R.string.action_open_site),
            onClick = {
                openExternalHttpUrl(context, page.url) {
                    snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                }
            }
        ),
        SiteQuickAction(
            icon = Icons.Default.Share,
            label = stringResource(R.string.action_share),
            tooltip = shareLabel,
            enabled = shareEnabled,
            onClick = {
                if (onShare != null) {
                    onShare()
                } else {
                    try {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, page.url)
                            putExtra(Intent.EXTRA_SUBJECT, page.name)
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, page.name).apply {
                            if (context !is Activity) {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        }
                        context.startActivity(shareIntent)
                    } catch (_: Exception) {
                        snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR)
                    }
                }
            }
        ),
        SiteQuickAction(
            icon = Icons.Default.ContentCopy,
            label = stringResource(R.string.action_copy),
            tooltip = stringResource(R.string.action_copy_link),
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                @Suppress("UsePropertyAccessSyntax")
                clipboard?.setPrimaryClip(ClipData.newPlainText("URL", page.url))
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    snackbarState?.showMessage(linkCopiedMsg)
                }
            }
        )
    )

    val viewEntries = buildList {
        add(
            SiteOptionEntry(
                icon = Icons.Outlined.Visibility,
                text = stringResource(R.string.site_inspector),
                iconTint = primaryColor,
                textColor = onSurfaceColor,
                isCurrent = highlightedTab == SiteDetailTab.DIFF,
                onClick = onOpenDiff
            )
        )
        add(
            SiteOptionEntry(
                icon = Icons.Default.History,
                text = stringResource(R.string.title_change_history),
                iconTint = primaryColor,
                textColor = onSurfaceColor,
                isCurrent = highlightedTab == SiteDetailTab.HISTORY,
                onClick = onShowHistory
            )
        )
        if (isPriceTracking) {
            add(
                SiteOptionEntry(
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    text = stringResource(R.string.site_price_analytics),
                    iconTint = primaryColor,
                    textColor = onSurfaceColor,
                    isCurrent = highlightedTab == SiteDetailTab.PRICE,
                    onClick = onShowPriceAnalytics
                )
            )
        }
        add(
            SiteOptionEntry(
                icon = Icons.Outlined.QueryStats,
                text = stringResource(R.string.site_analytics),
                iconTint = primaryColor,
                textColor = onSurfaceColor,
                isCurrent = highlightedTab == SiteDetailTab.ANALYTICS,
                onClick = onShowAnalytics
            )
        )
        add(
            SiteOptionEntry(
                icon = Icons.Outlined.Tune,
                text = stringResource(R.string.parameters),
                iconTint = primaryColor,
                textColor = onSurfaceColor,
                isCurrent = highlightedTab == SiteDetailTab.PARAMETERS,
                onClick = onShowParameters
            )
        )
    }

    val manageEntries = buildList {
        if ((page.hasChanges || page.hasUnreadError) && onMarkAsRead != null) {
            add(
                SiteOptionEntry(
                    icon = Icons.Outlined.CheckCircle,
                    text = stringResource(R.string.action_mark_read),
                    iconTint = activeColor,
                    textColor = onSurfaceColor,
                    onClick = onMarkAsRead
                )
            )
        }
        add(
            SiteOptionEntry(
                icon = Icons.Default.PushPin,
                text = stringResource(
                    if (page.isPinned) R.string.action_unpin_site else R.string.action_pin_site
                ),
                iconTint = if (page.isPinned) primaryColor else primaryColor.copy(alpha = 0.85f),
                textColor = onSurfaceColor,
                onClick = onTogglePin
            )
        )
        add(
            SiteOptionEntry(
                icon = if (page.isActive) Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
                text = stringResource(
                    if (page.isActive) R.string.action_pause_tracking else R.string.action_resume_tracking
                ),
                iconTint = if (page.isActive) warningColor else activeColor,
                textColor = onSurfaceColor,
                onClick = onToggleActive
            )
        )
        add(
            SiteOptionEntry(
                icon = Icons.Default.Edit,
                text = stringResource(R.string.action_edit),
                iconTint = primaryColor,
                textColor = onSurfaceColor,
                onClick = onEdit
            )
        )
    }

    val dataEntries = buildList {
        if (onExportCsv != null) {
            add(
                SiteOptionEntry(
                    icon = Icons.Default.FileDownload,
                    text = stringResource(R.string.action_export_csv),
                    iconTint = primaryColor,
                    textColor = onSurfaceColor,
                    enabled = exportCsvEnabled,
                    onClick = onExportCsv
                )
            )
        }
        add(
            SiteOptionEntry(
                icon = Icons.Default.AccountBalance,
                text = stringResource(R.string.history_internet_archive),
                iconTint = primaryColor,
                textColor = onSurfaceColor,
                trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = {
                    WaybackArchiver.openInBrowser(
                        context = context,
                        url = WaybackArchiver.getWaybackCalendarUrl(page.url),
                        onError = {
                            snackbarState?.showMessage(couldNotOpenBrowserMsg, tone = MutateSnackbarTone.ERROR)
                        }
                    )
                }
            )
        )
        if (onClearHistory != null) {
            add(
                SiteOptionEntry(
                    icon = Icons.Outlined.DeleteSweep,
                    text = stringResource(R.string.site_clear_history),
                    iconTint = warningColor,
                    textColor = onSurfaceColor,
                    enabled = clearHistoryEnabled,
                    onClick = onClearHistory
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = navBarPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MutateBadgedFavicon(
                url = page.url,
                name = page.name,
                colorTag = page.colorTag,
                isActive = page.isActive,
                containerSize = 44.dp,
                iconSize = 36.dp,
                shape = MutateShapes.small,
                allowNetworkFetch = page.proxyType == 0 || page.proxyHost.isBlank()
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = page.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    color = onSurfaceColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.sheet_subtitle_menu),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .bottomFadingEdge(
                    bottomFadeLength = bottomFadeLength,
                    backgroundColor = sheetBgColor
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = MutateDimens.screenHorizontal)
                    .padding(bottom = MutateSheetDefaults.bottomPadding),
                verticalArrangement = Arrangement.spacedBy(MutateDimens.sectionSpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap)
                ) {
                    quickActions.forEachIndexed { index, action ->
                        Box(modifier = Modifier.weight(1f)) {
                            SiteQuickActionTile(
                                action = action,
                                shape = mutateSegmentedHorizontalShape(index, quickActions.size),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                SiteOptionCardGroup(entries = viewEntries)
                SiteOptionCardGroup(entries = manageEntries)
                SiteOptionCardGroup(entries = dataEntries)

                SiteOptionCardRow(
                    entry = SiteOptionEntry(
                        icon = Icons.Default.DeleteOutline,
                        text = stringResource(R.string.site_delete),
                        iconTint = errorColor,
                        textColor = errorColor,
                        onClick = onDelete
                    ),
                    shape = MutateShapes.large,
                    containerColor = errorColor.copy(alpha = 0.12f),
                    rippleColor = errorColor,
                    forceBold = true
                )
            }
        }
    }
}

@Composable
private fun SiteQuickActionTile(
    action: SiteQuickAction,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val resolvedIconTint = if (action.enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }
    val resolvedTextColor = if (action.enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    }

    MutateTooltipWrapper(
        tooltipText = action.tooltip,
        placement = MutateTooltipPlacement.ABOVE,
        modifier = modifier
    ) {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = null,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clip(shape)
                .clickable(
                    enabled = action.enabled,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = MaterialTheme.colorScheme.primary),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        action.onClick()
                    }
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = resolvedTextColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SiteOptionCardGroup(entries: List<SiteOptionEntry>) {
    if (entries.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MutateDimens.segmentedCardGap)
    ) {
        entries.forEachIndexed { index, entry ->
            SiteOptionCardRow(
                entry = entry,
                shape = mutateSegmentedCardShape(index, entries.size)
            )
        }
    }
}

@Composable
private fun SiteOptionCardRow(
    entry: SiteOptionEntry,
    shape: Shape,
    containerColor: Color = if (entry.isCurrent && entry.enabled) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    },
    rippleColor: Color = MaterialTheme.colorScheme.primary,
    forceBold: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val resolvedIconTint = when {
        !entry.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        entry.isCurrent -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> entry.iconTint
    }
    val resolvedTextColor = when {
        !entry.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        entry.isCurrent -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> entry.textColor
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                enabled = entry.enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = rippleColor),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    entry.onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = MutateDimens.cardPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = if ((entry.isCurrent && entry.enabled) || forceBold) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                },
                color = resolvedTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (entry.trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = entry.trailingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = if (entry.enabled) 0.55f else 0.30f
                    ),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}