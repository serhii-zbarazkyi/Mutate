package com.serhiizbarazkyi.mutate

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.serhiizbarazkyi.mutate.data.NetworkClient
import com.serhiizbarazkyi.mutate.util.WebViewProxyConfig
import com.serhiizbarazkyi.mutate.util.WebViewRequestHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.json.JSONTokener
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

data class WebViewFetchResult(
    val content: String,
    val pageTitle: String? = null,
    val faviconUrl: String? = null
)

object WebViewContentFetcher {

    private const val TAG = "WebViewFetcher"
    const val DEFAULT_TIMEOUT_MS = 10_000L

    private val webViewMutex = Mutex()

    private data class RawWebViewPayload(
        val text: String,
        val html: String?,
        val pageTitle: String?
    )

    suspend fun fetchRawHtml(
        context: Context,
        page: WebPage,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): String? = fetchRawPayload(
        context = context,
        page = page,
        timeoutMs = timeoutMs
    )?.html

    suspend fun fetchPageContent(
        context: Context,
        page: WebPage,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): WebViewFetchResult? {
        val rawPayload = fetchRawPayload(
            context = context,
            page = page,
            timeoutMs = timeoutMs
        ) ?: return null

        val html = rawPayload.html
        val extracted = if (!html.isNullOrBlank()) {
            withContext(Dispatchers.Default) {
                WebPageContentFetcher.extractContentFromHtml(html, page.url, page)
            }
        } else {
            null
        }
        if (extracted != null && extracted.selectorMatched && extracted.content.isNotBlank()) {
            return WebViewFetchResult(
                content = extracted.content,
                pageTitle = extracted.pageTitle ?: rawPayload.pageTitle,
                faviconUrl = extracted.faviconUrl
            )
        }
        val canUseLiveTextFallback = page.cssSelector.isBlank() &&
                page.getActiveTriggerTypes().none {
                    it == TriggerType.NEW_FILE || it == TriggerType.ITEM_COUNT
                } &&
                rawPayload.text.isNotBlank()
        if (canUseLiveTextFallback) {
            return WebViewFetchResult(
                content = rawPayload.text,
                pageTitle = extracted?.pageTitle ?: rawPayload.pageTitle,
                faviconUrl = extracted?.faviconUrl
            )
        }
        return null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun fetchRawPayload(
        context: Context,
        page: WebPage,
        timeoutMs: Long = DEFAULT_TIMEOUT_MS
    ): RawWebViewPayload? {
        if (WebViewRequestHelper.isVisualPickerActive) {
            android.util.Log.i(TAG, "Skipping WebView fallback: visual selector picker is active")
            return null
        }

        val currentJob = currentCoroutineContext()[Job]
        WebViewRequestHelper.registerBackgroundFetchJob(currentJob)
        try {
            return webViewMutex.withLock {
                if (WebViewRequestHelper.isVisualPickerActive) {
                    android.util.Log.i(TAG, "Skipping WebView fallback: visual selector picker is active")
                    return@withLock null
                }

                val proxyConfig = WebViewProxyConfig(
                    proxyType = page.proxyType,
                    proxyHost = page.proxyHost,
                    proxyPort = page.proxyPort,
                    proxyUsername = page.proxyUsername,
                    proxyPassword = page.proxyPassword
                )
                if (!WebViewRequestHelper.canRouteSafely(proxyConfig)) {
                    android.util.Log.w(TAG, "Skipping WebView fallback: proxy configuration cannot be enforced safely")
                    return@withLock null
                }

                val rawJsonPayload = withContext(Dispatchers.Main) {
                    if (WebViewRequestHelper.isVisualPickerActive) {
                        return@withContext null
                    }

                    val delaySec = if (page.jsRenderDelaySeconds > 0) page.jsRenderDelaySeconds else 1
                    val waitDelayMs = delaySec * 1000L
                    val effectiveTimeoutMs = maxOf(timeoutMs, (delaySec * 1000L) + 12_000L)

                    withTimeoutOrNull(effectiveTimeoutMs.milliseconds) {
                        suspendCancellableCoroutine<String?> { cont ->
                            val appContext = context.applicationContext
                            val mainHandler = Handler(Looper.getMainLooper())
                            val finished = AtomicBoolean(false)
                            var proxyOverrideRequested = false
                            val proxyOwner = Any()

                            val webView = try {
                                WebView(appContext)
                            } catch (t: Throwable) {
                                android.util.Log.e(TAG, "Cannot initialize WebView: ${t.message}")
                                if (cont.isActive) cont.resume(null)
                                return@suspendCancellableCoroutine
                            }

                            fun safeCleanUp(wv: WebView) {
                                try {
                                    wv.stopLoading()
                                    wv.webChromeClient = null
                                    wv.webViewClient = object : WebViewClient() {
                                        override fun onRenderProcessGone(
                                            view: WebView?,
                                            detail: RenderProcessGoneDetail?
                                        ): Boolean {
                                            return true
                                        }
                                    }
                                    (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                                    wv.removeAllViews()
                                    wv.destroy()
                                } catch (_: Exception) {}
                                if (proxyOverrideRequested) {
                                    WebViewRequestHelper.clearProxyOverride(appContext, proxyOwner)
                                    proxyOverrideRequested = false
                                }
                            }

                            val hasExplicitCookie = WebViewRequestHelper.hasExplicitCookieHeader(page.customHeaders)
                            val skipCookieFlush = hasExplicitCookie || proxyConfig.isActive

                            fun complete(rawValue: String?) {
                                if (!finished.compareAndSet(false, true)) return
                                mainHandler.removeCallbacksAndMessages(null)
                                if (!skipCookieFlush) {
                                    try {
                                        CookieManager.getInstance().flush()
                                    } catch (_: Exception) {}
                                }

                                safeCleanUp(webView)

                                if (cont.isActive) {
                                    cont.resume(rawValue)
                                }
                            }

                            cont.invokeOnCancellation {
                                if (finished.compareAndSet(false, true)) {
                                    mainHandler.removeCallbacksAndMessages(null)
                                    mainHandler.post {
                                        safeCleanUp(webView)
                                    }
                                }
                            }

                            webView.settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                loadsImagesAutomatically = false
                                blockNetworkImage = true
                                mediaPlaybackRequiresUserGesture = true

                                if (page.isDesktopMode) {
                                    userAgentString = NetworkClient.DESKTOP_USER_AGENT
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                }

                                allowFileAccess = false
                                allowContentAccess = false
                            }

                            try {
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
                            } catch (_: Exception) {}

                            var extractRunnable: Runnable? = null
                            var mainFrameChallengeStatus: Int? = null
                            var httpAuthAttempts = 0

                            fun captureFullPayload() {
                                if (finished.get()) return
                                webView.evaluateJavascript(buildExtractJs()) { raw ->
                                    if (finished.get()) return@evaluateJavascript
                                    if (raw.isNullOrBlank() || raw == "null") {
                                        complete(null)
                                    } else {
                                        complete(raw)
                                    }
                                }
                            }

                            fun parseProbeText(raw: String?): String? = unescapeJsString(raw)

                            fun extractContent() {
                                if (finished.get()) return
                                val probeJs = buildProbeJs()
                                webView.evaluateJavascript(probeJs) { probeRaw ->
                                    if (finished.get()) return@evaluateJavascript
                                    val probeText = parseProbeText(probeRaw)
                                    if (probeText == null) {
                                        complete(null)
                                        return@evaluateJavascript
                                    }

                                    val isChallenge = WebPageContentFetcher.isChallengeOrSpaPlaceholder(probeText)
                                    if (isChallenge || mainFrameChallengeStatus != null) {
                                        extractRunnable?.let { mainHandler.removeCallbacks(it) }
                                        val retryRunnable = Runnable {
                                            if (finished.get()) return@Runnable
                                            webView.evaluateJavascript(probeJs) { secondRaw ->
                                                if (finished.get()) return@evaluateJavascript
                                                val secondText = parseProbeText(secondRaw)
                                                val solvedInPlace = secondText != null &&
                                                        !WebPageContentFetcher.isChallengeOrSpaPlaceholder(secondText) &&
                                                        (secondText.isNotBlank() || page.cssSelector.isNotBlank()) &&
                                                        (mainFrameChallengeStatus == null || secondText != probeText)
                                                if (solvedInPlace) {
                                                    mainFrameChallengeStatus = null
                                                    captureFullPayload()
                                                } else {
                                                    complete(null)
                                                }
                                            }
                                        }
                                        extractRunnable = retryRunnable
                                        mainHandler.postDelayed(retryRunnable, 3000L)
                                    } else {
                                        captureFullPayload()
                                    }
                                }
                            }

                            webView.webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase()
                                    return scheme != "http" && scheme != "https"
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    if (finished.get() || url == "about:blank") return
                                    mainFrameChallengeStatus = null
                                    httpAuthAttempts = 0
                                    extractRunnable?.let { mainHandler.removeCallbacks(it) }
                                    extractRunnable = null
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (finished.get() || url == "about:blank") return
                                    extractRunnable?.let { mainHandler.removeCallbacks(it) }
                                    val runnable = Runnable { extractContent() }
                                    extractRunnable = runnable
                                    mainHandler.postDelayed(runnable, waitDelayMs)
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
                                        if (proxyConfig.isActive &&
                                            proxyConfig.proxyType == 1 &&
                                            host.equals(proxyConfig.proxyHost.trim(), ignoreCase = true)
                                        ) {
                                            complete(null)
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        complete(null)
                                    }
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        val statusCode = errorResponse?.statusCode ?: 200
                                        if (statusCode == 403 || statusCode == 503) {
                                            // Allow JS challenges on 403/503 to finish solving and redirect
                                            mainFrameChallengeStatus = statusCode
                                        } else if (statusCode >= 400) {
                                            complete(null)
                                        }
                                    }
                                }

                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    handler?.cancel()
                                    complete(null)
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    complete(null)
                                    return true
                                }
                            }

                            val headersMap = WebViewRequestHelper.parseCustomHeaders(page.customHeaders)

                            fun startLoading() {
                                if (finished.get()) return
                                try {
                                    if (headersMap.isNotEmpty()) {
                                        webView.loadUrl(page.url, headersMap)
                                    } else {
                                        webView.loadUrl(page.url)
                                    }
                                } catch (_: Exception) {
                                    complete(null)
                                }
                            }

                            if (proxyConfig.isActive) {
                                proxyOverrideRequested = true
                                val applied = WebViewRequestHelper.applyProxyOverride(appContext, proxyConfig, proxyOwner) {
                                    startLoading()
                                }
                                if (!applied) {
                                    proxyOverrideRequested = false
                                    complete(null)
                                }
                            } else {
                                startLoading()
                            }
                        }
                    }
                }

