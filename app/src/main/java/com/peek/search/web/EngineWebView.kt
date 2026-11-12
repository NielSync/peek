package com.peek.search.web

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebView.HitTestResult
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.peek.search.data.Engines
import com.peek.search.data.SearchEngine
import java.net.URLDecoder

/**
 * Renders the engine's real results page and enforces Peek's core rule:
 * any link that leaves the engine's own hosts is handed to the external browser.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EngineWebView(
    engine: SearchEngine,
    url: String,
    openLinksExternally: Boolean,
    clearDataOnExit: Boolean,
    onPageStarted: (String) -> Unit,
    onPageFinished: () -> Unit,
    onExternalOpen: (String) -> Unit,
    onLinkContext: (String) -> Unit,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    // Bumped when the WebView render process dies (common on low-RAM phones
    // after the app was backgrounded) — forces a fresh WebView that reloads.
    var webViewEpoch by remember { mutableIntStateOf(0) }
    var lastLoaded by remember(webViewEpoch) { mutableStateOf<String?>(null) }

    BackHandler(enabled = canGoBack) { webView?.goBack() }

    // WebView lifecycle hygiene: without onPause/onResume the renderer's timer
    // queues can stall after the app is restored from memory (low-RAM devices).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webView?.onResume()
                Lifecycle.Event.ON_PAUSE -> webView?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    key(webViewEpoch) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            onRelease = { old ->
                // Crash recovery keeps the session — no wipe here.
                old.stopLoading()
                old.destroy()
            },
            factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    userAgentString = Engines.USER_AGENT
                    builtInZoomControls = true
                    displayZoomControls = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mediaPlaybackRequiresUserGesture = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                // Session isolation: first-party cookies are allowed for the life of a
                // session so consent pages work (and are wiped on engine switch/exit);
                // cross-site cookies are always rejected.
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)

                setDownloadListener { link, _, _, _, _ -> onExternalOpen(link) }

                setOnLongClickListener {
                    val result = hitTestResult
                    val link = when (result.type) {
                        HitTestResult.SRC_ANCHOR_TYPE -> result.extra
                        HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> result.extra
                        else -> null
                    }
                    if (link != null && link.startsWith("http")) {
                        onLinkContext(link)
                        true
                    } else {
                        false
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        val target = request.url
                        return when (target.scheme) {
                            "http", "https" -> {
                                val host = target.host ?: return false
                                when {
                                    Engines.isAllowedHost(engine, host) -> false
                                    openLinksExternally -> {
                                        onExternalOpen(target.toString())
                                        true
                                    }
                                    else -> false
                                }
                            }
                            "intent" -> {
                                openIntentUri(ctx, target.toString(), onExternalOpen)
                                true
                            }
                            null -> false
                            else -> {
                                onExternalOpen(target.toString())
                                true
                            }
                        }
                    }

                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        onPageStarted(url)
                        canGoBack = view.canGoBack()
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        onPageFinished()
                        canGoBack = view.canGoBack()
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: RenderProcessGoneDetail,
                    ): Boolean {
                        // Low-RAM devices kill the WebView render process while the
                        // app is backgrounded; without recovery the restored app
                        // shows a dead page and a stuck loading spinner.
                        canGoBack = false
                        onPageFinished()
                        webViewEpoch++
                        return true
                    }
                }
            }.also { webView = it }
            },
        )
    }

    LaunchedEffect(url, webViewEpoch) {
        if (url != lastLoaded) {
            lastLoaded = url
            // Scrub the WebView fingerprint: Android silently sends
            // "X-Requested-With: <package>" on every request, which anti-bot
            // walls (e.g. Startpage's verification) treat as non-browser traffic.
            webView?.loadUrl(url, mapOf("X-Requested-With" to ""))
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.let { wv ->
                wv.stopLoading()
                if (clearDataOnExit) {
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    wv.clearCache(true)
                    wv.clearFormData()
                    wv.clearHistory()
                }
                wv.destroy()
            }
            webView = null
        }
    }
}

/** intent:// URIs: parse the embedded intent, else fall back to its browser_fallback_url. */
private fun openIntentUri(context: Context, uriString: String, fallback: (String) -> Unit) {
    try {
        val intent = Intent.parseUri(uriString, Intent.URI_INTENT_SCHEME).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            component = null
            flags = flags or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Regex("S\\.browser_fallback_url=([^;]+)").find(uriString)?.let { match ->
            fallback(URLDecoder.decode(match.groupValues[1], "UTF-8"))
        }
    }
}
