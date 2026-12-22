package com.serhiizbarazkyi.mutate.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.JavascriptInterface
import android.net.http.SslError
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.util.UUID
import com.serhiizbarazkyi.mutate.R
import com.serhiizbarazkyi.mutate.ui.theme.MutateDotSeparator
import com.serhiizbarazkyi.mutate.ui.theme.MutateEmptyStatePlaceholder
import com.serhiizbarazkyi.mutate.ui.theme.MutateSegmentedControl
import com.serhiizbarazkyi.mutate.ui.theme.MutateShapes
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipPlacement
import com.serhiizbarazkyi.mutate.ui.theme.MutateTooltipWrapper
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.util.VisualPickerRequest
import com.serhiizbarazkyi.mutate.util.WebViewRequestHelper
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import org.json.JSONArray
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

private const val PICKER_WEB_MESSAGE_LISTENER_NAME = "mutateSelectorBridge"

private fun normalizeOriginString(url: String?): String? {
    val httpUrl = url?.trim()?.toHttpUrlOrNull() ?: return null
    val isDefaultPort = (httpUrl.scheme == "https" && httpUrl.port == 443) ||
            (httpUrl.scheme == "http" && httpUrl.port == 80)
    return if (isDefaultPort) {
        "${httpUrl.scheme}://${httpUrl.host}".lowercase()
    } else {
        "${httpUrl.scheme}://${httpUrl.host}:${httpUrl.port}".lowercase()
    }
}

private fun resolveBridgeScopeKey(url: String?): String? {
    val httpUrl = url?.trim()?.toHttpUrlOrNull() ?: return null
    return (httpUrl.topPrivateDomain() ?: httpUrl.host).lowercase()
}

private fun buildAllowedOriginRules(url: String?): Set<String> {
    val httpUrl = url?.trim()?.toHttpUrlOrNull() ?: return emptySet()
    val isDefaultPort = (httpUrl.scheme == "https" && httpUrl.port == 443) ||
            (httpUrl.scheme == "http" && httpUrl.port == 80)
    val schemes = if (httpUrl.scheme == "http") listOf("http", "https") else listOf(httpUrl.scheme)
    val rules = mutableSetOf<String>()
    for (scheme in schemes) {
        val portSuffix = if (isDefaultPort) "" else ":${httpUrl.port}"
        rules += "$scheme://${httpUrl.host}$portSuffix"
        rules += "$scheme://*.${httpUrl.host}$portSuffix"
        httpUrl.topPrivateDomain()?.let { registrableDomain ->
            rules += "$scheme://$registrableDomain$portSuffix"
            rules += "$scheme://*.$registrableDomain$portSuffix"
        }
    }
    return rules
}

class SelectorJsBridge(
    private val onSelected: (selector: String, text: String, matchCount: Int, similarCount: Int) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @Suppress("unused")
    @JavascriptInterface
    fun onElementSelected(selector: String, text: String, matchCount: Int, similarCount: Int) {
        val safeSelector = selector.take(2048)
        val safeText = text.take(200)
        // Dispatch callback onto Main Looper to guarantee safe Compose state mutation
        mainHandler.post {
            onSelected(safeSelector, safeText, matchCount, similarCount)
        }
    }
}

