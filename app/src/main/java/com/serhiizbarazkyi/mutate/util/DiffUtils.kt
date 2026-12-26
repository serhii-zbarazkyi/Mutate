package com.serhiizbarazkyi.mutate.util

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import androidx.core.net.toUri
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.WebPageContentFetcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.text.DecimalFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class LocaleFormatters(
    val locale: Locale,
    val readable: DateTimeFormatter,
    val timeOnly: DateTimeFormatter,
    val sinceSameYear: DateTimeFormatter,
    val sinceOtherYear: DateTimeFormatter
)

@Volatile
private var cachedFormatters: LocaleFormatters? = null

private fun getFormatters(): LocaleFormatters {
    val locale = Locale.getDefault()
    val current = cachedFormatters
    if (current != null && current.locale == locale) {
        return current
    }
    val created = LocaleFormatters(
        locale = locale,
        readable = DateTimeFormatter.ofPattern("dd MMM, HH:mm", locale),
        timeOnly = DateTimeFormatter.ofPattern("HH:mm", locale),
        sinceSameYear = DateTimeFormatter.ofPattern("d MMM, HH:mm", locale),
        sinceOtherYear = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
    )
    cachedFormatters = created
    return created
}

fun formatReadableTimestamp(
    timestamp: Long,
    context: Context
): String = formatReadableTimestamp(timestamp, context.resources)

fun formatReadableTimestamp(
    timestamp: Long,
    resources: Resources,
    lowercaseFirst: Boolean = false
): String {
    if (timestamp == 0L) return "—"

    val formatters = getFormatters()
    val zoneId = ZoneId.systemDefault()
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    if (diff < 0) {
        return Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDateTime()
            .format(formatters.readable)
    }

    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)

    val raw = when {
        minutes < 1 -> resources.getString(R.string.just_now)
        minutes < 60 -> resources.getString(R.string.time_min_ago, minutes)
        hours < 6 -> resources.getString(R.string.time_hr_ago, hours)
        else -> {
            val dateTime = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDateTime()
            val today = LocalDate.now(zoneId)
            val day = dateTime.toLocalDate()
            val timeFormatted = dateTime.format(formatters.timeOnly)

            when (day) {
                today -> "${resources.getString(R.string.today)}, $timeFormatted"
                today.minusDays(1) -> "${resources.getString(R.string.yesterday)}, $timeFormatted"
                else -> dateTime.format(formatters.readable)
            }
        }
    }

    return if (lowercaseFirst) {
        raw.replaceFirstChar { it.lowercase(formatters.locale) }
    } else {
        raw
    }
}

fun formatAbsoluteTimestamp(timestamp: Long): String {
    if (timestamp <= 0L) return "—"
    val formatters = getFormatters()
    val dateTime = Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    return dateTime.format(formatters.sinceOtherYear)
}

fun formatSinceTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return "—"
    val formatters = getFormatters()
    val zoneId = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDateTime()
    val today = LocalDate.now(zoneId)
    val day = dateTime.toLocalDate()

    return when {
        day == today -> dateTime.format(formatters.timeOnly)
        dateTime.year == today.year -> dateTime.format(formatters.sinceSameYear)
        else -> dateTime.format(formatters.sinceOtherYear)
    }
}

fun formatScheduleDays(scheduleDays: Int, resources: Resources): String {
    return when (scheduleDays) {
        127 -> resources.getString(R.string.schedule_daily)
        31 -> resources.getString(R.string.schedule_weekdays)
        96 -> resources.getString(R.string.schedule_weekend)
        else -> {
            val locale = Locale.getDefault()
            val selectedLabels = (1..7).mapNotNull { dayValue ->
                val mask = 1 shl (dayValue - 1)
                if ((scheduleDays and mask) != 0) {
                    DayOfWeek.of(dayValue)
                        .getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                        .replaceFirstChar { ch -> ch.titlecase(locale) }
                } else {
                    null
                }
            }
            if (selectedLabels.isNotEmpty()) {
                selectedLabels.joinToString(", ")
            } else {
                resources.getString(R.string.schedule_selected_days)
            }
        }
    }
}

enum class PageStatusTone {
    NORMAL,
    CHANGED,
    ERROR
}

data class PageStatusDisplay(
    val primaryText: String,
    val primaryTone: PageStatusTone,
    val secondaryText: String? = null
)

