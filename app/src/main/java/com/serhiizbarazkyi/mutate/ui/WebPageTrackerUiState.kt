package com.serhiizbarazkyi.mutate.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.WebPage

enum class SearchFilterType(@get:StringRes val labelRes: Int) {
    UPDATED(R.string.status_changed),
    UNCHANGED(R.string.filter_unchanged),
    ACTIVE(R.string.label_interval_short),
    PAUSED(R.string.status_paused),
    OFFLINE(R.string.status_offline),
    PINNED(R.string.pinned),

    ADAPTIVE(R.string.label_adaptive_short),
    CUSTOM_SCHEDULE(R.string.label_custom_schedule_short),

    SELECTOR(R.string.label_filter_track),
    IGNORE(R.string.label_filter_ignore),
    REGEX(R.string.filter_regex_short),

    COND_BASE(R.string.condition_group_base),
    COND_GOODS(R.string.condition_group_goods),
    COND_KEYWORDS(R.string.condition_group_keywords),
    COND_NUMERIC(R.string.condition_group_numeric),
    COND_ELEMENTS(R.string.condition_group_elements),

    JS_RENDER(R.string.label_js_render),
    DESKTOP(R.string.label_desktop_mode_short),
    AUTO_ARCHIVE(R.string.label_wayback_machine),
    HEADERS(R.string.label_http_headers),
    PROXY(R.string.label_proxy_server),
    NOTIFY_ERRORS(R.string.label_notify_failures),

    NO_TAG(R.string.color_tag_none),
    RED_TAG(R.string.color_tag_red),
    YELLOW_TAG(R.string.color_tag_yellow),
    GREEN_TAG(R.string.color_tag_green),
    BLUE_TAG(R.string.color_tag_blue),
    PURPLE_TAG(R.string.color_tag_purple);

    val dotColor: Color?
        get() = when (this) {
            RED_TAG -> SiteColorTag.RED.color
            YELLOW_TAG -> SiteColorTag.YELLOW.color
            GREEN_TAG -> SiteColorTag.GREEN.color
            BLUE_TAG -> SiteColorTag.BLUE.color
            PURPLE_TAG -> SiteColorTag.PURPLE.color
            else -> null
        }

    val hasOutlineDot: Boolean
        get() = this == NO_TAG
}

@Immutable
data class WebPageTrackerUiState(
    val pages: List<WebPage> = emptyList(),
    val processedPages: List<WebPage> = emptyList(),
    val groupedPages: Map<String, List<WebPage>> = emptyMap(),
    val searchGroupedPages: Map<String, List<WebPage>> = emptyMap(),
    val isRefreshing: Boolean = false,
    val refreshingPages: Map<Long, Boolean> = emptyMap(),
    val searchQuery: String = "",
    val selectedSearchFilters: Set<SearchFilterType> = emptySet(),
    val selectedCategoryFilters: Set<String> = emptySet(),
    val selectedPageIds: Set<Long> = emptySet(),
    val ruleHealthByPageId: Map<Long, PageChecker.RuleMissInfo> = emptyMap(),
    val isInitialLoading: Boolean = true
)