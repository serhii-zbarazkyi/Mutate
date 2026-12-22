package com.serhiizbarazkyi.mutate

import com.serhiizbarazkyi.mutate.util.ContentFilterDictionary

enum class StockStatus {
    IN_STOCK,
    PRE_ORDER,
    OUT_OF_STOCK,
    UNKNOWN
}

internal object StockParser {

    fun extractStockStatus(text: String): StockStatus {
        if (text.isBlank()) return StockStatus.UNKNOWN

        val explicitMatches = listOfNotNull(
            ContentFilterDictionary.STOCK_PRE_ORDER_EXPLICIT_REGEX.find(text)?.let {
                StockStatus.PRE_ORDER to it.range.first
            },
            ContentFilterDictionary.STOCK_OUT_OF_STOCK_EXPLICIT_REGEX.find(text)?.let {
                StockStatus.OUT_OF_STOCK to it.range.first
            },
            ContentFilterDictionary.STOCK_IN_STOCK_EXPLICIT_REGEX.find(text)?.let {
                StockStatus.IN_STOCK to it.range.first
            }
        )
        if (explicitMatches.isNotEmpty()) {
            return explicitMatches.minBy { it.second }.first
        }

        val secondaryMatches = listOfNotNull(
            ContentFilterDictionary.STOCK_PRE_ORDER_SECONDARY_REGEX.find(text)?.let {
                StockStatus.PRE_ORDER to it.range.first
            },
            ContentFilterDictionary.STOCK_IN_STOCK_SECONDARY_REGEX.find(text)?.let {
                StockStatus.IN_STOCK to it.range.first
            }
        )
        if (secondaryMatches.isNotEmpty()) {
            return secondaryMatches.minBy { it.second }.first
        }

        return StockStatus.UNKNOWN
    }
}