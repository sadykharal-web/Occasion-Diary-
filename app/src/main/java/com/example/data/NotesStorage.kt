package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

enum class NoteColorTone(
    val wireValue: String,
    val lightBgArgb: Long,
    val lightBorderArgb: Long,
    val darkBgArgb: Long,
    val darkBorderArgb: Long,
    val dotArgb: Long
) {
    DEFAULT(
        wireValue = "DEFAULT",
        lightBgArgb = 0xFFFFFFFF,
        lightBorderArgb = 0xFFD8E2F0,
        darkBgArgb = 0xFF172136,
        darkBorderArgb = 0xFF324364,
        dotArgb = 0xFF64748B
    ),
    AMBER(
        wireValue = "AMBER",
        lightBgArgb = 0xFFFFF8E1,
        lightBorderArgb = 0xFFFFD54F,
        darkBgArgb = 0xFF33260E,
        darkBorderArgb = 0xFF8C6317,
        dotArgb = 0xFFF59E0B
    ),
    MINT(
        wireValue = "MINT",
        lightBgArgb = 0xFFE6FAF3,
        lightBorderArgb = 0xFF6EE7B7,
        darkBgArgb = 0xFF0E3027,
        darkBorderArgb = 0xFF1E6B55,
        dotArgb = 0xFF10B981
    ),
    SKY(
        wireValue = "SKY",
        lightBgArgb = 0xFFE8F4FF,
        lightBorderArgb = 0xFF7DD3FC,
        darkBgArgb = 0xFF112942,
        darkBorderArgb = 0xFF285B8E,
        dotArgb = 0xFF0EA5E9
    ),
    ROSE(
        wireValue = "ROSE",
        lightBgArgb = 0xFFFFECEF,
        lightBorderArgb = 0xFFFDA4AF,
        darkBgArgb = 0xFF381622,
        darkBorderArgb = 0xFF883350,
        dotArgb = 0xFFF43F5E
    ),
    LAVENDER(
        wireValue = "LAVENDER",
        lightBgArgb = 0xFFF3EEFF,
        lightBorderArgb = 0xFFC4B5FD,
        darkBgArgb = 0xFF261A42,
        darkBorderArgb = 0xFF5D4299,
        dotArgb = 0xFF8B5CF6
    );

    fun cardBg(isDark: Boolean): Color = Color(if (isDark) darkBgArgb else lightBgArgb)
    fun cardBorder(isDark: Boolean): Color = Color(if (isDark) darkBorderArgb else lightBorderArgb)
    fun swatchColor(): Color = Color(dotArgb)

    fun localizedName(language: AppLanguage): String = when (this) {
        DEFAULT -> language.pick("Classic", "سادہ", "सामान्य")
        AMBER -> language.pick("Amber", "زرد", "अंबर")
        MINT -> language.pick("Mint", "سبز", "मिंट")
        SKY -> language.pick("Sky", "آسمانی", "आसमानी")
        ROSE -> language.pick("Rose", "گلابی", "गुलाबी")
        LAVENDER -> language.pick("Lavender", "جامنی", "लैवेंडर")
    }

    companion object {
        fun fromWire(raw: String?): NoteColorTone {
            return entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: DEFAULT
        }
    }
}

enum class NoteCategory(val wireValue: String) {
    PERSONAL("PERSONAL"),
    FAMILY("FAMILY"),
    EVENT("EVENT"),
    SHOPPING("SHOPPING"),
    WORK("WORK"),
    IMPORTANT("IMPORTANT");

    fun localizedLabel(language: AppLanguage): String = when (this) {
        PERSONAL -> language.pick("Personal", "ذاتی", "निजी")
        FAMILY -> language.pick("Family", "خاندان", "परिवार")
        EVENT -> language.pick("Event", "ایونٹ", "इवेंट")
        SHOPPING -> language.pick("Shopping", "خریداری", "ख़रीदारी")
        WORK -> language.pick("Work", "کام", "काम")
        IMPORTANT -> language.pick("Important", "اہم", "ज़रूरी")
    }

    companion object {
        fun fromWire(raw: String?): NoteCategory {
            return entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: PERSONAL
        }
    }
}

enum class NoteSortOrder {
    UPDATED_DESC,
    CREATED_DESC,
    TITLE_AZ;

