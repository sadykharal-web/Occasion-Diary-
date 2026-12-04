package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import com.example.ui.icons.rounded.Bookmarks
import com.example.ui.icons.rounded.Download
import com.example.ui.icons.rounded.Fullscreen
import com.example.ui.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import com.example.ui.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.theme.LocalAppLanguage
import com.example.world.SavedWorldItem
import com.example.world.WorldOfflineStorage
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.WeakHashMap

const val WORLD_WEBSITE_URL = "https://raizan.gamer.free"

private val disposedWebViews: MutableSet<WebView> =
    Collections.newSetFromMap(WeakHashMap())

@Suppress("DEPRECATION")
internal fun isNetworkAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } else {
        cm.activeNetworkInfo?.isConnected == true
    }
}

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
    fun onPageFinished(url: String?, title: String?, canBack: Boolean, canForward: Boolean)
    fun onMainFrameError(description: String)
    fun onMainFrameHttpError(statusCode: Int)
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
    internal var lastTitle: String = "Raizan World"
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
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(false)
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
                runCatching {
                    val ua = userAgentString.orEmpty()
                    if (ua.contains("; wv")) {
                        userAgentString = ua.replace("; wv)", ")").replace("; wv;", ";")
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    offscreenPreRaster = false
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = false
                }
            }
            setDownloadListener { url, _, _, _, _ ->
                if (!url.isNullOrBlank()) {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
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
                    val pageTitle = view?.title?.trim()?.takeIf { it.isNotEmpty() }
                    if (pageTitle != null) {
                        lastTitle = pageTitle
                    }
                    activeCallbacks?.onPageFinished(
                        url = url,
                        title = pageTitle,
                        canBack = view?.canGoBack() == true,
                        canForward = view?.canGoForward() == true
                    )
                }

                private fun handleUrlOverride(view: WebView?, targetUri: Uri?): Boolean {
                    val target = targetUri?.toString()?.trim().orEmpty()
                    if (target.isEmpty()) return false
                    val scheme = targetUri?.scheme?.lowercase().orEmpty()
                    if (scheme == "http" || scheme == "https" || scheme == "about" ||
                        scheme == "javascript" || scheme == "data" || scheme == "blob"
                    ) {
                        return false
                    }
                    if (scheme == "intent") {
                        runCatching {
                            val parsedIntent = Intent.parseUri(target, Intent.URI_INTENT_SCHEME)
                            if (parsedIntent.resolveActivity(context.packageManager) != null) {
                                context.startActivity(parsedIntent)
                                return true
                            }
                            val fallbackUrl = parsedIntent.getStringExtra("browser_fallback_url")
                            if (!fallbackUrl.isNullOrBlank()) {
                                view?.loadUrl(fallbackUrl)
                                return true
                            }
                        }
                        return true
                    }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                    }
                    return true
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean = handleUrlOverride(view, request?.url)

                @Deprecated("Deprecated in Java")
                @Suppress("DEPRECATION")
                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    val parsed = url?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    return handleUrlOverride(view, parsed)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val code = error?.errorCode ?: 0
                        val desc = error?.description?.toString().orEmpty()
                        if (code == ERROR_UNSUPPORTED_SCHEME && request.url != null) {
                            handleUrlOverride(view, request.url)
                            return
                        }
                        // JS cookie redirects (e.g. aes.js -> ?i=1) or superseded navigations can briefly
                        // emit ERR_ABORTED (-3) while loading the target page.
                        if (code == -3 ||
                            desc.contains("ERR_ABORTED", ignoreCase = true) ||
                            desc.contains("ERR_CACHE_MISS", ignoreCase = true)
                        ) {
                            return
                        }
                        activeCallbacks?.onMainFrameError(desc)
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    if (request?.isForMainFrame == true) {
                        val statusCode = errorResponse?.statusCode ?: 0
                        if (statusCode >= 500) {
                            activeCallbacks?.onMainFrameHttpError(statusCode)
                        }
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
    val lang = LocalAppLanguage.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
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
    var currentPageTitle by remember { mutableStateOf(webViewHolder.lastTitle.ifBlank { "Raizan World" }) }
    var hasError by remember { mutableStateOf(!isNetworkAvailable(context)) }
    var serverErrorCode by remember { mutableStateOf<Int?>(null) }
    var autoRetryAttempts by remember { mutableIntStateOf(0) }
    var pendingAutoRetry by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showSavedLibrary by rememberSaveable { mutableStateOf(false) }
    var activeOfflineItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var savedItems by remember { mutableStateOf<List<SavedWorldItem>>(emptyList()) }
    var isLoadingSaved by remember { mutableStateOf(true) }
    var isSavingOffline by remember { mutableStateOf(false) }
    var offlineBannerMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isLoadingSaved = true
        savedItems = WorldOfflineStorage.loadSavedItems(context)
        isLoadingSaved = false
    }

    val activeOfflineItem = remember(savedItems, activeOfflineItemId) {
        activeOfflineItemId?.let { id -> savedItems.firstOrNull { it.id == id } }
    }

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

    BackHandler(
        enabled = isFullScreen || activeOfflineItem != null || showSavedLibrary ||
            (hasError && !rendererCrashed) || (canGoBack && !rendererCrashed)
    ) {
        when {
            isFullScreen -> onToggleFullScreen(false)
            activeOfflineItem != null -> activeOfflineItemId = null
            showSavedLibrary -> showSavedLibrary = false
            hasError -> {
                hasError = false
                serverErrorCode = null
                errorMessage = null
                val active = webViewHolder.webView?.takeUnless { disposedWebViews.contains(it) }
                if (active != null && active.canGoBack()) {
                    active.goBack()
                } else {
                    pendingLoadUrl = WORLD_WEBSITE_URL
                    active?.loadUrl(WORLD_WEBSITE_URL)
                }
            }
            else -> webViewHolder.webView?.goBack()
        }
    }

    if (activeOfflineItem != null) {
        OfflineWorldViewer(
            item = activeOfflineItem,
            isFullScreen = isFullScreen,
            onToggleFullScreen = onToggleFullScreen,
            onCloseViewer = {
                onToggleFullScreen(false)
                activeOfflineItemId = null
            },
            modifier = modifier
        )
        return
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
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showSavedLibrary) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { showSavedLibrary = false },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_saved_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to browser"
                                )
                            }
                            Text(
                                text = lang.pick("Saved Files", "محفوظ فائلیں", "सेव फ़ाइलें"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (showSavedLibrary) {
                            FilledTonalIconButton(
                                onClick = {
                                    offlineBannerMessage = null
                                    showSavedLibrary = false
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_saved_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmarks,
                                    contentDescription = "Saved files",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    offlineBannerMessage = null
                                    showSavedLibrary = true
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_saved_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmarks,
                                    contentDescription = "Saved files",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isSavingOffline) return@IconButton
                                    val activeWebView = webViewHolder.webView?.takeUnless { disposedWebViews.contains(it) }
                                    if (activeWebView == null || rendererCrashed || hasError) {
                                        offlineBannerMessage = lang.pick(
                                            "Load a webpage first before downloading.",
                                            "ڈاؤن لوڈ سے پہلے ویب پیج لوڈ کریں۔",
                                            "डाउनलोड करने से पहले वेबपेज लोड करें।"
                                        )
                                        return@IconButton
                                    }
                                    isSavingOffline = true
                                    coroutineScope.launch {
                                        val result = WorldOfflineStorage.saveWebViewOffline(
                                            context = context,
                                            webView = activeWebView,
                                            title = currentPageTitle,
                                            sourceUrl = currentUrl
                                        )
                                        isSavingOffline = false
                                        result.onSuccess { saved ->
                                            savedItems = WorldOfflineStorage.loadSavedItems(context)
                                            offlineBannerMessage = lang.pick(
                                                "Downloaded \"${saved.title}\" to Saved.",
                                                "\"${saved.title}\" محفوظ فائلوں میں شامل ہو گیا۔",
                                                "\"${saved.title}\" सेव फ़ाइलों में डाउनलोड हो गया।"
                                            )
                                        }.onFailure { err ->
                                            offlineBannerMessage = err.localizedMessage ?: lang.pick(
                                                "Could not download webpage.",
                                                "ویب پیج ڈاؤن لوڈ نہیں ہو سکا۔",
                                                "वेबपेज डाउनलोड नहीं हो सका।"
                                            )
                                        }
                                    }
                                },
                                enabled = !rendererCrashed && !hasError && !isSavingOffline,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_download_button")
                            ) {
                                if (isSavingOffline) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Download webpage",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    hasError = false
                                    serverErrorCode = null
                                    errorMessage = null
                                    webViewHolder.webView?.goBack()
                                },
                                enabled = canGoBack && !rendererCrashed,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                            IconButton(
                                onClick = { webViewHolder.webView?.goForward() },
                                enabled = canGoForward && !rendererCrashed,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_forward_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Forward"
                                )
                            }
                            IconButton(
                                onClick = {
                                    currentUrl = WORLD_WEBSITE_URL
                                    autoRetryAttempts = 0
                                    if (!isNetworkAvailable(context)) {
                                        serverErrorCode = null
                                        hasError = true
                                        errorMessage = null
                                        return@IconButton
                                    }
                                    serverErrorCode = null
                                    hasError = false
                                    errorMessage = null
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
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_home_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = "Website Home",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    autoRetryAttempts = 0
                                    if (!isNetworkAvailable(context)) {
                                        serverErrorCode = null
                                        hasError = true
                                        errorMessage = null
                                        return@IconButton
                                    }
                                    serverErrorCode = null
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
                                        active.clearCache(false)
                                        active.reload()
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh"
                                )
                            }
                            IconButton(
                                onClick = { onToggleFullScreen(true) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("world_fullscreen_button")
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
        }

        offlineBannerMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = lang.pick("Dismiss", "بند کریں", "बंद करें"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .minimumInteractiveComponentSize()
                            .clickable { offlineBannerMessage = null }
                    )
                }
            }
        }

        if (showSavedLibrary) {
            WorldSavedLibraryView(
                items = savedItems,
                isLoading = isLoadingSaved,
                onOpenItem = { selected ->
                    activeOfflineItemId = selected.id
                },
                onDeleteItem = { item ->
                    coroutineScope.launch {
                        savedItems = WorldOfflineStorage.deleteSavedItem(context, item.id)
                        offlineBannerMessage = lang.pick(
                            "Removed \"${item.title}\" from Saved.",
                            "\"${item.title}\" محفوظ فائلوں سے ہٹا دیا گیا۔",
                            "\"${item.title}\" सेव फ़ाइलों से हटाया गया।"
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
            return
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
                                    pendingAutoRetry = false
                                    serverErrorCode = null
                                    hasError = false
                                    errorMessage = null
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    canGoBack = canBack
                                    canGoForward = canForward
                                }

                                override fun onPageFinished(
                                    url: String?,
                                    title: String?,
                                    canBack: Boolean,
                                    canForward: Boolean
                                ) {
                                    progress = 100
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    val isGatewayErrorTitle = title != null && (
                                        title.contains("502 Bad Gateway", ignoreCase = true) ||
                                            title.contains("503 Service", ignoreCase = true) ||
                                            title.contains("504 Gateway", ignoreCase = true) ||
                                            title.contains("Bad Gateway", ignoreCase = true)
                                        )
                                    if (isGatewayErrorTitle) {
                                        onMainFrameHttpError(502)
                                        return
                                    }
                                    if (!hasError && !title.isNullOrBlank() &&
                                        !title.contains("Webpage not available", ignoreCase = true)
                                    ) {
                                        currentPageTitle = title
                                        autoRetryAttempts = 0
                                    }
                                    canGoBack = canBack
                                    canGoForward = canForward
                                }

                                override fun onMainFrameError(description: String) {
                                    pendingAutoRetry = false
                                    serverErrorCode = null
                                    hasError = true
                                    errorMessage = if (isNetworkAvailable(context)) {
                                        description.takeIf { it.isNotBlank() }
                                    } else {
                                        null
                                    }
                                }

                                override fun onMainFrameHttpError(statusCode: Int) {
                                    if (pendingAutoRetry) return
                                    if (!isNetworkAvailable(context)) {
                                        pendingAutoRetry = false
                                        serverErrorCode = null
                                        hasError = true
                                        return
                                    }
                                    if (autoRetryAttempts < 1) {
                                        autoRetryAttempts++
                                        pendingAutoRetry = true
                                        mainHandler.postDelayed({
                                            val active = webViewHolder.webView
                                                ?.takeUnless { disposedWebViews.contains(it) }
                                            if (active != null && isNetworkAvailable(context)) {
                                                active.clearCache(false)
                                                active.reload()
                                            } else {
                                                pendingAutoRetry = false
                                                serverErrorCode = statusCode
                                                hasError = true
                                            }
                                        }, 800L)
                                    } else {
                                        pendingAutoRetry = false
                                        serverErrorCode = statusCode
                                        hasError = true
                                        errorMessage = null
                                    }
                                }

                                override fun onSslConnectionError() {
                                    serverErrorCode = null
                                    hasError = true
                                    errorMessage = null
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
                                            errorMessage = "The webpage renderer stopped responding on this device. You can retry, open Saved files, or open raizan.gamer.free in your browser."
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

            if (pendingAutoRetry && !hasError) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (hasError) {
                val online = isNetworkAvailable(context)
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("world_offline_state")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = when {
                                    serverErrorCode != null -> lang.pick(
                                        "Server is temporarily unavailable. Please tap Retry.",
                                        "سرور عارضی طور پر دستیاب نہیں۔ براہ کرم دوبارہ کوشش کریں۔",
                                        "सर्वर अस्थायी रूप से उपलब्ध नहीं है। कृपया पुनः प्रयास करें।"
                                    )
                                    online && !errorMessage.isNullOrBlank() -> lang.pick(
                                        "Could not open this page.",
                                        "یہ صفحہ نہیں کھل سکا۔",
                                        "यह पेज नहीं खुल सका।"
                                    )
                                    else -> lang.pick(
                                        "You are currently offline",
                                        "آپ فی الحال آف لائن ہیں",
                                        "आप अभी ऑफ़लाइन हैं"
                                    )
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            if (online && !errorMessage.isNullOrBlank()) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (canGoBack && !rendererCrashed) {
                                    Button(
                                        onClick = {
                                            hasError = false
                                            serverErrorCode = null
                                            errorMessage = null
                                            webViewHolder.webView?.goBack()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("world_error_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(lang.pick("Back", "واپس", "वापस"))
                                    }
                                }
                                Button(
                                    onClick = {
                                        autoRetryAttempts = 0
                                        if (!isNetworkAvailable(context)) {
                                            serverErrorCode = null
                                            hasError = true
                                            errorMessage = null
                                            return@Button
                                        }
                                        serverErrorCode = null
                                        hasError = false
                                        errorMessage = null
                                        val active = webViewHolder.webView
                                            ?.takeUnless { disposedWebViews.contains(it) }
                                        if (rendererCrashed || active == null) {
                                            rendererCrashed = false
                                            crashRecoveryAttempts = 0
                                            pendingLoadUrl = currentUrl.ifBlank { WORLD_WEBSITE_URL }
                                            webViewHolder.invalidateForRetry()
                                            webViewGeneration++
                                        } else {
                                            active.clearCache(false)
                                            active.loadUrl(currentUrl.ifBlank { WORLD_WEBSITE_URL })
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("world_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lang.pick("Retry", "دوبارہ کوشش", "पुनः प्रयास"))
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
