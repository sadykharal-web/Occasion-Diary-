package com.example.world

import android.content.Context
import android.webkit.WebView
import com.example.ui.screens.WORLD_WEBSITE_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONTokener
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

object WorldOfflineStorage {
    private const val DIR_NAME = "world_offline"
    private const val INDEX_FILE_NAME = "index.json"
    private const val PREFS_NAME = "world_offline_prefs"
    private const val KEY_STARTER_SEEDED = "starter_seeded_v1"

    private fun storageDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun indexFile(context: Context): File = File(storageDir(context), INDEX_FILE_NAME)

    internal fun resolveSafeFile(context: Context, fileName: String): File? {
        val cleanName = fileName.trim().substringAfterLast('/').substringAfterLast('\\')
        if (cleanName.isBlank()) return null
        val dir = storageDir(context).canonicalFile
        val target = File(dir, cleanName).canonicalFile
        return if (target.parentFile == dir) target else null
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "${(safe + 512L) / 1024L} KB"
            else -> String.format(Locale.ENGLISH, "%.1f MB", safe / (1024.0 * 1024.0))
        }
    }

    suspend fun loadOrSeedSavedItems(context: Context): List<SavedWorldItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alreadySeeded = prefs.getBoolean(KEY_STARTER_SEEDED, false)
        if (!alreadySeeded) {
            seedStarterItemsInternal(appContext, overwriteExisting = false)
            prefs.edit().putBoolean(KEY_STARTER_SEEDED, true).apply()
        }
        readIndexInternal(appContext)
    }

    suspend fun restoreStarterPack(context: Context): List<SavedWorldItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        seedStarterItemsInternal(appContext, overwriteExisting = true)
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_STARTER_SEEDED, true)
            .apply()
        readIndexInternal(appContext)
    }

    suspend fun saveCustomReadingPage(
        context: Context,
        title: String,
        bodyText: String
    ): Result<SavedWorldItem> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim().ifEmpty { "Saved Reading Note" }.take(100)
            val cleanBody = bodyText.trim()
            require(cleanBody.isNotEmpty()) { "Please enter text to save for offline reading." }

            val id = "read_${UUID.randomUUID().toString().take(8)}"
            val fileName = "$id.html"
            val html = WorldOfflineStarterContent.wrapCustomArticleHtml(cleanTitle, cleanBody)
            val file = resolveSafeFile(context, fileName)
                ?: error("Unable to resolve local storage path.")
            file.writeText(html, Charsets.UTF_8)

            val summary = cleanBody.replace(Regex("\\s+"), " ").take(120)
            val newItem = SavedWorldItem(
                id = id,
                title = cleanTitle,
                sourceUrl = "local://reading/$id",
                type = OfflineItemType.READING_PAGE,
                fileName = fileName,
                summary = summary,
                savedAtMillis = System.currentTimeMillis(),
                sizeBytes = file.length(),
                isStarterPack = false
            )
            upsertIndexItemInternal(context, newItem)
            newItem
        }
    }

    suspend fun saveWebViewOffline(
        context: Context,
        webView: WebView,
        title: String,
        sourceUrl: String,
        type: OfflineItemType
    ): Result<SavedWorldItem> {
        val appContext = context.applicationContext
        val cleanTitle = title.trim().ifEmpty {
            sourceUrl.removePrefix("https://").removePrefix("http://").take(60).ifEmpty { "Saved Page" }
        }.take(100)
        val cleanUrl = sourceUrl.trim().ifEmpty { WORLD_WEBSITE_URL }
        val id = "${if (type == OfflineItemType.GAME) "game" else "page"}_${UUID.randomUUID().toString().take(8)}"

        val mhtFileName = "$id.mht"
        val mhtFile = withContext(Dispatchers.IO) { resolveSafeFile(appContext, mhtFileName) }
        val archivePath = if (mhtFile != null) {
            captureWebArchivePath(webView, mhtFile.absolutePath)
        } else {
            null
        }

        if (archivePath != null && mhtFile != null && mhtFile.exists() && mhtFile.length() > 0L) {
            val savedItem = SavedWorldItem(
                id = id,
                title = cleanTitle,
                sourceUrl = cleanUrl,
                type = type,
                fileName = mhtFileName,
                summary = "Saved from $cleanUrl for offline access",
                savedAtMillis = System.currentTimeMillis(),
                sizeBytes = mhtFile.length(),
                isStarterPack = false
            )
            withContext(Dispatchers.IO) { upsertIndexItemInternal(appContext, savedItem) }
            return Result.success(savedItem)
        }

        // Fallback: capture live HTML DOM directly when saveWebArchive is unavailable on a page.
        val htmlText = captureDomHtml(webView)
        if (htmlText.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Page is still loading or empty; try again once loaded."))
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val htmlFileName = "$id.html"
                val htmlFile = resolveSafeFile(appContext, htmlFileName)
                    ?: error("Unable to resolve local storage path.")
                htmlFile.writeText(htmlText, Charsets.UTF_8)
                val savedItem = SavedWorldItem(
                    id = id,
                    title = cleanTitle,
                    sourceUrl = cleanUrl,
                    type = type,
                    fileName = htmlFileName,
                    summary = "Saved offline copy of $cleanUrl",
                    savedAtMillis = System.currentTimeMillis(),
                    sizeBytes = htmlFile.length(),
                    isStarterPack = false
                )
                upsertIndexItemInternal(appContext, savedItem)
                savedItem
            }
        }
    }

    suspend fun readSavedHtml(context: Context, item: SavedWorldItem): String? = withContext(Dispatchers.IO) {
        val file = resolveSafeFile(context, item.fileName) ?: return@withContext null
        if (!file.exists()) return@withContext null
        runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    fun resolveLocalArchiveFile(context: Context, item: SavedWorldItem): File? {
        val file = resolveSafeFile(context, item.fileName) ?: return null
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun deleteSavedItem(context: Context, id: String): List<SavedWorldItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val current = readIndexInternal(appContext)
        val removed = current.firstOrNull { it.id == id }
        if (removed != null) {
            resolveSafeFile(appContext, removed.fileName)?.let { file ->
                if (file.exists()) file.delete()
            }
        }
        val remaining = current.filterNot { it.id == id }
        writeIndexInternal(appContext, remaining)
        remaining
    }

    private fun seedStarterItemsInternal(context: Context, overwriteExisting: Boolean) {
        val existing = readIndexInternal(context).toMutableList()
        val now = System.currentTimeMillis()
        WorldOfflineStarterContent.templates().forEachIndexed { idx, template ->
            val file = resolveSafeFile(context, template.fileName) ?: return@forEachIndexed
            val hasEntry = existing.any { it.id == template.id }
            if (!hasEntry || overwriteExisting) {
                if (!file.exists() || overwriteExisting) {
                    file.writeText(template.htmlContent, Charsets.UTF_8)
                }
                val item = SavedWorldItem(
                    id = template.id,
                    title = template.title,
                    sourceUrl = "local://${template.type.wireValue.lowercase(Locale.ENGLISH)}/${template.id}",
                    type = template.type,
                    fileName = template.fileName,
                    summary = template.summary,
                    savedAtMillis = now - (idx * 60_000L),
                    sizeBytes = file.length(),
                    isStarterPack = true
                )
                existing.removeAll { it.id == template.id }
                existing.add(item)
            }
        }
        writeIndexInternal(context, existing)
    }

    private fun upsertIndexItemInternal(context: Context, item: SavedWorldItem) {
        val current = readIndexInternal(context).toMutableList()
        current.removeAll { it.id == item.id }
        current.add(0, item)
        writeIndexInternal(context, current)
    }

    private fun readIndexInternal(context: Context): List<SavedWorldItem> {
        val file = indexFile(context)
        if (!file.exists()) return emptyList()
        val parsed = runCatching {
            SavedWorldItem.listFromJsonString(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
        return parsed.filter { item ->
            val localFile = resolveSafeFile(context, item.fileName)
            localFile != null && localFile.exists()
        }.sortedByDescending { it.savedAtMillis }
    }

    private fun writeIndexInternal(context: Context, items: List<SavedWorldItem>) {
        indexFile(context).writeText(SavedWorldItem.listToJsonString(items), Charsets.UTF_8)
    }

    private suspend fun captureWebArchivePath(
        webView: WebView,
        targetPath: String
    ): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            webView.saveWebArchive(targetPath, false) { savedPath ->
                if (cont.isActive) cont.resume(savedPath)
            }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    private suspend fun captureDomHtml(webView: WebView): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            webView.evaluateJavascript(
                "(function(){return '<!DOCTYPE html>'+document.documentElement.outerHTML;})();"
            ) { rawJson ->
                val decoded = runCatching {
                    if (rawJson.isNullOrBlank() || rawJson == "null") null
                    else JSONTokener(rawJson).nextValue() as? String
                }.getOrNull()
                if (cont.isActive) cont.resume(decoded)
            }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }
}
