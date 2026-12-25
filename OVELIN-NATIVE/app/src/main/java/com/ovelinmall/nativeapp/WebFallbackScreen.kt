package com.ovelinmall.nativeapp

import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager as WebCookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.MimeTypeMap
import android.webkit.WebChromeClient.FileChooserParams
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import java.io.IOException

private const val OVELIN_HOST = "ovelinmall.com"
private const val OVELIN_ORIGIN = "https://ovelinmall.com"

/**
 * Hosts the exact production React build produced from the supplied OVELIN source tree.
 * Static JS/CSS/images are loaded from the APK; /api and websocket requests remain online
 * against the original backend. This is a compatibility bridge, not a claim that these
 * screens have been rewritten as Jetpack Compose.
 */
@Composable
fun WebFallbackScreen(route: String, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pageLoading by remember { mutableStateOf(true) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        pendingFileCallback?.onReceiveValue(if (uri == null) null else arrayOf(uri))
        pendingFileCallback = null
    }

    val normalizedRoute = route.ifBlank { "/" }
    val targetUrl = remember(normalizedRoute) {
        OVELIN_ORIGIN + if (normalizedRoute.startsWith("/")) normalizedRoute else "/$normalizedRoute"
    }

    BackHandler(enabled = true) {
        val current = webView
        if (current != null && current.canGoBack()) current.goBack() else onNavigate("/")
    }

    DisposableEffect(webView) {
        onDispose {
            webView?.stopLoading()
            webView?.webChromeClient = null
            webView?.destroy()
            webView = null
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0B12))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val assetLoader = WebViewAssetLoader.Builder()
                    .setDomain(OVELIN_HOST)
                    .addPathHandler("/", object : WebViewAssetLoader.PathHandler {
                        override fun handle(path: String): WebResourceResponse? {
                            if (path.split('/').any { it == ".." }) return null
                            val relative = path.trimStart('/').ifBlank { "index.html" }
                            val assetPath = "ovelin-site/$relative"
                            val stream = try { ctx.assets.open(assetPath) } catch (_: IOException) { return null }
                            val extension = relative.substringAfterLast('.', "").lowercase()
                            val mime = when (extension) {
                                "js", "mjs" -> "application/javascript"
                                "css" -> "text/css"
                                "json", "map" -> "application/json"
                                "svg" -> "image/svg+xml"
                                "html" -> "text/html"
                                "woff" -> "font/woff"
                                "woff2" -> "font/woff2"
                                "ttf" -> "font/ttf"
                                else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                                    ?: "application/octet-stream"
                            }
                            return WebResourceResponse(mime, "UTF-8", stream)
                        }
                    })
                    .build()

                WebView(ctx).apply {
                    webView = this
                    tag = targetUrl
                    setBackgroundColor(android.graphics.Color.rgb(11, 11, 18))
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    settings.allowFileAccess = false
                    settings.allowContentAccess = true
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    WebCookieManager.getInstance().setAcceptCookie(true)
                    WebCookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                            val uri = request.url
                            val path = uri.path.orEmpty()

                            // Never let the APK asset handler shadow live API or socket traffic.
                            // The original React app must continue to use the real OVELIN backend.
                            if (uri.host == OVELIN_HOST &&
                                (path == "/api" || path.startsWith("/api/") || path.startsWith("/socket.io/"))) {
                                return null
                            }

                            // HTML routes are resolved explicitly from APK assets. If a matching
                            // static SEO folder exists (for example /social2/tiktok/), use its
                            // index.html; otherwise use the SPA entry point for Wouter routes.
                            if (uri.host == OVELIN_HOST && isSpaDocumentPath(path)) {
                                return openBundledDocument(ctx, path)
                            }

                            // JS/CSS/images/fonts and other real files are served from the APK.
                            return assetLoader.shouldInterceptRequest(uri)
                        }

                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val uri = request.url
                            if (uri.scheme == "https" && (uri.host == OVELIN_HOST || uri.host?.endsWith(".ovelinmall.com") == true)) {
                                return false
                            }
                            if (uri.scheme == "http" && uri.host == OVELIN_HOST) {
                                view.loadUrl("https://$OVELIN_HOST${uri.encodedPath}${uri.encodedQuery?.let { "?$it" } ?: ""}")
                                return true
                            }
                            return try {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                true
                            } catch (_: Exception) { true }
                        }

                        override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                            pageLoading = true
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            pageLoading = false
                            val cookieManager = WebCookieManager.getInstance()
                            cookieManager.flush()
                            val browserCookies = cookieManager.getCookie(OVELIN_ORIGIN).orEmpty()
                            Api.importWebCookies(browserCookies)
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            pendingFileCallback?.onReceiveValue(null)
                            pendingFileCallback = filePathCallback
                            return try {
                                filePicker.launch("*/*")
                                true
                            } catch (_: Exception) {
                                pendingFileCallback = null
                                false
                            }
                        }
                    }

                    loadUrlWithNativeCookies(this, targetUrl)
                }
            },
            update = { view ->
                if (view.tag != targetUrl) {
                    view.tag = targetUrl
                    loadUrlWithNativeCookies(view, targetUrl)
                }
            }
        )
        if (pageLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color(0xFFF01F80)
            )
        }
    }
}

/** Returns true only for extension-less client routes, not JS/CSS/image/font files. */
private fun isSpaDocumentPath(path: String): Boolean {
    if (path.isBlank() || path == "/") return true
    return !path.substringAfterLast('/').contains('.')
}

/**
 * Serve a static folder index when one exists, otherwise the bundled React SPA entry.
 * This avoids relying on WebViewAssetLoader's missing-file response semantics for routes.
 */
private fun openBundledDocument(context: android.content.Context, path: String): WebResourceResponse? {
    val relative = path.trim('/').takeIf { it.isNotBlank() }
    val candidates = buildList {
        if (relative != null) add("ovelin-site/$relative/index.html")
        add("ovelin-site/index.html")
    }
    for (candidate in candidates) {
        val stream = runCatching { context.assets.open(candidate) }.getOrNull() ?: continue
        return WebResourceResponse(
            "text/html", "UTF-8", 200, "OK",
            mapOf("Cache-Control" to "no-store"), stream
        )
    }
    return null
}

private fun loadUrlWithNativeCookies(webView: WebView, url: String) {
    val manager = WebCookieManager.getInstance()
    val nativeCookies = Api.cookieHeader()
        .split(';')
        .map { it.trim() }
        .filter { it.isNotBlank() && it.contains('=') }

    if (nativeCookies.isEmpty()) {
        webView.loadUrl(url)
        return
    }

    fun addNext(index: Int) {
        if (index >= nativeCookies.size) {
            manager.flush()
            webView.loadUrl(url)
            return
        }
        manager.setCookie(OVELIN_ORIGIN, "${nativeCookies[index]}; Path=/; Secure") {
            addNext(index + 1)
        }
    }
    addNext(0)
}