private fun createThemedWebViewContext(context: Context, isDark: Boolean): Context {
    val themeResId = if (isDark) R.style.Theme_Mutate_WebView_Dark else R.style.Theme_Mutate_WebView_Light
    return ContextThemeWrapper(context, themeResId).apply {
        val nightMode = if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        val config = Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
        }
        applyOverrideConfiguration(config)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VisualSelectorPickerDialog(
    request: VisualPickerRequest,
    onDismiss: () -> Unit,
    onSelectorSelected: (String) -> Unit
) {
    val targetUrl = request.url
    val titleText = request.title
    val isDesktopMode = request.isDesktopMode
    val proxyConfig = request.proxyConfig
    val allowMultiSelect = request.allowMultiSelect
    val initialSelectedSelectors = request.initialSelectedSelectors
    val hideQueuedOnAdd = request.hideQueuedOnAdd
    val appContext = LocalContext.current.applicationContext
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    var selectedSelector by rememberSaveable { mutableStateOf("") }
    var selectedPreviewText by rememberSaveable { mutableStateOf("") }
    var matchCount by rememberSaveable { mutableIntStateOf(1) }
    var similarCount by rememberSaveable { mutableIntStateOf(1) }
    var includeSimilar by rememberSaveable { mutableStateOf(false) }
    var isBrowseMode by rememberSaveable { mutableStateOf(false) }
    var isPanelCollapsed by rememberSaveable { mutableStateOf(false) }
    var queuedSelectors by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val currentIsBrowseMode by rememberUpdatedState(isBrowseMode)
    val currentSelectedSelector by rememberUpdatedState(selectedSelector)
    val currentQueuedSelectors by rememberUpdatedState(queuedSelectors)
    val currentIncludeSimilar by rememberUpdatedState(includeSimilar)

    fun escapeJsArg(value: String): String = WebViewRequestHelper.escapeJsStringLiteral(value)

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val proxyConfigErrorResId = remember(proxyConfig) {
        WebViewRequestHelper.getProxyRoutingErrorResId(proxyConfig)
    }
    var proxyRuntimeError by remember { mutableStateOf(false) }
    var mainFrameErrorCode by remember { mutableStateOf<Int?>(null) }
    var isLoading by remember { mutableStateOf(proxyConfigErrorResId == null) }
    var isPageCommitted by remember { mutableStateOf(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    val proxyOwner = remember { Any() }

    // Guarantee teardown and prevent Chromium renderer thread leaks when the picker closes
    DisposableEffect(Unit) {
        WebViewRequestHelper.setVisualPickerActive(true)
        onDispose {
            WebViewRequestHelper.setVisualPickerActive(false)
            webViewInstance?.let { wv ->
                try {
                    wv.stopLoading()
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                        try {
                            WebViewCompat.removeWebMessageListener(wv, PICKER_WEB_MESSAGE_LISTENER_NAME)
                        } catch (_: Exception) {}
                    }
                    wv.removeJavascriptInterface("AndroidInterface")
                    wv.removeAllViews()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                    wv.destroy()
                } catch (_: Exception) {}
            }
            webViewInstance = null
            if (proxyConfig.isActive) {
                WebViewRequestHelper.clearProxyOverride(appContext, proxyOwner)
            }
        }
    }

    val mobileUa = NetworkClient.MOBILE_USER_AGENT
    val desktopUa = NetworkClient.DESKTOP_USER_AGENT
    val bridgeSessionToken = remember { UUID.randomUUID().toString() }
    val supportsWebMessageListener = remember {
        WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)
    }
    val islandColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val dockSpringSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    var isDockedAtTop by rememberSaveable { mutableStateOf(false) }
    val dockProgress = remember { Animatable(if (isDockedAtTop) 1f else 0f) }
    var islandHeightPx by remember { mutableFloatStateOf(0f) }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp
    val statusTopPx = with(density) { statusTopPadding.toPx() }
    val navBottomPx = with(density) { navBottomPadding.toPx() }

    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
    }

    var backGestureProgress by remember { mutableFloatStateOf(0f) }
    val predictiveScale = 1f - (backGestureProgress * 0.08f)
    val predictiveCornerRadius = (backGestureProgress * 28).dp

    PredictiveBackHandler(enabled = true) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                backGestureProgress = backEvent.progress
            }
            onDismiss()
        } catch (_: CancellationException) {
        } finally {
            backGestureProgress = 0f
        }
    }

    val surfaceBgColor = MaterialTheme.colorScheme.background
    val curtainAlpha by animateFloatAsState(
        targetValue = if (isPageCommitted) 0f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "visualPickerWebViewCurtainAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = predictiveScale
                scaleY = predictiveScale
            }
            .clip(RoundedCornerShape(predictiveCornerRadius))
            .background(surfaceBgColor)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceBgColor)
        ) {
            if (proxyConfigErrorResId != null || proxyRuntimeError) {
                val errorResId = proxyConfigErrorResId ?: R.string.error_webview_proxy_unsupported
                val errorTopPadding = (maxHeight * 0.28f).coerceAtLeast(72.dp)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    IconButton(
                        onClick = onDismiss,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 16.dp)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    MutateEmptyStatePlaceholder(
                        icon = Icons.Outlined.ErrorOutline,
                        title = stringResource(R.string.request_error),
                        subtitle = stringResource(errorResId),
                        topPadding = errorTopPadding
                    )
                }
                return@BoxWithConstraints
            }

            val isCompactHeight = maxHeight < 500.dp
            val containerHeightPx = with(density) { maxHeight.toPx() }
            val bottomAnchorY = (containerHeightPx - navBottomPx - islandHeightPx).coerceAtLeast(statusTopPx)
            val travelDistancePx = (bottomAnchorY - statusTopPx).coerceAtLeast(1f)
            val currentTravelDistancePx by rememberUpdatedState(travelDistancePx)

            val reloadPage: () -> Unit = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                mainFrameErrorCode = null
                isLoading = true
                isPageCommitted = false
                selectedSelector = ""
                selectedPreviewText = ""
                matchCount = 1
                similarCount = 1
                includeSimilar = false
                val wv = webViewInstance
                if (wv != null) {
                    val currentUrl = wv.url
                    if (currentUrl.isNullOrBlank() || currentUrl == "about:blank" || currentUrl == targetUrl) {
                        val headersMap = WebViewRequestHelper.parseCustomHeaders(request.customHeaders)
                        if (headersMap.isNotEmpty()) {
                            wv.loadUrl(targetUrl, headersMap)
                        } else {
                            wv.loadUrl(targetUrl)
                        }
                    } else {
                        wv.reload()
                    }
                }
            }

            // 1. WebView cleared below the system status bar so clock/battery icons never collide with web headers
            AndroidView(
                factory = { ctx ->
                    WebView(createThemedWebViewContext(ctx, isDark)).apply {
                        webViewInstance = this
                        setBackgroundColor(if (isDark) 0xFF121316.toInt() else AndroidColor.WHITE)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.userAgentString = if (isDesktopMode) desktopUa else mobileUa
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, isDark)
                        }

                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)

                        val mainHandler = Handler(Looper.getMainLooper())
                        var activeMainOrigin = normalizeOriginString(targetUrl)
                        var activeBridgeScopeKey = resolveBridgeScopeKey(targetUrl)

                        fun attachOriginScopedBridge(wv: WebView, pageUrl: String?) {
                            if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                                val originRules = buildAllowedOriginRules(pageUrl)
                                if (originRules.isEmpty()) return
                                try {
                                    WebViewCompat.removeWebMessageListener(wv, PICKER_WEB_MESSAGE_LISTENER_NAME)
                                } catch (_: Exception) {}
                                WebViewCompat.addWebMessageListener(
                                    wv,
                                    PICKER_WEB_MESSAGE_LISTENER_NAME,
                                    originRules
                                ) { _, message, sourceOrigin, isMainFrame, _ ->
                                    if (!isMainFrame) return@addWebMessageListener
                                    val incomingOrigin = normalizeOriginString(sourceOrigin.toString())
                                    if (incomingOrigin == null || incomingOrigin != activeMainOrigin) {
                                        return@addWebMessageListener
                                    }
                                    val payload = message.data ?: return@addWebMessageListener
                                    try {
                                        val json = JSONObject(payload)
                                        if (json.optString("token") != bridgeSessionToken) {
                                            return@addWebMessageListener
                                        }
                                        val selector = json.optString("selector", "").take(2048)
                                        val text = json.optString("text", "").take(200)
                                        val count = json.optInt("matchCount", 1)
                                        val simCount = json.optInt("similarCount", count)
                                        mainHandler.post {
                                            selectedSelector = selector
                                            selectedPreviewText = text
                                            matchCount = count
                                            similarCount = simCount
                                        }
                                    } catch (_: Exception) {}
                                }
                            }
                        }

                        if (supportsWebMessageListener) {
                            attachOriginScopedBridge(this, targetUrl)
                        } else {
                            addJavascriptInterface(
                                SelectorJsBridge { selector, text, count, simCount ->
                                    selectedSelector = selector
                                    selectedPreviewText = text
                                    matchCount = count
                                    similarCount = simCount
                                },
                                "AndroidInterface"
                            )
                        }

                        var httpAuthAttempts = 0
                        var activeMainUrl: String? = targetUrl

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val scheme = request?.url?.scheme?.lowercase()
                                val blocked = scheme != "http" && scheme != "https"
                                if (!blocked && request.isForMainFrame) {
                                    activeMainUrl = request.url?.toString()
                                }
                                return blocked
                            }
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                if (url != null && url != "about:blank") {
                                    activeMainUrl = url
                                    mainFrameErrorCode = null
                                    httpAuthAttempts = 0
                                    isLoading = true
                                    val nextOrigin = normalizeOriginString(url)
                                    if (nextOrigin != null && nextOrigin != activeMainOrigin) {
                                        activeMainOrigin = nextOrigin
                                        val nextScopeKey = resolveBridgeScopeKey(url)
                                        if (view != null && nextScopeKey != null && nextScopeKey != activeBridgeScopeKey) {
                                            activeBridgeScopeKey = nextScopeKey
                                            attachOriginScopedBridge(view, url)
                                        }
                                    }
                                }
                            }

                            override fun onPageCommitVisible(view: WebView?, url: String?) {
                                super.onPageCommitVisible(view, url)
                                isPageCommitted = true
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    val errorCode = error?.errorCode ?: ERROR_UNKNOWN
                                    val description = error?.description?.toString().orEmpty()
                                    isLoading = false
                                    isPageCommitted = true
                                    if (errorCode != ERROR_UNKNOWN &&
                                        !description.contains("ERR_ABORTED", ignoreCase = true)
                                    ) {
                                        mainFrameErrorCode = errorCode
                                    }
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.cancel()
                                val failingUrl = error?.url?.trimEnd('/')
                                val mainUrl = (activeMainUrl ?: view?.url ?: targetUrl).trimEnd('/')
                                if (failingUrl.isNullOrEmpty() || failingUrl.equals(mainUrl, ignoreCase = true)) {
                                    isLoading = false
                                    isPageCommitted = true
                                    mainFrameErrorCode = ERROR_FAILED_SSL_HANDSHAKE
                                }
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?
                            ): Boolean {
                                isLoading = false
                                isPageCommitted = true
                                return true
                            }

                            override fun onReceivedHttpAuthRequest(
                                view: WebView?,
                                handler: HttpAuthHandler?,
                                host: String?,
                                realm: String?
                            ) {
                                if (proxyConfig.isActive &&
                                    proxyConfig.proxyType == 1 &&
                                    proxyConfig.hasCredentials &&
                                    host.equals(proxyConfig.proxyHost.trim(), ignoreCase = true) &&
                                    httpAuthAttempts < 1
                                ) {
                                    httpAuthAttempts++
                                    handler?.proceed(
                                        proxyConfig.proxyUsername.trim(),
                                        proxyConfig.proxyPassword.trim()
                                    )
                                } else {
                                    handler?.cancel()
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                isPageCommitted = true
                                CookieManager.getInstance().flush()

                                val initialBrowseFlag = if (currentIsBrowseMode) "true" else "false"
                                val initialSimilarFlag = if (currentIncludeSimilar) "true" else "false"
                                val hideQueuedFlag = if (hideQueuedOnAdd) "true" else "false"
                                val jsScript = """
                                    (function() {
                                        var bridgeToken = "${escapeJsArg(bridgeSessionToken)}";
                                        if (window.__mutateInitialized) {
                                            if (window.mutateSetBrowseMode) {
                                                window.mutateSetBrowseMode($initialBrowseFlag);
                                            }
                                            if (window.mutateSetMatchSimilar) {
                                                window.mutateSetMatchSimilar($initialSimilarFlag);
                                            }
                                            return;
                                        }
                                        window.__mutateInitialized = true;
                                        window.__mutateBrowseMode = $initialBrowseFlag;
                                        window.__mutateMatchSimilar = $initialSimilarFlag;

                                        window.__mutateHideQueued = $hideQueuedFlag;
                                        var dynamicClassRegex = /^(mutate-highlight|mutate-match-highlight|mutate-already-ignored|mutate-queued-hidden|mutate-already-tracked|mutate-queued-tracked|unroll|active|show|open|collapsed|in|fade|focus|hover|selected|expanded)$/i;

                                        function escapeCssIdent(ident) {
                                            if (window.CSS && typeof window.CSS.escape === 'function') {
                                                return window.CSS.escape(ident);
                                            }
                                            return ident.replace(/([^\w-])/g, function(ch) { return '\\' + ch; });
                                        }

                                        function getPatternCssSelector(el) {
                                            if (!(el instanceof Element)) return '';
                                            if (el.id) return '#' + escapeCssIdent(el.id);

                                            var tag = el.tagName.toLowerCase();
                                            var classes = el.className && typeof el.className === 'string' ?
                                                el.className.trim().split(/\s+/).filter(function(c) { return !dynamicClassRegex.test(c); }) : [];

                                            if (classes.length > 0) {
                                                var classSel = tag + '.' + classes.slice(0, 2).map(escapeCssIdent).join('.');
                                                try {
                                                    if (document.querySelectorAll(classSel).length === 1) {
                                                        return classSel;
                                                    }
                                                } catch(e) {}
                                            }

                                            var path = [];
                                            var curr = el;
                                            while (curr && curr.nodeType === Node.ELEMENT_NODE && curr.tagName.toLowerCase() !== 'body' && curr.tagName.toLowerCase() !== 'html') {
                                                if (curr.id) {
                                                    path.unshift('#' + escapeCssIdent(curr.id));
                                                    break;
                                                }
                                                var t = curr.tagName.toLowerCase();
                                                var cList = curr.className && typeof curr.className === 'string' ?
                                                    curr.className.trim().split(/\s+/).filter(function(c) { return !dynamicClassRegex.test(c); }) : [];
                                                var part = t + (cList.length > 0 ? '.' + escapeCssIdent(cList[0]) : '');
                                                path.unshift(part);
                                                curr = curr.parentElement;
                                            }
                                            return path.join(' ');
                                        }

                                        function getUniqueCssSelector(el) {
                                            if (!(el instanceof Element)) return '';
                                            if (el.id) return '#' + escapeCssIdent(el.id);

                                            var path = [];
                                            var curr = el;
                                            while (curr && curr.nodeType === Node.ELEMENT_NODE && curr.tagName.toLowerCase() !== 'body' && curr.tagName.toLowerCase() !== 'html') {
                                                if (curr.id) {
                                                    path.unshift('#' + escapeCssIdent(curr.id));
                                                    break;
                                                }
                                                var t = curr.tagName.toLowerCase();
                                                var cList = curr.className && typeof curr.className === 'string' ?
                                                    curr.className.trim().split(/\s+/).filter(function(c) { return !dynamicClassRegex.test(c); }) : [];
                                                var part = t + (cList.length > 0 ? '.' + escapeCssIdent(cList[0]) : '');

                                                var parent = curr.parentElement;
                                                if (parent) {
                                                    var sameTagSiblings = [];
                                                    for (var i = 0; i < parent.children.length; i++) {
                                                        if (parent.children[i].tagName === curr.tagName) {
                                                            sameTagSiblings.push(parent.children[i]);
                                                        }
                                                    }
                                                    if (sameTagSiblings.length > 1) {
                                                        var idx = sameTagSiblings.indexOf(curr) + 1;
                                                        part += ':nth-of-type(' + idx + ')';
                                                    }
                                                }
                                                path.unshift(part);
                                                var candidate = path.join(' > ');
                                                try {
                                                    if (document.querySelectorAll(candidate).length === 1) {
                                                        return candidate;
                                                    }
                                                } catch(e) {}
                                                curr = parent;
                                            }
                                            return path.join(' > ');
                                        }

                                        var style = document.createElement('style');
                                        style.innerHTML = '.mutate-highlight { box-shadow: inset 0 0 0 2px #0B57D0 !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(11, 87, 208, 0.18) !important; cursor: pointer !important; transition: all 0.15s ease !important; } .mutate-match-highlight { box-shadow: inset 0 0 0 1.5px rgba(11, 87, 208, 0.55) !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(11, 87, 208, 0.08) !important; } .mutate-already-ignored { box-shadow: inset 0 0 0 1.5px rgba(229, 57, 53, 0.65) !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; opacity: 0.48 !important; } .mutate-queued-hidden { display: none !important; } .mutate-already-tracked { box-shadow: inset 0 0 0 1.5px rgba(27, 107, 80, 0.65) !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(27, 107, 80, 0.09) !important; } .mutate-queued-tracked { box-shadow: inset 0 0 0 2px #1B6B50 !important; border-radius: 4px !important; -webkit-box-decoration-break: clone !important; box-decoration-break: clone !important; background-color: rgba(27, 107, 80, 0.16) !important; }';
                                        document.head.appendChild(style);

                                        var prevEl = null;
                                        var selectionHistory = [];

                                        function clearHighlights() {
                                            if (prevEl) prevEl.classList.remove('mutate-highlight');
                                            document.querySelectorAll('.mutate-match-highlight').forEach(function(el) {
                                                el.classList.remove('mutate-match-highlight');
                                            });
                                        }

                                        function emitSelection(selector, text, count, simCount) {
                                            if (window.mutateSelectorBridge) {
                                                window.mutateSelectorBridge.postMessage(JSON.stringify({
                                                    token: bridgeToken,
                                                    selector: selector,
                                                    text: text,
                                                    matchCount: count,
                                                    similarCount: simCount
                                                }));
                                            } else if (window.AndroidInterface) {
                                                window.AndroidInterface.onElementSelected(selector, text, count, simCount);
                                            }
                                        }

                                        function selectTarget(target, pushHistory) {
                                            if (!target || !(target instanceof Element) || target.tagName.toLowerCase() === 'body' || target.tagName.toLowerCase() === 'html') {
                                                return;
                                            }
                                            clearHighlights();
                                            target.classList.add('mutate-highlight');
                                            if (pushHistory) {
                                                selectionHistory.push(target);
                                            }
                                            prevEl = target;
                                            var uniqueSel = getUniqueCssSelector(target);
                                            var patternSel = getPatternCssSelector(target);
                                            var simCount = 1;
                                            try {
                                                simCount = document.querySelectorAll(patternSel).length || 1;
                                            } catch(e) {}
                                            var selector = window.__mutateMatchSimilar ? patternSel : uniqueSel;
                                            var count = 1;
                                            try {
                                                var matches = document.querySelectorAll(selector);
                                                count = matches.length;
                                                if (count > 1) {
                                                    matches.forEach(function(el) {
                                                        if (el !== target) el.classList.add('mutate-match-highlight');
                                                    });
                                                }
                                            } catch(e) {}
                                            var text = target.innerText ? target.innerText.trim().substring(0, 80) : '';
                                            emitSelection(selector, text, count, simCount);
                                        }

                                        window.mutateExpand = function() {
                                            if (prevEl && prevEl.parentElement && prevEl.parentElement.tagName.toLowerCase() !== 'body' && prevEl.parentElement.tagName.toLowerCase() !== 'html') {
                                                selectTarget(prevEl.parentElement, true);
                                            }
                                        };

                                        window.mutateNarrow = function() {
                                            if (selectionHistory.length > 1) {
                                                selectionHistory.pop();
                                                var previous = selectionHistory[selectionHistory.length - 1];
                                                selectTarget(previous, false);
                                            } else if (prevEl && prevEl.firstElementChild) {
                                                selectTarget(prevEl.firstElementChild, true);
                                            }
                                        };

                                        window.mutateReset = function() {
                                            clearHighlights();
                                            prevEl = null;
                                            selectionHistory = [];
                                        };

                                        window.mutateHideSelected = function() {
                                            if (prevEl && prevEl.tagName.toLowerCase() !== 'body' && prevEl.tagName.toLowerCase() !== 'html') {
                                                var toHide = prevEl;
                                                clearHighlights();
                                                prevEl = null;
                                                selectionHistory = [];
                                                toHide.style.setProperty('display', 'none', 'important');
                                                ensureBodyScrollable();
                                            }
                                        };

                                        function queryWithFallback(sel) {
                                            if (!sel) return [];
                                            try {
                                                var matches = document.querySelectorAll(sel);
                                                if (!matches || matches.length === 0) {
                                                    matches = document.querySelectorAll(sel.replace(/ > /g, ' '));
                                                }
                                                return matches || [];
                                            } catch(e) {
                                                return [];
                                            }
                                        }

                                        function ensureBodyScrollable() {
                                            try {
                                                if (getComputedStyle(document.body).overflow === 'hidden') {
                                                    document.body.style.overflow = 'auto';
                                                }
                                                if (getComputedStyle(document.documentElement).overflow === 'hidden') {
                                                    document.documentElement.style.overflow = 'auto';
                                                }
                                            } catch(e) {}
                                        }

                                        window.mutateMarkAlreadyIgnored = function(selectorsArr) {
                                            if (!Array.isArray(selectorsArr)) return;
                                            var cls = window.__mutateHideQueued ? 'mutate-already-ignored' : 'mutate-already-tracked';
                                            selectorsArr.forEach(function(sel) {
                                                queryWithFallback(sel).forEach(function(el) {
                                                    if (el.tagName.toLowerCase() !== 'body' && el.tagName.toLowerCase() !== 'html') {
                                                        el.classList.add(cls);
                                                    }
                                                });
                                            });
                                        };

                                        window.mutateMarkQueuedIgnored = function(sel) {
                                            clearHighlights();
                                            prevEl = null;
                                            selectionHistory = [];
                                            var cls = window.__mutateHideQueued ? 'mutate-queued-hidden' : 'mutate-queued-tracked';
                                            queryWithFallback(sel).forEach(function(el) {
                                                if (el.tagName.toLowerCase() !== 'body' && el.tagName.toLowerCase() !== 'html') {
                                                    el.classList.add(cls);
                                                }
                                            });
                                            if (window.__mutateHideQueued) {
                                                ensureBodyScrollable();
                                            }
                                        };

                                        window.mutateUnignoreSelector = function(sel) {
                                            queryWithFallback(sel).forEach(function(el) {
                                                el.classList.remove('mutate-queued-hidden');
                                                el.classList.remove('mutate-queued-tracked');
                                            });
                                        };

                                        window.mutateSetBrowseMode = function(enabled) {
                                            window.__mutateBrowseMode = !!enabled;
                                            if (enabled) {
                                                window.mutateReset();
                                            }
                                        };
                                        
                                        window.mutateSetMatchSimilar = function(enabled) {
                                            window.__mutateMatchSimilar = !!enabled;
                                            if (prevEl) {
                                                selectTarget(prevEl, false);
                                            }
                                        };

                                        window.mutateHighlightSelector = function(sel) {
                                            if (!sel || window.__mutateBrowseMode) return;
                                            try {
                                                var matches = document.querySelectorAll(sel);
                                                if (matches && matches.length > 0) {
                                                    clearHighlights();
                                                    prevEl = matches[0];
                                                    selectionHistory = [prevEl];
                                                    prevEl.classList.add('mutate-highlight');
                                                    if (matches.length > 1) {
                                                        matches.forEach(function(el, idx) {
                                                            if (idx > 0) el.classList.add('mutate-match-highlight');
                                                        });
                                                    }
                                                    var hText = prevEl.innerText ? prevEl.innerText.trim().substring(0, 80) : '';
                                                    emitSelection(sel, hText, matches.length, matches.length);
                                                    prevEl.scrollIntoView({ behavior: 'auto', block: 'center' });
                                                }
                                            } catch(e) {}
                                        };

                                        var touchStartX = 0;
                                        var touchStartY = 0;
                                        var touchMoved = false;
                                        var lastTouchSelectTime = 0;

                                        document.addEventListener('touchstart', function(e) {
                                            if (window.__mutateBrowseMode) return;
                                            if (e.touches && e.touches.length > 0) {
                                                touchStartX = e.touches[0].clientX;
                                                touchStartY = e.touches[0].clientY;
                                                touchMoved = false;
                                            }
                                        }, true);

                                        document.addEventListener('touchmove', function(e) {
                                            if (window.__mutateBrowseMode || touchMoved) return;
                                            if (e.touches && e.touches.length > 0) {
                                                var dx = Math.abs(e.touches[0].clientX - touchStartX);
                                                var dy = Math.abs(e.touches[0].clientY - touchStartY);
                                                if (dx > 10 || dy > 10) {
                                                    touchMoved = true;
                                                }
                                            }
                                        }, true);

                                        // Block SPA pointer/mouse handlers in Select mode while preserving native touch scrolling
                                        ['pointerdown', 'pointerup', 'mousedown', 'mouseup'].forEach(function(evtName) {
                                            document.addEventListener(evtName, function(e) {
                                                if (window.__mutateBrowseMode) return;
                                                e.stopImmediatePropagation();
                                            }, true);
                                        });

                                        document.addEventListener('touchend', function(e) {
                                            if (window.__mutateBrowseMode) return;
                                            if (!touchMoved) {
                                                e.preventDefault();
                                                e.stopImmediatePropagation();
                                                lastTouchSelectTime = Date.now();
                                                selectionHistory = [];
                                                selectTarget(e.target, true);
                                            }
                                        }, true);

                                        document.addEventListener('click', function(e) {
                                            if (window.__mutateBrowseMode) return;
                                            e.preventDefault();
                                            e.stopImmediatePropagation();
                                            if (Date.now() - lastTouchSelectTime < 400) return;
                                            selectionHistory = [];
                                            selectTarget(e.target, true);
                                        }, true);
                                    })();
                                """.trimIndent()
                                view?.evaluateJavascript(jsScript, null)
                                if (allowMultiSelect) {
                                    if (initialSelectedSelectors.isNotEmpty()) {
                                        val initialJson = JSONArray(initialSelectedSelectors).toString()
                                        view?.evaluateJavascript(
                                            "window.mutateMarkAlreadyIgnored && window.mutateMarkAlreadyIgnored($initialJson);",
                                            null
                                        )
                                    }
                                    val activeQueued = currentQueuedSelectors
                                    if (activeQueued.isNotEmpty()) {
                                        activeQueued.forEach { qSel ->
                                            val esc = escapeJsArg(qSel)
                                            view?.evaluateJavascript(
                                                "window.mutateMarkQueuedIgnored && window.mutateMarkQueuedIgnored(\"$esc\");",
                                                null
                                            )
                                        }
                                    }
                                }
                                val savedSelector = currentSelectedSelector
                                if (!currentIsBrowseMode && savedSelector.isNotBlank()) {
                                    val escapedSelector = escapeJsArg(savedSelector)
                                    view?.evaluateJavascript(
                                        "window.mutateHighlightSelector && window.mutateHighlightSelector(\"$escapedSelector\");",
                                        null
                                    )
                                }
                            }
                        }

                        val headersMap = WebViewRequestHelper.parseCustomHeaders(request.customHeaders)
                        val startLoad = {
                            if (webViewInstance === this) {
                                try {
                                    if (headersMap.isNotEmpty()) {
                                        loadUrl(targetUrl, headersMap)
                                    } else {
                                        loadUrl(targetUrl)
                                    }
                                } catch (_: Exception) {}
                            }
                        }
                        if (proxyConfig.isActive) {
                            val applied = WebViewRequestHelper.applyProxyOverride(appContext, proxyConfig, proxyOwner) {
                                startLoad()
                            }
                            if (!applied) {
                                isLoading = false
                                proxyRuntimeError = true
                            }
                        } else {
                            WebViewRequestHelper.clearProxyOverride(appContext)
                            startLoad()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            )

            // Hide Chromium's initial uninitialized GPU surface until the first web frame commits
            if (curtainAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .graphicsLayer { alpha = curtainAlpha }
                        .background(surfaceBgColor)
                )
            }

            val activeErrorCode = mainFrameErrorCode
            if (activeErrorCode != null) {
                val errorSubtitle = when (activeErrorCode) {
                    WebViewClient.ERROR_HOST_LOOKUP -> stringResource(R.string.error_dns, targetUrl)
                    WebViewClient.ERROR_TIMEOUT -> stringResource(R.string.error_timeout)
                    WebViewClient.ERROR_FAILED_SSL_HANDSHAKE -> stringResource(R.string.error_ssl)
                    WebViewClient.ERROR_CONNECT -> stringResource(R.string.error_network_io)
                    else -> stringResource(R.string.error_failed_to_load)
                }
                val errorTopPadding = (maxHeight * 0.28f).coerceAtLeast(72.dp)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(surfaceBgColor)
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    IconButton(
                        onClick = onDismiss,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 16.dp)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    MutateEmptyStatePlaceholder(
                        icon = Icons.Outlined.ErrorOutline,
                        title = stringResource(R.string.request_error),
                        subtitle = errorSubtitle,
                        topPadding = errorTopPadding,
                        actionContent = {
                            Button(
                                onClick = reloadPage,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                contentPadding = PaddingValues(horizontal = 22.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_refresh),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                }
            }

            if (activeErrorCode == null && isLoading) {
                LinearWavyProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .align(Alignment.TopCenter)
                )

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ContainedLoadingIndicator(
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            if (activeErrorCode == null) {
                // Soft edge scrims that follow the docked position without blocking WebView touches
                val topScrimAlpha = dockProgress.value.coerceIn(0f, 1f)
                if (topScrimAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 80.dp else 140.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.42f * topScrimAlpha),
                                    0.6f to Color.Black.copy(alpha = 0.20f * topScrimAlpha),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                }

                val bottomScrimAlpha = (1f - dockProgress.value).coerceIn(0f, 1f)
                if (bottomScrimAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 80.dp else 140.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.4f to Color.Black.copy(alpha = 0.22f * bottomScrimAlpha),
                                    1.0f to Color.Black.copy(alpha = 0.46f * bottomScrimAlpha)
                                )
                            )
                    )
                }
            }

            val maxIslandHeight = (maxHeight - statusTopPadding - navBottomPadding).coerceAtLeast(120.dp)
            val latestBottomAnchorY by rememberUpdatedState(bottomAnchorY)
            val latestStatusTopPx by rememberUpdatedState(statusTopPx)
            val bodyScrollState = rememberScrollState()
            val collapseChevronRotation by animateFloatAsState(
                targetValue = if (isPanelCollapsed) 180f else 0f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "selectorIslandCollapseChevron"
            )

            if (activeErrorCode == null) {
                // 2. Draggable floating control island snapping smoothly between Bottom and Top
                Surface(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp)
                    .widthIn(max = if (isCompactHeight) 460.dp else 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxIslandHeight)
                    .align(Alignment.TopCenter)
                    .onSizeChanged { size ->
                        islandHeightPx = size.height.toFloat()
                    }
                    .offset {
                        val y = bottomAnchorY + (statusTopPx - bottomAnchorY) * dockProgress.value
                        IntOffset(x = 0, y = y.roundToInt())
                    }
                    .graphicsLayer {
                        alpha = if (islandHeightPx > 0f) 1f else 0f
                    }
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        fun currentIslandY(): Float =
                            latestBottomAnchorY + (latestStatusTopPx - latestBottomAnchorY) * dockProgress.value

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            velocityTracker.resetTracking()
                            val startRootY = down.position.y + currentIslandY()
                            velocityTracker.addPosition(down.uptimeMillis, Offset(down.position.x, startRootY))

                            var lastRootY = startRootY
                            val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ ->
                                val currentRootY = change.position.y + currentIslandY()
                                val delta = currentRootY - lastRootY
                                lastRootY = currentRootY
                                velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, currentRootY))
                                change.consume()
                                coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    val next = (dockProgress.value - delta / currentTravelDistancePx).coerceIn(0f, 1f)
                                    dockProgress.snapTo(next)
                                }
                            }

                            if (dragStart != null) {
                                verticalDrag(dragStart.id) { change ->
                                    val currentRootY = change.position.y + currentIslandY()
                                    val delta = currentRootY - lastRootY
                                    lastRootY = currentRootY
                                    velocityTracker.addPosition(change.uptimeMillis, Offset(change.position.x, currentRootY))
                                    change.consume()
                                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        val next = (dockProgress.value - delta / currentTravelDistancePx).coerceIn(0f, 1f)
                                        dockProgress.snapTo(next)
                                    }
                                }

                                val velocityY = velocityTracker.calculateVelocity().y
                                val targetTop = when {
                                    velocityY < -450f -> true
                                    velocityY > 450f -> false
                                    else -> dockProgress.value >= 0.5f
                                }
                                if (targetTop != isDockedAtTop) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                isDockedAtTop = targetTop
                                coroutineScope.launch {
                                    dockProgress.animateTo(
                                        targetValue = if (targetTop) 1f else 0f,
                                        animationSpec = dockSpringSpec
                                    )
                                }
                            }
                        }
                    },
                shape = MutateShapes.large,
                color = islandColor,
                tonalElevation = 0.dp,
                shadowElevation = 16.dp,
                border = BorderStroke(
                    1.5.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.40f else 0.30f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = if (isCompactHeight) 14.dp else 18.dp,
                        end = if (isCompactHeight) 14.dp else 18.dp,
                        top = if (isCompactHeight) 6.dp else 8.dp,
                        bottom = if (isPanelCollapsed) 8.dp else if (isCompactHeight) 10.dp else 14.dp
                    )
                ) {
                    // Drag handle pill indicating the island can be swiped to Top / Bottom
                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = if (isCompactHeight) 4.dp else 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        shape = CircleShape
                    ) {
                        Box(modifier = Modifier.size(width = 36.dp, height = 4.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        ) {
                            MutateSelectorBrandMark(modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = if (isCompactHeight) 15.sp else 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            MutateDotSeparator()
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = if (isCompactHeight) 15.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val hasPendingCurrent = !isBrowseMode && selectedSelector.isNotBlank()
                        val totalSaveCount = queuedSelectors.size +
                                if (hasPendingCurrent && selectedSelector !in queuedSelectors) 1 else 0
                        val canSaveNow = hasPendingCurrent || (allowMultiSelect && queuedSelectors.isNotEmpty())
                        val collapsedSaveLabel = if (allowMultiSelect && totalSaveCount > 0) {
                            stringResource(R.string.visual_selector_save_count, totalSaveCount)
                        } else {
                            stringResource(R.string.action_save)
                        }
                        val completeSelection: () -> Unit = {
                            CookieManager.getInstance().flush()
                            val result = if (allowMultiSelect) {
                                buildList {
                                    addAll(queuedSelectors)
                                    if (hasPendingCurrent && selectedSelector !in queuedSelectors) {
                                        add(selectedSelector)
                                    }
                                }.joinToString("\n")
                            } else {
                                selectedSelector
                            }
                            onSelectorSelected(result)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (isPanelCollapsed && canSaveNow) {
                                Button(
                                    onClick = completeSelection,
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                        .height(28.dp)
                                ) {
                                    Text(
                                        text = collapsedSaveLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }

                            val islandTooltipPlacement = if (isDockedAtTop) {
                                MutateTooltipPlacement.BELOW
                            } else {
                                MutateTooltipPlacement.ABOVE
                            }
                            val refreshLabel = stringResource(R.string.action_refresh)
                            val closeLabel = stringResource(R.string.action_cancel)

                            MutateTooltipWrapper(
                                tooltipText = refreshLabel,
                                placement = islandTooltipPlacement
                            ) {
                                IconButton(
                                    onClick = reloadPage,
                                    enabled = !isLoading,
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = refreshLabel,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isPanelCollapsed = !isPanelCollapsed
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer { rotationZ = collapseChevronRotation }
                                )
                            }

                            MutateTooltipWrapper(
                                tooltipText = closeLabel,
                                placement = islandTooltipPlacement
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = closeLabel,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isPanelCollapsed,
                        enter = expandVertically(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            expandFrom = Alignment.Top
                        ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                        exit = shrinkVertically(
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                    ) {
                        val hasPendingCurrent = !isBrowseMode && selectedSelector.isNotBlank()
                        val totalSaveCount = queuedSelectors.size +
                                if (hasPendingCurrent && selectedSelector !in queuedSelectors) 1 else 0
                        val saveLabel = if (allowMultiSelect && totalSaveCount > 0) {
                            stringResource(R.string.visual_selector_save_count, totalSaveCount)
                        } else {
                            stringResource(R.string.action_save)
                        }
                        val onSaveClick: () -> Unit = {
                            CookieManager.getInstance().flush()
                            val result = if (allowMultiSelect) {
                                buildList {
                                    addAll(queuedSelectors)
                                    if (hasPendingCurrent && selectedSelector !in queuedSelectors) {
                                        add(selectedSelector)
                                    }
                                }.joinToString("\n")
                            } else {
                                selectedSelector
                            }
                            onSelectorSelected(result)
                        }
                        val onQueueCurrentClick: () -> Unit = {
                            val currentSel = selectedSelector.trim()
                            if (currentSel.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (currentSel !in queuedSelectors) {
                                    queuedSelectors = queuedSelectors + currentSel
                                }
                                selectedSelector = ""
                                selectedPreviewText = ""
                                matchCount = 1
                                similarCount = 1
                                includeSimilar = false
                                val escaped = escapeJsArg(currentSel)
                                webViewInstance?.evaluateJavascript(
                                    "window.mutateMarkQueuedIgnored && window.mutateMarkQueuedIgnored(\"$escaped\");",
                                    null
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .padding(top = if (isCompactHeight) 6.dp else 10.dp)
                                .verticalScroll(
                                    state = bodyScrollState,
                                    enabled = bodyScrollState.maxValue > 0
                                )
                        ) {
                            MutateSegmentedControl(
                                items = listOf(
                                    false to stringResource(R.string.visual_selector_mode_select),
                                    true to stringResource(R.string.visual_selector_mode_browse)
                                ),
                                selectedItem = isBrowseMode,
                                onItemSelected = { browse ->
                                    isBrowseMode = browse
                                    if (browse) {
                                        selectedSelector = ""
                                        selectedPreviewText = ""
                                        matchCount = 1
                                        similarCount = 1
                                        includeSimilar = false
                                    }
                                    webViewInstance?.evaluateJavascript(
                                        "window.mutateSetBrowseMode && window.mutateSetBrowseMode(${if (browse) "true" else "false"});",
                                        null
                                    )
                                },
                                height = if (isCompactHeight) 30.dp else 34.dp
                            )

                            AnimatedVisibility(
                                visible = allowMultiSelect && queuedSelectors.isNotEmpty(),
                                enter = expandVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                                exit = shrinkVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = if (isCompactHeight) 6.dp else 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.visual_selector_queued_count, queuedSelectors.size),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        queuedSelectors.forEach { qSel ->
                                            Surface(
                                                shape = MutateShapes.pill,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier
                                                    .clip(MutateShapes.pill)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = ripple(color = MaterialTheme.colorScheme.primary)
                                                    ) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        queuedSelectors = queuedSelectors - qSel
                                                        val escaped = escapeJsArg(qSel)
                                                        webViewInstance?.evaluateJavascript(
                                                            "window.mutateUnignoreSelector && window.mutateUnignoreSelector(\"$escaped\");",
                                                            null
                                                        )
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = qSel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.widthIn(max = 170.dp)
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = stringResource(R.string.action_delete),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isBrowseMode || (selectedSelector.isBlank() && (!allowMultiSelect || queuedSelectors.isEmpty())),
                                enter = expandVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                                exit = shrinkVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                            ) {
                                Text(
                                    text = stringResource(
                                        when {
                                            isBrowseMode -> R.string.visual_selector_browse_hint
                                            allowMultiSelect -> R.string.visual_selector_multi_hint
                                            else -> R.string.visual_selector_hint
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = if (isCompactHeight) 12.5.sp else 13.5.sp,
                                    lineHeight = if (isCompactHeight) 16.sp else 18.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = if (isCompactHeight) 6.dp else 10.dp, bottom = 2.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = !isBrowseMode && selectedSelector.isNotBlank(),
                                enter = expandVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                                exit = shrinkVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = if (isCompactHeight) 6.dp else 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.visual_selector_selected_count, matchCount),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontSize = if (isCompactHeight) 12.5.sp else 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        val hideLabel = stringResource(R.string.visual_selector_hide)
                                        val resetLabel = stringResource(R.string.visual_selector_reset)
                                        val hideInteraction = remember { MutableInteractionSource() }
                                        val resetInteraction = remember { MutableInteractionSource() }
                                        val miniBtnHeight = if (isCompactHeight) 28.dp else 32.dp

                                        val onHideClick: () -> Unit = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedSelector = ""
                                            selectedPreviewText = ""
                                            matchCount = 1
                                            similarCount = 1
                                            includeSimilar = false
                                            webViewInstance?.evaluateJavascript("window.mutateHideSelected && window.mutateHideSelected();", null)
                                        }
                                        val onResetClick: () -> Unit = {
                                            selectedSelector = ""
                                            selectedPreviewText = ""
                                            matchCount = 1
                                            similarCount = 1
                                            includeSimilar = false
                                            webViewInstance?.evaluateJavascript("window.mutateReset && window.mutateReset();", null)
                                        }

                                        ButtonGroup(
                                            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!allowMultiSelect || !hideQueuedOnAdd) {
                                                customItem(
                                                    buttonGroupContent = {
                                                        FilledTonalButton(
                                                            onClick = onHideClick,
                                                            shapes = ButtonDefaults.shapes(),
                                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                            ),
                                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                            interactionSource = hideInteraction,
                                                            modifier = Modifier
                                                                .animateWidth(hideInteraction)
                                                                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                                                .height(miniBtnHeight)
                                                        ) {
                                                            Text(
                                                                text = hideLabel,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                softWrap = false,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    },
                                                    menuContent = { menuState ->
                                                        DropdownMenuItem(
                                                            text = { Text(hideLabel) },
                                                            onClick = {
                                                                onHideClick()
                                                                menuState.dismiss()
                                                            }
                                                        )
                                                    }
                                                )
                                            }

                                            customItem(
                                                buttonGroupContent = {
                                                    FilledTonalButton(
                                                        onClick = onResetClick,
                                                        shapes = ButtonDefaults.shapes(),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                        interactionSource = resetInteraction,
                                                        modifier = Modifier
                                                            .animateWidth(resetInteraction)
                                                            .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                                            .height(miniBtnHeight)
                                                    ) {
                                                        Text(
                                                            text = resetLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            softWrap = false,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                                menuContent = { menuState ->
                                                    DropdownMenuItem(
                                                        text = { Text(resetLabel) },
                                                        onClick = {
                                                            onResetClick()
                                                            menuState.dismiss()
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = selectedSelector,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = if (isCompactHeight) 13.sp else 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (!isCompactHeight && selectedPreviewText.isNotBlank()) {
                                        Text(
                                            text = selectedPreviewText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = similarCount > 1,
                                        enter = expandVertically(
                                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                            expandFrom = Alignment.Top
                                        ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                                        exit = shrinkVertically(
                                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                            shrinkTowards = Alignment.Top
                                        ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                                    ) {
                                        MutateSegmentedControl(
                                            items = listOf(
                                                false to stringResource(R.string.visual_selector_only_this),
                                                true to stringResource(R.string.visual_selector_similar_count, similarCount)
                                            ),
                                            selectedItem = includeSimilar,
                                            onItemSelected = { similar ->
                                                includeSimilar = similar
                                                webViewInstance?.evaluateJavascript(
                                                    "window.mutateSetMatchSimilar && window.mutateSetMatchSimilar(${if (similar) "true" else "false"});",
                                                    null
                                                )
                                            },
                                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            height = if (isCompactHeight) 28.dp else 32.dp
                                        )
                                    }

                                    val expandLabel = stringResource(R.string.visual_selector_expand_parent)
                                    val narrowLabel = stringResource(R.string.visual_selector_narrow_child)
                                    val addLabel = stringResource(R.string.action_add)
                                    val expandInteraction = remember { MutableInteractionSource() }
                                    val narrowInteraction = remember { MutableInteractionSource() }
                                    val addInteraction = remember { MutableInteractionSource() }
                                    val saveInteraction = remember { MutableInteractionSource() }

                                    val onExpandClick: () -> Unit = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        webViewInstance?.evaluateJavascript("window.mutateExpand && window.mutateExpand();", null)
                                    }
                                    val onNarrowClick: () -> Unit = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        webViewInstance?.evaluateJavascript("window.mutateNarrow && window.mutateNarrow();", null)
                                    }

                                    if (isCompactHeight) {
                                        ButtonGroup(
                                            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            customItem(
                                                buttonGroupContent = {
                                                    FilledTonalButton(
                                                        onClick = onExpandClick,
                                                        shapes = ButtonDefaults.shapes(),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                        interactionSource = expandInteraction,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .animateWidth(expandInteraction)
                                                            .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                                            .height(36.dp)
                                                    ) {
                                                        Text(
                                                            text = expandLabel,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            softWrap = false,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                                menuContent = { menuState ->
                                                    DropdownMenuItem(
                                                        text = { Text(expandLabel) },
                                                        onClick = {
                                                            onExpandClick()
                                                            menuState.dismiss()
                                                        }
                                                    )
                                                }
                                            )

                                            customItem(
                                                buttonGroupContent = {
                                                    FilledTonalButton(
                                                        onClick = onNarrowClick,
                                                        shapes = ButtonDefaults.shapes(),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                        interactionSource = narrowInteraction,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .animateWidth(narrowInteraction)
                                                            .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                                            .height(36.dp)
                                                    ) {
                                                        Text(
                                                            text = narrowLabel,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            softWrap = false,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                                menuContent = { menuState ->
                                                    DropdownMenuItem(
                                                        text = { Text(narrowLabel) },
                                                        onClick = {
                                                            onNarrowClick()
                                                            menuState.dismiss()
                                                        }
                                                    )
                                                }
                                            )

                                            if (allowMultiSelect) {
                                                customItem(
                                                    buttonGroupContent = {
                                                        FilledTonalButton(
                                                            onClick = onQueueCurrentClick,
                                                            shapes = ButtonDefaults.shapes(),
                                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                            ),
                                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                            interactionSource = addInteraction,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .animateWidth(addInteraction)
                                                                .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                                                .height(36.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Add,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = addLabel,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                softWrap = false,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    },
                                                    menuContent = { menuState ->
                                                        DropdownMenuItem(
                                                            text = { Text(addLabel) },
                                                            onClick = {
                                                                onQueueCurrentClick()
                                                                menuState.dismiss()
                                                            }
                                                        )
                                                    }
                                                )
                                            }

                                            customItem(
                                                buttonGroupContent = {
                                                    Button(
                                                        onClick = onSaveClick,
                                                        shapes = ButtonDefaults.shapes(),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = MaterialTheme.colorScheme.primary,
                                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                        interactionSource = saveInteraction,
                                                        modifier = Modifier
                                                            .weight(1.1f)
                                                            .animateWidth(saveInteraction)
                                                            .defaultMinSize(minWidth = 1.dp, minHeight = 1.dp)
                                                            .height(36.dp)
                                                    ) {
                                                        Text(
                                                            text = saveLabel,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            softWrap = false,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                                menuContent = { menuState ->
                                                    DropdownMenuItem(
                                                        text = { Text(saveLabel) },
                                                        onClick = {
                                                            onSaveClick()
                                                            menuState.dismiss()
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    } else {
                                        ButtonGroup(
                                            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            customItem(
                                                buttonGroupContent = {
                                                    FilledTonalButton(
                                                        onClick = onExpandClick,
                                                        shapes = ButtonDefaults.shapes(),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                                        interactionSource = expandInteraction,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .animateWidth(expandInteraction)
                                                            .height(44.dp)
                                                    ) {
                                                        Text(
                                                            text = expandLabel,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            softWrap = false,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                                menuContent = { menuState ->
                                                    DropdownMenuItem(
                                                        text = { Text(expandLabel) },
                                                        onClick = {
                                                            onExpandClick()
                                                            menuState.dismiss()
                                                        }
                                                    )
                                                }
                                            )

                                            customItem(
                                                buttonGroupContent = {
                                                    FilledTonalButton(
                                                        onClick = onNarrowClick,
                                                        shapes = ButtonDefaults.shapes(),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                                        interactionSource = narrowInteraction,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .animateWidth(narrowInteraction)
                                                            .height(44.dp)
                                                    ) {
                                                        Text(
                                                            text = narrowLabel,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            softWrap = false,
                                                            maxLines = 1
                                                        )
                                                    }
                                                },
                                                menuContent = { menuState ->
                                                    DropdownMenuItem(
                                                        text = { Text(narrowLabel) },
                                                        onClick = {
                                                            onNarrowClick()
                                                            menuState.dismiss()
                                                        }
                                                    )
                                                }
                                            )
                                        }

                                        if (allowMultiSelect) {
                                            ButtonGroup(
                                                overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                customItem(
                                                    buttonGroupContent = {
                                                        FilledTonalButton(
                                                            onClick = onQueueCurrentClick,
                                                            shapes = ButtonDefaults.shapes(),
                                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                            ),
                                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                            interactionSource = addInteraction,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .animateWidth(addInteraction)
                                                                .height(48.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Add,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = addLabel,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontSize = 15.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                softWrap = false,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    },
                                                    menuContent = { menuState ->
                                                        DropdownMenuItem(
                                                            text = { Text(addLabel) },
                                                            onClick = {
                                                                onQueueCurrentClick()
                                                                menuState.dismiss()
                                                            }
                                                        )
                                                    }
                                                )

                                                customItem(
                                                    buttonGroupContent = {
                                                        Button(
                                                            onClick = onSaveClick,
                                                            shapes = ButtonDefaults.shapes(),
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = MaterialTheme.colorScheme.primary,
                                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                                            ),
                                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                                            interactionSource = saveInteraction,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .animateWidth(saveInteraction)
                                                                .height(48.dp)
                                                        ) {
                                                            Text(
                                                                text = saveLabel,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontSize = 15.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                softWrap = false,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    },
                                                    menuContent = { menuState ->
                                                        DropdownMenuItem(
                                                            text = { Text(saveLabel) },
                                                            onClick = {
                                                                onSaveClick()
                                                                menuState.dismiss()
                                                            }
                                                        )
                                                    }
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = onSaveClick,
                                                shapes = ButtonDefaults.shapes(),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                            ) {
                                                Text(
                                                    text = saveLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = allowMultiSelect && queuedSelectors.isNotEmpty() && (isBrowseMode || selectedSelector.isBlank()),
                                enter = expandVertically(
                                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                                exit = shrinkVertically(
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec())
                            ) {
                                Button(
                                    onClick = onSaveClick,
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (isCompactHeight) 8.dp else 10.dp)
                                        .height(if (isCompactHeight) 40.dp else 48.dp)
                                ) {
                                    Text(
                                        text = saveLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = if (isCompactHeight) 14.sp else 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MutateSelectorBrandMark(modifier: Modifier = Modifier) {
    val blue = Color(0xFF1A73E8)
    val red = Color(0xFFE53935)
    val yellow = Color(0xFFFBC02D)

    Canvas(modifier = modifier) {
        val strokeWidth = size.width * 0.22f
        val spacing = size.width * 0.34f
        val cx = size.width / 2f
        val topY = strokeWidth / 2f + size.height * 0.08f
        val bottomY = size.height - strokeWidth / 2f - size.height * 0.08f

        val colors = listOf(blue, red, yellow)
        val xPositions = listOf(cx - spacing, cx, cx + spacing)

        for (i in 0..2) {
            drawLine(
                color = colors[i],
                start = Offset(xPositions[i], topY),
                end = Offset(xPositions[i], bottomY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}