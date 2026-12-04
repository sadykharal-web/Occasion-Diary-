package com.example.world

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import com.example.ui.screens.WORLD_WEBSITE_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Collections
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

data class LocalBundleAsset(
    val relativePath: String,
    val mimeType: String
)

class OfflineBundleLookup(
    val bundleDir: File,
    val entryUrl: String,
    private val exactMap: Map<String, LocalBundleAsset>,
    private val noQueryMap: Map<String, LocalBundleAsset>
) {
    private val canonicalDirPath: String = bundleDir.canonicalPath

    fun resolveAsset(requestUrl: String, isMainFrame: Boolean): Pair<File, LocalBundleAsset>? {
        val cleanUrl = requestUrl.substringBefore('#')
        val matched = exactMap[cleanUrl]
            ?: noQueryMap[cleanUrl.substringBefore('?')]
            ?: if (isMainFrame) LocalBundleAsset("entry.html", "text/html") else null
        if (matched == null) return null

        val target = File(bundleDir, matched.relativePath).canonicalFile
        if (!target.path.startsWith(canonicalDirPath) || !target.exists() || !target.isFile) {
            return null
        }
        return target to matched
    }
}

private data class WebPageSnapshot(
    val url: String,
    val baseUrl: String,
    val title: String,
    val outerHtml: String,
    val resources: List<String>
)

private data class DownloadedBytes(
    val bytes: ByteArray,
    val mimeType: String,
    val finalUrl: String
)

object WorldOfflineStorage {
    private const val DIR_NAME = "world_offline"
    private const val INDEX_FILE_NAME = "index.json"
    private const val PREFS_NAME = "world_offline_prefs"
    private const val KEY_STARTER_PURGED = "starter_purged_v2"
    private const val ENTRY_FILE_NAME = "entry.html"
    private const val MANIFEST_FILE_NAME = "manifest.json"
    private const val MAX_BUNDLE_FILES = 180
    private const val MAX_ASSET_BYTES = 10 * 1024 * 1024L
    private const val MAX_BUNDLE_BYTES = 40 * 1024 * 1024L
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000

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