    fun localizedLabel(language: AppLanguage): String = when (this) {
        UPDATED_DESC -> language.pick("Last Edited", "آخری ترمیم", "आख़िरी बदलाव")
        CREATED_DESC -> language.pick("Newest Created", "نیا نوٹ", "नया नोट")
        TITLE_AZ -> language.pick("Title A–Z", "عنوان A–Z", "शीर्षक A–Z")
    }
}

data class NoteChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val isChecked: Boolean = false
)

enum class NoteAttachmentType(val wireValue: String) {
    IMAGE("IMAGE"),
    FILE("FILE");

    companion object {
        fun fromWire(raw: String?): NoteAttachmentType {
            return entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: FILE
        }
    }
}

data class NoteAttachment(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val localPath: String = "",
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
    val type: NoteAttachmentType = NoteAttachmentType.FILE
)

data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val checklist: List<NoteChecklistItem> = emptyList(),
    val attachments: List<NoteAttachment> = emptyList(),
    val isChecklistMode: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val colorTone: NoteColorTone = NoteColorTone.DEFAULT,
    val category: NoteCategory = NoteCategory.PERSONAL,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun checklistDoneCount(): Int = checklist.count { it.isChecked }

    fun checklistTotalCount(): Int = checklist.size

    fun imageAttachments(): List<NoteAttachment> =
        attachments.filter { it.type == NoteAttachmentType.IMAGE && it.localPath.isNotBlank() }

    fun fileAttachments(): List<NoteAttachment> =
        attachments.filter { it.type == NoteAttachmentType.FILE && it.localPath.isNotBlank() }

    fun wordCount(): Int {
        val combined = buildString {
            append(title)
            append(' ')
            append(content)
            checklist.forEach {
                append(' ')
                append(it.text)
            }
        }.trim()
        if (combined.isEmpty()) return 0
        return combined.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun charCount(): Int {
        val checklistLen = checklist.sumOf { it.text.length }
        return title.length + content.length + checklistLen
    }

    fun toShareText(language: AppLanguage): String = buildString {
        val heading = title.trim().ifBlank { language.pick("Untitled Note", "بغیر عنوان نوٹ", "बिना शीर्षक नोट") }
        appendLine("*$heading*")
        appendLine("[${category.localizedLabel(language)}]")
        if (content.isNotBlank()) {
            appendLine()
            appendLine(content.trim())
        }
        if (checklist.isNotEmpty()) {
            appendLine()
            checklist.forEach { item ->
                val mark = if (item.isChecked) "[x]" else "[ ]"
                appendLine("$mark ${item.text}")
            }
        }
        if (attachments.isNotEmpty()) {
            appendLine()
            val label = language.pick("Attachments", "منسلک فائلیں", "अटैचमेंट")
            appendLine("$label (${attachments.size}): ${attachments.joinToString(", ") { it.name.ifBlank { it.type.wireValue } }}")
        }
    }.trim()
}

data class NotesSnapshot(
    val notes: List<NoteItem> = emptyList()
)

data class NotesSummaryStats(
    val totalActive: Int = 0,
    val pinnedCount: Int = 0,
    val checklistNotesCount: Int = 0,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val archivedCount: Int = 0
)

object NotesFilterHelper {
    fun summarize(notes: List<NoteItem>): NotesSummaryStats {
        val active = notes.filterNot { it.isArchived }
        val archived = notes.count { it.isArchived }
        val pinned = active.count { it.isPinned }
        val checklistNotes = active.filter { it.checklist.isNotEmpty() }
        val totalTasks = active.sumOf { it.checklist.size }
        val doneTasks = active.sumOf { it.checklist.count { item -> item.isChecked } }
        return NotesSummaryStats(
            totalActive = active.size,
            pinnedCount = pinned,
            checklistNotesCount = checklistNotes.size,
            completedTasks = doneTasks,
            totalTasks = totalTasks,
            archivedCount = archived
        )
    }

