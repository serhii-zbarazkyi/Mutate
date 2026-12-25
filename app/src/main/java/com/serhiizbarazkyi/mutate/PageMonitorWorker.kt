package com.serhiizbarazkyi.mutate

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import com.serhiizbarazkyi.mutate.util.BackupManager
import com.serhiizbarazkyi.mutate.util.checkPagesConcurrently
import com.serhiizbarazkyi.mutate.widget.MutateGlanceWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class PageMonitorWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val database = AppDatabase.getDatabase(context)
    private val notificationHelper = NotificationHelper(context)
    private val preferencesRepository = UserPreferencesRepository(context.applicationContext)

    companion object {
        const val WORK_NAME = "PageMonitorPeriodicWork"
        private const val WORK_NAME_CATCHUP = "PageMonitorCatchUpWork"
        private const val WORK_NAME_CONTINUATION = "PageMonitorContinuationWork"
        private const val MIN_SYSTEM_INTERVAL_MIN = 15L
        private const val COLD_START_QUIET_WINDOW_MS = 20_000L
        private const val CATCH_UP_DELAY_SECONDS = 16L
        private const val CATCH_UP_SCAN_THROTTLE_MS = 60_000L
        private const val WORKER_TIME_BUDGET_MINUTES = 8
        private const val TAG = "PageMonitorWorker"
        private const val PREFS_NAME = "mutate_worker_schedule"
        private const val KEY_LAST_SCHEDULE_SIGNATURE = "last_schedule_signature"

        private val workExecutionMutex = Mutex()

        @Volatile
        private var lastUiColdStartElapsedMs: Long = 0L

        @Volatile
        private var lastCatchUpCheckElapsedMs: Long = 0L

        fun markUiColdStart() {
            lastUiColdStartElapsedMs = SystemClock.elapsedRealtime()
        }

        suspend fun scheduleCatchUpIfDue(context: Context) = withContext(Dispatchers.IO) {
            val elapsedNow = SystemClock.elapsedRealtime()
            if (lastCatchUpCheckElapsedMs > 0L && (elapsedNow - lastCatchUpCheckElapsedMs) < CATCH_UP_SCAN_THROTTLE_MS) {
                return@withContext
            }
            lastCatchUpCheckElapsedMs = elapsedNow

            val appContext = context.applicationContext
            val repository = UserPreferencesRepository(appContext)
            val prefs = repository.userPreferencesFlow.first()

            if (!prefs.masterMonitoringEnabled || prefs.isQuietHoursActive()) {
                return@withContext
            }

            val dao = AppDatabase.getDatabase(appContext).webPageDao()
            val activePages = dao.getActiveWebPages()
            if (activePages.isEmpty()) return@withContext

            val now = System.currentTimeMillis()
            val latestSnapshotTimestamps = if (activePages.any { it.isAdaptivePolling }) {
                dao.getLatestSnapshotTimestamps().associate { it.pageId to it.timestamp }
            } else {
                emptyMap()
            }

            val hasDuePages = activePages.any { page ->
                isPageDue(page, now, latestSnapshotTimestamps[page.id])
            }
            if (!hasDuePages) return@withContext

            val workManager = WorkManager.getInstance(appContext)
            val periodicInfos = try {
                workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).first()
            } catch (_: Exception) {
                null
            }
            if (periodicInfos?.any { it.state == WorkInfo.State.RUNNING } == true) {
                return@withContext
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (prefs.onlyWifiEnabled) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(prefs.batteryNotLowEnabled)
                .build()

            val catchUpRequest = OneTimeWorkRequestBuilder<PageMonitorWorker>()
                .setInitialDelay(CATCH_UP_DELAY_SECONDS, TimeUnit.SECONDS)
                .setConstraints(constraints)
                .build()

            Log.i(TAG, "Overdue pages detected; scheduling catch-up check in ${CATCH_UP_DELAY_SECONDS}s")
            workManager.enqueueUniqueWork(
                WORK_NAME_CATCHUP,
                ExistingWorkPolicy.KEEP,
                catchUpRequest
            )
        }

        internal fun isPageDue(
            page: WebPage,
            now: Long,
            latestSnapshotTimestamp: Long?,
            localTime: LocalDateTime = LocalDateTime.now()
        ): Boolean {
            if (!page.isActive) return false

            if (page.isCustomSchedule) {
                val dayOfWeek = localTime.dayOfWeek.value // 1 = Monday, 7 = Sunday
                val dayMask = 1 shl (dayOfWeek - 1)

                if ((page.scheduleDays and dayMask) == 0) {
                    return false
                }

                val currentHour = localTime.hour
                if (page.scheduleStartHour < page.scheduleEndHour) {
                    if (currentHour < page.scheduleStartHour || currentHour >= page.scheduleEndHour) {
                        return false
                    }
                } else if (page.scheduleStartHour > page.scheduleEndHour) {
                    if (currentHour < page.scheduleStartHour && currentHour >= page.scheduleEndHour) {
                        return false
                    }
                } else {
                    // scheduleStartHour == scheduleEndHour implies a zero-length active window
                    return false
                }
            }

            // If the page has never been checked or the clock was set backwards into the future,
            // trigger the check immediately to restore a consistent baseline.
            if (page.lastChecked == 0L || page.lastChecked > now) return true

            val effectiveIntervalMin = computeEffectiveIntervalMinutes(page, latestSnapshotTimestamp, now)

            val intervalMillis = effectiveIntervalMin * 60 * 1000L
            // Allow a 60-second tolerance window so WorkManager batching and OS alarm jitter
            // do not cause a due check to be postponed to the next 15-minute cycle.
            val toleranceMs = 60_000L
            return (now - page.lastChecked) >= (intervalMillis - toleranceMs)
        }

        fun computeEffectiveIntervalMinutes(
            page: WebPage,
            latestSnapshotTimestamp: Long?,
            now: Long = System.currentTimeMillis()
        ): Long {
            val baseIntervalMin = page.checkIntervalMin.coerceAtLeast(MIN_SYSTEM_INTERVAL_MIN)
            if (!page.isAdaptivePolling) return baseIntervalMin

            val referenceTimestamp = when {
                latestSnapshotTimestamp != null -> latestSnapshotTimestamp
                page.createdAt > 0L -> page.createdAt
                else -> page.lastChecked
            }
            val timeSinceChangeMs = (now - referenceTimestamp).coerceAtLeast(0L)

            val daysSinceChange = timeSinceChangeMs / (24 * 60 * 60 * 1000L)
            val multiplier = when {
                daysSinceChange >= 30 -> 6L
                daysSinceChange >= 14 -> 4L
                daysSinceChange >= 3 -> 2L
                else -> 1L
            }

            return (baseIntervalMin * multiplier).coerceAtMost(maxOf(1440L, baseIntervalMin))
        }

        internal fun computeWorkerIntervalMinutes(activePages: List<WebPage>): Long {
            val minSiteInterval = activePages.minOfOrNull { it.checkIntervalMin } ?: MIN_SYSTEM_INTERVAL_MIN
            val targetInterval = if (activePages.size > 1) minSiteInterval / 2L else minSiteInterval
            return maxOf(MIN_SYSTEM_INTERVAL_MIN, targetInterval)
        }

        suspend fun schedulePeriodicMonitoring(context: Context, force: Boolean = false) = withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val repository = UserPreferencesRepository(appContext)
            val database = AppDatabase.getDatabase(appContext)
            val workManager = WorkManager.getInstance(appContext)

            val prefs = repository.userPreferencesFlow.first()
            val activePages = database.webPageDao().getActiveWebPages()

            val schedulePrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            if (!prefs.masterMonitoringEnabled || activePages.isEmpty()) {
                Log.i(TAG, "Canceling periodic work: monitoring disabled or no active pages")
                workManager.cancelUniqueWork(WORK_NAME)
                schedulePrefs.edit { remove(KEY_LAST_SCHEDULE_SIGNATURE) }
                return@withContext
            }

            val effectiveIntervalMin = computeWorkerIntervalMinutes(activePages)

            val signature = "$effectiveIntervalMin:${prefs.onlyWifiEnabled}:${prefs.batteryNotLowEnabled}"
            val lastSignature = schedulePrefs.getString(KEY_LAST_SCHEDULE_SIGNATURE, null)

            // Avoid redundant DB writes and scheduler resets if interval & constraints haven't changed
            if (!force && signature == lastSignature) {
                val workInfos = try {
                    workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).first()
                } catch (_: Exception) {
                    null
                }
                val isEnqueued = workInfos?.any {
                    it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING
                } == true

                if (isEnqueued) {
                    Log.d(TAG, "Periodic work already up to date ($signature), skipping reschedule")
                    return@withContext
                }
            }

            Log.i(TAG, "Scheduling periodic work with effective interval: $effectiveIntervalMin minutes")

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (prefs.onlyWifiEnabled) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(prefs.batteryNotLowEnabled)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<PageMonitorWorker>(
                effectiveIntervalMin, TimeUnit.MINUTES
            )
                .setInitialDelay(1, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
            schedulePrefs.edit { putString(KEY_LAST_SCHEDULE_SIGNATURE, signature) }
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // Defer background checks slightly if the user just cold-started the UI
            // so Chromium WebView initialization and Room emissions do not cause startup jank.
            val coldStartTime = lastUiColdStartElapsedMs
            if (coldStartTime > 0L) {
                val elapsedSinceStart = SystemClock.elapsedRealtime() - coldStartTime
                if (elapsedSinceStart in 0L until COLD_START_QUIET_WINDOW_MS) {
                    delay((COLD_START_QUIET_WINDOW_MS - elapsedSinceStart).milliseconds)
                }
            }

            workExecutionMutex.withLock {
                val prefs = preferencesRepository.userPreferencesFlow.first()
                if (!prefs.masterMonitoringEnabled) {
                    return@withLock Result.success()
                }

                val dao = database.webPageDao()
                val now = System.currentTimeMillis()

                if (prefs.isQuietHoursActive()) {
                    Log.i(TAG, "Quiet hours active. Skipping check cycle.")
                    pruneExpiredHistorySnapshots(dao, prefs, now)
                    checkAndPerformAutoBackup(applicationContext, dao, prefs)
                    MutateGlanceWidget.updateAllWidgetsSuspend(applicationContext)
                    return@withLock Result.success()
                }

                val activePages = dao.getActiveWebPages()

                // Fetch latest change timestamps only if at least one active page uses adaptive polling
                val latestSnapshotTimestamps = if (activePages.any { it.isAdaptivePolling }) {
                    dao.getLatestSnapshotTimestamps().associate { it.pageId to it.timestamp }
                } else {
                    emptyMap()
                }

                val duePages = activePages.filter { page ->
                    isPageDue(page, now, latestSnapshotTimestamps[page.id])
                }

                var timedOutWithinBudget = false
                if (duePages.isNotEmpty()) {
                    val checker = PageChecker(
                        context = applicationContext,
                        dao = dao,
                        preferencesRepository = preferencesRepository,
                        notificationHelper = notificationHelper,
                        preloadedPrefs = prefs
                    )
                    val completed = withTimeoutOrNull(WORKER_TIME_BUDGET_MINUTES.minutes) {
                        checkPagesConcurrently(
                            pages = duePages,
                            checker = checker,
                            notify = true
                        )
                    }
                    if (completed == null) {
                        timedOutWithinBudget = true
                        Log.w(TAG, "Background check reached 8-minute budget; remaining due pages will continue in follow-up work")
                    }
                }

                pruneExpiredHistorySnapshots(dao, prefs, now)
                checkAndPerformAutoBackup(applicationContext, dao, prefs)
                MutateGlanceWidget.updateAllWidgetsSuspend(applicationContext)

                if (timedOutWithinBudget) {
                    scheduleContinuationWork(applicationContext, prefs)
                }

                Result.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Worker error: ${e.message}", e)
            Result.retry()
        }
    }

    private fun scheduleContinuationWork(context: Context, prefs: UserPreferences) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (prefs.onlyWifiEnabled) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(prefs.batteryNotLowEnabled)
            .build()

        val continuationRequest = OneTimeWorkRequestBuilder<PageMonitorWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            WORK_NAME_CONTINUATION,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            continuationRequest
        )
    }

    private suspend fun pruneExpiredHistorySnapshots(dao: WebPageDao, prefs: UserPreferences, now: Long) {
        when {
            prefs.historyRetentionDays > 0 -> {
                val cutoff = now - (prefs.historyRetentionDays * 24L * 60 * 60 * 1000L)
                dao.deleteSnapshotsOlderThan(cutoff)
            }
            prefs.historyRetentionDays == UserPreferences.RETENTION_LAST_50_COPIES -> {
                dao.getAllWebPages().forEach { page ->
                    dao.keepLastNSnapshotsForPage(page.id, UserPreferences.RETENTION_LAST_50_LIMIT)
                }
            }
        }
    }

    private suspend fun checkAndPerformAutoBackup(context: Context, dao: WebPageDao, prefs: UserPreferences) {
        if (!prefs.autoBackupEnabled) return

        val intervalDays = prefs.autoBackupIntervalDays
        val lastBackupTime = prefs.lastAutoBackupTimestamp
        val now = System.currentTimeMillis()
        val intervalMillis = intervalDays.toLong() * 24 * 60 * 60 * 1000L

        if ((now - lastBackupTime) >= intervalMillis || lastBackupTime == 0L) {
            val password = if (prefs.autoBackupPasswordProtected) {
                if (prefs.autoBackupPasswordDecryptionFailed || prefs.autoBackupPassword.isBlank()) {
                    Log.e(TAG, "Skipping auto-backup: password protection is enabled but password could not be decrypted")
                    return
                }
                prefs.autoBackupPassword.trim()
            } else {
                null
            }
            val backupFile = BackupManager.performAutoBackup(context, dao, password)
            if (backupFile != null) {
                preferencesRepository.setLastAutoBackupTimestamp(now)
            } else {
                Log.w(TAG, "Auto-backup did not produce a file (no sites or storage write failed)")
            }
        }
    }
}