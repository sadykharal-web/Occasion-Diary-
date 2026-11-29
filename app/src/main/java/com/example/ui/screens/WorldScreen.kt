package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Collections
import java.util.WeakHashMap

const val WORLD_WEBSITE_URL = "https://raizan.gamer.free"

private val disposedWebViews: MutableSet<WebView> =
    Collections.newSetFromMap(WeakHashMap())

internal fun isRunningOnEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.orEmpty().lowercase()
    val model = Build.MODEL.orEmpty().lowercase()
    val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
    val brand = Build.BRAND.orEmpty().lowercase()
    val device = Build.DEVICE.orEmpty().lowercase()
    val product = Build.PRODUCT.orEmpty().lowercase()
    val hardware = Build.HARDWARE.orEmpty().lowercase()
    val board = Build.BOARD.orEmpty().lowercase()
    val qemu = runCatching {
        val sp = Class.forName("android.os.SystemProperties")
        sp.getMethod("get", String::class.java).invoke(null, "ro.kernel.qemu") as? String
    }.getOrNull()
    return qemu == "1" ||
        fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        fingerprint.contains("emulator") ||
        fingerprint.contains("sdk_gphone") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        manufacturer.contains("genymotion") ||
        (brand.startsWith("generic") && device.startsWith("generic")) ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("vbox") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf") ||
        hardware.contains("vsoc") ||
        board.contains("goldfish") ||
        board.contains("cutf")
}

private fun disposeWebViewSafely(
    webView: WebView,
    detachFromParent: Boolean = true,
    loadBlankBeforeDestroy: Boolean = false
) {
    if (!disposedWebViews.add(webView)) return
    runCatching {
        webView.stopLoading()
        webView.webChromeClient = null
        if (loadBlankBeforeDestroy) {
            webView.loadUrl("about:blank")
        }
        webView.onPause()
        webView.clearHistory()
        if (detachFromParent) {
            (webView.parent as? ViewGroup)?.removeView(webView)
        }
        webView.removeAllViews()
        webView.destroy()
    }
}

internal interface WorldWebViewCallbacks {
    fun onProgressChanged(newProgress: Int)
    fun onPageStarted(url: String?, canBack: Boolean, canForward: Boolean)
    fun onPageFinished(url: String?, canBack: Boolean, canForward: Boolean)
    fun onMainFrameError(description: String)
    fun onSslConnectionError()
    fun onRendererGone(didCrash: Boolean)
}

/**
 * Retains a single WebView across Compose navigation tab switches so Chromium's
 * renderer process is not torn down and respawned every time the user switches tabs.
 */
@Stable
class WorldWebViewHolder {
    internal var webView: WebView? = null
        private set
    internal var hasInitialLoadStarted: Boolean = false
        private set
    internal var lastUrl: String = WORLD_WEBSITE_URL
        private set
    internal var lastProgress: Int = 0
        private set

    private var activeOwnerToken: Any? = null
    private var activeCallbacks: WorldWebViewCallbacks? = null
    private var forceSoftwareLayerNext: Boolean = isRunningOnEmulator()