    fun filterAndSort(
        notes: List<NoteItem>,
        searchQuery: String,
        selectedCategory: NoteCategory?,
        showArchived: Boolean,
        sortOrder: NoteSortOrder
    ): List<NoteItem> {
        val q = searchQuery.trim()
        val filtered = notes.filter { note ->
            val matchesArchive = note.isArchived == showArchived
            val matchesCategory = selectedCategory == null || note.category == selectedCategory
            val matchesQuery = q.isEmpty() ||
                note.title.contains(q, ignoreCase = true) ||
                note.content.contains(q, ignoreCase = true) ||
                note.checklist.any { it.text.contains(q, ignoreCase = true) } ||
                note.attachments.any { it.name.contains(q, ignoreCase = true) }
            matchesArchive && matchesCategory && matchesQuery
        }

        val comparator = when (sortOrder) {
            NoteSortOrder.UPDATED_DESC -> compareByDescending<NoteItem> { it.isPinned }
                .thenByDescending { it.updatedAtMillis }
                .thenByDescending { it.createdAtMillis }
            NoteSortOrder.CREATED_DESC -> compareByDescending<NoteItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
                .thenByDescending { it.updatedAtMillis }
            NoteSortOrder.TITLE_AZ -> compareByDescending<NoteItem> { it.isPinned }
                .thenBy { it.title.ifBlank { it.content }.lowercase() }
                .thenByDescending { it.updatedAtMillis }
        }
        return filtered.sortedWith(comparator)
    }
}

object NotesStorage {
    private const val FILE_NAME = "notes_storage_v1.json"
    private val lock = Any()

    @Volatile
    private var initializedFromDisk = false

    private val _snapshotFlow = MutableStateFlow(NotesSnapshot())
    private val pendingCloudDeleteNoteIds = LinkedHashSet<String>()

    fun observeSnapshot(context: Context): StateFlow<NotesSnapshot> {
        ensureLoaded(context)
        return _snapshotFlow.asStateFlow()
    }

    fun getCurrentSnapshot(context: Context): NotesSnapshot {
        return ensureLoaded(context)
    }

    fun updateSnapshot(
        context: Context,
        transform: (NotesSnapshot) -> NotesSnapshot
    ): NotesSnapshot {
        synchronized(lock) {
            val current = ensureLoadedLocked(context)
            val next = transform(current)
            _snapshotFlow.value = next
            initializedFromDisk = true
            writeToDisk(context, next)
            return next
        }
    }

    fun markPendingCloudDeletions(noteIds: Collection<String>) {
        synchronized(lock) {
            noteIds.filter { it.isNotBlank() }.forEach { pendingCloudDeleteNoteIds.add(it) }
        }
    }

    fun clearPendingCloudDeletions(noteIds: Collection<String>) {
        synchronized(lock) {
            noteIds.forEach { pendingCloudDeleteNoteIds.remove(it) }
        }
    }

    fun clearAllPendingCloudDeletions() {
        synchronized(lock) {
            pendingCloudDeleteNoteIds.clear()
        }
    }

    fun getPendingCloudDeleteNoteIds(): Set<String> = synchronized(lock) { pendingCloudDeleteNoteIds.toSet() }

    fun noteSemanticSignature(note: NoteItem): String {
        val normTitle = note.title.trim().replace(Regex("\\s+"), " ").lowercase()
        val normContent = note.content.trim().replace(Regex("\\s+"), " ").lowercase()
        val normChecklist = note.checklist.joinToString("||") { item ->
            "${if (item.isChecked) "1" else "0"}:${item.text.trim().replace(Regex("\\s+"), " ").lowercase()}"
        }
        return listOf(normTitle, normContent, normChecklist, note.category.wireValue).joinToString("|")
    }

    fun applyCloudSyncDiff(
        context: Context,
        notesToPull: List<NoteItem>,
        localNoteIdRemaps: Map<String, String>,
        idNormalizer: (String) -> String
    ) {
        updateSnapshot(context) { current ->
            val remapped = current.notes.map { note ->
                val targetId = localNoteIdRemaps[note.id]
                    ?: localNoteIdRemaps[idNormalizer(note.id)]
                    ?: idNormalizer(note.id)
                if (targetId != note.id) note.copy(id = targetId) else note
            }
            val byId = LinkedHashMap<String, NoteItem>()
            remapped.forEach { note ->
                val key = idNormalizer(note.id)
                val existing = byId[key]
                if (existing == null || note.updatedAtMillis >= existing.updatedAtMillis) {
                    byId[key] = note.copy(id = key)
                }
            }
            notesToPull.forEach { pulled ->
                val key = idNormalizer(pulled.id)
                val existing = byId[key]
                if (existing == null || pulled.updatedAtMillis >= existing.updatedAtMillis) {
                    val mergedAttachments = if (pulled.attachments.isNotEmpty()) pulled.attachments else existing?.attachments.orEmpty()
                    byId[key] = pulled.copy(id = key, attachments = mergedAttachments)
                }
            }
            current.copy(
                notes = byId.values.sortedByDescending { it.updatedAtMillis }
            )
        }
    }

