package com.serhiizbarazkyi.mutate.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.ui.SearchFilterType
import com.serhiizbarazkyi.mutate.ui.components.WebPageItem
import com.serhiizbarazkyi.mutate.ui.theme.MutateCardSection
import com.serhiizbarazkyi.mutate.ui.theme.MutateChipItem
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateEmptyStatePlaceholder
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpandAllButton
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpressiveChipFlow
import com.serhiizbarazkyi.mutate.ui.theme.MutateGroupCard
import com.serhiizbarazkyi.mutate.ui.theme.MutateMonitoringStatusIcon
import com.serhiizbarazkyi.mutate.ui.theme.MutatePullToRefreshLayout
import com.serhiizbarazkyi.mutate.ui.theme.MutateScreenHeader
import com.serhiizbarazkyi.mutate.ui.theme.MutateScrollableBody
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusBarProtection
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipPlacement
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.ui.theme.MutateTopActionIsland
import com.serhiizbarazkyi.mutate.ui.theme.mutateSegmentedCardShape
import com.serhiizbarazkyi.mutate.ui.theme.rememberScrollAutoHideState
import com.serhiizbarazkyi.mutate.ui.theme.shouldShowMonitoringStatusIcon
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private val SEARCH_SITE_FILTERS = setOf(
    SearchFilterType.UPDATED,
    SearchFilterType.UNCHANGED,
    SearchFilterType.ACTIVE,
    SearchFilterType.PAUSED,
    SearchFilterType.OFFLINE,
    SearchFilterType.PINNED
)
private val SEARCH_TAG_FILTERS = setOf(
    SearchFilterType.NO_TAG,
    SearchFilterType.RED_TAG,
    SearchFilterType.YELLOW_TAG,
    SearchFilterType.BLUE_TAG,
    SearchFilterType.GREEN_TAG,
    SearchFilterType.PURPLE_TAG
)
private val SEARCH_SCHEDULE_FILTERS = setOf(
    SearchFilterType.ADAPTIVE,
    SearchFilterType.CUSTOM_SCHEDULE
)
private val SEARCH_RULE_FILTERS = setOf(
    SearchFilterType.SELECTOR,
    SearchFilterType.IGNORE,
    SearchFilterType.REGEX
)
private val SEARCH_CONDITION_FILTERS = setOf(
    SearchFilterType.COND_BASE,
    SearchFilterType.COND_GOODS,
    SearchFilterType.COND_KEYWORDS,
    SearchFilterType.COND_NUMERIC,
    SearchFilterType.COND_ELEMENTS
)
private val SEARCH_ADVANCED_FILTERS = setOf(
    SearchFilterType.JS_RENDER,
    SearchFilterType.DESKTOP,
    SearchFilterType.AUTO_ARCHIVE,
    SearchFilterType.HEADERS,
    SearchFilterType.PROXY,
    SearchFilterType.NOTIFY_ERRORS
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Suppress("SameParameterValue")
@Composable
fun WebPageListContent(
    scrollState: ScrollState = rememberScrollState(),
    statusBarPadding: Dp,
    bottomIslandPadding: Dp,
    isInitialLoading: Boolean = false,
    isTabActive: Boolean = true,
    isSearching: Boolean,
    isSearchInputExpanded: Boolean = false,
    searchAutoFocusNonce: Int = 0,
    onSearchInputExpandedChange: (Boolean) -> Unit = {},
    hasBottomFloatingIsland: Boolean = true,
    isFloatingIslandVisible: Boolean = true,
    searchQuery: String,
    selectedSearchFilters: Set<SearchFilterType> = emptySet(),
    onToggleSearchFilter: (SearchFilterType) -> Unit = {},
    selectedCategoryFilters: Set<String> = emptySet(),
    onToggleCategoryFilter: (String) -> Unit = {},
    onClearAllSearchFilters: () -> Unit = {},
    masterMonitoringEnabled: Boolean = true,
    isSleepModeActiveNow: Boolean = false,
    quietHoursEndHour: Int = 7,
    onlyWifiEnabled: Boolean = false,
    selectedPageIds: Set<Long>,
    onToggleSelectPage: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    webPageList: List<WebPage>,
    processedPages: List<WebPage>,
    groupedPages: Map<String, List<WebPage>>,
    sitesExpandedGroups: Set<String> = emptySet(),
    searchExpandedSections: Set<String> = emptySet(),
    onToggleSearchSection: (String) -> Unit = {},
    onToggleAllSearchSections: (allKeys: Set<String>, expand: Boolean) -> Unit = { _, _ -> },
    refreshingPages: Map<Long, Boolean>,
    ruleHealthByPageId: Map<Long, PageChecker.RuleMissInfo> = emptyMap(),
    isRefreshingAll: Boolean = false,
    onRefreshAll: () -> Unit = {},
    onToggleGroupCollapsed: (categoryName: String, isCollapsed: Boolean) -> Unit = { _, _ -> },
    onToggleAllGroupsCollapsed: (isCollapsed: Boolean) -> Unit = {},
    onEditGroupRequested: (categoryName: String) -> Unit,
    onRefreshPage: (WebPage) -> Unit,
    onTogglePageActive: (WebPage) -> Unit = {},
    onMarkAsRead: (WebPage) -> Unit,
    onOpenDiff: (WebPage) -> Unit,
    onOpenMenu: (WebPage) -> Unit,
    activeDetailPageId: Long? = null,
    onNavigateToAddSite: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val isSelectionMode = selectedPageIds.isNotEmpty()

    val clearFiltersLabel = stringResource(R.string.search_filters_reset)
    val clearSearchLabel = stringResource(R.string.search_criteria_reset_all)
    val actionButtonTextStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
    )
    val sharedActionButtonWidth = remember(
        clearFiltersLabel,
        clearSearchLabel,
        actionButtonTextStyle,
        textMeasurer,
        density
    ) {
        val filtersWidthPx = textMeasurer.measure(
            text = clearFiltersLabel,
            style = actionButtonTextStyle,
            maxLines = 1
        ).size.width
        val searchWidthPx = textMeasurer.measure(
            text = clearSearchLabel,
            style = actionButtonTextStyle,
            maxLines = 1
        ).size.width
        val maxTextWidthDp = with(density) { maxOf(filtersWidthPx, searchWidthPx).toDp() }
        (maxTextWidthDp + 44.dp).coerceAtLeast(136.dp)
    }

    val searchTextFieldState = rememberTextFieldState(initialText = searchQuery)
    val searchHorizontalScrollState = rememberScrollState()
    val currentSearchQuery by rememberUpdatedState(searchQuery)
    var isSearchFieldFocused by remember { mutableStateOf(false) }
    var localAutoFocusNonce by remember { mutableIntStateOf(0) }
    var hasImeOpenedSinceExpand by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val isImeVisible = WindowInsets.isImeVisible

    LaunchedEffect(searchTextFieldState) {
        snapshotFlow { searchTextFieldState.text.toString() }.collect { newText ->
            if (newText != currentSearchQuery) {
                onSearchQueryChange(newText)
            }
        }
    }

    // Collapse empty search bar automatically when the user dismisses the IME
    // via back-swipe gesture or the system keyboard-down button.
    LaunchedEffect(isSearchInputExpanded, isImeVisible) {
        if (!isSearchInputExpanded) {
            hasImeOpenedSinceExpand = false
            isSearchFieldFocused = false
        } else if (isImeVisible) {
            hasImeOpenedSinceExpand = true
        } else if (hasImeOpenedSinceExpand) {
            hasImeOpenedSinceExpand = false
            if (searchTextFieldState.text.isBlank()) {
                focusManager.clearFocus()
                onSearchInputExpandedChange(false)
            }
        }
    }

    LaunchedEffect(scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress) {
            focusManager.clearFocus()
            if (isSearching && isSearchInputExpanded) {
                keyboardController?.hide()
                if (searchTextFieldState.text.isBlank()) {
                    onSearchInputExpandedChange(false)
                }
            }
        }
    }

    BackHandler(enabled = isTabActive && isSearching && isSearchInputExpanded && searchQuery.isBlank()) {
        focusManager.clearFocus()
        keyboardController?.hide()
        onSearchInputExpandedChange(false)
    }

    val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding()

    val capsuleBaseBottomPadding by animateDpAsState(
        targetValue = if (hasBottomFloatingIsland && isFloatingIslandVisible) {
            navBarBottomDp + 84.dp
        } else {
            navBarBottomDp + 16.dp
        },
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "capsuleBaseBottomPadding"
    )
    val capsuleBottomPadding = maxOf(capsuleBaseBottomPadding, imeBottomDp + 12.dp)

    val staticCapsuleBaseBottomPadding = if (hasBottomFloatingIsland) {
        navBarBottomDp + 84.dp
    } else {
        navBarBottomDp + 16.dp
    }
    val staticCapsuleBottomPadding = maxOf(staticCapsuleBaseBottomPadding, imeBottomDp + 12.dp)

    val targetSearchBottomPadding = when {
        isSearchInputExpanded -> maxOf(bottomIslandPadding, (staticCapsuleBottomPadding + 64.dp) - imeBottomDp)
        else -> bottomIslandPadding
    }
    val searchBottomPadding by animateDpAsState(
        targetValue = targetSearchBottomPadding,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "searchBottomPadding"
    )

    LaunchedEffect(searchQuery) {
        if (searchQuery.isEmpty() && searchTextFieldState.text.isNotEmpty()) {
            searchTextFieldState.edit { replace(0, length, "") }
            if (!isSearchFieldFocused && !isImeVisible) {
                onSearchInputExpandedChange(false)
            }
        } else if (searchQuery != searchTextFieldState.text.toString() && searchTextFieldState.text.isEmpty()) {
            searchTextFieldState.edit {
                replace(0, length, searchQuery)
                selection = TextRange(searchQuery.length)
            }
            if (searchQuery.isNotBlank()) {
                onSearchInputExpandedChange(true)
            }
        }
    }

    val titleText = when {
        isSearching -> stringResource(R.string.search_title)
        isSelectionMode -> stringResource(R.string.title_batch_mode)
        else -> stringResource(R.string.title_my_sites)
    }
    val backgroundColor = MaterialTheme.colorScheme.background

    val allGroupCategories = remember(groupedPages) { groupedPages.keys }
    val hasActiveFilters = selectedSearchFilters.isNotEmpty() || selectedCategoryFilters.isNotEmpty()

    var searchCollapsedGroups by remember(searchQuery, selectedSearchFilters, selectedCategoryFilters) {
        mutableStateOf(emptySet<String>())
    }

    val isCategoryCollapsed: (String) -> Boolean = when {
        isSearching -> { category -> searchCollapsedGroups.contains(category) }
        else -> { category -> !sitesExpandedGroups.contains(category) }
    }

    val allSearchKeys = remember {
        setOf("site", "organization", "schedule", "filters", "condition", "advanced")
    }

    var wasSearchQueryActive by rememberSaveable { mutableStateOf(isSearching && searchQuery.isNotBlank()) }
    var savedSectionsBeforeSearch by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val currentSearchExpandedSections by rememberUpdatedState(searchExpandedSections)
    val currentOnToggleAllSearchSections by rememberUpdatedState(onToggleAllSearchSections)

    LaunchedEffect(isSearching, searchQuery) {
        if (!isSearching) {
            wasSearchQueryActive = false
            savedSectionsBeforeSearch = emptyList()
        } else {
            val isNowActive = searchQuery.isNotBlank()
            if (isNowActive && !wasSearchQueryActive) {
                wasSearchQueryActive = true
                savedSectionsBeforeSearch = currentSearchExpandedSections.toList()
                if (currentSearchExpandedSections.isNotEmpty()) {
                    currentOnToggleAllSearchSections(allSearchKeys, false)
                }
            } else if (!isNowActive && wasSearchQueryActive) {
                wasSearchQueryActive = false
                if (savedSectionsBeforeSearch.isNotEmpty()) {
                    currentOnToggleAllSearchSections(savedSectionsBeforeSearch.toSet(), true)
                }
                savedSectionsBeforeSearch = emptyList()
            }
        }
    }

    val isSearchActive = hasActiveFilters || searchQuery.isNotBlank()
    val hasAnyExpanded = remember(
        allGroupCategories,
        sitesExpandedGroups,
        searchCollapsedGroups,
        searchExpandedSections,
        isSearching,
        isSearchActive
    ) {
        if (isSearching) {
            if (isSearchActive) {
                searchExpandedSections.isNotEmpty() || (allGroupCategories.isNotEmpty() && allGroupCategories.any { !isCategoryCollapsed(it) })
            } else {
                searchExpandedSections.isNotEmpty()
            }
        } else {
            allGroupCategories.isNotEmpty() && allGroupCategories.any { !isCategoryCollapsed(it) }
        }
    }

    val showStatusIcon = shouldShowMonitoringStatusIcon(
        masterMonitoringEnabled = masterMonitoringEnabled,
        isSleepModeActiveNow = isSleepModeActiveNow,
        onlyWifiEnabled = onlyWifiEnabled
    )
    val showExpandButton = isSearching || allGroupCategories.isNotEmpty()
    val hasTopActions = showStatusIcon || showExpandButton

    val isTopActionsHidden = rememberScrollAutoHideState(
        scrollState = scrollState,
        enabled = !isSelectionMode && hasTopActions,
        forceVisible = isSelectionMode,
        resetKey = isTabActive
    )
    var topActionsWidthPx by remember { mutableIntStateOf(0) }
    val topActionsReservedWidth = if (!isSelectionMode && hasTopActions) {
        with(density) { topActionsWidthPx.toDp() }
    } else {
        0.dp
    }

    var showInitialLoadingIndicator by remember { mutableStateOf(false) }
    LaunchedEffect(isInitialLoading, isSearching) {
        if (isInitialLoading && !isSearching) {
            delay(120.milliseconds)
            showInitialLoadingIndicator = true
        } else {
            showInitialLoadingIndicator = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        val isCompactEmptyState = maxHeight < 520.dp
        val emptyStateTopPadding = if (isCompactEmptyState) {
            4.dp
        } else {
            (maxHeight * 0.16f).coerceIn(48.dp, 140.dp)
        }
        MutatePullToRefreshLayout(
            isRefreshing = isRefreshingAll,
            onRefresh = onRefreshAll,
            statusBarPadding = statusBarPadding,
            enabled = !isSearching && !isSelectionMode && webPageList.isNotEmpty()
        ) {
            MutateScrollableBody(
                scrollState = scrollState,
                contentTopPadding = statusBarPadding + 4.dp,
                bottomIslandPadding = if (isSearching) searchBottomPadding else bottomIslandPadding,
                applyImePadding = true,
                fadeBackgroundColor = backgroundColor
            ) {
                MutateScreenHeader(
                    title = titleText,
                    navigationIcon = if (isSelectionMode) {
                        {
                            val cancelSelectionLabel = stringResource(R.string.action_cancel)
                            MutateTooltipWrapper(
                                tooltipText = cancelSelectionLabel,
                                placement = MutateTooltipPlacement.BELOW
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onClearSelection()
                                    },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                                        contentDescription = cancelSelectionLabel,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else null,
                    actionsReservedWidth = topActionsReservedWidth,
                    actions = if (isSelectionMode) {
                        {
                            Text(
                                text = stringResource(R.string.site_selected_count, selectedPageIds.size),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    } else null
                )

                if (isSearching) {
                    val searchChipContainerColor = MaterialTheme.colorScheme.surfaceContainer

                    val siteSelectedCount = remember(selectedSearchFilters) {
                        selectedSearchFilters.count { it in SEARCH_SITE_FILTERS }
                    }
                    val organizationSelectedCount = remember(selectedSearchFilters, selectedCategoryFilters) {
                        selectedCategoryFilters.size + selectedSearchFilters.count { it in SEARCH_TAG_FILTERS }
                    }
                    val scheduleSelectedCount = remember(selectedSearchFilters) {
                        selectedSearchFilters.count { it in SEARCH_SCHEDULE_FILTERS }
                    }
                    val rulesSelectedCount = remember(selectedSearchFilters) {
                        selectedSearchFilters.count { it in SEARCH_RULE_FILTERS }
                    }
                    val conditionSelectedCount = remember(selectedSearchFilters) {
                        selectedSearchFilters.count { it in SEARCH_CONDITION_FILTERS }
                    }
                    val advancedSelectedCount = remember(selectedSearchFilters) {
                        selectedSearchFilters.count { it in SEARCH_ADVANCED_FILTERS }
                    }

                    val sortedDatabaseCategoriesWithCounts = remember(webPageList) {
                        val groups = webPageList.groupBy { it.category.trim().ifBlank { "General" } }
                        val generalEntry = groups.entries.find { it.key.equals("General", ignoreCase = true) }
                        val otherEntries = groups.entries
                            .filterNot { it.key.equals("General", ignoreCase = true) }
                            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key })
                        buildList {
                            if (generalEntry != null) add(generalEntry)
                            addAll(otherEntries)
                        }
                    }

                    MutateCardSection(
                        title = stringResource(R.string.section_site),
                        icon = Icons.Outlined.Language,
                        hasExplanation = false,
                        isCollapsible = true,
                        isExpanded = "site" in searchExpandedSections,
                        isSegmented = true,
                        collapsedBadgeCount = siteSelectedCount,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSearchSection("site")
                        }
                    ) {
                        val siteChipItems = listOf(
                            SearchFilterType.UPDATED,
                            SearchFilterType.UNCHANGED,
                            SearchFilterType.ACTIVE,
                            SearchFilterType.PAUSED,
                            SearchFilterType.OFFLINE,
                            SearchFilterType.PINNED
                        ).map { filterType ->
                            MutateChipItem(
                                key = filterType,
                                label = stringResource(filterType.labelRes),
                                selected = filterType in selectedSearchFilters,
                                onClick = { onToggleSearchFilter(filterType) }
                            )
                        }
                        MutateExpressiveChipFlow(
                            items = siteChipItems,
                            unselectedContainerColor = searchChipContainerColor
                        )
                    }

                    MutateCardSection(
                        title = stringResource(R.string.section_organization),
                        icon = Icons.Outlined.Folder,
                        hasExplanation = false,
                        isCollapsible = true,
                        isExpanded = "organization" in searchExpandedSections,
                        isSegmented = true,
                        wrapContentInCard = false,
                        collapsedBadgeCount = organizationSelectedCount,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSearchSection("organization")
                        }
                    ) {
                        Surface(
                            shape = mutateSegmentedCardShape(1, 3),
                            color = MaterialTheme.colorScheme.surface,
                            border = null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = MutateDimens.cardPaddingHorizontal,
                                        vertical = 14.dp
                                    ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_group),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 2.dp)
                                )

                                val groupChipItems = sortedDatabaseCategoriesWithCounts.map { [catName, _] ->
                                    val displayCat = if (catName.equals("General", ignoreCase = true)) {
                                        stringResource(R.string.general_category)
                                    } else {
                                        catName
                                    }
                                    MutateChipItem(
                                        key = "cat_$catName",
                                        label = displayCat,
                                        selected = catName in selectedCategoryFilters,
                                        onClick = { onToggleCategoryFilter(catName) }
                                    )
                                }
                                MutateExpressiveChipFlow(
                                    items = groupChipItems,
                                    unselectedContainerColor = searchChipContainerColor
                                )
                            }
                        }

                        Surface(
                            shape = mutateSegmentedCardShape(2, 3),
                            color = MaterialTheme.colorScheme.surface,
                            border = null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = MutateDimens.cardPaddingHorizontal,
                                        vertical = 14.dp
                                    ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_tag),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 2.dp)
                                )

                                val tagChipItems = listOf(
                                    SearchFilterType.NO_TAG,
                                    SearchFilterType.RED_TAG,
                                    SearchFilterType.YELLOW_TAG,
                                    SearchFilterType.BLUE_TAG,
                                    SearchFilterType.GREEN_TAG,
                                    SearchFilterType.PURPLE_TAG
                                ).map { filterType ->
                                    MutateChipItem(
                                        key = filterType,
                                        label = stringResource(filterType.labelRes),
                                        selected = filterType in selectedSearchFilters,
                                        dotColor = filterType.dotColor,
                                        hasOutlineDot = filterType.hasOutlineDot,
                                        onClick = { onToggleSearchFilter(filterType) }
                                    )
                                }
                                MutateExpressiveChipFlow(
                                    items = tagChipItems,
                                    unselectedContainerColor = searchChipContainerColor
                                )
                            }
                        }
                    }

                    MutateCardSection(
                        title = stringResource(R.string.section_schedule),
                        icon = Icons.Outlined.Schedule,
                        hasExplanation = false,
                        isCollapsible = true,
                        isExpanded = "schedule" in searchExpandedSections,
                        isSegmented = true,
                        collapsedBadgeCount = scheduleSelectedCount,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSearchSection("schedule")
                        }
                    ) {
                        val scheduleChipItems = listOf(
                            SearchFilterType.ADAPTIVE,
                            SearchFilterType.CUSTOM_SCHEDULE
                        ).map { filterType ->
                            MutateChipItem(
                                key = filterType,
                                label = stringResource(filterType.labelRes),
                                selected = filterType in selectedSearchFilters,
                                onClick = { onToggleSearchFilter(filterType) }
                            )
                        }
                        MutateExpressiveChipFlow(
                            items = scheduleChipItems,
                            unselectedContainerColor = searchChipContainerColor
                        )
                    }

                    MutateCardSection(
                        title = stringResource(R.string.section_filters),
                        icon = Icons.Outlined.TouchApp,
                        hasExplanation = false,
                        isCollapsible = true,
                        isExpanded = "filters" in searchExpandedSections,
                        isSegmented = true,
                        collapsedBadgeCount = rulesSelectedCount,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSearchSection("filters")
                        }
                    ) {
                        val filterChipItems = listOf(
                            SearchFilterType.SELECTOR,
                            SearchFilterType.IGNORE,
                            SearchFilterType.REGEX
                        ).map { filterType ->
                            MutateChipItem(
                                key = filterType,
                                label = stringResource(filterType.labelRes),
                                selected = filterType in selectedSearchFilters,
                                onClick = { onToggleSearchFilter(filterType) }
                            )
                        }
                        MutateExpressiveChipFlow(
                            items = filterChipItems,
                            unselectedContainerColor = searchChipContainerColor
                        )
                    }

                    MutateCardSection(
                        title = stringResource(R.string.section_condition),
                        icon = Icons.Outlined.Notifications,
                        hasExplanation = false,
                        isCollapsible = true,
                        isExpanded = "condition" in searchExpandedSections,
                        isSegmented = true,
                        collapsedBadgeCount = conditionSelectedCount,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSearchSection("condition")
                        }
                    ) {
                        val conditionChipItems = listOf(
                            SearchFilterType.COND_BASE,
                            SearchFilterType.COND_GOODS,
                            SearchFilterType.COND_KEYWORDS,
                            SearchFilterType.COND_NUMERIC,
                            SearchFilterType.COND_ELEMENTS
                        ).map { filterType ->
                            MutateChipItem(
                                key = filterType,
                                label = stringResource(filterType.labelRes),
                                selected = filterType in selectedSearchFilters,
                                onClick = { onToggleSearchFilter(filterType) }
                            )
                        }
                        MutateExpressiveChipFlow(
                            items = conditionChipItems,
                            unselectedContainerColor = searchChipContainerColor
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        MutateCardSection(
                            title = stringResource(R.string.advanced),
                            icon = Icons.Outlined.Tune,
                            hasExplanation = false,
                            isCollapsible = true,
                            isExpanded = "advanced" in searchExpandedSections,
                            isSegmented = true,
                            collapsedBadgeCount = advancedSelectedCount,
                            onToggleExpand = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSearchSection("advanced")
                            }
                        ) {
                            val advancedChipItems = listOf(
                                SearchFilterType.JS_RENDER,
                                SearchFilterType.DESKTOP,
                                SearchFilterType.AUTO_ARCHIVE,
                                SearchFilterType.HEADERS,
                                SearchFilterType.PROXY,
                                SearchFilterType.NOTIFY_ERRORS
                            ).map { filterType ->
                                MutateChipItem(
                                    key = filterType,
                                    label = stringResource(filterType.labelRes),
                                    selected = filterType in selectedSearchFilters,
                                    onClick = { onToggleSearchFilter(filterType) }
                                )
                            }
                            MutateExpressiveChipFlow(
                                items = advancedChipItems,
                                unselectedContainerColor = searchChipContainerColor
                            )
                        }

                        val currentFoundText = pluralStringResource(
                            R.plurals.plurals_search_found_sites,
                            processedPages.size,
                            processedPages.size
                        )

                        var lastFoundText by remember { mutableStateOf(currentFoundText) }
                        var lastNoResults by remember { mutableStateOf(false) }
                        var lastHasActiveFilters by remember { mutableStateOf(false) }
                        if (isSearchActive) {
                            lastFoundText = currentFoundText
                            lastNoResults = !isInitialLoading && processedPages.isEmpty()
                            lastHasActiveFilters = hasActiveFilters
                        }

                        AnimatedVisibility(
                            visible = isSearchActive && !isInitialLoading,
                            enter = expandVertically(
                                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                                expandFrom = Alignment.Top
                            ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                            exit = shrinkVertically(
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                shrinkTowards = Alignment.Top
                            ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (lastHasActiveFilters) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onClearAllSearchFilters()
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .width(sharedActionButtonWidth)
                                                .height(40.dp)
                                        ) {
                                            Text(
                                                text = clearFiltersLabel,
                                                style = actionButtonTextStyle,
                                                softWrap = false,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                val statusTextStyle = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val statusColor = MaterialTheme.colorScheme.onSurface

                                if (lastNoResults) {
                                    Text(
                                        text = stringResource(R.string.search_no_results),
                                        style = statusTextStyle,
                                        color = statusColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                top = 36.dp,
                                                start = 18.dp,
                                                end = 18.dp
                                            )
                                    )
                                } else {
                                    Text(
                                        text = lastFoundText,
                                        style = statusTextStyle,
                                        color = statusColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                top = if (lastHasActiveFilters) 20.dp else 16.dp,
                                                start = 18.dp,
                                                end = 18.dp,
                                                bottom = 2.dp
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isSearching) {
                    AnimatedVisibility(
                        visible = !isInitialLoading,
                        enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = ExitTransition.None
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(MutateDimens.sectionSpacing)
                        ) {
                            if (webPageList.isEmpty()) {
                                MutateEmptyStatePlaceholder(
                                    icon = Icons.Outlined.Language,
                                    title = stringResource(R.string.no_sites),
                                    subtitle = stringResource(R.string.no_sites_desc),
                                    topPadding = emptyStateTopPadding,
                                    compact = isCompactEmptyState,
                                    actionContent = if (onNavigateToAddSite != null) {
                                        {
                                            Button(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onNavigateToAddSite()
                                                },
                                                shapes = ButtonDefaults.shapes(),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                                contentPadding = PaddingValues(horizontal = 22.dp),
                                                modifier = Modifier.height(44.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                                                Text(
                                                    text = stringResource(R.string.action_add_site_cta),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    } else null
                                )
                            } else {
                                groupedPages.forEach { [categoryName, pagesInGroup] ->
                                    key(categoryName) {
                                        val isCollapsed = isCategoryCollapsed(categoryName)
                                        CategoryGroupCard(
                                            categoryName = categoryName,
                                            pagesInGroup = pagesInGroup,
                                            isCollapsed = isCollapsed,
                                            isSelectionMode = isSelectionMode,
                                            selectedPageIds = selectedPageIds,
                                            refreshingPages = refreshingPages,
                                            ruleHealthByPageId = ruleHealthByPageId,
                                            onToggleGroupCollapsed = { cat, collapsed ->
                                                onToggleGroupCollapsed(cat, collapsed)
                                            },
                                            onEditGroupRequested = onEditGroupRequested,
                                            onRefreshPage = onRefreshPage,
                                            onTogglePageActive = onTogglePageActive,
                                            onMarkAsRead = onMarkAsRead,
                                            activeDetailPageId = activeDetailPageId,
                                            onOpenDiff = onOpenDiff,
                                            onOpenMenu = onOpenMenu,
                                            onToggleSelectPage = onToggleSelectPage
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (hasActiveFilters || searchQuery.isNotBlank()) {
                    groupedPages.forEach { [categoryName, pagesInGroup] ->
                        key(categoryName) {
                            val isCollapsed = isCategoryCollapsed(categoryName)
                            CategoryGroupCard(
                                categoryName = categoryName,
                                pagesInGroup = pagesInGroup,
                                isCollapsed = isCollapsed,
                                isSelectionMode = isSelectionMode,
                                selectedPageIds = selectedPageIds,
                                refreshingPages = refreshingPages,
                                ruleHealthByPageId = ruleHealthByPageId,
                                onToggleGroupCollapsed = { cat, collapsed ->
                                    searchCollapsedGroups = if (collapsed) searchCollapsedGroups + cat else searchCollapsedGroups - cat
                                },
                                onEditGroupRequested = onEditGroupRequested,
                                onRefreshPage = onRefreshPage,
                                onTogglePageActive = onTogglePageActive,
                                onMarkAsRead = onMarkAsRead,
                                activeDetailPageId = activeDetailPageId,
                                onOpenDiff = onOpenDiff,
                                onOpenMenu = onOpenMenu,
                                onToggleSelectPage = onToggleSelectPage
                            )
                        }
                    }

                    if (isSearchActive && processedPages.isNotEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onClearAllSearchFilters()
                                    searchTextFieldState.edit { replace(0, length, "") }
                                    onSearchQueryChange("")
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onSearchInputExpandedChange(false)
                                    coroutineScope.launch {
                                        scrollState.animateScrollTo(0)
                                    }
                                },
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .width(sharedActionButtonWidth)
                                    .height(40.dp)
                            ) {
                                Text(
                                    text = clearSearchLabel,
                                    style = actionButtonTextStyle,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showInitialLoadingIndicator,
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            modifier = Modifier.align(Alignment.Center)
        ) {
            ContainedLoadingIndicator(
                modifier = Modifier.size(56.dp)
            )
        }

        MutateStatusBarProtection(
            statusBarPadding = statusBarPadding,
            backgroundColor = backgroundColor,
            scrollState = scrollState,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (!isSelectionMode && hasTopActions) {
            val totalTopIcons = (if (showStatusIcon) 1 else 0) +
                    (if (isSearching) 1 else 0) +
                    (if (showExpandButton) 1 else 0)

            MutateTopActionIsland(
                scrollState = scrollState,
                statusBarPadding = statusBarPadding,
                isHidden = isTopActionsHidden,
                showDivider = showStatusIcon && (isSearching || showExpandButton),
                isSingleAction = totalTopIcons <= 1,
                onMeasuredWidthPx = { topActionsWidthPx = it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(15f),
                statusContent = if (showStatusIcon) {
                    {
                        MutateMonitoringStatusIcon(
                            masterMonitoringEnabled = masterMonitoringEnabled,
                            isSleepModeActiveNow = isSleepModeActiveNow,
                            quietHoursEndHour = quietHoursEndHour,
                            onlyWifiEnabled = onlyWifiEnabled
                        )
                    }
                } else null,
                actionContent = if (isSearching || showExpandButton) {
                    {
                        if (isSearching) {
                            SearchTextHeaderButton(
                                isActive = isSearchInputExpanded || searchQuery.isNotBlank(),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when {
                                        !isSearchInputExpanded -> {
                                            onSearchInputExpandedChange(true)
                                            localAutoFocusNonce++
                                        }
                                        searchQuery.isBlank() -> {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            onSearchInputExpandedChange(false)
                                        }
                                        isImeVisible -> {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                        else -> {
                                            localAutoFocusNonce++
                                        }
                                    }
                                }
                            )
                        }

                        if (showExpandButton) {
                            MutateExpandAllButton(
                                isExpanded = hasAnyExpanded,
                                onClick = {
                                    if (isSearching) {
                                        if (hasAnyExpanded) {
                                            onToggleAllSearchSections(allSearchKeys, false)
                                            searchCollapsedGroups = allGroupCategories.toSet()
                                        } else {
                                            onToggleAllSearchSections(allSearchKeys, true)
                                            searchCollapsedGroups = emptySet()
                                        }
                                    } else {
                                        onToggleAllGroupsCollapsed(hasAnyExpanded)
                                    }
                                }
                            )
                        }
                    }
                } else null
            )
        }

        if (isSearching) {
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val expandedCapsuleColor = if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
            val motionScheme = MaterialTheme.motionScheme
            val animatedBorderWidth by animateDpAsState(
                targetValue = if (isSearchFieldFocused) 2.dp else 1.dp,
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "searchCapsuleBorderWidth"
            )
            val animatedBorderColor by animateColorAsState(
                targetValue = if (isSearchFieldFocused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "searchCapsuleBorderColor"
            )

            AnimatedVisibility(
                visible = isSearchInputExpanded,
                enter = fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = motionScheme.defaultSpatialSpec()
                ),
                exit = fadeOut(motionScheme.fastEffectsSpec()) + scaleOut(
                    targetScale = 0.92f,
                    animationSpec = motionScheme.fastEffectsSpec()
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(20f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(
                        start = MutateDimens.screenHorizontal,
                        end = MutateDimens.screenHorizontal,
                        bottom = capsuleBottomPadding,
                        top = 8.dp
                    )
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                LaunchedEffect(searchAutoFocusNonce, localAutoFocusNonce) {
                    if (searchAutoFocusNonce > 0 || localAutoFocusNonce > 0) {
                        delay(60.milliseconds)
                        try {
                            searchFocusRequester.requestFocus()
                            keyboardController?.show()
                        } catch (_: Exception) {}
                    }
                }

                val capsuleShape = CircleShape
                Surface(
                    shape = capsuleShape,
                    color = expandedCapsuleColor,
                    tonalElevation = 0.dp,
                    shadowElevation = if (isDark) 8.dp else 6.dp,
                    border = BorderStroke(width = animatedBorderWidth, color = animatedBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MutateDimens.textFieldMinHeight)
                        .clip(capsuleShape)
                ) {
                    TextField(
                        state = searchTextFieldState,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchTextFieldState.text.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        searchTextFieldState.edit { replace(0, length, "") }
                                        onSearchQueryChange("")
                                    },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_clear),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onSearchInputExpandedChange(false)
                                    },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.action_collapse_search),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder_short),
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        scrollState = searchHorizontalScrollState,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        onKeyboardAction = KeyboardActionHandler {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            if (searchTextFieldState.text.isBlank()) {
                                onSearchInputExpandedChange(false)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                            .onFocusChanged { isSearchFieldFocused = it.isFocused },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryGroupCard(
    categoryName: String,
    pagesInGroup: List<WebPage>,
    isCollapsed: Boolean,
    isSelectionMode: Boolean,
    selectedPageIds: Set<Long>,
    activeDetailPageId: Long?,
    refreshingPages: Map<Long, Boolean>,
    ruleHealthByPageId: Map<Long, PageChecker.RuleMissInfo> = emptyMap(),
    onToggleGroupCollapsed: (categoryName: String, isCollapsed: Boolean) -> Unit,
    onEditGroupRequested: (categoryName: String) -> Unit,
    onRefreshPage: (WebPage) -> Unit,
    onTogglePageActive: (WebPage) -> Unit,
    onMarkAsRead: (WebPage) -> Unit,
    onOpenDiff: (WebPage) -> Unit,
    onOpenMenu: (WebPage) -> Unit,
    onToggleSelectPage: (Long) -> Unit,
) {
    val displayCategoryName = if (categoryName.equals("General", ignoreCase = true)) {
        stringResource(R.string.general_category)
    } else {
        categoryName
    }

    val unreadInGroup = remember(pagesInGroup) { pagesInGroup.count { it.hasChanges } }
    val errorsInGroup = remember(pagesInGroup) {
        pagesInGroup.count { page ->
            page.hasUnreadError && page.lastChecked > 0L &&
                    page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
        }
    }
    val hasErrorsInGroup = errorsInGroup > 0
    val isAllPausedInGroup = remember(pagesInGroup) {
        pagesInGroup.isNotEmpty() && pagesInGroup.none { it.isActive }
    }

    MutateGroupCard(
        title = displayCategoryName,
        badgeCount = pagesInGroup.size,
        unreadCount = unreadInGroup,
        errorCount = errorsInGroup,
        hasErrors = hasErrorsInGroup,
        isAllPaused = isAllPausedInGroup,
        isCollapsed = isCollapsed,
        canCollapse = true,
        onToggleCollapse = { onToggleGroupCollapsed(categoryName, !isCollapsed) },
        onLongClick = { onEditGroupRequested(categoryName) }
    ) {
        pagesInGroup.forEachIndexed { index, page ->
            key(page.id) {
                SwipeableWebPageRow(
                    page = page,
                    isCurrentlyRefreshing = refreshingPages[page.id] ?: false,
                    isSelectionMode = isSelectionMode,
                    isSelected = selectedPageIds.contains(page.id),
                    isActiveDetail = activeDetailPageId == page.id,
                    ruleHealth = ruleHealthByPageId[page.id],
                    shape = mutateSegmentedCardShape(
                        index = index + 1,
                        count = pagesInGroup.size + 1
                    ),
                    onRefreshPage = onRefreshPage,
                    onTogglePageActive = onTogglePageActive,
                    onClick = {
                        if (isSelectionMode) {
                            onToggleSelectPage(page.id)
                        } else {
                            onMarkAsRead(page)
                            if (page.lastChecked == 0L) {
                                onRefreshPage(page)
                            }
                            onOpenDiff(page)
                        }
                    },
                    onLongClick = { onToggleSelectPage(page.id) },
                    onMenuClick = { onOpenMenu(page) }
                )
            }
        }
    }
}

@Composable
private fun SwipeableWebPageRow(
    page: WebPage,
    isCurrentlyRefreshing: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isActiveDetail: Boolean = false,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    shape: Shape = MutateShapes.large,
    onRefreshPage: (WebPage) -> Unit,
    onTogglePageActive: (WebPage) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val currentPage by rememberUpdatedState(page)
    val currentOnToggleActive by rememberUpdatedState(onTogglePageActive)
    val currentOnRefresh by rememberUpdatedState(onRefreshPage)

    val offsetX = remember { Animatable(0f) }
    val circlePulseScale = remember { Animatable(1f) }
    val confirmSpinDegrees = remember { Animatable(0f) }
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var isThresholdArmed by remember { mutableStateOf(false) }
    var lockedIsActive by remember { mutableStateOf<Boolean?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var isConfirmingAction by remember { mutableStateOf(false) }
    var returnAnimationJob by remember { mutableStateOf<Job?>(null) }

    val motionScheme = MaterialTheme.motionScheme
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val threshold = remember(density) { with(density) { 76.dp.toPx() } }
    val disarmThreshold = remember(density) { with(density) { 64.dp.toPx() } }
    val maxDragPx = remember(density) { with(density) { 116.dp.toPx() } }
    val followExtraPx = remember(density) { with(density) { 30.dp.toPx() } }
    val followMaxPx = remember(density) { with(density) { 148.dp.toPx() } }

    val isCurrentlyArmed = isThresholdArmed || isConfirmingAction
    LaunchedEffect(isCurrentlyArmed) {
        if (isCurrentlyArmed && isDragging) {
            circlePulseScale.snapTo(1f)
            circlePulseScale.animateTo(
                targetValue = 1.18f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f)
            )
            circlePulseScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
            )
        } else if (!isCurrentlyArmed) {
            circlePulseScale.animateTo(1f, animationSpec = motionScheme.fastSpatialSpec())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .draggable(
                state = rememberDraggableState { delta ->
                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        rawDragX += delta
                        val absRaw = kotlin.math.abs(rawDragX)
                        val damped = if (absRaw <= threshold) {
                            rawDragX
                        } else {
                            val extra = absRaw - threshold
                            val maxExtra = (maxDragPx - threshold).coerceAtLeast(1f)
                            val dampedExtra = maxExtra * (extra / (extra + maxExtra * 1.5f))
                            val sign = if (rawDragX >= 0f) 1f else -1f
                            sign * (threshold + dampedExtra)
                        }

                        if (lockedIsActive == null && kotlin.math.abs(damped) > 2f) {
                            lockedIsActive = currentPage.isActive
                        } else if (kotlin.math.abs(damped) <= 2f && !isConfirmingAction) {
                            lockedIsActive = null
                        }

                        offsetX.snapTo(damped)

                        val absDamped = kotlin.math.abs(damped)
                        if (!isThresholdArmed && absDamped >= threshold) {
                            isThresholdArmed = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (isThresholdArmed && absDamped < disarmThreshold) {
                            isThresholdArmed = false
                        }
                    }
                },
                orientation = Orientation.Horizontal,
                enabled = !isSelectionMode,
                onDragStarted = {
                    isDragging = true
                    returnAnimationJob?.cancel()
                    returnAnimationJob = null
                    isConfirmingAction = false
                    isThresholdArmed = kotlin.math.abs(offsetX.value) >= threshold
                    rawDragX = offsetX.value
                    coroutineScope.launch {
                        offsetX.stop()
                        confirmSpinDegrees.snapTo(0f)
                    }
                },
                onDragStopped = {
                    isDragging = false
                    val current = offsetX.value
                    val wasArmed = isThresholdArmed
                    isThresholdArmed = false

                    returnAnimationJob = coroutineScope.launch {
                        try {
                            if (wasArmed || current >= threshold || current <= -threshold) {
                                val isRight = current >= 0f
                                val sign = if (isRight) 1f else -1f
                                val followTarget = sign * (kotlin.math.abs(current) + followExtraPx).coerceAtMost(followMaxPx)

                                isConfirmingAction = true

                                if (isRight) {
                                    currentOnRefresh(currentPage)
                                    launch {
                                        confirmSpinDegrees.snapTo(0f)
                                        confirmSpinDegrees.animateTo(
                                            targetValue = 360f,
                                            animationSpec = tween(durationMillis = 480)
                                        )
                                    }
                                } else {
                                    currentOnToggleActive(currentPage)
                                }

                                offsetX.animateTo(
                                    targetValue = followTarget,
                                    animationSpec = tween(
                                        durationMillis = 400,
                                        easing = LinearOutSlowInEasing
                                    )
                                )
                                delay(160.milliseconds)

                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 230f)
                                )
                            } else {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 340f)
                                )
                            }
                        } finally {
                            if (!isDragging) {
                                lockedIsActive = null
                                isConfirmingAction = false
                                confirmSpinDegrees.snapTo(0f)
                            }
                        }
                    }
                }
            )
    ) {
        val currentOffset = offsetX.value
        val absOffset = kotlin.math.abs(currentOffset)
        val isSwipeRight = currentOffset > 0

        if (absOffset > 2f) {
            val isSiteActive = lockedIsActive ?: currentPage.isActive
            val progress = (absOffset / threshold).coerceIn(0f, 1f)
            val isArmed = isThresholdArmed || isConfirmingAction

            val accentColor = when {
                isSwipeRight -> MaterialTheme.colorScheme.primary
                isSiteActive -> MutateStatusColors.warning()
                else -> MutateStatusColors.active()
            }
            val armedIconTint = when {
                isSwipeRight -> MaterialTheme.colorScheme.onPrimary
                accentColor.luminance() > 0.5f -> Color(0xFF1A1C20)
                else -> Color.White
            }

            val circleContainerColor by animateColorAsState(
                targetValue = if (isArmed) {
                    accentColor
                } else {
                    accentColor.copy(alpha = if (isDark) 0.14f else 0.10f)
                },
                animationSpec = tween(durationMillis = 90),
                label = "swipeCircleContainerColor"
            )
            val circleIconTint by animateColorAsState(
                targetValue = if (isArmed) armedIconTint else accentColor,
                animationSpec = tween(durationMillis = 90),
                label = "swipeCircleIconTint"
            )

            val actionIcon = if (isSwipeRight) {
                Icons.Default.Refresh
            } else if (isSiteActive) {
                Icons.Outlined.PauseCircle
            } else {
                Icons.Outlined.PlayCircle
            }

            val actionDescription = if (isSwipeRight) {
                stringResource(R.string.site_refresh)
            } else if (isSiteActive) {
                stringResource(R.string.action_pause_tracking)
            } else {
                stringResource(R.string.action_resume_tracking)
            }

            val offsetDp = with(density) { absOffset.toDp() }
            val centerOffsetDp = (offsetDp / 2f).coerceIn(24.dp, 58.dp)
            val insetPx = with(density) { (centerOffsetDp - 21.dp).coerceAtLeast(8.dp).roundToPx() }
            val baseScale = if (isConfirmingAction) {
                1f
            } else {
                (0.68f + 0.32f * progress).coerceIn(0.68f, 1f)
            }
            val circleScale = baseScale * circlePulseScale.value
            val circleAlpha = if (isConfirmingAction) {
                (absOffset / (threshold * 0.45f)).coerceIn(0f, 1f)
            } else {
                (progress * 1.4f).coerceIn(0f, 1f)
            }

            Box(
                modifier = Modifier.matchParentSize()
            ) {
                Box(
                    modifier = Modifier
                        .align(if (isSwipeRight) Alignment.CenterStart else Alignment.CenterEnd)
                        .offset { IntOffset(x = if (isSwipeRight) insetPx else -insetPx, y = 0) }
                        .size(42.dp)
                        .graphicsLayer {
                            scaleX = circleScale
                            scaleY = circleScale
                            alpha = circleAlpha
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = circleContainerColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = actionDescription,
                                tint = circleIconTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        if (isSwipeRight) {
                                            rotationZ = if (isConfirmingAction) {
                                                180f + confirmSpinDegrees.value
                                            } else {
                                                180f * progress
                                            }
                                        }
                                    }
                            )
                        }
                    }

                    if (!isArmed) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 2.4.dp.toPx()
                            val arcInset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = accentColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(arcInset, arcInset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                topLeft = Offset(arcInset, arcInset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = currentOffset }
        ) {
            WebPageItem(
                page = page,
                isCurrentlyRefreshing = isCurrentlyRefreshing,
                isSelectionMode = isSelectionMode,
                isSelected = isSelected,
                isActiveDetail = isActiveDetail,
                ruleHealth = ruleHealth,
                shape = shape,
                onClick = {
                    if (!isDragging && !isConfirmingAction && offsetX.targetValue == 0f && offsetX.value == 0f) {
                        onClick()
                    }
                },
                onLongClick = {
                    if (!isDragging && !isConfirmingAction && offsetX.targetValue == 0f && offsetX.value == 0f) {
                        onLongClick()
                    }
                },
                onMenuClick = onMenuClick
            )
        }
    }
}

@Composable
private fun SearchTextHeaderButton(
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = stringResource(R.string.action_search_by_text)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isActiveOrPressed = isActive || isPressed
    val iconColor by animateColorAsState(
        targetValue = if (isActiveOrPressed) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "searchTextHeaderIconColor"
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (isActiveOrPressed) 1f else 0.85f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "searchTextHeaderIconAlpha"
    )

    MutateTooltipWrapper(
        tooltipText = label,
        placement = MutateTooltipPlacement.BELOW,
        modifier = modifier
    ) {
        IconButton(
            onClick = onClick,
            interactionSource = interactionSource,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier
                .size(38.dp)
                .semantics { contentDescription = label }
        ) {
            Canvas(
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer { alpha = iconAlpha }
            ) {
                val strokePx = 1.75.dp.toPx()
                val strokeStyle = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                val w = size.width
                val h = size.height

                val aLeftX = w * 0.19f
                val aRightX = w * 0.61f
                val aApexX = (aLeftX + aRightX) / 2f
                val aTopY = h * 0.25f
                val aBottomY = h * 0.75f

                val aPath = Path().apply {
                    moveTo(aLeftX, aBottomY)
                    lineTo(aApexX, aTopY)
                    lineTo(aRightX, aBottomY)
                }
                drawPath(path = aPath, color = iconColor, style = strokeStyle)

                val crossbarT = 0.68f
                val crossbarY = aTopY + (aBottomY - aTopY) * crossbarT
                val crossbarLeftX = aApexX - (aApexX - aLeftX) * crossbarT
                val crossbarRightX = aApexX + (aRightX - aApexX) * crossbarT
                drawLine(
                    color = iconColor,
                    start = Offset(crossbarLeftX, crossbarY),
                    end = Offset(crossbarRightX, crossbarY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )

                val cursorX = w * 0.81f
                drawLine(
                    color = iconColor,
                    start = Offset(cursorX, h * 0.19f),
                    end = Offset(cursorX, h * 0.81f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}