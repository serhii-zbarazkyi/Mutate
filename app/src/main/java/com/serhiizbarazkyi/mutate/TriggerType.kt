package com.serhiizbarazkyi.mutate

enum class TriggerType(val code: Int) {
    ANY_CHANGE(0),
    TITLE(3),
    KEYWORD_APPEARED(1),
    KEYWORD_DISAPPEARED(2),
    PRICE_DROP(5),
    STOCK_STATUS(6),
    NEW_FILE(7),
    NUMERIC_LESS_THAN(8),
    NUMERIC_GREATER_THAN(9),
    NUMERIC_INCREASED(10),
    ITEM_COUNT(11), // Item count in list (ads / vacancies)
    PRICE_INCREASE(12),
    PRICE_ANY_CHANGE(13),
    PAGE_AVAILABLE(14);

    companion object {
        fun fromCode(code: Int): TriggerType =
            entries.find { it.code == code } ?: ANY_CHANGE
    }
}
