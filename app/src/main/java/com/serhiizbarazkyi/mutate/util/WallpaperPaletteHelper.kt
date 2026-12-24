package com.serhiizbarazkyi.mutate.util

import android.app.WallpaperManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings
import android.view.Display
import androidx.compose.ui.graphics.Color

internal object WallpaperPaletteHelper {

    fun resolveDisplayContext(context: Context): Context {
        return try {
            val displayManager = context.getSystemService(DisplayManager::class.java)
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) context.createDisplayContext(display) else context
        } catch (_: Throwable) {
            context
        }
    }

    fun isSystemColorPaletteEnabled(context: Context): Boolean {
        return try {
            // Samsung One UI writes 0 when Color Palette is disabled in Wallpaper & Style; defaults to 1 on AOSP/Pixel.
            Settings.System.getInt(context.contentResolver, "wallpapertheme_state", 1) != 0
        } catch (_: Throwable) {
            true
        }
    }

    fun resolveWallpaperSeedColor(context: Context): Color? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        return try {
            val wm = WallpaperManager.getInstance(resolveDisplayContext(context))
            val wallpaperColors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            if (wallpaperColors != null) {
                return Color(wallpaperColors.primaryColor.toArgb())
            }
            // Samsung One UI may return null from getWallpaperColors while still exposing getSeedColors(FLAG_SYSTEM).
            val seedMethod = wm.javaClass.getMethod("getSeedColors", Int::class.javaPrimitiveType)
            val rawResult = seedMethod.invoke(wm, WallpaperManager.FLAG_SYSTEM)
            val seedInt = (rawResult as? IntArray)?.firstOrNull()
                ?: (rawResult as? List<*>)?.firstOrNull() as? Int
            seedInt?.let(::Color)
        } catch (_: Throwable) {
            null
        }
    }
}