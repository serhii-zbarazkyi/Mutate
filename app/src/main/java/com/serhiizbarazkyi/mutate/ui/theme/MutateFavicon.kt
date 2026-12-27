package com.serhiizbarazkyi.mutate.ui.theme

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.get
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.util.FaviconStore
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.getDomain
import java.util.concurrent.ConcurrentHashMap

private val GrayscaleColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
private val DarkThemeLightBackingColor = Color(0xFFEAECEF)
private val MONOGRAM_COLORS_LIGHT = listOf(
    Color(0xFF1A66C2), // Blue
    Color(0xFF6B4EA8), // Purple
    Color(0xFF157A75), // Teal
    Color(0xFF2B7A4B), // Green
    Color(0xFFC05E1A), // Amber
    Color(0xFFB83B4B)  // Rose
)
private val MONOGRAM_COLORS_DARK = listOf(
    Color(0xFF7FB8FF), // Blue
    Color(0xFFC2A8F0), // Purple
    Color(0xFF6CD3CB), // Teal
    Color(0xFF7BD49D), // Green
    Color(0xFFFFB478), // Amber
    Color(0xFFF49AA2)  // Rose
)
private val darkTransparentIconCache = ConcurrentHashMap<String, Boolean>()
private const val MAX_DARK_ICON_CACHE_SIZE = 512

private fun isDarkTransparentIcon(drawable: Drawable?): Boolean {
    val rawBitmap = (drawable as? BitmapDrawable)?.bitmap ?: return false
    if (rawBitmap.width <= 0 || rawBitmap.height <= 0) return false
    val bitmap = if (rawBitmap.config == Bitmap.Config.HARDWARE) {
        rawBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return false
    } else {
        rawBitmap
    }

    val width = bitmap.width
    val height = bitmap.height
    val steps = 8
    var transparentCount = 0
    var opaqueCount = 0
    var darkNeutralOpaqueCount = 0

    for (yi in 0 until steps) {
        val y = ((yi + 0.5f) / steps * height).toInt().coerceIn(0, height - 1)
        for (xi in 0 until steps) {
            val x = ((xi + 0.5f) / steps * width).toInt().coerceIn(0, width - 1)
            val pixel = bitmap[x, y]
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) {
                transparentCount++
            } else {
                opaqueCount++
                val r = ((pixel shr 16) and 0xFF) / 255f
                val g = ((pixel shr 8) and 0xFF) / 255f
                val b = (pixel and 0xFF) / 255f
                val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
                val chroma = maxOf(r, g, b) - minOf(r, g, b)
                if (luminance < 0.22f && chroma < 0.22f) {
                    darkNeutralOpaqueCount++
                }
            }
        }
    }

    if (bitmap !== rawBitmap) {
        bitmap.recycle()
    }
    if (opaqueCount == 0) return false
    return transparentCount > 0 && (darkNeutralOpaqueCount.toFloat() / opaqueCount) >= 0.65f
}