fun buildPageStatusDisplay(page: WebPage, resources: Resources): PageStatusDisplay {
    val hasNetworkError = page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0
    val checkedLine = if (page.lastChecked > 0L) {
        resources.getString(
            R.string.status_checked_at,
            formatReadableTimestamp(page.lastChecked, resources, lowercaseFirst = true)
        )
    } else {
        null
    }

    val pausedLine = if (page.lastChecked > 0L) {
        resources.getString(
            R.string.status_paused_since,
            formatSinceTimestamp(page.lastChecked)
        )
    } else {
        resources.getString(R.string.status_paused)
    }

    return when {
        page.lastChecked == 0L -> PageStatusDisplay(
            primaryText = if (page.isActive) {
                resources.getString(R.string.status_not_checked_yet)
            } else {
                resources.getString(R.string.status_paused)
            },
            primaryTone = PageStatusTone.NORMAL
        )

        hasNetworkError -> {
            val errorTime = if (page.errorSince > 0L) page.errorSince else page.lastChecked
            val errorLabel = formatStatusCodeLabel(page.lastStatusCode, resources)
            val errorText = resources.getString(
                R.string.status_error_since,
                errorLabel,
                formatSinceTimestamp(errorTime)
            )
            val secondary = when {
                !page.isActive -> if ((page.lastChecked - errorTime) >= 60_000L) pausedLine else resources.getString(R.string.status_paused)
                (page.lastChecked - errorTime) >= 60_000L -> checkedLine
                else -> null
            }
            PageStatusDisplay(
                primaryText = errorText,
                primaryTone = if (page.hasUnreadError) PageStatusTone.ERROR else PageStatusTone.NORMAL,
                secondaryText = secondary
            )
        }

        page.hasChanges -> {
            val changedTime = if (page.lastChangedAt > 0L) page.lastChangedAt else page.lastChecked
            val changedText = resources.getString(
                R.string.status_changed_at,
                formatReadableTimestamp(changedTime, resources, lowercaseFirst = true)
            )
            val secondary = when {
                !page.isActive -> if ((page.lastChecked - changedTime) >= 60_000L) pausedLine else resources.getString(R.string.status_paused)
                (page.lastChecked - changedTime) >= 60_000L -> checkedLine
                else -> null
            }
            PageStatusDisplay(
                primaryText = changedText,
                primaryTone = PageStatusTone.CHANGED,
                secondaryText = secondary
            )
        }

        !page.isActive -> PageStatusDisplay(
            primaryText = pausedLine,
            primaryTone = PageStatusTone.NORMAL
        )

        else -> PageStatusDisplay(
            primaryText = checkedLine ?: resources.getString(R.string.status_not_checked_yet),
            primaryTone = PageStatusTone.NORMAL
        )
    }
}

fun getDomain(url: String): String {
    val extracted = LocalNetworkHelper.extractHost(url).removePrefix("www.")
    return extracted.ifBlank { url }
}

private val TRACKING_QUERY_PARAMS = setOf(
    "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id", "utm_reader", "utm_name",
    "fbclid", "gclid", "yclid", "dclid", "msclkid", "twclid", "igshid",
    "mc_eid", "mc_cid", "_hsenc", "_hsmi", "_openstat",
    "adjust_campaign", "adjust_adgroup", "adjust_creative", "adjust_tracker"
)

fun isValidSiteUrlInput(rawUrl: String): Boolean {
    val cleaned = sanitizeUrl(rawUrl.trim())
    if (cleaned.isBlank() || cleaned.contains(' ')) return false
    if (cleaned.contains("://") &&
        !cleaned.startsWith("http://", ignoreCase = true) &&
        !cleaned.startsWith("https://", ignoreCase = true)
    ) {
        return false
    }
    val hasScheme = cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
    val candidate = if (hasScheme) cleaned else "https://$cleaned"
    val parsed = candidate.toHttpUrlOrNull() ?: return false
    val host = parsed.host
    if (host.isBlank() || host.startsWith('.') || host.endsWith('.') || host.contains("..")) {
        return false
    }
    val hasExplicitPort = candidate.substringAfter("://")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .contains(':')
    return host.contains('.') || host.contains(':') || hasScheme || hasExplicitPort || cleaned.contains('/')
}

fun ensureHttpScheme(rawUrl: String): String {
    val cleaned = sanitizeUrl(rawUrl.trim())
    return if (!cleaned.startsWith("http://", ignoreCase = true) &&
        !cleaned.startsWith("https://", ignoreCase = true)
    ) {
        "https://$cleaned"
    } else {
        cleaned
    }
}

fun isHttpOrHttpsUrl(rawUrl: String): Boolean {
    val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
    return parsed.scheme == "http" || parsed.scheme == "https"
}

