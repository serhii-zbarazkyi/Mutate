package com.serhiizbarazkyi.mutate.ui.screens

import android.app.Activity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import com.serhiizbarazkyi.mutate.MainActivity
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.VisualSelectorActivity
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageUiAction
import com.serhiizbarazkyi.mutate.WebPageUiEvent
import com.serhiizbarazkyi.mutate.WebPageViewModel
import com.serhiizbarazkyi.mutate.data.AddSiteDraftStore
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.ui.components.MutateFloatingIsland
import com.serhiizbarazkyi.mutate.ui.components.MutateVerticalFloatingIsland
import com.serhiizbarazkyi.mutate.ui.navigation.AppScreen
import com.serhiizbarazkyi.mutate.ui.theme.LocalInitialExplanationExpanded
import com.serhiizbarazkyi.mutate.ui.theme.LocalMutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.LocalRelativeTimeTick
import com.serhiizbarazkyi.mutate.ui.theme.MutateConfirmDialog
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarHost
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarState
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarVisuals
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

private val ALL_SETTINGS_SECTIONS = setOf("service", "notifications", "interface", "power", "security", "storage", "about")
private val ALL_SEARCH_SECTIONS = setOf("site", "organization", "schedule", "filters", "condition", "advanced")

@Stable
class WebPageTrackerState(
    initialScreen: AppScreen = AppScreen.SiteList,
    initialSettingsExpandedSections: Set<String> = emptySet(),
    initialAddSiteExpandedSections: Set<String> = emptySet(),
    initialSearchExpandedSections: Set<String> = emptySet(),
    initialSitesGroupOverrides: Map<String, Boolean> = emptyMap()
) {
    var currentScreen by mutableStateOf(initialScreen)
    var isPopNavigation by mutableStateOf(false)
    val backStack = mutableListOf<AppScreen>()
    var isSearchInputExpanded by mutableStateOf(false)
    var searchAutoFocusNonce by mutableIntStateOf(0)

    var settingsExpandedSections by mutableStateOf(initialSettingsExpandedSections)
    var addSiteExpandedSections by mutableStateOf(initialAddSiteExpandedSections)
    var searchExpandedSections by mutableStateOf(initialSearchExpandedSections)
    var sitesGroupOverrides by mutableStateOf(initialSitesGroupOverrides)

    var showBatchDeleteDialog by mutableStateOf(false)
    var showBatchEditDialog by mutableStateOf(false)

    var pageToDeleteId by mutableStateOf<Long?>(null)
    var pageToEditId by mutableStateOf<Long?>(null)
    var activeSiteDetailPageId by mutableStateOf<Long?>(null)
    var activeSiteDetailTab by mutableStateOf(SiteDetailTab.DIFF)
    var confirmClearHistoryPageId by mutableStateOf<Long?>(null)

    var showVisualPicker by mutableStateOf(false)
    var visualPickerTarget by mutableStateOf<String?>(null)
    var visualPickerResultTarget by mutableStateOf<String?>(null)
    var visualPickerResultSelector by mutableStateOf<String?>(null)

    var sharedAddUrl by mutableStateOf<String?>(null)
    var sharedAddTitle by mutableStateOf<String?>(null)
    var activeEditCategoryName by mutableStateOf<String?>(null)

    fun openSiteDetail(pageId: Long, tab: SiteDetailTab) {
        activeSiteDetailPageId = pageId
        activeSiteDetailTab = tab
    }

    fun switchSiteDetailTab(tab: SiteDetailTab) {
        if (activeSiteDetailTab == tab) return
        activeSiteDetailTab = tab
    }

    fun navigateTo(screen: AppScreen, onNavigateOut: () -> Unit) {
        if (screen == currentScreen) return
        isPopNavigation = false
        if (screen is AppScreen.SiteList) {
            backStack.clear()
        } else {
            backStack.remove(currentScreen)
            backStack.add(currentScreen)
            backStack.remove(screen)
        }
        currentScreen = screen
        if (screen !is AppScreen.Search) {
            isSearchInputExpanded = false
        }
        onNavigateOut()
    }

    fun popBack(onNavigateOut: () -> Unit): Boolean {
        if (backStack.isNotEmpty()) {
            isPopNavigation = true
            val previous = backStack.removeAt(backStack.size - 1)
            currentScreen = previous
            if (previous !is AppScreen.Search) {
                isSearchInputExpanded = false
            }
            onNavigateOut()
            return true
        } else if (currentScreen !is AppScreen.SiteList) {
            isPopNavigation = true
            currentScreen = AppScreen.SiteList
            isSearchInputExpanded = false
            onNavigateOut()
            return true
        }
        return false
    }

    fun toggleSettingsSection(sectionKey: String) {
        settingsExpandedSections = if (settingsExpandedSections.contains(sectionKey)) {
            settingsExpandedSections - sectionKey
        } else {
            settingsExpandedSections + sectionKey
        }
    }

    fun toggleAllSettingsSections(allKeys: Set<String>, expand: Boolean) {
        settingsExpandedSections = if (expand) allKeys else emptySet()
    }

    fun toggleAddSiteSection(sectionKey: String) {
        addSiteExpandedSections = if (addSiteExpandedSections.contains(sectionKey)) {
            addSiteExpandedSections - sectionKey
        } else {
            addSiteExpandedSections + sectionKey
        }
    }

    fun toggleAllAddSiteSections(allKeys: Set<String>, expand: Boolean) {
        addSiteExpandedSections = if (expand) allKeys else emptySet()
    }

    fun resetAddSiteSections(defaultExpanded: Boolean = false) {
        addSiteExpandedSections = if (defaultExpanded) SITE_FORM_ALL_SECTIONS else emptySet()
    }

    fun toggleSearchSection(sectionKey: String) {
        searchExpandedSections = if (searchExpandedSections.contains(sectionKey)) {
            searchExpandedSections - sectionKey
        } else {
            searchExpandedSections + sectionKey
        }
    }

    fun applyBlocksMode(mode: Int) {
        val expand = mode != 0
        settingsExpandedSections = if (expand) ALL_SETTINGS_SECTIONS else emptySet()
        addSiteExpandedSections = when {
            expand -> SITE_FORM_ALL_SECTIONS
            sharedAddUrl != null -> setOf("site")
            else -> emptySet()
        }
        searchExpandedSections = if (expand) ALL_SEARCH_SECTIONS else emptySet()
        sitesGroupOverrides = emptyMap()
    }

    fun toggleAllSearchSections(allKeys: Set<String>, expand: Boolean) {
        searchExpandedSections = if (expand) allKeys else emptySet()
    }

    fun dismissAllDialogsAndSheets() {
        activeSiteDetailPageId = null
        pageToEditId = null
        pageToDeleteId = null
        confirmClearHistoryPageId = null
        activeEditCategoryName = null
        showBatchEditDialog = false
        showBatchDeleteDialog = false
        showVisualPicker = false
    }

    fun toggleGroupCollapsed(category: String, isCollapsed: Boolean) {
        sitesGroupOverrides = sitesGroupOverrides + (category to !isCollapsed)
    }

    fun toggleAllGroupsCollapsed(categories: Set<String>, isCollapsed: Boolean) {
        sitesGroupOverrides = categories.associateWith { !isCollapsed }
    }

    companion object {
        private const val KEY_SCREEN = "key_nav_screen"
        private const val KEY_SETTINGS_SECTIONS = "key_settings_sections"
        private const val KEY_ADD_SITE_SECTIONS = "key_add_site_sections"
        private const val KEY_SEARCH_SECTIONS = "key_search_sections"
        private const val KEY_SITES_EXPANDED_OVERRIDES = "key_sites_expanded_overrides"
        private const val KEY_SITES_COLLAPSED_OVERRIDES = "key_sites_collapsed_overrides"
        private const val KEY_DETAIL_PAGE_ID = "key_dialog_detail_id"
        private const val KEY_DETAIL_TAB = "key_dialog_detail_tab"
        private const val KEY_EDIT_PAGE_ID = "key_dialog_edit_id"
        private const val KEY_DELETE_PAGE_ID = "key_dialog_delete_id"
        private const val KEY_CLEAR_HISTORY_ID = "key_dialog_clear_id"
        private const val KEY_EDIT_CATEGORY = "key_dialog_category"
        private const val KEY_BATCH_DELETE = "key_dialog_batch_delete"
        private const val KEY_BATCH_EDIT = "key_dialog_batch_edit"
        private const val KEY_PICKER_SHOW = "key_picker_show"
        private const val KEY_PICKER_TARGET = "key_picker_target"
        private const val KEY_PICKER_RES_TARGET = "key_picker_res_target"
        private const val KEY_PICKER_RES_SELECTOR = "key_picker_res_selector"
        private const val KEY_SEARCH_INPUT_EXPANDED = "key_search_input_expanded"

        val Saver = mapSaver(
            save = { state ->
                val expandedOverrides = state.sitesGroupOverrides.filterValues { it }.keys
                val collapsedOverrides = state.sitesGroupOverrides.filterValues { !it }.keys
                mapOf(
                    KEY_SCREEN to when (state.currentScreen) {
                        is AppScreen.SiteList -> "SiteList"
                        is AppScreen.Search -> "Search"
                        is AppScreen.AddSite -> "AddSite"
                        is AppScreen.Settings -> "Settings"
                    },
                    KEY_SETTINGS_SECTIONS to ArrayList(state.settingsExpandedSections),
                    KEY_ADD_SITE_SECTIONS to ArrayList(state.addSiteExpandedSections),
                    KEY_SEARCH_SECTIONS to ArrayList(state.searchExpandedSections),
                    KEY_SITES_EXPANDED_OVERRIDES to ArrayList(expandedOverrides),
                    KEY_SITES_COLLAPSED_OVERRIDES to ArrayList(collapsedOverrides),
                    KEY_DETAIL_PAGE_ID to state.activeSiteDetailPageId,
                    KEY_DETAIL_TAB to state.activeSiteDetailTab.name,
                    KEY_EDIT_PAGE_ID to state.pageToEditId,
                    KEY_DELETE_PAGE_ID to state.pageToDeleteId,
                    KEY_CLEAR_HISTORY_ID to state.confirmClearHistoryPageId,
                    KEY_EDIT_CATEGORY to state.activeEditCategoryName,
                    KEY_BATCH_DELETE to state.showBatchDeleteDialog,
                    KEY_BATCH_EDIT to state.showBatchEditDialog,
                    KEY_PICKER_SHOW to state.showVisualPicker,
                    KEY_PICKER_TARGET to state.visualPickerTarget,
                    KEY_PICKER_RES_TARGET to state.visualPickerResultTarget,
                    KEY_PICKER_RES_SELECTOR to state.visualPickerResultSelector,
                    KEY_SEARCH_INPUT_EXPANDED to state.isSearchInputExpanded
                )
            },
            restore = { map ->
                val screen = when (map[KEY_SCREEN] as? String) {
                    "Search" -> AppScreen.Search
                    "AddSite" -> AppScreen.AddSite
                    "Settings" -> AppScreen.Settings
                    else -> AppScreen.SiteList
                }
                val settingsSections = (map[KEY_SETTINGS_SECTIONS] as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                val addSiteSections = (map[KEY_ADD_SITE_SECTIONS] as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                val searchSections = (map[KEY_SEARCH_SECTIONS] as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                val expandedOverrides = (map[KEY_SITES_EXPANDED_OVERRIDES] as? List<*>)?.filterIsInstance<String>().orEmpty()
                val collapsedOverrides = (map[KEY_SITES_COLLAPSED_OVERRIDES] as? List<*>)?.filterIsInstance<String>().orEmpty()
                val restoredOverrides = buildMap {
                    expandedOverrides.forEach { put(it, true) }
                    collapsedOverrides.forEach { put(it, false) }
                }

                WebPageTrackerState(
                    initialScreen = screen,
                    initialSettingsExpandedSections = settingsSections,
                    initialAddSiteExpandedSections = addSiteSections,
                    initialSearchExpandedSections = searchSections,
                    initialSitesGroupOverrides = restoredOverrides
                ).apply {
                    activeSiteDetailPageId = map[KEY_DETAIL_PAGE_ID] as? Long
                    activeSiteDetailTab = (map[KEY_DETAIL_TAB] as? String)
                        ?.let { runCatching { SiteDetailTab.valueOf(it) }.getOrNull() }
                        ?: SiteDetailTab.DIFF
                    pageToEditId = map[KEY_EDIT_PAGE_ID] as? Long
                    pageToDeleteId = map[KEY_DELETE_PAGE_ID] as? Long
                    confirmClearHistoryPageId = map[KEY_CLEAR_HISTORY_ID] as? Long
                    activeEditCategoryName = map[KEY_EDIT_CATEGORY] as? String
                    showBatchDeleteDialog = map[KEY_BATCH_DELETE] as? Boolean ?: false
                    showBatchEditDialog = map[KEY_BATCH_EDIT] as? Boolean ?: false
                    showVisualPicker = map[KEY_PICKER_SHOW] as? Boolean ?: false
                    visualPickerTarget = map[KEY_PICKER_TARGET] as? String
                    visualPickerResultTarget = map[KEY_PICKER_RES_TARGET] as? String
                    visualPickerResultSelector = map[KEY_PICKER_RES_SELECTOR] as? String
                    isSearchInputExpanded = map[KEY_SEARCH_INPUT_EXPANDED] as? Boolean ?: false
                }
            }
        )
    }
}

@Composable
fun rememberWebPageTrackerState(
    initialScreen: AppScreen = AppScreen.SiteList,
    initialBlocksMode: Int = 1,
    initialSharedUrl: String? = null
): WebPageTrackerState {
    return rememberSaveable(saver = WebPageTrackerState.Saver) {
        val isExpanded = initialBlocksMode != 0
        val isShared = !initialSharedUrl.isNullOrBlank()
        val effectiveScreen = if (isShared) AppScreen.AddSite else initialScreen
        val addSiteSections = when {
            isExpanded -> SITE_FORM_ALL_SECTIONS
            isShared -> setOf("site")
            else -> emptySet()
        }
        WebPageTrackerState(
            initialScreen = effectiveScreen,
            initialSettingsExpandedSections = if (isExpanded) ALL_SETTINGS_SECTIONS else emptySet(),
            initialAddSiteExpandedSections = addSiteSections,
            initialSearchExpandedSections = if (isExpanded) ALL_SEARCH_SECTIONS else emptySet()
        ).apply {
            if (isShared) {
                sharedAddUrl = initialSharedUrl
            }
        }
    }
}

@Composable
fun WebPageTrackerScreen(
    viewModel: WebPageViewModel = viewModel(),
    isContentUnlocked: Boolean = true,
    initialTargetPageId: Long? = null,
    initialSharedUrl: String? = null,
    initialSharedTitle: String? = null,
    initialOpenHome: Boolean = false,
    initialScreen: AppScreen = AppScreen.SiteList,
    initialUserPreferences: UserPreferences = UserPreferences(),
    onConsumedIntentNavigation: () -> Unit = {},
    onThemeChanged: (Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val userPreferences by viewModel.userPreferencesFlow.collectAsState(initial = initialUserPreferences)

    val activityContext = LocalContext.current
    val appContext = activityContext.applicationContext
    val coroutineScope = rememberCoroutineScope()
    val effectiveInitialScreen = if (!initialSharedUrl.isNullOrBlank()) AppScreen.AddSite else initialScreen
    val state = rememberWebPageTrackerState(
        initialScreen = effectiveInitialScreen,
        initialBlocksMode = userPreferences.appBlocksMode,
        initialSharedUrl = initialSharedUrl
    )

    var hasAddSiteUnsavedChanges by remember { mutableStateOf(false) }
    var addFormResetTrigger by remember { mutableIntStateOf(0) }
    var pendingTabNavigation by rememberSaveable { mutableStateOf<Int?>(null) }
    var hasEditSiteUnsavedChanges by remember { mutableStateOf(false) }
    var hasEditGroupUnsavedChanges by remember { mutableStateOf(false) }
    var hasBatchEditUnsavedChanges by remember { mutableStateOf(false) }

    var pendingExternalTargetPageId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingExternalSharedUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExternalSharedTitle by rememberSaveable { mutableStateOf<String?>(null) }
    val hasPendingExternalNavigation = pendingExternalTargetPageId != null || pendingExternalSharedUrl != null

    LaunchedEffect(state.pageToEditId) {
        if (state.pageToEditId == null) hasEditSiteUnsavedChanges = false
    }
    LaunchedEffect(state.activeEditCategoryName) {
        if (state.activeEditCategoryName == null) hasEditGroupUnsavedChanges = false
    }
    LaunchedEffect(state.showBatchEditDialog) {
        if (!state.showBatchEditDialog) hasBatchEditUnsavedChanges = false
    }

    var lastSyncedBlocksMode by rememberSaveable { mutableIntStateOf(userPreferences.appBlocksMode) }
    LaunchedEffect(userPreferences.appBlocksMode) {
        if (lastSyncedBlocksMode != userPreferences.appBlocksMode) {
            lastSyncedBlocksMode = userPreferences.appBlocksMode
            state.applyBlocksMode(userPreferences.appBlocksMode)
        }
    }

    val defaultSitesExpanded = userPreferences.appBlocksMode != 0
    val effectiveSitesExpandedGroups = remember(
        uiState.groupedPages.keys,
        state.sitesGroupOverrides,
        defaultSitesExpanded
    ) {
        uiState.groupedPages.keys.filterTo(HashSet()) { category ->
            state.sitesGroupOverrides[category] ?: defaultSitesExpanded
        }
    }

    var pendingImportEncryptedUri by rememberSaveable { mutableStateOf<android.net.Uri?>(null) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.checkAndImportBackup(it) { encryptedUri ->
                pendingImportEncryptedUri = encryptedUri
            }
        }
    }

    val visualPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        state.showVisualPicker = false
        if (result.resultCode == Activity.RESULT_OK) {
            val selector = result.data?.getStringExtra(VisualSelectorActivity.EXTRA_SELECTED_SELECTOR)
            if (!selector.isNullOrBlank()) {
                state.visualPickerResultTarget = state.visualPickerTarget
                state.visualPickerResultSelector = selector
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var activeModalSheetCount by remember { mutableIntStateOf(0) }

    val actionUndoLabel = stringResource(R.string.action_undo)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel.uiEvents, lifecycleOwner) {
        var activeSnackbarJob: Job? = null
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val activeScope = this
            viewModel.uiEvents.collect { event ->
                activeSnackbarJob?.cancel()
                snackbarHostState.currentSnackbarData?.dismiss()

                val actionLabel = when (event.action) {
                    is WebPageUiAction.UndoToggleActive -> actionUndoLabel
                    null -> null
                }

                activeSnackbarJob = activeScope.launch {
                    val result = snackbarHostState.showSnackbar(
                        MutateSnackbarVisuals(
                            message = event.message,
                            title = event.title,
                            actionLabel = actionLabel,
                            duration = if (event is WebPageUiEvent.Error ||
                                event.tone == MutateSnackbarTone.ERROR ||
                                actionLabel != null
                            ) {
                                SnackbarDuration.Long
                            } else {
                                SnackbarDuration.Short
                            },
                            tone = event.tone
                        )
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        event.action?.let { viewModel.handleUiAction(it) }
                    }
                }
            }
        }
    }

    var currentHour by remember { mutableIntStateOf(LocalDateTime.now().hour) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        currentHour = LocalDateTime.now().hour
    }

    LaunchedEffect(userPreferences.quietHoursEnabled) {
        if (!userPreferences.quietHoursEnabled) return@LaunchedEffect
        while (true) {
            val now = LocalDateTime.now()
            currentHour = now.hour
            val nextHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
            val millisUntilNextHour = Duration.between(now, nextHour).toMillis().coerceAtLeast(1_000L)
            delay(millisUntilNextHour.milliseconds)
        }
    }

    val isSleepModeActiveNow = remember(
        userPreferences.quietHoursEnabled,
        userPreferences.quietStartHour,
        userPreferences.quietEndHour,
        currentHour
    ) {
        userPreferences.isQuietHoursActive(currentHour)
    }

    val allSitesScrollState = rememberScrollState()
    val searchScrollState = rememberScrollState()
    val addSiteScrollState = rememberScrollState()
    val settingsScrollState = rememberScrollState()

    var previousScreen by remember { mutableStateOf(state.currentScreen) }
    LaunchedEffect(state.currentScreen) {
        val prev = previousScreen
        previousScreen = state.currentScreen
        if (prev is AppScreen.Search && state.currentScreen !is AppScreen.Search) {
            // Defer search cleanup until after the exit fade finishes to avoid mid-transition flicker
            delay(170.milliseconds)
            viewModel.resetSearchAndFilters()
            searchScrollState.scrollTo(0)
        }
    }

    val existingCategories = remember(uiState.pages) {
        uiState.pages
            .map { it.category.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(java.util.Locale.ROOT) }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val windowSizeClass = adaptiveInfo.windowSizeClass
    val isWidthAtLeastMedium = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isWidthExpanded = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
    val isCompactHeight = !windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
    val isTwoPaneMode = isWidthExpanded && !isCompactHeight
    val showDetailPane = isTwoPaneMode && (state.currentScreen is AppScreen.SiteList || state.currentScreen is AppScreen.Search)
    val adaptiveLayoutType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
    val useBottomFloatingIsland = !isWidthAtLeastMedium && (
            adaptiveLayoutType == NavigationSuiteType.ShortNavigationBarCompact ||
                    adaptiveLayoutType == NavigationSuiteType.ShortNavigationBarMedium ||
                    adaptiveLayoutType == NavigationSuiteType.NavigationBar
            )

    val defaultVisualPickerTitle = stringResource(R.string.label_select_element)
    val isSelectionMode = uiState.selectedPageIds.isNotEmpty()

    var backGestureProgress by remember { mutableFloatStateOf(0f) }

    val canCloseEmbeddedDetail = showDetailPane && state.activeSiteDetailPageId != null
    val isEditScreenOpen = state.pageToEditId != null && uiState.pages.any { it.id == state.pageToEditId }
    val canHandleBack = isSelectionMode || canCloseEmbeddedDetail || uiState.selectedSearchFilters.isNotEmpty() ||
            uiState.selectedCategoryFilters.isNotEmpty() ||
            (state.currentScreen is AppScreen.Search && uiState.searchQuery.isNotEmpty()) ||
            state.currentScreen !is AppScreen.SiteList

    PredictiveBackHandler(enabled = isContentUnlocked && canHandleBack && !state.showVisualPicker && !isEditScreenOpen) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                backGestureProgress = backEvent.progress
            }
            when {
                isSelectionMode -> viewModel.clearSelection()
                canCloseEmbeddedDetail -> state.activeSiteDetailPageId = null
                uiState.selectedSearchFilters.isNotEmpty() || uiState.selectedCategoryFilters.isNotEmpty() -> viewModel.clearAllSearchFilters()
                state.currentScreen is AppScreen.Search && uiState.searchQuery.isNotEmpty() -> viewModel.updateSearchQuery("")
                else -> state.popBack {
                    viewModel.clearSelection()
                }
            }
        } catch (_: CancellationException) {
        } finally {
            backGestureProgress = 0f
        }
    }

    LaunchedEffect(isContentUnlocked, initialTargetPageId, initialSharedUrl, initialSharedTitle, initialOpenHome) {
        if (!isContentUnlocked) return@LaunchedEffect
        val hasIncomingNavigation = !initialSharedUrl.isNullOrBlank() ||
                initialTargetPageId != null ||
                initialOpenHome
        if (!hasIncomingNavigation) return@LaunchedEffect

        // Wait one composition pass when any form/dialog is open so child LaunchedEffects
        // report their unsaved-changes state after biometric unlock or recreation.
        val isAnyFormOrDialogOpen = state.currentScreen is AppScreen.AddSite ||
                state.pageToEditId != null ||
                state.activeEditCategoryName != null ||
                state.showBatchEditDialog
        if (isAnyFormOrDialogOpen) {
            yield()
        }

        val hasModalUnsavedChanges =
            (state.pageToEditId != null && hasEditSiteUnsavedChanges) ||
                    (state.activeEditCategoryName != null && hasEditGroupUnsavedChanges) ||
                    (state.showBatchEditDialog && hasBatchEditUnsavedChanges)
        val hasAddUnsavedChangesNow =
            state.currentScreen is AppScreen.AddSite && hasAddSiteUnsavedChanges
        val hasAnyUnsavedNow = hasModalUnsavedChanges || hasAddUnsavedChangesNow

        if (!initialSharedUrl.isNullOrBlank()) {
            if (hasModalUnsavedChanges) {
                pendingExternalTargetPageId = null
                pendingExternalSharedUrl = initialSharedUrl
                pendingExternalSharedTitle = initialSharedTitle
                onConsumedIntentNavigation()
            } else {
                pendingTabNavigation = null
                pendingImportEncryptedUri = null
                state.dismissAllDialogsAndSheets()
                state.sharedAddUrl = initialSharedUrl
                state.sharedAddTitle = initialSharedTitle
                state.navigateTo(AppScreen.AddSite) {
                    viewModel.clearSelection()
                }
                state.addSiteExpandedSections += "site"
                addSiteScrollState.scrollTo(0)
                onConsumedIntentNavigation()
            }
        } else if (initialTargetPageId != null) {
            if (hasAnyUnsavedNow) {
                pendingExternalSharedUrl = null
                pendingExternalSharedTitle = null
                pendingExternalTargetPageId = initialTargetPageId
                onConsumedIntentNavigation()
            } else {
                pendingTabNavigation = null
                pendingImportEncryptedUri = null
                state.dismissAllDialogsAndSheets()
                state.navigateTo(AppScreen.SiteList) {
                    viewModel.clearSelection()
                }
                state.openSiteDetail(initialTargetPageId, SiteDetailTab.DIFF)
                onConsumedIntentNavigation()
            }
        } else if (initialOpenHome) {
            if (!hasAnyUnsavedNow) {
                pendingTabNavigation = null
                pendingImportEncryptedUri = null
                state.dismissAllDialogsAndSheets()
                if (state.currentScreen !is AppScreen.SiteList) {
                    state.navigateTo(AppScreen.SiteList) {
                        viewModel.clearSelection()
                    }
                }
            }
            onConsumedIntentNavigation()
        }
    }

    val activeTabIndex = when (state.currentScreen) {
        is AppScreen.SiteList -> 0
        is AppScreen.Search -> 1
        is AppScreen.AddSite -> 2
        is AppScreen.Settings -> 3
    }

    val density = LocalDensity.current
    val activeScrollState = when (state.currentScreen) {
        is AppScreen.SiteList -> allSitesScrollState
        is AppScreen.Search -> searchScrollState
        is AppScreen.AddSite -> addSiteScrollState
        is AppScreen.Settings -> settingsScrollState
    }
    val isScrollAutoHidden = com.serhiizbarazkyi.mutate.ui.theme.rememberScrollAutoHideState(
        scrollState = activeScrollState,
        enabled = true,
        forceVisible = isSelectionMode,
        resetKey = state.currentScreen
    )

    val isDockTargetHidden = useBottomFloatingIsland && isScrollAutoHidden && !isSelectionMode
    val dockHideProgress by animateFloatAsState(
        targetValue = if (isDockTargetHidden) 1f else 0f,
        animationSpec = if (isDockTargetHidden) {
            MaterialTheme.motionScheme.fastSpatialSpec()
        } else {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        },
        label = "floatingIslandScrollHideProgress"
    )
    var dockHeightPx by remember { mutableFloatStateOf(0f) }
    val dockShadowMarginPx = with(density) { 24.dp.toPx() }

    fun performTabNavigation(tabIndex: Int) {
        val targetScreen = when (tabIndex) {
            0 -> AppScreen.SiteList
            1 -> AppScreen.Search
            2 -> AppScreen.AddSite
            else -> AppScreen.Settings
        }
        if (state.currentScreen == targetScreen) {
            coroutineScope.launch {
                when (tabIndex) {
                    0 -> allSitesScrollState.animateScrollTo(0)
                    1 -> searchScrollState.animateScrollTo(0)
                    2 -> addSiteScrollState.animateScrollTo(0)
                    3 -> settingsScrollState.animateScrollTo(0)
                }
            }
        } else {
            state.navigateTo(targetScreen) {
                viewModel.clearSelection()
            }
        }
    }

    val onNavTabClick: (Int) -> Unit = { tabIndex ->
        if (state.currentScreen is AppScreen.AddSite && tabIndex != 2 && hasAddSiteUnsavedChanges) {
            pendingTabNavigation = tabIndex
        } else {
            performTabNavigation(tabIndex)
        }
    }

    var relativeTimeTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycleOwner, isContentUnlocked) {
        if (!isContentUnlocked) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val nowMs = System.currentTimeMillis()
                relativeTimeTick = nowMs
                val delayMs = 30_000L - (nowMs % 30_000L) + 50L
                delay(delayMs.milliseconds)
            }
        }
    }

    val mutateSnackbarState = remember(snackbarHostState, coroutineScope) {
        MutateSnackbarState(
            hostState = snackbarHostState,
            scope = coroutineScope,
            onOverlaySheetVisibilityChanged = { visible ->
                activeModalSheetCount = (activeModalSheetCount + if (visible) 1 else -1).coerceAtLeast(0)
            }
        )
    }

    CompositionLocalProvider(
        LocalInitialExplanationExpanded provides (userPreferences.appBlocksMode == 2),
        LocalMutateSnackbarState provides mutateSnackbarState,
        LocalRelativeTimeTick provides relativeTimeTick
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (!useBottomFloatingIsland) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
                                )
                        ) {
                            MutateVerticalFloatingIsland(
                                currentScreen = state.currentScreen,
                                onReselectTab = onNavTabClick,
                                onTabSelected = onNavTabClick
                            )
                        }
                    }

                    val contentHorizontalInsets = WindowInsets.safeDrawing.only(
                        if (useBottomFloatingIsland) WindowInsetsSides.Horizontal else WindowInsetsSides.End
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (!useBottomFloatingIsland) {
                                    Modifier.consumeWindowInsets(
                                        WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .windowInsetsPadding(contentHorizontalInsets)
                    ) {
                        Scaffold(
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                val motionScheme = MaterialTheme.motionScheme
                                AnimatedContent(
                                    targetState = isSelectionMode,
                                    transitionSpec = {
                                        (fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                                                scaleIn(initialScale = 0.94f, animationSpec = motionScheme.fastSpatialSpec()))
                                            .togetherWith(
                                                fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                                                        scaleOut(targetScale = 0.94f, animationSpec = motionScheme.fastEffectsSpec())
                                            )
                                    },
                                    label = "bottomBarIslandTransition"
                                ) { selectionActive ->
                                    if (selectionActive) {
                                        BatchSelectionFloatingToolbar(
                                            allPages = uiState.pages,
                                            processedPages = uiState.processedPages,
                                            selectedPageIds = uiState.selectedPageIds,
                                            onClearSelection = { viewModel.clearSelection() },
                                            onSelectAll = { viewModel.selectAllPages(it) },
                                            onRefreshSelected = { viewModel.refreshSelectedPages(it) },
                                            onToggleActive = { ids, active -> viewModel.toggleMultiplePagesActive(ids, active) },
                                            onEdit = { state.showBatchEditDialog = true },
                                            onDelete = { state.showBatchDeleteDialog = true }
                                        )
                                    } else if (useBottomFloatingIsland) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onSizeChanged { dockHeightPx = it.height.toFloat() }
                                                .graphicsLayer {
                                                    val hideDistance = if (dockHeightPx > 0f) {
                                                        dockHeightPx + dockShadowMarginPx
                                                    } else {
                                                        0f
                                                    }
                                                    translationY = dockHideProgress * hideDistance
                                                }
                                                .navigationBarsPadding()
                                        ) {
                                            MutateFloatingIsland(
                                                currentScreen = state.currentScreen,
                                                onReselectTab = onNavTabClick,
                                                onTabSelected = onNavTabClick
                                            )
                                        }
                                    }
                                }
                            }
                        ) { paddingValues ->
                            val currentStatusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                            var stableStatusBarPadding by remember { mutableStateOf(currentStatusBarPadding) }
                            if (currentStatusBarPadding > 0.dp) {
                                stableStatusBarPadding = currentStatusBarPadding
                            }
                            val statusBarPadding = if (currentStatusBarPadding > 0.dp) currentStatusBarPadding else stableStatusBarPadding
                            val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            val bottomIslandPadding = maxOf(paddingValues.calculateBottomPadding(), navBarBottomPadding) +
                                    if (useBottomFloatingIsland) 12.dp else 20.dp

                            val saveableStateHolder = rememberSaveableStateHolder()

                            val predictiveScale = 1f - (backGestureProgress * 0.08f)
                            val predictiveCornerRadius = (backGestureProgress * 28).dp
                            val fragmentIgnoredMsg = stringResource(R.string.toast_fragment_ignored)
                            val detailPageId = state.activeSiteDetailPageId
                            val detailPage = remember(detailPageId, uiState.pages) {
                                uiState.pages.find { it.id == detailPageId }
                            }

                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(if (showDetailPane) 0.45f else 1f)
                                        .fillMaxHeight()
                                        .graphicsLayer {
                                            if (!canCloseEmbeddedDetail) {
                                                scaleX = predictiveScale
                                                scaleY = predictiveScale
                                            }
                                        }
                                        .clip(RoundedCornerShape(if (!canCloseEmbeddedDetail) predictiveCornerRadius else 0.dp))
                                ) {
                                    val motionScheme = MaterialTheme.motionScheme
                                    val focusManager = LocalFocusManager.current
                                    val enterSlidePx = with(density) { 8.dp.toPx() }
                                    var visitedTabs by remember { mutableStateOf(setOf(activeTabIndex)) }
                                    val tabsToCompose = remember(visitedTabs, activeTabIndex) {
                                        visitedTabs + activeTabIndex
                                    }
                                    var hasCompletedInitialComposition by remember { mutableStateOf(false) }

                                    LaunchedEffect(Unit) {
                                        hasCompletedInitialComposition = true
                                    }

                                    LaunchedEffect(activeTabIndex) {
                                        visitedTabs = visitedTabs + activeTabIndex
                                        focusManager.clearFocus(force = true)
                                    }

                                    Box(modifier = Modifier.fillMaxSize()) {
                                        tabsToCompose.forEach { tabIndex ->
                                            key(tabIndex) {
                                                val isTabActive = tabIndex == activeTabIndex
                                                val startVisible = remember { !hasCompletedInitialComposition && isTabActive }
                                                val tabAlpha = remember { Animatable(if (startVisible) 1f else 0f) }
                                                val tabOffsetY = remember { Animatable(if (startVisible) 0f else enterSlidePx) }
                                                var isInitialColdFrame by remember { mutableStateOf(startVisible) }

                                                LaunchedEffect(isTabActive) {
                                                    if (isInitialColdFrame && isTabActive) {
                                                        isInitialColdFrame = false
                                                        return@LaunchedEffect
                                                    }
                                                    isInitialColdFrame = false

                                                    if (isTabActive) {
                                                        tabOffsetY.snapTo(enterSlidePx * (1f - tabAlpha.value))
                                                        coroutineScope {
                                                            launch {
                                                                tabAlpha.animateTo(1f, motionScheme.defaultEffectsSpec())
                                                            }
                                                            launch {
                                                                tabOffsetY.animateTo(0f, motionScheme.defaultSpatialSpec())
                                                            }
                                                        }
                                                    } else {
                                                        tabAlpha.animateTo(0f, motionScheme.fastEffectsSpec())
                                                    }
                                                }

                                                val isTabHidden by remember(isTabActive) {
                                                    derivedStateOf { !isTabActive && tabAlpha.value <= 0.001f }
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .zIndex(if (isTabActive) 1f else 0f)
                                                        .layout { measurable, constraints ->
                                                            if (isTabHidden) {
                                                                // Keep the tab warm in memory without measuring or drawing while hidden
                                                                layout(constraints.maxWidth, constraints.maxHeight) {}
                                                            } else {
                                                                val placeable = measurable.measure(constraints)
                                                                layout(placeable.width, placeable.height) {
                                                                    placeable.placeRelative(0, 0)
                                                                }
                                                            }
                                                        }
                                                        .graphicsLayer {
                                                            val currentAlpha = tabAlpha.value
                                                            alpha = currentAlpha
                                                            translationY = if (isTabActive) tabOffsetY.value else 0f
                                                            compositingStrategy = if (currentAlpha < 0.999f) {
                                                                CompositingStrategy.Offscreen
                                                            } else {
                                                                CompositingStrategy.Auto
                                                            }
                                                        }
                                                ) {
                                                    saveableStateHolder.SaveableStateProvider(tabIndex) {
                                                        when (tabIndex) {
                                                            2 -> {
                                                                AddWebPageForm(
                                                                    scrollState = addSiteScrollState,
                                                                    statusBarPadding = statusBarPadding,
                                                                    bottomIslandPadding = bottomIslandPadding,
                                                                    existingCategories = existingCategories,
                                                                    expandedSections = state.addSiteExpandedSections,
                                                                    onToggleSection = { sectionKey -> state.toggleAddSiteSection(sectionKey) },
                                                                    onToggleAllSections = { allKeys, expand -> state.toggleAllAddSiteSections(allKeys, expand) },
                                                                    isActive = isContentUnlocked && isTabActive && pendingTabNavigation == null && !hasPendingExternalNavigation && !state.showVisualPicker,
                                                                    isTabVisible = isTabActive,
                                                                    initialUrl = state.sharedAddUrl.orEmpty(),
                                                                    initialName = state.sharedAddTitle.orEmpty(),
                                                                    masterMonitoringEnabled = userPreferences.masterMonitoringEnabled,
                                                                    isSleepModeActiveNow = isSleepModeActiveNow,
                                                                    quietHoursEndHour = userPreferences.quietEndHour,
                                                                    onlyWifiEnabled = userPreferences.onlyWifiEnabled,
                                                                    isVisualPickerOpen = state.showVisualPicker,
                                                                    resetTrigger = addFormResetTrigger,
                                                                    onRestoreExpandedSections = { restored ->
                                                                        state.addSiteExpandedSections += restored
                                                                    },
                                                                    onHasUnsavedChanges = { hasAddSiteUnsavedChanges = it },
                                                                    pendingPickedTarget = state.visualPickerResultTarget,
                                                                    pendingPickedSelector = state.visualPickerResultSelector,
                                                                    onConsumePickedSelector = {
                                                                        state.visualPickerResultTarget = null
                                                                        state.visualPickerResultSelector = null
                                                                    },
                                                                    onSubmit = { draft ->
                                                                        viewModel.addWebPage(draft)
                                                                        state.sharedAddUrl = null
                                                                        state.sharedAddTitle = null
                                                                        hasAddSiteUnsavedChanges = false
                                                                        state.resetAddSiteSections(userPreferences.appBlocksMode != 0)
                                                                        coroutineScope.launch { addSiteScrollState.scrollTo(0) }
                                                                    },
                                                                    onNavigateBack = {
                                                                        state.sharedAddUrl = null
                                                                        state.sharedAddTitle = null
                                                                        hasAddSiteUnsavedChanges = false
                                                                        state.resetAddSiteSections(userPreferences.appBlocksMode != 0)
                                                                        coroutineScope.launch { addSiteScrollState.scrollTo(0) }
                                                                        state.popBack {
                                                                            viewModel.clearSelection()
                                                                        }
                                                                    },
                                                                    onConsumeSharedIntent = {
                                                                        state.sharedAddUrl = null
                                                                        state.sharedAddTitle = null
                                                                    },
                                                                    onRequestVisualPicker = { targetKey, request ->
                                                                        val resolvedRequest = request.copy(
                                                                            title = request.title.ifBlank { defaultVisualPickerTitle }
                                                                        )
                                                                        state.visualPickerTarget = targetKey
                                                                        state.showVisualPicker = true
                                                                        MainActivity.ignoreNextAutoLock = true
                                                                        visualPickerLauncher.launch(
                                                                            VisualSelectorActivity.createIntent(
                                                                                context = activityContext,
                                                                                request = resolvedRequest,
                                                                                themeMode = userPreferences.appThemeMode,
                                                                                biometricEnabled = userPreferences.biometricLockEnabled,
                                                                                screenProtectionEnabled = userPreferences.screenProtectionEnabled
                                                                            )
                                                                        )
                                                                    }
                                                                )
                                                            }

                                                            3 -> {
                                                                SettingsScreenContent(
                                                                    scrollState = settingsScrollState,
                                                                    statusBarPadding = statusBarPadding,
                                                                    bottomIslandPadding = bottomIslandPadding,
                                                                    userPreferences = userPreferences,
                                                                    expandedSections = state.settingsExpandedSections,
                                                                    onToggleSection = { sectionKey -> state.toggleSettingsSection(sectionKey) },
                                                                    onToggleAllSections = { allKeys, expand -> state.toggleAllSettingsSections(allKeys, expand) },
                                                                    isTabVisible = isTabActive,
                                                                    isSleepModeActiveNow = isSleepModeActiveNow,
                                                                    onUpdateMasterEnabled = { viewModel.updateMasterEnabled(it) },
                                                                    onUpdateOnlyWifi = { viewModel.updateOnlyWifi(it) },
                                                                    onUpdateBatteryNotLow = { viewModel.updateBatteryNotLow(it) },
                                                                    onUpdateQuietEnabled = { viewModel.updateQuietEnabled(it) },
                                                                    onUpdateQuietHours = { start, end ->
                                                                        viewModel.updateQuietStartHour(start)
                                                                        viewModel.updateQuietEndHour(end)
                                                                    },
                                                                    onUpdateRetentionDays = { viewModel.updateRetentionDays(it) },
                                                                    onUpdateTheme = { mode ->
                                                                        viewModel.updateAppThemeMode(mode)
                                                                        onThemeChanged(mode)
                                                                    },
                                                                    onUpdateSortMode = { viewModel.updateAppSortMode(it) },
                                                                    onUpdateAppBlocksMode = { mode ->
                                                                        viewModel.updateAppBlocksMode(mode)
                                                                        lastSyncedBlocksMode = mode
                                                                        state.applyBlocksMode(mode)
                                                                    },
                                                                    onUpdateWidgetBackgroundMode = { mode ->
                                                                        viewModel.updateWidgetBackgroundMode(mode)
                                                                    },
                                                                    onUpdateBiometricLock = { viewModel.updateBiometricLock(it) },
                                                                    onUpdateScreenProtection = { viewModel.updateScreenProtection(it) },
                                                                    onUpdateAutoBackupEnabled = { viewModel.updateAutoBackupEnabled(it) },
                                                                    onUpdateAutoBackupInterval = { viewModel.updateAutoBackupIntervalDays(it) },
                                                                    onUpdateAutoBackupSecurity = { enabled, password ->
                                                                        viewModel.updateAutoBackupSecurity(enabled, password)
                                                                    },
                                                                    onUpdateExportSecurity = { enabled, password ->
                                                                        viewModel.updateExportSecurity(enabled, password)
                                                                    },
                                                                    onUpdateDeviceNotificationsEnabled = { viewModel.updateDeviceNotificationsEnabled(it) },
                                                                    onUpdateTelegramEnabled = { viewModel.updateTelegramEnabled(it) },
                                                                    onUpdateTelegramBotToken = { viewModel.updateTelegramBotToken(it) },
                                                                    onUpdateTelegramChatId = { viewModel.updateTelegramChatId(it) },
                                                                    onUpdateWebhookEnabled = { viewModel.updateWebhookEnabled(it) },
                                                                    onUpdateWebhookUrl = { viewModel.updateWebhookUrl(it) },
                                                                    onExportToDocuments = { password ->
                                                                        viewModel.exportBackupToDocumentsFolder(password)
                                                                    },
                                                                    onImportRequested = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                                                                )
                                                            }

                                                            1 -> {
                                                                WebPageListContent(
                                                                    scrollState = searchScrollState,
                                                                    statusBarPadding = statusBarPadding,
                                                                    bottomIslandPadding = bottomIslandPadding,
                                                                    isInitialLoading = uiState.isInitialLoading,
                                                                    isTabActive = isContentUnlocked && isTabActive,
                                                                    isSearching = true,
                                                                    isSearchInputExpanded = state.isSearchInputExpanded,
                                                                    searchAutoFocusNonce = state.searchAutoFocusNonce,
                                                                    onSearchInputExpandedChange = { expanded -> state.isSearchInputExpanded = expanded },
                                                                    hasBottomFloatingIsland = useBottomFloatingIsland,
                                                                    isFloatingIslandVisible = !isDockTargetHidden,
                                                                    searchQuery = uiState.searchQuery,
                                                                    selectedPageIds = uiState.selectedPageIds,
                                                                    onToggleSelectPage = { pageId -> viewModel.togglePageSelection(pageId) },
                                                                    onClearSelection = { viewModel.clearSelection() },
                                                                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                                                    webPageList = uiState.pages,
                                                                    processedPages = uiState.processedPages,
                                                                    groupedPages = uiState.searchGroupedPages,
                                                                    searchExpandedSections = state.searchExpandedSections,
                                                                    onToggleSearchSection = { sectionKey -> state.toggleSearchSection(sectionKey) },
                                                                    onToggleAllSearchSections = { allKeys, expand -> state.toggleAllSearchSections(allKeys, expand) },
                                                                    refreshingPages = uiState.refreshingPages,
                                                                    ruleHealthByPageId = uiState.ruleHealthByPageId,
                                                                    onEditGroupRequested = { categoryName -> state.activeEditCategoryName = categoryName },
                                                                    onRefreshPage = { page -> viewModel.refreshSinglePage(page) },
                                                                    onTogglePageActive = { page -> viewModel.togglePageActive(page, allowUndo = true) },
                                                                    onMarkAsRead = { page -> viewModel.markAsRead(page) },
                                                                    onOpenDiff = { page -> state.openSiteDetail(page.id, SiteDetailTab.DIFF) },
                                                                    onOpenMenu = { page -> state.openSiteDetail(page.id, SiteDetailTab.OPTIONS) },
                                                                    activeDetailPageId = if (showDetailPane) state.activeSiteDetailPageId else null,
                                                                    selectedSearchFilters = uiState.selectedSearchFilters,
                                                                    onToggleSearchFilter = { viewModel.toggleSearchFilter(it) },
                                                                    selectedCategoryFilters = uiState.selectedCategoryFilters,
                                                                    onToggleCategoryFilter = { viewModel.toggleCategoryFilter(it) },
                                                                    onClearAllSearchFilters = { viewModel.clearAllSearchFilters() },
                                                                    masterMonitoringEnabled = userPreferences.masterMonitoringEnabled,
                                                                    isSleepModeActiveNow = isSleepModeActiveNow,
                                                                    quietHoursEndHour = userPreferences.quietEndHour,
                                                                    onlyWifiEnabled = userPreferences.onlyWifiEnabled
                                                                )
                                                            }

                                                            else -> {
                                                                WebPageListContent(
                                                                    scrollState = allSitesScrollState,
                                                                    statusBarPadding = statusBarPadding,
                                                                    bottomIslandPadding = bottomIslandPadding,
                                                                    isInitialLoading = uiState.isInitialLoading,
                                                                    isTabActive = isContentUnlocked && isTabActive,
                                                                    isSearching = false,
                                                                    searchQuery = uiState.searchQuery,
                                                                    selectedPageIds = uiState.selectedPageIds,
                                                                    onToggleSelectPage = { pageId -> viewModel.togglePageSelection(pageId) },
                                                                    onClearSelection = { viewModel.clearSelection() },
                                                                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                                                                    webPageList = uiState.pages,
                                                                    processedPages = uiState.processedPages,
                                                                    groupedPages = uiState.groupedPages,
                                                                    sitesExpandedGroups = effectiveSitesExpandedGroups,
                                                                    refreshingPages = uiState.refreshingPages,
                                                                    ruleHealthByPageId = uiState.ruleHealthByPageId,
                                                                    isRefreshingAll = uiState.isRefreshing,
                                                                    onRefreshAll = { viewModel.refreshAllPages() },
                                                                    onToggleGroupCollapsed = { categoryName, isCollapsed ->
                                                                        state.toggleGroupCollapsed(categoryName, isCollapsed)
                                                                    },
                                                                    onToggleAllGroupsCollapsed = { isCollapsed ->
                                                                        state.toggleAllGroupsCollapsed(uiState.groupedPages.keys, isCollapsed)
                                                                    },
                                                                    onEditGroupRequested = { categoryName -> state.activeEditCategoryName = categoryName },
                                                                    onRefreshPage = { page -> viewModel.refreshSinglePage(page) },
                                                                    onTogglePageActive = { page -> viewModel.togglePageActive(page, allowUndo = true) },
                                                                    onMarkAsRead = { page -> viewModel.markAsRead(page) },
                                                                    onOpenDiff = { page -> state.openSiteDetail(page.id, SiteDetailTab.DIFF) },
                                                                    onOpenMenu = { page -> state.openSiteDetail(page.id, SiteDetailTab.OPTIONS) },
                                                                    activeDetailPageId = if (showDetailPane) state.activeSiteDetailPageId else null,
                                                                    masterMonitoringEnabled = userPreferences.masterMonitoringEnabled,
                                                                    isSleepModeActiveNow = isSleepModeActiveNow,
                                                                    quietHoursEndHour = userPreferences.quietEndHour,
                                                                    onlyWifiEnabled = userPreferences.onlyWifiEnabled,
                                                                    onNavigateToAddSite = {
                                                                        state.navigateTo(AppScreen.AddSite) { viewModel.clearSelection() }
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (showDetailPane) {
                                    VerticalDivider(
                                        modifier = Modifier.fillMaxHeight(),
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                    )

                                    EmbeddedSiteDetailPane(
                                        detailPage = detailPage,
                                        allPages = uiState.pages,
                                        activeTab = state.activeSiteDetailTab,
                                        refreshingPages = uiState.refreshingPages,
                                        ruleHealthByPageId = uiState.ruleHealthByPageId,
                                        navBarBottomPadding = navBarBottomPadding,
                                        getContentFlow = { id -> viewModel.getContentFlowForPage(id) },
                                        getSnapshotsFlow = { id -> viewModel.getSnapshotsForPage(id) },
                                        onSelectTab = { tab -> state.switchSiteDetailTab(tab) },
                                        onMarkAsRead = { page -> viewModel.markAsRead(page) },
                                        onRefresh = { page -> viewModel.refreshSinglePage(page) },
                                        onToggleActive = { page -> viewModel.togglePageActive(page) },
                                        onTogglePin = { page -> viewModel.togglePagePinned(page) },
                                        onClearHistoryRequested = { page -> state.confirmClearHistoryPageId = page.id },
                                        onEdit = { page -> state.pageToEditId = page.id },
                                        onDelete = { page -> state.pageToDeleteId = page.id },
                                        onIgnoreFragment = { target, textToIgnore ->
                                            val newPhrases = textToIgnore.lines()
                                                .map { it.trim().take(400) }
                                                .filter { it.length >= 2 }
                                                .map { com.serhiizbarazkyi.mutate.WebPageContentFetcher.formatTextIgnoreRule(it) }
                                            val existingNormalized = target.ignoreSelector.lines()
                                                .map { com.serhiizbarazkyi.mutate.WebPageContentFetcher.stripTextIgnorePrefix(it) }
                                                .filter { it.isNotBlank() }
                                                .toSet()
                                            val toAdd = newPhrases.filter {
                                                com.serhiizbarazkyi.mutate.WebPageContentFetcher.stripTextIgnorePrefix(it) !in existingNormalized
                                            }
                                            val updatedIgnore = if (toAdd.isEmpty()) {
                                                target.ignoreSelector
                                            } else if (target.ignoreSelector.isBlank()) {
                                                toAdd.joinToString("\n")
                                            } else {
                                                "${target.ignoreSelector.trim()}\n${toAdd.joinToString("\n")}"
                                            }
                                            viewModel.ignoreFragmentForPage(target, updatedIgnore)
                                            mutateSnackbarState.showMessage(fragmentIgnoredMsg)
                                        },
                                        modifier = Modifier.weight(0.55f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (pendingTabNavigation != null) {
                MutateConfirmDialog(
                    title = stringResource(R.string.dialog_cancel_add_title),
                    message = stringResource(R.string.dialog_cancel_add_msg),
                    dismissButtonText = stringResource(R.string.action_stay),
                    confirmButtonText = stringResource(R.string.action_cancel),
                    isDestructive = true,
                    onConfirm = {
                        val targetTab = pendingTabNavigation!!
                        pendingTabNavigation = null
                        state.sharedAddUrl = null
                        state.sharedAddTitle = null
                        AddSiteDraftStore.clearDraft(appContext)
                        addFormResetTrigger++
                        hasAddSiteUnsavedChanges = false
                        state.resetAddSiteSections(userPreferences.appBlocksMode != 0)
                        coroutineScope.launch { addSiteScrollState.scrollTo(0) }
                        performTabNavigation(targetTab)
                    },
                    onDismiss = { pendingTabNavigation = null }
                )
            }

            if (state.showBatchEditDialog) {
                val selectedPagesForBatch = remember(uiState.pages, uiState.selectedPageIds) {
                    uiState.pages.filter { it.id in uiState.selectedPageIds }
                }
                BatchEditDialog(
                    selectedPages = selectedPagesForBatch,
                    existingCategories = existingCategories,
                    onHasUnsavedChanges = { hasBatchEditUnsavedChanges = it },
                    onDismiss = { state.showBatchEditDialog = false },
                    onSave = { newCategory, newInterval, newColorTag, newActive ->
                        viewModel.updateMultiplePagesGroupAndInterval(
                            pageIds = uiState.selectedPageIds,
                            newCategory = newCategory,
                            newIntervalMin = newInterval,
                            newColorTag = newColorTag,
                            newActive = newActive
                        )
                        state.showBatchEditDialog = false
                        viewModel.clearSelection()
                    }
                )
            }

            if (state.showBatchDeleteDialog) {
                val selectedCount = uiState.selectedPageIds.size
                val singleSelectedPage = if (selectedCount == 1) {
                    val singleId = uiState.selectedPageIds.firstOrNull()
                    uiState.pages.find { it.id == singleId }
                } else {
                    null
                }
                val dialogMessage = if (singleSelectedPage != null) {
                    stringResource(
                        R.string.site_stop_tracking_confirm,
                        truncateDialogSiteName(singleSelectedPage.name)
                    )
                } else {
                    stringResource(R.string.site_delete_selected_history_desc)
                }

                MutateConfirmDialog(
                    title = pluralStringResource(
                        R.plurals.plurals_site_delete_selected_title,
                        selectedCount,
                        selectedCount
                    ),
                    message = dialogMessage,
                    confirmButtonText = stringResource(R.string.action_delete),
                    isDestructive = true,
                    onConfirm = {
                        viewModel.deleteMultipleWebPages(uiState.selectedPageIds)
                        state.showBatchDeleteDialog = false
                        viewModel.clearSelection()
                    },
                    onDismiss = { state.showBatchDeleteDialog = false }
                )
            }

            val detailPageId = state.activeSiteDetailPageId
            val detailPage = remember(detailPageId, uiState.pages) {
                uiState.pages.find { it.id == detailPageId }
            }

            var previousTwoPaneDetailId by remember { mutableStateOf<Long?>(null) }
            LaunchedEffect(showDetailPane, detailPageId, state.activeSiteDetailTab) {
                val prevId = previousTwoPaneDetailId
                if (prevId != null && prevId != detailPageId && state.activeSiteDetailTab == SiteDetailTab.DIFF) {
                    val prevPage = uiState.pages.find { it.id == prevId }
                    if (prevPage != null && (prevPage.hasChanges || prevPage.hasUnreadError)) {
                        viewModel.markAsRead(prevPage)
                    }
                }
                previousTwoPaneDetailId = if (showDetailPane) detailPageId else null
            }

            LaunchedEffect(detailPageId, state.activeSiteDetailTab, detailPage != null) {
                if (detailPageId != null && state.activeSiteDetailTab == SiteDetailTab.DIFF) {
                    val targetPage = detailPage ?: uiState.pages.find { it.id == detailPageId }
                    if (targetPage != null && (targetPage.hasChanges || targetPage.hasUnreadError)) {
                        viewModel.markAsRead(targetPage)
                    }
                }
            }

            if (!isTwoPaneMode && detailPageId != null && detailPage != null) {
                val detailContentFlow = remember(detailPageId) { viewModel.getContentFlowForPage(detailPageId) }
                val detailContent by detailContentFlow.collectAsState(initial = null)
                val detailSnapshotsFlow = remember(detailPageId) { viewModel.getSnapshotsForPage(detailPageId) }
                val detailSnapshots by detailSnapshotsFlow.collectAsState(initial = emptyList())
                val latestSnapshotTimestamp = detailSnapshots.firstOrNull()?.timestamp
                val latestDetailPage by rememberUpdatedState(detailPage)
                val fragmentIgnoredMsg = stringResource(R.string.toast_fragment_ignored)

                SiteDetailBottomSheet(
                    page = detailPage,
                    content = detailContent,
                    snapshotsFlow = detailSnapshotsFlow,
                    latestSnapshotTimestamp = latestSnapshotTimestamp,
                    activeTab = state.activeSiteDetailTab,
                    isRefreshing = uiState.refreshingPages[detailPageId] ?: false,
                    ruleHealth = uiState.ruleHealthByPageId[detailPageId],
                    onSelectTab = { tab -> state.switchSiteDetailTab(tab) },
                    onDismiss = {
                        if (state.activeSiteDetailTab == SiteDetailTab.DIFF &&
                            (latestDetailPage.hasChanges || latestDetailPage.hasUnreadError)
                        ) {
                            viewModel.markAsRead(latestDetailPage)
                        }
                        state.activeSiteDetailPageId = null
                    },
                    onMarkAsRead = { page -> viewModel.markAsRead(page) },
                    onRefresh = { page -> viewModel.refreshSinglePage(page) },
                    onToggleActive = { page -> viewModel.togglePageActive(page) },
                    onTogglePin = { page -> viewModel.togglePagePinned(page) },
                    onClearHistoryRequested = { page -> state.confirmClearHistoryPageId = page.id },
                    onEdit = {
                        state.pageToEditId = detailPage.id
                        state.activeSiteDetailPageId = null
                    },
                    onDelete = { page ->
                        state.pageToDeleteId = page.id
                    },
                    onIgnoreFragment = { targetPage, textToIgnore ->
                        val newPhrases = textToIgnore.lines()
                            .map { it.trim().take(400) }
                            .filter { it.length >= 2 }
                            .map { com.serhiizbarazkyi.mutate.WebPageContentFetcher.formatTextIgnoreRule(it) }
                        val existingNormalized = targetPage.ignoreSelector.lines()
                            .map { com.serhiizbarazkyi.mutate.WebPageContentFetcher.stripTextIgnorePrefix(it) }
                            .filter { it.isNotBlank() }
                            .toSet()
                        val toAdd = newPhrases.filter {
                            com.serhiizbarazkyi.mutate.WebPageContentFetcher.stripTextIgnorePrefix(it) !in existingNormalized
                        }
                        val updatedIgnore = if (toAdd.isEmpty()) {
                            targetPage.ignoreSelector
                        } else if (targetPage.ignoreSelector.isBlank()) {
                            toAdd.joinToString("\n")
                        } else {
                            "${targetPage.ignoreSelector.trim()}\n${toAdd.joinToString("\n")}"
                        }
                        viewModel.ignoreFragmentForPage(targetPage, updatedIgnore)
                        mutateSnackbarState.showMessage(fragmentIgnoredMsg)
                    }
                )
            }

            if (state.activeEditCategoryName != null) {
                val categoryPages = remember(state.activeEditCategoryName, uiState.pages) {
                    uiState.pages.filter { it.category.equals(state.activeEditCategoryName, ignoreCase = true) }
                }
                EditGroupDialog(
                    categoryName = state.activeEditCategoryName!!,
                    pagesInGroup = categoryPages,
                    existingCategories = existingCategories,
                    onHasUnsavedChanges = { hasEditGroupUnsavedChanges = it },
                    onDismiss = { state.activeEditCategoryName = null },
                    onSave = { newCategoryName, newIntervalMin, newColorTag, newActive ->
                        viewModel.updateGroup(
                            oldCategoryName = state.activeEditCategoryName!!,
                            newCategoryName = newCategoryName,
                            newIntervalMin = newIntervalMin,
                            newColorTag = newColorTag,
                            newActive = newActive
                        )
                        state.activeEditCategoryName = null
                    }
                )
            }

            val clearHistoryPage = remember(state.confirmClearHistoryPageId, uiState.pages) {
                uiState.pages.find { it.id == state.confirmClearHistoryPageId }
            }
            if (clearHistoryPage != null) {
                MutateConfirmDialog(
                    title = stringResource(R.string.site_clear_history_dialog_title),
                    message = stringResource(
                        R.string.site_clear_history_confirm,
                        truncateDialogSiteName(clearHistoryPage.name)
                    ),
                    confirmButtonText = stringResource(R.string.action_clear),
                    isDestructive = true,
                    onConfirm = {
                        viewModel.clearSnapshotsForPage(clearHistoryPage.id)
                        state.confirmClearHistoryPageId = null
                    },
                    onDismiss = { state.confirmClearHistoryPageId = null }
                )
            }

            val pageToEdit = remember(state.pageToEditId, uiState.pages) {
                uiState.pages.find { it.id == state.pageToEditId }
            }

            var lastActivePageToEdit by remember { mutableStateOf<WebPage?>(null) }
            LaunchedEffect(pageToEdit) {
                if (pageToEdit != null) {
                    lastActivePageToEdit = pageToEdit
                }
            }

            AnimatedVisibility(
                visible = pageToEdit != null,
                enter = slideInHorizontally(
                    initialOffsetX = { fullWidth -> (fullWidth * 0.16f).toInt() },
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
                ) + fadeIn(
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { fullWidth -> (fullWidth * 0.14f).toInt() },
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()
                ) + fadeOut(
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
                )
            ) {
                val target = pageToEdit ?: lastActivePageToEdit
                if (target != null) {
                    key(target.id) {
                        EditWebPageDialog(
                            targetPage = target,
                            existingCategories = existingCategories,
                            appBlocksMode = userPreferences.appBlocksMode,
                            isBackHandlerEnabled = pageToEdit != null && !hasPendingExternalNavigation && !state.showVisualPicker,
                            isDialogVisible = pageToEdit != null,
                            isVisualPickerOpen = state.showVisualPicker,
                            pendingPickedTarget = state.visualPickerResultTarget,
                            pendingPickedSelector = state.visualPickerResultSelector,
                            onConsumePickedSelector = {
                                state.visualPickerResultTarget = null
                                state.visualPickerResultSelector = null
                            },
                            onHasUnsavedChanges = { hasEditSiteUnsavedChanges = it },
                            onDismiss = { state.pageToEditId = null },
                            onSave = { webPage, draft ->
                                viewModel.editWebPage(webPage, draft)
                                state.pageToEditId = null
                            },
                            onRequestVisualPicker = { targetKey, request ->
                                val resolvedRequest = request.copy(
                                    title = request.title.ifBlank { defaultVisualPickerTitle }
                                )
                                state.visualPickerTarget = targetKey
                                state.showVisualPicker = true
                                MainActivity.ignoreNextAutoLock = true
                                visualPickerLauncher.launch(
                                    VisualSelectorActivity.createIntent(
                                        context = activityContext,
                                        request = resolvedRequest,
                                        themeMode = userPreferences.appThemeMode,
                                        biometricEnabled = userPreferences.biometricLockEnabled,
                                        screenProtectionEnabled = userPreferences.screenProtectionEnabled
                                    )
                                )
                            }
                        )
                    }
                }
            }

            MutateSnackbarHost(
                hostState = snackbarHostState,
                isSuppressed = activeModalSheetCount > 0,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(30f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .statusBarsPadding()
                    .padding(top = 8.dp)
            )

            val pageToDelete = remember(state.pageToDeleteId, uiState.pages) {
                uiState.pages.find { it.id == state.pageToDeleteId }
            }
            if (pageToDelete != null) {
                MutateConfirmDialog(
                    title = stringResource(R.string.site_delete_confirm),
                    message = stringResource(
                        R.string.site_stop_tracking_confirm,
                        truncateDialogSiteName(pageToDelete.name)
                    ),
                    confirmButtonText = stringResource(R.string.action_delete),
                    isDestructive = true,
                    onConfirm = {
                        viewModel.deleteWebPage(pageToDelete)
                        if (state.activeSiteDetailPageId == pageToDelete.id) {
                            state.activeSiteDetailPageId = null
                        }
                        state.pageToDeleteId = null
                    },
                    onDismiss = { state.pageToDeleteId = null }
                )
            }

            if (pendingImportEncryptedUri != null) {
                EncryptedBackupPasswordDialog(
                    onDismiss = { pendingImportEncryptedUri = null },
                    onConfirm = { password ->
                        val targetUri = pendingImportEncryptedUri
                        pendingImportEncryptedUri = null
                        if (targetUri != null) {
                            viewModel.executeImport(targetUri, password)
                        }
                    }
                )
            }

            if (hasPendingExternalNavigation) {
                val isOnlyAddDirty = state.currentScreen is AppScreen.AddSite &&
                        hasAddSiteUnsavedChanges &&
                        !(state.pageToEditId != null && hasEditSiteUnsavedChanges) &&
                        !(state.activeEditCategoryName != null && hasEditGroupUnsavedChanges) &&
                        !(state.showBatchEditDialog && hasBatchEditUnsavedChanges)

                MutateConfirmDialog(
                    title = stringResource(R.string.dialog_unsaved_shared_title),
                    message = stringResource(
                        if (isOnlyAddDirty) R.string.dialog_cancel_add_msg
                        else R.string.dialog_cancel_edit_msg
                    ),
                    dismissButtonText = stringResource(R.string.action_stay),
                    confirmButtonText = stringResource(R.string.action_open_site),
                    isDestructive = true,
                    onConfirm = {
                        val targetId = pendingExternalTargetPageId
                        val sharedUrl = pendingExternalSharedUrl
                        val sharedTitle = pendingExternalSharedTitle

                        pendingExternalTargetPageId = null
                        pendingExternalSharedUrl = null
                        pendingExternalSharedTitle = null
                        pendingTabNavigation = null
                        pendingImportEncryptedUri = null

                        if (state.currentScreen is AppScreen.AddSite && hasAddSiteUnsavedChanges) {
                            state.sharedAddUrl = null
                            state.sharedAddTitle = null
                            AddSiteDraftStore.clearDraft(appContext)
                            addFormResetTrigger++
                            hasAddSiteUnsavedChanges = false
                            state.resetAddSiteSections(userPreferences.appBlocksMode != 0)
                            coroutineScope.launch { addSiteScrollState.scrollTo(0) }
                        }

                        hasEditSiteUnsavedChanges = false
                        hasEditGroupUnsavedChanges = false
                        hasBatchEditUnsavedChanges = false
                        state.dismissAllDialogsAndSheets()

                        if (targetId != null) {
                            state.navigateTo(AppScreen.SiteList) {
                                viewModel.clearSelection()
                            }
                            state.openSiteDetail(targetId, SiteDetailTab.DIFF)
                        } else if (!sharedUrl.isNullOrBlank()) {
                            state.sharedAddUrl = sharedUrl
                            state.sharedAddTitle = sharedTitle
                            state.navigateTo(AppScreen.AddSite) {
                                viewModel.clearSelection()
                            }
                            state.addSiteExpandedSections += "site"
                            coroutineScope.launch { addSiteScrollState.scrollTo(0) }
                        }
                    },
                    onDismiss = {
                        pendingExternalTargetPageId = null
                        pendingExternalSharedUrl = null
                        pendingExternalSharedTitle = null
                    }
                )
            }
        }
    }
}

private fun truncateDialogSiteName(name: String, maxChars: Int = 42): String {
    val trimmed = name.trim()
    return if (trimmed.length > maxChars) {
        trimmed.take(maxChars).trimEnd() + "…"
    } else {
        trimmed
    }
}