                if (rawJsonPayload == null) {
                    null
                } else {
                    withContext(Dispatchers.Default) {
                        parseJsPayload(rawJsonPayload, page.ignoreSelector)
                    }
                }
    }
} finally {
    WebViewRequestHelper.clearBackgroundFetchJob(currentJob)
}
}

private fun parseJsPayload(raw: String?, ignoreSelector: String): RawWebViewPayload? {
    val unescaped = unescapeJsString(raw) ?: return null
    val parsed = try {
        val json = JSONObject(unescaped)
        val rawText = json.optString("text", "")
        val rawHtml = json.optString("html", "").takeIf { it.isNotBlank() }
        val title = json.optString("title", "").trim().takeIf { it.isNotBlank() }
        val sanitized = WebPageContentFetcher.sanitizeText(rawText, ignoreSelector)
        RawWebViewPayload(text = sanitized, html = rawHtml, pageTitle = title)
    } catch (_: Exception) {
        val sanitized = WebPageContentFetcher.sanitizeText(unescaped, ignoreSelector)
        RawWebViewPayload(text = sanitized, html = null, pageTitle = null)
    }
    return parsed.takeIf { it.html != null || it.text.isNotBlank() }
}

private fun buildProbeJs(): String {
    return """
        (function() {
          try {
            return ((document.body && (document.body.innerText || document.body.textContent)) || "").trim().slice(0, 1600);
          } catch (e) {
            return "";
          }
        })();
        """.trimIndent()
}

