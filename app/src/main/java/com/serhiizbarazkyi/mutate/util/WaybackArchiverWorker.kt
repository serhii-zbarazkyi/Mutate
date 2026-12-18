package com.serhiizbarazkyi.mutate.util

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.serhiizbarazkyi.mutate.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class WaybackArchiverWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "WaybackArchiverWorker"
        const val KEY_SNAPSHOT_ID = "extra_snapshot_id"
        const val KEY_TARGET_URL = "extra_target_url"

        fun enqueue(
            context: Context,
            snapshotId: Long,
            targetUrl: String,
            requireUnmetered: Boolean = false
        ) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (requireUnmetered) NetworkType.UNMETERED else NetworkType.CONNECTED
                )
                .build()

            val inputData = Data.Builder()
                .putLong(KEY_SNAPSHOT_ID, snapshotId)
                .putString(KEY_TARGET_URL, targetUrl)
                .build()

            val request = OneTimeWorkRequestBuilder<WaybackArchiverWorker>()
                .setConstraints(constraints)
                .setInputData(inputData)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueue(request)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val snapshotId = inputData.getLong(KEY_SNAPSHOT_ID, -1L)
        val targetUrl = inputData.getString(KEY_TARGET_URL).orEmpty()

        if (snapshotId == -1L || targetUrl.isBlank()) {
            return@withContext Result.failure()
        }

        try {
            val archiveResult = WaybackArchiver.archivePageNow(targetUrl)
            val archiveLink = archiveResult.getOrNull()

            if (!archiveLink.isNullOrBlank()) {
                val dao = AppDatabase.getDatabase(applicationContext).webPageDao()
                dao.updateSnapshotArchiveUrl(snapshotId, archiveLink)
                Log.i(TAG, "Snapshot $snapshotId updated with archive URL: $archiveLink")
                Result.success()
            } else if (archiveResult.exceptionOrNull() is IllegalArgumentException) {
                Result.failure()
            } else {
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to archive $targetUrl: ${e.message}")
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}