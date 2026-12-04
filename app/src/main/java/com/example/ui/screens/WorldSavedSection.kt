package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.example.ui.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Clear
import com.example.ui.icons.rounded.DeleteOutline
import com.example.ui.icons.rounded.Description
import com.example.ui.icons.rounded.Fullscreen
import com.example.ui.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.world.OfflineBundleLookup
import com.example.world.SavedWorldItem
import com.example.world.WorldOfflineStorage
import com.example.world.filterSavedWorldItems
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

@Composable
fun WorldSavedLibraryView(
    items: List<SavedWorldItem>,
    isLoading: Boolean,
    onOpenItem: (SavedWorldItem) -> Unit,
    onDeleteItem: (SavedWorldItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var itemToDelete by remember { mutableStateOf<SavedWorldItem?>(null) }

    val filteredItems = remember(items, searchQuery) {
        filterSavedWorldItems(items, searchQuery)
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = {
                Text(
                    lang.pick("Delete Saved File?", "محفوظ فائل حذف کریں؟", "सेव फ़ाइल हटाएँ?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    lang.pick(
                        "Remove \"${target.title}\" from device storage?",
                        "کیا \"${target.title}\" کو ڈیوائس سے ہٹا دیں؟",
                        "\"${target.title}\" को डिवाइस स्टोरेज से हटाएँ?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        itemToDelete = null
                        onDeleteItem(target)
                    },
                    modifier = Modifier.testTag("world_saved_delete_confirm")
                ) {
                    Text(strings.deleteLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("world_saved_screen")
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(lang.pick("Search saved files...", "محفوظ فائلیں تلاش کریں...", "सेव फ़ाइलें खोजें...")) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.searchPlaceholder
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("world_saved_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = strings.clearFilter
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("world_saved_search_input")
        )

        if (isLoading) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (searchQuery.isBlank()) {
                                lang.pick("No saved files yet", "ابھی کوئی محفوظ فائل نہیں", "अभी कोई सेव फ़ाइल नहीं है")
                            } else {
                                lang.pick("No matching saved files", "کوئی ملتی جلتی فائل نہیں ملی", "कोई मिलती-जुलती फ़ाइल नहीं मिली")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (searchQuery.isBlank()) {
                                lang.pick(
                                    "Tap the download icon in the top bar while viewing a webpage to save it locally.",
                                    "آف لائن محفوظ کرنے کے لیے ویب پیج دیکھتے ہوئے اوپر ڈاؤن لوڈ آئیکن دبائیں۔",
                                    "ऑफ़लाइन सेव करने के लिए वेबपेज देखते समय ऊपर डाउनलोड आइकन दबाएँ।"
                                )
                            } else {
                                lang.pick("Try a different search keyword.", "کوئی دوسرا لفظ آزمائیں۔", "कोई दूसरा शब्द खोजें।")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("world_saved_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = filteredItems, key = { it.id }) { item ->
                    SavedWorldItemCard(
                        item = item,
                        onOpen = { onOpenItem(item) },
                        onDelete = { itemToDelete = item }
                    )
                }
                item(key = "saved_bottom_spacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SavedWorldItemCard(
    item: SavedWorldItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("world_saved_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lang.pick("Read/Play", "پڑھیں / چلائیں", "पढ़ें / चलाएँ"),
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("world_saved_delete_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete saved file",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfflineWorldViewer(
    item: SavedWorldItem,
    isFullScreen: Boolean,
    onToggleFullScreen: (Boolean) -> Unit,
    onCloseViewer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var bundleLookup by remember(item.id) { mutableStateOf<OfflineBundleLookup?>(null) }
    var htmlPayload by remember(item.id) { mutableStateOf<String?>(null) }
    var archiveFile by remember(item.id) { mutableStateOf<File?>(null) }
    var loadReady by remember(item.id) { mutableStateOf(false) }
    var reloadNonce by remember(item.id) { mutableIntStateOf(0) }
    var rendererFailed by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        loadReady = false
        rendererFailed = false
        bundleLookup = null
        htmlPayload = null
        archiveFile = null
        when {
            item.isBundle -> {
                bundleLookup = WorldOfflineStorage.loadBundleLookup(context, item)
            }
            item.isWebArchive -> {
                archiveFile = WorldOfflineStorage.resolveLocalArchiveFile(context, item)
            }
            else -> {
                htmlPayload = WorldOfflineStorage.readSavedHtml(context, item)
            }
        }
        loadReady = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("world_offline_viewer")
    ) {
        if (!isFullScreen) {
            Surface(
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onCloseViewer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("world_offline_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = lang.pick("Back to saved files", "واپس", "वापस")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lang.pick("Saved offline", "آف لائن محفوظ", "ऑफ़लाइन सेव"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                rendererFailed = false
                                reloadNonce++
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = lang.pick("Reload saved file", "دوبارہ لوڈ کریں", "पुनः लोड करें")
                            )
                        }
                        IconButton(
                            onClick = { onToggleFullScreen(true) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("world_offline_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = lang.pick("Full screen", "فل اسکرین", "फ़ुल स्क्रीन")
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (!loadReady) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (rendererFailed || (bundleLookup == null && htmlPayload == null && archiveFile == null)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (rendererFailed) {
                                lang.pick("Offline viewer stopped responding.", "آف لائن ویور نے کام بند کر دیا۔", "ऑफ़लाइन व्यूअर ने काम करना बंद कर दिया।")
                            } else {
                                lang.pick("Saved file could not be opened.", "محفوظ فائل نہیں کھل سکی۔", "सेव की गई फ़ाइल खोली नहीं जा सकी।")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Button(onClick = {
                            rendererFailed = false
                            reloadNonce++
                        }) {
                            Text(lang.pick("Retry", "دوبارہ کوشش", "पुनः प्रयास"))
                        }
                    }
                }
            } else {
                val contentKey = "${item.id}_$reloadNonce"
                val activeBundle = bundleLookup
                androidx.compose.runtime.key(contentKey) {
                    val allowedDir = remember(context) {
                        File(context.applicationContext.filesDir, "world_offline").canonicalPath
                    }
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("world_offline_webview"),
                        factory = { ctx ->
                            val container = FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                            val wv = WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                if (isRunningOnEmulator()) {
                                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                                }
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    allowFileAccess = item.isWebArchive
                                    allowContentAccess = false
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    setSupportZoom(true)
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    cacheMode = if (activeBundle != null) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_NO_CACHE
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        safeBrowsingEnabled = false
                                    }
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val bundle = activeBundle ?: return super.shouldInterceptRequest(view, request)
                                        val reqUrl = request?.url?.toString().orEmpty()
                                        if (!reqUrl.startsWith("http://", ignoreCase = true) &&
                                            !reqUrl.startsWith("https://", ignoreCase = true)
                                        ) {
                                            return super.shouldInterceptRequest(view, request)
                                        }
                                        val isMain = request?.isForMainFrame == true
                                        val resolved = bundle.resolveAsset(reqUrl, isMainFrame = isMain)
                                        if (resolved != null) {
                                            val (file, asset) = resolved
                                            val stream = runCatching { FileInputStream(file) }.getOrNull()
                                            if (stream != null) {
                                                val encoding = if (WorldOfflineStorage.isTextMimeType(asset.mimeType)) "UTF-8" else null
                                                val headers = mapOf(
                                                    "Access-Control-Allow-Origin" to "*",
                                                    "Cache-Control" to "no-store"
                                                )
                                                return WebResourceResponse(
                                                    asset.mimeType,
                                                    encoding,
                                                    200,
                                                    "OK",
                                                    headers,
                                                    stream
                                                )
                                            }
                                        }
                                        if (!isMain) {
                                            return WebResourceResponse(
                                                "text/plain",
                                                "UTF-8",
                                                404,
                                                "Not Found",
                                                emptyMap(),
                                                ByteArrayInputStream(ByteArray(0))
                                            )
                                        }
                                        return null
                                    }

                                    private fun handleOfflineUrlOverride(uri: Uri?): Boolean {
                                        if (uri == null) return true
                                        val bundle = activeBundle
                                        if (bundle != null && (uri.scheme == "http" || uri.scheme == "https")) {
                                            val target = uri.toString()
                                            val inBundle = bundle.resolveAsset(target, isMainFrame = false) != null
                                            val sameAsEntry = target.substringBefore('#') == bundle.entryUrl.substringBefore('#')
                                            return !(inBundle || sameAsEntry)
                                        }
                                        if (uri.scheme == "file") {
                                            val canonical = runCatching {
                                                File(uri.path.orEmpty()).canonicalPath
                                            }.getOrNull()
                                            return canonical == null || !canonical.startsWith(allowedDir)
                                        }
                                        return uri.scheme != "about" && uri.scheme != "data"
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = handleOfflineUrlOverride(request?.url)

                                    @Deprecated("Deprecated in Java")
                                    @Suppress("DEPRECATION")
                                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                        val parsed = url?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                        return handleOfflineUrlOverride(parsed)
                                    }

                                    @RequiresApi(Build.VERSION_CODES.O)
                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        mainHandler.post { rendererFailed = true }
                                        return true
                                    }
                                }
                                val localFile = archiveFile
                                val html = htmlPayload
                                if (activeBundle != null) {
                                    loadUrl(activeBundle.entryUrl.ifBlank { item.sourceUrl.ifBlank { "https://offline.local/" } })
                                } else if (localFile != null) {
                                    loadUrl(Uri.fromFile(localFile).toString())
                                } else if (html != null) {
                                    loadDataWithBaseURL(
                                        item.sourceUrl.ifBlank { "https://offline.local/" },
                                        html,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                }
                            }
                            container.addView(wv)
                            container
                        },
                        onRelease = { container ->
                            for (i in 0 until container.childCount) {
                                val child = container.getChildAt(i) as? WebView ?: continue
                                runCatching {
                                    child.stopLoading()
                                    child.webChromeClient = null
                                    child.onPause()
                                    child.removeAllViews()
                                    child.destroy()
                                }
                            }
                            container.removeAllViews()
                        }
                    )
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
                        .testTag("world_offline_exit_fullscreen_button")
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