@Composable
fun MutateFavicon(
    url: String,
    modifier: Modifier = Modifier,
    name: String = "",
    containerSize: Dp = 36.dp,
    iconSize: Dp = 30.dp,
    shape: Shape = RoundedCornerShape(10.dp),
    isActive: Boolean = true,
    allowNetworkFetch: Boolean = true
) {
    val domain = remember(url) { getDomain(url) }
    val letter = remember(name, domain) {
        name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase()
            ?: domain.removePrefix("www.").firstOrNull { it.isLetterOrDigit() }?.uppercase()
            ?: "🌐"
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconSizePx = remember(iconSize, density) { with(density) { iconSize.roundToPx() } }
    val faviconUrls by FaviconStore.observeUrls(context).collectAsState()
    val originKey = remember(url) { FaviconStore.normalizeOrigin(url) }
    val storedIconUrl = originKey?.let { faviconUrls[it] }

    val iconUrl = remember(url, storedIconUrl, context) {
        val candidate = storedIconUrl ?: FaviconStore.buildDefaultFaviconUrl(url)
        when {
            candidate == null -> null
            !FaviconStore.isSupportedFaviconUrl(candidate) -> null
            !FaviconStore.isSafeIconTarget(pageUrl = url, iconUrl = candidate) -> null
            LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, url) -> null
            LocalNetworkHelper.isBlockedByLocalNetworkPermission(context, candidate) -> null
            FaviconStore.isTemporarilyFailed(candidate) -> null
            else -> candidate
        }
    }

    val imageRequest = remember(iconUrl, context, iconSizePx, allowNetworkFetch) {
        iconUrl?.let { targetUrl ->
            ImageRequest.Builder(context)
                .data(targetUrl)
                .size(iconSizePx)
                .allowHardware(false)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(
                    if (allowNetworkFetch) CachePolicy.ENABLED else CachePolicy.DISABLED
                )
                .build()
        }
    }
    var isFaviconLoaded by remember(iconUrl) { mutableStateOf(false) }
    var needsLightBacking by remember(iconUrl) {
        mutableStateOf(iconUrl?.let { darkTransparentIconCache[it] } ?: false)
    }

    val iconClipShape = remember(containerSize) {
        RoundedCornerShape(if (containerSize >= 44.dp) 10.dp else 8.dp)
    }
    val monogramColorIndex = remember(domain) {
        (domain.hashCode() and 0x7FFFFFFF) % MONOGRAM_COLORS_LIGHT.size
    }
    val placeholderTextColor = if (isActive) {
        if (isDark) MONOGRAM_COLORS_DARK[monogramColorIndex] else MONOGRAM_COLORS_LIGHT[monogramColorIndex]
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    }
    val letterFontSize = remember(iconSize, density) {
        with(density) { (iconSize * 1.10f).toSp() }
    }
    val showLightBacking = isDark && isFaviconLoaded && imageRequest != null && needsLightBacking

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = null,
        modifier = modifier.size(containerSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!isFaviconLoaded || imageRequest == null) {
                Text(
                    text = letter,
                    fontFamily = FontFamily.Serif,
                    fontSize = letterFontSize,
                    lineHeight = letterFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    color = placeholderTextColor
                )
            }

            if (imageRequest != null && iconUrl != null) {
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconClipShape)
                        .then(
                            if (showLightBacking) {
                                Modifier
                                    .background(
                                        DarkThemeLightBackingColor.copy(
                                            alpha = if (isActive) 1f else 0.58f
                                        )
                                    )
                                    .padding(2.dp)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        alpha = if (isActive) 1f else 0.58f,
                        colorFilter = if (isActive) null else GrayscaleColorFilter,
                        onLoading = { isFaviconLoaded = false },
                        onSuccess = { state ->
                            isFaviconLoaded = true
                            val cached = darkTransparentIconCache[iconUrl]
                            if (cached != null) {
                                needsLightBacking = cached
                            } else {
                                val detected = isDarkTransparentIcon(state.result.drawable)
                                if (darkTransparentIconCache.size >= MAX_DARK_ICON_CACHE_SIZE) {
                                    darkTransparentIconCache.clear()
                                }
                                darkTransparentIconCache[iconUrl] = detected
                                needsLightBacking = detected
                            }
                        },
                        onError = { state ->
                            isFaviconLoaded = false
                            FaviconStore.markFailed(iconUrl, state.result.throwable)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun MutateBadgedFavicon(
    url: String,
    colorTag: Int,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    name: String = "",
    containerSize: Dp = 36.dp,
    iconSize: Dp = 30.dp,
    shape: Shape = RoundedCornerShape(10.dp),
    allowNetworkFetch: Boolean = true
) {
    val tagColor = remember(colorTag) { SiteColorTag.fromId(colorTag).color }
    val dotSize = if (containerSize >= 44.dp) 12.dp else 11.dp
    val badgeSize = if (containerSize >= 44.dp) 15.dp else 13.dp

    Box(
        modifier = modifier.size(containerSize),
        contentAlignment = Alignment.Center
    ) {
        MutateFavicon(
            url = url,
            name = name,
            containerSize = containerSize,
            iconSize = iconSize,
            shape = shape,
            isActive = isActive,
            allowNetworkFetch = allowNetworkFetch
        )

        if (colorTag != 0) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .align(Alignment.TopStart)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(tagColor)
            )
        }

        if (!isActive) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PauseCircle,
                    contentDescription = stringResource(R.string.status_badge_paused),
                    tint = MutateStatusColors.warning(),
                    modifier = Modifier.size(badgeSize)
                )
            }
        }
    }
}