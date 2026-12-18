package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.ui.components.SiteOptionsBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import kotlinx.coroutines.flow.Flow

enum class SiteDetailTab {
    OPTIONS,
    DIFF,
    HISTORY,
    PRICE,
    ANALYTICS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteDetailBottomSheet(
    page: WebPage,
    content: WebPageContent?,
    snapshotsFlow: Flow<List<PageSnapshot>>,
    latestSnapshotTimestamp: Long?,
    activeTab: SiteDetailTab,
    isRefreshing: Boolean,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onSelectTab: (SiteDetailTab) -> Unit,
    onDismiss: () -> Unit,
    onMarkAsRead: (WebPage) -> Unit,
    onRefresh: (WebPage) -> Unit,
    onToggleActive: (WebPage) -> Unit,
    onTogglePin: (WebPage) -> Unit,
    onClearHistoryRequested: (WebPage) -> Unit,
    onEdit: () -> Unit,
    onDelete: (WebPage) -> Unit,
    onIgnoreFragment: (WebPage, String) -> Unit
) {
    MutateModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        SiteDetailContent(
            page = page,
            content = content,
            snapshotsFlow = snapshotsFlow,
            latestSnapshotTimestamp = latestSnapshotTimestamp,
            activeTab = activeTab,
            isRefreshing = isRefreshing,
            ruleHealth = ruleHealth,
            onSelectTab = onSelectTab,
            onDismissSheet = onDismiss,
            onMarkAsRead = onMarkAsRead,
            onRefresh = onRefresh,
            onToggleActive = onToggleActive,
            onTogglePin = onTogglePin,
            onClearHistoryRequested = onClearHistoryRequested,
            onEdit = onEdit,
            onDelete = onDelete,
            onIgnoreFragment = onIgnoreFragment
        )
    }
}

@Composable
fun SiteDetailContent(
    page: WebPage,
    content: WebPageContent?,
    snapshotsFlow: Flow<List<PageSnapshot>>,
    latestSnapshotTimestamp: Long?,
    activeTab: SiteDetailTab,
    isRefreshing: Boolean,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onSelectTab: (SiteDetailTab) -> Unit,
    onDismissSheet: () -> Unit,
    onMarkAsRead: (WebPage) -> Unit,
    onRefresh: (WebPage) -> Unit,
    onToggleActive: (WebPage) -> Unit,
    onTogglePin: (WebPage) -> Unit,
    onClearHistoryRequested: (WebPage) -> Unit,
    onEdit: () -> Unit,
    onDelete: (WebPage) -> Unit,
    onIgnoreFragment: (WebPage, String) -> Unit,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null
) {
    val motionScheme = MaterialTheme.motionScheme

    AnimatedContent(
        targetState = activeTab,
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
        label = "unifiedSiteDetailTab"
    ) { tab ->
        when (tab) {
            SiteDetailTab.OPTIONS -> {
                SiteOptionsBottomSheet(
                    page = page,
                    onOpenDiff = { onSelectTab(SiteDetailTab.DIFF) },
                    onMarkAsRead = if (page.hasChanges || page.hasUnreadError) {
                        {
                            onMarkAsRead(page)
                            onDismissSheet()
                        }
                    } else null,
                    onRefresh = {
                        onRefresh(page)
                        onDismissSheet()
                    },
                    onToggleActive = {
                        onToggleActive(page)
                        onDismissSheet()
                    },
                    onTogglePin = {
                        onTogglePin(page)
                        onDismissSheet()
                    },
                    onShowAnalytics = { onSelectTab(SiteDetailTab.ANALYTICS) },
                    onShowHistory = { onSelectTab(SiteDetailTab.HISTORY) },
                    onShowPriceAnalytics = { onSelectTab(SiteDetailTab.PRICE) },
                    onEdit = onEdit,
                    onDelete = { onDelete(page) }
                )
            }

            SiteDetailTab.DIFF -> {
                PageDiffSheetContent(
                    page = page,
                    content = content,
                    latestSnapshotTimestamp = latestSnapshotTimestamp,
                    isRefreshing = isRefreshing,
                    ruleHealth = ruleHealth,
                    onRefresh = onRefresh,
                    onOpenAnalytics = { onSelectTab(SiteDetailTab.ANALYTICS) },
                    onShowPriceAnalytics = { onSelectTab(SiteDetailTab.PRICE) },
                    onOpenHistory = { onSelectTab(SiteDetailTab.HISTORY) },
                    onToggleActive = onToggleActive,
                    onTogglePin = onTogglePin,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onIgnoreFragment = onIgnoreFragment,
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor
                )
            }

            SiteDetailTab.HISTORY -> {
                PageHistorySheetContent(
                    page = page,
                    content = content,
                    snapshotsFlow = snapshotsFlow,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    onOpenDiff = { onSelectTab(SiteDetailTab.DIFF) },
                    onOpenAnalytics = { onSelectTab(SiteDetailTab.ANALYTICS) },
                    onShowPriceAnalytics = { onSelectTab(SiteDetailTab.PRICE) },
                    onToggleActive = onToggleActive,
                    onTogglePin = onTogglePin,
                    onClearHistoryRequested = onClearHistoryRequested,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor
                )
            }

            SiteDetailTab.PRICE -> {
                PriceAnalyticsSheetContent(
                    page = page,
                    content = content,
                    snapshotsFlow = snapshotsFlow,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    onOpenDiff = { onSelectTab(SiteDetailTab.DIFF) },
                    onOpenAnalytics = { onSelectTab(SiteDetailTab.ANALYTICS) },
                    onOpenHistory = { onSelectTab(SiteDetailTab.HISTORY) },
                    onToggleActive = onToggleActive,
                    onTogglePin = onTogglePin,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor
                )
            }

            SiteDetailTab.ANALYTICS -> {
                SiteAnalyticsSheetContent(
                    page = page,
                    content = content,
                    snapshotsFlow = snapshotsFlow,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    onOpenDiff = { onSelectTab(SiteDetailTab.DIFF) },
                    onOpenHistory = { onSelectTab(SiteDetailTab.HISTORY) },
                    onShowPriceAnalytics = { onSelectTab(SiteDetailTab.PRICE) },
                    onToggleActive = onToggleActive,
                    onTogglePin = onTogglePin,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor
                )
            }
        }
    }
}