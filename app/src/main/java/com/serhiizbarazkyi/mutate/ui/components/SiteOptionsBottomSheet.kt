package com.serhiizbarazkyi.mutate.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.WaybackArchiver

@Composable
fun SiteOptionsBottomSheet(
    page: WebPage,
    onOpenDiff: () -> Unit,
    onMarkAsRead: (() -> Unit)? = null,
    onRefresh: () -> Unit,
    onToggleActive: () -> Unit,
    onTogglePin: () -> Unit,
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
        page.triggerType in setOf(TriggerType.PRICE_DROP, TriggerType.PRICE_INCREASE, TriggerType.PRICE_ANY_CHANGE) ||
                page.getActiveTriggerTypes().any { it in setOf(TriggerType.PRICE_DROP, TriggerType.PRICE_INCREASE, TriggerType.PRICE_ANY_CHANGE) }
    }

    val navBarPadding = rememberStableNavBarBottomPadding()

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // 1. Pinned Header: Favicon + Tag Dot + Name + URL
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.serhiizbarazkyi.mutate.ui.theme.MutateBadgedFavicon(
                    url = page.url,
                    name = page.name,
                    colorTag = page.colorTag,
                    isActive = page.isActive,
                    containerSize = 44.dp,
                    iconSize = 26.dp,
                    shape = MutateShapes.small,
                    allowNetworkFetch = page.proxyType == 0 || page.proxyHost.isBlank()
                )

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = page.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. Scrollable Body
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(2.dp))

        // 2. Block 1: Quick / Direct Site Actions
        SiteActionRow(
            icon = Icons.Outlined.Visibility,
            text = stringResource(R.string.site_inspector),
            onClick = onOpenDiff
        )

                if ((page.hasChanges || page.hasUnreadError) && onMarkAsRead != null) {
                    SiteActionRow(
                        icon = Icons.Outlined.CheckCircle,
                        text = stringResource(R.string.action_mark_read),
                        iconTint = MutateStatusColors.active(),
                        onClick = onMarkAsRead
                    )
                }

        SiteActionRow(
            icon = Icons.AutoMirrored.Filled.OpenInNew,
            text = stringResource(R.string.action_open_site),
            onClick = {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, page.url.toUri()).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
                }
            }
        )

                SiteActionRow(
                    icon = Icons.Default.Refresh,
                    text = stringResource(R.string.action_check_now),
                    onClick = onRefresh
                )

                SiteActionRow(
                    icon = Icons.Default.Share,
                    text = stringResource(R.string.action_share),
                    onClick = {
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
                )

                SiteActionRow(
                    icon = Icons.Default.ContentCopy,
                    text = stringResource(R.string.action_copy_link),
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        @Suppress("UsePropertyAccessSyntax")
                        clipboard?.setPrimaryClip(ClipData.newPlainText("URL", page.url))
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            snackbarState?.showMessage(linkCopiedMsg)
                        }
                    }
                )

        SiteActionRow(
            icon = Icons.Default.PushPin,
            text = if (page.isPinned) stringResource(R.string.action_unpin_site) else stringResource(R.string.action_pin_site),
            iconTint = if (page.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            onClick = onTogglePin
        )

        // Inset divider matching text alignment
        HorizontalDivider(
            modifier = Modifier.padding(start = 64.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

        // 3. Block 2: Management & State
        val pauseColor = MutateStatusColors.warning()
        val resumeColor = MutateStatusColors.active()
        SiteActionRow(
            icon = if (page.isActive) Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
            text = if (page.isActive) stringResource(R.string.action_pause_tracking) else stringResource(R.string.action_resume_tracking),
            iconTint = if (page.isActive) pauseColor else resumeColor,
            onClick = onToggleActive
        )

        SiteActionRow(
            icon = Icons.Default.Edit,
            text = stringResource(R.string.action_edit),
            onClick = onEdit
        )

        // Inset Divider matching text alignment
        HorizontalDivider(
            modifier = Modifier.padding(start = 64.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

        // 4. Block 3: History, Analytics & Archive
        SiteActionRow(
            icon = Icons.Outlined.QueryStats,
            text = stringResource(R.string.site_analytics),
            onClick = onShowAnalytics
        )

                SiteActionRow(
                    icon = Icons.Default.History,
                    text = stringResource(R.string.title_change_history),
                    onClick = onShowHistory
                )

        if (isPriceTracking) {
            SiteActionRow(
                icon = Icons.AutoMirrored.Filled.TrendingDown,
                text = stringResource(R.string.site_price_analytics),
                onClick = onShowPriceAnalytics
            )
        }

                SiteActionRow(
                    icon = Icons.Default.AccountBalance,
                    text = stringResource(R.string.history_internet_archive),
                    onClick = {
                        WaybackArchiver.openInBrowser(
                            context = context,
                            url = WaybackArchiver.getWaybackCalendarUrl(page.url),
                            onError = { snackbarState?.showMessage(couldNotOpenBrowserMsg, tone = MutateSnackbarTone.ERROR) }
                        )
                    }
                )

        // Inset Divider matching text alignment
        HorizontalDivider(
            modifier = Modifier.padding(start = 64.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

                // 5. Block 4: Destructive Action
                val errorColor = MaterialTheme.colorScheme.error
                SiteActionRow(
                    icon = Icons.Default.DeleteOutline,
                    text = stringResource(R.string.site_delete),
                    iconTint = errorColor,
                    textColor = errorColor,
                    onClick = onDelete
                )

                Spacer(modifier = Modifier.height(navBarPadding + MutateSheetDefaults.bottomPadding))
            }
        }
    }
}

@Composable
private fun SiteActionRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = MutateShapes.pill,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(MutateShapes.pill)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = textColor
            )
        }
    }
}