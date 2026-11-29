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
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.formatDisplayDate
import com.example.world.OfflineItemType
import com.example.world.SavedWorldItem
import com.example.world.WorldOfflineStorage
import java.io.File
import java.util.Locale

enum class SavedLibraryFilter(val label: String) {
    ALL("All"),
    READING("Reading"),
    GAMES("Games")
}

@Composable
fun WorldSavedLibraryView(
    items: List<SavedWorldItem>,
    isLoading: Boolean,
    onOpenItem: (SavedWorldItem) -> Unit,
    onDeleteItem: (SavedWorldItem) -> Unit,
    onAddCustomReadingNote: (title: String, bodyText: String) -> Unit,
    onRestoreStarterPack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by rememberSaveable { mutableStateOf(SavedLibraryFilter.ALL) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<SavedWorldItem?>(null) }

    val readingCount = remember(items) { items.count { it.type == OfflineItemType.READING_PAGE } }
    val gamesCount = remember(items) { items.count { it.type == OfflineItemType.GAME } }
    val totalBytes = remember(items) { items.sumOf { it.sizeBytes } }

    val filteredItems = remember(items, activeFilter) {
        when (activeFilter) {
            SavedLibraryFilter.ALL -> items
            SavedLibraryFilter.READING -> items.filter { it.type == OfflineItemType.READING_PAGE }
            SavedLibraryFilter.GAMES -> items.filter { it.type == OfflineItemType.GAME }
        }
    }

    if (showAddNoteDialog) {
        AddOfflineReadingDialog(
            onDismiss = { showAddNoteDialog = false },
            onSave = { title, body ->
                showAddNoteDialog = false
                onAddCustomReadingNote(title, body)
            }
        )
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Remove Offline Copy?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${target.title}\" from your device's local World storage?") },
            confirmButton = {
                Button(
                    onClick = {
                        itemToDelete = null
                        onDeleteItem(target)
                    },
                    modifier = Modifier.testTag("world_saved_delete_confirm")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("world_saved_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "saved_storage_summary") {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved Offline on Device",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$readingCount reading pages • $gamesCount playable games • ${WorldOfflineStorage.formatFileSize(totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showAddNoteDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("world_saved_add_note_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Note", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = onRestoreStarterPack,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("world_saved_restore_starter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Starter Pack", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item(key = "saved_filter_tabs") {
            val filters = SavedLibraryFilter.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                filters.forEachIndexed { index, filter ->
                    val count = when (filter) {
                        SavedLibraryFilter.ALL -> items.size
                        SavedLibraryFilter.READING -> readingCount
                        SavedLibraryFilter.GAMES -> gamesCount
                    }
                    SegmentedButton(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = filters.size),
                        icon = {},
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("world_saved_tab_${filter.name.lowercase(Locale.ENGLISH)}")
                    ) {
                        Text(
                            text = "${filter.label} ($count)",
                            fontSize = 12.sp,
                            fontWeight = if (activeFilter == filter) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item(key = "saved_empty") {
                Card(
                    shape = RoundedCornerShape(18.dp),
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No offline items in this tab",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap the Save button while browsing World, add a reading note, or restore the Starter Pack.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items = filteredItems, key = { it.id }) { item ->
                SavedWorldItemCard(
                    item = item,
                    onOpen = { onOpenItem(item) },
                    onDelete = { itemToDelete = item }
                )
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
    val isGame = item.type == OfflineItemType.GAME
    val icon = if (isGame) Icons.Rounded.SportsEsports else Icons.AutoMirrored.Rounded.MenuBook
    val badgeColor = if (isGame) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeFg = if (isGame) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("world_saved_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = badgeColor) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.type.label} • ${WorldOfflineStorage.formatFileSize(item.sizeBytes)} • ${formatDisplayDate(item.savedAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                        contentDescription = "Delete saved item",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onOpen,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("world_saved_open_${item.id}")
            ) {
                Icon(
                    imageVector = if (isGame) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isGame) "Play Offline" else "Read Offline")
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
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var htmlPayload by remember(item.id) { mutableStateOf<String?>(null) }
    var archiveFile by remember(item.id) { mutableStateOf<File?>(null) }
    var loadReady by remember(item.id) { mutableStateOf(false) }
    var reloadNonce by remember(item.id) { mutableStateOf(0) }
    var rendererFailed by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        loadReady = false
        rendererFailed = false
        if (item.isWebArchive) {
            archiveFile = WorldOfflineStorage.resolveLocalArchiveFile(context, item)
            htmlPayload = null
        } else {
            htmlPayload = WorldOfflineStorage.readSavedHtml(context, item)
            archiveFile = null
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
                                contentDescription = "Back to Saved"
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
                                text = "Offline • ${item.type.label}",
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
                                contentDescription = "Reload offline item"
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
                                contentDescription = "Full screen"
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
            } else if (rendererFailed || (htmlPayload == null && archiveFile == null)) {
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
                            text = if (rendererFailed) "Offline viewer stopped responding." else "Saved offline file could not be opened.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Button(onClick = {
                            rendererFailed = false
                            reloadNonce++
                        }) {
                            Text("Retry")
                        }
                    }
                }
            } else {
                val contentKey = "${item.id}_$reloadNonce"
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
                                    allowFileAccess = item.isWebArchive
                                    allowContentAccess = false
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    setSupportZoom(true)
                                    cacheMode = WebSettings.LOAD_NO_CACHE
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        safeBrowsingEnabled = false
                                    }
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val uri = request?.url ?: return true
                                        if (uri.scheme == "file") {
                                            val canonical = runCatching {
                                                File(uri.path.orEmpty()).canonicalPath
                                            }.getOrNull()
                                            return canonical == null || !canonical.startsWith(allowedDir)
                                        }
                                        return uri.scheme != "about" && uri.scheme != "data"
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
                                if (localFile != null) {
                                    loadUrl(Uri.fromFile(localFile).toString())
                                } else if (html != null) {
                                    loadDataWithBaseURL(
                                        "https://offline.local/",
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

@Composable
fun SaveCurrentWorldPageDialog(
    initialTitle: String,
    currentUrl: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirmSave: (title: String, type: OfflineItemType) -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var selectedType by remember { mutableStateOf(OfflineItemType.READING_PAGE) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Save for Offline Use", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Save a local copy of $currentUrl on your device so you can open it without internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val types = OfflineItemType.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    types.forEachIndexed { idx, type ->
                        SegmentedButton(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = types.size),
                            icon = {},
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = type.label,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSave(title, selectedType) },
                enabled = !isSaving && title.isNotBlank(),
                modifier = Modifier.testTag("world_confirm_save_offline_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save to Device")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddOfflineReadingDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, bodyText: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Offline Reading Page", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("world_custom_note_title")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Article / Notes Content") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("world_custom_note_body")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, body) },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.testTag("world_custom_note_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
