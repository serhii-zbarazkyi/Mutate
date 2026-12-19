package com.serhiizbarazkyi.mutate.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.theme.LocalRelativeTimeTick
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.util.PageStatusTone
import com.serhiizbarazkyi.mutate.util.buildPageStatusDisplay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WebPageItem(
    page: WebPage,
    isCurrentlyRefreshing: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    isActiveDetail: Boolean = false,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMenuClick: () -> Unit
) {
    val resources = LocalResources.current

    val hasNetworkError = remember(page.lastStatusCode, page.lastChecked) {
        page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    }
    val hasUnreadNetworkError = remember(page.hasUnreadError, hasNetworkError) {
        page.hasUnreadError && hasNetworkError
    }
    val activeRuleWarning = remember(ruleHealth, hasNetworkError) {
        if (!hasNetworkError && ruleHealth?.isActive == true) ruleHealth else null
    }
    val ruleWarningText = when (activeRuleWarning?.status) {
        PageChecker.RuleMissStatus.SELECTOR_NOT_FOUND -> stringResource(R.string.rule_miss_selector_short)
        PageChecker.RuleMissStatus.REGEX_NO_MATCH -> stringResource(R.string.rule_miss_regex_no_match_short)
        PageChecker.RuleMissStatus.REGEX_INVALID -> stringResource(R.string.rule_miss_regex_invalid_short)
        null -> null
    }
    val warningColor = MutateStatusColors.warning()

    val relativeTimeTick = LocalRelativeTimeTick.current
    val statusDisplay = remember(
        page.lastChecked,
        page.lastStatusCode,
        page.hasChanges,
        page.hasUnreadError,
        page.isActive,
        page.lastChangedAt,
        page.errorSince,
        relativeTimeTick,
        resources
    ) {
        buildPageStatusDisplay(page, resources)
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val targetBgColor = when {
        isSelectionMode && isSelected -> MaterialTheme.colorScheme.primary.copy(
            alpha = if (isDark) 0.18f else 0.08f
        )
        !isSelectionMode && isActiveDetail -> MaterialTheme.colorScheme.primary.copy(
            alpha = if (isDark) 0.14f else 0.07f
        )
        else -> MaterialTheme.colorScheme.surface
    }

    val motionScheme = MaterialTheme.motionScheme
    val itemBgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "itemSelectionBgColor"
    )

    val titleColor by animateColorAsState(
        targetValue = if (page.isActive) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "itemTitleColor"
    )

    val rowShape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp) // Padding from card edges
            .clip(rowShape) // Rounded clickable container
            .background(itemBgColor)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = MaterialTheme.colorScheme.primary), // Branded primary ripple
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.serhiizbarazkyi.mutate.ui.theme.MutateBadgedFavicon(
            url = page.url,
            name = page.name,
            colorTag = page.colorTag,
            isActive = page.isActive,
            containerSize = 36.dp,
            iconSize = 20.dp,
            allowNetworkFetch = page.proxyType == 0 || page.proxyHost.isBlank()
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Center content: Page Title + Event Status + Optional Check Time
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = page.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = when {
                        page.hasChanges -> FontWeight.Bold
                        page.isActive -> FontWeight.SemiBold
                        else -> FontWeight.Medium
                    },
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (page.isPinned) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = stringResource(R.string.pinned),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (page.isActive) 0.75f else 0.55f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val displayedPrimaryText = if (ruleWarningText != null) {
                if (page.lastChecked > 0L && statusDisplay.primaryTone == PageStatusTone.NORMAL) {
                    stringResource(R.string.rule_miss_with_checked, ruleWarningText, statusDisplay.primaryText)
                } else {
                    ruleWarningText
                }
            } else {
                statusDisplay.primaryText
            }
            val displayedPrimaryColor = when {
                activeRuleWarning != null -> if (activeRuleWarning.hasUnreadWarning) {
                    warningColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f)
                }
                statusDisplay.primaryTone == PageStatusTone.ERROR -> MaterialTheme.colorScheme.error
                statusDisplay.primaryTone == PageStatusTone.CHANGED -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f)
            }
            val displayedPrimaryWeight = if (
                activeRuleWarning?.hasUnreadWarning == true ||
                (activeRuleWarning == null && statusDisplay.primaryTone != PageStatusTone.NORMAL)
            ) {
                FontWeight.SemiBold
            } else {
                FontWeight.Normal
            }

            Text(
                text = displayedPrimaryText,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.5.sp,
                color = displayedPrimaryColor,
                fontWeight = displayedPrimaryWeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!statusDisplay.secondaryText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = statusDisplay.secondaryText,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Trailing elements: refresh spinner / unread badges / error badges / menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isCurrentlyRefreshing) {
                LoadingIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // 1. Red network failure badge or amber rule warning badge
                    if (hasUnreadNetworkError) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                    } else if (activeRuleWarning?.hasUnreadWarning == true) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(warningColor)
                        )
                    }
                    // 2. Primary unread update anchor badge
                    if (page.hasChanges) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                                shape = CircleShape
                            )
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isSelected,
                        enter = scaleIn(
                            initialScale = 0.6f,
                            animationSpec = motionScheme.fastSpatialSpec()
                        ) + fadeIn(motionScheme.fastEffectsSpec()),
                        exit = scaleOut(
                            targetScale = 0.6f,
                            animationSpec = motionScheme.fastEffectsSpec()
                        ) + fadeOut(motionScheme.fastEffectsSpec())
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            } else {
                IconButton(
                    onClick = onMenuClick,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}