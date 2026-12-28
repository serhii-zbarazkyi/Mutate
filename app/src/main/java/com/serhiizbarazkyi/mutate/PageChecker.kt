package com.serhiizbarazkyi.mutate

import android.content.Context
import androidx.core.content.edit
import android.util.Log
import androidx.room.withTransaction
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import com.serhiizbarazkyi.mutate.util.ExternalAlertDispatcher
import com.serhiizbarazkyi.mutate.util.FaviconStore
import com.serhiizbarazkyi.mutate.util.PageCheckLocks
import com.serhiizbarazkyi.mutate.util.WaybackArchiver
import com.serhiizbarazkyi.mutate.util.WaybackArchiverWorker
import com.serhiizbarazkyi.mutate.util.buildChangeNotificationMessage
import com.serhiizbarazkyi.mutate.util.generateDiff
import com.serhiizbarazkyi.mutate.util.getDomain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

class PageChecker(
    private val context: Context,
    private val dao: WebPageDao,
    private val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context.applicationContext),
    private val notificationHelper: NotificationHelper? = null,
    private val isManualCheck: Boolean = false,
    private val preloadedPrefs: UserPreferences? = null
) {

    enum class RuleMissStatus {
        SELECTOR_NOT_FOUND,
        REGEX_NO_MATCH,
        REGEX_INVALID
    }

    data class RuleMissInfo(
        val status: RuleMissStatus,
        val missCount: Int,
        val isActive: Boolean,
        val hasUnreadWarning: Boolean
    )

    private data class PendingAlert(
        val page: WebPage,
        val summary: String
    )

    sealed class CheckResult {
        data object BaselineSaved : CheckResult()
        data object Changed : CheckResult()
        data object Unchanged : CheckResult()
        data class RuleNotMatched(val status: RuleMissStatus) : CheckResult()
        data class Failed(val message: String?) : CheckResult()
    }

    suspend fun checkPage(inputPage: WebPage, notify: Boolean = true): CheckResult {
        val [result, pendingAlert] = PageCheckLocks.withPageLock(inputPage.id) {
            val rawPage = if (inputPage.id > 0L) {
                dao.getPageById(inputPage.id) ?: return@withPageLock CheckResult.Unchanged to null
            } else {
                inputPage
            }
            val decryptedResult = rawPage.decryptSecretsDetailed()
            if (decryptedResult.hasDecryptionFailure) {
                val errorMsg = context.getString(R.string.error_decryption_failed)
                if (rawPage.id > 0L) {
                    AppDatabase.getDatabase(context).withTransaction {
                        if (dao.getPageById(rawPage.id) != null) {
                            dao.updateCheckFailureStatus(
                                pageId = rawPage.id,
                                lastChecked = System.currentTimeMillis(),
                                statusCode = -1,
                                responseTimeMs = 0L,
                                forceUnread = isManualCheck,
                                incrementTotalChecks = 0
                            )
                        }
                    }
                }
                return@withPageLock CheckResult.Failed(errorMsg) to null
            }
            val page = decryptedResult.page
            if (!isManualCheck && !page.isActive) {
                return@withPageLock CheckResult.Unchanged to null
            }

            val startTime = System.currentTimeMillis()
            val userPrefs = preloadedPrefs ?: preferencesRepository.userPreferencesFlow.first()
            val retentionDays = userPrefs.historyRetentionDays

            val existingContent = dao.getContentForPage(page.id) ?: WebPageContent(pageId = page.id)
            val fetchResult = WebPageContentFetcher.fetchContent(page, context.applicationContext)
            val now = System.currentTimeMillis()
            val latencyMs = now - startTime

            when (fetchResult) {
                is FetchResult.NotModified -> {
                    notificationHelper?.cancelNotification(NotificationHelper.getErrorNotificationId(page.id), isError = true)
                    val activeTriggers = page.getActiveTriggerTypes()
                    val isPageBecameAvailable = TriggerType.PAGE_AVAILABLE in activeTriggers &&
                            page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0

                if (isPageBecameAvailable) {
                    val recoveryMessage = context.getString(R.string.notif_page_available)
                    var resolvedName = page.name
                    var resolvedUrl = page.url

                    val recovered = AppDatabase.getDatabase(context).withTransaction {
                        val freshPage = dao.getPageById(page.id) ?: return@withTransaction false
                        resolvedName = freshPage.name
                        resolvedUrl = freshPage.url
                        dao.insertSnapshot(
                            PageSnapshot(
                                pageId = page.id,
                                timestamp = now,
                                addedCount = 1,
                                removedCount = 0,
                                addedText = recoveryMessage,
                                removedText = "",
                                archiveUrl = ""
                            )
                        )
                        applyHistoryRetention(page.id, retentionDays, now)
                        dao.updateWebPage(
                            freshPage.copy(
                                lastChecked = now,
                                hasChanges = true,
                                lastEtag = fetchResult.etag,
                                lastModifiedHeader = fetchResult.lastModified,
                                lastStatusCode = fetchResult.statusCode,
                                lastResponseTimeMs = latencyMs,
                                lastContentLengthBytes = 0L,
                                lastChangedAt = now,
                                errorSince = 0L,
                                hasUnreadError = false,
                                totalChecks = freshPage.totalChecks + 1L,
                                successChecks = freshPage.successChecks + 1L,
                                notModifiedCount = freshPage.notModifiedCount + 1L,
                                totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                            )
                        )
                        true
                    }

                    if (!recovered) return@withPageLock CheckResult.Unchanged to null

                    if (notify && userPrefs.deviceNotificationsEnabled) {
                        notificationHelper?.showNotification(
                            title = resolvedName,
                            message = recoveryMessage,
                            notificationId = NotificationHelper.getChangeNotificationId(page.id),
                            pageId = page.id,
                            pageUrl = resolvedUrl,
                            triggerType = page.triggerType,
                            activeTriggers = activeTriggers,
                            isError = false,
                            isPrivate = userPrefs.biometricLockEnabled
                        )
                    }

                    CheckResult.Changed to PendingAlert(
                        page = page.copy(name = resolvedName, url = resolvedUrl),
                        summary = recoveryMessage
                    )
                } else {
                    AppDatabase.getDatabase(context).withTransaction {
                        val freshPage = dao.getPageById(page.id) ?: return@withTransaction
                        dao.updateWebPage(
                            freshPage.copy(
                                lastChecked = now,
                                lastEtag = fetchResult.etag,
                                lastModifiedHeader = fetchResult.lastModified,
                                lastStatusCode = fetchResult.statusCode,
                                lastResponseTimeMs = latencyMs,
                                lastContentLengthBytes = 0L,
                                errorSince = 0L,
                                hasUnreadError = false,
                                totalChecks = freshPage.totalChecks + 1L,
                                successChecks = freshPage.successChecks + 1L,
                                notModifiedCount = freshPage.notModifiedCount + 1L,
                                totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                            )
                        )
                    }
                    CheckResult.Unchanged to null
                }
            }

            is FetchResult.Success -> {
                // Dismiss any previously active error notification since the page fetched successfully
                notificationHelper?.cancelNotification(NotificationHelper.getErrorNotificationId(page.id), isError = true)

                // Limit content size to 100,000 chars to avoid Android SQLite CursorWindow 2MB overflow
                val currentContent = if (fetchResult.content.length > MAX_STORED_CONTENT_CHARS) {
                    fetchResult.content.take(MAX_STORED_CONTENT_CHARS)
                } else {
                    fetchResult.content
                }
                val resolvedUrl = resolveUpdatedUrl(page.url, fetchResult.finalUrl)
                if (!fetchResult.faviconUrl.isNullOrBlank()) {
                    FaviconStore.saveFaviconUrl(
                        context = context,
                        pageUrl = page.url,
                        iconUrl = fetchResult.faviconUrl,
                        finalPageUrl = fetchResult.finalUrl
                    )
                }

                val activeTriggers = page.getActiveTriggerTypes()
                val isPageBecameAvailable = TriggerType.PAGE_AVAILABLE in activeTriggers &&
                        page.lastChecked > 0L && page.lastStatusCode !in 200..304 && page.lastStatusCode != 0

                val isSoleNewFileTrigger = TriggerType.NEW_FILE in activeTriggers && activeTriggers.size == 1
                val isNewFileAppearedAfterEmptyBaseline = isSoleNewFileTrigger &&
                        page.lastChecked > 0L &&
                        page.lastStatusCode in 200..304 &&
                        existingContent.lastContent.isEmpty() &&
                        currentContent.isNotBlank()

                val ruleMissStatus: RuleMissStatus? = when {
                    fetchResult.regexInvalid -> RuleMissStatus.REGEX_INVALID
                    page.cssSelector.isNotBlank() && fetchResult.selectorMatched == false ->
                        RuleMissStatus.SELECTOR_NOT_FOUND
                    page.regexPattern.isNotBlank() && fetchResult.regexMatched == false ->
                        RuleMissStatus.REGEX_NO_MATCH
                    else -> null
                }

                val shouldPreservePreviousContent = ruleMissStatus != null ||
                        (existingContent.lastContent.isNotEmpty() && currentContent.isEmpty())

                if (ruleMissStatus == null) {
                    resetSelectorMissCount(context, page.id)
                }

                when {
                    !isPageBecameAvailable && !isNewFileAppearedAfterEmptyBaseline &&
                            (ruleMissStatus != null || shouldPreservePreviousContent) -> {
                        var resolvedName = page.name
                        var shouldNotifyBrokenRule = false
                        AppDatabase.getDatabase(context).withTransaction {
                            val freshPage = dao.getPageById(page.id) ?: return@withTransaction
                            resolvedName = resolveFreshPageName(freshPage, fetchResult.pageTitle)
                            shouldNotifyBrokenRule = freshPage.notifyOnErrors
                            dao.updateWebPage(
                                freshPage.copy(
                                    name = resolvedName,
                                    url = resolvedUrl,
                                    lastChecked = now,
                                    lastStatusCode = fetchResult.statusCode,
                                    lastResponseTimeMs = latencyMs,
                                    lastContentLengthBytes = fetchResult.contentLengthBytes,
                                    errorSince = 0L,
                                    hasUnreadError = false,
                                    totalChecks = freshPage.totalChecks + 1L,
                                    successChecks = freshPage.successChecks + 1L,
                                    totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                                )
                            )
                        }
                        if (ruleMissStatus != null) {
                            val misses = recordSelectorMiss(
                                context = context,
                                pageId = page.id,
                                status = ruleMissStatus,
                                forceActive = isManualCheck
                            )
                            if (notify && shouldNotifyBrokenRule && userPrefs.deviceNotificationsEnabled &&
                                misses == SELECTOR_MISS_THRESHOLD
                            ) {
                                val reasonRes = when (ruleMissStatus) {
                                    RuleMissStatus.REGEX_INVALID -> R.string.regex_invalid_pattern
                                    RuleMissStatus.REGEX_NO_MATCH -> R.string.event_regex_no_match
                                    RuleMissStatus.SELECTOR_NOT_FOUND -> R.string.event_selector_not_found
                                }
                                notificationHelper?.showNotification(
                                    title = context.getString(R.string.notif_error_page, resolvedName),
                                    message = context.getString(reasonRes),
                                    notificationId = NotificationHelper.getErrorNotificationId(page.id),
                                    pageId = page.id,
                                    pageUrl = resolvedUrl,
                                    isError = true,
                                    isPrivate = userPrefs.biometricLockEnabled
                                )
                            }
                            CheckResult.RuleNotMatched(ruleMissStatus) to null
                        } else {
                            CheckResult.Unchanged to null
                        }
                    }

                    existingContent.lastContent.isEmpty() && !isPageBecameAvailable && !isNewFileAppearedAfterEmptyBaseline -> {
                        if (isSoleNewFileTrigger && page.lastChecked > 0L && currentContent.isEmpty()) {
                            AppDatabase.getDatabase(context).withTransaction {
                                val freshPage = dao.getPageById(page.id) ?: return@withTransaction
                                val resolvedName = resolveFreshPageName(freshPage, fetchResult.pageTitle)
                                dao.updateWebPage(
                                    freshPage.copy(
                                        name = resolvedName,
                                        url = resolvedUrl,
                                        lastChecked = now,
                                        lastEtag = fetchResult.etag,
                                        lastModifiedHeader = fetchResult.lastModified,
                                        lastStatusCode = fetchResult.statusCode,
                                        lastResponseTimeMs = latencyMs,
                                        lastContentLengthBytes = fetchResult.contentLengthBytes,
                                        errorSince = 0L,
                                        hasUnreadError = false,
                                        totalChecks = freshPage.totalChecks + 1L,
                                        successChecks = freshPage.successChecks + 1L,
                                        totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                                    )
                                )
                            }
                            return@withPageLock CheckResult.Unchanged to null
                        }
                        AppDatabase.getDatabase(context).withTransaction {
                            val freshPage = dao.getPageById(page.id) ?: return@withTransaction
                            val resolvedName = resolveFreshPageName(freshPage, fetchResult.pageTitle)
                            dao.updateWebPage(
                                freshPage.copy(
                                    name = resolvedName,
                                    url = resolvedUrl,
                                    lastChecked = now,
                                    hasChanges = false,
                                    lastEtag = fetchResult.etag,
                                    lastModifiedHeader = fetchResult.lastModified,
                                    lastStatusCode = fetchResult.statusCode,
                                    lastResponseTimeMs = latencyMs,
                                    lastContentLengthBytes = fetchResult.contentLengthBytes,
                                    errorSince = 0L,
                                    hasUnreadError = false,
                                    totalChecks = freshPage.totalChecks + 1L,
                                    successChecks = freshPage.successChecks + 1L,
                                    totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                                )
                            )
                            dao.insertOrUpdateContent(
                                WebPageContent(
                                    pageId = page.id,
                                    lastContent = currentContent,
                                    oldContent = ""
                                )
                            )
                        }
                        CheckResult.BaselineSaved to null
                    }

                    isPageBecameAvailable || isNewFileAppearedAfterEmptyBaseline || WebPageContentFetcher.hasContentChanged(page, existingContent.lastContent, currentContent) -> {
                        val effectiveContent = if (shouldPreservePreviousContent) {
                            existingContent.lastContent
                        } else {
                            currentContent
                        }
                        val diffPageContext = if (isNewFileAppearedAfterEmptyBaseline) {
                            page.copy(hasChanges = true, lastChangedAt = now)
                        } else {
                            page
                        }
                        val diff = generateDiff(diffPageContext, existingContent.lastContent, effectiveContent)
                        val firedAttributions = if (!isPageBecameAvailable && !isNewFileAppearedAfterEmptyBaseline && diff.isUnchanged) {
                            WebPageContentFetcher.detectFiredTriggers(
                                page = diffPageContext,
                                oldContent = existingContent.lastContent,
                                newContent = effectiveContent,
                                resources = context.resources
                            )
                        } else {
                            emptyList()
                        }
                        val hasSpecificTriggerFired = firedAttributions.any { it.triggerType != TriggerType.ANY_CHANGE }

                        if (!isPageBecameAvailable && !isNewFileAppearedAfterEmptyBaseline && diff.isUnchanged && !hasSpecificTriggerFired) {
                            AppDatabase.getDatabase(context).withTransaction {
                                val freshPage = dao.getPageById(page.id) ?: return@withTransaction
                                val resolvedName = resolveFreshPageName(freshPage, fetchResult.pageTitle)
                                dao.updateWebPage(
                                    freshPage.copy(
                                        name = resolvedName,
                                        url = resolvedUrl,
                                        lastChecked = now,
                                        lastEtag = fetchResult.etag,
                                        lastModifiedHeader = fetchResult.lastModified,
                                        lastStatusCode = fetchResult.statusCode,
                                        lastResponseTimeMs = latencyMs,
                                        lastContentLengthBytes = fetchResult.contentLengthBytes,
                                        errorSince = 0L,
                                        hasUnreadError = false,
                                        totalChecks = freshPage.totalChecks + 1L,
                                        successChecks = freshPage.successChecks + 1L,
                                        totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                                    )
                                )
                                dao.insertOrUpdateContent(
                                    WebPageContent(
                                        pageId = page.id,
                                        lastContent = effectiveContent,
                                        oldContent = existingContent.oldContent
                                    )
                                )
                            }
                            return@withPageLock CheckResult.Unchanged to null
                        }

                        val useRecoverySummary = isPageBecameAvailable && diff.added.isEmpty() && diff.removed.isEmpty()
                        val useAttributionSummary = !useRecoverySummary && diff.isUnchanged && hasSpecificTriggerFired
                        val attributionSummaryText = if (useAttributionSummary) {
                            firedAttributions.joinToString("\n") { attr ->
                                if (attr.detail.isNotBlank()) "${attr.title}: ${attr.detail}" else attr.title
                            }
                        } else {
                            ""
                        }
                        val snapshotAddedCount = when {
                            useRecoverySummary -> 1
                            useAttributionSummary -> firedAttributions.size
                            else -> diff.added.size
                        }
                        val snapshotRemovedCount = if (useRecoverySummary || useAttributionSummary) 0 else diff.removed.size
                        val snapshotAddedText = when {
                            useRecoverySummary -> context.getString(R.string.notif_page_available)
                            useAttributionSummary -> attributionSummaryText
                            else -> diff.added.joinToString("\n")
                        }
                        val snapshotRemovedText = if (useRecoverySummary || useAttributionSummary) "" else diff.removed.joinToString("\n")

                        val txResult = AppDatabase.getDatabase(context).withTransaction {
                            val freshPage = dao.getPageById(page.id) ?: return@withTransaction null
                            val resolvedName = resolveFreshPageName(freshPage, fetchResult.pageTitle)
                            val id = dao.insertSnapshot(
                                PageSnapshot(
                                    pageId = page.id,
                                    timestamp = now,
                                    addedCount = snapshotAddedCount,
                                    removedCount = snapshotRemovedCount,
                                    addedText = snapshotAddedText,
                                    removedText = snapshotRemovedText,
                                    archiveUrl = ""
                                )
                            )

                            applyHistoryRetention(page.id, retentionDays, now)

                            dao.updateWebPage(
                                freshPage.copy(
                                    name = resolvedName,
                                    url = resolvedUrl,
                                    lastChecked = now,
                                    hasChanges = true,
                                    lastEtag = fetchResult.etag,
                                    lastModifiedHeader = fetchResult.lastModified,
                                    lastStatusCode = fetchResult.statusCode,
                                    lastResponseTimeMs = latencyMs,
                                    lastContentLengthBytes = fetchResult.contentLengthBytes,
                                    lastChangedAt = now,
                                    errorSince = 0L,
                                    hasUnreadError = false,
                                    totalChecks = freshPage.totalChecks + 1L,
                                    successChecks = freshPage.successChecks + 1L,
                                    totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                                )
                            )

                            dao.insertOrUpdateContent(
                                WebPageContent(
                                    pageId = page.id,
                                    lastContent = effectiveContent,
                                    oldContent = if (shouldPreservePreviousContent) {
                                        existingContent.oldContent
                                    } else {
                                        existingContent.lastContent
                                    }
                                )
                            )
                            id to resolvedName
                        } ?: return@withPageLock CheckResult.Unchanged to null

                        val snapshotId = txResult.first
                        val resolvedName = txResult.second

                        if (page.autoArchive && WaybackArchiver.canArchiveUrl(resolvedUrl)) {
                            WaybackArchiverWorker.enqueue(
                                context = context,
                                snapshotId = snapshotId,
                                targetUrl = resolvedUrl,
                                requireUnmetered = userPrefs.onlyWifiEnabled
                            )
                        }

                        val changeMessage = when {
                            isPageBecameAvailable -> context.getString(R.string.notif_page_available)
                            useAttributionSummary -> attributionSummaryText.lineSequence().firstOrNull().orEmpty()
                            else -> buildChangeNotificationMessage(diff, context)
                        }

                        if (notify && userPrefs.deviceNotificationsEnabled) {
                            notificationHelper?.showNotification(
                                title = resolvedName,
                                message = changeMessage,
                                notificationId = NotificationHelper.getChangeNotificationId(page.id),
                                pageId = page.id,
                                pageUrl = resolvedUrl,
                                triggerType = page.triggerType,
                                activeTriggers = activeTriggers,
                                isError = false,
                                isPrivate = userPrefs.biometricLockEnabled
                            )
                        }

                        CheckResult.Changed to PendingAlert(
                            page = page.copy(name = resolvedName, url = resolvedUrl),
                            summary = changeMessage
                        )
                    }

                    else -> {
                        AppDatabase.getDatabase(context).withTransaction {
                            val freshPage = dao.getPageById(page.id) ?: return@withTransaction
                            val resolvedName = resolveFreshPageName(freshPage, fetchResult.pageTitle)
                            dao.updateWebPage(
                                freshPage.copy(
                                    name = resolvedName,
                                    url = resolvedUrl,
                                    lastChecked = now,
                                    lastEtag = fetchResult.etag,
                                    lastModifiedHeader = fetchResult.lastModified,
                                    lastStatusCode = fetchResult.statusCode,
                                    lastResponseTimeMs = latencyMs,
                                    lastContentLengthBytes = fetchResult.contentLengthBytes,
                                    errorSince = 0L,
                                    hasUnreadError = false,
                                    totalChecks = freshPage.totalChecks + 1L,
                                    successChecks = freshPage.successChecks + 1L,
                                    totalResponseTimeMs = freshPage.totalResponseTimeMs + latencyMs.coerceAtLeast(0L)
                                )
                            )
                            dao.insertOrUpdateContent(
                                WebPageContent(
                                    pageId = page.id,
                                    lastContent = currentContent,
                                    oldContent = existingContent.oldContent
                                )
                            )
                        }
                        CheckResult.Unchanged to null
                    }
                }
            }

                is FetchResult.Failure -> {
                    val networkError = fetchResult.error
                    val localizedErrorMessage = networkError.localizedMessage(context)

                    val pageStillExists = AppDatabase.getDatabase(context).withTransaction {
                        val existing = dao.getPageById(page.id) ?: return@withTransaction null
                        dao.updateCheckFailureStatus(
                            pageId = page.id,
                            lastChecked = now,
                            statusCode = fetchResult.statusCode,
                            responseTimeMs = latencyMs,
                            forceUnread = isManualCheck
                        )
                        existing
                    }

                    Log.e(TAG, "Update error ${page.url}: $localizedErrorMessage")
                    if (pageStillExists != null && notify && pageStillExists.notifyOnErrors && userPrefs.deviceNotificationsEnabled) {
                        notificationHelper?.showNotification(
                            title = context.getString(R.string.notif_error_page, pageStillExists.name),
                            message = localizedErrorMessage,
                            notificationId = NotificationHelper.getErrorNotificationId(page.id),
                            pageId = page.id,
                            pageUrl = pageStillExists.url,
                            isError = true,
                            isPrivate = userPrefs.biometricLockEnabled
                        )
                    }
                    CheckResult.Failed(localizedErrorMessage) to null
                }
            }
        }

        if (pendingAlert != null) {
            ExternalAlertDispatcher.dispatchAlertsIfEnabled(
                context = context,
                page = pendingAlert.page,
                changeSummary = pendingAlert.summary
            )
        }
        return result
    }

    private fun resolveFreshPageName(freshPage: WebPage, fetchedTitle: String?): String {
        val isDefaultOrEmptyName = freshPage.name.isBlank() ||
                freshPage.name.equals(getDomain(freshPage.url), ignoreCase = true)
        return if (isDefaultOrEmptyName && !fetchedTitle.isNullOrBlank()) {
            fetchedTitle.trim().take(200)
        } else {
            freshPage.name
        }
    }

    private fun resolveUpdatedUrl(currentUrl: String, finalUrl: String?): String {
        if (finalUrl.isNullOrBlank() || currentUrl.equals(finalUrl, ignoreCase = true)) {
            return currentUrl
        }

        if (currentUrl.contains("doc.samsungmobile.com", ignoreCase = true)) {
            return currentUrl
        }

        val currentWithoutScheme = currentUrl.substringAfter("://", "")
        val finalWithoutScheme = finalUrl.substringAfter("://", "")
        if (currentWithoutScheme.isBlank() || finalWithoutScheme.isBlank()) {
            return currentUrl
        }

        val currentNormalized = currentWithoutScheme.removePrefix("www.").trimEnd('/')
        val finalNormalized = finalWithoutScheme.removePrefix("www.").trimEnd('/')

        val isSchemeUpgrade = currentUrl.startsWith("http://", ignoreCase = true) &&
                finalUrl.startsWith("https://", ignoreCase = true)
        val isSameCanonicalTarget = currentNormalized.equals(finalNormalized, ignoreCase = true)

        if (isSchemeUpgrade && isSameCanonicalTarget) {
            return finalUrl
        }

        return currentUrl
    }

    private suspend fun applyHistoryRetention(pageId: Long, retentionDays: Int, now: Long) {
        when {
            retentionDays > 0 -> {
                val cutoff = now - (retentionDays * 24L * 60 * 60 * 1000L)
                dao.deleteSnapshotsForPageOlderThan(pageId, cutoff)
            }
            retentionDays == UserPreferences.RETENTION_LAST_50_COPIES -> {
                dao.keepLastNSnapshotsForPage(pageId, UserPreferences.RETENTION_LAST_50_LIMIT)
            }
        }
    }

    companion object {
        private const val TAG = "PageChecker"
        // Capped at 100,000 characters (~100-150 KB) to prevent Android SQLite
        // CursorWindow 2 MB overflow (CursorWindowAllocationException) during bulk reads.
        private const val MAX_STORED_CONTENT_CHARS = 100_000
        private const val SELECTOR_MISS_PREFS = "mutate_selector_miss_counts"
        private const val SELECTOR_MISS_THRESHOLD = 3

        private val healthLock = Any()

        @Volatile
        private var ruleHealthLoaded = false
        private val _ruleHealthFlow = MutableStateFlow<Map<Long, RuleMissInfo>>(emptyMap())

        fun getRuleHealthFlow(context: Context): StateFlow<Map<Long, RuleMissInfo>> {
            ensureRuleHealthLoaded(context.applicationContext)
            return _ruleHealthFlow.asStateFlow()
        }

        private fun ensureRuleHealthLoaded(appContext: Context) {
            if (ruleHealthLoaded) return
            synchronized(healthLock) {
                if (ruleHealthLoaded) return
                val prefs = appContext.getSharedPreferences(SELECTOR_MISS_PREFS, Context.MODE_PRIVATE)
                val all = prefs.all
                val map = mutableMapOf<Long, RuleMissInfo>()
                for ((key, value) in all) {
                    if (key.startsWith("active_") && value == true) {
                        val pageId = key.removePrefix("active_").toLongOrNull() ?: continue
                        val count = prefs.getInt("miss_$pageId", 1)
                        val reasonName = prefs.getString("reason_$pageId", null)
                        val status = reasonName?.let {
                            runCatching { RuleMissStatus.valueOf(it) }.getOrNull()
                        } ?: RuleMissStatus.SELECTOR_NOT_FOUND
                        val unread = prefs.getBoolean("unread_$pageId", false)
                        map[pageId] = RuleMissInfo(
                            status = status,
                            missCount = count,
                            isActive = true,
                            hasUnreadWarning = unread
                        )
                    }
                }
                _ruleHealthFlow.value = map
                ruleHealthLoaded = true
            }
        }

        fun resetSelectorMissCount(context: Context, pageId: Long) {
            if (pageId <= 0L) return
            val appContext = context.applicationContext
            ensureRuleHealthLoaded(appContext)
            synchronized(healthLock) {
                val prefs = appContext.getSharedPreferences(SELECTOR_MISS_PREFS, Context.MODE_PRIVATE)
                if (prefs.contains("miss_$pageId") ||
                    prefs.contains("active_$pageId") ||
                    prefs.contains("reason_$pageId") ||
                    prefs.contains("unread_$pageId")
                ) {
                    prefs.edit {
                        remove("miss_$pageId")
                        remove("reason_$pageId")
                        remove("active_$pageId")
                        remove("unread_$pageId")
                    }
                }
                if (pageId in _ruleHealthFlow.value) {
                    _ruleHealthFlow.value -= pageId
                }
            }
        }

        fun markRuleWarningRead(context: Context, pageId: Long) {
            if (pageId <= 0L) return
            val appContext = context.applicationContext
            ensureRuleHealthLoaded(appContext)
            synchronized(healthLock) {
                val existing = _ruleHealthFlow.value[pageId] ?: return
                if (!existing.hasUnreadWarning) return
                val prefs = appContext.getSharedPreferences(SELECTOR_MISS_PREFS, Context.MODE_PRIVATE)
                prefs.edit { putBoolean("unread_$pageId", false) }
                _ruleHealthFlow.value += (
                        pageId to existing.copy(hasUnreadWarning = false)
                        )
            }
        }

        private fun recordSelectorMiss(
            context: Context,
            pageId: Long,
            status: RuleMissStatus,
            forceActive: Boolean
        ): Int {
            if (pageId <= 0L) return 0
            val appContext = context.applicationContext
            ensureRuleHealthLoaded(appContext)
            synchronized(healthLock) {
                val prefs = appContext.getSharedPreferences(SELECTOR_MISS_PREFS, Context.MODE_PRIVATE)
                val next = prefs.getInt("miss_$pageId", 0) + 1
                val wasActive = prefs.getBoolean("active_$pageId", false)
                val prevReason = prefs.getString("reason_$pageId", null)
                val isActive = forceActive || wasActive || next >= SELECTOR_MISS_THRESHOLD
                val hasUnread = isActive && (
                        forceActive || !wasActive || prevReason != status.name || prefs.getBoolean("unread_$pageId", false)
                        )

                prefs.edit {
                    putInt("miss_$pageId", next)
                    putString("reason_$pageId", status.name)
                    putBoolean("active_$pageId", isActive)
                    putBoolean("unread_$pageId", hasUnread)
                }

                if (isActive) {
                    _ruleHealthFlow.value += (
                            pageId to RuleMissInfo(
                                status = status,
                                missCount = next,
                                isActive = true,
                                hasUnreadWarning = hasUnread
                            )
                            )
                }
                return next
            }
        }
    }
}