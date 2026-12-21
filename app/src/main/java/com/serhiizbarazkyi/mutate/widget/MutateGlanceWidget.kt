package com.serhiizbarazkyi.mutate.widget

import android.app.ActivityOptions
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.window.SplashScreen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.lazy.LazyListScope
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.serhiizbarazkyi.mutate.AppDatabase
import com.serhiizbarazkyi.mutate.MainActivity
import com.serhiizbarazkyi.mutate.NotificationHelper
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.WebPage
import com.serhiizbarazkyi.mutate.data.UserPreferences
import com.serhiizbarazkyi.mutate.data.UserPreferencesRepository
import com.serhiizbarazkyi.mutate.ui.theme.MutateStatusColors
import com.serhiizbarazkyi.mutate.util.LanguageHelper
import com.serhiizbarazkyi.mutate.util.PageStatusTone
import com.serhiizbarazkyi.mutate.util.buildPageStatusDisplay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import androidx.glance.color.ColorProvider as dayNightColorProvider

private data class WidgetPalette(
    val primaryText: ColorProvider,
    val secondaryText: ColorProvider,
    val dot: ColorProvider,
    val primaryAccent: ColorProvider,
    val errorAccent: ColorProvider,
    val sleepAccent: ColorProvider,
    val warningAccent: ColorProvider,
    val badgeBgNormal: ColorProvider,
    val badgeBgError: ColorProvider,
    val badgeBgSleep: ColorProvider,
    val badgeBgWarning: ColorProvider,
    val translucentBg: ColorProvider?
)

private fun fixedColorProvider(color: Color): ColorProvider =
    dayNightColorProvider(day = color, night = color)

private fun resolveDisplayContext(context: Context): Context {
    return try {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        if (display != null) context.createDisplayContext(display) else context
    } catch (_: Throwable) {
        context
    }
}

private fun isWallpaperLight(context: Context): Boolean {
    // 1. Standard Android WallpaperColors API (AOSP / Pixel / etc.)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        try {
            val displayContext = resolveDisplayContext(context)
            val wm = WallpaperManager.getInstance(displayContext)
            val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            if (colors != null) {
                return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
                } else {
                    ColorUtils.calculateLuminance(colors.primaryColor.toArgb()) >= 0.45
                }
            }
        } catch (_: Throwable) {}
    }

    // 2. Samsung One UI Settings.System flags (getWallpaperColors returns null to 3rd-party apps on One UI)
    try {
        val resolver = context.contentResolver
        val needDarkFont = Settings.System.getInt(resolver, "need_dark_font", -1)
        if (needDarkFont == 0 || needDarkFont == 1) {
            return needDarkFont == 1
        }
        val needDarkStatus = Settings.System.getInt(resolver, "need_dark_statusbar", -1)
        if (needDarkStatus == 0 || needDarkStatus == 1) {
            return needDarkStatus == 1
        }
    } catch (_: Throwable) {}

    // 3. Samsung SemWallpaperColors reflection fallback
    try {
        val wm = WallpaperManager.getInstance(resolveDisplayContext(context))
        val semMethod = wm.javaClass.getMethod("semGetWallpaperColors", Int::class.javaPrimitiveType)
        val semColors = semMethod.invoke(wm, WallpaperManager.FLAG_SYSTEM)
        if (semColors != null) {
            val getItem = semColors.javaClass.methods.firstOrNull {
                it.name == "get" && it.parameterTypes.size == 1
            }
            val item = if (getItem != null) {
                val paramType = getItem.parameterTypes[0]
                if (paramType == Long::class.javaPrimitiveType) {
                    getItem.invoke(semColors, 0L)
                } else {
                    getItem.invoke(semColors, 0)
                }
            } else {
                null
            }
            if (item != null) {
                val fontColor = item.javaClass.getMethod("getFontColor").invoke(item) as? Int
                if (fontColor == 0 || fontColor == 1) {
                    return fontColor == 1
                }
            }
        }
    } catch (_: Throwable) {}

    // 4. Final fallback: system Day/Night configuration
    val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    return nightMask != Configuration.UI_MODE_NIGHT_YES
}

