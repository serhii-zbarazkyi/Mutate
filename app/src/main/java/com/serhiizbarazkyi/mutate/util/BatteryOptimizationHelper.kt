package com.serhiizbarazkyi.mutate.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

object BatteryOptimizationHelper {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }

    @SuppressLint("BatteryLife")
    fun canLaunchDirectBatteryDialog(context: Context): Boolean =
        !isIgnoringBatteryOptimizations(context) &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("BatteryLife")
    fun launchDirectBatteryDialog(
        context: Context,
        onFallback: () -> Unit
    ) {
        val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = "package:${context.packageName}".toUri()
        }
        if (!tryStartActivity(context, directIntent)) {
            onFallback()
        }
    }

    fun openBatteryUsageSettings(
        context: Context,
        onAllFailed: (() -> Unit)? = null
    ) {
        val packageUri = "package:${context.packageName}".toUri()
        val candidates = listOf(
            Intent("android.settings.VIEW_ADVANCED_POWER_USAGE_DETAIL").apply {
                data = packageUri
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = packageUri
            },
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        )

        for (intent in candidates) {
            if (tryStartActivity(context, intent)) {
                return
            }
        }
        onAllFailed?.invoke()
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}