package com.serhiizbarazkyi.mutate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CancellationException
import com.serhiizbarazkyi.mutate.widget.MutateGlanceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MARK_AS_READ = "com.serhiizbarazkyi.mutate.ACTION_MARK_AS_READ"
        const val EXTRA_PAGE_ID = "extra_page_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_MARK_AS_READ) {
            val pageId = intent.getLongExtra(EXTRA_PAGE_ID, -1L)
            if (pageId != -1L) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val appContext = context.applicationContext
                        val dao = AppDatabase.getDatabase(appContext).webPageDao()
                        dao.markPageAsRead(pageId)
                        PageChecker.markRuleWarningRead(appContext, pageId)

                        // Dismiss both change and error notifications for this page
                        NotificationHelper(appContext).cancelAllNotificationsForPage(pageId)

                        // Immediately refresh home screen widgets before releasing goAsync()
                        MutateGlanceWidget.updateAllWidgetsSuspend(appContext)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed to process action for page $pageId: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}