private fun resolveWallpaperSeedColor(context: Context): Color? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        try {
            val wm = WallpaperManager.getInstance(resolveDisplayContext(context))
            val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            if (colors != null) {
                return Color(colors.primaryColor.toArgb())
            }
            // Samsung One UI exposes the wallpaper seed via WallpaperManager.getSeedColors(int)
            val seedMethod = wm.javaClass.getMethod("getSeedColors", Int::class.javaPrimitiveType)
            val result = seedMethod.invoke(wm, WallpaperManager.FLAG_SYSTEM)
            val firstSeed = (result as? IntArray)?.firstOrNull()
                ?: (result as? List<*>)?.firstOrNull() as? Int
            if (firstSeed != null) {
                return Color(firstSeed)
            }
        } catch (_: Throwable) {}
    }
    return null
}

private fun ensureDarkBgContrast(color: Color): Color {
    val lum = ColorUtils.calculateLuminance(color.toArgb())
    return when {
        lum >= 0.55 -> color
        lum >= 0.35 -> lerp(color, Color.White, 0.35f)
        else -> lerp(color, Color.White, 0.55f)
    }
}

private fun ensureLightBgContrast(color: Color): Color {
    val lum = ColorUtils.calculateLuminance(color.toArgb())
    return when {
        lum <= 0.22 -> color
        lum <= 0.40 -> lerp(color, Color.Black, 0.35f)
        else -> lerp(color, Color.Black, 0.55f)
    }
}

