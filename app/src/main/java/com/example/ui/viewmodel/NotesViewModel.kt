package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.CloudSyncMappers
import com.example.cloud.CloudSyncPreferences
import com.example.cloud.CloudSyncRepository
import com.example.data.NoteAttachment
import com.example.data.NoteCategory
import com.example.data.NoteChecklistItem
import com.example.data.NoteColorTone
import com.example.data.NoteItem
import com.example.data.NoteSortOrder
import com.example.data.NotesFilterHelper
import com.example.data.NotesSnapshot
import com.example.data.NotesStorage
import com.example.data.NotesSummaryStats
import com.example.data.TrashStorage
import com.example.data.TrashedItem
import com.example.data.TrashedItemType
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguagePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class NotesUiState(
    val initialized: Boolean = false,
    val allNotes: List<NoteItem> = emptyList(),
    val summaryStats: NotesSummaryStats = NotesSummaryStats(),
    val searchQuery: String = "",
    val selectedCategory: NoteCategory? = null,
    val showArchived: Boolean = false,
    val isGridView: Boolean = true,
    val sortOrder: NoteSortOrder = NoteSortOrder.UPDATED_DESC
)

class NotesViewModel(
    private val cloudSyncRepository: CloudSyncRepository? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(NotesUiState())
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    fun init(context: Context) {
        val appContext = context.applicationContext
        if (observeJob != null) return
        val initial = NotesStorage.getCurrentSnapshot(appContext)
        publishState(initial, initialized = true)
        observeJob = viewModelScope.launch {
            NotesStorage.observeSnapshot(appContext).collect { snapshot ->
                publishState(snapshot, initialized = true)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setCategoryFilter(category: NoteCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setShowArchived(showArchived: Boolean) {
        _uiState.update { it.copy(showArchived = showArchived) }
    }

    fun toggleGridView() {
        _uiState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun setSortOrder(order: NoteSortOrder) {
        _uiState.update { it.copy(sortOrder = order) }
    }

    fun saveNote(
        context: Context,
        noteId: String?,
        title: String,
        content: String,
        checklist: List<NoteChecklistItem>,
        isChecklistMode: Boolean,
        isPinned: Boolean,
        isArchived: Boolean,
        colorTone: NoteColorTone,
        category: NoteCategory,
        attachments: List<NoteAttachment> = emptyList()
    ): NoteItem? {
        val cleanTitle = title.trim()
        val cleanContent = content.trimEnd()
        val cleanChecklist = checklist.mapNotNull { item ->
            val cleanText = item.text.trim()
            if (cleanText.isEmpty()) null else item.copy(text = cleanText)
        }
        val cleanAttachments = attachments
            .filter { it.localPath.isNotBlank() }
            .distinctBy { it.localPath }
        if (cleanTitle.isEmpty() && cleanContent.isBlank() && cleanChecklist.isEmpty() && cleanAttachments.isEmpty()) {
            return null
        }

        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        var savedNote: NoteItem? = null
        var removedPaths: List<String> = emptyList()

        NotesStorage.updateSnapshot(appContext) { current ->
            val existing = noteId?.let { id -> current.notes.firstOrNull { it.id == id } }
            if (existing != null) {
                val keptPaths = cleanAttachments.map { it.localPath }.toSet()
                removedPaths = existing.attachments
                    .map { it.localPath }
                    .filter { it.isNotBlank() && it !in keptPaths }
            }
            val nextNote = if (existing != null) {
                existing.copy(
                    title = cleanTitle,
                    content = cleanContent,
                    checklist = cleanChecklist,
                    attachments = cleanAttachments,
                    isChecklistMode = isChecklistMode,
                    isPinned = isPinned,
                    isArchived = isArchived,
                    colorTone = colorTone,
                    category = category,
                    updatedAtMillis = now
                )
            } else {
                NoteItem(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    content = cleanContent,
                    checklist = cleanChecklist,
                    attachments = cleanAttachments,
                    isChecklistMode = isChecklistMode,
                    isPinned = isPinned,
                    isArchived = isArchived,
                    colorTone = colorTone,
                    category = category,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
            savedNote = nextNote
            val nextList = if (existing != null) {
                current.notes.map { if (it.id == existing.id) nextNote else it }
            } else {
                listOf(nextNote) + current.notes
            }
            current.copy(notes = nextList)
        }
        if (removedPaths.isNotEmpty()) {
            NotesStorage.cleanupOrphanedAttachments(appContext, removedPaths)
        }
        syncNoteIfEnabled(appContext, savedNote)
        return savedNote
    }

    fun togglePin(context: Context, noteId: String) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        var updatedNote: NoteItem? = null
        NotesStorage.updateSnapshot(appContext) { current ->
            current.copy(
                notes = current.notes.map { note ->
                    if (note.id == noteId) {
                        note.copy(isPinned = !note.isPinned, updatedAtMillis = now).also { updatedNote = it }
                    } else {
                        note
                    }
                }
            )
        }
        syncNoteIfEnabled(appContext, updatedNote)
    }

    fun toggleArchive(context: Context, noteId: String) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        var updatedNote: NoteItem? = null
        NotesStorage.updateSnapshot(appContext) { current ->
            current.copy(
                notes = current.notes.map { note ->
                    if (note.id == noteId) {
                        val nextArchived = !note.isArchived
                        note.copy(
                            isArchived = nextArchived,
                            isPinned = if (nextArchived) false else note.isPinned,
                            updatedAtMillis = now
                        ).also { updatedNote = it }
                    } else {
                        note
                    }
                }
            )
        }
        syncNoteIfEnabled(appContext, updatedNote)
    }

    fun updateColorTone(context: Context, noteId: String, colorTone: NoteColorTone) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        var updatedNote: NoteItem? = null
        NotesStorage.updateSnapshot(appContext) { current ->
            current.copy(
                notes = current.notes.map { note ->
                    if (note.id == noteId) {
                        note.copy(colorTone = colorTone, updatedAtMillis = now).also { updatedNote = it }
                    } else {
                        note
                    }
                }
            )
        }
        syncNoteIfEnabled(appContext, updatedNote)
    }

    fun toggleChecklistItem(context: Context, noteId: String, itemId: String) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        var updatedNote: NoteItem? = null
        NotesStorage.updateSnapshot(appContext) { current ->
            current.copy(
                notes = current.notes.map { note ->
                    if (note.id == noteId) {
                        val updatedItems = note.checklist.map { item ->
                            if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
                        }
                        note.copy(checklist = updatedItems, updatedAtMillis = now).also { updatedNote = it }
                    } else {
                        note
                    }
                }
            )
        }
        syncNoteIfEnabled(appContext, updatedNote)
    }

    fun duplicateNote(context: Context, noteId: String): NoteItem? {
        val appContext = context.applicationContext
        val lang = AppLanguagePreferences.getLanguage(appContext)
        val now = System.currentTimeMillis()
        var copyCreated: NoteItem? = null
        NotesStorage.updateSnapshot(appContext) { current ->
            val source = current.notes.firstOrNull { it.id == noteId } ?: return@updateSnapshot current
            val copyLabel = lang.pick("Copy", "کاپی", "कॉपी")
            val newTitle = if (source.title.isBlank()) "" else "${source.title} ($copyLabel)"
            val clonedChecklist = source.checklist.map { it.copy(id = UUID.randomUUID().toString()) }
            val created = source.copy(
                id = UUID.randomUUID().toString(),
                title = newTitle,
                checklist = clonedChecklist,
                isPinned = false,
                isArchived = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            copyCreated = created
            current.copy(notes = listOf(created) + current.notes)
        }
        syncNoteIfEnabled(appContext, copyCreated)
        return copyCreated
    }

    fun deleteNote(
        context: Context,
        noteId: String,
        onMovedToTrash: (trashId: String, message: String) -> Unit = { _, _ -> }
    ) {
        val appContext = context.applicationContext
        val pendingIds = listOf(noteId, CloudSyncMappers.toFirestoreDocId(noteId))
        NotesStorage.markPendingCloudDeletions(pendingIds)
        var removedNote: NoteItem? = null
        NotesStorage.updateSnapshot(appContext) { current ->
            removedNote = current.notes.firstOrNull { it.id == noteId }
            current.copy(notes = current.notes.filterNot { it.id == noteId })
        }
        val archived = removedNote
        if (archived != null) {
            val lang = AppLanguagePreferences.getLanguage(appContext)
            val title = archived.title.ifBlank {
                archived.content.lineSequence().firstOrNull()?.take(40).orEmpty()
            }.ifBlank { lang.pick("Untitled Note", "بغیر عنوان نوٹ", "बिना शीर्षक नोट") }

            val sub = buildString {
                append(archived.category.localizedLabel(lang))
                if (archived.checklist.isNotEmpty()) {
                    append(" • ")
                    append("${archived.checklistDoneCount()}/${archived.checklistTotalCount()}")
                }
            }
            val trashed = TrashedItem(
                itemType = TrashedItemType.NOTE,
                title = title,
                subtitle = sub,
                notes = listOf(archived)
            )
            TrashStorage.addItem(appContext, trashed)
            val msg = lang.pick(
                en = "\"$title\" moved to Trash.",
                ur = "\"$title\" ٹراش میں منتقل کر دیا گیا۔",
                hi = "\"$title\" ट्रैश में भेजा गया।"
            )
            onMovedToTrash(trashed.trashId, msg)
        }
        if (shouldAutoSync(appContext)) {
            viewModelScope.launch {
                val res = cloudSyncRepository?.deleteNote(noteId)
                if (res?.isSuccess == true) {
                    NotesStorage.clearPendingCloudDeletions(pendingIds)
                }
            }
        }
    }

    private fun syncNoteIfEnabled(appContext: Context, note: NoteItem?) {
        if (note != null && shouldAutoSync(appContext)) {
            NotesStorage.clearPendingCloudDeletions(
                listOf(note.id, CloudSyncMappers.toFirestoreDocId(note.id))
            )
            viewModelScope.launch {
                cloudSyncRepository?.upsertNote(note)
            }
        }
    }

    private fun shouldAutoSync(appContext: Context): Boolean {
        if (cloudSyncRepository == null || !CloudSyncPreferences.isAutoSyncEnabled(appContext)) return false
        return runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
    }

    private fun publishState(snapshot: NotesSnapshot, initialized: Boolean) {
        _uiState.update {
            it.copy(
                initialized = initialized,
                allNotes = snapshot.notes,
                summaryStats = NotesFilterHelper.summarize(snapshot.notes)
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        observeJob?.cancel()
    }
}