fun openExternalHttpUrl(
    context: Context,
    rawUrl: String,
    onError: () -> Unit
) {
    val trimmed = rawUrl.trim()
    if (!isHttpOrHttpsUrl(trimmed)) {
        onError()
        return
    }
    try {
        val uri = trimmed.toUri()
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") {
            onError()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onError()
    }
}

private val GOOGLE_REDIRECT_HOST_REGEX = Regex(
    """^(?:www\.)?google\.(?:com|[a-z]{2}|com\.[a-z]{2}|co\.[a-z]{2})$"""
)

private fun unwrapGoogleRedirectUrl(rawUrl: String): String? {
    val parsed = rawUrl.toHttpUrlOrNull() ?: return null
    if (parsed.scheme != "http" && parsed.scheme != "https") return null
    if (parsed.encodedPath != "/url") return null
    if (!GOOGLE_REDIRECT_HOST_REGEX.matches(parsed.host.lowercase(Locale.ROOT))) return null

    val target = parsed.queryParameter("q")?.trim()?.takeIf { it.isNotEmpty() }
        ?: parsed.queryParameter("url")?.trim()?.takeIf { it.isNotEmpty() }
        ?: return null

    return target.takeIf { isHttpOrHttpsUrl(it) }
}

fun sanitizeUrl(rawUrl: String): String {
    val initial = rawUrl.trim()
    if (initial.isBlank() || !initial.contains("?")) return initial

    val trimmed = unwrapGoogleRedirectUrl(initial) ?: initial
    if (!trimmed.contains("?")) return trimmed

    val base = trimmed.substringBefore("?")
    val queryStringAndHash = trimmed.substringAfter("?")
    val queryString = queryStringAndHash.substringBefore("#")
    val fragment = if (queryStringAndHash.contains("#")) "#" + queryStringAndHash.substringAfter("#") else ""

    val cleanQueryParams = queryString.split("&")
        .filter { param ->
            val key = param.substringBefore("=").lowercase(Locale.ROOT)
            param.isNotBlank() && key !in TRACKING_QUERY_PARAMS
        }

    return if (cleanQueryParams.isEmpty()) {
        base + fragment
    } else {
        base + "?" + cleanQueryParams.joinToString("&") + fragment
    }
}

data class DiffResult(
    val added: List<String>,
    val removed: List<String>,
    val isUnchanged: Boolean,
    val isFirstRun: Boolean
)

private val sentenceBoundaryRegex = Regex("""(?<=[.!?])\s+|\n+""")

private fun isLikelyNoiseFragment(fragment: String): Boolean {
    val normalized = fragment.trim().lowercase(Locale.ROOT)
    if (normalized in ContentFilterDictionary.NOISE_WORDS) return true
    if (ContentFilterDictionary.PURE_TIME_AGO_REGEX.matches(normalized)) return true
    return false
}

private fun splitIntoFragments(text: String): List<String> {
    return text
        .split(sentenceBoundaryRegex)
        .flatMap { it.split(ContentFilterDictionary.TIME_AGO_BOUNDARY_REGEX) }
        .map { it.trim().trimEnd('.', '!', '?', ';') }
        .filter { it.length > 3 || it.any { ch -> ch.isDigit() } }
        .filterNot { isLikelyNoiseFragment(it) }
}

private fun resolveSingleShortFragment(text: String, parsedFragments: List<String>): List<String> {
    if (parsedFragments.isNotEmpty()) return parsedFragments
    val normalized = text.trim().trimEnd('.', '!', '?', ';')
    if (normalized.isEmpty()) return emptyList()
    if (sentenceBoundaryRegex.containsMatchIn(normalized)) return emptyList()
    if (ContentFilterDictionary.TIME_AGO_BOUNDARY_REGEX.containsMatchIn(normalized)) return emptyList()
    if (isLikelyNoiseFragment(normalized)) return emptyList()
    return listOf(normalized)
}

