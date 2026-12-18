package com.serhiizbarazkyi.mutate.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.serhiizbarazkyi.mutate.FetchResult
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.StockStatus
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import com.serhiizbarazkyi.mutate.ui.theme.MutateChipItem
import com.serhiizbarazkyi.mutate.ui.theme.MutateExpressiveChipFlow
import com.serhiizbarazkyi.mutate.ui.theme.MutateModalBottomSheet
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateSheetPinnedBody
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.ui.theme.MutateTextField
import com.serhiizbarazkyi.mutate.ui.theme.MutateUtilityActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteBaseConditionsSheet(
    selectedTriggerTypes: Set<TriggerType>,
    minChangeWords: Int,
    onUpdate: (triggers: Set<TriggerType>, minWords: Int) -> Unit,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String) -> WebPage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestResult by remember { mutableStateOf<FetchResult?>(null) }
    var testedPage by remember { mutableStateOf<WebPage?>(null) }
    var inlineTestLatency by remember { mutableLongStateOf(0L) }

    LaunchedEffect(inlineTestResult) {
        if (inlineTestResult != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val isAnyChangeSelected = TriggerType.ANY_CHANGE in selectedTriggerTypes
    val isTitleSelected = TriggerType.TITLE in selectedTriggerTypes
    val isPageAvailSelected = TriggerType.PAGE_AVAILABLE in selectedTriggerTypes

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.condition_group_base),
            subtitle = stringResource(R.string.condition_hint_base),
            scrollState = scrollState
        ) {

            val baseChangeChipItems = listOf(
                MutateChipItem(
                    key = "any_0",
                    label = stringResource(R.string.trigger_name_any_change),
                    selected = isAnyChangeSelected && minChangeWords == 0,
                    onClick = {
                        if (isAnyChangeSelected && minChangeWords == 0) {
                            onUpdate(selectedTriggerTypes - TriggerType.ANY_CHANGE, minChangeWords)
                        } else {
                            onUpdate((selectedTriggerTypes - TriggerType.TITLE) + TriggerType.ANY_CHANGE, 0)
                        }
                    }
                ),
                MutateChipItem(
                    key = "title",
                    label = stringResource(R.string.trigger_title),
                    selected = isTitleSelected,
                    onClick = {
                        if (isTitleSelected) {
                            onUpdate(selectedTriggerTypes - TriggerType.TITLE, minChangeWords)
                        } else {
                            onUpdate((selectedTriggerTypes - TriggerType.ANY_CHANGE) + TriggerType.TITLE, 0)
                        }
                    }
                ),
                MutateChipItem(
                    key = "any_5",
                    label = stringResource(R.string.sensitivity_words_5),
                    selected = isAnyChangeSelected && minChangeWords == 5,
                    onClick = {
                        if (isAnyChangeSelected && minChangeWords == 5) {
                            onUpdate(selectedTriggerTypes - TriggerType.ANY_CHANGE, minChangeWords)
                        } else {
                            onUpdate((selectedTriggerTypes - TriggerType.TITLE) + TriggerType.ANY_CHANGE, 5)
                        }
                    }
                ),
                MutateChipItem(
                    key = "any_20",
                    label = stringResource(R.string.sensitivity_words_20),
                    selected = isAnyChangeSelected && minChangeWords == 20,
                    onClick = {
                        if (isAnyChangeSelected && minChangeWords == 20) {
                            onUpdate(selectedTriggerTypes - TriggerType.ANY_CHANGE, minChangeWords)
                        } else {
                            onUpdate((selectedTriggerTypes - TriggerType.TITLE) + TriggerType.ANY_CHANGE, 20)
                        }
                    }
                ),
                MutateChipItem(
                    key = "available",
                    label = stringResource(R.string.trigger_name_page_available),
                    selected = isPageAvailSelected,
                    onClick = {
                        val next = if (isPageAvailSelected) {
                            selectedTriggerTypes - TriggerType.PAGE_AVAILABLE
                        } else {
                            selectedTriggerTypes + TriggerType.PAGE_AVAILABLE
                        }
                        onUpdate(next, minChangeWords)
                    }
                )
            )
            MutateExpressiveChipFlow(
                items = baseChangeChipItems,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.action_test_extraction_short),
                icon = Icons.Outlined.Visibility,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val formattedUrl = onRequireValidUrl()
                    if (formattedUrl != null && !isInlineTesting) {
                        onRunWithLocalNetwork(formattedUrl) {
                            val testPage = onBuildTestPage(formattedUrl)
                            coroutineScope.launch {
                                isInlineTesting = true
                                testedPage = testPage
                                val startTime = System.currentTimeMillis()
                                val res = withContext(Dispatchers.IO) {
                                    WebPageContentFetcher.fetchContent(testPage, context)
                                }
                                inlineTestLatency = System.currentTimeMillis() - startTime
                                inlineTestResult = res
                                isInlineTesting = false
                            }
                        }
                    }
                }
            )

            if (inlineTestResult != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (val res = inlineTestResult) {
                            is FetchResult.Success -> {
                                Text(
                                    text = stringResource(R.string.http_ok, res.statusCode) +
                                            " • $inlineTestLatency " + stringResource(R.string.ms_unit),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MutateStatusColors.active()
                                )
                                if (!res.pageTitle.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.label_site_name) + ": ${res.pageTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                val emptyFallback = resolveInlineTestEmptyMessage(testedPage, res)
                                val hasValidContent = res.content.isNotBlank() && !res.regexInvalid && res.regexMatched != false
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (hasValidContent) res.content else emptyFallback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasValidContent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            is FetchResult.NotModified -> {
                                Text(
                                    text = stringResource(R.string.diff_http_304),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is FetchResult.Failure -> {
                                Text(
                                    text = stringResource(R.string.request_error),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = res.error.localizedMessage(resources),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteGoodsConditionsSheet(
    selectedTriggerTypes: Set<TriggerType>,
    onUpdateTriggers: (Set<TriggerType>) -> Unit,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String) -> WebPage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestResult by remember { mutableStateOf<FetchResult?>(null) }
    var testedPage by remember { mutableStateOf<WebPage?>(null) }

    LaunchedEffect(inlineTestResult) {
        if (inlineTestResult != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val goodsItems = listOf(
        TriggerType.STOCK_STATUS to stringResource(R.string.trigger_name_stock),
        TriggerType.PRICE_DROP to stringResource(R.string.trigger_name_price_drop),
        TriggerType.PRICE_INCREASE to stringResource(R.string.trigger_name_price_increase),
        TriggerType.PRICE_ANY_CHANGE to stringResource(R.string.trigger_name_price_any_change)
    )

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.condition_group_goods),
            subtitle = stringResource(R.string.condition_hint_goods),
            scrollState = scrollState
        ) {

            val goodsChipItems = goodsItems.map { [triggerType, label] ->
                val isSelected = triggerType in selectedTriggerTypes
                MutateChipItem(
                    key = triggerType.code,
                    label = label,
                    selected = isSelected,
                    onClick = {
                        val next = if (isSelected) {
                            selectedTriggerTypes - triggerType
                        } else {
                            val cleaned = selectedTriggerTypes - TriggerType.ANY_CHANGE
                            when (triggerType) {
                                TriggerType.PRICE_ANY_CHANGE -> {
                                    cleaned - TriggerType.PRICE_DROP - TriggerType.PRICE_INCREASE + TriggerType.PRICE_ANY_CHANGE
                                }
                                TriggerType.PRICE_DROP, TriggerType.PRICE_INCREASE -> {
                                    cleaned - TriggerType.PRICE_ANY_CHANGE + triggerType
                                }
                                else -> cleaned + triggerType
                            }
                        }
                        onUpdateTriggers(next)
                    }
                )
            }
            MutateExpressiveChipFlow(
                items = goodsChipItems,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.action_test_extraction_short),
                icon = Icons.Outlined.Visibility,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val formattedUrl = onRequireValidUrl()
                    if (formattedUrl != null && !isInlineTesting) {
                        onRunWithLocalNetwork(formattedUrl) {
                            val testPage = onBuildTestPage(formattedUrl)
                            coroutineScope.launch {
                                isInlineTesting = true
                                testedPage = testPage
                                val res = withContext(Dispatchers.IO) {
                                    WebPageContentFetcher.fetchContent(testPage, context)
                                }
                                inlineTestResult = res
                                isInlineTesting = false
                            }
                        }
                    }
                }
            )

            if (inlineTestResult != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (val res = inlineTestResult) {
                            is FetchResult.Success -> {
                                val hasPriceTrigger = TriggerType.PRICE_DROP in selectedTriggerTypes ||
                                        TriggerType.PRICE_INCREASE in selectedTriggerTypes ||
                                        TriggerType.PRICE_ANY_CHANGE in selectedTriggerTypes
                                val hasStockTrigger = TriggerType.STOCK_STATUS in selectedTriggerTypes
                                val showPriceLine = hasPriceTrigger || !hasStockTrigger
                                val showStockLine = hasStockTrigger || !hasPriceTrigger

                                if (showPriceLine) {
                                    val detectedPrice = WebPageContentFetcher.extractPrice(res.content)
                                    val detectedCurrency = WebPageContentFetcher.extractCurrencySymbol(res.content)

                                    Text(
                                        text = if (detectedPrice != null) {
                                            stringResource(
                                                R.string.price_detected,
                                                WebPageContentFetcher.formatPrice(detectedPrice, detectedCurrency)
                                            )
                                        } else {
                                            stringResource(R.string.price_not_found)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (detectedPrice != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (showPriceLine && showStockLine) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                if (showStockLine) {
                                    val detectedStock = WebPageContentFetcher.extractStockStatus(res.content)
                                    val stockLabel = when (detectedStock) {
                                        StockStatus.IN_STOCK -> stringResource(R.string.stock_in_stock)
                                        StockStatus.OUT_OF_STOCK -> stringResource(R.string.stock_out_of_stock)
                                        StockStatus.PRE_ORDER -> stringResource(R.string.stock_preorder)
                                        StockStatus.UNKNOWN -> stringResource(R.string.stock_unknown)
                                    }

                                    Text(
                                        text = stringResource(R.string.stock_status_label, stockLabel),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when (detectedStock) {
                                            StockStatus.IN_STOCK -> MutateStatusColors.active()
                                            StockStatus.OUT_OF_STOCK -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                val emptyFallback = resolveInlineTestEmptyMessage(testedPage, res)
                                val hasValidContent = res.content.isNotBlank() && !res.regexInvalid && res.regexMatched != false
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (hasValidContent) res.content else emptyFallback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasValidContent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            is FetchResult.NotModified -> {
                                Text(
                                    text = stringResource(R.string.diff_http_304),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is FetchResult.Failure -> {
                                Text(
                                    text = stringResource(R.string.request_error),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = res.error.localizedMessage(resources),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteKeywordsConditionsSheet(
    initialKeywords: String,
    initialKeywordDisappeared: String,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String, keywords: String, keywordDisappeared: String) -> WebPage,
    onApplyAndDismiss: (appeared: String, disappeared: String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var tempKeywordAppeared by rememberSaveable { mutableStateOf(initialKeywords) }
    var tempKeywordDisappeared by rememberSaveable { mutableStateOf(initialKeywordDisappeared) }
    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestResult by remember { mutableStateOf<FetchResult?>(null) }
    var testedPage by remember { mutableStateOf<WebPage?>(null) }

    LaunchedEffect(inlineTestResult) {
        if (inlineTestResult != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    MutateModalBottomSheet(
        onDismissRequest = {
            onApplyAndDismiss(tempKeywordAppeared.trim(), tempKeywordDisappeared.trim())
        }
    ) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.condition_group_keywords),
            subtitle = stringResource(R.string.condition_hint_keywords),
            scrollState = scrollState,
            hasImeInput = true,
            headerBottomPadding = 10.dp,
            bodyTopPadding = 0.dp
        ) {

            MutateTextField(
                value = tempKeywordAppeared,
                onValueChange = { tempKeywordAppeared = it },
                label = stringResource(R.string.trigger_name_keyword_appeared),
                trailingIcon = if (tempKeywordAppeared.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tempKeywordAppeared = ""
                                inlineTestResult = null
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            MutateTextField(
                value = tempKeywordDisappeared,
                onValueChange = { tempKeywordDisappeared = it },
                label = stringResource(R.string.trigger_name_keyword_disappeared),
                trailingIcon = if (tempKeywordDisappeared.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tempKeywordDisappeared = ""
                                inlineTestResult = null
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.action_test_extraction_short),
                icon = Icons.Outlined.Visibility,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val formattedUrl = onRequireValidUrl()
                    if (formattedUrl != null && !isInlineTesting) {
                        onRunWithLocalNetwork(formattedUrl) {
                            val testPage = onBuildTestPage(
                                formattedUrl,
                                tempKeywordAppeared.trim(),
                                tempKeywordDisappeared.trim()
                            )
                            coroutineScope.launch {
                                isInlineTesting = true
                                testedPage = testPage
                                val res = withContext(Dispatchers.IO) {
                                    WebPageContentFetcher.fetchContent(testPage, context)
                                }
                                inlineTestResult = res
                                isInlineTesting = false
                            }
                        }
                    }
                }
            )

            if (inlineTestResult != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (val res = inlineTestResult) {
                            is FetchResult.Success -> {
                                val appearedList = tempKeywordAppeared.split(",", ";")
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                appearedList.forEach { kw ->
                                    val found = res.content.contains(kw, ignoreCase = true)
                                    Text(
                                        text = stringResource(
                                            if (found) R.string.keyword_found_in_text else R.string.keyword_not_found_in_text,
                                            kw
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (found) MutateStatusColors.active() else MaterialTheme.colorScheme.error
                                    )
                                }

                                val disappearedList = tempKeywordDisappeared.split(",", ";")
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                disappearedList.forEach { kw ->
                                    val found = res.content.contains(kw, ignoreCase = true)
                                    Text(
                                        text = stringResource(
                                            if (found) R.string.keyword_found_in_text else R.string.keyword_not_found_in_text,
                                            kw
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (found) MutateStatusColors.active() else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val emptyFallback = resolveInlineTestEmptyMessage(testedPage, res)
                                val hasValidContent = res.content.isNotBlank() && !res.regexInvalid && res.regexMatched != false
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (hasValidContent) res.content else emptyFallback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasValidContent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            is FetchResult.NotModified -> {
                                Text(
                                    text = stringResource(R.string.diff_http_304),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is FetchResult.Failure -> {
                                Text(
                                    text = res.error.localizedMessage(resources),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteNumericConditionsSheet(
    initialLessThan: String,
    initialGreaterThan: String,
    selectedTriggerTypes: Set<TriggerType>,
    onToggleIncreased: () -> Unit,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String, numericLess: String, numericGreater: String) -> WebPage,
    onApplyAndDismiss: (less: String, greater: String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var tempNumericLessThan by rememberSaveable { mutableStateOf(initialLessThan) }
    var tempNumericGreaterThan by rememberSaveable { mutableStateOf(initialGreaterThan) }
    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestResult by remember { mutableStateOf<FetchResult?>(null) }
    var testedPage by remember { mutableStateOf<WebPage?>(null) }

    LaunchedEffect(inlineTestResult) {
        if (inlineTestResult != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    MutateModalBottomSheet(
        onDismissRequest = {
            focusManager.clearFocus()
            onApplyAndDismiss(tempNumericLessThan.trim(), tempNumericGreaterThan.trim())
        }
    ) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.condition_group_numeric),
            subtitle = stringResource(R.string.condition_hint_numeric),
            scrollState = scrollState,
            hasImeInput = true,
            headerBottomPadding = 10.dp,
            bodyTopPadding = 0.dp
        ) {

            val isIncreasedSelected = TriggerType.NUMERIC_INCREASED in selectedTriggerTypes
            val numericChipItems = listOf(
                MutateChipItem(
                    key = TriggerType.NUMERIC_INCREASED.code,
                    label = stringResource(R.string.trigger_name_numeric_increased),
                    selected = isIncreasedSelected,
                    onClick = onToggleIncreased
                )
            )
            MutateExpressiveChipFlow(
                items = numericChipItems,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            MutateTextField(
                value = tempNumericLessThan,
                onValueChange = { tempNumericLessThan = it.replace(',', '.') },
                label = stringResource(R.string.trigger_name_numeric_less),
                placeholder = stringResource(R.string.threshold_less_placeholder),
                trailingIcon = if (tempNumericLessThan.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tempNumericLessThan = ""
                                inlineTestResult = null
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            MutateTextField(
                value = tempNumericGreaterThan,
                onValueChange = { tempNumericGreaterThan = it.replace(',', '.') },
                label = stringResource(R.string.trigger_name_numeric_greater),
                placeholder = stringResource(R.string.threshold_greater_placeholder),
                trailingIcon = if (tempNumericGreaterThan.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tempNumericGreaterThan = ""
                                inlineTestResult = null
                            },
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.action_test_extraction_short),
                icon = Icons.Outlined.Visibility,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val formattedUrl = onRequireValidUrl()
                    if (formattedUrl != null && !isInlineTesting) {
                        onRunWithLocalNetwork(formattedUrl) {
                            val testPage = onBuildTestPage(
                                formattedUrl,
                                tempNumericLessThan.trim(),
                                tempNumericGreaterThan.trim()
                            )
                            coroutineScope.launch {
                                isInlineTesting = true
                                testedPage = testPage
                                val res = withContext(Dispatchers.IO) {
                                    WebPageContentFetcher.fetchContent(testPage, context)
                                }
                                inlineTestResult = res
                                isInlineTesting = false
                            }
                        }
                    }
                }
            )

            if (inlineTestResult != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (val res = inlineTestResult) {
                            is FetchResult.Success -> {
                                val num = WebPageContentFetcher.extractNumber(res.content)
                                Text(
                                    text = if (num != null) {
                                        stringResource(R.string.extracted_number, num.toString())
                                    } else {
                                        stringResource(R.string.number_not_found)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (num != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                val emptyFallback = resolveInlineTestEmptyMessage(testedPage, res)
                                val hasValidContent = res.content.isNotBlank() && !res.regexInvalid && res.regexMatched != false
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (hasValidContent) res.content else emptyFallback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasValidContent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            is FetchResult.NotModified -> {
                                Text(
                                    text = stringResource(R.string.diff_http_304),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is FetchResult.Failure -> {
                                Text(
                                    text = res.error.localizedMessage(resources),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteElementsConditionsSheet(
    selectedTriggerTypes: Set<TriggerType>,
    onUpdateTriggers: (Set<TriggerType>) -> Unit,
    onRequireValidUrl: () -> String?,
    onRunWithLocalNetwork: (targetUrl: String, action: () -> Unit) -> Unit = { _, action -> action() },
    onBuildTestPage: (formattedUrl: String) -> WebPage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var isInlineTesting by remember { mutableStateOf(false) }
    var inlineTestResult by remember { mutableStateOf<FetchResult?>(null) }
    var testedPage by remember { mutableStateOf<WebPage?>(null) }

    LaunchedEffect(inlineTestResult) {
        if (inlineTestResult != null) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val elementItems = listOf(
        TriggerType.ITEM_COUNT to stringResource(R.string.trigger_name_item_count),
        TriggerType.NEW_FILE to stringResource(R.string.trigger_name_new_file)
    )

    MutateModalBottomSheet(onDismissRequest = onDismiss) {
        MutateSheetPinnedBody(
            title = stringResource(R.string.condition_group_elements),
            subtitle = stringResource(R.string.condition_hint_elements),
            scrollState = scrollState
        ) {

            val elementChipItems = elementItems.map { [triggerType, label] ->
                val isSelected = triggerType in selectedTriggerTypes
                MutateChipItem(
                    key = triggerType.code,
                    label = label,
                    selected = isSelected,
                    onClick = {
                        val next = if (isSelected) {
                            selectedTriggerTypes - triggerType
                        } else {
                            (selectedTriggerTypes - TriggerType.ANY_CHANGE) + triggerType
                        }
                        onUpdateTriggers(next)
                    }
                )
            }
            MutateExpressiveChipFlow(
                items = elementChipItems,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MutateUtilityActionButton(
                text = stringResource(R.string.action_test_extraction_short),
                icon = Icons.Outlined.Visibility,
                isLoading = isInlineTesting,
                fillMaxWidth = true,
                modifier = Modifier.padding(horizontal = 24.dp),
                onClick = {
                    val formattedUrl = onRequireValidUrl()
                    if (formattedUrl != null && !isInlineTesting) {
                        onRunWithLocalNetwork(formattedUrl) {
                            val testPage = onBuildTestPage(formattedUrl)
                            coroutineScope.launch {
                                isInlineTesting = true
                                testedPage = testPage
                                val res = withContext(Dispatchers.IO) {
                                    WebPageContentFetcher.fetchContent(testPage, context)
                                }
                                inlineTestResult = res
                                isInlineTesting = false
                            }
                        }
                    }
                }
            )

            if (inlineTestResult != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MutateShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (val res = inlineTestResult) {
                            is FetchResult.Success -> {
                                val hasItemCount = TriggerType.ITEM_COUNT in selectedTriggerTypes
                                val hasNewFile = TriggerType.NEW_FILE in selectedTriggerTypes
                                val showItemLine = hasItemCount || !hasNewFile

                                val itemCount = if (showItemLine) {
                                    WebPageContentFetcher.ITEM_COUNT_REGEX
                                        .find(res.content)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                } else {
                                    null
                                }

                                if (itemCount != null) {
                                    Text(
                                        text = stringResource(R.string.list_items_found, itemCount),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (hasNewFile) {
                                    val fileLines = res.content.lines().filter { line ->
                                        line.isNotBlank() &&
                                                (!hasItemCount || (!line.startsWith("Items found:") && !line.startsWith("• ")))
                                    }
                                    if (itemCount != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Text(
                                        text = if (fileLines.isNotEmpty()) {
                                            stringResource(R.string.files_found_count, fileLines.size)
                                        } else {
                                            stringResource(R.string.files_not_found)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (fileLines.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (itemCount != null || hasNewFile) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                if (res.content.isNotBlank()) {
                                    Text(
                                        text = res.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (!hasNewFile) {
                                    Text(
                                        text = resolveInlineTestEmptyMessage(testedPage, res),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            is FetchResult.NotModified -> {
                                Text(
                                    text = stringResource(R.string.diff_http_304),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is FetchResult.Failure -> {
                                Text(
                                    text = res.error.localizedMessage(resources),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            null -> {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun resolveInlineTestEmptyMessage(
    testedPage: WebPage?,
    result: FetchResult.Success
): String = when {
    result.regexInvalid -> stringResource(R.string.regex_invalid_pattern)
    testedPage?.cssSelector?.isNotBlank() == true && result.selectorMatched == false ->
        stringResource(R.string.extraction_result_empty)
    testedPage?.regexPattern?.isNotBlank() == true && result.regexMatched == false ->
        stringResource(R.string.regex_no_matches)
    testedPage?.cssSelector?.isNotBlank() == true ->
        stringResource(R.string.extraction_result_empty)
    else -> stringResource(R.string.extraction_full_page_empty)
}