package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.NoteAttachment
import com.example.data.NoteAttachmentType
import com.example.data.NoteCategory
import com.example.data.NoteChecklistItem
import com.example.data.NoteColorTone
import com.example.data.NoteItem
import com.example.data.NotesStorage
import com.example.drive.PdfReportGenerator
import com.example.ui.components.formatDisplayDateTimeShort
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.icons.rounded.AddAPhoto
import com.example.ui.icons.rounded.Archive
import com.example.ui.icons.rounded.ArrowDownward
import com.example.ui.icons.rounded.ArrowUpward
import com.example.ui.icons.rounded.AttachFile
import com.example.ui.icons.rounded.Checklist
import com.example.ui.icons.rounded.ContentCopy
import com.example.ui.icons.rounded.Description
import com.example.ui.icons.rounded.Mic
import com.example.ui.icons.rounded.OpenInNew
import com.example.ui.icons.rounded.Palette
import com.example.ui.icons.rounded.PictureAsPdf
import com.example.ui.icons.rounded.PushPin
import com.example.ui.icons.rounded.Unarchive
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorDialog(
    initialNote: NoteItem?,
    startInChecklistMode: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
    onDuplicate: ((String) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current

    var title by remember(initialNote) { mutableStateOf(initialNote?.title ?: "") }
    var content by remember(initialNote) { mutableStateOf(initialNote?.content ?: "") }
    val checklistItems = remember(initialNote) {
        mutableStateListOf<NoteChecklistItem>().apply {
            addAll(initialNote?.checklist ?: emptyList())
        }
    }
    val attachmentItems = remember(initialNote) {
        mutableStateListOf<NoteAttachment>().apply {
            addAll(initialNote?.attachments ?: emptyList())
        }
    }
    val draftCreatedAttachmentPaths = remember(initialNote) { mutableListOf<String>() }
    var previewingImageAttachment by remember { mutableStateOf<NoteAttachment?>(null) }
    var newChecklistInput by remember { mutableStateOf("") }
    var showChecklistSection by remember(initialNote, startInChecklistMode) {
        mutableStateOf(
            initialNote?.let { it.isChecklistMode || it.checklist.isNotEmpty() } ?: startInChecklistMode
        )
    }
    var isPinned by remember(initialNote) { mutableStateOf(initialNote?.isPinned ?: false) }
    var isArchived by remember(initialNote) { mutableStateOf(initialNote?.isArchived ?: false) }
    var colorTone by remember(initialNote) { mutableStateOf(initialNote?.colorTone ?: NoteColorTone.DEFAULT) }
    var category by remember(initialNote) { mutableStateOf(initialNote?.category ?: NoteCategory.PERSONAL) }
    var showColorBar by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val dismissWithCleanup: () -> Unit = {
        if (draftCreatedAttachmentPaths.isNotEmpty()) {
            NotesStorage.cleanupOrphanedAttachments(context.applicationContext, draftCreatedAttachmentPaths)
            draftCreatedAttachmentPaths.clear()
        }
        onDismiss()
    }

    val pickPictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    NotesStorage.saveImageAttachment(context.applicationContext, uri)
                }
                if (saved != null) {
                    attachmentItems.add(saved)
                    draftCreatedAttachmentPaths.add(saved.localPath)
                } else {
                    Toast.makeText(
                        context,
                        lang.pick(
                            "Could not attach picture.",
                            "تصویر منسلک نہیں ہو سکی۔",
                            "फ़ोटो नहीं जुड़ सकी।"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    NotesStorage.saveFileAttachment(context.applicationContext, uri)
                }
                if (saved != null) {
                    attachmentItems.add(saved)
                    draftCreatedAttachmentPaths.add(saved.localPath)
                } else {
                    Toast.makeText(
                        context,
                        lang.pick(
                            "Could not attach file.",
                            "فائل شامل نہیں ہو سکی۔",
                            "फ़ाइल नहीं जुड़ सकी।"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val voiceTitleLauncher = rememberVoiceInputLauncher(
        prompt = lang.pick("Speak note title", "نوٹ کا عنوان بولیں", "नोट का शीर्षक बोलें")
    ) { spoken ->
        title = if (title.isBlank()) spoken else "$title $spoken"
    }

    val voiceBodyLauncher = rememberVoiceInputLauncher(
        prompt = lang.pick("Speak note text", "نوٹ کا متن بولیں", "नोट की सामग्री बोलें")
    ) { spoken ->
        if (showChecklistSection && content.isBlank()) {
            checklistItems.add(NoteChecklistItem(id = UUID.randomUUID().toString(), text = spoken))
        } else {
            content = if (content.isBlank()) spoken else "${content.trimEnd()}\n$spoken"
        }
    }

    val cardBg = colorTone.cardBg(isDark)
    val wordCount = remember(title, content, checklistItems.toList()) {
        val text = buildString {
            append(title)
            append(' ')
            append(content)
            checklistItems.forEach {
                append(' ')
                append(it.text)
            }
        }.trim()
        if (text.isEmpty()) 0 else text.split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val charCount = remember(title, content, checklistItems.toList()) {
        title.length + content.length + checklistItems.sumOf { it.text.length }
    }

    fun addChecklistItemFromInput() {
        val clean = newChecklistInput.trim()
        if (clean.isNotEmpty()) {
            checklistItems.add(NoteChecklistItem(id = UUID.randomUUID().toString(), text = clean))
            newChecklistInput = ""
            showChecklistSection = true
        }
    }

    fun buildPreviewNote(): NoteItem {
        val now = System.currentTimeMillis()
        return NoteItem(
            id = initialNote?.id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            content = content.trimEnd(),
            checklist = checklistItems.mapNotNull { item ->
                val clean = item.text.trim()
                if (clean.isEmpty()) null else item.copy(text = clean)
            },
            attachments = attachmentItems.toList(),
            isChecklistMode = showChecklistSection,
            isPinned = isPinned,
            isArchived = isArchived,
            colorTone = colorTone,
            category = category,
            createdAtMillis = initialNote?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
    }

    previewingImageAttachment?.let { att ->
        NoteAttachmentImageViewerDialog(
            attachment = att,
            onDismiss = { previewingImageAttachment = null }
        )
    }

    Dialog(
        onDismissRequest = dismissWithCleanup,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = cardBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardBg),
                    navigationIcon = {
                        IconButton(
                            onClick = dismissWithCleanup,
                            modifier = Modifier.testTag("note_editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.cancelLabel
                            )
                        }
                    },
                    title = {
                        Text(
                            text = if (initialNote == null) {
                                lang.pick("New Note", "نیا نوٹ", "नया नोट")
                            } else {
                                lang.pick("Edit Note", "نوٹ میں ترمیم", "नोट संपादित करें")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { isPinned = !isPinned },
                            modifier = Modifier.testTag("note_editor_pin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = lang.pick("Pin", "پن", "पिन"),
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showChecklistSection = !showChecklistSection },
                            modifier = Modifier.testTag("note_editor_checklist_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = lang.pick("Checklist", "چیک لسٹ", "चेकलिस्ट"),
                                tint = if (showChecklistSection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showColorBar = !showColorBar },
                            modifier = Modifier.testTag("note_editor_color_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = lang.pick("Color", "رنگ", "रंग"),
                                tint = if (colorTone != NoteColorTone.DEFAULT) colorTone.swatchColor() else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.testTag("note_editor_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = lang.pick("More options", "مزید اختیارات", "अधिक विकल्प")
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    text = { Text(lang.pick("Copy Text", "متن کاپی کریں", "टेक्स्ट कॉपी करें")) },
                                    onClick = {
                                        showMoreMenu = false
                                        val shareText = buildPreviewNote().toShareText(lang)
                                        clipboard.setText(AnnotatedString(shareText))
                                        Toast.makeText(
                                            context,
                                            lang.pick("Copied to clipboard", "کلپ بورڈ پر کاپی ہو گیا", "क्लिपबोर्ड पर कॉपी हुआ"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    text = { Text(strings.shareText) },
                                    onClick = {
                                        showMoreMenu = false
                                        PdfReportGenerator.shareNoteText(context, buildPreviewNote(), lang)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null) },
                                    text = { Text(strings.exportPdfReport) },
                                    onClick = {
                                        showMoreMenu = false
                                        PdfReportGenerator.shareNotePdf(context, buildPreviewNote(), lang)
                                            .onFailure {
                                                Toast.makeText(
                                                    context,
                                                    it.localizedMessage ?: "PDF failed",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                            null
                                        )
                                    },
                                    text = {
                                        Text(
                                            if (isArchived) {
                                                lang.pick("Unarchive", "آرکائیو سے نکالیں", "अनआर्काइव करें")
                                            } else {
                                                lang.pick("Archive", "آرکائیو کریں", "आर्काइव करें")
                                            }
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        isArchived = !isArchived
                                        if (isArchived) isPinned = false
                                    }
                                )
                                if (initialNote != null && onDuplicate != null) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.Description, null) },
                                        text = { Text(lang.pick("Duplicate Note", "نقل بنائیں", "डुप्लिकेट बनाएँ")) },
                                        onClick = {
                                            showMoreMenu = false
                                            onDuplicate(initialNote.id)
                                            dismissWithCleanup()
                                        }
                                    )
                                }
                                if (initialNote != null && onDelete != null) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        text = {
                                            Text(
                                                strings.deleteLabel,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onDelete(initialNote.id)
                                            dismissWithCleanup()
                                        }
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                addChecklistItemFromInput()
                                val hasAny = title.trim().isNotEmpty() ||
                                    content.trim().isNotEmpty() ||
                                    checklistItems.any { it.text.trim().isNotEmpty() } ||
                                    attachmentItems.isNotEmpty()
                                if (!hasAny) {
                                    Toast.makeText(
                                        context,
                                        lang.pick(
                                            "Enter a title, note text, checklist item, or attachment first.",
                                            "پہلے عنوان، متن، چیک لسٹ آئٹم یا فائل/تصویر شامل کریں۔",
                                            "कृपया पहले शीर्षक, नोट, चेकलिस्ट या फ़ाइल/फ़ोटो जोड़ें।"
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    onSave(
                                        title,
                                        content,
                                        checklistItems.toList(),
                                        showChecklistSection,
                                        isPinned,
                                        isArchived,
                                        colorTone,
                                        category,
                                        attachmentItems.toList()
                                    )
                                }
                            },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("note_editor_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.saveLabel)
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    color = cardBg.copy(alpha = 0.96f),
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = colorTone.cardBorder(isDark).copy(alpha = 0.5f))
                        if (showColorBar) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NoteColorTone.entries.forEach { tone ->
                                    val selected = tone == colorTone
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clickable { colorTone = tone }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(tone.cardBg(isDark))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.5.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else tone.swatchColor(),
                                                    shape = CircleShape
                                                )
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = tone.localizedName(lang),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = tone.localizedName(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = colorTone.cardBorder(isDark).copy(alpha = 0.4f))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.pick(
                                    "$wordCount words • $charCount chars",
                                    "$wordCount الفاظ • $charCount حروف",
                                    "$wordCount शब्द • $charCount अक्षर"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val timeLabel = if (initialNote != null) {
                                lang.pick(
                                    "Edited ${formatDisplayDateTimeShort(initialNote.updatedAtMillis)}",
                                    "ترمیم ${formatDisplayDateTimeShort(initialNote.updatedAtMillis)}",
                                    "संपादित ${formatDisplayDateTimeShort(initialNote.updatedAtMillis)}"
                                )
                            } else {
                                lang.pick("Draft • Offline", "ڈرافٹ • آف لائن", "ड्राफ़्ट • ऑफ़लाइन")
                            }
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Category selector chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.localizedLabel(lang)) }
                            )
                        }
                    }

                    // Title input + Voice button
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(lang.pick("Title", "عنوان", "शीर्षक")) },
                        placeholder = {
                            Text(
                                lang.pick(
                                    "Write a clear note title...",
                                    "نوٹ کا عنوان لکھیں...",
                                    "नोट का शीर्षक लिखें..."
                                )
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = voiceTitleLauncher) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = strings.voiceInputHint
                                )
                            }
                        },
                        textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = colorTone.cardBorder(isDark)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input")
                    )

                    // Rich Body Text input + Voice append button
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text(lang.pick("Note Details", "نوٹ کی تفصیل", "नोट का विवरण")) },
                        placeholder = {
                            Text(
                                lang.pick(
                                    "Write thoughts, family plans, lists, reminders, or shopping notes...",
                                    "اپنے نوٹس، فیملی پلان، فہرستیں یا اہم باتیں لکھیں...",
                                    "अपने नोट्स, परिवार की योजना, सूची या ज़रूरी बातें लिखें..."
                                )
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = voiceBodyLauncher) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = strings.voiceInputHint
                                )
                            }
                        },
                        minLines = if (showChecklistSection) 4 else 8,
                        maxLines = 24,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = colorTone.cardBorder(isDark)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_content_input")
                    )

                    // Attach Picture & Add File actions + Attachment previews
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                pickPictureLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("note_editor_attach_picture_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lang.pick(
                                    en = "Attach Picture",
                                    ur = "تصویر شامل کریں",
                                    hi = "फ़ोटो जोड़ें"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = { pickFileLauncher.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("note_editor_add_file_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lang.pick(
                                    en = "Add File",
                                    ur = "فائل شامل کریں",
                                    hi = "फ़ाइल जोड़ें"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (attachmentItems.isNotEmpty()) {
                        val images = attachmentItems.filter { it.type == NoteAttachmentType.IMAGE }
                        val files = attachmentItems.filter { it.type == NoteAttachmentType.FILE }

                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.5f else 0.72f),
                            border = BorderStroke(1.dp, colorTone.cardBorder(isDark)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = lang.pick(
                                        "Attachments (${attachmentItems.size})",
                                        "منسلک فائلیں (${attachmentItems.size})",
                                        "अटैचमेंट (${attachmentItems.size})"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                if (images.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        images.forEach { img ->
                                            val thumbBitmap = remember(img.localPath) {
                                                if (img.localPath.isNotBlank() && File(img.localPath).exists()) {
                                                    runCatching {
                                                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                                        BitmapFactory.decodeFile(img.localPath, opts)?.asImageBitmap()
                                                    }.getOrNull()
                                                } else null
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(92.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .clickable { previewingImageAttachment = img }
                                            ) {
                                                if (thumbBitmap != null) {
                                                    Image(
                                                        bitmap = thumbBitmap,
                                                        contentDescription = img.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AddAPhoto,
                                                            contentDescription = img.name,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { attachmentItems.remove(img) },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(48.dp)
                                                        .testTag("note_remove_attachment_${img.id}")
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.65f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = strings.deleteLabel,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                files.forEach { fileAtt ->
                                    val isPdf = fileAtt.mimeType.contains("pdf", ignoreCase = true) ||
                                        fileAtt.name.endsWith(".pdf", ignoreCase = true)
                                    Surface(
                                        onClick = { openNoteAttachmentFile(context, fileAtt, lang) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = fileAtt.name.ifBlank { "File" },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${NotesStorage.formatFileSize(fileAtt.sizeBytes)} • ${
                                                        lang.pick("Tap to open", "کھولنے کے لیے ٹیپ کریں", "खोलने के लिए टैप करें")
                                                    }",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            IconButton(
                                                onClick = { attachmentItems.remove(fileAtt) },
                                                modifier = Modifier.testTag("note_remove_attachment_${fileAtt.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = strings.deleteLabel,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Checklist Builder
                    if (showChecklistSection) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.5f else 0.72f),
                            border = BorderStroke(1.dp, colorTone.cardBorder(isDark)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val doneCount = checklistItems.count { it.isChecked }
                                val totalCount = checklistItems.size
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Checklist,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = lang.pick(
                                                "Checklist ($doneCount/$totalCount)",
                                                "چیک لسٹ ($doneCount/$totalCount)",
                                                "चेकलिस्ट ($doneCount/$totalCount)"
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (doneCount > 0) {
                                        TextButton(
                                            onClick = { checklistItems.removeAll { it.isChecked } }
                                        ) {
                                            Text(
                                                lang.pick("Clear Done", "مکمل ہٹائیں", "पूर्ण हटाएँ"),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }

                                if (totalCount > 0) {
                                    LinearProgressIndicator(
                                        progress = { doneCount.toFloat() / totalCount.toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }

                                // Add new item row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newChecklistInput,
                                        onValueChange = { newChecklistInput = it },
                                        placeholder = {
                                            Text(
                                                lang.pick(
                                                    "Add task or item...",
                                                    "نیا کام یا آئٹم لکھیں...",
                                                    "नया कार्य या आइटम जोड़ें..."
                                                )
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { addChecklistItemFromInput() }),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("note_checklist_new_input")
                                    )
                                    Surface(
                                        onClick = { addChecklistItemFromInput() },
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("note_checklist_add_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = lang.pick("Add Item", "شامل کریں", "जोड़ें"),
                                                tint = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }

                                checklistItems.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Checkbox(
                                            checked = item.isChecked,
                                            onCheckedChange = { checked ->
                                                checklistItems[idx] = item.copy(isChecked = checked)
                                            }
                                        )
                                        OutlinedTextField(
                                            value = item.text,
                                            onValueChange = { nextText ->
                                                checklistItems[idx] = item.copy(text = nextText)
                                            },
                                            singleLine = false,
                                            maxLines = 2,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (checklistItems.size > 1) {
                                            Column {
                                                if (idx > 0) {
                                                    IconButton(
                                                        onClick = {
                                                            val prev = checklistItems[idx - 1]
                                                            checklistItems[idx - 1] = checklistItems[idx]
                                                            checklistItems[idx] = prev
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.ArrowUpward,
                                                            contentDescription = lang.pick("Move up", "اوپر", "ऊपर"),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                if (idx < checklistItems.lastIndex) {
                                                    IconButton(
                                                        onClick = {
                                                            val next = checklistItems[idx + 1]
                                                            checklistItems[idx + 1] = checklistItems[idx]
                                                            checklistItems[idx] = next
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.ArrowDownward,
                                                            contentDescription = lang.pick("Move down", "نیچے", "नीचे"),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { checklistItems.removeAt(idx) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = strings.deleteLabel,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

internal fun openNoteAttachmentFile(
    context: Context,
    attachment: NoteAttachment,
    lang: com.example.ui.theme.AppLanguage
) {
    val file = File(attachment.localPath)
    if (!file.exists()) {
        Toast.makeText(
            context,
            lang.pick("File not found on device.", "فائل ڈیوائس پر موجود نہیں ہے۔", "फ़ाइल डिवाइस पर नहीं मिली।"),
            Toast.LENGTH_SHORT
        ).show()
        return
    }
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = attachment.mimeType.ifBlank { NotesStorage.guessMimeTypeFromName(attachment.name) }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(viewIntent)
        } catch (_: ActivityNotFoundException) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(
                    shareIntent,
                    lang.pick("Open or Share File", "فائل کھولیں یا شیئر کریں", "फ़ाइल खोलें या शेयर करें")
                )
            )
        }
    }.onFailure {
        Toast.makeText(
            context,
            lang.pick("Unable to open file.", "فائل کھولی نہیں جا سکی۔", "फ़ाइल नहीं खुल सकी।"),
            Toast.LENGTH_SHORT
        ).show()
    }
}

@Composable
internal fun NoteAttachmentImageViewerDialog(
    attachment: NoteAttachment,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val fullBitmap = remember(attachment.localPath) {
        runCatching { BitmapFactory.decodeFile(attachment.localPath)?.asImageBitmap() }.getOrNull()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.94f),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = attachment.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .align(Alignment.Center)
                    )
                } else {
                    Text(
                        text = lang.pick("Picture not found", "تصویر دستیاب نہیں ہے", "फ़ोटो नहीं मिली"),
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { openNoteAttachmentFile(context, attachment, lang) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = lang.pick("Share", "شیئر", "शेयर"),
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = lang.pick("Close", "بند کریں", "बंद करें"),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
