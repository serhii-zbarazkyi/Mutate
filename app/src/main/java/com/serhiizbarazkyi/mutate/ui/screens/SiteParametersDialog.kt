package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.ui.components.SiteDetailTopControls
import com.serhiizbarazkyi.mutate.ui.theme.MutateCardSection
import com.serhiizbarazkyi.mutate.ui.theme.MutateDimens
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetDefaults
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.ProvideMutateTextToolbar
import com.serhiizbarazkyi.mutate.ui.theme.bottomFadingEdge
import com.serhiizbarazkyi.mutate.ui.theme.rememberStableNavBarBottomPadding
import com.serhiizbarazkyi.mutate.util.DiffResult
import com.serhiizbarazkyi.mutate.util.formatDurationMinutes
import com.serhiizbarazkyi.mutate.util.formatScheduleDays
import com.serhiizbarazkyi.mutate.util.formatStatusCodeLabel
import com.serhiizbarazkyi.mutate.util.generateDiff
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SiteParametersSheetContent(
    page: WebPage,
    content: WebPageContent?,
    latestSnapshotTimestamp: Long?,
    isRefreshing: Boolean,
    ruleHealth: PageChecker.RuleMissInfo? = null,
    onOpenMenu: () -> Unit,
    bottomPadding: Dp? = null,
    surfaceBackgroundColor: Color? = null,
    isEmbedded: Boolean = false
) {
    val resources = LocalResources.current
    val currentLocale = LocalLocale.current.platformLocale

    val parametersSubtitle = if (isRefreshing) {
        stringResource(R.string.inspector_refreshing)
    } else {
        stringResource(R.string.parameters)
    }
    val parametersSubtitleColor = if (isRefreshing) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    val statusText = if (page.lastChecked == 0L) {
        stringResource(R.string.status_not_checked_yet)
    } else {
        formatStatusCodeLabel(page.lastStatusCode, resources)
    }

    val totalContentLen = (content?.oldContent?.length ?: 0) + (content?.lastContent?.length ?: 0)
    val computedDiffBundle by produceState(
        initialValue = if (totalContentLen <= 12_000) {
            val d = generateDiff(page, content)
            val f = if (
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
        value = if (totalContentLen > 12_000) {
            withContext(Dispatchers.Default) {
                val d = generateDiff(page, content)
                val f = if (
                    content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()
                ) {
                    WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
                } else {
                    emptyList()
                }
                d to f
            }
        } else {
            val d = generateDiff(page, content)
            val f = if (
                content != null && content.oldContent.isNotBlank() && content.lastContent.isNotBlank()
            ) {
                WebPageContentFetcher.detectFiredTriggers(page, content.oldContent, content.lastContent, resources)
            } else {
                emptyList()
            }
            d to f
        }
    }
    val [diffResult, firedTriggers] = computedDiffBundle

    val activeRuleWarningText = if (!hasNetworkError && ruleHealth?.isActive == true) {
        when (ruleHealth.status) {
            PageChecker.RuleMissStatus.SELECTOR_NOT_FOUND -> stringResource(R.string.rule_miss_selector_short)
            PageChecker.RuleMissStatus.REGEX_NO_MATCH -> stringResource(R.string.rule_miss_regex_no_match_short)
            PageChecker.RuleMissStatus.REGEX_INVALID -> stringResource(R.string.rule_miss_regex_invalid_short)
        }
    } else {
        null
    }

    val currentText = content?.lastContent.orEmpty()
    val baselineSavedText = stringResource(R.string.inspector_first_baseline)
    val diffChangesFormat = stringResource(R.string.diff_summary_changes_format, diffResult.added.size, diffResult.removed.size)
    val diffSummaryNoChangesText = stringResource(R.string.diff_summary_no_changes)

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

    val generalCategoryText = stringResource(R.string.general_category)
    val folderDisplayText = remember(page.category, generalCategoryText) {
        if (page.category.isBlank() || page.category.equals("General", ignoreCase = true)) {
            generalCategoryText
        } else {
            page.category
        }
    }
    val colorTag = remember(page.colorTag) { SiteColorTag.fromId(page.colorTag) }

    val hoursUnit = stringResource(R.string.hours_short)
    val minutesUnit = stringResource(R.string.minutes_short)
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
    val enabledText = stringResource(R.string.inspector_enabled)
    val disabledText = stringResource(R.string.inspector_smart_disabled)
    val notSelectedText = stringResource(R.string.filter_not_selected)
    val formattedEffectiveInterval = formatDurationMinutes(effectiveIntervalMin, hoursUnit, minutesUnit)
    val smartMultipliedText = stringResource(R.string.inspector_smart_multiplied, formattedEffectiveInterval, multiplier)

    val smartIntervalText = remember(
        page.isAdaptivePolling, safeBaseIntervalMin, multiplier,
        disabledText, smartMultipliedText, formattedEffectiveInterval
    ) {
        when {
            !page.isAdaptivePolling || safeBaseIntervalMin >= 1440L -> disabledText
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

    val activeTriggers = remember(page.triggerType, page.triggerTypes) {
        page.getActiveTriggerTypes().ifEmpty { setOf(page.triggerType) }
    }

    val baseConditionText = remember(
        activeTriggers, page.minChangeWords,
        triggerAny5, triggerAny20, triggerAny, triggerTitle, triggerPageAvailable
    ) {
        buildList {
            if (TriggerType.ANY_CHANGE in activeTriggers) {
                add(
                    when (page.minChangeWords) {
                        5 -> triggerAny5
                        20 -> triggerAny20
                        else -> triggerAny
                    }
                )
            }
            if (TriggerType.TITLE in activeTriggers) add(triggerTitle)
            if (TriggerType.PAGE_AVAILABLE in activeTriggers) add(triggerPageAvailable)
        }.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    val goodsConditionText = remember(
        activeTriggers,
        triggerStock, triggerPriceDrop, triggerPriceIncrease, triggerPriceAny
    ) {
        buildList {
            if (TriggerType.STOCK_STATUS in activeTriggers) add(triggerStock)
            if (TriggerType.PRICE_DROP in activeTriggers) add(triggerPriceDrop)
            if (TriggerType.PRICE_INCREASE in activeTriggers) add(triggerPriceIncrease)
            if (TriggerType.PRICE_ANY_CHANGE in activeTriggers) add(triggerPriceAny)
        }.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    val keywordsConditionText = remember(
        activeTriggers, page.keywords, page.keywordDisappeared,
        triggerKeywordAppeared, triggerKeywordDisappeared
    ) {
        buildList {
            val appearedValue = page.keywords.trim()
            if (TriggerType.KEYWORD_APPEARED in activeTriggers && appearedValue.isNotBlank()) {
                add("$triggerKeywordAppeared: $appearedValue")
            }
            val disappearedValue = page.keywordDisappeared.ifBlank { page.keywords }.trim()
            if (TriggerType.KEYWORD_DISAPPEARED in activeTriggers && disappearedValue.isNotBlank()) {
                add("$triggerKeywordDisappeared: $disappearedValue")
            }
        }.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    val numericConditionText = remember(
        activeTriggers, page.numericThreshold, page.numericGreaterThan, page.keywords,
        triggerNumericLess, triggerNumericGreater, triggerNumericIncreased
    ) {
        buildList {
            val lessValue = page.numericThreshold.ifBlank { page.keywords }.trim()
            if (TriggerType.NUMERIC_LESS_THAN in activeTriggers && lessValue.isNotBlank()) {
                add("$triggerNumericLess: $lessValue")
            }
            val greaterValue = page.numericGreaterThan.ifBlank { page.numericThreshold }.ifBlank { page.keywords }.trim()
            if (TriggerType.NUMERIC_GREATER_THAN in activeTriggers && greaterValue.isNotBlank()) {
                add("$triggerNumericGreater: $greaterValue")
            }
            if (TriggerType.NUMERIC_INCREASED in activeTriggers) {
                add(triggerNumericIncreased)
            }
        }.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    val elementsConditionText = remember(
        activeTriggers, triggerItemCount, triggerNewFile
    ) {
        buildList {
            if (TriggerType.ITEM_COUNT in activeTriggers) add(triggerItemCount)
            if (TriggerType.NEW_FILE in activeTriggers) add(triggerNewFile)
        }.takeIf { it.isNotEmpty() }?.joinToString(", ")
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

    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val activeValueColor = MaterialTheme.colorScheme.onSurface
    val sheetBgColor = surfaceBackgroundColor ?: MutateSheetDefaults.containerColor()
    val navBarPadding = rememberStableNavBarBottomPadding()
    val effectiveBottomPadding = bottomPadding ?: navBarPadding

    val scrollState = rememberScrollState()
    val showBottomFade by remember(scrollState) {
        derivedStateOf { scrollState.canScrollForward }
    }
    val bottomFadeLength by animateDpAsState(
        targetValue = if (showBottomFade) 48.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "parametersBottomFadeLength"
    )

    ProvideMutateTextToolbar(
        modifier = if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
        ) {
            val isCompactHeight = maxHeight < 520.dp

            val topControlsBlock: @Composable () -> Unit = {
                SiteDetailTopControls(
                    page = page,
                    subtitleText = parametersSubtitle,
                    subtitleColor = parametersSubtitleColor,
                    isRefreshing = isRefreshing,
                    onOpenMenu = onOpenMenu,
                    compactHeader = isCompactHeight
                )
            }

            Column(
                modifier = if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
            ) {
                if (!isCompactHeight) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        topControlsBlock()
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = isEmbedded)
                        .fillMaxWidth()
                        .padding(bottom = effectiveBottomPadding)
                ) {
                    BoxWithConstraints(
                        modifier = if (isEmbedded) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
                    ) {
                        val rowAvailableWidth = (maxWidth - 68.dp).coerceAtLeast(120.dp)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isEmbedded) Modifier.fillMaxHeight() else Modifier)
                                .bottomFadingEdge(
                                    bottomFadeLength = bottomFadeLength,
                                    backgroundColor = sheetBgColor
                                )
                                .verticalScroll(scrollState)
                                .padding(horizontal = MutateDimens.screenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(MutateDimens.sectionSpacing)
                        ) {
                            if (isCompactHeight) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                                    topControlsBlock()
                                }
                            }

                            if (page.lastChecked > 0L) {
                                MutateCardSection(
                                    title = stringResource(R.string.inspector_event_result),
                                    icon = Icons.Outlined.Info
                                ) {
                                    ParameterInfoRow(
                                        label = stringResource(R.string.site_analytics_status_label),
                                        value = statusText,
                                        availableWidth = rowAvailableWidth,
                                        valueColor = if (hasNetworkError) MaterialTheme.colorScheme.error else activeValueColor
                                    )
                                    ParameterInfoRow(
                                        label = stringResource(R.string.inspector_event_result),
                                        value = resultText,
                                        availableWidth = rowAvailableWidth,
                                        valueColor = when {
                                            hasNetworkError -> MaterialTheme.colorScheme.error
                                            activeRuleWarningText != null -> MutateStatusColors.warning()
                                            else -> activeValueColor
                                        },
                                        maxLines = Int.MAX_VALUE
                                    )
                                }
                            }

                            MutateCardSection(
                                title = stringResource(R.string.section_schedule),
                                icon = Icons.Outlined.Schedule
                            ) {
                                if (!page.isActive) {
                                    ParameterInfoRow(
                                        label = stringResource(R.string.site_analytics_status_label),
                                        value = stringResource(R.string.status_paused),
                                        availableWidth = rowAvailableWidth,
                                        valueColor = MutateStatusColors.warning()
                                    )
                                }
                                ParameterInfoRow(
                                    label = stringResource(R.string.label_interval_short),
                                    value = baseIntervalText,
                                    availableWidth = rowAvailableWidth
                                )
                                val isSmartActive = page.isAdaptivePolling && safeBaseIntervalMin < 1440L
                                ParameterInfoRow(
                                    label = stringResource(R.string.label_adaptive_short),
                                    value = smartIntervalText,
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (isSmartActive) activeValueColor else mutedColor,
                                    isMuted = !isSmartActive
                                )
                                ParameterInfoRow(
                                    label = stringResource(R.string.label_custom_schedule_short),
                                    value = customScheduleText ?: disabledText,
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (customScheduleText != null) activeValueColor else mutedColor,
                                    isMuted = customScheduleText == null,
                                    maxLines = 2
                                )
                            }

                            MutateCardSection(
                                title = stringResource(R.string.section_organization),
                                icon = Icons.Outlined.Folder
                            ) {
                                ParameterInfoRow(
                                    label = stringResource(R.string.label_group),
                                    value = folderDisplayText,
                                    availableWidth = rowAvailableWidth
                                )
                                ParameterInfoRow(
                                    label = stringResource(R.string.label_tag),
                                    value = stringResource(colorTag.labelRes),
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (colorTag != SiteColorTag.NONE) activeValueColor else mutedColor,
                                    isMuted = colorTag == SiteColorTag.NONE,
                                    leadingDotColor = colorTag.color.takeIf { colorTag != SiteColorTag.NONE }
                                )
                            }

                            MutateCardSection(
                                title = stringResource(R.string.section_filters),
                                icon = Icons.Outlined.TouchApp
                            ) {
                                if (page.cssSelector.isNotBlank()) {
                                    ParameterExpandableRuleRow(
                                        label = stringResource(R.string.label_filter_track),
                                        rawValue = page.cssSelector,
                                        availableWidth = rowAvailableWidth
                                    )
                                } else {
                                    ParameterInfoRow(
                                        label = stringResource(R.string.label_filter_track),
                                        value = notSelectedText,
                                        availableWidth = rowAvailableWidth,
                                        valueColor = mutedColor,
                                        isMuted = true
                                    )
                                }

                                if (ignoreRulesFormatted.isNotBlank()) {
                                    ParameterExpandableRuleRow(
                                        label = stringResource(R.string.label_filter_ignore),
                                        rawValue = ignoreRulesFormatted,
                                        availableWidth = rowAvailableWidth
                                    )
                                } else {
                                    ParameterInfoRow(
                                        label = stringResource(R.string.label_filter_ignore),
                                        value = notSelectedText,
                                        availableWidth = rowAvailableWidth,
                                        valueColor = mutedColor,
                                        isMuted = true
                                    )
                                }

                                if (page.regexPattern.isNotBlank()) {
                                    ParameterExpandableRuleRow(
                                        label = stringResource(R.string.filter_regex_short),
                                        rawValue = "/${page.regexPattern}/",
                                        availableWidth = rowAvailableWidth
                                    )
                                } else {
                                    ParameterInfoRow(
                                        label = stringResource(R.string.filter_regex_short),
                                        value = notSelectedText,
                                        availableWidth = rowAvailableWidth,
                                        valueColor = mutedColor,
                                        isMuted = true
                                    )
                                }
                            }

                            MutateCardSection(
                                title = stringResource(R.string.section_condition),
                                icon = Icons.Outlined.Notifications
                            ) {
                                listOf(
                                    R.string.condition_group_base to baseConditionText,
                                    R.string.condition_group_goods to goodsConditionText,
                                    R.string.condition_group_keywords to keywordsConditionText,
                                    R.string.condition_group_numeric to numericConditionText,
                                    R.string.condition_group_elements to elementsConditionText
                                ).forEach { [labelRes, value] ->
                                    ParameterInfoRow(
                                        label = stringResource(labelRes),
                                        value = value ?: notSelectedText,
                                        availableWidth = rowAvailableWidth,
                                        valueColor = if (value != null) activeValueColor else mutedColor,
                                        isMuted = value == null,
                                        maxLines = Int.MAX_VALUE
                                    )
                                }
                            }

                            MutateCardSection(
                                title = stringResource(R.string.advanced),
                                icon = Icons.Outlined.Tune
                            ) {
                                ParameterInfoRow(
                                    label = stringResource(R.string.label_notify_failures),
                                    value = if (page.notifyOnErrors) enabledText else disabledText,
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (page.notifyOnErrors) activeValueColor else mutedColor,
                                    isMuted = !page.notifyOnErrors
                                )

                                val effectiveDelaySec = if (page.jsRenderDelaySeconds > 0) page.jsRenderDelaySeconds else 1
                                ParameterInfoRow(
                                    label = stringResource(R.string.label_js_render),
                                    value = if (page.useJsRender) stringResource(R.string.js_delay_sub_val, effectiveDelaySec) else disabledText,
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (page.useJsRender) activeValueColor else mutedColor,
                                    isMuted = !page.useJsRender
                                )

                                ParameterInfoRow(
                                    label = stringResource(R.string.label_desktop_mode_short),
                                    value = if (page.isDesktopMode) enabledText else disabledText,
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (page.isDesktopMode) activeValueColor else mutedColor,
                                    isMuted = !page.isDesktopMode
                                )

                                ParameterInfoRow(
                                    label = stringResource(R.string.label_wayback_machine),
                                    value = if (page.autoArchive) enabledText else disabledText,
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (page.autoArchive) activeValueColor else mutedColor,
                                    isMuted = !page.autoArchive
                                )

                                if (customHeadersFormatted.isNotBlank()) {
                                    ParameterExpandableRuleRow(
                                        label = stringResource(R.string.label_http_headers),
                                        rawValue = customHeadersFormatted,
                                        availableWidth = rowAvailableWidth
                                    )
                                } else {
                                    ParameterInfoRow(
                                        label = stringResource(R.string.label_http_headers),
                                        value = disabledText,
                                        availableWidth = rowAvailableWidth,
                                        valueColor = mutedColor,
                                        isMuted = true
                                    )
                                }

                                ParameterInfoRow(
                                    label = stringResource(R.string.label_proxy_server),
                                    value = proxySummaryText ?: disabledText,
                                    availableWidth = rowAvailableWidth,
                                    valueColor = if (proxySummaryText != null) activeValueColor else mutedColor,
                                    isMuted = proxySummaryText == null,
                                    maxLines = 2
                                )
                            }

                            Spacer(modifier = Modifier.height(MutateSheetDefaults.bottomPadding))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParameterInfoRow(
    label: String,
    value: String,
    availableWidth: Dp,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isMuted: Boolean = false,
    leadingDotColor: Color? = null,
    maxLines: Int = 1
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val baseTextStyle = LocalTextStyle.current
    val weight = if (isMuted) FontWeight.Normal else FontWeight.SemiBold
    val labelStyle = remember(baseTextStyle) {
        baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Normal)
    }
    val inlineValueStyle = remember(baseTextStyle, weight) {
        baseTextStyle.copy(fontSize = 13.5.sp, fontWeight = weight)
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
                .padding(vertical = 3.dp),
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
                    fontWeight = if (isMuted) FontWeight.Normal else FontWeight.Medium,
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
                .padding(vertical = 3.dp),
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
                    fontWeight = weight,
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
private fun ParameterExpandableRuleRow(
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
        ParameterInfoRow(
            label = label,
            value = firstLine,
            availableWidth = availableWidth
        )
    } else {
        var isExpanded by rememberSaveable(label, rawValue) { mutableStateOf(false) }
        val chevronRotation by animateFloatAsState(
            targetValue = if (isExpanded) 180f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "paramRuleChevronRotation"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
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