    fun mergeCloudRecords(
        context: Context,
        cloudNotes: List<NoteItem>,
        idNormalizer: (String) -> String
    ): Int {
        var addedOrUpdated = 0
        updateSnapshot(context) { current ->
            val byId = LinkedHashMap<String, NoteItem>()
            val sigToId = LinkedHashMap<String, String>()
            current.notes.forEach { note ->
                val key = idNormalizer(note.id)
                byId[key] = note.copy(id = key)
                val sig = noteSemanticSignature(note)
                if (!sigToId.containsKey(sig)) {
                    sigToId[sig] = key
                }
            }
            cloudNotes.forEach { cloud ->
                val cloudKey = idNormalizer(cloud.id)
                val existingById = byId[cloudKey]
                val matchedId = if (existingById != null) {
                    cloudKey
                } else {
                    sigToId[noteSemanticSignature(cloud)]
                }
                val existing = matchedId?.let { byId[it] }
                if (existing == null) {
                    byId[cloudKey] = cloud.copy(id = cloudKey)
                    val sig = noteSemanticSignature(cloud)
                    if (!sigToId.containsKey(sig)) {
                        sigToId[sig] = cloudKey
                    }
                    addedOrUpdated++
                } else if (cloud.updatedAtMillis >= existing.updatedAtMillis) {
                    val mergedAttachments = if (cloud.attachments.isNotEmpty()) cloud.attachments else existing.attachments
                    byId[existing.id] = cloud.copy(id = existing.id, attachments = mergedAttachments)
                    addedOrUpdated++
                }
            }
            current.copy(notes = byId.values.sortedByDescending { it.updatedAtMillis })
        }
        return addedOrUpdated
    }

    fun replaceWithCloudRecords(
        context: Context,
        cloudNotes: List<NoteItem>,
        idNormalizer: (String) -> String
    ): Int {
        clearAllPendingCloudDeletions()
        var restored = 0
        updateSnapshot(context) {
            val byId = LinkedHashMap<String, NoteItem>()
            cloudNotes.forEach { note ->
                val key = idNormalizer(note.id)
                val existing = byId[key]
                if (existing == null || note.updatedAtMillis >= existing.updatedAtMillis) {
                    byId[key] = note.copy(id = key)
                }
            }
            restored = byId.size
            NotesSnapshot(notes = byId.values.sortedByDescending { it.updatedAtMillis })
        }
        return restored
    }

    private const val ATTACHMENTS_DIR = "note_attachments"