private fun buildExtractJs(): String {
        return """
        (function() {
          var title = (document.title || "").trim();
          var text = "";
          var html = "";
          try {
            text = (document.body && (document.body.innerText || document.body.textContent)) || "";
            var root = document.documentElement ? document.documentElement.cloneNode(true) : null;
            if (root) {
              var junk = root.querySelectorAll("script, style, noscript, iframe");
              for (var i = 0; i < junk.length; i++) {
                if (junk[i].parentNode) junk[i].parentNode.removeChild(junk[i]);
              }
              var rawHtml = root.outerHTML || "";
              if (rawHtml.length > 1500000) {
                var svgs = root.querySelectorAll("svg");
                for (var j = 0; j < svgs.length; j++) {
                  if (svgs[j].parentNode) svgs[j].parentNode.removeChild(svgs[j]);
                }
                rawHtml = root.outerHTML || "";
              }
              html = rawHtml.length > 2000000 ? rawHtml.slice(0, 2000000) : rawHtml;
            }
          } catch (e) {}
          return JSON.stringify({ text: text.slice(0, 100000), html: html, title: title });
        })();
        """.trimIndent()
    }

    private fun unescapeJsString(raw: String?): String? {
        if (raw.isNullOrBlank() || raw == "null") return null
        return try {
            val parsed = JSONTokener(raw).nextValue()
            if (parsed == null || parsed == JSONObject.NULL) null else parsed.toString()
        } catch (_: Exception) {
            var s = raw.trim()
            if (s.startsWith("\"") && s.endsWith("\"") && s.length >= 2) {
                s = s.substring(1, s.length - 1)
            }
            s.replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
        }
    }
}