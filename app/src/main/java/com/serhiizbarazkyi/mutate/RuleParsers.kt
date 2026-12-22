package com.serhiizbarazkyi.mutate

import org.jsoup.select.QueryParser

data class ParsedIgnoreRules(
    val cssSelectors: List<String>,
    val textPhrases: List<String>
)

internal object RuleParsers {

    const val TEXT_IGNORE_PREFIX = "text:"

    private val VALID_SIMPLE_CSS_PREFIX_REGEX = Regex("""^(?:\.[A-Za-z_-]|#[A-Za-z_-]|\[[^]]+])""")

    private val KNOWN_HTML_TAGS = setOf(
        "a", "abbr", "address", "article", "aside", "audio", "b", "bdi", "bdo", "blockquote",
        "body", "br", "button", "canvas", "caption", "cite", "code", "col", "colgroup",
        "data", "datalist", "dd", "del", "details", "dfn", "dialog", "div", "dl", "dt",
        "em", "embed", "fieldset", "figcaption", "figure", "footer", "form",
        "h1", "h2", "h3", "h4", "h5", "h6", "head", "header", "hgroup", "hr", "html",
        "i", "iframe", "img", "input", "ins", "kbd", "label", "legend", "li", "link",
        "main", "map", "mark", "menu", "meta", "meter", "nav", "noscript", "object", "ol",
        "optgroup", "option", "output", "p", "picture", "pre", "progress", "q", "rp", "rt",
        "ruby", "s", "samp", "script", "search", "section", "select", "slot", "small",
        "source", "span", "strong", "style", "sub", "summary", "sup", "svg",
        "table", "tbody", "td", "template", "textarea", "tfoot", "th", "thead", "time",
        "title", "tr", "track", "u", "ul", "var", "video", "wbr"
    )

    private val CUSTOM_ELEMENT_TAG_REGEX = Regex("""^[a-z][a-z0-9]*-[a-z0-9-]+$""")

    fun formatTextIgnoreRule(phrase: String): String {
        val cleaned = phrase.trim()
        return if (cleaned.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) {
            cleaned
        } else {
            "$TEXT_IGNORE_PREFIX$cleaned"
        }
    }

    fun stripTextIgnorePrefix(rule: String): String {
        val trimmed = rule.trim()
        return if (trimmed.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) {
            trimmed.substring(TEXT_IGNORE_PREFIX.length).trim()
        } else {
            trimmed
        }
    }

    fun parseIgnoreRules(rules: String): ParsedIgnoreRules {
        if (rules.isBlank()) return ParsedIgnoreRules(emptyList(), emptyList())

        val cssList = mutableListOf<String>()
        val phraseList = mutableListOf<String>()

        for (rawLine in rules.lines()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue

            if (line.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) {
                val phrase = line.substring(TEXT_IGNORE_PREFIX.length).trim()
                if (phrase.isNotEmpty()) {
                    phraseList.add(phrase)
                }
            } else if (isLikelyCssSelector(line)) {
                cssList.add(line)
            } else {
                phraseList.add(line)
            }
        }

        return ParsedIgnoreRules(cssList, phraseList)
    }

    fun isLikelyCssSelector(rule: String): Boolean {
        val trimmed = rule.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.startsWith(TEXT_IGNORE_PREFIX, ignoreCase = true)) return false

        if (trimmed.any { it in '\u0400'..'\u04FF' }) return false

        if (trimmed.contains("!") || trimmed.contains("?") || trimmed.contains(";") ||
            trimmed.contains("\u2026")
        ) {
            return false
        }

        val hasCssSymbols = trimmed.any { it in setOf('.', '#', '[', ']', '>', ':', '~', '+', ',', '=') }
        val tokens = trimmed.split(Regex("""\s+"""))

        if ((trimmed.startsWith(".") || trimmed.startsWith("#") || trimmed.startsWith("[")) &&
            !VALID_SIMPLE_CSS_PREFIX_REGEX.containsMatchIn(trimmed)
        ) {
            return false
        }

        if (!hasCssSymbols && (trimmed.contains("\"") || trimmed.contains("'"))) {
            return false
        }

        return try {
            QueryParser.parse(trimmed)
            hasCssSymbols || (
                    tokens.size == 1 && (
                            trimmed in KNOWN_HTML_TAGS ||
                                    CUSTOM_ELEMENT_TAG_REGEX.matches(trimmed)
                            )
                    )
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeText(rawText: String, ignoreRules: String = ""): String {
        val ignorePhrases = parseIgnoreRules(ignoreRules).textPhrases

        return rawText.lines()
            .map { line ->
                var text = line

                for (phrase in ignorePhrases) {
                    if (phrase.length >= 2) {
                        text = text.replace(phrase, "", ignoreCase = true)
                        val trimmedPunctuation = phrase.trimEnd('.', '!', '?', ';', ',')
                        if (trimmedPunctuation != phrase && trimmedPunctuation.length >= 2) {
                            text = text.replace(trimmedPunctuation, "", ignoreCase = true)
                        }
                    }
                }
                text.replace(Regex("""\s*\.\s*\."""), ".")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .trim()
    }

    fun parseTrackSelectors(cssSelector: String): List<String> {
        if (cssSelector.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        for (rawLine in cssSelector.lines()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            val current = StringBuilder()
            var parenDepth = 0
            var bracketDepth = 0
            var inSingleQuote = false
            var inDoubleQuote = false
            for (ch in line) {
                when (ch) {
                    '\'' -> if (!inDoubleQuote) inSingleQuote = !inSingleQuote
                    '"' -> if (!inSingleQuote) inDoubleQuote = !inDoubleQuote
                    '(' -> if (!inSingleQuote && !inDoubleQuote) parenDepth++
                    ')' -> if (!inSingleQuote && !inDoubleQuote && parenDepth > 0) parenDepth--
                    '[' -> if (!inSingleQuote && !inDoubleQuote) bracketDepth++
                    ']' -> if (!inSingleQuote && !inDoubleQuote && bracketDepth > 0) bracketDepth--
                }
                if (ch == ',' && !inSingleQuote && !inDoubleQuote && parenDepth == 0 && bracketDepth == 0) {
                    val token = current.toString().trim()
                    if (token.isNotEmpty()) result.add(token)
                    current.clear()
                } else {
                    current.append(ch)
                }
            }
            val tail = current.toString().trim()
            if (tail.isNotEmpty()) result.add(tail)
        }
        return result.distinct()
    }
}