private fun buildWallpaperAdaptivePalette(
    context: Context,
    isTranslucent: Boolean
): WidgetPalette {
    val isLightBg = isWallpaperLight(context)
    val isApi31 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val oneUiPaletteState = runCatching {
        Settings.System.getInt(context.contentResolver, "wallpapertheme_state", 1)
    }.getOrDefault(1)
    val wallpaperSeed = if (oneUiPaletteState == 0) resolveWallpaperSeedColor(context) else null

    return if (isLightBg) {
        val primaryAccentColor = when {
            wallpaperSeed != null -> ensureLightBgContrast(lerp(wallpaperSeed, Color.Black, 0.25f))
            isApi31 -> runCatching {
                ensureLightBgContrast(Color(context.getColor(android.R.color.system_accent1_700)))
            }.getOrElse { Color(0xFF1565C0) }
            else -> Color(0xFF1565C0)
        }

        val sleepAccentColor = if (isApi31) {
            runCatching {
                ensureLightBgContrast(Color(context.getColor(android.R.color.system_accent3_700)))
            }.getOrElse { Color(0xFF3949AB) }
        } else {
            Color(0xFF3949AB)
        }

        val errorAccentColor = Color(0xFFBA1A1A)
        val warningAccentColor = MutateStatusColors.warningLight

        val frostedColor = if (isTranslucent) {
            when {
                wallpaperSeed != null -> lerp(Color.White, wallpaperSeed, 0.08f).copy(alpha = 0.76f)
                isApi31 -> runCatching {
                    Color(context.getColor(android.R.color.system_neutral1_10)).copy(alpha = 0.72f)
                }.getOrElse { Color(0xB8FFFFFF) }
                else -> Color(0xB8FFFFFF)
            }
        } else {
            null
        }

        WidgetPalette(
            primaryText = fixedColorProvider(Color(0xFF14161A)),
            secondaryText = fixedColorProvider(Color(0xCC14161A)),
            dot = fixedColorProvider(Color(0x8C14161A)),
            primaryAccent = fixedColorProvider(primaryAccentColor),
            errorAccent = fixedColorProvider(errorAccentColor),
            sleepAccent = fixedColorProvider(sleepAccentColor),
            warningAccent = fixedColorProvider(warningAccentColor),
            badgeBgNormal = fixedColorProvider(primaryAccentColor.copy(alpha = 0.14f)),
            badgeBgError = fixedColorProvider(errorAccentColor.copy(alpha = 0.14f)),
            badgeBgSleep = fixedColorProvider(sleepAccentColor.copy(alpha = 0.14f)),
            badgeBgWarning = fixedColorProvider(warningAccentColor.copy(alpha = 0.14f)),
            translucentBg = frostedColor?.let(::fixedColorProvider)
        )
    } else {
        val primaryAccentColor = when {
            wallpaperSeed != null -> ensureDarkBgContrast(lerp(wallpaperSeed, Color.White, 0.68f))
            isApi31 -> runCatching {
                ensureDarkBgContrast(Color(context.getColor(android.R.color.system_accent1_100)))
            }.getOrElse { Color(0xFF90CAF9) }
            else -> Color(0xFF90CAF9)
        }

        val sleepAccentColor = if (isApi31) {
            runCatching {
                ensureDarkBgContrast(Color(context.getColor(android.R.color.system_accent3_100)))
            }.getOrElse { Color(0xFFC5D7FF) }
        } else {
            Color(0xFFC5D7FF)
        }

        val errorAccentColor = Color(0xFFFFB4AB)
        val warningAccentColor = MutateStatusColors.warningDark

        val frostedColor = if (isTranslucent) {
            when {
                wallpaperSeed != null -> lerp(Color(0xFF121316), wallpaperSeed, 0.20f).copy(alpha = 0.64f)
                isApi31 -> runCatching {
                    Color(context.getColor(android.R.color.system_neutral1_900)).copy(alpha = 0.62f)
                }.getOrElse { Color(0x9E141619) }
                else -> Color(0x9E141619)
            }
        } else {
            null
        }

        WidgetPalette(
            primaryText = fixedColorProvider(Color.White),
            secondaryText = fixedColorProvider(Color(0xD9FFFFFF)),
            dot = fixedColorProvider(Color(0xA6FFFFFF)),
            primaryAccent = fixedColorProvider(primaryAccentColor),
            errorAccent = fixedColorProvider(errorAccentColor),
            sleepAccent = fixedColorProvider(sleepAccentColor),
            warningAccent = fixedColorProvider(warningAccentColor),
            badgeBgNormal = fixedColorProvider(primaryAccentColor.copy(alpha = 0.22f)),
            badgeBgError = fixedColorProvider(errorAccentColor.copy(alpha = 0.22f)),
            badgeBgSleep = fixedColorProvider(sleepAccentColor.copy(alpha = 0.22f)),
            badgeBgWarning = fixedColorProvider(warningAccentColor.copy(alpha = 0.22f)),
            translucentBg = frostedColor?.let(::fixedColorProvider)
        )
    }
}

private fun getSplashActivityOptions(): Bundle? {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            ActivityOptions.makeBasic()
                .setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_ICON)
                .toBundle()
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            ActivityOptions.makeBasic().toBundle().apply {
                putInt("android.activity.splashScreenStyle", 1)
            }
        }
        else -> null
    }
}
@Composable
private fun rememberWidgetPalette(
    context: Context,
    bgMode: Int,
    refreshTick: Long
): WidgetPalette {
    if (bgMode == 0) {
        return WidgetPalette(
            primaryText = GlanceTheme.colors.onSurface,
            secondaryText = GlanceTheme.colors.onSurfaceVariant,
            dot = GlanceTheme.colors.outline,
            primaryAccent = GlanceTheme.colors.primary,
            errorAccent = GlanceTheme.colors.error,
            sleepAccent = GlanceTheme.colors.tertiary,
            warningAccent = dayNightColorProvider(
                day = MutateStatusColors.warningLight,
                night = MutateStatusColors.warningDark
            ),
            badgeBgNormal = GlanceTheme.colors.primaryContainer,
            badgeBgError = GlanceTheme.colors.errorContainer,
            badgeBgSleep = GlanceTheme.colors.tertiaryContainer,
            badgeBgWarning = dayNightColorProvider(
                day = MutateStatusColors.warningLight.copy(alpha = 0.14f),
                night = MutateStatusColors.warningDark.copy(alpha = 0.22f)
            ),
            translucentBg = null
        )
    }

    return remember(bgMode, refreshTick) {
        buildWallpaperAdaptivePalette(context, isTranslucent = (bgMode == 1))
    }
}

