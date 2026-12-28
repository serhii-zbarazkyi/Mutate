package com.serhiizbarazkyi.mutate.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.serhiizbarazkyi.mutate.AppDatabase
import com.serhiizbarazkyi.mutate.NotificationHelper
import com.serhiizbarazkyi.mutate.PageChecker
import com.serhiizbarazkyi.mutate.PageMonitorWorker
import com.serhiizbarazkyi.mutate.PageSnapshot
import com.serhiizbarazkyi.mutate.SiteFormDraft
import com.serhiizbarazkyi.mutate.TriggerType
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.WebPageContent
import com.serhiizbarazkyi.mutate.decryptSecretsDetailed
import com.serhiizbarazkyi.mutate.util.BackupManager
import com.serhiizbarazkyi.mutate.util.SecretCipher
import com.serhiizbarazkyi.mutate.util.PageCheckLocks
import com.serhiizbarazkyi.mutate.util.checkPagesConcurrently
import com.serhiizbarazkyi.mutate.util.ensureHttpScheme
import com.serhiizbarazkyi.mutate.withDecryptedSecrets
import com.serhiizbarazkyi.mutate.withEncryptedSecrets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class WebPageRepository(private val context: Context) {

    private val dao = AppDatabase.getDatabase(context).webPageDao()

    private val preferencesRepository = UserPreferencesRepository(context.applicationContext)
    private val notificationHelper = NotificationHelper(context)

    val webPagesFlow: Flow<List<WebPage>> = dao.getAllWebPagesFlow().map { pages ->
        pages.map(::decryptPageWithCache)
    }

    fun getSnapshotsForPage(pageId: Long): Flow<List<PageSnapshot>> =
        dao.getSnapshotsForPage(pageId)

    fun getContentFlowForPage(pageId: Long): Flow<WebPageContent?> =
        dao.getContentFlowForPage(pageId)

    suspend fun clearSnapshotsForPage(pageId: Long) = withContext(Dispatchers.IO) {
        PageCheckLocks.withPageLock(pageId) {
            AppDatabase.getDatabase(context).withTransaction {
                dao.deleteSnapshotsForPage(pageId)
                dao.updatePageHasChanges(pageId, false)
                dao.updatePageLastChangedAt(pageId, 0L)
                val currentContent = dao.getContentForPage(pageId)
                if (currentContent != null) {
                    dao.insertOrUpdateContent(
                        currentContent.copy(oldContent = "")
                    )
                }
            }
        }
        PageChecker.markRuleWarningRead(context, pageId)
        notificationHelper.cancelAllNotificationsForPage(pageId)
    }

    suspend fun addWebPage(draft: SiteFormDraft): Long = withContext(Dispatchers.IO) {
        val formattedUrl = ensureHttpScheme(draft.url)
        val cleanedCategory = draft.category.trim().ifBlank { "General" }

        val createdPageId = AppDatabase.getDatabase(context).withTransaction {
            val newPageId = dao.insertWebPage(
                WebPage(
                    name = draft.name.trim(),
                    url = formattedUrl,
                    lastChecked = 0L,
                    hasChanges = false,
                    checkIntervalMin = draft.intervalMin,
                    cssSelector = draft.cssSelector.trim(),
                    ignoreSelector = draft.ignoreSelector.trim(),
                    regexPattern = draft.regexPattern.trim(),
                    keywords = draft.keywords.trim(),
                    triggerType = draft.triggerType,
                    category = cleanedCategory,
                    colorTag = draft.colorTag,
                    autoArchive = draft.autoArchive,
                    isDesktopMode = draft.isDesktopMode,
                    isCustomSchedule = draft.isCustomSchedule,
                    scheduleDays = draft.scheduleDays,
                    scheduleStartHour = draft.scheduleStartHour,
                    scheduleEndHour = draft.scheduleEndHour,
                    notifyOnErrors = draft.notifyOnErrors,
                    isActive = true,
                    proxyType = draft.proxyType,
                    proxyHost = draft.proxyHost.trim(),
                    proxyPort = draft.proxyPort,
                    proxyUsername = draft.proxyUsername.trim(),
                    proxyPassword = draft.proxyPassword.trim(),
                    customHeaders = draft.customHeaders.trim(),
                    isAdaptivePolling = draft.isAdaptivePolling,
                    useJsRender = draft.useJsRender,
                    triggerTypes = draft.triggerTypes.trim(),
                    numericThreshold = draft.numericThreshold.trim(),
                    keywordDisappeared = draft.keywordDisappeared.trim(),
                    numericGreaterThan = draft.numericGreaterThan.trim(),
                    jsRenderDelaySeconds = draft.jsRenderDelaySeconds,
                    minChangeWords = draft.minChangeWords,
                    createdAt = System.currentTimeMillis()
                ).withEncryptedSecrets()
            )
            dao.insertOrUpdateContent(WebPageContent(pageId = newPageId, lastContent = "", oldContent = ""))
            newPageId
        }

        PageMonitorWorker.schedulePeriodicMonitoring(context)
        createdPageId
    }

    suspend fun getPageById(id: Long): WebPage? = withContext(Dispatchers.IO) {
        dao.getPageById(id)?.withDecryptedSecrets()
    }

    data class EditWebPageResult(
        val extractionPipelineChanged: Boolean,
        val secretDecryptionFailed: Boolean = false
    )

    suspend fun editWebPage(
        webPage: WebPage,
        draft: SiteFormDraft
    ): EditWebPageResult = withContext(Dispatchers.IO) {
        val formattedUrl = ensureHttpScheme(draft.url)
        val cleanedCategory = draft.category.trim().ifBlank { "General" }

        val newActiveTriggers = if (draft.triggerTypes.isNotBlank()) {
            draft.triggerTypes.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .map { TriggerType.fromCode(it) }
                .toSet()
                .ifEmpty { setOf(draft.triggerType) }
        } else {
            setOf(draft.triggerType)
        }

        val result = PageCheckLocks.withPageLock(webPage.id) {
            AppDatabase.getDatabase(context).withTransaction {
                val rawLatestPage = dao.getPageById(webPage.id)
                    ?: return@withTransaction EditWebPageResult(
                        extractionPipelineChanged = false,
                        secretDecryptionFailed = false
                    )
                val userDecrypt = SecretCipher.decryptDetailed(rawLatestPage.proxyUsername)
                val passDecrypt = SecretCipher.decryptDetailed(rawLatestPage.proxyPassword)
                val headersDecrypt = SecretCipher.decryptDetailed(rawLatestPage.customHeaders)
                val latestPage = rawLatestPage.decryptSecretsDetailed().page

                val draftUser = draft.proxyUsername.trim()
                val draftPass = draft.proxyPassword.trim()
                val draftHeaders = draft.customHeaders.trim()

                val preserveUser = userDecrypt is SecretCipher.DecryptResult.Failed && draftUser.isEmpty()
                val preservePass = passDecrypt is SecretCipher.DecryptResult.Failed && draftPass.isEmpty()
                val preserveHeaders = headersDecrypt is SecretCipher.DecryptResult.Failed && draftHeaders.isEmpty()
                val preservedFailure = preserveUser || preservePass || preserveHeaders

                val oldProxyActive = latestPage.proxyType != 0 && latestPage.proxyHost.isNotBlank()
                val newProxyActive = draft.proxyType != 0 && draft.proxyHost.isNotBlank()
                val proxyChanged = oldProxyActive != newProxyActive || (
                        newProxyActive && (
                                latestPage.proxyType != draft.proxyType ||
                                        latestPage.proxyHost.trim() != draft.proxyHost.trim() ||
                                        latestPage.proxyPort != draft.proxyPort ||
                                        latestPage.proxyUsername.trim() != draft.proxyUsername.trim() ||
                                        latestPage.proxyPassword.trim() != draft.proxyPassword.trim()
                                )
                        )

                val pipelineChanged =
                    latestPage.url.trim() != formattedUrl ||
                            latestPage.cssSelector.trim() != draft.cssSelector.trim() ||
                            latestPage.ignoreSelector.trim() != draft.ignoreSelector.trim() ||
                            latestPage.regexPattern.trim() != draft.regexPattern.trim() ||
                            latestPage.keywords.trim() != draft.keywords.trim() ||
                            latestPage.getActiveTriggerTypes() != newActiveTriggers ||
                            latestPage.numericThreshold.trim() != draft.numericThreshold.trim() ||
                            latestPage.keywordDisappeared.trim() != draft.keywordDisappeared.trim() ||
                            latestPage.numericGreaterThan.trim() != draft.numericGreaterThan.trim() ||
                            latestPage.minChangeWords != draft.minChangeWords ||
                            latestPage.isDesktopMode != draft.isDesktopMode ||
                            latestPage.useJsRender != draft.useJsRender ||
                            latestPage.jsRenderDelaySeconds != draft.jsRenderDelaySeconds ||
                            latestPage.customHeaders.trim() != draft.customHeaders.trim() ||
                            proxyChanged

                val updatedPage = latestPage.copy(
                    name = draft.name.trim(),
                    url = formattedUrl,
                    category = cleanedCategory,
                    checkIntervalMin = draft.intervalMin,
                    cssSelector = draft.cssSelector.trim(),
                    ignoreSelector = draft.ignoreSelector.trim(),
                    regexPattern = draft.regexPattern.trim(),
                    keywords = draft.keywords.trim(),
                    triggerType = draft.triggerType,
                    colorTag = draft.colorTag,
                    autoArchive = draft.autoArchive,
                    isDesktopMode = draft.isDesktopMode,
                    isCustomSchedule = draft.isCustomSchedule,
                    scheduleDays = draft.scheduleDays,
                    scheduleStartHour = draft.scheduleStartHour,
                    scheduleEndHour = draft.scheduleEndHour,
                    notifyOnErrors = draft.notifyOnErrors,
                    proxyType = draft.proxyType,
                    proxyHost = draft.proxyHost.trim(),
                    proxyPort = draft.proxyPort,
                    proxyUsername = if (preserveUser) rawLatestPage.proxyUsername else draftUser,
                    proxyPassword = if (preservePass) rawLatestPage.proxyPassword else draftPass,
                    customHeaders = if (preserveHeaders) rawLatestPage.customHeaders else draftHeaders,
                    isAdaptivePolling = draft.isAdaptivePolling,
                    useJsRender = draft.useJsRender,
                    triggerTypes = draft.triggerTypes.trim(),
                    numericThreshold = draft.numericThreshold.trim(),
                    keywordDisappeared = draft.keywordDisappeared.trim(),
                    numericGreaterThan = draft.numericGreaterThan.trim(),
                    jsRenderDelaySeconds = draft.jsRenderDelaySeconds,
                    minChangeWords = draft.minChangeWords,
                    lastChecked = if (pipelineChanged) 0L else latestPage.lastChecked,
                    lastEtag = if (pipelineChanged) "" else latestPage.lastEtag,
                    lastModifiedHeader = if (pipelineChanged) "" else latestPage.lastModifiedHeader,
                    hasChanges = !pipelineChanged && latestPage.hasChanges,
                    lastChangedAt = if (latestPage.url.trim() != formattedUrl) 0L else latestPage.lastChangedAt,
                    errorSince = if (pipelineChanged) 0L else latestPage.errorSince,
                    hasUnreadError = !pipelineChanged && latestPage.hasUnreadError,
                    totalChecks = if (latestPage.url.trim() != formattedUrl) 0L else latestPage.totalChecks,
                    successChecks = if (latestPage.url.trim() != formattedUrl) 0L else latestPage.successChecks,
                    notModifiedCount = if (latestPage.url.trim() != formattedUrl) 0L else latestPage.notModifiedCount,
                    totalResponseTimeMs = if (latestPage.url.trim() != formattedUrl) 0L else latestPage.totalResponseTimeMs
                )

                dao.updateWebPage(updatedPage.withEncryptedSecrets())
                if (proxyChanged) {
                    NetworkClient.clearProxyCookieJar(latestPage.id)
                }
                if (latestPage.proxyType == 2 && latestPage.proxyHost.isNotBlank() &&
                    (proxyChanged || draft.proxyType != 2 || (!preserveUser && draftUser.isEmpty()))
                ) {
                    NetworkClient.clearProxyCredentials(latestPage.proxyHost, latestPage.proxyPort, latestPage.id)
                }
                if (pipelineChanged) {
                    PageChecker.resetSelectorMissCount(context, latestPage.id)
                    dao.insertOrUpdateContent(WebPageContent(pageId = latestPage.id, lastContent = "", oldContent = ""))
                }
                EditWebPageResult(
                    extractionPipelineChanged = pipelineChanged,
                    secretDecryptionFailed = preservedFailure
                )
            }
        }

        PageMonitorWorker.schedulePeriodicMonitoring(context)
        result
    }

    suspend fun updatePageIgnoreSelector(pageId: Long, newIgnoreSelector: String) = withContext(Dispatchers.IO) {
        dao.updatePageIgnoreSelector(pageId, newIgnoreSelector.trim())
    }

    suspend fun togglePageActive(webPage: WebPage): Boolean = withContext(Dispatchers.IO) {
        val freshPage = dao.getPageById(webPage.id) ?: webPage
        val newActive = !freshPage.isActive
        dao.updatePageActiveStatus(webPage.id, newActive)
        if (!newActive) {
            PageChecker.markRuleWarningRead(context, webPage.id)
        }
        PageMonitorWorker.schedulePeriodicMonitoring(context)
        newActive
    }

    suspend fun togglePagePinned(webPage: WebPage): Boolean = withContext(Dispatchers.IO) {
        val freshPage = dao.getPageById(webPage.id) ?: webPage
        val newPinned = !freshPage.isPinned
        dao.updatePagePinnedStatus(webPage.id, newPinned)
        newPinned
    }

    suspend fun setPageActive(pageId: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        dao.updatePageActiveStatus(pageId, isActive)
        if (!isActive) {
            PageChecker.markRuleWarningRead(context, pageId)
        }
        PageMonitorWorker.schedulePeriodicMonitoring(context)
    }

    suspend fun updateGroup(
        oldCategoryName: String,
        newCategoryName: String,
        newIntervalMin: Long?,
        newColorTag: Int? = null,
        newActive: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        val cleanedNewCategory = newCategoryName.trim().takeIf { it.isNotBlank() }
        val targetOldCategory = oldCategoryName.trim().ifBlank { "General" }
        var updatedIds: List<Long> = emptyList()
        AppDatabase.getDatabase(context).withTransaction {
            val matchingIds = dao.getAllWebPages()
                .filter { page ->
                    val pageCat = page.category.trim().ifBlank { "General" }
                    pageCat.equals(targetOldCategory, ignoreCase = true)
                }
                .map { it.id }

            if (matchingIds.isNotEmpty()) {
                updatedIds = matchingIds
                matchingIds.chunked(500).forEach { chunk ->
                    dao.updatePagesCategoryAndInterval(
                        ids = chunk,
                        newCategory = cleanedNewCategory,
                        newIntervalMin = newIntervalMin,
                        newColorTag = newColorTag,
                        newActive = newActive
                    )
                }
            }
        }
        if (newActive == false) {
            updatedIds.forEach { PageChecker.markRuleWarningRead(context, it) }
        }
        PageMonitorWorker.schedulePeriodicMonitoring(context)
    }

    suspend fun deleteWebPage(webPage: WebPage) = withContext(Dispatchers.IO) {
        dao.deleteWebPage(webPage)
        decryptedSecretsCache.remove(webPage.id)
        PageCheckLocks.removeLock(webPage.id)
        PageChecker.resetSelectorMissCount(context, webPage.id)
        NetworkClient.clearProxyCookieJar(webPage.id)
        if (webPage.proxyType == 2 && webPage.proxyHost.isNotBlank()) {
            NetworkClient.clearProxyCredentials(webPage.proxyHost, webPage.proxyPort, webPage.id)
        }
        notificationHelper.cancelAllNotificationsForPage(webPage.id)
        PageMonitorWorker.schedulePeriodicMonitoring(context)
    }

    suspend fun deleteMultiplePages(pageIds: Set<Long>): Int = withContext(Dispatchers.IO) {
        if (pageIds.isEmpty()) return@withContext 0
        val deletedPages = dao.getAllWebPages().filter { it.id in pageIds }
        pageIds.forEach { notificationHelper.cancelAllNotificationsForPage(it) }
        val count = AppDatabase.getDatabase(context).withTransaction {
            pageIds.chunked(500).sumOf { chunk -> dao.deletePagesByIds(chunk) }
        }
        pageIds.forEach { id ->
            decryptedSecretsCache.remove(id)
            PageCheckLocks.removeLock(id)
            PageChecker.resetSelectorMissCount(context, id)
            NetworkClient.clearProxyCookieJar(id)
        }
        deletedPages.forEach { page ->
            if (page.proxyType == 2 && page.proxyHost.isNotBlank()) {
                NetworkClient.clearProxyCredentials(page.proxyHost, page.proxyPort, page.id)
            }
        }
        PageMonitorWorker.schedulePeriodicMonitoring(context)
        count
    }

    suspend fun toggleMultiplePagesActive(pageIds: Set<Long>, targetActive: Boolean): Int = withContext(Dispatchers.IO) {
        if (pageIds.isEmpty()) return@withContext 0
        val count = AppDatabase.getDatabase(context).withTransaction {
            pageIds.chunked(500).sumOf { chunk -> dao.updatePagesActiveStatus(chunk, targetActive) }
        }
        if (!targetActive) {
            pageIds.forEach { PageChecker.markRuleWarningRead(context, it) }
        }
        PageMonitorWorker.schedulePeriodicMonitoring(context)
        count
    }

    suspend fun updateMultiplePagesGroupAndInterval(
        pageIds: Set<Long>,
        newCategory: String?,
        newIntervalMin: Long?,
        newColorTag: Int? = null,
        newActive: Boolean? = null
    ): Int = withContext(Dispatchers.IO) {
        if (pageIds.isEmpty()) return@withContext 0
        val cleanedCategory = newCategory?.trim()?.takeIf { it.isNotBlank() }
        val count = AppDatabase.getDatabase(context).withTransaction {
            pageIds.chunked(500).sumOf { chunk ->
                dao.updatePagesCategoryAndInterval(
                    ids = chunk,
                    newCategory = cleanedCategory,
                    newIntervalMin = newIntervalMin,
                    newColorTag = newColorTag,
                    newActive = newActive
                )
            }
        }
        if (newActive == false) {
            pageIds.forEach { PageChecker.markRuleWarningRead(context, it) }
        }
        PageMonitorWorker.schedulePeriodicMonitoring(context)
        count
    }

    suspend fun markAsRead(webPage: WebPage) = withContext(Dispatchers.IO) {
        dao.markPageAsRead(webPage.id)
        PageChecker.markRuleWarningRead(context, webPage.id)
        notificationHelper.cancelAllNotificationsForPage(webPage.id)
    }

    suspend fun checkSinglePage(page: WebPage): PageChecker.CheckResult = withContext(Dispatchers.IO) {
        val realPage = dao.getPageById(page.id)?.withDecryptedSecrets() ?: page
        val checker = PageChecker(
            context,
            dao,
            preferencesRepository,
            notificationHelper = notificationHelper,
            isManualCheck = true
        )
        checker.checkPage(realPage, notify = true)
    }

    suspend fun getAllActivePages(): List<WebPage> = withContext(Dispatchers.IO) {
        dao.getActiveWebPages()
    }

    suspend fun checkPages(
        pages: List<WebPage>,
        onPageStarted: (WebPage) -> Unit,
        onPageFinished: (WebPage) -> Unit
    ): List<Pair<WebPage, PageChecker.CheckResult>> {
        val prefs = preferencesRepository.userPreferencesFlow.first()
        val checker = PageChecker(
            context,
            dao,
            preferencesRepository,
            notificationHelper = notificationHelper,
            isManualCheck = true,
            preloadedPrefs = prefs
        )
        return checkPagesConcurrently(
            pages = pages,
            checker = checker,
            notify = true,
            onPageStarted = onPageStarted,
            onPageFinished = onPageFinished
        )
    }

    suspend fun rescheduleMonitoring() = withContext(Dispatchers.IO) {
        PageMonitorWorker.schedulePeriodicMonitoring(context, force = true)
    }

    suspend fun exportBackupToDocuments(password: String? = null): Result<File> = withContext(Dispatchers.IO) {
        try {
            val file = BackupManager.exportManualToDocuments(context, dao, password)
            Result.success(file)
        } catch (t: Throwable) {
            android.util.Log.e("WebPageRepository", "Export failed: ${t.message}", t)
            Result.failure(t)
        }
    }

    companion object {
        private data class CachedPageSecrets(
            val rawUser: String,
            val rawPass: String,
            val rawHeaders: String,
            val plainUser: String,
            val plainPass: String,
            val plainHeaders: String
        )

        private val decryptedSecretsCache = ConcurrentHashMap<Long, CachedPageSecrets>()

        internal fun decryptPageWithCache(page: WebPage): WebPage {
            if (page.proxyUsername.isEmpty() && page.proxyPassword.isEmpty() && page.customHeaders.isEmpty()) {
                decryptedSecretsCache.remove(page.id)
                return page
            }
            val cached = decryptedSecretsCache[page.id]
            if (cached != null &&
                cached.rawUser == page.proxyUsername &&
                cached.rawPass == page.proxyPassword &&
                cached.rawHeaders == page.customHeaders
            ) {
                return page.copy(
                    proxyUsername = cached.plainUser,
                    proxyPassword = cached.plainPass,
                    customHeaders = cached.plainHeaders
                )
            }
            val result = page.decryptSecretsDetailed()
            if (!result.hasDecryptionFailure) {
                decryptedSecretsCache[page.id] = CachedPageSecrets(
                    rawUser = page.proxyUsername,
                    rawPass = page.proxyPassword,
                    rawHeaders = page.customHeaders,
                    plainUser = result.page.proxyUsername,
                    plainPass = result.page.proxyPassword,
                    plainHeaders = result.page.customHeaders
                )
            }
            return result.page
        }

        internal fun buildPageImportKey(page: WebPage): String {
            val normalizedTriggers = page.getActiveTriggerTypes()
                .map { it.code }
                .sorted()
                .joinToString(",")
            return listOf(
                page.url.trim().lowercase(Locale.ROOT),
                page.cssSelector.trim(),
                page.ignoreSelector.trim(),
                page.regexPattern.trim(),
                normalizedTriggers,
                page.keywords.trim(),
                page.keywordDisappeared.trim(),
                page.numericThreshold.trim(),
                page.numericGreaterThan.trim()
            ).joinToString("|")
        }
    }

    suspend fun isBackupUriEncrypted(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BackupManager.isStreamEncrypted(stream)
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun importBackupFromUri(uri: Uri, password: String? = null): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val imported = context.contentResolver.openInputStream(uri)?.use { stream ->
                BackupManager.importFromStream(stream, password, cacheDir = context.cacheDir)
            } ?: return@withContext Result.failure(IOException("Failed to open input stream"))
            importBackupFromImported(imported)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun importBackupFromImported(imported: com.serhiizbarazkyi.mutate.util.ImportedBackup): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDatabase(context)
            val oldToNewPageId = mutableMapOf<Long, Long>()
            val pageIdsToResetRuleHealth = mutableSetOf<Long>()
            val socksProxiesToClear = mutableSetOf<Triple<String, Int, Long>>()
            val cookieJarsToClear = mutableSetOf<Long>()

            database.withTransaction {
                // Match existing monitors by composite key (URL + selector + regex + triggers)
                // so distinct monitors sharing a URL are preserved without cloning.
                val existingPages = dao.getAllWebPages()
                    .associateBy { buildPageImportKey(it) }
                    .toMutableMap()

                val maxSnapshotTimestampByOldPageId = imported.snapshots
                    .groupBy { it.pageId }
                    .mapValues { [_, list] -> list.maxOfOrNull { it.timestamp } ?: 0L }

                imported.pages.forEachIndexed { index, page ->
                    val importKey = buildPageImportKey(page)
                    val existing = existingPages[importKey]
                    val oldId = imported.originalPageIds.getOrElse(index) { 0L }
                    val resolvedLastChangedAt = when {
                        page.lastChangedAt > 0L -> page.lastChangedAt
                        oldId != 0L -> maxSnapshotTimestampByOldPageId[oldId] ?: 0L
                        else -> 0L
                    }

                    val effectivePageId = if (existing != null) {
                        val preservedCreatedAt = if (page.createdAt > 0L) page.createdAt else existing.createdAt
                        val mergedLastChangedAt = if (resolvedLastChangedAt > 0L) {
                            resolvedLastChangedAt
                        } else {
                            existing.lastChangedAt
                        }
                        val existingUser = SecretCipher.decryptDetailed(existing.proxyUsername)
                        val existingPass = SecretCipher.decryptDetailed(existing.proxyPassword)
                        val existingHeaders = SecretCipher.decryptDetailed(existing.customHeaders)
                        val pageToUpdate = if (imported.secretsExcluded) {
                            page.copy(
                                id = existing.id,
                                proxyUsername = page.proxyUsername.ifBlank {
                                    if (existingUser is SecretCipher.DecryptResult.Failed) existing.proxyUsername
                                    else (existingUser as? SecretCipher.DecryptResult.Success)?.value.orEmpty()
                                },
                                proxyPassword = page.proxyPassword.ifBlank {
                                    if (existingPass is SecretCipher.DecryptResult.Failed) existing.proxyPassword
                                    else (existingPass as? SecretCipher.DecryptResult.Success)?.value.orEmpty()
                                },
                                customHeaders = page.customHeaders.ifBlank {
                                    if (existingHeaders is SecretCipher.DecryptResult.Failed) existing.customHeaders
                                    else (existingHeaders as? SecretCipher.DecryptResult.Success)?.value.orEmpty()
                                },
                                createdAt = preservedCreatedAt,
                                lastChangedAt = mergedLastChangedAt,
                                totalChecks = if (page.totalChecks > 0L) page.totalChecks else existing.totalChecks,
                                successChecks = if (page.totalChecks > 0L) page.successChecks else existing.successChecks,
                                notModifiedCount = if (page.totalChecks > 0L) page.notModifiedCount else existing.notModifiedCount,
                                totalResponseTimeMs = if (page.totalChecks > 0L) page.totalResponseTimeMs else existing.totalResponseTimeMs
                            )
                        } else {
                            page.copy(
                                id = existing.id,
                                createdAt = preservedCreatedAt,
                                lastChangedAt = mergedLastChangedAt,
                                totalChecks = if (page.totalChecks > 0L) page.totalChecks else existing.totalChecks,
                                successChecks = if (page.totalChecks > 0L) page.successChecks else existing.successChecks,
                                notModifiedCount = if (page.totalChecks > 0L) page.notModifiedCount else existing.notModifiedCount,
                                totalResponseTimeMs = if (page.totalChecks > 0L) page.totalResponseTimeMs else existing.totalResponseTimeMs
                            )
                        }
                        val proxyOrHeadersChanged = !imported.secretsExcluded && run {
                            val decryptedExistingUser = (existingUser as? SecretCipher.DecryptResult.Success)?.value.orEmpty()
                            val decryptedExistingPass = (existingPass as? SecretCipher.DecryptResult.Success)?.value.orEmpty()
                            val decryptedExistingHeaders = (existingHeaders as? SecretCipher.DecryptResult.Success)?.value.orEmpty()
                            decryptedExistingUser.trim() != pageToUpdate.proxyUsername.trim() ||
                                    decryptedExistingPass.trim() != pageToUpdate.proxyPassword.trim() ||
                                    decryptedExistingHeaders.trim() != pageToUpdate.customHeaders.trim()
                        }
                        val proxyChanged =
                            existing.proxyType != pageToUpdate.proxyType ||
                                    existing.proxyHost.trim() != pageToUpdate.proxyHost.trim() ||
                                    existing.proxyPort != pageToUpdate.proxyPort ||
                                    proxyOrHeadersChanged
                        val extractionPipelineChanged =
                            existing.url.trim() != pageToUpdate.url.trim() ||
                                    existing.isDesktopMode != pageToUpdate.isDesktopMode ||
                                    existing.useJsRender != pageToUpdate.useJsRender ||
                                    existing.jsRenderDelaySeconds != pageToUpdate.jsRenderDelaySeconds ||
                                    existing.minChangeWords != pageToUpdate.minChangeWords ||
                                    proxyChanged
                        if (extractionPipelineChanged) {
                            pageIdsToResetRuleHealth.add(existing.id)
                        }
                        if (proxyChanged) {
                            cookieJarsToClear.add(existing.id)
                        }
                        if (existing.proxyType == 2 && existing.proxyHost.isNotBlank() &&
                            (proxyOrHeadersChanged ||
                                    pageToUpdate.proxyType != 2 ||
                                    existing.proxyHost.trim() != pageToUpdate.proxyHost.trim() ||
                                    existing.proxyPort != pageToUpdate.proxyPort)
                        ) {
                            socksProxiesToClear.add(Triple(existing.proxyHost, existing.proxyPort, existing.id))
                        }
                        dao.updateWebPage(pageToUpdate.withEncryptedSecrets())
                        existing.id
                    } else {
                        val effectiveCreatedAt = if (page.createdAt > 0L) page.createdAt else System.currentTimeMillis()
                        val pageToInsert = page.copy(
                            id = 0L,
                            createdAt = effectiveCreatedAt,
                            lastChangedAt = resolvedLastChangedAt
                        )
                        val newPageId = dao.insertWebPage(pageToInsert.withEncryptedSecrets())
                        existingPages[importKey] = pageToInsert.copy(id = newPageId)
                        newPageId
                    }

                    if (oldId != 0L) {
                        oldToNewPageId[oldId] = effectivePageId
                    }

                    val content = imported.contents.getOrNull(index)
                    if (content != null) {
                        dao.insertOrUpdateContent(
                            WebPageContent(
                                pageId = effectivePageId,
                                lastContent = content.lastContent,
                                oldContent = content.oldContent
                            )
                        )
                    }
                }

                val knownTimestampsByPage = mutableMapOf<Long, MutableSet<Long>>()
                val remappedSnapshots = imported.snapshots.mapNotNull { snapshot ->
                    val newPageId = oldToNewPageId[snapshot.pageId] ?: return@mapNotNull null
                    val seenTimestamps = knownTimestampsByPage.getOrPut(newPageId) {
                        dao.getSnapshotTimestampsForPage(newPageId).toMutableSet()
                    }
                    if (!seenTimestamps.add(snapshot.timestamp)) {
                        return@mapNotNull null
                    }
                    snapshot.copy(id = 0L, pageId = newPageId)
                }

                if (remappedSnapshots.isNotEmpty()) {
                    remappedSnapshots.chunked(100).forEach { chunk ->
                        dao.insertSnapshots(chunk)
                    }
                }
            }

            cookieJarsToClear.forEach { id ->
                NetworkClient.clearProxyCookieJar(id)
            }
            socksProxiesToClear.forEach { [host, port, pageId] ->
                NetworkClient.clearProxyCredentials(host, port, pageId)
            }
            pageIdsToResetRuleHealth.forEach { id ->
                PageChecker.resetSelectorMissCount(context, id)
            }

            PageMonitorWorker.schedulePeriodicMonitoring(context)

            Result.success(imported.pages.size)
        } catch (t: Throwable) {
            android.util.Log.e("WebPageRepository", "Import failed: ${t.message}", t)
            Result.failure(t)
        }
    }
}