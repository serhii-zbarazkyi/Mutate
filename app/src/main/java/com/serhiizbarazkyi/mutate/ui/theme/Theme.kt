package com.serhiizbarazkyi.mutate.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils

enum class MutateSnackbarTone {
    UPDATE,
    SUCCESS,
    NEUTRAL,
    WARNING,
    ERROR
}

@Immutable
data class MutateSnackbarPalette(
    val container: Color,
    val content: Color,
    val secondaryContent: Color,
    val action: Color,
    val errorIcon: Color
)

@Immutable
data class MutateSnackbarToneColors(
    val container: Color,
    val border: Color,
    val icon: Color,
    val iconContainer: Color,
    val content: Color,
    val secondaryContent: Color,
    val action: Color
)

@Immutable
data class MutateSnackbarPalettes(
    val update: MutateSnackbarToneColors,
    val success: MutateSnackbarToneColors,
    val neutral: MutateSnackbarToneColors,
    val warning: MutateSnackbarToneColors,
    val error: MutateSnackbarToneColors
) {
    fun forTone(tone: MutateSnackbarTone): MutateSnackbarToneColors = when (tone) {
        MutateSnackbarTone.UPDATE -> update
        MutateSnackbarTone.SUCCESS -> success
        MutateSnackbarTone.NEUTRAL -> neutral
        MutateSnackbarTone.WARNING -> warning
        MutateSnackbarTone.ERROR -> error
    }
}

val LocalMutateSnackbarPalette = staticCompositionLocalOf {
    MutateSnackbarPalette(
        container = Color(0xFF454F60),
        content = Color.White,
        secondaryContent = Color.White.copy(alpha = 0.82f),
        action = Color(0xFFA8C7FA),
        errorIcon = Color(0xFFFFB4AB)
    )
}

private val DefaultToneColors = MutateSnackbarToneColors(
    container = Color(0xFF282A30),
    border = Color(0xFF3E434D),
    icon = Color(0xFFA8C7FA),
    iconContainer = Color(0xFFA8C7FA).copy(alpha = 0.16f),
    content = Color.White,
    secondaryContent = Color.White.copy(alpha = 0.78f),
    action = Color(0xFFA8C7FA)
)

val LocalMutateSnackbarPalettes = staticCompositionLocalOf {
    MutateSnackbarPalettes(
        update = DefaultToneColors,
        success = DefaultToneColors,
        neutral = DefaultToneColors,
        warning = DefaultToneColors,
        error = DefaultToneColors
    )
}

val MutateMaterialShapes = Shapes(
    extraSmall = MutateShapes.extraSmall,
    small = MutateShapes.small,
    medium = MutateShapes.medium,
    large = MutateShapes.large,
    extraLarge = RoundedCornerShape(32.dp),
    largeIncreased = MutateShapes.large,
    extraLargeIncreased = RoundedCornerShape(36.dp)
)

// 1. Graphite dark
private val MutateDarkColorScheme = darkColorScheme(
    background = Color(0xFF121316),
    surface = Color(0xFF1E2024),
    surfaceVariant = Color(0xFF282A30),
    surfaceContainerLowest = Color(0xFF0E0F12),
    surfaceContainerLow = Color(0xFF191B1F),
    surfaceContainer = Color(0xFF22252B),
    surfaceContainerHigh = Color(0xFF282A30),
    surfaceContainerHighest = Color(0xFF2D3037),
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF1E3A6E),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFF7FCFFF),
    onSecondary = Color(0xFF00344F),
    secondaryContainer = Color(0xFF004B6F),
    onSecondaryContainer = Color(0xFFC5E7FF),
    tertiary = Color(0xFFFFB878),
    onTertiary = Color(0xFF4F2500),
    tertiaryContainer = Color(0xFF52351E),
    onTertiaryContainer = Color(0xFFFFE5CC),
    onSurface = Color(0xFFE3E2E6),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF3E434D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// 2. Deep black for OLED/AMOLED
private val MutateOledColorScheme = darkColorScheme(
    background = Color(0xFF070709),
    surface = Color(0xFF191B20),
    surfaceVariant = Color(0xFF1E2024),
    surfaceContainerLowest = Color(0xFF070709),
    surfaceContainerLow = Color(0xFF101215),
    surfaceContainer = Color(0xFF1A1C20),
    surfaceContainerHigh = Color(0xFF22252B),
    surfaceContainerHighest = Color(0xFF282A30),
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF1E3A6E),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFF7FCFFF),
    onSecondary = Color(0xFF00344F),
    secondaryContainer = Color(0xFF004B6F),
    onSecondaryContainer = Color(0xFFC5E7FF),
    tertiary = Color(0xFFFFB878),
    onTertiary = Color(0xFF4F2500),
    tertiaryContainer = Color(0xFF452C18),
    onTertiaryContainer = Color(0xFFFFE5CC),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF383D48),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// 3. Light (Neutral Studio / Platinum)
