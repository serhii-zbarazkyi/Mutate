package com.serhiizbarazkyi.mutate.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.theme.MutateBadgedFavicon
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipPlacement
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SiteDetailTopControls(
    page: WebPage,
    subtitleText: String,
    subtitleColor: Color,
    isRefreshing: Boolean,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    secondarySubtitleText: String? = null,
    secondarySubtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    isSubtitleHighlighted: Boolean = false,
    compactHeader: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val menuLabel = stringResource(R.string.sheet_subtitle_menu)

    val faviconSize = if (compactHeader) 36.dp else 44.dp
    val faviconIconSize = if (compactHeader) 30.dp else 36.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MutateBadgedFavicon(
            url = page.url,
            name = page.name,
            colorTag = page.colorTag,
            isActive = page.isActive,
            containerSize = faviconSize,
            iconSize = faviconIconSize,
            shape = MutateShapes.small,
            allowNetworkFetch = page.proxyType == 0 || page.proxyHost.isBlank()
        )

        Spacer(modifier = Modifier.width(if (compactHeader) 12.dp else 14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = page.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = if (compactHeader) 15.5.sp else 17.sp,
                lineHeight = if (compactHeader) 20.sp else 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isRefreshing) {
                    LoadingIndicator(
                        modifier = Modifier.size(14.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = if (compactHeader) 12.sp else 12.5.sp,
                    lineHeight = if (compactHeader) 16.sp else 17.sp,
                    fontWeight = if (isSubtitleHighlighted || isRefreshing) FontWeight.Medium else FontWeight.Normal,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!secondarySubtitleText.isNullOrBlank()) {
                Text(
                    text = secondarySubtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = secondarySubtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        MutateTooltipWrapper(
            tooltipText = menuLabel,
            placement = MutateTooltipPlacement.BELOW
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenMenu()
                },
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = menuLabel,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}