class MutateGlanceWidget : GlanceAppWidget() {

    companion object {
        private val SMALL_SIZE = DpSize(50.dp, 40.dp)
        // Allow rendering content starting at 50.dp width to support narrow 1-column placements
        private val EXPANDED_SIZE = DpSize(50.dp, 80.dp)
        const val EXTRA_WIDGET_OPEN_SITES = "extra_widget_open_sites"
        private val FORCE_UPDATE_TICK_KEY = longPreferencesKey("force_update_tick")
        private val wallpaperListenerRegistered = AtomicBoolean(false)
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun ensureWallpaperListener(context: Context) {
            if (wallpaperListenerRegistered.compareAndSet(false, true)) {
                val appContext = context.applicationContext
                val mainHandler = Handler(Looper.getMainLooper())

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    try {
                        val wm = WallpaperManager.getInstance(resolveDisplayContext(appContext))
                        wm.addOnColorsChangedListener(
                            { _, which ->
                                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                                    updateAllWidgets(appContext)
                                }
                            },
                            mainHandler
                        )
                    } catch (_: Throwable) {}
                }

                // Samsung One UI updates these Settings.System keys when wallpaper brightness changes
                try {
                    val observer = object : ContentObserver(mainHandler) {
                        override fun onChange(selfChange: Boolean) {
                            updateAllWidgets(appContext)
                        }
                    }
                    val resolver = appContext.contentResolver
                    listOf("need_dark_font", "need_dark_statusbar", "wallpapertheme_state").forEach { key ->
                        Settings.System.getUriFor(key)?.let { uri ->
                            resolver.registerContentObserver(uri, false, observer)
                        }
                    }
                } catch (_: Throwable) {}

                try {
                    val cm = appContext.getSystemService(ConnectivityManager::class.java)
                    if (cm != null) {
                        val lastUnmetered = AtomicReference(isUnmeteredWifiConnected(appContext))
                        val networkCallback = object : ConnectivityManager.NetworkCallback() {
                            private fun notifyIfChanged() {
                                val next = isUnmeteredWifiConnected(appContext)
                                val prev = lastUnmetered.getAndSet(next)
                                if (prev != next) {
                                    widgetScope.launch {
                                        val prefs = UserPreferencesRepository(appContext).userPreferencesFlow.first()
                                        if (prefs.masterMonitoringEnabled &&
                                            prefs.onlyWifiEnabled &&
                                            !prefs.isQuietHoursActive()
                                        ) {
                                            updateAllWidgetsSuspend(appContext)
                                        }
                                    }
                                }
                            }

                            override fun onAvailable(network: Network) = notifyIfChanged()
                            override fun onCapabilitiesChanged(
                                network: Network,
                                networkCapabilities: NetworkCapabilities
                            ) = notifyIfChanged()
                            override fun onLost(network: Network) = notifyIfChanged()
                            override fun onUnavailable() = notifyIfChanged()
                        }
                        cm.registerDefaultNetworkCallback(networkCallback, mainHandler)
                    }
                } catch (_: Throwable) {}
            }
        }

        private fun isUnmeteredWifiConnected(context: Context): Boolean {
            return try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return true
                val network = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(network) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            } catch (_: SecurityException) {
                true
            }
        }

        suspend fun updateAllWidgetsSuspend(context: Context) {
            val appContext = context.applicationContext
            try {
                val manager = GlanceAppWidgetManager(appContext)
                val glanceIds = manager.getGlanceIds(MutateGlanceWidget::class.java)
                val widget = MutateGlanceWidget()
                val now = System.currentTimeMillis()
                glanceIds.forEach { id ->
                    updateAppWidgetState(appContext, id) { prefs ->
                        prefs[FORCE_UPDATE_TICK_KEY] = now
                    }
                    widget.update(appContext, id)
                }
            } catch (_: Exception) {
                try {
                    MutateGlanceWidget().updateAll(appContext)
                } catch (_: Exception) {}
            }
        }

        fun updateAllWidgets(context: Context) {
            widgetScope.launch {
                updateAllWidgetsSuspend(context)
            }
        }
    }

    override val sizeMode = SizeMode.Responsive(setOf(SMALL_SIZE, EXPANDED_SIZE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        ensureWallpaperListener(context)

        val dao = AppDatabase.getDatabase(context.applicationContext).webPageDao()
        val prefsRepo = UserPreferencesRepository(context.applicationContext)

        val initialPrefs = prefsRepo.userPreferencesFlow.first()
        val initialPages = dao.getAllWebPages()

        provideContent {
            val widgetState = currentState<Preferences>()
            val forceTick = widgetState[FORCE_UPDATE_TICK_KEY] ?: 0L
            val prefs by prefsRepo.userPreferencesFlow.collectAsState(initial = initialPrefs)
            val pagesList by dao.getAllWebPagesFlow().collectAsState(initial = initialPages)
            val activeLocaleTag = LanguageHelper.getActiveLocale(context).toLanguageTag()
            val localizedContext = remember(forceTick, activeLocaleTag) {
                LanguageHelper.localizedContext(context)
            }
            val isUnmeteredWifi = !prefs.onlyWifiEnabled || isUnmeteredWifiConnected(localizedContext)

            val bgMode = prefs.widgetBackgroundMode
            val unreadPages = remember(pagesList) {
                pagesList.filter { it.hasChanges }.sortedByDescending { it.lastChecked }
            }
            val errorPages = remember(pagesList) {
                pagesList.filter {
                    it.hasUnreadError && it.lastChecked > 0L &&
                            it.lastStatusCode !in 200..304 && it.lastStatusCode != 0
                }.sortedByDescending { it.lastChecked }
            }
            val changedCount = unreadPages.size
            val errorCount = errorPages.size
            val displayPages = remember(unreadPages, errorPages) {
                (unreadPages + errorPages).distinctBy { it.id }
            }

            GlanceTheme {
                val size = LocalSize.current
                val palette = rememberWidgetPalette(
                    context = context,
                    bgMode = bgMode,
                    refreshTick = forceTick
                )

                // 0 = Standard, 1 = Translucent frosted glass, 2 = Fully transparent
                val backgroundModifier = when (bgMode) {
                    1 -> GlanceModifier
                        .background(palette.translucentBg ?: fixedColorProvider(Color(0x9E141619)))
                        .cornerRadius(24.dp)
                    2 -> GlanceModifier
                        .background(Color.Transparent)
                    else -> GlanceModifier
                        .appWidgetBackground()
                        .background(GlanceTheme.colors.widgetBackground)
                        .cornerRadius(24.dp)
                }

                val horizontalPadding = if (size.width < 180.dp) 12.dp else 16.dp
                val verticalPadding = if (size.height < 120.dp) 10.dp else 14.dp

                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .then(backgroundModifier)
                        .padding(vertical = verticalPadding)
                ) {
                    if (size.height < 80.dp) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxSize()
                                .padding(horizontal = horizontalPadding)
                        ) {
                            CompactWidgetLayout(localizedContext, changedCount, errorCount, prefs, isUnmeteredWifi, palette)
                        }
                    } else {
                        ExpandedWidgetLayout(localizedContext, displayPages, changedCount, errorCount, prefs, isUnmeteredWifi, palette)
                    }
                }
            }
        }
    }
}

