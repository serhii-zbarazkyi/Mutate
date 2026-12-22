package com.serhiizbarazkyi.mutate

import android.content.res.Resources
import com.serhiizbarazkyi.mutate.util.generateDiff

internal object TriggerEvaluator {

    const val TITLE_LINE_PREFIX = "Title:"
    val ITEM_COUNT_REGEX = Regex("""(?i)Items found:\s*(\d+)""")

    fun hasContentChanged(page: WebPage, previousContent: String, newContent: String): Boolean {
        val activeTriggers = page.getActiveTriggerTypes().ifEmpty { setOf(TriggerType.ANY_CHANGE) }
        val isPageBecameAvailable = TriggerType.PAGE_AVAILABLE in activeTriggers &&
                page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
        if (isPageBecameAvailable) return true

        val cleanOld = RuleParsers.sanitizeText(previousContent, page.ignoreSelector)
        val cleanNew = RuleParsers.sanitizeText(newContent, page.ignoreSelector)

        if (cleanOld.isEmpty() || cleanNew.isEmpty()) return false
        if (cleanOld == cleanNew) return false

        // Returns true if ANY of the selected triggers fired (OR-logic)
        return activeTriggers.any { trigger ->
            when (trigger) {
                TriggerType.ANY_CHANGE -> {
                    page.minChangeWords <= 0 || run {
                        val diff = generateDiff(page, cleanOld, cleanNew)
                        val totalWords: Int = (diff.added + diff.removed).sumOf { fragment: String ->
                            fragment.split(Regex("""\s+""")).count { it.isNotBlank() }
                        }
                        totalWords >= page.minChangeWords
                    }
                }
                TriggerType.TITLE -> hasTitleTriggerChanged(
                    cleanOld = cleanOld,
                    cleanNew = cleanNew,
                    singleTitleMode = activeTriggers.size == 1
                )
                TriggerType.KEYWORD_APPEARED -> {
                    val keywordsList = page.keywords.split(",", ";")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    keywordsList.any { kw ->
                        cleanNew.contains(kw, ignoreCase = true) &&
                                !cleanOld.contains(kw, ignoreCase = true)
                    }
                }
                TriggerType.KEYWORD_DISAPPEARED -> {
                    val searchWord = page.keywordDisappeared.ifBlank { page.keywords }
                    val wordsList = searchWord.split(",", ";")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    wordsList.any { kw ->
                        !cleanNew.contains(kw, ignoreCase = true) &&
                                cleanOld.contains(kw, ignoreCase = true)
                    }
                }
                TriggerType.PRICE_DROP -> {
                    val oldPrice = PriceParser.extractPrice(cleanOld)
                    val newPrice = PriceParser.extractPrice(cleanNew)
                    oldPrice != null && newPrice != null && newPrice < oldPrice
                }
                TriggerType.PRICE_INCREASE -> {
                    val oldPrice = PriceParser.extractPrice(cleanOld)
                    val newPrice = PriceParser.extractPrice(cleanNew)
                    oldPrice != null && newPrice != null && newPrice > oldPrice
                }
                TriggerType.PRICE_ANY_CHANGE -> {
                    val oldPrice = PriceParser.extractPrice(cleanOld)
                    val newPrice = PriceParser.extractPrice(cleanNew)
                    oldPrice != null && newPrice != null && newPrice != oldPrice
                }
                TriggerType.STOCK_STATUS -> {
                    val oldStock = StockParser.extractStockStatus(cleanOld)
                    val newStock = StockParser.extractStockStatus(cleanNew)
                    oldStock != newStock && oldStock != StockStatus.UNKNOWN && newStock != StockStatus.UNKNOWN
                }
                TriggerType.NEW_FILE -> {
                    val oldFiles = cleanOld.lines().filter { it.isNotBlank() }
                    val newFiles = cleanNew.lines().filter { it.isNotBlank() }
                    newFiles.any { it !in oldFiles }
                }
                TriggerType.ITEM_COUNT -> {
                    val oldCount = ITEM_COUNT_REGEX.find(cleanOld)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    val newCount = ITEM_COUNT_REGEX.find(cleanNew)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    if (oldCount != null && newCount != null) {
                        oldCount != newCount
                    } else if (oldCount == null && newCount == null) {
                        cleanOld.lines().count { it.isNotBlank() } != cleanNew.lines().count { it.isNotBlank() }
                    } else {
                        true
                    }
                }
                TriggerType.NUMERIC_LESS_THAN -> {
                    val thresholdStr = page.numericThreshold.ifBlank { page.keywords }
                    val threshold = thresholdStr.replace(',', '.').trim().toDoubleOrNull()
                    val newNum = PriceParser.extractNumber(cleanNew)
                    val oldNum = PriceParser.extractNumber(cleanOld)
                    threshold != null && newNum != null && newNum < threshold && (oldNum == null || oldNum >= threshold || newNum != oldNum)
                }
                TriggerType.NUMERIC_GREATER_THAN -> {
                    val thresholdStr = page.numericGreaterThan.ifBlank { page.numericThreshold }.ifBlank { page.keywords }
                    val threshold = thresholdStr.replace(',', '.').trim().toDoubleOrNull()
                    val newNum = PriceParser.extractNumber(cleanNew)
                    val oldNum = PriceParser.extractNumber(cleanOld)
                    threshold != null && newNum != null && newNum > threshold && (oldNum == null || oldNum <= threshold || newNum != oldNum)
                }
                TriggerType.NUMERIC_INCREASED -> {
                    val newNum = PriceParser.extractNumber(cleanNew)
                    val oldNum = PriceParser.extractNumber(cleanOld)
                    newNum != null && oldNum != null && newNum > oldNum
                }
                TriggerType.PAGE_AVAILABLE -> {
                    page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
                }
            }
        }
    }

