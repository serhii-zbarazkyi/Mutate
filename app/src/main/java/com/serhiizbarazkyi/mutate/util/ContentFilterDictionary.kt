package com.serhiizbarazkyi.mutate.util

/**
 * Universal multi-language dictionary and Unicode regex patterns for web content sanitization and diff filtering.
 * Automatically handles noise fragments and relative timestamps across all human languages.
 */
object ContentFilterDictionary {

    // Common universal interface noise words across major languages
    val NOISE_WORDS: Set<String> = setOf(
        "more", "read more", "show more", "load more",
        "детальніше", "докладніше", "читати далі", "щойно", "показати більше",
        "mehr anzeigen", "weiterlesen", "plus", "lire la suite",
        "ver más", "leer más", "читать далее", "подробнее"
    )

    // Splits aggregator feeds and concatenated timestamps (bounded look-behind to satisfy Android ICU engine)
    val TIME_AGO_BOUNDARY_REGEX: Regex = Regex(
        """(?<=[\p{L}\p{M}]{2,64})\s+\d+\s+[\p{L}\p{M}]+(?:\s+[\p{L}\p{M}]+)*\s+(?:тому|ago|назад|vor|hace|il y a|fa|eze)\b""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Universal Unicode Regex matching relative time fragments in any language.
     * Detects digits combined with any letters representing time units and a past-marker.
     */
    val PURE_TIME_AGO_REGEX: Regex = Regex(
        """^\d+\s*[\p{L}\p{M}]+\s+(тому|ago|назад|vor|hace|il y a|fa|eze|minuti|ans|jours?|hours?|mins?|secs?|days?|weeks?|months?|years?|хв|год|днів|дня|день|тиж|міс|рік|років)$""",
        RegexOption.IGNORE_CASE
    )

    val STOCK_PRE_ORDER_EXPLICIT_PHRASES: List<String> = listOf(
        "оформити передзамовлення", "передзамовлення", "передзамовити",
        "оформить предзаказ", "предзаказ", "предзаказать",
        "pre-order", "preorder", "pre order",
        "w przedsprzedaży", "przedsprzedaż"
    )

    val STOCK_PRE_ORDER_SECONDARY_PHRASES: List<String> = listOf(
        "очікується поставка", "незабаром у продажу", "скоро у продажу", "скоро в продаже",
        "coming soon", "очікується", "ожидается"
    )

    val STOCK_OUT_OF_STOCK_EXPLICIT_PHRASES: List<String> = listOf(
        "повідомити, коли з'явиться", "повідомити про наявність", "уведомить о наличии",
        "недоступний для замовлення", "currently unavailable", "знято з виробництва",
        "немає в наявності", "нема в наявності", "не в наявності",
        "товар закінчився", "товар закончился", "нет в наличии",
        "chwilowo niedostępny", "brak w magazynie",
        "out of stock", "not in stock", "sold out", "not available", "unavailable",
        "закінчився", "недоступний"
    )

    val STOCK_IN_STOCK_EXPLICIT_PHRASES: List<String> = listOf(
        "готовий до відправки", "є в наявності", "в наявності",
        "есть в наличии", "в наличии",
        "додати в кошик", "в кошик", "в корзину",
        "add to cart", "in stock", "dostępny", "наявний"
    )

    val STOCK_IN_STOCK_SECONDARY_PHRASES: List<String> = listOf(
        "buy now", "available", "купити", "купить"
    )

    @Suppress("RegExpUnnecessaryNonCapturingGroup")
    private fun compilePhraseBoundaryRegex(phrases: List<String>): Regex {
        val alternation = phrases
            .sortedByDescending { it.length }
            .joinToString("|") { phrase ->
                phrase.trim()
                    .split(Regex("""\s+"""))
                    .joinToString("""\s+""") { token -> Regex.escape(token) }
            }
        return Regex("""(?<!\p{L})(?:$alternation)(?!\p{L})""", RegexOption.IGNORE_CASE)
    }

    val STOCK_PRE_ORDER_EXPLICIT_REGEX: Regex = compilePhraseBoundaryRegex(STOCK_PRE_ORDER_EXPLICIT_PHRASES)
    val STOCK_PRE_ORDER_SECONDARY_REGEX: Regex = compilePhraseBoundaryRegex(STOCK_PRE_ORDER_SECONDARY_PHRASES)
    val STOCK_OUT_OF_STOCK_EXPLICIT_REGEX: Regex = compilePhraseBoundaryRegex(STOCK_OUT_OF_STOCK_EXPLICIT_PHRASES)
    val STOCK_IN_STOCK_EXPLICIT_REGEX: Regex = compilePhraseBoundaryRegex(STOCK_IN_STOCK_EXPLICIT_PHRASES)
    val STOCK_IN_STOCK_SECONDARY_REGEX: Regex = compilePhraseBoundaryRegex(STOCK_IN_STOCK_SECONDARY_PHRASES)
}