private val MutateLightColorScheme = lightColorScheme(
    background = Color(0xFFF2F3F6),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECEEF2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF2F3F6),
    surfaceContainerHigh = Color(0xFFECEEF2),
    surfaceContainerHighest = Color(0xFFE5E8EE),
    primary = Color(0xFF1A73E8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1ECFD),
    onPrimaryContainer = Color(0xFF0D47A1),
    secondary = Color(0xFF4A607A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3E4F7),
    onSecondaryContainer = Color(0xFF071E33),
    tertiary = Color(0xFF9C5211),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE5CC),
    onTertiaryContainer = Color(0xFF331800),
    onSurface = Color(0xFF1A1C20),
    onSurfaceVariant = Color(0xFF5F636E),
    outline = Color(0xFF8F919A),
    outlineVariant = Color(0xFFD0D5DD),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = Color(0xFF410002)
)

private data class DerivedDynamicAccents(
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val onTertiary: Color
)

private fun Color.chroma(): Float = maxOf(red, green, blue) - minOf(red, green, blue)

private fun resolveDisplayContext(context: Context): Context {
    return try {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        if (display != null) context.createDisplayContext(display) else context
    } catch (_: Throwable) {
        context
    }
}

private fun isSystemColorPaletteEnabled(context: Context): Boolean {
    return try {
        // Samsung One UI writes 0 when Color Palette is disabled in Wallpaper & Style; defaults to 1 on AOSP/Pixel
        Settings.System.getInt(context.contentResolver, "wallpapertheme_state", 1) != 0
    } catch (_: Throwable) {
        true
    }
}

private fun resolveWallpaperSeedColorSafe(context: Context): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
    return try {
        val wm = WallpaperManager.getInstance(resolveDisplayContext(context))
        val wallpaperColors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        if (wallpaperColors != null) {
            return Color(wallpaperColors.primaryColor.toArgb())
        }
        // Samsung One UI may return null from getWallpaperColors while still exposing getSeedColors(FLAG_SYSTEM)
        val seedMethod = wm.javaClass.getMethod("getSeedColors", Int::class.javaPrimitiveType)
        val rawResult = seedMethod.invoke(wm, WallpaperManager.FLAG_SYSTEM)
        val seedInt = (rawResult as? IntArray)?.firstOrNull()
            ?: (rawResult as? List<*>)?.firstOrNull() as? Int
        seedInt?.let(::Color)
    } catch (_: Throwable) {
        null
    }
}