    private fun extractTitleLine(cleanText: String, singleTitleMode: Boolean): String? {
        if (singleTitleMode) return cleanText
        val firstLine = cleanText.lineSequence().firstOrNull()?.trim().orEmpty()
        return if (firstLine.startsWith(TITLE_LINE_PREFIX)) {
            firstLine.removePrefix(TITLE_LINE_PREFIX).trim()
        } else {
            null
        }
    }

    private fun hasTitleTriggerChanged(
        cleanOld: String,
        cleanNew: String,
        singleTitleMode: Boolean
    ): Boolean {
        val oldTitle = extractTitleLine(cleanOld, singleTitleMode)
        val newTitle = extractTitleLine(cleanNew, singleTitleMode)
        return when {
            oldTitle != null && newTitle != null -> oldTitle != newTitle
            !singleTitleMode && newTitle != null -> {
                val legacyFirstLine = cleanOld.lineSequence().firstOrNull()?.trim().orEmpty()
                legacyFirstLine != newTitle
            }
            else -> cleanOld != cleanNew
        }
    }

    fun detectFiredTriggers(
        page: WebPage,
        oldContent: String,
        newContent: String,
        resources: Resources
    ): List<TriggerAttribution> {
        val cleanOld = RuleParsers.sanitizeText(oldContent, page.ignoreSelector)
        val cleanNew = RuleParsers.sanitizeText(newContent, page.ignoreSelector)
        if (cleanOld.isEmpty() || cleanNew.isEmpty() || cleanOld == cleanNew) return emptyList()

        val results = mutableListOf<TriggerAttribution>()
        val activeTriggers = page.getActiveTriggerTypes().ifEmpty { setOf(page.triggerType) }

        // 1. Keyword appeared
        if (TriggerType.KEYWORD_APPEARED in activeTriggers || page.triggerType == TriggerType.KEYWORD_APPEARED) {
            val keywordsList = page.keywords.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }
            for (kw in keywordsList) {
                if (cleanNew.contains(kw, ignoreCase = true) && !cleanOld.contains(kw, ignoreCase = true)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.KEYWORD_APPEARED,
                        title = resources.getString(R.string.trigger_name_keyword_appeared),
                        detail = kw
                    ))
                }
            }
        }

        // 2. Keyword disappeared
        if (TriggerType.KEYWORD_DISAPPEARED in activeTriggers || page.triggerType == TriggerType.KEYWORD_DISAPPEARED) {
            val searchWord = page.keywordDisappeared.ifBlank { page.keywords }
            val wordsList = searchWord.split(",", ";").map { it.trim() }.filter { it.isNotBlank() }
            for (kw in wordsList) {
                if (!cleanNew.contains(kw, ignoreCase = true) && cleanOld.contains(kw, ignoreCase = true)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.KEYWORD_DISAPPEARED,
                        title = resources.getString(R.string.trigger_name_keyword_disappeared),
                        detail = kw
                    ))
                }
            }
        }

        // 3. Price changes
        val oldPrice = PriceParser.extractPrice(cleanOld)
        val newPrice = PriceParser.extractPrice(cleanNew)
        val currency = PriceParser.extractCurrencySymbol(cleanNew.takeIf { it.isNotBlank() } ?: cleanOld)
        if (oldPrice != null && newPrice != null && oldPrice != newPrice) {
            val oldFmt = PriceParser.formatPrice(oldPrice, currency)
            val newFmt = PriceParser.formatPrice(newPrice, currency)
            if (newPrice < oldPrice && (TriggerType.PRICE_DROP in activeTriggers || page.triggerType == TriggerType.PRICE_DROP)) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.PRICE_DROP,
                    title = resources.getString(R.string.trigger_name_price_drop),
                    detail = "$oldFmt \u2794 $newFmt"
                ))
            } else if (newPrice > oldPrice && (TriggerType.PRICE_INCREASE in activeTriggers || page.triggerType == TriggerType.PRICE_INCREASE)) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.PRICE_INCREASE,
                    title = resources.getString(R.string.trigger_name_price_increase),
                    detail = "$oldFmt \u2794 $newFmt"
                ))
            } else if (TriggerType.PRICE_ANY_CHANGE in activeTriggers || page.triggerType == TriggerType.PRICE_ANY_CHANGE) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.PRICE_ANY_CHANGE,
                    title = resources.getString(R.string.trigger_name_price_any_change),
                    detail = "$oldFmt \u2794 $newFmt"
                ))
            }
        }

        // 4. Stock status
        if (TriggerType.STOCK_STATUS in activeTriggers || page.triggerType == TriggerType.STOCK_STATUS) {
            val oldStock = StockParser.extractStockStatus(cleanOld)
            val newStock = StockParser.extractStockStatus(cleanNew)
            if (oldStock != newStock && oldStock != StockStatus.UNKNOWN && newStock != StockStatus.UNKNOWN) {
                val label = when (newStock) {
                    StockStatus.IN_STOCK -> resources.getString(R.string.stock_in_stock)
                    StockStatus.PRE_ORDER -> resources.getString(R.string.stock_preorder)
                    else -> resources.getString(R.string.stock_out_of_stock)
                }
                results.add(TriggerAttribution(
                    triggerType = TriggerType.STOCK_STATUS,
                    title = resources.getString(R.string.trigger_name_stock),
                    detail = label
                ))
            }
        }

        // 5. Item count
        if (TriggerType.ITEM_COUNT in activeTriggers || page.triggerType == TriggerType.ITEM_COUNT) {
            val oldCount = ITEM_COUNT_REGEX.find(cleanOld)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val newCount = ITEM_COUNT_REGEX.find(cleanNew)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val resolvedOld = oldCount ?: cleanOld.lines().count { it.isNotBlank() }
            val resolvedNew = newCount ?: cleanNew.lines().count { it.isNotBlank() }
            if (resolvedOld != resolvedNew) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.ITEM_COUNT,
                    title = resources.getString(R.string.trigger_name_item_count),
                    detail = "$resolvedOld \u2794 $resolvedNew"
                ))
            }
        }

        // 6. Numeric triggers
        val oldNum = PriceParser.extractNumber(cleanOld)
        val newNum = PriceParser.extractNumber(cleanNew)
        if (newNum != null) {
            if (TriggerType.NUMERIC_LESS_THAN in activeTriggers || page.triggerType == TriggerType.NUMERIC_LESS_THAN) {
                val threshold = page.numericThreshold.ifBlank { page.keywords }
                    .replace(',', '.').trim().toDoubleOrNull()
                if (threshold != null && newNum < threshold && (oldNum == null || oldNum >= threshold || newNum != oldNum)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.NUMERIC_LESS_THAN,
                        title = resources.getString(R.string.trigger_name_numeric_less),
                        detail = if (oldNum != null) "$oldNum \u2794 $newNum" else "$newNum"
                    ))
                }
            }
            if (TriggerType.NUMERIC_GREATER_THAN in activeTriggers || page.triggerType == TriggerType.NUMERIC_GREATER_THAN) {
                val threshold = page.numericGreaterThan.ifBlank { page.numericThreshold }.ifBlank { page.keywords }
                    .replace(',', '.').trim().toDoubleOrNull()
                if (threshold != null && newNum > threshold && (oldNum == null || oldNum <= threshold || newNum != oldNum)) {
                    results.add(TriggerAttribution(
                        triggerType = TriggerType.NUMERIC_GREATER_THAN,
                        title = resources.getString(R.string.trigger_name_numeric_greater),
                        detail = if (oldNum != null) "$oldNum \u2794 $newNum" else "$newNum"
                    ))
                }
            }
            if ((TriggerType.NUMERIC_INCREASED in activeTriggers || page.triggerType == TriggerType.NUMERIC_INCREASED) &&
                oldNum != null && newNum > oldNum
            ) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.NUMERIC_INCREASED,
                    title = resources.getString(R.string.trigger_name_numeric_increased),
                    detail = "$oldNum \u2794 $newNum"
                ))
            }
        }

        // 7. New file
        if (TriggerType.NEW_FILE in activeTriggers || page.triggerType == TriggerType.NEW_FILE) {
            val oldFiles = cleanOld.lines().filter { it.isNotBlank() }.toHashSet()
            val addedFiles = cleanNew.lines().filter { it.isNotBlank() && it !in oldFiles }
            if (addedFiles.isNotEmpty()) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.NEW_FILE,
                    title = resources.getString(R.string.trigger_name_new_file),
                    detail = "+${addedFiles.size}"
                ))
            }
        }

        // 8. Title change
        if (TriggerType.TITLE in activeTriggers || page.triggerType == TriggerType.TITLE) {
            val singleTitleMode = activeTriggers.size == 1
            if (hasTitleTriggerChanged(cleanOld, cleanNew, singleTitleMode)) {
                val detailText = if (singleTitleMode) {
                    generateDiff(page, cleanOld, cleanNew).added.firstOrNull().orEmpty()
                } else {
                    extractTitleLine(cleanNew, singleTitleMode = false).orEmpty()
                }
                results.add(TriggerAttribution(
                    triggerType = TriggerType.TITLE,
                    title = resources.getString(R.string.trigger_name_title),
                    detail = detailText
                ))
            }
        }

        // 9. Base changes
        if (results.isEmpty() && (TriggerType.ANY_CHANGE in activeTriggers || page.triggerType == TriggerType.ANY_CHANGE)) {
            val diff = generateDiff(page, cleanOld, cleanNew)
            if (!diff.isUnchanged && !diff.isFirstRun) {
                results.add(TriggerAttribution(
                    triggerType = TriggerType.ANY_CHANGE,
                    title = resources.getString(R.string.trigger_name_any_change),
                    detail = "+${diff.added.size} / -${diff.removed.size}"
                ))
            }
        }

        return results
    }
}