package com.serhiizbarazkyi.mutate

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class PriceCandidate(
    val value: Double,
    val score: Int,
    val raw: String
)

internal object PriceParser {

    private val PRICE_NUMBER_REGEX = Regex(
        """(?<!\d)(\d{1,3}(?:[ \t\u00A0\u202F\u2009.,]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)(?!\d)"""
    )
    private val CURRENCY_NEARBY_REGEX = Regex(
        """[\u20AC$\u00A3\u20B4\u20BD\u00A5\u20B9\u20BA\u20A9]|(?<!\p{L})(?:\u0433\u0440\u043D(?!\p{L})\.?|\u0440\u0443\u0431(?!\p{L})\.?|uah|usd|eur|\u0437\u043B\u043E\u0442\u0438\u0445|z\u0142|pln|gbp|czk|k\u010D|jpy|inr|try|krw|chf)(?!\p{L})""",
        RegexOption.IGNORE_CASE
    )
    private val KEYWORD_NEARBY_REGEX = Regex(
        """(?<!\p{L})(?:\u0446\u0456\u043D[\u0430\u0438\u0443\u0435]|price|cost|\u0437\u0430\u0440\u0430\u0437|now|\u0432\u0441\u044C\u043E\u0433\u043E|\u0440\u0430\u0437\u043E\u043C|\u0434\u043E\s+\u0441\u043F\u043B\u0430\u0442\u0438|amount)(?!\p{L})""",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_CURRENCY_PREFIX_REGEX = Regex(
        """(?:[\u20AC$\u00A3\u20B4\u20BD\u00A5\u20B9\u20BA\u20A9]|(?<!\p{L})(?:uah|usd|eur|pln|gbp|czk|jpy|inr|try|krw|chf))[ \t\u00A0\u202F\u2009]*[:\-]?[ \t\u00A0\u202F\u2009]*$""",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_CURRENCY_SUFFIX_REGEX = Regex(
        """^[ \t\u00A0\u202F\u2009]*(?:[\u20AC$\u00A3\u20B4\u20BD\u00A5\u20B9\u20BA\u20A9]|(?:\u0433\u0440\u043D(?!\p{L})\.?|\u0440\u0443\u0431(?!\p{L})\.?|uah|usd|eur|\u0437\u043B\u043E\u0442\u0438\u0445|z\u0142|pln|gbp|czk|k\u010D|jpy|inr|try|krw|chf)(?!\p{L}))""",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_KEYWORD_PREFIX_REGEX = Regex(
        """(?<!\p{L})(?:\u0446\u0456\u043D[\u0430\u0438\u0443\u0435]|price|cost|\u0437\u0430\u0440\u0430\u0437|now|\u0432\u0441\u044C\u043E\u0433\u043E|\u0440\u0430\u0437\u043E\u043C|\u0434\u043E\s+\u0441\u043F\u043B\u0430\u0442\u0438|amount)[ \t\u00A0\u202F\u2009]*[:=\-]?[ \t\u00A0\u202F\u2009]*$""",
        RegexOption.IGNORE_CASE
    )
    private val DELIVERY_LINE_REGEX = Regex(
        """(?<!\p{L})(?:delivery|shipping|postage|freight|\u0434\u043E\u0441\u0442\u0430\u0432\u043A[\u0430\u0438\u0443]|\u043F\u0435\u0440\u0435\u0441\u0438\u043B\u043A[\u0430\u0438])(?!\p{L})""",
        RegexOption.IGNORE_CASE
    )
    private val NUMBER_EXTRACT_REGEX = Regex(
        """(?<![\d-])(-?(?:\d{1,3}(?:[ \t\u00A0\u202F\u2009.,]\d{3})*(?:[.,]\d+)?|\d+(?:[.,]\d+)?))(?!\d)"""
    )

    /**
     * Prefers an explicit price candidate before falling back to the first numeric token,
     * preserving threshold monitoring on snippets that mix stock counts with currency prices.
     */
    fun extractNumber(text: String): Double? {
        val price = extractPrice(text)
        if (price != null) return price

        val cleaned = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2009', ' ')

        val match = NUMBER_EXTRACT_REGEX.find(cleaned) ?: return null
        val raw = match.value.trim()
        val isNegative = raw.startsWith("-")
        val unsigned = if (isNegative) raw.substring(1) else raw
        val parsed = parsePriceNumber(unsigned) ?: return null
        return if (isNegative) -parsed else parsed
    }

    fun extractPrice(text: String): Double? {
        val candidates = extractPriceCandidates(text)
        if (candidates.isEmpty()) return null
        val bestScore = candidates.maxOf { it.score }
        val top = candidates.filter { it.score == bestScore }.map { it.value }
        return top.minOrNull()
    }

    fun extractCurrencySymbol(text: String): String {
        if (text.isBlank()) return ""
        val cleaned = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2009', ' ')

        val match = CURRENCY_NEARBY_REGEX.find(cleaned)?.value?.lowercase() ?: return ""
        return when {
            match.contains("$") || match.contains("usd") -> "$"
            match.contains("\u20AC") || match.contains("eur") -> "\u20AC"
            match.contains("\u00A3") || match.contains("gbp") -> "\u00A3"
            match.contains("z\u0142") || match.contains("\u0437\u043B\u043E\u0442\u0438\u0445") || match.contains("pln") -> "z\u0142"
            match.contains("k\u010D") || match.contains("czk") -> "K\u010D"
            match.contains("\u20B4") || match.contains("\u0433\u0440\u043D") || match.contains("uah") -> "\u20B4"
            match.contains("\u20BD") || match.contains("\u0440\u0443\u0431") -> "\u20BD"
            match.contains("\u00A5") || match.contains("jpy") -> "\u00A5"
            match.contains("\u20B9") || match.contains("inr") -> "\u20B9"
            match.contains("\u20BA") || match.contains("try") -> "\u20BA"
            match.contains("\u20A9") || match.contains("krw") -> "\u20A9"
            match.contains("chf") -> "CHF"
            else -> ""
        }
    }

    fun formatPrice(price: Double?, currency: String = ""): String {
        if (price == null) return "0"
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ' '
            decimalSeparator = '.'
        }
        val df = DecimalFormat("#,##0.##", symbols)
        val formatted = df.format(price)
        return when {
            currency.isBlank() -> formatted
            currency == "$" || currency == "\u00A3" || currency == "\u20AC" -> "$currency$formatted"
            else -> "$formatted $currency"
        }
    }

    fun extractPriceCandidates(text: String): List<PriceCandidate> {
        if (text.isBlank()) return emptyList()

        val cleaned = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u2009', ' ')

        val results = mutableListOf<PriceCandidate>()

        for (match in PRICE_NUMBER_REGEX.findAll(cleaned)) {
            val raw = match.value
            val start = match.range.first
            val endExclusive = match.range.last + 1

            val after = cleaned.substring(endExclusive, minOf(cleaned.length, endExclusive + 4)).trimStart()
            if (after.startsWith("%")) continue

            val value = parsePriceNumber(raw) ?: continue
            if (value <= 0.0) continue

            val lineStart = if (start == 0) {
                0
            } else {
                cleaned.lastIndexOf('\n', startIndex = start - 1) + 1
            }
            val lineEnd = cleaned.indexOf('\n', startIndex = endExclusive).let { idx ->
                if (idx == -1) cleaned.length else idx
            }
            val lineBefore = cleaned.substring(lineStart, start)
            val lineAfter = cleaned.substring(endExclusive, lineEnd)
            val lineText = cleaned.substring(lineStart, lineEnd)

            val hasDirectCurrency = DIRECT_CURRENCY_PREFIX_REGEX.containsMatchIn(lineBefore) ||
                    DIRECT_CURRENCY_SUFFIX_REGEX.containsMatchIn(lineAfter)

            val ctxStart = maxOf(lineStart, start - 20)
            val ctxEnd = minOf(lineEnd, endExclusive + 20)
            val context = cleaned.substring(ctxStart, ctxEnd)
            val hasDirectKeyword = DIRECT_KEYWORD_PREFIX_REGEX.containsMatchIn(lineBefore)
            val hasKeyword = hasDirectKeyword || KEYWORD_NEARBY_REGEX.containsMatchIn(context)

            // Ignore candidate if neither an adjacent currency symbol nor a price keyword is present
            if (!hasDirectCurrency && !hasKeyword) {
                continue
            }

            // Reject calendar years (e.g. 2024, 2025) and bare article/SKU numbers
            // unless an explicit currency symbol is directly attached.
            if (!hasDirectCurrency && value in 1900.0..2099.0 && value == value.toInt().toDouble()) continue
            if (!hasDirectCurrency && value >= 1_000_000.0) continue

            var score = 0
            if (hasDirectCurrency) score += 5
            if (hasDirectKeyword) {
                score += 3
            } else if (hasKeyword) {
                score += 1
            }
            if (value in 1.0..500_000.0) score += 1
            if (DELIVERY_LINE_REGEX.containsMatchIn(lineText)) score -= 2

            results += PriceCandidate(value, score, raw)
        }

        return results
    }

    fun parsePriceNumber(raw: String): Double? {
        var s = raw.replace(Regex("""[\s\u00A0\u202F\u2009]"""), "")
        val hasComma = s.contains(',')
        val hasDot = s.contains('.')

        s = when {
            hasComma && hasDot -> {
                // Both comma and dot are present: the last one is the decimal separator
                if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
                    // EU format: 1.250.000,50 -> 1250000.50
                    s.replace(".", "").replace(",", ".")
                } else {
                    // US format: 1,250,000.50 -> 1250000.50
                    s.replace(",", "")
                }
            }
            hasComma -> {
                val parts = s.split(',')
                if (parts.size > 1 && parts.drop(1).all { it.length == 3 } && parts[0] != "0") {
                    // Thousands separator: 1,299 or 1,250,000 (excluding 0,005)
                    s.replace(",", "")
                } else if (parts.size == 2) {
                    // Decimal separator: 12,99 or 0,005
                    s.replace(",", ".")
                } else {
                    // Fallback for irregular comma placement
                    s.replace(",", "")
                }
            }
            hasDot -> {
                val parts = s.split('.')
                if (parts.size > 2 && parts.drop(1).all { it.length == 3 }) {
                    // Multiple dots as thousands separator: 1.250.000 -> 1250000
                    s.replace(".", "")
                } else if (parts.size == 2 && parts[1].length == 3 && parts[0].length in 1..3 && parts[0] != "0") {
                    // Single dot with exactly 3 digits after it (excluding leading 0): 1.299 -> 1299
                    s.replace(".", "")
                } else {
                    // Standard decimal dot: 1299.50, 45.5, or 0.005
                    s
                }
            }
            else -> s
        }

        return s.toDoubleOrNull()
    }
}