    suspend fun loadSavedItems(context: Context): List<SavedWorldItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        purgeLegacyStarterItemsIfNeeded(appContext)
        readIndexInternal(appContext)
    }

    suspend fun saveWebViewOffline(
        context: Context,
        webView: WebView,
        title: String,
        sourceUrl: String
    ): Result<SavedWorldItem> {
        val appContext = context.applicationContext
        val snapshot = capturePageSnapshot(webView)
        val userAgent = runCatching { webView.settings.userAgentString }.getOrNull()

        val effectiveUrl = snapshot?.url?.takeIf { it.startsWith("http") }
            ?: sourceUrl.trim().ifEmpty { WORLD_WEBSITE_URL }
        val baseUrl = snapshot?.baseUrl?.takeIf { it.startsWith("http") } ?: effectiveUrl
        val cleanTitle = title.trim()
            .ifEmpty { snapshot?.title?.trim().orEmpty() }
            .ifEmpty {
                effectiveUrl.removePrefix("https://").removePrefix("http://").take(60).ifEmpty { "Saved Page" }
            }
            .take(100)

        val fallbackDomHtml = snapshot?.outerHtml?.takeIf { it.isNotBlank() } ?: captureDomHtml(webView)
        if (fallbackDomHtml.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Page is still loading or empty; try again once loaded."))
        }

        val id = "page_${UUID.randomUUID().toString().take(8)}"

        return withContext(Dispatchers.IO) {
            runCatching {
                val bundleDir = resolveSafeFile(appContext, id)
                    ?: error("Unable to resolve local storage path.")
                if (!bundleDir.exists()) bundleDir.mkdirs()
                val assetsDir = File(bundleDir, "assets").apply { if (!exists()) mkdirs() }

                val directMain = fetchUrlBytes(
                    targetUrl = effectiveUrl,
                    userAgent = userAgent,
                    referer = effectiveUrl
                )
                val directHtml = directMain?.let { res ->
                    if (res.mimeType.contains("html", ignoreCase = true)) {
                        String(res.bytes, Charsets.UTF_8)
                    } else null
                }?.takeIf { !looksLikeChallengeOrErrorHtml(it) }

                val chosenRawHtml = directHtml ?: fallbackDomHtml
                val entryHtmlFile = File(bundleDir, ENTRY_FILE_NAME)
                val cleanedHtml = stripBlockingCspMeta(chosenRawHtml)
                entryHtmlFile.writeText(cleanedHtml, Charsets.UTF_8)

                val totalBytes = AtomicLong(entryHtmlFile.length())
                val fileCount = AtomicInteger(1)
                val urlToAsset = ConcurrentHashMap<String, LocalBundleAsset>()

                val entryAsset = LocalBundleAsset(ENTRY_FILE_NAME, "text/html")
                urlToAsset[effectiveUrl.substringBefore('#')] = entryAsset
                if (sourceUrl.startsWith("http")) {
                    urlToAsset[sourceUrl.trim().substringBefore('#')] = entryAsset
                }
                if (directMain != null && directMain.finalUrl.startsWith("http")) {
                    urlToAsset[directMain.finalUrl.substringBefore('#')] = entryAsset
                }

                val pageOrigin = runCatching {
                    val u = URI(baseUrl)
                    "${u.scheme}://${u.authority}"
                }.getOrDefault("")

                val initialQueue = LinkedHashSet<String>()
                snapshot?.resources?.forEach { raw ->
                    resolveHttpUrl(baseUrl, raw)?.let { initialQueue.add(it) }
                }
                extractHtmlAssetUrls(cleanedHtml, baseUrl).forEach { initialQueue.add(it) }
                if (chosenRawHtml != fallbackDomHtml) {
                    extractHtmlAssetUrls(fallbackDomHtml, baseUrl).forEach { initialQueue.add(it) }
                }

                val visitedUrls: MutableSet<String> =
                    Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
                urlToAsset.keys.forEach { visitedUrls.add(it) }

                val semaphore = Semaphore(6)
                var currentWave = initialQueue.filter { visitedUrls.add(it) }

                // Up to 3 BFS waves so HTML -> iframe HTML / CSS / JS -> nested sprites/audio/fonts all download.
                for (wave in 0 until 3) {
                    if (currentWave.isEmpty() || fileCount.get() >= MAX_BUNDLE_FILES || totalBytes.get() >= MAX_BUNDLE_BYTES) {
                        break
                    }
                    val nextWave: MutableSet<String> =
                        Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())

                    coroutineScope {
                        currentWave.map { assetUrl ->
                            async {
                                if (fileCount.get() >= MAX_BUNDLE_FILES || totalBytes.get() >= MAX_BUNDLE_BYTES) {
                                    return@async
                                }
                                semaphore.withPermit {
                                    if (fileCount.get() >= MAX_BUNDLE_FILES || totalBytes.get() >= MAX_BUNDLE_BYTES) {
                                        return@withPermit
                                    }
                                    val fetched = fetchUrlBytes(
                                        targetUrl = assetUrl,
                                        userAgent = userAgent,
                                        referer = baseUrl
                                    ) ?: return@withPermit

                                    val mime = fetched.mimeType
                                    val size = fetched.bytes.size.toLong()
                                    if (size <= 0L || size > MAX_ASSET_BYTES) return@withPermit
                                    if (mime.contains("html", ignoreCase = true) &&
                                        looksLikeChallengeOrErrorHtml(String(fetched.bytes, Charsets.UTF_8))
                                    ) {
                                        return@withPermit
                                    }
                                    if (totalBytes.get() + size > MAX_BUNDLE_BYTES) return@withPermit
                                    if (fileCount.incrementAndGet() > MAX_BUNDLE_FILES) return@withPermit

                                    val localName = buildSafeAssetFileName(assetUrl, mime)
                                    val targetFile = File(assetsDir, localName)
                                    val finalBytes = if (mime.contains("html", ignoreCase = true)) {
                                        stripBlockingCspMeta(String(fetched.bytes, Charsets.UTF_8)).toByteArray(Charsets.UTF_8)
                                    } else {
                                        fetched.bytes
                                    }
                                    targetFile.writeBytes(finalBytes)
                                    totalBytes.addAndGet(targetFile.length())

                                    val entry = LocalBundleAsset("assets/$localName", mime)
                                    urlToAsset[assetUrl] = entry
                                    val cleanFinal = fetched.finalUrl.substringBefore('#')
                                    if (cleanFinal.startsWith("http")) {
                                        urlToAsset[cleanFinal] = entry
                                    }

                                    when {
                                        mime.contains("css", ignoreCase = true) -> {
                                            val cssText = String(finalBytes, Charsets.UTF_8)
                                            extractCssAssetUrls(cssText, assetUrl).forEach { nested ->
                                                if (!visitedUrls.contains(nested)) nextWave.add(nested)
                                            }
                                        }
                                        mime.contains("html", ignoreCase = true) -> {
                                            val subHtml = String(finalBytes, Charsets.UTF_8)
                                            extractHtmlAssetUrls(subHtml, assetUrl).forEach { nested ->
                                                if (!visitedUrls.contains(nested)) nextWave.add(nested)
                                            }
                                        }
                                        isJavaScriptMime(mime) && (pageOrigin.isEmpty() || assetUrl.startsWith(pageOrigin, ignoreCase = true)) -> {
                                            if (finalBytes.size <= 1_500_000) {
                                                val jsText = String(finalBytes, Charsets.UTF_8)
                                                extractScriptAssetUrls(jsText, assetUrl, baseUrl).forEach { nested ->
                                                    if (!visitedUrls.contains(nested)) nextWave.add(nested)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }.awaitAll()
                    }

                    currentWave = nextWave.filter { visitedUrls.add(it) }
                }

                writeBundleManifest(bundleDir, effectiveUrl, urlToAsset)

                val savedItem = SavedWorldItem(
                    id = id,
                    title = cleanTitle,
                    sourceUrl = effectiveUrl,
                    fileName = id,
                    savedAtMillis = System.currentTimeMillis(),
                    sizeBytes = totalBytes.get(),
                    isBundle = true
                )
                upsertIndexItemInternal(appContext, savedItem)
                savedItem
            }
        }
    }

    suspend fun loadBundleLookup(context: Context, item: SavedWorldItem): OfflineBundleLookup? =
        withContext(Dispatchers.IO) {
            if (!item.isBundle) return@withContext null
            val bundleDir = resolveSafeFile(context, item.fileName) ?: return@withContext null
            if (!bundleDir.exists() || !bundleDir.isDirectory) return@withContext null
            val manifestFile = File(bundleDir, MANIFEST_FILE_NAME)
            val entryFile = File(bundleDir, ENTRY_FILE_NAME)
            if (!entryFile.exists()) return@withContext null

            val exactMap = LinkedHashMap<String, LocalBundleAsset>()
            val noQueryMap = LinkedHashMap<String, LocalBundleAsset>()
            var entryUrl = item.sourceUrl

            if (manifestFile.exists()) {
                runCatching {
                    val root = JSONObject(manifestFile.readText(Charsets.UTF_8))
                    entryUrl = root.optString("entryUrl").ifBlank { item.sourceUrl }
                    val assetsObj = root.optJSONObject("assets") ?: JSONObject()
                    val keys = assetsObj.keys()
                    while (keys.hasNext()) {
                        val url = keys.next()
                        val itemObj = assetsObj.optJSONObject(url) ?: continue
                        val path = itemObj.optString("path").trim()
                        val mime = itemObj.optString("mime").trim().ifEmpty { "application/octet-stream" }
                        if (path.isNotEmpty()) {
                            val asset = LocalBundleAsset(path, mime)
                            val clean = url.substringBefore('#')
                            exactMap[clean] = asset
                            val noQuery = clean.substringBefore('?')
                            if (!noQueryMap.containsKey(noQuery)) {
                                noQueryMap[noQuery] = asset
                            }
                        }
                    }
                }
            }

            if (entryUrl.isNotBlank()) {
                val entryAsset = LocalBundleAsset(ENTRY_FILE_NAME, "text/html")
                val cleanEntry = entryUrl.substringBefore('#')
                if (!exactMap.containsKey(cleanEntry)) {
                    exactMap[cleanEntry] = entryAsset
                }
                val noQueryEntry = cleanEntry.substringBefore('?')
                if (!noQueryMap.containsKey(noQueryEntry)) {
                    noQueryMap[noQueryEntry] = entryAsset
                }
            }

            OfflineBundleLookup(
                bundleDir = bundleDir,
                entryUrl = entryUrl,
                exactMap = exactMap,
                noQueryMap = noQueryMap
            )
        }

    suspend fun readSavedHtml(context: Context, item: SavedWorldItem): String? = withContext(Dispatchers.IO) {
        val file = resolveSafeFile(context, item.fileName) ?: return@withContext null
        val target = if (item.isBundle) File(file, ENTRY_FILE_NAME) else file
        if (!target.exists() || !target.isFile) return@withContext null
        runCatching { target.readText(Charsets.UTF_8) }.getOrNull()
    }

    fun resolveLocalArchiveFile(context: Context, item: SavedWorldItem): File? {
        val file = resolveSafeFile(context, item.fileName) ?: return null
        return file.takeIf { it.exists() && it.isFile && it.length() > 0L }
    }

    suspend fun deleteSavedItem(context: Context, id: String): List<SavedWorldItem> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val current = readIndexInternal(appContext)
        val removed = current.firstOrNull { it.id == id }
        if (removed != null) {
            resolveSafeFile(appContext, removed.fileName)?.let { target ->
                if (target.exists()) {
                    if (target.isDirectory) {
                        target.deleteRecursively()
                    } else {
                        target.delete()
                    }
                }
            }
        }
        val remaining = current.filterNot { it.id == id }
        writeIndexInternal(appContext, remaining)
        remaining
    }

    internal fun extractHtmlAssetUrls(html: String, baseUrl: String): List<String> {
        val results = LinkedHashSet<String>()
        val attrRegex = Regex(
            """(?:src|href|poster|data-src|data)\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        attrRegex.findAll(html).forEach { match ->
            val raw = match.groupValues[1].trim()
            if (isCandidateAssetRef(raw)) {
                resolveHttpUrl(baseUrl, raw)?.let { results.add(it) }
            }
        }
        val srcsetRegex = Regex("""srcset\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        srcsetRegex.findAll(html).forEach { match ->
            match.groupValues[1].split(',').forEach { candidate ->
                val raw = candidate.trim().substringBefore(' ').trim()
                if (isCandidateAssetRef(raw)) {
                    resolveHttpUrl(baseUrl, raw)?.let { results.add(it) }
                }
            }
        }
        extractCssAssetUrls(html, baseUrl).forEach { results.add(it) }
        return results.toList()
    }

    internal fun extractCssAssetUrls(css: String, cssBaseUrl: String): List<String> {
        val results = LinkedHashSet<String>()
        val urlFuncRegex = Regex("""url\(\s*["']?([^"')]+?)["']?\s*\)""", RegexOption.IGNORE_CASE)
        urlFuncRegex.findAll(css).forEach { match ->
            val raw = match.groupValues[1].trim()
            if (isCandidateAssetRef(raw)) {
                resolveHttpUrl(cssBaseUrl, raw)?.let { results.add(it) }
            }
        }
        val importRegex = Regex("""@import\s+["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        importRegex.findAll(css).forEach { match ->
            val raw = match.groupValues[1].trim()
            if (isCandidateAssetRef(raw)) {
                resolveHttpUrl(cssBaseUrl, raw)?.let { results.add(it) }
            }
        }
        return results.toList()
    }

    internal fun extractScriptAssetUrls(
        script: String,
        scriptUrl: String,
        pageBaseUrl: String
    ): List<String> {
        val results = LinkedHashSet<String>()
        val assetPathRegex = Regex(
            """["']([^"'\s<>\\${'$'}]{1,220}\.(?:json|js|mjs|css|png|jpe?g|gif|webp|svg|ico|mp3|wav|ogg|m4a|woff2?|ttf|otf|wasm|bin|dat|xml|csv|txt)(?:\?[^"'\s<>]*)?)["']""",
            RegexOption.IGNORE_CASE
        )
        assetPathRegex.findAll(script).forEach { match ->
            val raw = match.groupValues[1].trim()
            if (raw.contains('{') || raw.contains('}') || !isCandidateAssetRef(raw)) return@forEach
            resolveHttpUrl(pageBaseUrl, raw)?.let { results.add(it) }
            if (scriptUrl != pageBaseUrl) {
                resolveHttpUrl(scriptUrl, raw)?.let { results.add(it) }
            }
        }
        return results.toList()
    }

    internal fun resolveHttpUrl(baseUrl: String, rawRef: String): String? {
        val ref = rawRef.trim()
        if (ref.isEmpty() ||
            ref.startsWith("data:", ignoreCase = true) ||
            ref.startsWith("blob:", ignoreCase = true) ||
            ref.startsWith("javascript:", ignoreCase = true) ||
            ref.startsWith("mailto:", ignoreCase = true) ||
            ref.startsWith("#")
        ) {
            return null
        }
        return runCatching {
            val resolved = URI(baseUrl).resolve(ref).toString().substringBefore('#')
            if (resolved.startsWith("http://", ignoreCase = true) ||
                resolved.startsWith("https://", ignoreCase = true)
            ) {
                resolved
            } else {
                null
            }
        }.getOrNull()
    }

    internal fun mimeTypeForUrlOrHeader(url: String, contentTypeHeader: String?): String {
        val cleanPath = url.substringBefore('#').substringBefore('?').lowercase(Locale.ENGLISH)
        val byExtension = when {
            cleanPath.endsWith(".html") || cleanPath.endsWith(".htm") -> "text/html"
            cleanPath.endsWith(".js") || cleanPath.endsWith(".mjs") -> "application/javascript"
            cleanPath.endsWith(".css") -> "text/css"
            cleanPath.endsWith(".json") -> "application/json"
            cleanPath.endsWith(".svg") -> "image/svg+xml"
            cleanPath.endsWith(".png") -> "image/png"
            cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg") -> "image/jpeg"
            cleanPath.endsWith(".webp") -> "image/webp"
            cleanPath.endsWith(".gif") -> "image/gif"
            cleanPath.endsWith(".ico") -> "image/x-icon"
            cleanPath.endsWith(".mp3") -> "audio/mpeg"
            cleanPath.endsWith(".wav") -> "audio/wav"
            cleanPath.endsWith(".ogg") -> "audio/ogg"
            cleanPath.endsWith(".m4a") -> "audio/mp4"
            cleanPath.endsWith(".mp4") -> "video/mp4"
            cleanPath.endsWith(".webm") -> "video/webm"
            cleanPath.endsWith(".woff2") -> "font/woff2"
            cleanPath.endsWith(".woff") -> "font/woff"
            cleanPath.endsWith(".ttf") -> "font/ttf"
            cleanPath.endsWith(".otf") -> "font/otf"
            cleanPath.endsWith(".wasm") -> "application/wasm"
            cleanPath.endsWith(".xml") -> "application/xml"
            cleanPath.endsWith(".csv") -> "text/csv"
            cleanPath.endsWith(".txt") -> "text/plain"
            else -> null
        }
        val headerMime = contentTypeHeader?.substringBefore(';')?.trim()?.lowercase(Locale.ENGLISH)
            ?.takeIf { it.isNotEmpty() }
        if (byExtension != null && (headerMime == null || headerMime == "application/octet-stream" || headerMime == "text/plain")) {
            return byExtension
        }
        return headerMime ?: byExtension ?: "application/octet-stream"
    }

    internal fun isTextMimeType(mimeType: String): Boolean {
        val lower = mimeType.lowercase(Locale.ENGLISH)
        return lower.startsWith("text/") ||
            lower.contains("javascript") ||
            lower.contains("json") ||
            lower.contains("xml") ||
            lower == "image/svg+xml"
    }

    private fun isJavaScriptMime(mimeType: String): Boolean =
        mimeType.lowercase(Locale.ENGLISH).contains("javascript")

    private fun isCandidateAssetRef(raw: String): Boolean {
        if (raw.isBlank()) return false
        val lower = raw.lowercase(Locale.ENGLISH)
        return !lower.startsWith("data:") &&
            !lower.startsWith("blob:") &&
            !lower.startsWith("javascript:") &&
            !lower.startsWith("mailto:") &&
            !lower.startsWith("tel:") &&
            !lower.startsWith("#")
    }

    private fun looksLikeChallengeOrErrorHtml(html: String): Boolean {
        val trimmed = html.trim()
        if (trimmed.length < 100) return true
        return trimmed.contains("/aes.js", ignoreCase = true) ||
            trimmed.contains("document.cookie=\"__test=", ignoreCase = true) ||
            trimmed.contains("502 Bad Gateway", ignoreCase = true) ||
            trimmed.contains("503 Service Unavailable", ignoreCase = true) ||
            trimmed.contains("504 Gateway Time-out", ignoreCase = true)
    }

    private fun stripBlockingCspMeta(html: String): String {
        return html.replace(
            Regex("""<meta[^>]*http-equiv\s*=\s*["']Content-Security-Policy["'][^>]*>""", RegexOption.IGNORE_CASE),
            ""
        )
    }

    private fun buildSafeAssetFileName(url: String, mimeType: String): String {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray(Charsets.UTF_8))
            .take(10)
            .joinToString("") { "%02x".format(it) }
        val ext = extensionForMimeOrUrl(url, mimeType)
        return "${hash}$ext"
    }

    private fun extensionForMimeOrUrl(url: String, mimeType: String): String {
        val path = url.substringBefore('#').substringBefore('?').lowercase(Locale.ENGLISH)
        val dotExt = path.substringAfterLast('/', "").substringAfterLast('.', "")
            .takeIf { it.length in 1..6 && it.all { ch -> ch.isLetterOrDigit() } }
        if (dotExt != null) return ".$dotExt"
        return when (mimeType.lowercase(Locale.ENGLISH)) {
            "text/html" -> ".html"
            "application/javascript", "text/javascript" -> ".js"
            "text/css" -> ".css"
            "application/json" -> ".json"
            "image/png" -> ".png"
            "image/jpeg" -> ".jpg"
            "image/webp" -> ".webp"
            "image/gif" -> ".gif"
            "image/svg+xml" -> ".svg"
            "audio/mpeg" -> ".mp3"
            "audio/wav" -> ".wav"
            "audio/ogg" -> ".ogg"
            "font/woff2" -> ".woff2"
            "font/woff" -> ".woff"
            "font/ttf" -> ".ttf"
            "application/wasm" -> ".wasm"
            else -> ".bin"
        }
    }

    private fun writeBundleManifest(
        bundleDir: File,
        entryUrl: String,
        urlToAsset: Map<String, LocalBundleAsset>
    ) {
        val assetsObj = JSONObject()
        urlToAsset.forEach { (url, asset) ->
            assetsObj.put(
                url,
                JSONObject().apply {
                    put("path", asset.relativePath)
                    put("mime", asset.mimeType)
                }
            )
        }
        val root = JSONObject().apply {
            put("entryUrl", entryUrl)
            put("assets", assetsObj)
        }
        File(bundleDir, MANIFEST_FILE_NAME).writeText(root.toString(), Charsets.UTF_8)
    }

    private fun fetchUrlBytes(
        targetUrl: String,
        userAgent: String?,
        referer: String?
    ): DownloadedBytes? {
        var currentUrl = targetUrl
        repeat(4) {
            val conn = (URL(currentUrl).openConnection() as? HttpURLConnection) ?: return null
            try {
                conn.instanceFollowRedirects = false
                conn.connectTimeout = CONNECT_TIMEOUT_MS
                conn.readTimeout = READ_TIMEOUT_MS
                conn.requestMethod = "GET"
                if (!userAgent.isNullOrBlank()) {
                    conn.setRequestProperty("User-Agent", userAgent)
                }
                if (!referer.isNullOrBlank()) {
                    conn.setRequestProperty("Referer", referer)
                }
                runCatching { CookieManager.getInstance().getCookie(currentUrl) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { cookie -> conn.setRequestProperty("Cookie", cookie) }

                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim() ?: return null
                    currentUrl = resolveHttpUrl(currentUrl, location) ?: return null
                    return@repeat
                }
                if (code !in 200..299) {
                    return null
                }

                val mime = mimeTypeForUrlOrHeader(currentUrl, conn.contentType)
                val bytes = conn.inputStream.use { input ->
                    val buffer = ByteArray(8192)
                    val out = ByteArrayOutputStream()
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_ASSET_BYTES) return null
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
                return DownloadedBytes(bytes = bytes, mimeType = mime, finalUrl = currentUrl)
            } catch (_: Throwable) {
                return null
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private fun purgeLegacyStarterItemsIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_STARTER_PURGED, false)) return

        val file = indexFile(context)
        if (file.exists()) {
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
            if (raw.isNotBlank()) {
                runCatching {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        if (obj.optBoolean("isStarterPack", false) || id.startsWith("starter_")) {
                            val fname = obj.optString("fileName")
                            resolveSafeFile(context, fname)?.let { f ->
                                if (f.exists()) f.delete()
                            }
                        }
                    }
                }
            }
            val cleaned = readIndexInternal(context)
            writeIndexInternal(context, cleaned)
        }
        storageDir(context).listFiles()?.forEach { child ->
            if (child.isFile && child.name.startsWith("starter_")) {
                child.delete()
            }
        }
        prefs.edit().putBoolean(KEY_STARTER_PURGED, true).apply()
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
            val localTarget = resolveSafeFile(context, item.fileName) ?: return@filter false
            if (item.isBundle) {
                localTarget.isDirectory && File(localTarget, ENTRY_FILE_NAME).exists()
            } else {
                localTarget.isFile && localTarget.exists()
            }
        }.sortedByDescending { it.savedAtMillis }
    }

    private fun writeIndexInternal(context: Context, items: List<SavedWorldItem>) {
        indexFile(context).writeText(SavedWorldItem.listToJsonString(items), Charsets.UTF_8)
    }

    private suspend fun capturePageSnapshot(webView: WebView): WebPageSnapshot? =
        suspendCancellableCoroutine { cont ->
            val js = """
                (function() {
                  try {
                    var base = document.baseURI || window.location.href || '';
                    var seen = Object.create(null);
                    var list = [];
                    function add(raw) {
                      if (!raw || typeof raw !== 'string') return;
                      var t = raw.trim();
                      if (!t || t.indexOf('data:') === 0 || t.indexOf('blob:') === 0 || t.indexOf('javascript:') === 0) return;
                      try {
                        var abs = new URL(t, base).href.split('#')[0];
                        if ((abs.indexOf('http://') === 0 || abs.indexOf('https://') === 0) && !seen[abs]) {
                          seen[abs] = true;
                          list.push(abs);
                        }
                      } catch (e) {}
                    }
                    if (window.performance && performance.getEntriesByType) {
                      var entries = performance.getEntriesByType('resource') || [];
                      for (var i = 0; i < entries.length; i++) add(entries[i].name);
                    }
                    var els = document.querySelectorAll('script[src],link[href],img[src],audio[src],video[src],source[src],iframe[src],embed[src],object[data]');
                    for (var j = 0; j < els.length; j++) {
                      var el = els[j];
                      add(el.getAttribute('src') || el.getAttribute('href') || el.getAttribute('data'));
                      var srcset = el.getAttribute('srcset');
                      if (srcset) {
                        var parts = srcset.split(',');
                        for (var k = 0; k < parts.length; k++) {
                          add(parts[k].trim().split(/\s+/)[0]);
                        }
                      }
                    }
                    return JSON.stringify({
                      url: window.location.href || '',
                      baseUrl: base,
                      title: document.title || '',
                      outerHtml: '<!DOCTYPE html>' + document.documentElement.outerHTML,
                      resources: list
                    });
                  } catch (e) {
                    return null;
                  }
                })();
            """.trimIndent()
            runCatching {
                webView.evaluateJavascript(js) { rawJson ->
                    val parsed = runCatching {
                        if (rawJson.isNullOrBlank() || rawJson == "null") null
                        else {
                            val jsonStr = JSONTokener(rawJson).nextValue() as? String ?: return@runCatching null
                            val obj = JSONObject(jsonStr)
                            val resArr = obj.optJSONArray("resources") ?: JSONArray()
                            val resList = buildList {
                                for (i in 0 until resArr.length()) {
                                    val v = resArr.optString(i)
                                    if (v.isNotBlank()) add(v)
                                }
                            }
                            WebPageSnapshot(
                                url = obj.optString("url"),
                                baseUrl = obj.optString("baseUrl"),
                                title = obj.optString("title"),
                                outerHtml = obj.optString("outerHtml"),
                                resources = resList
                            )
                        }
                    }.getOrNull()
                    if (cont.isActive) cont.resume(parsed)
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