    @SuppressLint("SetJavaScriptEnabled")
    internal fun attachOrCreateWebView(
        context: Context,
        ownerToken: Any,
        callbacks: WorldWebViewCallbacks,
        initialUrl: String
    ): WebView {
        activeOwnerToken = ownerToken
        activeCallbacks = callbacks

        val existing = webView?.takeUnless { disposedWebViews.contains(it) }
        if (existing != null) {
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        val created = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // Software rendering avoids SwiftShader / virtual-GPU SurfaceControl crashes
            // (aw_browser_terminator code -1) inside cloud Android emulators.
            if (forceSoftwareLayerNext || isRunningOnEmulator()) {
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
            }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = false
                setGeolocationEnabled(false)
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                setSupportZoom(true)
                mediaPlaybackRequiresUserGesture = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = WebSettings.LOAD_DEFAULT
                allowFileAccess = false
                allowContentAccess = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    offscreenPreRaster = false
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = false
                }
            }
            runCatching {
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    lastProgress = newProgress
                    activeCallbacks?.onProgressChanged(newProgress)
                }
            }
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(
                    view: WebView?,
                    url: String?,
                    favicon: Bitmap?
                ) {
                    if (!url.isNullOrBlank()) {
                        lastUrl = url
                    }
                    activeCallbacks?.onPageStarted(
                        url = url,
                        canBack = view?.canGoBack() == true,
                        canForward = view?.canGoForward() == true
                    )
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    lastProgress = 100
                    if (!url.isNullOrBlank()) {
                        lastUrl = url
                    }
                    activeCallbacks?.onPageFinished(
                        url = url,
                        canBack = view?.canGoBack() == true,
                        canForward = view?.canGoForward() == true
                    )
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val target = request?.url?.toString().orEmpty()
                    if (target.startsWith("http://") || target.startsWith("https://")) {
                        return false
                    }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, request?.url))
                    }
                    return true
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val desc = error?.description?.toString().orEmpty()
                        // JS cookie redirects (e.g. aes.js -> ?i=1) can briefly emit ERR_ABORTED
                        // for the superseded request while loading the redirected page.
                        if (desc.contains("ERR_ABORTED", ignoreCase = true)) {
                            return
                        }
                        activeCallbacks?.onMainFrameError(
                            desc.takeIf { it.isNotBlank() } ?: "Unable to load raizan.gamer.free"
                        )
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    handler?.cancel()
                    activeCallbacks?.onSslConnectionError()
                }

                @RequiresApi(Build.VERSION_CODES.O)
                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    forceSoftwareLayerNext = true
                    if (webView === view) {
                        webView = null
                        hasInitialLoadStarted = false
                    }
                    view?.let { disposeWebViewSafely(it, detachFromParent = true) }
                    activeCallbacks?.onRendererGone(didCrash = detail?.didCrash() == true)
                    return true
                }
            }
        }
        webView = created
        hasInitialLoadStarted = true
        lastUrl = initialUrl.ifBlank { WORLD_WEBSITE_URL }
        created.post {
            if (webView === created && !disposedWebViews.contains(created)) {
                created.loadUrl(lastUrl)
            }
        }
        return created
    }

    internal fun detachFromContainer(container: ViewGroup) {
        val current = webView
        if (current != null && current.parent === container) {
            current.onPause()
            container.removeView(current)
        }
        if (activeOwnerToken === container) {
            activeOwnerToken = null
            activeCallbacks = null
        }
    }

    internal fun invalidateForRetry() {
        forceSoftwareLayerNext = true
        webView?.let { disposeWebViewSafely(it, detachFromParent = true) }
        webView = null
        hasInitialLoadStarted = false
    }

    fun destroyPermanently() {
        activeOwnerToken = null
        activeCallbacks = null
        webView?.let { disposeWebViewSafely(it, detachFromParent = true, loadBlankBeforeDestroy = true) }
        webView = null
        hasInitialLoadStarted = false
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WorldScreen(
    isFullScreen: Boolean = false,
    onToggleFullScreen: (Boolean) -> Unit = {},
    webViewHolder: WorldWebViewHolder = remember { WorldWebViewHolder() },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewGeneration by remember { mutableIntStateOf(0) }
    var crashRecoveryAttempts by remember { mutableIntStateOf(0) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var pendingRecoveryOnResume by remember { mutableStateOf(false) }
    var pendingLoadUrl by remember { mutableStateOf(webViewHolder.lastUrl.ifBlank { WORLD_WEBSITE_URL }) }
    var progress by remember { mutableIntStateOf(webViewHolder.lastProgress) }
    var canGoBack by remember { mutableStateOf(webViewHolder.webView?.canGoBack() == true) }
    var canGoForward by remember { mutableStateOf(webViewHolder.webView?.canGoForward() == true) }
    var currentUrl by remember { mutableStateOf(webViewHolder.lastUrl.ifBlank { WORLD_WEBSITE_URL }) }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, webViewHolder) {
        val observer = LifecycleEventObserver { _, event ->
            val current = webViewHolder.webView?.takeUnless { disposedWebViews.contains(it) }
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    current?.onResume()
                    if (pendingRecoveryOnResume) {
                        pendingRecoveryOnResume = false
                        rendererCrashed = false
                        hasError = false
                        errorMessage = null
                        pendingLoadUrl = currentUrl.ifBlank { WORLD_WEBSITE_URL }
                        webViewGeneration++
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    current?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = isFullScreen || (canGoBack && !rendererCrashed)) {
        if (isFullScreen) {
            onToggleFullScreen(false)
        } else {
            webViewHolder.webView?.goBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("world_screen")
    ) {
        if (!isFullScreen) {
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "World",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { webViewHolder.webView?.goBack() },
                            enabled = canGoBack && !rendererCrashed,
                            modifier = Modifier.testTag("world_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        IconButton(
                            onClick = { webViewHolder.webView?.goForward() },
                            enabled = canGoForward && !rendererCrashed,
                            modifier = Modifier.testTag("world_forward_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Forward"
                            )
                        }
                        IconButton(
                            onClick = {
                                hasError = false
                                errorMessage = null
                                currentUrl = WORLD_WEBSITE_URL
                                val active = webViewHolder.webView?.takeUnless { disposedWebViews.contains(it) }
                                if (rendererCrashed || active == null) {
                                    rendererCrashed = false
                                    crashRecoveryAttempts = 0
                                    pendingLoadUrl = WORLD_WEBSITE_URL
                                    webViewHolder.invalidateForRetry()
                                    webViewGeneration++
                                } else {
                                    active.loadUrl(WORLD_WEBSITE_URL)
                                }
                            },
                            modifier = Modifier.testTag("world_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Website Home",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                hasError = false
                                errorMessage = null
                                val active = webViewHolder.webView?.takeUnless { disposedWebViews.contains(it) }
                                if (rendererCrashed || active == null) {
                                    rendererCrashed = false
                                    crashRecoveryAttempts = 0
                                    pendingLoadUrl = currentUrl.ifBlank { WORLD_WEBSITE_URL }
                                    webViewHolder.invalidateForRetry()
                                    webViewGeneration++
                                } else {
                                    active.reload()
                                }
                            },
                            modifier = Modifier.testTag("world_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh"
                            )
                        }
                        IconButton(
                            onClick = { onToggleFullScreen(true) },
                            modifier = Modifier.testTag("world_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "Full screen"
                            )
                        }
                    }
                }
            }
        }

        if (progress in 1..99 && !rendererCrashed) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .testTag("world_loading_progress")
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (!rendererCrashed) {
                key(webViewGeneration) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("world_webview"),
                        factory = { ctx ->
                            val container = FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                            val callbacks = object : WorldWebViewCallbacks {
                                override fun onProgressChanged(newProgress: Int) {
                                    progress = newProgress
                                }

                                override fun onPageStarted(
                                    url: String?,
                                    canBack: Boolean,
                                    canForward: Boolean
                                ) {
                                    hasError = false
                                    errorMessage = null
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    canGoBack = canBack
                                    canGoForward = canForward
                                }

                                override fun onPageFinished(
                                    url: String?,
                                    canBack: Boolean,
                                    canForward: Boolean
                                ) {
                                    progress = 100
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    canGoBack = canBack
                                    canGoForward = canForward
                                }

                                override fun onMainFrameError(description: String) {
                                    hasError = true
                                    errorMessage = description
                                }

                                override fun onSslConnectionError() {
                                    hasError = true
                                    errorMessage = "Unable to connect securely to raizan.gamer.free"
                                }

                                override fun onRendererGone(didCrash: Boolean) {
                                    mainHandler.post {
                                        progress = 100
                                        canGoBack = false
                                        canGoForward = false
                                        val isForeground = lifecycleOwner.lifecycle.currentState
                                            .isAtLeast(Lifecycle.State.RESUMED)
                                        if (!isForeground) {
                                            pendingRecoveryOnResume = true
                                            rendererCrashed = true
                                        } else if (!didCrash && crashRecoveryAttempts < 1) {
                                            crashRecoveryAttempts++
                                            hasError = false
                                            errorMessage = null
                                            pendingLoadUrl = currentUrl.ifBlank { WORLD_WEBSITE_URL }
                                            webViewGeneration++
                                        } else {
                                            rendererCrashed = true
                                            hasError = true
                                            errorMessage = "The webpage renderer stopped responding on this device. You can retry or open raizan.gamer.free in your browser."
                                        }
                                    }
                                }
                            }
                            val webView = webViewHolder.attachOrCreateWebView(
                                context = ctx,
                                ownerToken = container,
                                callbacks = callbacks,
                                initialUrl = pendingLoadUrl
                            )
                            container.addView(
                                webView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                            )
                            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                                webView.onResume()
                            }
                            canGoBack = webView.canGoBack()
                            canGoForward = webView.canGoForward()
                            container
                        },
                        onRelease = { container ->
                            webViewHolder.detachFromContainer(container)
                        }
                    )
                }
            }

            if (hasError) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Could not load website",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = errorMessage ?: "Check your internet connection and try again.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        hasError = false
                                        errorMessage = null
                                        val active = webViewHolder.webView
                                            ?.takeUnless { disposedWebViews.contains(it) }
                                        if (rendererCrashed || active == null) {
                                            rendererCrashed = false
                                            crashRecoveryAttempts = 0
                                            pendingLoadUrl = WORLD_WEBSITE_URL
                                            webViewHolder.invalidateForRetry()
                                            webViewGeneration++
                                        } else {
                                            active.loadUrl(WORLD_WEBSITE_URL)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("world_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(WORLD_WEBSITE_URL))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Browser")
                                }
                            }
                        }
                    }
                }
            }
            if (isFullScreen) {
                FilledTonalIconButton(
                    onClick = { onToggleFullScreen(false) },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(48.dp)
                        .testTag("world_exit_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = "Exit full screen"
                    )
                }
            }
        }
    }
}