private fun deriveAccentsFromWallpaperSeed(seedColor: Color, isDark: Boolean): DerivedDynamicAccents? {
    return try {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(seedColor.toArgb(), hsl)
        val hue = hsl[0]
        val sat = hsl[1]

        // Ignore greyscale / monochrome wallpapers and fall back to studio blue
        if (sat < 0.12f) return null

        val secondaryHue = (hue + 15f) % 360f
        val tertiaryHue = (hue + 48f) % 360f
        if (isDark) {
            val primary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.48f, 0.78f), 0.78f)))
            val onPrimary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.45f, 0.75f), 0.20f)))
            val secondary = Color(ColorUtils.HSLToColor(floatArrayOf(secondaryHue, (sat * 0.65f).coerceIn(0.32f, 0.55f), 0.76f)))
            val onSecondary = Color(ColorUtils.HSLToColor(floatArrayOf(secondaryHue, (sat * 0.65f).coerceIn(0.30f, 0.55f), 0.20f)))
            val tertiary = Color(ColorUtils.HSLToColor(floatArrayOf(tertiaryHue, (sat * 0.72f).coerceIn(0.40f, 0.68f), 0.78f)))
            val onTertiary = Color(ColorUtils.HSLToColor(floatArrayOf(tertiaryHue, (sat * 0.70f).coerceIn(0.40f, 0.65f), 0.20f)))
            DerivedDynamicAccents(primary, onPrimary, secondary, onSecondary, tertiary, onTertiary)
        } else {
            val primary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.45f, 0.72f), 0.42f)))
            val secondary = Color(ColorUtils.HSLToColor(floatArrayOf(secondaryHue, (sat * 0.65f).coerceIn(0.28f, 0.48f), 0.44f)))
            val tertiary = Color(ColorUtils.HSLToColor(floatArrayOf(tertiaryHue, (sat * 0.72f).coerceIn(0.38f, 0.65f), 0.40f)))
            DerivedDynamicAccents(primary, Color.White, secondary, Color.White, tertiary, Color.White)
        }
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun MutateTheme(
    themeMode: Int = 0, // 0 = Auto, 1 = Light, 2 = Dark System, 3 = OLED Pure Black
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemIsDark = isSystemInDarkTheme()

    val isDark = when (themeMode) {
        1 -> false
        2, 3 -> true
        else -> systemIsDark
    }

    val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var paletteRevision by remember { mutableIntStateOf(0) }

    if (dynamicColorAvailable && themeMode in 0..2) {
        DisposableEffect(context) {
            val mainHandler = Handler(Looper.getMainLooper())
            val resolver = context.applicationContext.contentResolver
            val observer = object : ContentObserver(mainHandler) {
                override fun onChange(selfChange: Boolean) {
                    paletteRevision++
                }
            }
            runCatching {
                Settings.System.getUriFor("wallpapertheme_state")?.let { uri ->
                    resolver.registerContentObserver(uri, false, observer)
                }
            }

            val wm = runCatching { WallpaperManager.getInstance(resolveDisplayContext(context)) }.getOrNull()
            val colorListener = WallpaperManager.OnColorsChangedListener { _, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    paletteRevision++
                }
            }
            runCatching { wm?.addOnColorsChangedListener(colorListener, mainHandler) }

            onDispose {
                runCatching { resolver.unregisterContentObserver(observer) }
                runCatching { wm?.removeOnColorsChangedListener(colorListener) }
            }
        }
    }

    val baseColorScheme = when {
        themeMode == 3 -> MutateOledColorScheme
        dynamicColorAvailable && isDark -> dynamicDarkColorScheme(context)
        dynamicColorAvailable && !isDark -> dynamicLightColorScheme(context)
        isDark -> MutateDarkColorScheme
        else -> MutateLightColorScheme
    }

    // Preserve dynamic Material You accents while locking surface contrast on One UI
    // and reinforcing container tints so pills/chips never wash out to flat grey.
    val colorScheme = if (dynamicColorAvailable && themeMode in 0..2) {
        val isPaletteEnabled = remember(context, paletteRevision) {
            isSystemColorPaletteEnabled(context)
        }
        val hasSystemChromaticSeed = isPaletteEnabled && baseColorScheme.primary.chroma() >= 0.08f
        val wallpaperDerivedAccents = remember(context, isDark, paletteRevision, hasSystemChromaticSeed, isPaletteEnabled) {
            if (isPaletteEnabled && !hasSystemChromaticSeed) {
                resolveWallpaperSeedColorSafe(context)?.let { seed ->
                    deriveAccentsFromWallpaperSeed(seed, isDark)
                }
            } else {
                null
            }
        }

        if (isDark) {
            val lockedSurface = Color(0xFF1E2024)
            val fallback = MutateDarkColorScheme
            val effectivePrimary = when {
                hasSystemChromaticSeed -> baseColorScheme.primary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.primary
                else -> fallback.primary
            }
            val effectiveOnPrimary = when {
                hasSystemChromaticSeed -> baseColorScheme.onPrimary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.onPrimary
                else -> fallback.onPrimary
            }
            val hasChromaticSecondary = hasSystemChromaticSeed && baseColorScheme.secondary.chroma() >= 0.08f
            val effectiveSecondary = when {
                hasChromaticSecondary -> baseColorScheme.secondary
                hasSystemChromaticSeed -> effectivePrimary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.secondary
                else -> fallback.secondary
            }
            val effectiveOnSecondary = when {
                hasChromaticSecondary -> baseColorScheme.onSecondary
                hasSystemChromaticSeed -> effectiveOnPrimary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.onSecondary
                else -> fallback.onSecondary
            }
            val hasChromaticTertiary = hasSystemChromaticSeed && baseColorScheme.tertiary.chroma() >= 0.06f
            val effectiveTertiary = when {
                hasChromaticTertiary -> baseColorScheme.tertiary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.tertiary
                else -> fallback.tertiary
            }
            val effectiveOnTertiary = when {
                hasChromaticTertiary -> baseColorScheme.onTertiary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.onTertiary
                else -> fallback.onTertiary
            }
            val hasEffectiveAccent = hasSystemChromaticSeed || wallpaperDerivedAccents != null
            val hasEffectiveTertiary = hasChromaticTertiary || wallpaperDerivedAccents != null

            baseColorScheme.copy(
                background = Color(0xFF121316),
                surface = lockedSurface,
                surfaceVariant = Color(0xFF282A30),
                surfaceContainerLowest = Color(0xFF0E0F12),
                surfaceContainerLow = Color(0xFF191B1F),
                surfaceContainer = Color(0xFF22252B),
                surfaceContainerHigh = Color(0xFF282A30),
                surfaceContainerHighest = Color(0xFF2D3037),
                primary = effectivePrimary,
                onPrimary = effectiveOnPrimary,
                primaryContainer = if (hasEffectiveAccent) lerp(lockedSurface, effectivePrimary, 0.24f) else fallback.primaryContainer,
                onPrimaryContainer = if (hasEffectiveAccent) lerp(effectivePrimary, Color.White, 0.42f) else fallback.onPrimaryContainer,
                secondary = effectiveSecondary,
                onSecondary = effectiveOnSecondary,
                secondaryContainer = if (hasEffectiveAccent) lerp(lockedSurface, effectiveSecondary, 0.20f) else fallback.secondaryContainer,
                onSecondaryContainer = if (hasEffectiveAccent) lerp(effectiveSecondary, Color.White, 0.42f) else fallback.onSecondaryContainer,
                tertiary = effectiveTertiary,
                onTertiary = effectiveOnTertiary,
                tertiaryContainer = if (hasEffectiveTertiary) lerp(lockedSurface, effectiveTertiary, 0.24f) else fallback.tertiaryContainer,
                onTertiaryContainer = if (hasEffectiveTertiary) lerp(effectiveTertiary, Color.White, 0.46f) else fallback.onTertiaryContainer
            )
        } else {
            val lockedSurface = Color(0xFFFFFFFF)
            val fallback = MutateLightColorScheme
            val effectivePrimary = when {
                hasSystemChromaticSeed -> baseColorScheme.primary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.primary
                else -> fallback.primary
            }
            val effectiveOnPrimary = when {
                hasSystemChromaticSeed -> baseColorScheme.onPrimary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.onPrimary
                else -> fallback.onPrimary
            }
            val hasChromaticSecondary = hasSystemChromaticSeed && baseColorScheme.secondary.chroma() >= 0.08f
            val effectiveSecondary = when {
                hasChromaticSecondary -> baseColorScheme.secondary
                hasSystemChromaticSeed -> effectivePrimary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.secondary
                else -> fallback.secondary
            }
            val effectiveOnSecondary = when {
                hasChromaticSecondary -> baseColorScheme.onSecondary
                hasSystemChromaticSeed -> effectiveOnPrimary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.onSecondary
                else -> fallback.onSecondary
            }
            val hasChromaticTertiary = hasSystemChromaticSeed && baseColorScheme.tertiary.chroma() >= 0.06f
            val effectiveTertiary = when {
                hasChromaticTertiary -> baseColorScheme.tertiary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.tertiary
                else -> fallback.tertiary
            }
            val effectiveOnTertiary = when {
                hasChromaticTertiary -> baseColorScheme.onTertiary
                wallpaperDerivedAccents != null -> wallpaperDerivedAccents.onTertiary
                else -> fallback.onTertiary
            }
            val hasEffectiveAccent = hasSystemChromaticSeed || wallpaperDerivedAccents != null
            val hasEffectiveTertiary = hasChromaticTertiary || wallpaperDerivedAccents != null

            baseColorScheme.copy(
                background = Color(0xFFF2F3F6),
                surface = lockedSurface,
                surfaceVariant = Color(0xFFECEEF2),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF7F8FA),
                surfaceContainer = Color(0xFFF2F3F6),
                surfaceContainerHigh = Color(0xFFECEEF2),
                surfaceContainerHighest = Color(0xFFE5E8EE),
                primary = effectivePrimary,
                onPrimary = effectiveOnPrimary,
                primaryContainer = if (hasEffectiveAccent) lerp(lockedSurface, effectivePrimary, 0.14f) else fallback.primaryContainer,
                onPrimaryContainer = if (hasEffectiveAccent) lerp(effectivePrimary, Color.Black, 0.30f) else fallback.onPrimaryContainer,
                secondary = effectiveSecondary,
                onSecondary = effectiveOnSecondary,
                secondaryContainer = if (hasEffectiveAccent) lerp(lockedSurface, effectiveSecondary, 0.16f) else fallback.secondaryContainer,
                onSecondaryContainer = if (hasEffectiveAccent) lerp(effectiveSecondary, Color.Black, 0.34f) else fallback.onSecondaryContainer,
                tertiary = effectiveTertiary,
                onTertiary = effectiveOnTertiary,
                tertiaryContainer = if (hasEffectiveTertiary) lerp(lockedSurface, effectiveTertiary, 0.16f) else fallback.tertiaryContainer,
                onTertiaryContainer = if (hasEffectiveTertiary) lerp(effectiveTertiary, Color.Black, 0.36f) else fallback.onTertiaryContainer
            )
        }
    } else {
        baseColorScheme
    }

    val snackbarPalette = remember(
        isDark,
        themeMode,
        colorScheme.primary,
        colorScheme.onPrimaryContainer,
        colorScheme.onSurface,
        colorScheme.error
    ) {
        when {
            themeMode == 3 -> {
                MutateSnackbarPalette(
                    container = lerp(Color(0xFF141619), colorScheme.primary, 0.24f),
                    content = Color.White,
                    secondaryContent = Color.White.copy(alpha = 0.82f),
                    action = colorScheme.primary,
                    errorIcon = colorScheme.error
                )
            }
            isDark -> {
                MutateSnackbarPalette(
                    container = lerp(Color(0xFF1E2024), colorScheme.primary, 0.28f),
                    content = Color.White,
                    secondaryContent = Color.White.copy(alpha = 0.82f),
                    action = lerp(colorScheme.primary, Color.White, 0.20f),
                    errorIcon = colorScheme.error
                )
            }
            else -> {
                val neutralInk = colorScheme.onSurface
                MutateSnackbarPalette(
                    container = lerp(Color(0xFFFFFFFF), colorScheme.primary, 0.14f),
                    content = neutralInk,
                    secondaryContent = neutralInk.copy(alpha = 0.72f),
                    action = colorScheme.onPrimaryContainer,
                    errorIcon = colorScheme.error
                )
            }
        }
    }

    val snackbarPalettes = remember(
        isDark,
        themeMode,
        colorScheme.primary,
        colorScheme.onSurface,
        colorScheme.onSurfaceVariant,
        colorScheme.error
    ) {
        val baseSurface = when {
            themeMode == 3 -> Color(0xFF141619)
            isDark -> Color(0xFF1E2024)
            else -> Color(0xFFFFFFFF)
        }
        val tintFraction = if (isDark) 0.24f else 0.22f
        val borderAlpha = if (isDark) 0.44f else 0.45f
        val iconBgAlpha = if (isDark) 0.20f else 0.18f
        val primaryText = if (isDark) Color.White else colorScheme.onSurface
        val secondaryText = if (isDark) Color.White.copy(alpha = 0.78f) else colorScheme.onSurfaceVariant

        fun buildAccentColors(accent: Color): MutateSnackbarToneColors = MutateSnackbarToneColors(
            container = lerp(baseSurface, accent, tintFraction),
            border = accent.copy(alpha = borderAlpha),
            icon = accent,
            iconContainer = accent.copy(alpha = iconBgAlpha),
            content = primaryText,
            secondaryContent = secondaryText,
            action = if (isDark) lerp(accent, Color.White, 0.18f) else accent
        )

        val successAccent = if (isDark) MutateStatusColors.activeDark else MutateStatusColors.activeLight
        val warningAccent = if (isDark) MutateStatusColors.warningDark else MutateStatusColors.warningLight
        val neutralAccent = if (isDark) Color(0xFF9BB4D8) else Color(0xFF476282)

        MutateSnackbarPalettes(
            update = buildAccentColors(colorScheme.primary),
            success = buildAccentColors(successAccent),
            neutral = buildAccentColors(neutralAccent),
            warning = buildAccentColors(warningAccent),
            error = buildAccentColors(colorScheme.error)
        )
    }

    val customTextSelectionColors = TextSelectionColors(
        handleColor = colorScheme.primary,
        backgroundColor = colorScheme.primary.copy(alpha = if (isDark) 0.32f else 0.22f)
    )

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        shapes = MutateMaterialShapes
    ) {
        CompositionLocalProvider(
            LocalTextSelectionColors provides customTextSelectionColors,
            LocalRippleConfiguration provides RippleConfiguration(color = colorScheme.primary),
            LocalMutateSnackbarPalette provides snackbarPalette,
            LocalMutateSnackbarPalettes provides snackbarPalettes,
            content = content
        )
    }
}