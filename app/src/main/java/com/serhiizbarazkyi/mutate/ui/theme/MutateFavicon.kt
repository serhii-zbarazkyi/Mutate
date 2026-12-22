package com.serhiizbarazkyi.mutate.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.SiteColorTag
import com.serhiizbarazkyi.mutate.util.FaviconStore
import com.serhiizbarazkyi.mutate.util.LocalNetworkHelper
import com.serhiizbarazkyi.mutate.util.getDomain
import kotlin.math.abs

private val FAVICON_BG_LIGHT = listOf(Color(0xFFE3F2FD), Color(0xFFF3E5F5), Color(0xFFE8F5E9), Color(0xFFFFF3E0), Color(0xFFFFEBEE), Color(0xFFE0F2F1))
private val FAVICON_TEXT_LIGHT = listOf(Color(0xFF1565C0), Color(0xFF6A1B9A), Color(0xFF2E7D32), Color(0xFFEF6C00), Color(0xFFC62828), Color(0xFF00695C))
private val FAVICON_BG_DARK = listOf(Color(0xFF0D47A1), Color(0xFF4A148C), Color(0xFF1B5E20), Color(0xFFE65100), Color(0xFFB71C1C), Color(0xFF004D40))
private val FAVICON_TEXT_DARK = listOf(Color(0xFFBBDEFB), Color(0xFFE1BEE7), Color(0xFFC8E6C9), Color(0xFFFFE0B2), Color(0xFFFFCDD2), Color(0xFFB2DFDB))
private val GrayscaleColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun MutateFavicon(
    url: String,
    modifier: Modifier = Modifier,
    name: String = "",
    containerSize: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = MutateShapes.extraSmall,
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
    val colorIndex = remember(domain) { abs(domain.hashCode()) % FAVICON_BG_LIGHT.size }

    val activeBgColor = if (isDark) FAVICON_BG_DARK[colorIndex].copy(alpha = 0.5f) else FAVICON_BG_LIGHT[colorIndex]
    val activeTextColor = if (isDark) FAVICON_TEXT_DARK[colorIndex] else FAVICON_TEXT_LIGHT[colorIndex]

    val bgColor = if (isActive) activeBgColor else MaterialTheme.colorScheme.surfaceContainer
    val textColor = if (isActive) activeTextColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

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
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(
                    if (allowNetworkFetch) CachePolicy.ENABLED else CachePolicy.DISABLED
                )
                .build()
        }
    }
    var isFaviconLoaded by remember(iconUrl) { mutableStateOf(false) }

    Surface(
        shape = shape,
        color = bgColor,
        border = null,
        modifier = modifier.size(containerSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!isFaviconLoaded || imageRequest == null) {
                Text(
                    text = letter,
                    fontSize = (containerSize.value * 0.45f).sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }

            if (imageRequest != null && iconUrl != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    alpha = if (isActive) 1f else 0.58f,
                    colorFilter = if (isActive) null else GrayscaleColorFilter,
                    onLoading = { isFaviconLoaded = false },
                    onSuccess = { isFaviconLoaded = true },
                    onError = { state ->
                        isFaviconLoaded = false
                        FaviconStore.markFailed(iconUrl, state.result.throwable)
                    },
                    modifier = Modifier
                        .size(iconSize)
                        .clip(shape)
                )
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
    iconSize: Dp = 20.dp,
    shape: Shape = MutateShapes.extraSmall,
    allowNetworkFetch: Boolean = true
) {
    val tagColor = remember(colorTag) { SiteColorTag.fromId(colorTag).color }
    val dotSize = if (containerSize >= 44.dp) 11.dp else 10.dp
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
                    .padding(1.5.dp)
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