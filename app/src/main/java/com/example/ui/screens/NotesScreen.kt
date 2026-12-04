package com.example.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NoteAttachment
import com.example.data.NoteCategory
import com.example.data.NoteChecklistItem
import com.example.data.NoteColorTone
import com.example.data.NoteItem
import com.example.data.NoteSortOrder
import com.example.data.NotesFilterHelper
import com.example.data.NotesSummaryStats
import com.example.drive.PdfReportGenerator
import com.example.ui.components.formatDisplayDateTimeShort
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.icons.automirrored.rounded.Sort
import com.example.ui.icons.rounded.Archive
import com.example.ui.icons.rounded.AttachFile
import com.example.ui.icons.rounded.CheckBox
import com.example.ui.icons.rounded.CheckBoxOutlineBlank
import com.example.ui.icons.rounded.Checklist
import com.example.ui.icons.rounded.ContentCopy
import com.example.ui.icons.rounded.Description
import com.example.ui.icons.rounded.GridView
import com.example.ui.icons.rounded.Mic
import com.example.ui.icons.rounded.PictureAsPdf
import com.example.ui.icons.rounded.PushPin
import com.example.ui.icons.rounded.StickyNote2
import com.example.ui.icons.rounded.Unarchive
import com.example.ui.icons.rounded.ViewAgenda
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.NotesUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    uiState: NotesUiState,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterChange: (NoteCategory?) -> Unit,
    onShowArchivedChange: (Boolean) -> Unit,
    onToggleGridView: () -> Unit,
    onSortOrderChange: (NoteSortOrder) -> Unit,
    onSaveNote: (
        noteId: String?,
        title: String,
        content: String,
        checklist: List<NoteChecklistItem>,
        isChecklistMode: Boolean,
        isPinned: Boolean,
        isArchived: Boolean,
        colorTone: NoteColorTone,
        category: NoteCategory,
        attachments: List<NoteAttachment>
    ) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onDuplicateNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var openEditor by remember { mutableStateOf(false) }
    var startEditorChecklist by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val voiceSearchLauncher = rememberVoiceInputLauncher(
        prompt = lang.pick("Speak note search", "نوٹ تلاش کے لیے بولیں", "नोट खोजने के लिए बोलें")
    ) { spoken ->
        onSearchQueryChange(spoken)
    }

    val filteredNotes = remember(
        uiState.allNotes,
        uiState.searchQuery,
        uiState.selectedCategory,
        uiState.showArchived,
        uiState.sortOrder
    ) {
        NotesFilterHelper.filterAndSort(
            notes = uiState.allNotes,
            searchQuery = uiState.searchQuery,
            selectedCategory = uiState.selectedCategory,
            showArchived = uiState.showArchived,
            sortOrder = uiState.sortOrder
        )
    }

    val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.isPinned } }
    val otherNotes = remember(filteredNotes) { filteredNotes.filterNot { it.isPinned } }

    if (openEditor) {
        NoteEditorDialog(
            initialNote = editingNote,
            startInChecklistMode = startEditorChecklist,
            onDismiss = {
                openEditor = false
                editingNote = null
            },
            onSave = { title, content, checklist, isChecklistMode, isPinned, isArchived, colorTone, category, attachments ->
                onSaveNote(
                    editingNote?.id,
                    title,
                    content,
                    checklist,
                    isChecklistMode,
                    isPinned,
                    isArchived,
                    colorTone,
                    category,
                    attachments
                )
                openEditor = false
                editingNote = null
                Toast.makeText(
                    context,
                    lang.pick("Note saved.", "نوٹ محفوظ ہو گیا۔", "नोट सेव हो गया।"),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDuplicate = { noteId ->
                onDuplicateNote(noteId)
                Toast.makeText(
                    context,
                    lang.pick("Note duplicated.", "نوٹ کی نقل بن گئی۔", "नोट की कॉपी बन गई।"),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDelete = { noteId ->
                onDeleteNote(noteId)
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingNote = null
                    startEditorChecklist = false
                    openEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(lang.pick("New Note", "نیا نوٹ", "नया नोट")) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("notes_fab_new_note")
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val columnCount = when {
                !uiState.isGridView -> 1
                maxWidth >= 680.dp -> 3
                else -> 2
            }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
            ) {
                // Hero Notes Card
                item {
                    HeroNotesSummaryCard(
                        stats = uiState.summaryStats,
                        showArchived = uiState.showArchived,
                        onToggleArchived = { onShowArchivedChange(!uiState.showArchived) }
                    )
                }

                // Quick creation actions (+ Note, + Checklist, Export PDF)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                editingNote = null
                                startEditorChecklist = false
                                openEditor = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notes_quick_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StickyNote2,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lang.pick("+ Note", "+ نوٹ", "+ नोट"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                editingNote = null
                                startEditorChecklist = true
                                openEditor = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notes_quick_checklist_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lang.pick("+ Checklist", "+ چیک لسٹ", "+ चेकलिस्ट"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                if (filteredNotes.isEmpty()) {
                                    Toast.makeText(
                                        context,
                                        lang.pick("No notes to export.", "ایکسپورٹ کے لیے کوئی نوٹ نہیں۔", "एक्सपोर्ट करने के लिए कोई नोट नहीं।"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    PdfReportGenerator.shareAllNotesPdf(
                                        context = context,
                                        notes = filteredNotes,
                                        title = strings.navNotes,
                                        language = lang
                                    ).onFailure {
                                        Toast.makeText(
                                            context,
                                            it.localizedMessage ?: "PDF export failed",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("notes_export_all_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = strings.exportPdfReport,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Search bar + Voice + Grid/List + Sort
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    lang.pick(
                                        "Search notes & tasks...",
                                        "نوٹس اور کام تلاش کریں...",
                                        "नोट्स और कार्य खोजें..."
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = strings.clearFilter)
                                        }
                                    }
                                    IconButton(onClick = voiceSearchLauncher) {
                                        Icon(Icons.Rounded.Mic, contentDescription = strings.voiceInputHint)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notes_search_input")
                        )

                        Surface(
                            onClick = onToggleGridView,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("notes_view_mode_toggle")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (uiState.isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                    contentDescription = lang.pick("Switch view", "انداز بدلیں", "व्यू बदलें")
                                )
                            }
                        }

                        Box {
                            Surface(
                                onClick = { sortMenuExpanded = true },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("notes_sort_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = strings.sortPrefix
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                NoteSortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = order.localizedLabel(lang),
                                                fontWeight = if (order == uiState.sortOrder) FontWeight.Bold else FontWeight.Normal,
                                                color = if (order == uiState.sortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            onSortOrderChange(order)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Active / Archive + Category chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !uiState.showArchived && uiState.selectedCategory == null,
                            onClick = {
                                onShowArchivedChange(false)
                                onCategoryFilterChange(null)
                            },
                            label = {
                                Text(
                                    lang.pick(
                                        "All (${uiState.summaryStats.totalActive})",
                                        "سب (${uiState.summaryStats.totalActive})",
                                        "सभी (${uiState.summaryStats.totalActive})"
                                    )
                                )
                            }
                        )
                        FilterChip(
                            selected = uiState.showArchived,
                            onClick = { onShowArchivedChange(!uiState.showArchived) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Archive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    lang.pick(
                                        "Archive (${uiState.summaryStats.archivedCount})",
                                        "آرکائیو (${uiState.summaryStats.archivedCount})",
                                        "आर्काइव (${uiState.summaryStats.archivedCount})"
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                            ),
                            modifier = Modifier.testTag("notes_archive_filter_chip")
                        )
                        NoteCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = uiState.selectedCategory == cat,
                                onClick = {
                                    onCategoryFilterChange(
                                        if (uiState.selectedCategory == cat) null else cat
                                    )
                                },
                                label = { Text(cat.localizedLabel(lang)) }
                            )
                        }
                    }
                }

                // Notes Grid/List Content or Empty State
                if (filteredNotes.isEmpty()) {
                    item {
                        EmptyNotesStateCard(
                            hasNotesOverall = uiState.allNotes.isNotEmpty(),
                            showArchived = uiState.showArchived,
                            onCreateNote = {
                                editingNote = null
                                startEditorChecklist = false
                                openEditor = true
                            },
                            onCreateChecklist = {
                                editingNote = null
                                startEditorChecklist = true
                                openEditor = true
                            }
                        )
                    }
                } else {
                    if (pinnedNotes.isNotEmpty()) {
                        item {
                            NotesSectionHeader(
                                title = lang.pick("Pinned", "پن شدہ", "पिन किए गए"),
                                count = pinnedNotes.size,
                                isPinnedHeader = true
                            )
                        }
                        val pinnedRows = pinnedNotes.chunked(columnCount)
                        items(pinnedRows, key = { row -> "pinned_${row.joinToString("_") { it.id }}" }) { rowNotes ->
                            NotesRowGrid(
                                rowNotes = rowNotes,
                                columnCount = columnCount,
                                onClick = { note ->
                                    editingNote = note
                                    startEditorChecklist = note.isChecklistMode || note.checklist.isNotEmpty()
                                    openEditor = true
                                },
                                onTogglePin = onTogglePin,
                                onToggleArchive = onToggleArchive,
                                onToggleChecklistItem = onToggleChecklistItem,
                                onCopy = { note ->
                                    clipboard.setText(AnnotatedString(note.toShareText(lang)))
                                    Toast.makeText(
                                        context,
                                        lang.pick("Copied to clipboard", "کلپ بورڈ پر کاپی ہو گیا", "क्लिपबोर्ड पर कॉपी हुआ"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onShareText = { note ->
                                    PdfReportGenerator.shareNoteText(context, note, lang)
                                },
                                onSharePdf = { note ->
                                    PdfReportGenerator.shareNotePdf(context, note, lang)
                                },
                                onDuplicate = onDuplicateNote,
                                onDelete = onDeleteNote
                            )
                        }
                    }

                    if (otherNotes.isNotEmpty()) {
                        if (pinnedNotes.isNotEmpty()) {
                            item {
                                NotesSectionHeader(
                                    title = lang.pick("Other Notes", "دیگر نوٹس", "अन्य नोट्स"),
                                    count = otherNotes.size,
                                    isPinnedHeader = false
                                )
                            }
                        }
                        val otherRows = otherNotes.chunked(columnCount)
                        items(otherRows, key = { row -> "other_${row.joinToString("_") { it.id }}" }) { rowNotes ->
                            NotesRowGrid(
                                rowNotes = rowNotes,
                                columnCount = columnCount,
                                onClick = { note ->
                                    editingNote = note
                                    startEditorChecklist = note.isChecklistMode || note.checklist.isNotEmpty()
                                    openEditor = true
                                },
                                onTogglePin = onTogglePin,
                                onToggleArchive = onToggleArchive,
                                onToggleChecklistItem = onToggleChecklistItem,
                                onCopy = { note ->
                                    clipboard.setText(AnnotatedString(note.toShareText(lang)))
                                    Toast.makeText(
                                        context,
                                        lang.pick("Copied to clipboard", "کلپ بورڈ پر کاپی ہو گیا", "क्लिपबोर्ड पर कॉपी हुआ"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onShareText = { note ->
                                    PdfReportGenerator.shareNoteText(context, note, lang)
                                },
                                onSharePdf = { note ->
                                    PdfReportGenerator.shareNotePdf(context, note, lang)
                                },
                                onDuplicate = onDuplicateNote,
                                onDelete = onDeleteNote
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroNotesSummaryCard(
    stats: NotesSummaryStats,
    showArchived: Boolean,
    onToggleArchived: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val gradient = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color(0xFF3E2470), Color(0xFF1D438A), Color(0xFF0E5E52))
        } else {
            listOf(Color(0xFF6D28D9), Color(0xFF2563EB), Color(0xFF059669))
        }
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.navNotes,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lang.pick(
                            "Rich notes, checklists, pins, colors & PDF export",
                            "نوٹس، چیک لسٹ، پن، کلر ٹیگز اور PDF ایکسپورٹ",
                            "रिच नोट्स, चेकलिस्ट, पिन, रंग और PDF एक्सपोर्ट"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
                Surface(
                    onClick = onToggleArchived,
                    color = Color.White.copy(alpha = if (showArchived) 0.28f else 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${stats.archivedCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NotesHeroStat(
                    label = lang.pick("Active Notes", "فعال نوٹس", "सक्रिय नोट्स"),
                    value = "${stats.totalActive}",
                    modifier = Modifier.weight(1f)
                )
                NotesHeroStat(
                    label = lang.pick("Pinned", "پن شدہ", "पिन"),
                    value = "${stats.pinnedCount}",
                    modifier = Modifier.weight(1f)
                )
                NotesHeroStat(
                    label = lang.pick("Tasks Done", "مکمل کام", "पूर्ण कार्य"),
                    value = if (stats.totalTasks > 0) "${stats.completedTasks}/${stats.totalTasks}" else "0",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NotesHeroStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun NotesSectionHeader(
    title: String,
    count: Int,
    isPinnedHeader: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isPinnedHeader) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun NotesRowGrid(
    rowNotes: List<NoteItem>,
    columnCount: Int,
    onClick: (NoteItem) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onCopy: (NoteItem) -> Unit,
    onShareText: (NoteItem) -> Unit,
    onSharePdf: (NoteItem) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        rowNotes.forEach { note ->
            NoteCard(
                note = note,
                onClick = { onClick(note) },
                onTogglePin = { onTogglePin(note.id) },
                onToggleArchive = { onToggleArchive(note.id) },
                onToggleChecklistItem = { itemId -> onToggleChecklistItem(note.id, itemId) },
                onCopy = { onCopy(note) },
                onShareText = { onShareText(note) },
                onSharePdf = { onSharePdf(note) },
                onDuplicate = { onDuplicate(note.id) },
                onDelete = { onDelete(note.id) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(columnCount - rowNotes.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteItem,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onCopy: () -> Unit,
    onShareText: () -> Unit,
    onSharePdf: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    var previewImageAtt by remember { mutableStateOf<NoteAttachment?>(null) }

    val bg = note.colorTone.cardBg(isDark)
    val border = note.colorTone.cardBorder(isDark)

    previewImageAtt?.let { att ->
        NoteAttachmentImageViewerDialog(
            attachment = att,
            onDismiss = { previewImageAtt = null }
        )
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.testTag("note_card_${note.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar: category pill + pin + menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = note.colorTone.swatchColor().copy(alpha = if (isDark) 0.25f else 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = note.category.localizedLabel(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (note.colorTone == NoteColorTone.DEFAULT) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            note.colorTone.swatchColor()
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = lang.pick("Pin", "پن", "पिन"),
                            tint = if (note.isPinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = lang.pick("Options", "اختیارات", "विकल्प"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                text = { Text(lang.pick("Edit", "ترمیم", "संपादित करें")) },
                                onClick = {
                                    menuExpanded = false
                                    onClick()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                text = {
                                    Text(
                                        if (note.isPinned) {
                                            lang.pick("Unpin", "ان پن کریں", "अनपिन करें")
                                        } else {
                                            lang.pick("Pin to top", "اوپر پن کریں", "ऊपर पिन करें")
                                        }
                                    )
                                }
                                ,
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                text = { Text(lang.pick("Copy", "کاپی", "कॉपी")) },
                                onClick = {
                                    menuExpanded = false
                                    onCopy()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                text = { Text(strings.shareText) },
                                onClick = {
                                    menuExpanded = false
                                    onShareText()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null) },
                                text = { Text(strings.sharePdf) },
                                onClick = {
                                    menuExpanded = false
                                    onSharePdf()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Description, null) },
                                text = { Text(lang.pick("Duplicate", "نقل بنائیں", "डुप्लिकेट")) },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                        null
                                    )
                                },
                                text = {
                                    Text(
                                        if (note.isArchived) {
                                            lang.pick("Unarchive", "آرکائیو ہٹائیں", "अनआर्काइव")
                                        } else {
                                            lang.pick("Archive", "آرکائیو کریں", "आर्काइव")
                                        }
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleArchive()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                text = { Text(strings.deleteLabel, color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            if (note.title.isNotBlank()) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (note.checklist.isEmpty()) 6 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.checklist.isNotEmpty()) {
                val done = note.checklistDoneCount()
                val total = note.checklistTotalCount()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { done.toFloat() / total.coerceAtLeast(1).toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    note.checklist.take(4).forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleChecklistItem(item.id) }
                                .padding(vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isChecked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (item.isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (total > 4) {
                        Text(
                            text = lang.pick(
                                "+${total - 4} more items ($done/$total done)",
                                "+${total - 4} مزید آئٹمز ($done/$total مکمل)",
                                "+${total - 4} और आइटम ($done/$total पूर्ण)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            val images = remember(note.attachments) { note.imageAttachments() }
            val files = remember(note.attachments) { note.fileAttachments() }

            if (images.isNotEmpty()) {
                val firstImg = images.first()
                val previewBitmap = remember(firstImg.localPath) {
                    if (File(firstImg.localPath).exists()) {
                        runCatching {
                            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                            BitmapFactory.decodeFile(firstImg.localPath, opts)?.asImageBitmap()
                        }.getOrNull()
                    } else null
                }
                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("note_card_image_${firstImg.id}")
                            .clickable { previewImageAtt = firstImg }
                    ) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = firstImg.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (images.size > 1) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.62f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "+${images.size - 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (files.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    files.take(2).forEach { fileAtt ->
                        Surface(
                            onClick = { openNoteAttachmentFile(context, fileAtt, lang) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.5f else 0.78f),
                            border = BorderStroke(1.dp, border.copy(alpha = 0.7f)),
                            modifier = Modifier.testTag("note_card_file_${fileAtt.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = fileAtt.name.ifBlank { "File" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (files.size > 2) {
                        Text(
                            text = lang.pick(
                                "+${files.size - 2} more files",
                                "+${files.size - 2} مزید فائلیں",
                                "+${files.size - 2} और फ़ाइलें"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Timestamp footer
            Text(
                text = formatDisplayDateTimeShort(note.updatedAtMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyNotesStateCard(
    hasNotesOverall: Boolean,
    showArchived: Boolean,
    onCreateNote: () -> Unit,
    onCreateChecklist: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Rounded.StickyNote2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = when {
                    showArchived -> lang.pick(
                        "Archive is empty",
                        "آرکائیو خالی ہے",
                        "आर्काइव खाली है"
                    )
                    hasNotesOverall -> lang.pick(
                        "No matching notes",
                        "کوئی ملتا جلتا نوٹ نہیں ملا",
                        "कोई मिलता-जुलता नोट नहीं मिला"
                    )
                    else -> lang.pick(
                        "Start writing your first note",
                        "اپنا پہلا نوٹ لکھنا شروع کریں",
                        "अपना पहला नोट लिखना शुरू करें"
                    )
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = lang.pick(
                    "Save ideas, family shopping lists, wedding tasks, color tags, and checklists completely offline.",
                    "خیالات، خریداری کی فہرست، شادی کے کام، رنگین نوٹس اور چیک لسٹ مکمل طور پر آف لائن محفوظ رکھیں۔",
                    "विचार, ख़रीदारी की सूची, शादी के काम, रंगीन नोट्स और चेकलिस्ट पूरी तरह ऑफ़लाइन सेव रखें।"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!showArchived) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AssistChip(
                        onClick = onCreateNote,
                        leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)) },
                        label = { Text(lang.pick("Create Note", "نوٹ بنائیں", "नोट बनाएँ")) }
                    )
                    AssistChip(
                        onClick = onCreateChecklist,
                        leadingIcon = { Icon(Icons.Rounded.Checklist, null, Modifier.size(18.dp)) },
                        label = { Text(lang.pick("Create Checklist", "چیک لسٹ بنائیں", "चेकलिस्ट बनाएँ")) }
                    )
                }
            }
        }
    }
}
