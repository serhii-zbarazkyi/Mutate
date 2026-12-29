package com.serhiizbarazkyi.mutate.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.ui.components.SiteOptionsBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.util.CsvExporter
import com.serhiizbarazkyi.mutate.util.generateDiff
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SiteDetailTab {
    OPTIONS,
    DIFF,
    HISTORY,
    PRICE,
    ANALYTICS,
    PARAMETERS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteDetailBottomSheet(
    page: WebPage,
    content: WebPageContent?,
    snapshotsFlow: Flow<List<PageSnapshot>>,
    latestSnapshotTimestamp: Long?,
    activeTab: SiteDetailTab,
    userPreferences: UserPreferences = UserPreferences(),
    optionsOriginTab: SiteDetailTab? = null,
    isRefreshing: Boolean,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onSelectTab: (SiteDetailTab) -> Unit,
    onOpenMenuFrom: (SiteDetailTab) -> Unit,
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
            userPreferences = userPreferences,
            optionsOriginTab = optionsOriginTab,
            isRefreshing = isRefreshing,
            ruleHealth = ruleHealth,
            onSelectTab = onSelectTab,
            onOpenMenuFrom = onOpenMenuFrom,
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
    userPreferences: UserPreferences = UserPreferences(),
    optionsOriginTab: SiteDetailTab? = null,
    isRefreshing: Boolean,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onSelectTab: (SiteDetailTab) -> Unit,
    onOpenMenuFrom: (SiteDetailTab) -> Unit,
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
    surfaceBackgroundColor: Color? = null,
    isEmbedded: Boolean = false
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = LocalMutateSnackbarState.current
    val couldNotOpenShareMsg = stringResource(R.string.share_could_not_open)
    val csvHistoryTitle = stringResource(R.string.share_csv_history_title, page.name)
    val csvPriceTitle = stringResource(R.string.share_csv_price_title, page.name)
    val motionScheme = MaterialTheme.motionScheme

    BackHandler(enabled = activeTab == SiteDetailTab.OPTIONS && optionsOriginTab != null) {
        optionsOriginTab?.let(onSelectTab)
    }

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
                val snapshots by snapshotsFlow.collectAsState(initial = emptyList())
                val priceAnalyticsData by produceState(
                    initialValue = emptyList<PriceRecord>() to "",
                    key1 = optionsOriginTab to page,
                    key2 = content,
                    key3 = snapshots
                ) {
                    value = if (optionsOriginTab == SiteDetailTab.PRICE) {
                        withContext(Dispatchers.Default) {
                            computePriceAnalyticsData(page, content, snapshots)
                        }
                    } else {
                        emptyList<PriceRecord>() to ""
                    }
                }
                val [priceRecords, currency] = priceAnalyticsData

                val shareLabel = when (optionsOriginTab) {
                    SiteDetailTab.DIFF -> stringResource(R.string.action_share_changes)
                    SiteDetailTab.HISTORY -> stringResource(R.string.action_share_history)
                    SiteDetailTab.PRICE -> stringResource(R.string.action_share_price)
                    SiteDetailTab.ANALYTICS -> stringResource(R.string.action_share_statistics)
                    else -> stringResource(R.string.action_share)
                }

                val shareEnabled = when (optionsOriginTab) {
                    SiteDetailTab.HISTORY -> snapshots.isNotEmpty()
                    else -> true
                }

                val contextualShareAction: (() -> Unit)? = when (optionsOriginTab) {
                    SiteDetailTab.DIFF -> {
                        {
                            coroutineScope.launch {
                                val diff = withContext(Dispatchers.Default) {
                                    generateDiff(page, content)
                                }
                                shareDiffReport(
                                    context = context,
                                    page = page,
                                    diff = diff,
                                    changeTimestamp = latestSnapshotTimestamp,
                                    onError = {
                                        snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR)
                                    }
                                )
                            }
                        }
                    }
                    SiteDetailTab.HISTORY -> {
                        {
                            shareHistoryReport(context, page, snapshots) {
                                snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR)
                            }
                        }
                    }
                    SiteDetailTab.PRICE -> {
                        {
                            val currentPrice = priceRecords.lastOrNull()?.price
                            val initialPrice = priceRecords.firstOrNull()?.price ?: currentPrice
                            val minPrice = priceRecords.minOfOrNull { it.price } ?: currentPrice
                            val maxPrice = priceRecords.maxOfOrNull { it.price } ?: currentPrice
                            val percentChange = if (currentPrice != null && initialPrice != null && initialPrice > 0.0) {
                                ((currentPrice - initialPrice) / initialPrice) * 100.0
                            } else {
                                0.0
                            }
                            sharePriceReport(
                                context = context,
                                page = page,
                                currentPrice = currentPrice,
                                initialPrice = initialPrice,
                                minPrice = minPrice,
                                maxPrice = maxPrice,
                                percentChange = percentChange,
                                records = priceRecords,
                                currency = currency,
                                onError = {
                                    snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR)
                                }
                            )
                        }
                    }
                    SiteDetailTab.ANALYTICS -> {
                        {
                            shareSiteAnalytics(
                                context = context,
                                page = page,
                                snapshots = snapshots,
                                userPreferences = userPreferences,
                                ruleHealth = ruleHealth
                            ) {
                                snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR)
                            }
                        }
                    }
                    else -> null
                }

                val onExportCsv: () -> Unit = when (optionsOriginTab) {
                    SiteDetailTab.PRICE -> {
                        {
                            CsvExporter.shareCsvStream(
                                context = context,
                                title = csvPriceTitle,
                                writerAction = { writer -> CsvExporter.writePriceHistoryCsv(page, priceRecords, writer) },
                                onError = {
                                    snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR)
                                }
                            )
                        }
                    }
                    else -> {
                        {
                            CsvExporter.shareCsvStream(
                                context = context,
                                title = csvHistoryTitle,
                                writerAction = { writer -> CsvExporter.writeSnapshotsCsv(page, snapshots, writer) },
                                onError = {
                                    snackbarState?.showMessage(couldNotOpenShareMsg, tone = MutateSnackbarTone.ERROR)
                                }
                            )
                        }
                    }
                }

                val exportCsvEnabled = when (optionsOriginTab) {
                    SiteDetailTab.PRICE -> priceRecords.isNotEmpty()
                    else -> snapshots.isNotEmpty()
                }

                val onClearHistory: () -> Unit = { onClearHistoryRequested(page) }

                val finishAction: () -> Unit = {
                    if (optionsOriginTab != null) {
                        onSelectTab(optionsOriginTab)
                    } else {
                        onDismissSheet()
                    }
                }

                SiteOptionsBottomSheet(
                    page = page,
                    highlightedTab = optionsOriginTab,
                    shareLabel = shareLabel,
                    shareEnabled = shareEnabled,
                    onShare = contextualShareAction,
                    onExportCsv = onExportCsv,
                    exportCsvEnabled = exportCsvEnabled,
                    onClearHistory = onClearHistory,
                    clearHistoryEnabled = snapshots.isNotEmpty(),
                    onOpenDiff = { onSelectTab(SiteDetailTab.DIFF) },
                    onMarkAsRead = if (page.hasChanges || page.hasUnreadError) {
                        {
                            onMarkAsRead(page)
                            finishAction()
                        }
                    } else {
                        null
                    },
                    onRefresh = {
                        onRefresh(page)
                        finishAction()
                    },
                    onToggleActive = {
                        onToggleActive(page)
                        finishAction()
                    },
                    onTogglePin = {
                        onTogglePin(page)
                        finishAction()
                    },
                    onShowParameters = { onSelectTab(SiteDetailTab.PARAMETERS) },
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
                    isRefreshing = isRefreshing,
                    ruleHealth = ruleHealth,
                    onOpenMenu = { onOpenMenuFrom(SiteDetailTab.DIFF) },
                    onIgnoreFragment = onIgnoreFragment,
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor,
                    isEmbedded = isEmbedded
                )
            }

            SiteDetailTab.HISTORY -> {
                PageHistorySheetContent(
                    page = page,
                    snapshotsFlow = snapshotsFlow,
                    isRefreshing = isRefreshing,
                    onOpenMenu = { onOpenMenuFrom(SiteDetailTab.HISTORY) },
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor,
                    isEmbedded = isEmbedded
                )
            }

            SiteDetailTab.PRICE -> {
                PriceAnalyticsSheetContent(
                    page = page,
                    content = content,
                    snapshotsFlow = snapshotsFlow,
                    isRefreshing = isRefreshing,
                    onOpenMenu = { onOpenMenuFrom(SiteDetailTab.PRICE) },
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor,
                    isEmbedded = isEmbedded
                )
            }

            SiteDetailTab.ANALYTICS -> {
                SiteAnalyticsSheetContent(
                    page = page,
                    snapshotsFlow = snapshotsFlow,
                    userPreferences = userPreferences,
                    isRefreshing = isRefreshing,
                    ruleHealth = ruleHealth,
                    onOpenMenu = { onOpenMenuFrom(SiteDetailTab.ANALYTICS) },
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor,
                    isEmbedded = isEmbedded
                )
            }

            SiteDetailTab.PARAMETERS -> {
                SiteParametersSheetContent(
                    page = page,
                    content = content,
                    latestSnapshotTimestamp = latestSnapshotTimestamp,
                    isRefreshing = isRefreshing,
                    ruleHealth = ruleHealth,
                    onOpenMenu = { onOpenMenuFrom(SiteDetailTab.PARAMETERS) },
                    bottomPadding = bottomPadding,
                    surfaceBackgroundColor = surfaceBackgroundColor,
                    isEmbedded = isEmbedded
                )
            }
        }
    }
}