    fun saveImageAttachment(context: Context, sourceUri: Uri): NoteAttachment? {
        return runCatching {
            val appCtx = context.applicationContext
            val dir = File(appCtx.filesDir, ATTACHMENTS_DIR).apply { if (!exists()) mkdirs() }
            val id = UUID.randomUUID().toString()
            val displayName = resolveDisplayName(appCtx, sourceUri)
                ?.takeIf { it.isNotBlank() }
                ?: "Photo_${id.take(6)}.jpg"
            val destFile = File(dir, "img_${id}.jpg")

            val rawBytes = appCtx.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return null
            if (rawBytes.isEmpty()) return null

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1600) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            if (bitmap != null) {
                FileOutputStream(destFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                }
                bitmap.recycle()
            } else {
                destFile.writeBytes(rawBytes)
            }
            NoteAttachment(
                id = id,
                name = displayName,
                localPath = destFile.absolutePath,
                mimeType = "image/jpeg",
                sizeBytes = destFile.length(),
                type = NoteAttachmentType.IMAGE
            )
        }.getOrNull()
    }

    fun saveFileAttachment(context: Context, sourceUri: Uri): NoteAttachment? {
        return runCatching {
            val appCtx = context.applicationContext
            val dir = File(appCtx.filesDir, ATTACHMENTS_DIR).apply { if (!exists()) mkdirs() }
            val id = UUID.randomUUID().toString()
            val rawName = resolveDisplayName(appCtx, sourceUri)
                ?.takeIf { it.isNotBlank() }
                ?: "File_${id.take(6)}"
            val detectedMime = appCtx.contentResolver.getType(sourceUri)?.takeIf { it.isNotBlank() }
                ?: guessMimeTypeFromName(rawName)
            val rawExt = rawName.substringAfterLast('.', "").lowercase(Locale.ENGLISH)
                .filter { it.isLetterOrDigit() }
                .take(8)
            val mimeExt = MimeTypeMap.getSingleton().getExtensionFromMimeType(detectedMime)
                ?.lowercase(Locale.ENGLISH)
                ?.filter { it.isLetterOrDigit() }
                ?.take(8)
                .orEmpty()
            val ext = rawExt.ifBlank { mimeExt }
            val fileName = if (ext.isNotBlank()) "file_${id}.$ext" else "file_${id}"
            val destFile = File(dir, fileName)

            val input = appCtx.contentResolver.openInputStream(sourceUri) ?: return null
            var totalCopied = 0L
            input.use { stream ->
                FileOutputStream(destFile).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        totalCopied += read
                    }
                    out.flush()
                }
            }
            if (totalCopied <= 0L) {
                runCatching { destFile.delete() }
                return null
            }

            NoteAttachment(
                id = id,
                name = rawName,
                localPath = destFile.absolutePath,
                mimeType = detectedMime,
                sizeBytes = destFile.length(),
                type = NoteAttachmentType.FILE
            )
        }.getOrNull()
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        val fromQuery = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        if (fromQuery != null) return fromQuery
        return uri.lastPathSegment?.substringAfterLast('/')?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun guessMimeTypeFromName(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ENGLISH)
        if (ext.isBlank()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "pdf" -> "application/pdf"
                "txt", "log", "csv" -> "text/plain"
                "json" -> "application/json"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "xls" -> "application/vnd.ms-excel"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "doc" -> "application/msword"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "application/octet-stream"
            }
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> "${(safe / 1024L).coerceAtLeast(1L)} KB"
            else -> String.format(Locale.ENGLISH, "%.1f MB", safe / (1024.0 * 1024.0))
        }
    }

    fun deleteAttachmentFile(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.parentFile?.name == ATTACHMENTS_DIR && file.exists()) {
                file.delete()
            }
        }
    }

    fun cleanupOrphanedAttachments(context: Context, candidatePaths: Collection<String>) {
        val distinct = candidatePaths.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (distinct.isEmpty()) return
        val livePaths = getCurrentSnapshot(context).notes
            .flatMap { it.attachments }
            .map { it.localPath }
            .toSet()
        val trashPaths = TrashStorage.loadValidItems(context)
            .flatMap { it.notes }
            .flatMap { it.attachments }
            .map { it.localPath }
            .toSet()
        distinct.forEach { path ->
            if (path !in livePaths && path !in trashPaths) {
                deleteAttachmentFile(path)
            }
        }
    }

    private fun ensureLoaded(context: Context): NotesSnapshot {
        synchronized(lock) {
            return ensureLoadedLocked(context)
        }
    }

    private fun ensureLoadedLocked(context: Context): NotesSnapshot {
        if (initializedFromDisk) return _snapshotFlow.value
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        val loaded = if (!file.exists()) {
            NotesSnapshot()
        } else {
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
            if (raw.isBlank()) NotesSnapshot() else fromJsonString(raw)
        }
        _snapshotFlow.value = loaded
        initializedFromDisk = true
        return loaded
    }

    private fun writeToDisk(context: Context, snapshot: NotesSnapshot) {
        val dir = context.applicationContext.filesDir
        val target = File(dir, FILE_NAME)
        val tmp = File(dir, "$FILE_NAME.tmp")
        val json = toJsonString(snapshot)
        runCatching {
            tmp.writeText(json, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(json, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun checklistToJsonString(checklist: List<NoteChecklistItem>): String {
        return JSONArray().apply {
            checklist.forEach { item ->
                put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("text", item.text)
                        put("isChecked", item.isChecked)
                    }
                )
            }
        }.toString()
    }

    fun checklistFromJsonString(raw: String): List<NoteChecklistItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val itemObj = arr.optJSONObject(i) ?: continue
                    val text = itemObj.optString("text")
                    if (text.isNotBlank()) {
                        add(
                            NoteChecklistItem(
                                id = itemObj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                text = text,
                                isChecked = itemObj.optBoolean("isChecked", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun noteToJson(note: NoteItem): JSONObject = JSONObject().apply {
        put("id", note.id)
        if (note.userId.isNotBlank()) put("userId", note.userId)
        put("title", note.title)
        put("content", note.content)
        put("isChecklistMode", note.isChecklistMode)
        put("isPinned", note.isPinned)
        put("isArchived", note.isArchived)
        put("colorTone", note.colorTone.wireValue)
        put("category", note.category.wireValue)
        put("createdAtMillis", note.createdAtMillis)
        put("updatedAtMillis", note.updatedAtMillis)
        put(
            "checklist",
            JSONArray().apply {
                note.checklist.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("isChecked", item.isChecked)
                        }
                    )
                }
            }
        )
        put(
            "attachments",
            JSONArray().apply {
                note.attachments.forEach { att ->
                    put(
                        JSONObject().apply {
                            put("id", att.id)
                            put("name", att.name)
                            put("localPath", att.localPath)
                            put("mimeType", att.mimeType)
                            put("sizeBytes", att.sizeBytes)
                            put("type", att.type.wireValue)
                        }
                    )
                }
            }
        )
    }

    fun jsonToNote(obj: JSONObject): NoteItem {
        val now = System.currentTimeMillis()
        val created = obj.optLong("createdAtMillis", now)
        val checklistArr = obj.optJSONArray("checklist")
        val checklist = buildList {
            if (checklistArr != null) {
                for (i in 0 until checklistArr.length()) {
                    val itemObj = checklistArr.optJSONObject(i) ?: continue
                    add(
                        NoteChecklistItem(
                            id = itemObj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            text = itemObj.optString("text"),
                            isChecked = itemObj.optBoolean("isChecked", false)
                        )
                    )
                }
            }
        }
        val attachmentsArr = obj.optJSONArray("attachments")
        val attachments = buildList {
            if (attachmentsArr != null) {
                for (i in 0 until attachmentsArr.length()) {
                    val attObj = attachmentsArr.optJSONObject(i) ?: continue
                    val path = attObj.optString("localPath").trim()
                    if (path.isNotEmpty()) {
                        add(
                            NoteAttachment(
                                id = attObj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                name = attObj.optString("name"),
                                localPath = path,
                                mimeType = attObj.optString("mimeType").ifBlank { "application/octet-stream" },
                                sizeBytes = attObj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                                type = NoteAttachmentType.fromWire(attObj.optString("type"))
                            )
                        )
                    }
                }
            }
        }
        return NoteItem(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            userId = obj.optString("userId"),
            title = obj.optString("title"),
            content = obj.optString("content"),
            checklist = checklist,
            attachments = attachments,
            isChecklistMode = obj.optBoolean("isChecklistMode", checklist.isNotEmpty()),
            isPinned = obj.optBoolean("isPinned", false),
            isArchived = obj.optBoolean("isArchived", false),
            colorTone = NoteColorTone.fromWire(obj.optString("colorTone")),
            category = NoteCategory.fromWire(obj.optString("category")),
            createdAtMillis = created,
            updatedAtMillis = obj.optLong("updatedAtMillis", created)
        )
    }

    fun toJsonString(snapshot: NotesSnapshot): String {
        return JSONObject().apply {
            put("version", 2)
            put(
                "notes",
                JSONArray().apply {
                    snapshot.notes.forEach { put(noteToJson(it)) }
                }
            )
        }.toString()
    }

    fun fromJsonString(raw: String): NotesSnapshot {
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("notes")
            val notes = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val note = jsonToNote(obj)
                        if (note.title.isNotBlank() ||
                            note.content.isNotBlank() ||
                            note.checklist.isNotEmpty() ||
                            note.attachments.isNotEmpty()
                        ) {
                            add(note)
                        }
                    }
                }
            }
            NotesSnapshot(notes = notes)
        }.getOrDefault(NotesSnapshot())
    }
}
