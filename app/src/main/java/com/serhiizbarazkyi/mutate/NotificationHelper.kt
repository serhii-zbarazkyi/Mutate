package com.serhiizbarazkyi.mutate

import android.Manifest
import android.app.NotificationChannel
import android.app.ActivityOptions
import android.os.Build
import android.window.SplashScreen
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.serhiizbarazkyi.mutate.util.isHttpOrHttpsUrl

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_PRICE_DROPS = "channel_price_drops"
        const val CHANNEL_PAGE_UPDATES = "channel_page_updates"
        const val CHANNEL_MONITORING_ERRORS = "channel_monitoring_errors"

        const val EXTRA_PAGE_ID = "extra_page_id"
        private const val TAG_CHANGE = "mutate_change"
        private const val TAG_ERROR = "mutate_error"

        fun getChangeNotificationId(pageId: Long): Int = (pageId and 0x7FFFFFFF).toInt()
        fun getErrorNotificationId(pageId: Long): Int = (pageId and 0x7FFFFFFF).toInt()

        private const val MIN_INTERVAL_MS = 60 * 1000L
        private const val PREFS_NAME = "mutate_notification_rate"
        private const val KEY_PREFIX = "last_shown_"

        fun ensureChannelsCreated(context: Context) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val priceChannel = NotificationChannel(
                CHANNEL_PRICE_DROPS,
                context.getString(R.string.notif_channel_deals),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_deals_desc)
                enableVibration(true)
                enableLights(true)
            }

            val updateChannel = NotificationChannel(
                CHANNEL_PAGE_UPDATES,
                context.getString(R.string.notif_channel_updates),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_updates_desc)
            }

            val errorChannel = NotificationChannel(
                CHANNEL_MONITORING_ERRORS,
                context.getString(R.string.notif_channel_errors),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_errors_desc)
                enableVibration(false)
                setSound(null, null)
            }

            notificationManager.createNotificationChannels(listOf(priceChannel, updateChannel, errorChannel))
        }

        fun openChannelSettings(context: Context) {
            ensureChannelsCreated(context)

            try {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = "package:${context.packageName}".toUri()
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        }
    }

    private val ratePrefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    init {
        ensureChannelsCreated(context)
    }

    fun showNotification(
        title: String,
        message: String,
        notificationId: Int,
        pageId: Long? = null,
        pageUrl: String? = null,
        triggerType: TriggerType = TriggerType.ANY_CHANGE,
        activeTriggers: Set<TriggerType> = setOf(triggerType),
        isError: Boolean = false,
        isPrivate: Boolean = false
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val tag = if (isError) TAG_ERROR else TAG_CHANGE
        if (!shouldShow(tag, notificationId)) {
            return
        }

        val isDealTrigger = activeTriggers.any {
            it == TriggerType.PRICE_DROP || it == TriggerType.STOCK_STATUS
        } || triggerType == TriggerType.PRICE_DROP || triggerType == TriggerType.STOCK_STATUS

        val [channelId, priority] = when {
            isError -> CHANNEL_MONITORING_ERRORS to NotificationCompat.PRIORITY_LOW
            isDealTrigger -> CHANNEL_PRICE_DROPS to NotificationCompat.PRIORITY_HIGH
            else -> CHANNEL_PAGE_UPDATES to NotificationCompat.PRIORITY_DEFAULT
        }

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (pageId != null) {
                putExtra(EXTRA_PAGE_ID, pageId)
            }
        }

        val splashOptions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityOptions.makeBasic()
                .setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_ICON)
                .toBundle()
        } else {
            null
        }

        val requestCodeBase = ((notificationId and 0x00FFFFFF) shl 3) or (if (isError) 4 else 0)
        val mainPendingIntent = PendingIntent.getActivity(
            context,
            requestCodeBase,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            splashOptions
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_mutate)
            .setColor(ContextCompat.getColor(context, R.color.widget_icon_tint))
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(mainPendingIntent)
            .setPriority(priority)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)

        if (isPrivate) {
            val publicNotification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_mutate)
                .setColor(ContextCompat.getColor(context, R.color.widget_icon_tint))
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.notif_locked_public_text))
                .setPriority(priority)
                .setAutoCancel(true)
                .build()

            builder
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicNotification)
        }

        if (!pageUrl.isNullOrBlank() && isHttpOrHttpsUrl(pageUrl)) {
            val browserIntent = Intent(Intent.ACTION_VIEW, pageUrl.toUri()).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val browserPendingIntent = PendingIntent.getActivity(
                context,
                requestCodeBase + 1,
                browserIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_tab_sites,
                context.getString(R.string.action_open_site),
                browserPendingIntent
            )
        }

        if (pageId != null) {
            val markReadIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_MARK_AS_READ
                putExtra(NotificationActionReceiver.EXTRA_PAGE_ID, pageId)
            }
            val markReadPendingIntent = PendingIntent.getBroadcast(
                context,
                requestCodeBase + 2,
                markReadIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_stat_mutate,
                context.getString(R.string.action_mark_read),
                markReadPendingIntent
            )
        }

        with(NotificationManagerCompat.from(context)) {
            notify(tag, notificationId, builder.build())
        }

        markShown(tag, notificationId)
    }

    fun cancelNotification(notificationId: Int, isError: Boolean = false) {
        val tag = if (isError) TAG_ERROR else TAG_CHANGE
        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.cancel(tag, notificationId)
            ratePrefs.edit { remove("${KEY_PREFIX}${tag}_$notificationId") }
        } catch (_: Exception) {}
    }

    fun cancelAllNotificationsForPage(pageId: Long) {
        cancelNotification(getChangeNotificationId(pageId), isError = false)
        cancelNotification(getErrorNotificationId(pageId), isError = true)
    }

    private fun shouldShow(tag: String, notificationId: Int): Boolean {
        val key = "${KEY_PREFIX}${tag}_$notificationId"
        val last = ratePrefs.getLong(key, 0L)
        return last == 0L || (System.currentTimeMillis() - last) >= MIN_INTERVAL_MS
    }

    private fun markShown(tag: String, notificationId: Int) {
        ratePrefs.edit {
            putLong("${KEY_PREFIX}${tag}_$notificationId", System.currentTimeMillis())
        }
    }
}