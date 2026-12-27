package com.serhiizbarazkyi.mutate

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import com.serhiizbarazkyi.mutate.data.WebPageRepository
import com.serhiizbarazkyi.mutate.ui.SearchFilterType
import com.serhiizbarazkyi.mutate.ui.WebPageTrackerUiState
import com.serhiizbarazkyi.mutate.ui.theme.MutateSnackbarTone
import com.serhiizbarazkyi.mutate.util.BackupManager
import com.serhiizbarazkyi.mutate.widget.MutateGlanceWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.GeneralSecurityException
import java.util.concurrent.ConcurrentHashMap

class WebPageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WebPageRepository(application)
    private val preferencesRepository = UserPreferencesRepository(application)

    val userPreferencesFlow: Flow<UserPreferences> = preferencesRepository.userPreferencesFlow

    private val _isRefreshing = MutableStateFlow(false)
    private val _refreshingPages = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    private val inFlightRefreshIds = ConcurrentHashMap.newKeySet<Long>()

    // Search and Filters State
    private val _searchQuery = MutableStateFlow("")
    private val _filterCriteria = MutableStateFlow(Pair(emptySet<SearchFilterType>(), emptySet<String>()))
    private val _selectedPageIds = MutableStateFlow<Set<Long>>(emptySet())
    private fun groupAndSortPages(list: List<WebPage>, sortMode: Int): Map<String, List<WebPage>> {
        val canonicalNames = mutableMapOf<String, String>()
        val raw = list.groupBy { page ->
            val trimmed = page.category.trim().ifBlank { "General" }
            val normalizedKey = trimmed.lowercase(java.util.Locale.ROOT)
            canonicalNames.getOrPut(normalizedKey) {
                if (normalizedKey == "general") "General" else trimmed
            }
        }
        return when (sortMode) {
            1 -> {
                val generalEntry = raw.entries.find { it.key.equals("General", ignoreCase = true) }
                val otherEntries = raw.entries
                    .filterNot { it.key.equals("General", ignoreCase = true) }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key })
                buildMap {
                    if (generalEntry != null) {
                        put(
                            generalEntry.key,
                            generalEntry.value.sortedWith(
                                compareByDescending<WebPage> { it.isPinned }
                                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                            )
                        )
                    }
                    otherEntries.forEach { entry ->
                        put(
                            entry.key,
                            entry.value.sortedWith(
                                compareByDescending<WebPage> { it.isPinned }
                                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                            )
                        )
                    }
                }
            }
            2 -> raw.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, List<WebPage>>> { entry ->
                        entry.value.maxOfOrNull { it.lastChangedAt } ?: 0L
                    }.thenByDescending { entry ->
                        entry.value.maxOfOrNull { it.lastChecked } ?: 0L
                    }
                )
                .associate { entry ->
                    entry.key to entry.value.sortedWith(
                        compareByDescending<WebPage> { it.isPinned }
                            .thenByDescending { it.lastChangedAt }
                            .thenByDescending { it.lastChecked }
                    )
                }
            else -> raw.mapValues { entry ->
                entry.value.sortedByDescending { it.isPinned }
            }
        }
    }

    private fun buildUiState(
        pages: List<WebPage>,
        allSitesGrouped: Map<String, List<WebPage>>,
        isRefreshing: Boolean,
        refreshingPages: Map<Long, Boolean>,
        query: String,
        searchFilters: Set<SearchFilterType>,
        categoryFilters: Set<String>,
        selectedIds: Set<Long>,
        prefs: UserPreferences,
        ruleHealthByPageId: Map<Long, PageChecker.RuleMissInfo> = emptyMap()
    ): WebPageTrackerUiState {
        val baseFiltered = if (query.isBlank() && searchFilters.isEmpty() && categoryFilters.isEmpty()) {
            pages
        } else {
            pages.filter { page ->
                val matchesCategory = categoryFilters.isEmpty() || categoryFilters.any { cat -> page.category.equals(cat, ignoreCase = true) }
                val matchesQuery = query.isBlank() ||
                        page.name.contains(query, ignoreCase = true) ||
                        page.url.contains(query, ignoreCase = true) ||
                        page.category.contains(query, ignoreCase = true)

                val tagFilters = searchFilters.filter { it in setOf(
                    SearchFilterType.NO_TAG, SearchFilterType.RED_TAG, SearchFilterType.YELLOW_TAG,
                    SearchFilterType.GREEN_TAG, SearchFilterType.BLUE_TAG, SearchFilterType.PURPLE_TAG
                )}
                val matchesTag = tagFilters.isEmpty() || tagFilters.any { filter ->
                    when (filter) {
                        SearchFilterType.NO_TAG -> page.colorTag == 0
                        SearchFilterType.RED_TAG -> page.colorTag == SiteColorTag.RED.id
                        SearchFilterType.YELLOW_TAG -> page.colorTag == SiteColorTag.YELLOW.id
                        SearchFilterType.GREEN_TAG -> page.colorTag == SiteColorTag.GREEN.id
                        SearchFilterType.BLUE_TAG -> page.colorTag == SiteColorTag.BLUE.id
                        SearchFilterType.PURPLE_TAG -> page.colorTag == SiteColorTag.PURPLE.id
                        else -> false
                    }
                }

                val nonTagFilters = searchFilters - tagFilters.toSet()
                val matchesNonTagFilters = nonTagFilters.all { filter ->
                    when (filter) {
                        SearchFilterType.UPDATED -> page.hasChanges
                        SearchFilterType.UNCHANGED -> !page.hasChanges && page.lastChecked > 0L &&
                                (page.lastStatusCode in 200..304 || page.lastStatusCode == 0)
                        SearchFilterType.ACTIVE -> page.isActive
                        SearchFilterType.PAUSED -> !page.isActive
                        SearchFilterType.OFFLINE -> page.lastStatusCode !in 200..304 && page.lastStatusCode != 0 && page.lastChecked > 0L
                        SearchFilterType.PINNED -> page.isPinned
                        SearchFilterType.ADAPTIVE -> page.isAdaptivePolling && page.checkIntervalMin < 1440L
                        SearchFilterType.CUSTOM_SCHEDULE -> page.isCustomSchedule
                        SearchFilterType.SELECTOR -> page.cssSelector.isNotBlank()
                        SearchFilterType.IGNORE -> page.ignoreSelector.isNotBlank()
                        SearchFilterType.REGEX -> page.regexPattern.isNotBlank()
                        SearchFilterType.COND_BASE -> page.getActiveTriggerTypes().any {
                            it in setOf(TriggerType.ANY_CHANGE, TriggerType.TITLE, TriggerType.PAGE_AVAILABLE)
                        }
                        SearchFilterType.COND_GOODS -> page.isPriceTracking() ||
                                TriggerType.STOCK_STATUS in page.getActiveTriggerTypes()
                        SearchFilterType.COND_KEYWORDS -> page.keywords.isNotBlank() || page.keywordDisappeared.isNotBlank() ||
                                page.getActiveTriggerTypes().any { it in setOf(TriggerType.KEYWORD_APPEARED, TriggerType.KEYWORD_DISAPPEARED) }
                        SearchFilterType.COND_NUMERIC -> page.getActiveTriggerTypes().any {
                            it in setOf(TriggerType.NUMERIC_LESS_THAN, TriggerType.NUMERIC_GREATER_THAN, TriggerType.NUMERIC_INCREASED)
                        }
                        SearchFilterType.COND_ELEMENTS -> page.getActiveTriggerTypes().any {
                            it in setOf(TriggerType.ITEM_COUNT, TriggerType.NEW_FILE)
                        }
                        SearchFilterType.JS_RENDER -> page.useJsRender
                        SearchFilterType.DESKTOP -> page.isDesktopMode
                        SearchFilterType.AUTO_ARCHIVE -> page.autoArchive
                        SearchFilterType.HEADERS -> page.customHeaders.isNotBlank()
                        SearchFilterType.PROXY -> page.proxyType != 0 && page.proxyHost.isNotBlank()
                        SearchFilterType.NOTIFY_ERRORS -> page.notifyOnErrors
                        else -> true
                    }
                }

                matchesQuery && matchesCategory && matchesTag && matchesNonTagFilters
            }
        }

        // Search results: specifically filtered by criteria and query
        val searchGrouped = if (baseFiltered === pages) {
            allSitesGrouped
        } else {
            groupAndSortPages(baseFiltered, prefs.appSortMode)
        }

        return WebPageTrackerUiState(
            pages = pages,
            processedPages = baseFiltered,
            groupedPages = allSitesGrouped,
            searchGroupedPages = searchGrouped,
            isRefreshing = isRefreshing,
            refreshingPages = refreshingPages,
            searchQuery = query,
            selectedSearchFilters = searchFilters,
            selectedCategoryFilters = categoryFilters,
            selectedPageIds = selectedIds,
            ruleHealthByPageId = ruleHealthByPageId,
            isInitialLoading = false
        )
    }

    private val initialUiState: WebPageTrackerUiState = run {
        val app = application as? MutateApplication
        val preloadedPages = app?.consumePreloadedPages()
        val preloadedPrefs = app?.preloadedPreferences
        if (preloadedPages != null && preloadedPrefs != null) {
            buildUiState(
                pages = preloadedPages,
                allSitesGrouped = groupAndSortPages(preloadedPages, preloadedPrefs.appSortMode),
                isRefreshing = false,
                refreshingPages = emptyMap(),
                query = "",
                searchFilters = emptySet(),
                categoryFilters = emptySet(),
                selectedIds = emptySet(),
                prefs = preloadedPrefs
            )
        } else {
            WebPageTrackerUiState(isInitialLoading = true)
        }
    }

    private data class MonitoringUiInputs(
        val pages: List<WebPage>,
        val allSitesGrouped: Map<String, List<WebPage>>,
        val isRefreshing: Boolean,
        val refreshingPages: Map<Long, Boolean>,
        val prefs: UserPreferences,
        val ruleHealthByPageId: Map<Long, PageChecker.RuleMissInfo>
    )

    private data class FilterSelectionUiInputs(
        val query: String,
        val criteria: Pair<Set<SearchFilterType>, Set<String>>,
        val selectedIds: Set<Long>
    )

    @Volatile
    private var lastGroupedPagesInput: Pair<List<WebPage>, Int>? = null
    @Volatile
    private var lastGroupedPagesResult: Map<String, List<WebPage>> = emptyMap()

    private val monitoringUiInputsFlow = combine(
        repository.webPagesFlow,
        _isRefreshing,
        _refreshingPages,
        preferencesRepository.userPreferencesFlow,
        PageChecker.getRuleHealthFlow(application)
    ) { pages, isRefreshing, refreshingPages, prefs, ruleHealthByPageId ->
        val cacheKey = pages to prefs.appSortMode
        val grouped = if (lastGroupedPagesInput == cacheKey) {
            lastGroupedPagesResult
        } else {
            groupAndSortPages(pages, prefs.appSortMode).also { result ->
                lastGroupedPagesInput = cacheKey
                lastGroupedPagesResult = result
            }
        }
        MonitoringUiInputs(
            pages = pages,
            allSitesGrouped = grouped,
            isRefreshing = isRefreshing,
            refreshingPages = refreshingPages,
            prefs = prefs,
            ruleHealthByPageId = ruleHealthByPageId
        )
    }

    private val filterSelectionUiInputsFlow = combine(
        _searchQuery,
        _filterCriteria,
        _selectedPageIds
    ) { query, criteria, selectedIds ->
        FilterSelectionUiInputs(
            query = query,
            criteria = criteria,
            selectedIds = selectedIds
        )
    }

    // Single source of truth UI state processed in background
    val uiState: StateFlow<WebPageTrackerUiState> = combine(
        monitoringUiInputsFlow,
        filterSelectionUiInputsFlow
    ) { monitoring, selection ->
        buildUiState(
            pages = monitoring.pages,
            allSitesGrouped = monitoring.allSitesGrouped,
            isRefreshing = monitoring.isRefreshing,
            refreshingPages = monitoring.refreshingPages,
            query = selection.query,
            searchFilters = selection.criteria.first,
            categoryFilters = selection.criteria.second,
            selectedIds = selection.selectedIds,
            prefs = monitoring.prefs,
            ruleHealthByPageId = monitoring.ruleHealthByPageId
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = initialUiState
        )

    private val _uiEvents = Channel<WebPageUiEvent>(Channel.BUFFERED)
    val uiEvents: Flow<WebPageUiEvent> = _uiEvents.receiveAsFlow()

    // Search and filter controls
    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun toggleSearchFilter(filter: SearchFilterType) {
        _filterCriteria.update { [search, categories] ->
            val next = if (filter in search) search - filter else search + filter
            next to categories
        }
    }
    fun toggleCategoryFilter(category: String) {
        _filterCriteria.update { [search, categories] ->
            val next = if (category in categories) categories - category else categories + category
            search to next
        }
    }
    fun clearAllSearchFilters() {
        _filterCriteria.value = emptySet<SearchFilterType>() to emptySet()
    }
    fun selectAllPages(pageIds: Set<Long>) { _selectedPageIds.value = pageIds }
    fun clearSelection() { _selectedPageIds.value = emptySet() }

    fun togglePageSelection(pageId: Long) {
        val current = _selectedPageIds.value
        _selectedPageIds.value = if (current.contains(pageId)) current - pageId else current + pageId
    }

    fun resetSearchAndFilters() {
        _searchQuery.value = ""
        _filterCriteria.value = emptySet<SearchFilterType>() to emptySet()
    }

    fun getSnapshotsForPage(pageId: Long): Flow<List<PageSnapshot>> = repository.getSnapshotsForPage(pageId)

    fun clearSnapshotsForPage(pageId: Long) {
        viewModelScope.launch {
            repository.clearSnapshotsForPage(pageId)
            updateWidgets()
            _uiEvents.send(WebPageUiEvent.Info(getApplication<Application>().getString(R.string.event_history_cleared)))
        }
    }

    fun getContentFlowForPage(pageId: Long): Flow<WebPageContent?> = repository.getContentFlowForPage(pageId)

    fun addWebPage(draft: SiteFormDraft) {
        viewModelScope.launch {
            try {
                val newPageId = repository.addWebPage(draft)
                updateWidgets()
                val freshPage = repository.getPageById(newPageId)
                if (freshPage != null) {
                    refreshSinglePage(freshPage)
                }
            } catch (_: GeneralSecurityException) {
                _uiEvents.send(WebPageUiEvent.Error(getApplication<Application>().getString(R.string.error_encryption_failed)))
            }
        }
    }

    fun togglePageActive(webPage: WebPage, allowUndo: Boolean = false) {
        viewModelScope.launch {
            val isActive = repository.togglePageActive(webPage)
            val msgRes = if (isActive) R.string.event_page_activated else R.string.event_page_paused
            val tone = if (isActive) MutateSnackbarTone.SUCCESS else MutateSnackbarTone.WARNING
            updateWidgets()
            _uiEvents.send(
                WebPageUiEvent.Info(
                    message = getApplication<Application>().getString(msgRes),
                    title = webPage.name,
                    tone = tone,
                    action = if (allowUndo) {
                        WebPageUiAction.UndoToggleActive(
                            pageId = webPage.id,
                            previousActive = !isActive
                        )
                    } else null
                )
            )
        }
    }

    fun togglePagePinned(webPage: WebPage) {
        viewModelScope.launch {
            val isPinned = repository.togglePagePinned(webPage)
            val msgRes = if (isPinned) R.string.event_page_pinned else R.string.event_page_unpinned
            updateWidgets()
            _uiEvents.send(
                WebPageUiEvent.Info(
                    message = getApplication<Application>().getString(msgRes),
                    title = webPage.name
                )
            )
        }
    }

    fun handleUiAction(action: WebPageUiAction) {
        when (action) {
            is WebPageUiAction.UndoToggleActive -> {
                viewModelScope.launch {
                    repository.setPageActive(action.pageId, action.previousActive)
                    updateWidgets()
                }
            }
        }
    }

    fun addIgnoredFragment(webPage: WebPage, textToIgnore: String) {
        val newPhrases = textToIgnore.lines()
            .map { it.trim().take(400) }
            .filter { it.length >= 2 }
            .map { WebPageContentFetcher.formatTextIgnoreRule(it) }
        val existingNormalized = webPage.ignoreSelector.lines()
            .map { WebPageContentFetcher.stripTextIgnorePrefix(it) }
            .filter { it.isNotBlank() }
            .toSet()
        val toAdd = newPhrases.filter {
            WebPageContentFetcher.stripTextIgnorePrefix(it) !in existingNormalized
        }
        if (toAdd.isEmpty()) return

        val updatedIgnore = if (webPage.ignoreSelector.isBlank()) {
            toAdd.joinToString("\n")
        } else {
            "${webPage.ignoreSelector.trim()}\n${toAdd.joinToString("\n")}"
        }
        viewModelScope.launch {
            repository.updatePageIgnoreSelector(webPage.id, updatedIgnore)
        }
    }

    fun editWebPage(webPage: WebPage, draft: SiteFormDraft) {
        viewModelScope.launch {
            try {
                val editResult = repository.editWebPage(webPage, draft)
                updateWidgets()
                if (editResult.secretDecryptionFailed) {
                    _uiEvents.send(
                        WebPageUiEvent.Error(
                            getApplication<Application>().getString(R.string.error_decryption_failed)
                        )
                    )
                }
                if (editResult.extractionPipelineChanged) {
                    repository.getPageById(webPage.id)?.let { freshPage ->
                        refreshSinglePage(freshPage)
                    }
                }
            } catch (_: GeneralSecurityException) {
                _uiEvents.send(WebPageUiEvent.Error(getApplication<Application>().getString(R.string.error_encryption_failed)))
            }
        }
    }

    fun updateGroup(
        oldCategoryName: String,
        newCategoryName: String,
        newIntervalMin: Long?,
        newColorTag: Int? = null,
        newActive: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateGroup(
                oldCategoryName = oldCategoryName,
                newCategoryName = newCategoryName,
                newIntervalMin = newIntervalMin,
                newColorTag = newColorTag,
                newActive = newActive
            )
            updateWidgets()
        }
    }

    fun deleteWebPage(webPage: WebPage) {
        viewModelScope.launch {
            repository.deleteWebPage(webPage)
            updateWidgets()
        }
    }

    fun deleteMultipleWebPages(pageIds: Set<Long>) {
        viewModelScope.launch {
            val count = repository.deleteMultiplePages(pageIds)
            val app = getApplication<Application>()
            val message = app.resources.getQuantityString(R.plurals.plurals_pages_deleted, count, count)
            updateWidgets()
            _uiEvents.send(WebPageUiEvent.Info(message))
        }
    }

    fun toggleMultiplePagesActive(pageIds: Set<Long>, targetActive: Boolean) {
        viewModelScope.launch {
            val count = repository.toggleMultiplePagesActive(pageIds, targetActive)
            val app = getApplication<Application>()
            val message = if (targetActive) {
                app.resources.getQuantityString(R.plurals.plurals_pages_activated, count, count)
            } else {
                app.resources.getQuantityString(R.plurals.plurals_pages_paused, count, count)
            }
            val tone = if (targetActive) MutateSnackbarTone.SUCCESS else MutateSnackbarTone.WARNING
            updateWidgets()
            _uiEvents.send(WebPageUiEvent.Info(message = message, tone = tone))
        }
    }

    fun updateMultiplePagesGroupAndInterval(
        pageIds: Set<Long>,
        newCategory: String?,
        newIntervalMin: Long?,
        newColorTag: Int? = null,
        newActive: Boolean? = null
    ) {
        viewModelScope.launch {
            val count = repository.updateMultiplePagesGroupAndInterval(
                pageIds = pageIds,
                newCategory = newCategory,
                newIntervalMin = newIntervalMin,
                newColorTag = newColorTag,
                newActive = newActive
            )
            val app = getApplication<Application>()
            val message = app.resources.getQuantityString(R.plurals.plurals_pages_updated, count, count)
            updateWidgets()
            _uiEvents.send(WebPageUiEvent.Info(message = message, tone = MutateSnackbarTone.SUCCESS))
        }
    }

    fun markAsRead(webPage: WebPage) {
        viewModelScope.launch {
            repository.markAsRead(webPage)
            updateWidgets()
        }
    }

    fun refreshSinglePage(page: WebPage) {
        if (!inFlightRefreshIds.add(page.id)) return
        _refreshingPages.update { it + (page.id to true) }
        viewModelScope.launch {
            try {
                val result = repository.checkSinglePage(page)
                emitCheckResultEvent(page, result)
            } finally {
                inFlightRefreshIds.remove(page.id)
                _refreshingPages.update { it - page.id }
                updateWidgets()
            }
        }
    }

    fun refreshAllPages() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        viewModelScope.launch {
            var targets: List<WebPage> = emptyList()
            try {
                val pages = repository.getAllActivePages()
                if (pages.isEmpty()) {
                    _uiEvents.send(
                        WebPageUiEvent.Info(
                            message = getApplication<Application>().getString(R.string.event_no_active_pages),
                            tone = MutateSnackbarTone.WARNING
                        )
                    )
                    return@launch
                }

                targets = pages.filter { inFlightRefreshIds.add(it.id) }
                if (targets.isEmpty()) return@launch

                val results = repository.checkPages(
                    pages = targets,
                    onPageStarted = { page -> _refreshingPages.update { it + (page.id to true) } },
                    onPageFinished = { page ->
                        inFlightRefreshIds.remove(page.id)
                        _refreshingPages.update { it - page.id }
                    }
                )

                val failedCount = results.count {
                    it.second is PageChecker.CheckResult.Failed || it.second is PageChecker.CheckResult.RuleNotMatched
                }
                val changedCount = results.count { it.second is PageChecker.CheckResult.Changed }

                emitBatchSummaryEvent(changedCount, failedCount)

            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiEvents.send(
                    WebPageUiEvent.Error(
                        message = getApplication<Application>().getString(R.string.event_connection_error)
                    )
                )
            } finally {
                targets.forEach { inFlightRefreshIds.remove(it.id) }
                _refreshingPages.update { map -> targets.fold(map) { acc, page -> acc - page.id } }
                _isRefreshing.value = false
                updateWidgets()
            }
        }
    }

    fun refreshSelectedPages(pages: List<WebPage>) {
        viewModelScope.launch {
            val targets = pages.filter { inFlightRefreshIds.add(it.id) }
            if (targets.isEmpty()) return@launch
            try {
                val results = repository.checkPages(
                    pages = targets,
                    onPageStarted = { page -> _refreshingPages.update { it + (page.id to true) } },
                    onPageFinished = { page ->
                        inFlightRefreshIds.remove(page.id)
                        _refreshingPages.update { it - page.id }
                    }
                )

                val failedCount = results.count {
                    it.second is PageChecker.CheckResult.Failed || it.second is PageChecker.CheckResult.RuleNotMatched
                }
                val changedCount = results.count { it.second is PageChecker.CheckResult.Changed }

                emitBatchSummaryEvent(changedCount, failedCount)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiEvents.send(
                    WebPageUiEvent.Error(
                        message = getApplication<Application>().getString(R.string.event_connection_error)
                    )
                )
            } finally {
                targets.forEach { inFlightRefreshIds.remove(it.id) }
                _refreshingPages.update { map -> targets.fold(map) { acc, page -> acc - page.id } }
                updateWidgets()
            }
        }
    }

    private suspend fun emitBatchSummaryEvent(changedCount: Int, failedCount: Int) {
        val app = getApplication<Application>()
        val message = when {
            changedCount > 0 && failedCount > 0 -> {
                app.getString(R.string.event_batch_result_mixed, changedCount, failedCount)
            }
            changedCount > 0 -> {
                app.getString(R.string.event_batch_result_changed, changedCount)
            }
            failedCount > 0 -> {
                app.getString(R.string.event_batch_result_failed, failedCount)
            }
            else -> {
                app.getString(R.string.event_batch_result_no_changes)
            }
        }

        when {
            failedCount > 0 && changedCount == 0 -> {
                _uiEvents.send(WebPageUiEvent.Error(message = message))
            }
            changedCount > 0 && failedCount > 0 -> {
                _uiEvents.send(WebPageUiEvent.Info(message = message, tone = MutateSnackbarTone.WARNING))
            }
            changedCount > 0 -> {
                _uiEvents.send(WebPageUiEvent.Info(message = message, tone = MutateSnackbarTone.UPDATE))
            }
            else -> {
                _uiEvents.send(WebPageUiEvent.Info(message = message, tone = MutateSnackbarTone.NEUTRAL))
            }
        }
    }

    // Settings actions
    fun updateMasterEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setMasterEnabled(enabled)
        repository.rescheduleMonitoring()
        updateWidgets()
    }

    fun updateOnlyWifi(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setOnlyWifi(enabled)
        repository.rescheduleMonitoring()
        updateWidgets()
    }

    fun updateBatteryNotLow(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBatteryNotLow(enabled)
        repository.rescheduleMonitoring()
    }

    fun updateQuietEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setQuietEnabled(enabled)
        updateWidgets()
    }

    fun updateQuietStartHour(hour: Int) = viewModelScope.launch {
        preferencesRepository.setQuietStartHour(hour)
        updateWidgets()
    }

    fun updateQuietEndHour(hour: Int) = viewModelScope.launch {
        preferencesRepository.setQuietEndHour(hour)
        updateWidgets()
    }
    fun updateRetentionDays(days: Int) = viewModelScope.launch { preferencesRepository.setRetentionDays(days) }
    fun updateAppThemeMode(mode: Int) = viewModelScope.launch { preferencesRepository.setAppThemeMode(mode) }
    fun updateAppSortMode(mode: Int) = viewModelScope.launch { preferencesRepository.setAppSortMode(mode) }
    fun updateAppBlocksMode(mode: Int) = viewModelScope.launch { preferencesRepository.setAppBlocksMode(mode) }
    fun updateWidgetBackgroundMode(mode: Int) = viewModelScope.launch {
        preferencesRepository.setWidgetBackgroundMode(mode)
        updateWidgets()
    }
    fun updateBiometricLock(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBiometricLock(enabled)
    }
    fun updateScreenProtection(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setScreenProtection(enabled) }

    fun updateAutoBackupEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setAutoBackup(enabled) }
    fun updateAutoBackupIntervalDays(days: Int) = viewModelScope.launch { preferencesRepository.setAutoBackupIntervalDays(days) }
    private suspend fun runEncryptedPrefUpdate(block: suspend () -> Unit) {
        try {
            block()
        } catch (_: GeneralSecurityException) {
            _uiEvents.send(WebPageUiEvent.Error(getApplication<Application>().getString(R.string.error_encryption_failed)))
        }
    }

    fun updateAutoBackupSecurity(enabled: Boolean, password: String) = viewModelScope.launch {
        runEncryptedPrefUpdate { preferencesRepository.setAutoBackupSecurity(enabled, password) }
    }

    fun updateExportSecurity(enabled: Boolean, password: String) = viewModelScope.launch {
        runEncryptedPrefUpdate { preferencesRepository.setExportSecurity(enabled, password) }
    }

    fun updateTelegramEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setTelegramEnabled(enabled) }
    fun updateTelegramBotToken(token: String) = viewModelScope.launch {
        runEncryptedPrefUpdate { preferencesRepository.setTelegramBotToken(token) }
    }
    fun updateTelegramChatId(chatId: String) = viewModelScope.launch { preferencesRepository.setTelegramChatId(chatId) }
    fun updateWebhookEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setWebhookEnabled(enabled) }
    fun updateWebhookUrl(url: String) = viewModelScope.launch {
        runEncryptedPrefUpdate { preferencesRepository.setWebhookUrl(url) }
    }

    fun updateDeviceNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setDeviceNotificationsEnabled(enabled)
    }

    fun exportBackupToDocumentsFolder(password: String?) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _uiEvents.send(WebPageUiEvent.Info(app.getString(R.string.backup_exporting)))

            val result = repository.exportBackupToDocuments(password)
            result.onSuccess { file ->
                val savedLocationMessage = if (BackupManager.isAppPrivateFallbackFile(app, file)) {
                    app.getString(R.string.backup_saved_to_app_folder, app.packageName, file.name)
                } else {
                    app.getString(R.string.backup_saved_to_folder, file.name)
                }
                _uiEvents.send(
                    WebPageUiEvent.Info(
                        message = savedLocationMessage,
                        title = app.getString(R.string.backup_saved_title),
                        tone = MutateSnackbarTone.SUCCESS
                    )
                )
            }.onFailure { err ->
                val errorRes = if (err is GeneralSecurityException) {
                    R.string.error_decryption_failed
                } else {
                    R.string.backup_save_failed
                }
                _uiEvents.send(WebPageUiEvent.Error(app.getString(errorRes)))
            }
        }
    }

    fun checkAndImportBackup(
        uri: Uri,
        onPasswordRequired: (Uri) -> Unit
    ) {
        viewModelScope.launch {
            val isEncrypted = repository.isBackupUriEncrypted(uri)
            if (isEncrypted) {
                onPasswordRequired(uri)
            } else {
                executeImport(uri, null)
            }
        }
    }

    fun executeImport(uri: Uri, password: String?) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = repository.importBackupFromUri(uri, password)
            result.onSuccess { count ->
                val message = app.resources.getQuantityString(R.plurals.plurals_backup_import_ok, count, count)
                updateWidgets()
                _uiEvents.send(WebPageUiEvent.Info(message = message, tone = MutateSnackbarTone.SUCCESS))
            }.onFailure { err ->
                val isPassError = err is GeneralSecurityException ||
                        err.cause is GeneralSecurityException ||
                        err.message?.contains("Tag", ignoreCase = true) == true
                if (isPassError) {
                    _uiEvents.send(WebPageUiEvent.Error(app.getString(R.string.backup_error_wrong_password)))
                } else {
                    _uiEvents.send(WebPageUiEvent.Error(app.getString(R.string.backup_invalid_format)))
                }
            }
        }
    }

    private fun updateWidgets() {
        MutateGlanceWidget.updateAllWidgets(getApplication())
    }

    private suspend fun emitCheckResultEvent(page: WebPage, result: PageChecker.CheckResult) {
        val app = getApplication<Application>()
        when (result) {
            is PageChecker.CheckResult.Changed -> {
                _uiEvents.send(
                    WebPageUiEvent.Info(
                        message = app.getString(R.string.event_page_changed),
                        title = page.name,
                        tone = MutateSnackbarTone.UPDATE
                    )
                )
            }
            is PageChecker.CheckResult.RuleNotMatched -> {
                val msgRes = when (result.status) {
                    PageChecker.RuleMissStatus.SELECTOR_NOT_FOUND -> R.string.event_selector_not_found
                    PageChecker.RuleMissStatus.REGEX_NO_MATCH -> R.string.event_regex_no_match
                    PageChecker.RuleMissStatus.REGEX_INVALID -> R.string.event_regex_invalid
                }
                _uiEvents.send(
                    WebPageUiEvent.Info(
                        message = app.getString(msgRes),
                        title = page.name,
                        tone = MutateSnackbarTone.WARNING
                    )
                )
            }
            is PageChecker.CheckResult.Failed -> {
                val errorMsg = result.message?.takeIf { it.isNotBlank() } ?: app.getString(R.string.error)
                _uiEvents.send(
                    WebPageUiEvent.Error(
                        message = app.getString(R.string.event_page_error, errorMsg),
                        title = page.name,
                        tone = MutateSnackbarTone.ERROR
                    )
                )
            }
            is PageChecker.CheckResult.Unchanged, is PageChecker.CheckResult.BaselineSaved -> {
                _uiEvents.send(
                    WebPageUiEvent.Info(
                        message = app.getString(R.string.event_page_checked_ok),
                        title = page.name,
                        tone = MutateSnackbarTone.NEUTRAL
                    )
                )
            }
        }
    }
}