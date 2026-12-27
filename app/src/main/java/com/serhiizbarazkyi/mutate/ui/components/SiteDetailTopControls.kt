package com.serhiizbarazkyi.mutate.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.PageMonitorWorker
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.TriggerAttribution
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.LocalRelativeTimeTick
import com.serhiizbarazkyi.mutate.ui.theme.MutateBadgedFavicon
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.util.DiffResult
import com.serhiizbarazkyi.mutate.util.WaybackArchiver
import com.serhiizbarazkyi.mutate.util.formatDataSize
import com.serhiizbarazkyi.mutate.util.formatDurationMinutes
import com.serhiizbarazkyi.mutate.util.formatReadableTimestamp
import com.serhiizbarazkyi.mutate.util.formatScheduleDays
import com.serhiizbarazkyi.mutate.util.formatStatusCodeLabel
import com.serhiizbarazkyi.mutate.util.generateDiff
import com.serhiizbarazkyi.mutate.util.openExternalHttpUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SiteDetailTopControls(
    page: WebPage,
    content: WebPageContent?,
    latestSnapshotTimestamp: Long?,
    subtitleText: String,
    subtitleColor: Color,
    isRefreshing: Boolean,
    isPriceTracking: Boolean,
    onRefresh: (WebPage) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    secondarySubtitleText: String? = null,
    secondarySubtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    isSubtitleHighlighted: Boolean = false,
    diffResultOverride: DiffResult? = null,
    firedTriggersOverride: List<TriggerAttribution>? = null,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    shareEnabled: Boolean = true,
    shareLabel: String = stringResource(R.string.action_share),
    onExportCsv: (() -> Unit)? = null,
    exportCsvEnabled: Boolean = true,
    onTogglePin: ((WebPage) -> Unit)? = null,
    onToggleActive: ((WebPage) -> Unit)? = null,
    onOpenInspector: (() -> Unit)? = null,
    onOpenAnalytics: (() -> Unit)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onShowPriceAnalytics: (() -> Unit)? = null,
    onClearHistory: (() -> Unit)? = null,
    clearHistoryEnabled: Boolean = true,
    onEdit: (() -> Unit)? = null,
    onDelete: ((WebPage) -> Unit)? = null,
    compactHeader: Boolean = false,
    maxInfoPanelHeight: Dp = 280.dp
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current

    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenLinkMsg = stringResource(R.string.share_could_not_open_link)
    val couldNotOpenBrowserMsg = stringResource(R.string.share_could_not_open_browser)
    val linkCopiedMsg = stringResource(R.string.toast_link_copied)

    // 0 = collapsed, 1 = info panel, 2 = actions panel
    var expandedPanel by rememberSaveable { mutableIntStateOf(0) }
    var lastVisiblePanel by rememberSaveable { mutableIntStateOf(1) }
    LaunchedEffect(expandedPanel) {
        if (expandedPanel != 0) {
            lastVisiblePanel = expandedPanel
        }
    }

    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    val statusText = if (page.lastChecked == 0L) {
        stringResource(R.string.status_not_checked_yet)
    } else {
        formatStatusCodeLabel(page.lastStatusCode, resources)
    }

    val faviconSize = if (compactHeader) 36.dp else 44.dp
    val faviconIconSize = if (compactHeader) 30.dp else 36.dp
    val controlsHeight = if (compactHeader) 34.dp else MutateDimens.controlHeight

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
        }

        Spacer(modifier = Modifier.height(if (compactHeader) 8.dp else 10.dp))

        val infoLabel = stringResource(R.string.inspector_tab_info)
        val actionsLabel = stringResource(R.string.inspector_tab_actions)
        val refreshLabel = stringResource(R.string.action_refresh)
        val openLabel = stringResource(R.string.action_open_site)

        val infoInteraction = remember { MutableInteractionSource() }
        val actionsInteraction = remember { MutableInteractionSource() }
        val refreshInteraction = remember { MutableInteractionSource() }
        val openInteraction = remember { MutableInteractionSource() }

        val onToggleInfo = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            expandedPanel = if (expandedPanel == 1) 0 else 1
        }
        val onToggleActions = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            expandedPanel = if (expandedPanel == 2) 0 else 2
        }
        val onOpenSite: () -> Unit = {
            openExternalHttpUrl(context, page.url) {
                snackbarState?.showMessage(couldNotOpenLinkMsg, tone = MutateSnackbarTone.ERROR)
            }
        }

        // Compact 4-control bar: connected [ Info | Actions ] + [ Refresh ] [ Open ]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ButtonGroup(
                overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                customItem(
                    buttonGroupContent = {
                        SiteDetailTogglePill(
                            label = infoLabel,
                            icon = Icons.Outlined.Info,
                            selected = expandedPanel == 1,
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                            interactionSource = infoInteraction,
                            onClick = onToggleInfo,
                            height = controlsHeight,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(infoInteraction)
                        )
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(infoLabel) },
                            onClick = {
                                onToggleInfo()
                                menuState.dismiss()
                            }
                        )
                    }
                )

                customItem(
                    buttonGroupContent = {
                        SiteDetailTogglePill(
                            label = actionsLabel,
                            icon = Icons.Outlined.Tune,
                            selected = expandedPanel == 2,
                            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                            interactionSource = actionsInteraction,
                            onClick = onToggleActions,
                            height = controlsHeight,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(actionsInteraction)
                        )
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(actionsLabel) },
                            onClick = {
                                onToggleActions()
                                menuState.dismiss()
                            }
                        )
                    }
                )
            }

            ButtonGroup(
                overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                customItem(
                    buttonGroupContent = {
                        SiteDetailQuickCircleButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = refreshLabel,
                            isLoading = isRefreshing,
                            interactionSource = refreshInteraction,
                            onClick = { onRefresh(page) },
                            buttonSize = controlsHeight,
                            modifier = Modifier.animateWidth(refreshInteraction)
                        )
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(refreshLabel) },
                            enabled = !isRefreshing,
                            onClick = {
                                onRefresh(page)
                                menuState.dismiss()
                            }
                        )
                    }
                )

                customItem(
                    buttonGroupContent = {
                        SiteDetailQuickCircleButton(
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = openLabel,
                            interactionSource = openInteraction,
                            onClick = onOpenSite,
                            buttonSize = controlsHeight,
                            modifier = Modifier.animateWidth(openInteraction)
                        )
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(openLabel) },
                            onClick = {
                                onOpenSite()
                                menuState.dismiss()
                            }
                        )
                    }
                )
            }
        }

        // Expandable Info / Actions Panel with smooth height & Fade Through morphing
        AnimatedVisibility(
            visible = expandedPanel != 0,
            enter = expandVertically(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                expandFrom = Alignment.Top
            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                shrinkTowards = Alignment.Top
            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
        ) {
            val activePanel = if (expandedPanel != 0) expandedPanel else lastVisiblePanel
            val motionScheme = MaterialTheme.motionScheme

            Box(modifier = Modifier.padding(top = 10.dp)) {
                AnimatedContent(
                    targetState = activePanel,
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
                    label = "siteDetailPanelSwitch"
                ) { panel ->
                    when (panel) {
                        1 -> {
                            val totalContentLen = (content?.oldContent?.length ?: 0) + (content?.lastContent?.length ?: 0)
                            val computedDiffBundle by produceState(
                                initialValue = if (diffResultOverride != null && firedTriggersOverride != null) {
                                    diffResultOverride to firedTriggersOverride
                                } else if (totalContentLen <= 12_000) {
                                    val d = diffResultOverride ?: generateDiff(page, content)
                                    val f = firedTriggersOverride ?: if (
                                        content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()
                                    ) {
                                        WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
                                    } else {
                                        emptyList()
                                    }
                                    d to f
                                } else {
                                    DiffResult(emptyList(), emptyList(), isUnchanged = true, isFirstRun = false) to emptyList()
                                },
                                key1 = page,
                                key2 = content,
                                key3 = resources
                            ) {
                                if (diffResultOverride != null && firedTriggersOverride != null) {
                                    value = diffResultOverride to firedTriggersOverride
                                } else if (totalContentLen > 12_000) {
                                    value = withContext(Dispatchers.Default) {
                                        val d = diffResultOverride ?: generateDiff(page, content)
                                        val f = firedTriggersOverride ?: if (
                                            content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()
                                        ) {
                                            WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
                                        } else {
                                            emptyList()
                                        }
                                        d to f
                                    }
                                } else {
                                    val d = diffResultOverride ?: generateDiff(page, content)
                                    val f = firedTriggersOverride ?: if (
                                        content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()
                                    ) {
                                        WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
                                    } else {
                                        emptyList()
                                    }
                                    value = d to f
                                }
                            }
                            SiteDetailInfoCard(
                                page = page,
                                currentText = content?.lastContent.orEmpty(),
                                diffResult = computedDiffBundle.first,
                                firedTriggers = computedDiffBundle.second,
                                latestSnapshotTimestamp = latestSnapshotTimestamp,
                                hasNetworkError = hasNetworkError,
                                statusText = statusText,
                                ruleHealth = ruleHealth,
                                maxPanelHeight = maxInfoPanelHeight
                            )
                        }
                        else -> SiteDetailActionsGridCard(
                            page = page,
                            isPriceTracking = isPriceTracking,
                            onShare = onShare,
                            shareEnabled = shareEnabled,
                            shareLabel = shareLabel,
                            onExportCsv = onExportCsv,
                            exportCsvEnabled = exportCsvEnabled,
                            onCopyLink = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                @Suppress("UsePropertyAccessSyntax")
                                clipboard?.setPrimaryClip(ClipData.newPlainText("URL", page.url))
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    snackbarState?.showMessage(linkCopiedMsg)
                                }
                            },
                            onTogglePin = onTogglePin?.let { cb -> { cb(page) } },
                            onToggleActive = onToggleActive?.let { cb -> { cb(page) } },
                            onOpenArchive = {
                                WaybackArchiver.openInBrowser(
                                    context = context,
                                    url = WaybackArchiver.getWaybackCalendarUrl(page.url),
                                    onError = { snackbarState?.showMessage(couldNotOpenBrowserMsg, tone = MutateSnackbarTone.ERROR) }
                                )
                            },
                            onOpenInspector = onOpenInspector,
                            onOpenAnalytics = onOpenAnalytics,
                            onOpenHistory = onOpenHistory,
                            onShowPriceAnalytics = onShowPriceAnalytics,
                            onClearHistory = onClearHistory,
                            clearHistoryEnabled = clearHistoryEnabled,
                            onEdit = onEdit,
                            onDelete = onDelete?.let { cb -> { cb(page) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteDetailTogglePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    shapes: ToggleButtonShapes,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = MutateDimens.controlHeight
) {
    ToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        shapes = shapes,
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        border = if (!selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        } else null,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        interactionSource = interactionSource,
        modifier = modifier.height(height)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SiteDetailQuickCircleButton(
    icon: ImageVector,
    contentDescription: String,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = MutateDimens.controlHeight,
    isLoading: Boolean = false
) {
    val haptic = LocalHapticFeedback.current

    OutlinedIconButton(
        onClick = {
            if (!isLoading) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        enabled = !isLoading,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.outlinedIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = MaterialTheme.colorScheme.surface,
            disabledContentColor = MaterialTheme.colorScheme.primary
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        interactionSource = interactionSource,
        modifier = modifier.size(buttonSize)
    ) {
        MutateTooltipWrapper(
            tooltipText = contentDescription,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    LoadingIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SiteDetailInfoCard(
    page: WebPage,
    currentText: String,
    diffResult: DiffResult,
    firedTriggers: List<TriggerAttribution>,
    latestSnapshotTimestamp: Long?,
    hasNetworkError: Boolean,
    statusText: String,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    maxPanelHeight: Dp = 280.dp
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentLocale = LocalLocale.current.platformLocale

    val hoursUnit = stringResource(R.string.hours_short)
    val minutesUnit = stringResource(R.string.minutes_short)
    val secondsUnit = stringResource(R.string.seconds_short)

    val safeBaseIntervalMin = page.checkIntervalMin.coerceAtLeast(15L)
    val effectiveIntervalMin = remember(page, latestSnapshotTimestamp) {
        PageMonitorWorker.computeEffectiveIntervalMinutes(page, latestSnapshotTimestamp)
    }
    val multiplier = remember(effectiveIntervalMin, safeBaseIntervalMin) {
        (effectiveIntervalMin / safeBaseIntervalMin).toInt().coerceAtLeast(1)
    }

    val baseIntervalText = remember(safeBaseIntervalMin, hoursUnit, minutesUnit) {
        formatDurationMinutes(safeBaseIntervalMin, hoursUnit, minutesUnit)
    }

    val statusPausedText = stringResource(R.string.status_paused)
    val smartDisabledText = stringResource(R.string.inspector_smart_disabled)
    val formattedEffectiveInterval = formatDurationMinutes(effectiveIntervalMin, hoursUnit, minutesUnit)
    val smartMultipliedText = stringResource(R.string.inspector_smart_multiplied, formattedEffectiveInterval, multiplier)

    val smartIntervalText = remember(
        page.isAdaptivePolling, safeBaseIntervalMin, effectiveIntervalMin, multiplier,
        smartDisabledText, smartMultipliedText, formattedEffectiveInterval
    ) {
        when {
            !page.isAdaptivePolling || safeBaseIntervalMin >= 1440L -> smartDisabledText
            multiplier > 1 -> smartMultipliedText
            else -> formattedEffectiveInterval
        }
    }

    val customScheduleText = remember(
        page.isCustomSchedule, page.scheduleDays, page.scheduleStartHour, page.scheduleEndHour, resources, currentLocale
    ) {
        if (!page.isCustomSchedule) {
            null
        } else {
            val daysStr = formatScheduleDays(page.scheduleDays, resources)
            val startStr = String.format(currentLocale, "%02d:00", page.scheduleStartHour)
            val endStr = String.format(currentLocale, "%02d:00", page.scheduleEndHour)
            "$daysStr, $startStr–$endStr"
        }
    }

    val generalCategoryText = stringResource(R.string.general_category)
    val folderDisplayText = remember(page.category, generalCategoryText) {
        if (page.category.isBlank() || page.category.equals("General", ignoreCase = true)) {
            generalCategoryText
        } else {
            page.category
        }
    }
    val colorTag = remember(page.colorTag) { SiteColorTag.fromId(page.colorTag) }

    val baselineSavedText = stringResource(R.string.inspector_first_baseline)
    val diffChangesFormat = stringResource(R.string.diff_summary_changes_format, diffResult.added.size, diffResult.removed.size)
    val diffSummaryNoChangesText = stringResource(R.string.diff_summary_no_changes)

    val activeRuleWarningText = if (!hasNetworkError && ruleHealth?.isActive == true) {
        when (ruleHealth.status) {
            PageChecker.RuleMissStatus.SELECTOR_NOT_FOUND -> stringResource(R.string.rule_miss_selector_short)
            PageChecker.RuleMissStatus.REGEX_NO_MATCH -> stringResource(R.string.rule_miss_regex_no_match_short)
            PageChecker.RuleMissStatus.REGEX_INVALID -> stringResource(R.string.rule_miss_regex_invalid_short)
        }
    } else {
        null
    }

    val resultText = remember(
        firedTriggers, diffResult, currentText, hasNetworkError, activeRuleWarningText,
        page.lastChecked, statusText, baselineSavedText, diffChangesFormat, diffSummaryNoChangesText
    ) {
        when {
            page.lastChecked == 0L -> statusText
            activeRuleWarningText != null -> activeRuleWarningText
            firedTriggers.isNotEmpty() -> firedTriggers.joinToString("\n") { attr ->
                if (attr.detail.isNotBlank()) "${attr.title}: ${attr.detail}" else attr.title
            }
            diffResult.isFirstRun && currentText.isNotBlank() -> baselineSavedText
            diffResult.added.isNotEmpty() || diffResult.removed.isNotEmpty() -> diffChangesFormat
            hasNetworkError -> statusText
            else -> diffSummaryNoChangesText
        }
    }

    val responseSummaryText = remember(page.lastChecked, page.lastStatusCode, page.lastResponseTimeMs, page.lastContentLengthBytes, statusText, secondsUnit, currentLocale) {
        if (page.lastChecked == 0L) {
            "—"
        } else {
            buildList {
                add(statusText)
                if (page.lastResponseTimeMs > 0L) {
                    val sec = page.lastResponseTimeMs / 1000.0
                    add(String.format(currentLocale, "%.1f %s", sec, secondsUnit))
                }
                if (page.lastContentLengthBytes > 0L && page.lastStatusCode != 304) {
                    add(formatDataSize(page.lastContentLengthBytes))
                }
            }.joinToString(" • ")
        }
    }

    val triggerAny5 = stringResource(R.string.trigger_name_any_change_words_5)
    val triggerAny20 = stringResource(R.string.trigger_name_any_change_words_20)
    val triggerAny = stringResource(R.string.trigger_name_any_change)
    val triggerTitle = stringResource(R.string.trigger_name_title)
    val triggerPriceDrop = stringResource(R.string.trigger_name_price_drop)
    val triggerPriceIncrease = stringResource(R.string.trigger_name_price_increase)
    val triggerPriceAny = stringResource(R.string.trigger_name_price_any_change)
    val triggerStock = stringResource(R.string.trigger_name_stock)
    val triggerNewFile = stringResource(R.string.trigger_name_new_file)
    val triggerItemCount = stringResource(R.string.trigger_name_item_count)
    val triggerPageAvailable = stringResource(R.string.trigger_name_page_available)
    val triggerKeywordAppeared = stringResource(R.string.trigger_name_keyword_appeared)
    val triggerKeywordDisappeared = stringResource(R.string.trigger_name_keyword_disappeared)
    val triggerNumericLess = stringResource(R.string.trigger_name_numeric_less)
    val triggerNumericGreater = stringResource(R.string.trigger_name_numeric_greater)
    val triggerNumericIncreased = stringResource(R.string.trigger_name_numeric_increased)

    val configuredConditionsText = remember(page, triggerAny5, triggerAny20, triggerAny, triggerTitle, triggerPriceDrop, triggerPriceIncrease, triggerPriceAny, triggerStock, triggerNewFile, triggerItemCount, triggerPageAvailable, triggerKeywordAppeared, triggerKeywordDisappeared, triggerNumericLess, triggerNumericGreater, triggerNumericIncreased) {
        val activeTriggers = page.getActiveTriggerTypes().ifEmpty { setOf(page.triggerType) }
        activeTriggers.joinToString("\n") { t ->
            when (t) {
                TriggerType.ANY_CHANGE -> when (page.minChangeWords) {
                    5 -> triggerAny5
                    20 -> triggerAny20
                    else -> triggerAny
                }
                TriggerType.TITLE -> triggerTitle
                TriggerType.PRICE_DROP -> triggerPriceDrop
                TriggerType.PRICE_INCREASE -> triggerPriceIncrease
                TriggerType.PRICE_ANY_CHANGE -> triggerPriceAny
                TriggerType.STOCK_STATUS -> triggerStock
                TriggerType.NEW_FILE -> triggerNewFile
                TriggerType.ITEM_COUNT -> triggerItemCount
                TriggerType.PAGE_AVAILABLE -> triggerPageAvailable
                TriggerType.KEYWORD_APPEARED -> "$triggerKeywordAppeared: ${page.keywords}"
                TriggerType.KEYWORD_DISAPPEARED -> "$triggerKeywordDisappeared: ${page.keywordDisappeared.ifBlank { page.keywords }}"
                TriggerType.NUMERIC_LESS_THAN -> "$triggerNumericLess: ${page.numericThreshold.ifBlank { page.keywords }}"
                TriggerType.NUMERIC_GREATER_THAN -> "$triggerNumericGreater: ${page.numericGreaterThan.ifBlank { page.keywords }}"
                TriggerType.NUMERIC_INCREASED -> triggerNumericIncreased
            }
        }
    }

    val ignoreRulesFormatted = remember(page.ignoreSelector) {
        page.ignoreSelector.lines()
            .map { WebPageContentFetcher.stripTextIgnorePrefix(it) }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    val customHeadersFormatted = remember(page.customHeaders) {
        page.customHeaders.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    val hasProxy = page.proxyType != 0 && page.proxyHost.isNotBlank()
    val proxyTypeSocks5Text = stringResource(R.string.proxy_type_socks5)
    val proxyTypeHttpText = stringResource(R.string.proxy_type_http)

    val proxySummaryText = remember(hasProxy, page.proxyType, page.proxyHost, page.proxyPort, proxyTypeSocks5Text, proxyTypeHttpText) {
        if (!hasProxy) {
            null
        } else {
            val typeStr = if (page.proxyType == 2) proxyTypeSocks5Text else proxyTypeHttpText
            val portStr = if (page.proxyPort > 0) ":${page.proxyPort}" else ""
            "$typeStr • ${page.proxyHost}$portStr"
        }
    }

    val hasAnyFilters = page.cssSelector.isNotBlank() || ignoreRulesFormatted.isNotBlank() || page.regexPattern.isNotBlank()
    val hasAnyConnectionOptions = page.notifyOnErrors || page.useJsRender || page.isDesktopMode ||
            page.autoArchive || customHeadersFormatted.isNotBlank() || proxySummaryText != null

    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidth = (maxWidth - 36.dp).coerceAtLeast(120.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxPanelHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // 1. Event & Response
                SiteDetailInfoRow(
                    label = stringResource(R.string.inspector_event_result),
                    value = resultText,
                    valueColor = when {
                        hasNetworkError -> MaterialTheme.colorScheme.error
                        activeRuleWarningText != null -> MutateStatusColors.warning()
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    availableWidth = availableWidth,
                    maxLines = Int.MAX_VALUE
                )
                val relativeTimeTick = LocalRelativeTimeTick.current
                val lastChangeFormatted = remember(latestSnapshotTimestamp, relativeTimeTick, context) {
                    if (latestSnapshotTimestamp != null && latestSnapshotTimestamp > 0L) {
                        formatReadableTimestamp(latestSnapshotTimestamp, context)
                    } else {
                        null
                    }
                } ?: stringResource(R.string.site_analytics_never)
                val lastCheckFormatted = remember(page.lastChecked, relativeTimeTick, context) {
                    if (page.lastChecked > 0L) {
                        formatReadableTimestamp(page.lastChecked, context)
                    } else {
                        null
                    }
                } ?: stringResource(R.string.status_not_checked_yet)

                SiteDetailInfoRow(
                    label = stringResource(R.string.site_analytics_last_change),
                    value = lastChangeFormatted,
                    availableWidth = availableWidth
                )
                SiteDetailInfoRow(
                    label = stringResource(R.string.site_analytics_last_check),
                    value = lastCheckFormatted,
                    availableWidth = availableWidth
                )
                SiteDetailInfoRow(
                    label = stringResource(R.string.inspector_server_response),
                    value = responseSummaryText,
                    valueColor = if (hasNetworkError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    availableWidth = availableWidth
                )

                // 2. Organization
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )
                SiteDetailInfoRow(
                    label = stringResource(R.string.label_group),
                    value = folderDisplayText,
                    availableWidth = availableWidth
                )
                if (colorTag != SiteColorTag.NONE) {
                    SiteDetailInfoRow(
                        label = stringResource(R.string.label_tag),
                        value = stringResource(colorTag.labelRes),
                        availableWidth = availableWidth,
                        leadingDotColor = colorTag.color
                    )
                }

                // 3. Schedule
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )
                if (!page.isActive) {
                    SiteDetailInfoRow(
                        label = stringResource(R.string.site_analytics_status_label),
                        value = statusPausedText,
                        valueColor = MutateStatusColors.warning(),
                        availableWidth = availableWidth
                    )
                }
                SiteDetailInfoRow(
                    label = stringResource(R.string.label_interval_short),
                    value = baseIntervalText,
                    availableWidth = availableWidth
                )
                SiteDetailInfoRow(
                    label = stringResource(R.string.label_adaptive_short),
                    value = smartIntervalText,
                    availableWidth = availableWidth
                )
                if (customScheduleText != null) {
                    SiteDetailInfoRow(
                        label = stringResource(R.string.label_custom_schedule_short),
                        value = customScheduleText,
                        availableWidth = availableWidth,
                        maxLines = 2
                    )
                }

                // 4. Conditions
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                )
                SiteDetailInfoRow(
                    label = stringResource(R.string.section_condition),
                    value = configuredConditionsText,
                    availableWidth = availableWidth,
                    maxLines = Int.MAX_VALUE
                )

                // 5. Filters
                if (hasAnyFilters) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )
                    if (page.cssSelector.isNotBlank()) {
                        SiteDetailExpandableRuleRow(
                            label = stringResource(R.string.label_filter_track),
                            rawValue = page.cssSelector,
                            availableWidth = availableWidth
                        )
                    }
                    if (ignoreRulesFormatted.isNotBlank()) {
                        SiteDetailExpandableRuleRow(
                            label = stringResource(R.string.label_filter_ignore),
                            rawValue = ignoreRulesFormatted,
                            availableWidth = availableWidth
                        )
                    }
                    if (page.regexPattern.isNotBlank()) {
                        SiteDetailExpandableRuleRow(
                            label = stringResource(R.string.filter_regex_short),
                            rawValue = "/${page.regexPattern}/",
                            availableWidth = availableWidth
                        )
                    }
                }

                // 6. Connection
                if (hasAnyConnectionOptions) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )
                    if (page.notifyOnErrors) {
                        SiteDetailInfoRow(
                            label = stringResource(R.string.label_notify_failures),
                            value = stringResource(R.string.inspector_enabled),
                            availableWidth = availableWidth
                        )
                    }
                    if (page.useJsRender) {
                        val effectiveDelaySec = if (page.jsRenderDelaySeconds > 0) page.jsRenderDelaySeconds else 1
                        SiteDetailInfoRow(
                            label = stringResource(R.string.label_js_render),
                            value = stringResource(R.string.js_delay_sub_val, effectiveDelaySec),
                            availableWidth = availableWidth
                        )
                    }
                    if (page.isDesktopMode) {
                        SiteDetailInfoRow(
                            label = stringResource(R.string.label_desktop_mode_short),
                            value = stringResource(R.string.inspector_enabled),
                            availableWidth = availableWidth
                        )
                    }
                    if (page.autoArchive) {
                        SiteDetailInfoRow(
                            label = stringResource(R.string.label_wayback_machine),
                            value = stringResource(R.string.inspector_enabled),
                            availableWidth = availableWidth
                        )
                    }
                    if (customHeadersFormatted.isNotBlank()) {
                        SiteDetailExpandableRuleRow(
                            label = stringResource(R.string.label_http_headers),
                            rawValue = customHeadersFormatted,
                            availableWidth = availableWidth
                        )
                    }
                    if (proxySummaryText != null) {
                        SiteDetailInfoRow(
                            label = stringResource(R.string.label_proxy_server),
                            value = proxySummaryText,
                            availableWidth = availableWidth,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteDetailInfoRow(
    label: String,
    value: String,
    availableWidth: Dp,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    leadingDotColor: Color? = null,
    maxLines: Int = 1
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseTextStyle = LocalTextStyle.current
    val labelStyle = remember(baseTextStyle) {
        baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Normal)
    }
    val inlineValueStyle = remember(baseTextStyle) {
        baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    }

    val isStacked = remember(
        label, value, leadingDotColor, availableWidth, density, textMeasurer, labelStyle, inlineValueStyle
    ) {
        val availablePx = with(density) { availableWidth.toPx() }
        val gapPx = with(density) { 16.dp.toPx() }
        val dotPx = if (leadingDotColor != null) with(density) { 14.dp.toPx() } else 0f
        val labelWidth = textMeasurer.measure(
            text = label,
            style = labelStyle,
            maxLines = 1
        ).size.width.toFloat()
        val maxValueLineWidth = value.lines().maxOfOrNull { line ->
            textMeasurer.measure(
                text = line,
                style = inlineValueStyle,
                maxLines = 1
            ).size.width.toFloat()
        } ?: 0f
        (labelWidth + gapPx + dotPx + maxValueLineWidth) > availablePx
    }

    if (isStacked) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingDotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(leadingDotColor)
                    )
                }
                Text(
                    text = value,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = valueColor,
                    textAlign = TextAlign.Start,
                    maxLines = if (maxLines == 1) 2 else maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(end = 12.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (leadingDotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(leadingDotColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = value,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    textAlign = TextAlign.End,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SiteDetailExpandableRuleRow(
    label: String,
    rawValue: String,
    availableWidth: Dp,
    isMonospace: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseTextStyle = LocalTextStyle.current
    val labelStyle = remember(baseTextStyle) {
        baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Normal)
    }
    val previewStyle = remember(baseTextStyle) {
        baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    }

    val lines = remember(rawValue) {
        rawValue.lines().map { it.trim() }.filter { it.isNotBlank() }
    }
    val firstLine = lines.firstOrNull().orEmpty()
    val extraCount = (lines.size - 1).coerceAtLeast(0)

    val fitsCompletely = remember(
        label, firstLine, extraCount, availableWidth, density, textMeasurer, labelStyle, previewStyle
    ) {
        if (extraCount > 0) {
            false
        } else {
            val availablePx = with(density) { availableWidth.toPx() }
            val gapPx = with(density) { 16.dp.toPx() }
            val labelWidth = textMeasurer.measure(
                text = label,
                style = labelStyle,
                maxLines = 1
            ).size.width.toFloat()
            val valueWidth = textMeasurer.measure(
                text = firstLine,
                style = previewStyle,
                maxLines = 1
            ).size.width.toFloat()
            (labelWidth + gapPx + valueWidth) <= availablePx
        }
    }

    if (fitsCompletely) {
        SiteDetailInfoRow(
            label = label,
            value = firstLine,
            availableWidth = availableWidth
        )
    } else {
        var isExpanded by rememberSaveable(label, rawValue) { mutableStateOf(false) }
        val chevronRotation by animateFloatAsState(
            targetValue = if (isExpanded) 180f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "infoRuleChevronRotation"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MutateShapes.extraSmall)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = MaterialTheme.colorScheme.primary)
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isExpanded = !isExpanded
                    }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = availableWidth * 0.48f)
                        .padding(end = 12.dp)
                )

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = firstLine,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (extraCount > 0) {
                        Text(
                            text = " (+$extraCount)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = rawValue,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteDetailActionsGridCard(
    page: WebPage,
    isPriceTracking: Boolean,
    onShare: () -> Unit,
    shareEnabled: Boolean,
    shareLabel: String,
    onExportCsv: (() -> Unit)?,
    exportCsvEnabled: Boolean,
    onCopyLink: () -> Unit,
    onTogglePin: (() -> Unit)?,
    onToggleActive: (() -> Unit)?,
    onOpenArchive: () -> Unit,
    onOpenInspector: (() -> Unit)?,
    onOpenAnalytics: (() -> Unit)?,
    onOpenHistory: (() -> Unit)?,
    onShowPriceAnalytics: (() -> Unit)?,
    onClearHistory: (() -> Unit)?,
    clearHistoryEnabled: Boolean,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = MutateShapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Share, [Export CSV], Copy link, Pin, Pause/Resume, Archive
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SiteDetailActionIcon(
                    icon = Icons.Default.Share,
                    contentDescription = shareLabel,
                    enabled = shareEnabled,
                    onClick = onShare
                )

                if (onExportCsv != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Default.FileDownload,
                        contentDescription = stringResource(R.string.action_export_csv),
                        enabled = exportCsvEnabled,
                        onClick = onExportCsv
                    )
                }

                SiteDetailActionIcon(
                    icon = Icons.Default.ContentCopy,
                    contentDescription = stringResource(R.string.action_copy_link),
                    onClick = onCopyLink
                )

                if (onTogglePin != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Default.PushPin,
                        contentDescription = stringResource(if (page.isPinned) R.string.action_unpin_site else R.string.action_pin_site),
                        isHighlighted = page.isPinned,
                        onClick = onTogglePin
                    )
                }

                if (onToggleActive != null) {
                    SiteDetailActionIcon(
                        icon = if (page.isActive) Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
                        contentDescription = stringResource(if (page.isActive) R.string.action_pause_tracking else R.string.action_resume_tracking),
                        tint = if (page.isActive) MutateStatusColors.warning() else MutateStatusColors.active(),
                        onClick = onToggleActive
                    )
                }

                SiteDetailActionIcon(
                    icon = Icons.Default.AccountBalance,
                    contentDescription = stringResource(R.string.history_internet_archive),
                    onClick = onOpenArchive
                )
            }

            // Row 2: [Inspector], Statistics, [History], [Price], [Clear history], Edit, Delete site
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenInspector != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Outlined.Visibility,
                        contentDescription = stringResource(R.string.site_inspector),
                        onClick = onOpenInspector
                    )
                }

                if (onOpenAnalytics != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Outlined.QueryStats,
                        contentDescription = stringResource(R.string.site_analytics),
                        onClick = onOpenAnalytics
                    )
                }

                if (onOpenHistory != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Default.History,
                        contentDescription = stringResource(R.string.title_change_history),
                        onClick = onOpenHistory
                    )
                }

                if (isPriceTracking && onShowPriceAnalytics != null) {
                    SiteDetailActionIcon(
                        icon = Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = stringResource(R.string.site_price_analytics),
                        onClick = onShowPriceAnalytics
                    )
                }

                if (onClearHistory != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Outlined.DeleteSweep,
                        contentDescription = stringResource(R.string.site_clear_history),
                        tint = MutateStatusColors.warning(),
                        enabled = clearHistoryEnabled,
                        onClick = onClearHistory
                    )
                }

                if (onEdit != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        onClick = onEdit
                    )
                }

                if (onDelete != null) {
                    SiteDetailActionIcon(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.site_delete),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun SiteDetailActionIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    isHighlighted: Boolean = false
) {
    val haptic = LocalHapticFeedback.current

    MutateTooltipWrapper(tooltipText = contentDescription) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            enabled = enabled,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (enabled && isHighlighted) tint.copy(alpha = 0.14f) else Color.Transparent,
                contentColor = tint,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            ),
            modifier = Modifier.size(42.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}