/**
 * 1. Compact Widget Layout (1 row)
 */
@OptIn(ExperimentalGlanceApi::class)
@Composable
private fun CompactWidgetLayout(
    context: Context,
    changedCount: Int,
    errorCount: Int = 0,
    prefs: UserPreferences,
    isUnmeteredWifi: Boolean,
    palette: WidgetPalette
) {
    val mainIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_MAIN
        addCategory(Intent.CATEGORY_LAUNCHER)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            identifier = "widget_home"
        }
        putExtra(MutateGlanceWidget.EXTRA_WIDGET_OPEN_SITES, true)
    }

    val isMasterEnabled = prefs.masterMonitoringEnabled
    val isSleepMode = prefs.isQuietHoursActive()
    val splashOptions = getSplashActivityOptions()

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .clickable(
                onClick = actionStartActivity(mainIntent, activityOptions = splashOptions),
                rippleOverride = R.drawable.widget_item_ripple
            )
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = context.getString(R.string.app_name),
                    style = TextStyle(
                        color = palette.primaryText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                if (!isMasterEnabled) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_power),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(palette.errorAccent),
                        modifier = GlanceModifier
                            .padding(top = 2.dp)
                            .size(19.dp)
                    )
                } else if (isSleepMode) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_bedtime),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(palette.sleepAccent),
                        modifier = GlanceModifier
                            .padding(top = 2.dp)
                            .size(19.dp)
                    )
                } else if (prefs.onlyWifiEnabled) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Image(
                        provider = ImageProvider(
                            if (isUnmeteredWifi) R.drawable.ic_widget_wifi else R.drawable.ic_widget_wifi_off
                        ),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(
                            if (isUnmeteredWifi) palette.primaryAccent else palette.warningAccent
                        ),
                        modifier = GlanceModifier
                            .padding(top = 2.dp)
                            .size(19.dp)
                    )
                }

                if (changedCount > 0 || errorCount > 0) {
                    Row(
                        modifier = GlanceModifier.padding(start = 6.dp, top = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "•",
                            style = TextStyle(
                                color = palette.dot,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            modifier = GlanceModifier.padding(top = 1.dp)
                        )

                        if (changedCount > 0) {
                            Text(
                                text = "$changedCount",
                                style = TextStyle(
                                    color = palette.primaryAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = GlanceModifier.padding(start = 4.dp)
                            )
                        }

                        if (changedCount > 0 && errorCount > 0) {
                            Text(
                                text = "•",
                                style = TextStyle(
                                    color = palette.dot,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                modifier = GlanceModifier.padding(start = 4.dp, top = 1.dp)
                            )
                        }

                        if (errorCount > 0) {
                            Text(
                                text = "$errorCount",
                                style = TextStyle(
                                    color = palette.errorAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = GlanceModifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }

            if (changedCount == 0 && errorCount == 0) {
                Spacer(modifier = GlanceModifier.height(2.dp))

                val statusSubtitle = when {
                    !isMasterEnabled -> context.getString(R.string.widget_monitoring_disabled)
                    isSleepMode -> context.getString(R.string.status_service_sleep, prefs.quietEndHour)
                    prefs.onlyWifiEnabled && !isUnmeteredWifi -> context.getString(R.string.status_service_waiting_wifi)
                    else -> context.getString(R.string.widget_no_new_changes)
                }

                val subtitleColor = when {
                    !isMasterEnabled -> palette.errorAccent
                    isSleepMode -> palette.sleepAccent
                    prefs.onlyWifiEnabled && !isUnmeteredWifi -> palette.warningAccent
                    else -> palette.secondaryText
                }

                Text(
                    text = statusSubtitle,
                    style = TextStyle(
                        color = subtitleColor,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }
    }
}

/**
 * 2. Expanded List Widget Layout
 */
@OptIn(ExperimentalGlanceApi::class)
@Composable
private fun ExpandedWidgetLayout(
    context: Context,
    pages: List<WebPage>,
    changedCount: Int,
    errorCount: Int = 0,
    prefs: UserPreferences,
    isUnmeteredWifi: Boolean,
    palette: WidgetPalette
) {
    val size = LocalSize.current
    val isNarrow = size.width < 180.dp

    val mainIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_MAIN
        addCategory(Intent.CATEGORY_LAUNCHER)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            identifier = "widget_home"
        }
        putExtra(MutateGlanceWidget.EXTRA_WIDGET_OPEN_SITES, true)
    }

    val isMasterEnabled = prefs.masterMonitoringEnabled
    val isSleepMode = prefs.isQuietHoursActive()
    val splashOptions = getSplashActivityOptions()

    val headerOuterHorizontalPadding = if (isNarrow) 6.dp else 8.dp
    val emptyHorizontalPadding = if (isNarrow) 12.dp else 16.dp

    Column(modifier = GlanceModifier.fillMaxSize()) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = headerOuterHorizontalPadding, vertical = 0.dp)
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
                    .cornerRadius(14.dp)
                    .clickable(
                        onClick = actionStartActivity(mainIntent, activityOptions = splashOptions),
                        rippleOverride = R.drawable.widget_item_ripple
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.getString(R.string.app_name),
                    maxLines = 1,
                    style = TextStyle(
                        color = palette.primaryText,
                        fontSize = if (isNarrow) 18.sp else 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                if (pages.isNotEmpty()) {
                    if (!isMasterEnabled) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_power),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(palette.errorAccent),
                            modifier = GlanceModifier
                                .padding(start = 6.dp, top = 2.dp)
                                .size(if (isNarrow) 18.dp else 20.dp)
                        )
                    } else if (isSleepMode) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_bedtime),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(palette.sleepAccent),
                            modifier = GlanceModifier
                                .padding(start = 6.dp, top = 2.dp)
                                .size(if (isNarrow) 18.dp else 20.dp)
                        )
                    } else if (prefs.onlyWifiEnabled) {
                        Image(
                            provider = ImageProvider(
                                if (isUnmeteredWifi) R.drawable.ic_widget_wifi else R.drawable.ic_widget_wifi_off
                            ),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(
                                if (isUnmeteredWifi) palette.primaryAccent else palette.warningAccent
                            ),
                            modifier = GlanceModifier
                                .padding(start = 6.dp, top = 2.dp)
                                .size(if (isNarrow) 18.dp else 20.dp)
                        )
                    }
                } else if (isMasterEnabled && !isSleepMode && prefs.onlyWifiEnabled && isUnmeteredWifi) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_wifi),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(palette.primaryAccent),
                        modifier = GlanceModifier
                            .padding(start = 6.dp, top = 2.dp)
                            .size(if (isNarrow) 18.dp else 20.dp)
                    )
                }

                if (changedCount > 0 || errorCount > 0) {
                    Row(
                        modifier = GlanceModifier.padding(start = 6.dp, top = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "•",
                            style = TextStyle(
                                color = palette.dot,
                                fontSize = if (isNarrow) 13.sp else 14.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            modifier = GlanceModifier.padding(top = 1.dp)
                        )

                        if (changedCount > 0) {
                            Text(
                                text = "$changedCount",
                                style = TextStyle(
                                    color = palette.primaryAccent,
                                    fontSize = if (isNarrow) 15.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = GlanceModifier.padding(start = 4.dp)
                            )
                        }

                        if (changedCount > 0 && errorCount > 0) {
                            Text(
                                text = "•",
                                style = TextStyle(
                                    color = palette.dot,
                                    fontSize = if (isNarrow) 13.sp else 14.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                modifier = GlanceModifier.padding(start = 4.dp, top = 1.dp)
                            )
                        }

                        if (errorCount > 0) {
                            Text(
                                text = "$errorCount",
                                style = TextStyle(
                                    color = palette.errorAccent,
                                    fontSize = if (isNarrow) 15.sp else 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = GlanceModifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (pages.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = emptyHorizontalPadding)
                    .cornerRadius(18.dp)
                    .clickable(
                        onClick = actionStartActivity(mainIntent, activityOptions = splashOptions),
                        rippleOverride = R.drawable.widget_item_ripple
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val circleDp = if (isNarrow) 40.dp else 52.dp
                    val iconDp = if (isNarrow) 20.dp else 28.dp

                    val isWaitingForWifi = prefs.onlyWifiEnabled && !isUnmeteredWifi
                    val stateIcon = when {
                        !isMasterEnabled -> R.drawable.ic_widget_power
                        isSleepMode -> R.drawable.ic_widget_bedtime
                        isWaitingForWifi -> R.drawable.ic_widget_wifi_off
                        else -> R.drawable.ic_widget_check
                    }
                    val stateColor = when {
                        !isMasterEnabled -> palette.errorAccent
                        isSleepMode -> palette.sleepAccent
                        isWaitingForWifi -> palette.warningAccent
                        else -> palette.primaryAccent
                    }
                    val badgeBgColor = when {
                        !isMasterEnabled -> palette.badgeBgError
                        isSleepMode -> palette.badgeBgSleep
                        isWaitingForWifi -> palette.badgeBgWarning
                        else -> palette.badgeBgNormal
                    }

                    Box(
                        modifier = GlanceModifier
                            .size(circleDp)
                            .cornerRadius(circleDp / 2)
                            .background(badgeBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(stateIcon),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(stateColor),
                            modifier = GlanceModifier.size(iconDp)
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(10.dp))

                    val emptyText = when {
                        !isMasterEnabled -> context.getString(R.string.widget_monitoring_disabled)
                        isSleepMode -> context.getString(R.string.status_service_sleep, prefs.quietEndHour)
                        isWaitingForWifi -> context.getString(R.string.status_service_waiting_wifi)
                        else -> context.getString(R.string.widget_no_new_changes)
                    }

                    Text(
                        text = emptyText,
                        maxLines = 2,
                        style = TextStyle(
                            color = palette.secondaryText,
                            fontSize = if (isNarrow) 12.sp else 14.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            }
        } else {
            val listContent: LazyListScope.() -> Unit = {
                items(pages, itemId = { it.id }) { page ->
                    WidgetItemRow(context, page, palette)
                }
            }
            if (splashOptions != null) {
                LazyColumn(
                    activityOptions = splashOptions,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(end = 4.dp),
                    content = listContent
                )
            } else {
                LazyColumn(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(end = 4.dp),
                    content = listContent
                )
            }
        }
    }
}

@OptIn(ExperimentalGlanceApi::class)
@Composable
private fun WidgetItemRow(
    context: Context,
    page: WebPage,
    palette: WidgetPalette
) {
    val size = LocalSize.current
    val isNarrow = size.width < 180.dp

    val pageIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_MAIN
        addCategory(Intent.CATEGORY_LAUNCHER)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            identifier = "widget_page_${page.id}"
        }
        putExtra(NotificationHelper.EXTRA_PAGE_ID, page.id)
    }

    val statusDisplay = buildPageStatusDisplay(page, context.resources)
    val subtitleColor = if (statusDisplay.primaryTone == PageStatusTone.ERROR) {
        palette.errorAccent
    } else {
        palette.primaryAccent
    }
    val outerStartPadding = if (isNarrow) 6.dp else 8.dp
    val scrollbarGutterEndPadding = if (isNarrow) 8.dp else 10.dp

    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(
                start = outerStartPadding,
                end = scrollbarGutterEndPadding,
                top = 2.dp,
                bottom = 2.dp
            )
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(14.dp)
                .clickable(
                    onClick = actionStartActivity(pageIntent, activityOptions = getSplashActivityOptions()),
                    rippleOverride = R.drawable.widget_item_ripple
                )
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = page.name,
                maxLines = 1,
                style = TextStyle(
                    color = palette.primaryText,
                    fontSize = if (isNarrow) 14.5.sp else 16.sp,
                    fontWeight = if (page.hasChanges) FontWeight.Bold else FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = statusDisplay.primaryText,
                maxLines = if (isNarrow) 2 else 1,
                style = TextStyle(
                    color = subtitleColor,
                    fontSize = if (isNarrow) 12.sp else 13.5.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            if (!statusDisplay.secondaryText.isNullOrBlank()) {
                Spacer(modifier = GlanceModifier.height(1.dp))
                Text(
                    text = statusDisplay.secondaryText,
                    maxLines = 1,
                    style = TextStyle(
                        color = palette.secondaryText,
                        fontSize = if (isNarrow) 11.sp else 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }
    }
}

class MutateAppWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MutateGlanceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MutateGlanceWidget.ensureWallpaperListener(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        MutateGlanceWidget.ensureWallpaperListener(context)
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }
}