fun generateDiff(
    page: WebPage,
    oldContent: String,
    lastContent: String
): DiffResult {
    val oldText = WebPageContentFetcher.sanitizeText(oldContent, page.ignoreSelector)
    val newText = WebPageContentFetcher.sanitizeText(lastContent, page.ignoreSelector)

    if (oldText.isEmpty()) {
        val activeTriggers = page.getActiveTriggerTypes()
        val isSoleNewFile = TriggerType.NEW_FILE in activeTriggers && activeTriggers.size == 1
        if (newText.isNotEmpty() && isSoleNewFile && (page.hasChanges || page.lastChangedAt > 0L)) {
            val addedFiles = newText.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (addedFiles.isNotEmpty()) {
                return DiffResult(
                    added = addedFiles,
                    removed = emptyList(),
                    isUnchanged = false,
                    isFirstRun = false
                )
            }
        }
        return DiffResult(
            added = emptyList(),
            removed = emptyList(),
            isUnchanged = false,
            isFirstRun = true
        )
    }

    if (newText.isEmpty()) {
        return DiffResult(
            added = emptyList(),
            removed = emptyList(),
            isUnchanged = false,
            isFirstRun = true
        )
    }

    val oldSentences = resolveSingleShortFragment(oldText, splitIntoFragments(oldText))
    val newSentences = resolveSingleShortFragment(newText, splitIntoFragments(newText))

    if (oldSentences.isEmpty() && newSentences.isEmpty() && oldText != newText) {
        return DiffResult(
            added = listOf(newText),
            removed = listOf(oldText),
            isUnchanged = false,
            isFirstRun = false
        )
    }

    val oldCounts = HashMap<String, Int>(oldSentences.size)
    for (fragment in oldSentences) {
        oldCounts[fragment] = (oldCounts[fragment] ?: 0) + 1
    }
    val newCounts = HashMap<String, Int>(newSentences.size)
    for (fragment in newSentences) {
        newCounts[fragment] = (newCounts[fragment] ?: 0) + 1
    }

    val remainingOld = HashMap(oldCounts)
    val added = mutableListOf<String>()
    for (fragment in newSentences) {
        val count = remainingOld[fragment] ?: 0
        if (count > 0) {
            remainingOld[fragment] = count - 1
        } else {
            added.add(fragment)
        }
    }

    val remainingNew = HashMap(newCounts)
    val removed = mutableListOf<String>()
    for (fragment in oldSentences) {
        val count = remainingNew[fragment] ?: 0
        if (count > 0) {
            remainingNew[fragment] = count - 1
        } else {
            removed.add(fragment)
        }
    }

    val isUnchanged = added.isEmpty() && removed.isEmpty()

    return DiffResult(
        added = added,
        removed = removed,
        isUnchanged = isUnchanged,
        isFirstRun = false
    )
}

fun generateDiff(page: WebPage, content: WebPageContent?): DiffResult =
    generateDiff(page, content?.oldContent.orEmpty(), content?.lastContent.orEmpty())

fun buildChangeNotificationMessage(diff: DiffResult, context: Context? = null): String {
    val snippetSource = diff.added.firstOrNull() ?: diff.removed.firstOrNull()
    val snippet = snippetSource?.trim()?.let {
        if (it.length > 80) it.take(80).trimEnd() + "…" else it
    }

    if (snippet != null) return snippet

    return when {
        diff.added.isNotEmpty() -> context?.getString(R.string.diff_added_content, diff.added.size)
            ?: "New content added (+${diff.added.size})"
        diff.removed.isNotEmpty() -> context?.getString(R.string.diff_removed_content, diff.removed.size)
            ?: "Content updated (-${diff.removed.size})"
        else -> context?.getString(R.string.diff_changes_detected)
            ?: "Changes detected on the page"
    }
}

fun formatDataSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val df = DecimalFormat("#,##0.#")
    return if (mb >= 1.0) "${df.format(mb)} MB" else "${df.format(kb)} KB"
}

fun formatStatusCodeLabel(statusCode: Int, resources: Resources): String = when (statusCode) {
    -1 -> resources.getString(R.string.status_offline)
    0 -> resources.getString(R.string.status_checked)
    304 -> resources.getString(R.string.summary_unchanged_304)
    in 200..299 -> resources.getString(R.string.status_code_ok, statusCode)
    400 -> resources.getString(R.string.status_code_400)
    401 -> resources.getString(R.string.status_code_401)
    403 -> resources.getString(R.string.status_code_403)
    404 -> resources.getString(R.string.status_code_404)
    408 -> resources.getString(R.string.status_code_408)
    429 -> resources.getString(R.string.status_code_429)
    500 -> resources.getString(R.string.status_code_500)
    502 -> resources.getString(R.string.status_code_502)
    503 -> resources.getString(R.string.status_code_503)
    504 -> resources.getString(R.string.status_code_504)
    else -> resources.getString(R.string.status_code_error_generic, statusCode)
}

fun formatDurationMinutes(minutes: Long, hoursUnit: String, minutesUnit: String): String {
    val h = minutes / 60L
    val m = minutes % 60L
    return when {
        h > 0L && m > 0L -> "$h $hoursUnit $m $minutesUnit"
        h > 0L -> "$h $hoursUnit"
        else -> "$m $minutesUnit"
    }
}