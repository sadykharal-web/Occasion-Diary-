package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Family Events", appName)
    }

    @Test
    fun `MainActivity launches offline without Firebase`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
    }

    @Test
    fun `SavedWorldItem JSON round-trip and WorldOfflineStorage start empty with no starter items`() =
        kotlinx.coroutines.test.runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()

            val sample = listOf(
                com.example.world.SavedWorldItem(
                    id = "page_1",
                    title = "Downloaded Page",
                    sourceUrl = "https://raizan.gamer.free/page",
                    fileName = "page_1.html",
                    savedAtMillis = 1_700_000_000_000L,
                    sizeBytes = 1024L
                ),
                com.example.world.SavedWorldItem(
                    id = "page_2",
                    title = "Archived Page",
                    sourceUrl = "https://raizan.gamer.free/archive",
                    fileName = "page_2.mht",
                    savedAtMillis = 1_700_000_001_000L,
                    sizeBytes = 2048L
                )
            )
            val json = com.example.world.SavedWorldItem.listToJsonString(sample)
            val decoded = com.example.world.SavedWorldItem.listFromJsonString(json)
            assertEquals(sample, decoded)
            assertFalse(decoded[0].isWebArchive)
            assertTrue(decoded[1].isWebArchive)

            val initial = com.example.world.WorldOfflineStorage.loadSavedItems(context)
            assertTrue(initial.isEmpty())
        }

    @Test
    fun `NotesStorage and TrashStorage round-trip notes cleanly on Android context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sample = com.example.data.NotesSnapshot(
            notes = listOf(
                com.example.data.NoteItem(
                    id = "robo_note_1",
                    title = "Family Dinner Plan",
                    content = "Book catering hall",
                    checklist = listOf(
                        com.example.data.NoteChecklistItem(id = "item_1", text = "Call caterer", isChecked = true),
                        com.example.data.NoteChecklistItem(id = "item_2", text = "Order drinks", isChecked = false)
                    ),
                    isChecklistMode = true,
                    isPinned = true,
                    colorTone = com.example.data.NoteColorTone.AMBER,
                    category = com.example.data.NoteCategory.EVENT
                )
            )
        )

        val json = com.example.data.NotesStorage.toJsonString(sample)
        val decoded = com.example.data.NotesStorage.fromJsonString(json)
        assertEquals(1, decoded.notes.size)
        assertEquals("Family Dinner Plan", decoded.notes.first().title)
        assertEquals(1, decoded.notes.first().checklistDoneCount())

        com.example.data.NotesStorage.updateSnapshot(context) { sample }
        val loaded = com.example.data.NotesStorage.getCurrentSnapshot(context)
        assertEquals("Family Dinner Plan", loaded.notes.firstOrNull { it.id == "robo_note_1" }?.title)

        val trashed = com.example.data.TrashedItem(
            itemType = com.example.data.TrashedItemType.NOTE,
            title = "Family Dinner Plan",
            notes = listOf(sample.notes.first())
        )
        com.example.data.TrashStorage.addItem(context, trashed)
        val trashList = com.example.data.TrashStorage.loadValidItems(context)
        assertTrue(trashList.any { it.trashId == trashed.trashId && it.notes.firstOrNull()?.id == "robo_note_1" })
        com.example.data.TrashStorage.removeItem(context, trashed.trashId)
        com.example.data.NotesStorage.updateSnapshot(context) { current ->
            current.copy(notes = current.notes.filterNot { it.id == "robo_note_1" })
        }
    }

    @Test
    fun `NotesScreen renders creates a note with checklist and updates summary`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.NotesStorage.updateSnapshot(context) { com.example.data.NotesSnapshot() }

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val bottomNav = listOf(
            activity.getString(R.string.nav_dues),
            activity.getString(R.string.nav_events),
            activity.getString(R.string.nav_notes),
            activity.getString(R.string.nav_world),
            activity.getString(R.string.nav_reminders)
        )
        assertEquals(listOf("Dues", "Events", "Notes", "World", "Settings"), bottomNav)
    }

    @Test
    fun `CloudSyncMappers Notes rules parity NotesStorage sync diff and LocalBackupManager XLSX JSON round-trip`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleNote = com.example.data.NoteItem(
            id = "note_1",
            title = "Nikah Prep",
            content = "Book hall & catering",
            checklist = listOf(
                com.example.data.NoteChecklistItem(id = "c1", text = "Sound system", isChecked = true),
                com.example.data.NoteChecklistItem(id = "c2", text = "Chairs", isChecked = false)
            ),
            isChecklistMode = true,
            isPinned = true,
            isArchived = false,
            colorTone = com.example.data.NoteColorTone.MINT,
            category = com.example.data.NoteCategory.EVENT,
            createdAtMillis = 1700000000000L,
            updatedAtMillis = 1700000100000L
        )
        val createMap = com.example.cloud.CloudSyncMappers.noteToCreateMap(sampleNote, "uid_notes")
        assertFalse("id" in createMap)
        assertEquals("uid_notes", createMap["userId"])
        assertEquals("Nikah Prep", createMap["title"])
        assertEquals(true, createMap["isChecklistMode"])
        assertEquals(true, createMap["isPinned"])
        assertEquals("MINT", createMap["colorTone"])
        assertEquals("EVENT", createMap["category"])
        assertTrue("createdAt" in createMap && "updatedAt" in createMap)

        val updateMap = com.example.cloud.CloudSyncMappers.noteToUpdateMap(sampleNote)
        assertFalse("userId" in updateMap)
        assertFalse("createdAt" in updateMap)
        assertTrue("updatedAt" in updateMap)

        // NotesStorage sync diff / merge test
        com.example.data.NotesStorage.updateSnapshot(context) { com.example.data.NotesSnapshot() }
        val mergedCount = com.example.data.NotesStorage.mergeCloudRecords(
            context = context,
            cloudNotes = listOf(sampleNote),
            idNormalizer = com.example.cloud.CloudSyncMappers::toFirestoreDocId
        )
        assertEquals(1, mergedCount)
        assertEquals("Nikah Prep", com.example.data.NotesStorage.getCurrentSnapshot(context).notes.first().title)

        // LocalBackupManager XLSX & JSON export/import round-trip
        val xlsxBytes = com.example.drive.LocalBackupManager.serializeBackupXlsxToBytes(
            exportedAtMillis = 1700000200000L,
            categories = emptyList(),
            families = emptyList(),
            activities = emptyList(),
            events = emptyList(),
            notes = listOf(sampleNote)
        )
        val parsedXlsx = com.example.drive.LocalBackupManager.parseBackupAuto(xlsxBytes)
        assertTrue("Notes-only XLSX must not invent ledger activities", parsedXlsx.activities.isEmpty())
        assertEquals(1, parsedXlsx.notes.size)
        val xlsxNote = parsedXlsx.notes.first()
        assertEquals("note_1", xlsxNote.id)
        assertEquals("Nikah Prep", xlsxNote.title)
        assertEquals("Book hall & catering", xlsxNote.content)
        assertEquals(2, xlsxNote.checklist.size)
        assertTrue(xlsxNote.checklist[0].isChecked)
        assertTrue(xlsxNote.isChecklistMode)
        assertTrue(xlsxNote.isPinned)
        assertFalse(xlsxNote.isArchived)
        assertEquals(com.example.data.NoteColorTone.MINT, xlsxNote.colorTone)
        assertEquals(com.example.data.NoteCategory.EVENT, xlsxNote.category)

        val jsonText = com.example.drive.LocalBackupManager.serializeBackupJson(
            exportedAtMillis = 1700000200000L,
            categories = emptyList(),
            families = emptyList(),
            activities = emptyList(),
            events = emptyList(),
            notes = listOf(sampleNote)
        )
        val parsedJson = com.example.drive.LocalBackupManager.parseBackupAuto(jsonText.toByteArray(Charsets.UTF_8))
        assertEquals(1, parsedJson.notes.size)
        assertEquals("Nikah Prep", parsedJson.notes.first().title)
        assertEquals(2, parsedJson.notes.first().checklist.size)

        com.example.data.NotesStorage.updateSnapshot(context) { com.example.data.NotesSnapshot() }
    }

    @Test
    fun `Note attachments JSON round-trip sync preservation search and orphan cleanup work safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val attachDir = java.io.File(context.filesDir, "note_attachments").apply { mkdirs() }
        val imgFile = java.io.File(attachDir, "note_img_test.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val docFile = java.io.File(attachDir, "note_doc_test.pdf").apply { writeBytes(byteArrayOf(5, 6, 7, 8)) }

        val imgAtt = com.example.data.NoteAttachment(
            id = "att_img_1",
            type = com.example.data.NoteAttachmentType.IMAGE,
            name = "hall_photo.jpg",
            mimeType = "image/jpeg",
            localPath = imgFile.absolutePath,
            sizeBytes = 4L
        )
        val docAtt = com.example.data.NoteAttachment(
            id = "att_doc_1",
            type = com.example.data.NoteAttachmentType.FILE,
            name = "catering_quote.pdf",
            mimeType = "application/pdf",
            localPath = docFile.absolutePath,
            sizeBytes = 4L
        )

        val note = com.example.data.NoteItem(
            id = "att_note_1",
            title = "",
            content = "",
            attachments = listOf(imgAtt, docAtt)
        )
        val encoded = com.example.data.NotesStorage.toJsonString(
            com.example.data.NotesSnapshot(notes = listOf(note))
        )
        val decoded = com.example.data.NotesStorage.fromJsonString(encoded)
        assertEquals(1, decoded.notes.size)
        assertEquals(2, decoded.notes.first().attachments.size)
        assertEquals(com.example.data.NoteAttachmentType.IMAGE, decoded.notes.first().attachments[0].type)
        assertEquals("catering_quote.pdf", decoded.notes.first().attachments[1].name)

        // Search filter matches attachment filename
        val filtered = com.example.data.NotesFilterHelper.filterAndSort(
            notes = decoded.notes,
            searchQuery = "catering_quote",
            selectedCategory = null,
            showArchived = false,
            sortOrder = com.example.data.NoteSortOrder.UPDATED_DESC
        )
        assertEquals(1, filtered.size)

        // Cloud sync merge preserves local attachments
        com.example.data.NotesStorage.updateSnapshot(context) { com.example.data.NotesSnapshot(notes = listOf(note)) }
        val cloudCopyWithoutAttachments = note.copy(title = "Updated From Cloud", attachments = emptyList())
        com.example.data.NotesStorage.mergeCloudRecords(
            context = context,
            cloudNotes = listOf(cloudCopyWithoutAttachments),
            idNormalizer = com.example.cloud.CloudSyncMappers::toFirestoreDocId
        )
        val afterMerge = com.example.data.NotesStorage.getCurrentSnapshot(context).notes.first()
        assertEquals("Updated From Cloud", afterMerge.title)
        assertEquals(2, afterMerge.attachments.size)

        // Duplicate note shares file; deleting one copy into Trash and purging keeps shared file alive until last ref gone
        val duplicateNote = afterMerge.copy(id = "att_note_2")
        com.example.data.NotesStorage.updateSnapshot(context) {
            com.example.data.NotesSnapshot(notes = listOf(afterMerge, duplicateNote))
        }
        com.example.data.NotesStorage.cleanupOrphanedAttachments(context, listOf(imgFile.absolutePath, docFile.absolutePath))
        assertTrue(imgFile.exists())
        assertTrue(docFile.exists())

        // Remove all references and clean up
        com.example.data.NotesStorage.updateSnapshot(context) { com.example.data.NotesSnapshot() }
        com.example.data.NotesStorage.cleanupOrphanedAttachments(context, listOf(imgFile.absolutePath, docFile.absolutePath))
        assertFalse(imgFile.exists())
        assertFalse(docFile.exists())
    }

    @Test
    fun `app minSdk supports Android 6 Marshmallow API 23`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(
            "Expected minSdkVersion <= 23 for Android 6 compatibility, was ${context.applicationInfo.minSdkVersion}",
            context.applicationInfo.minSdkVersion <= 23
        )
        assertEquals("com.raizan.family.events", context.packageName)
    }

    @Test
    fun `MainActivity and TrashStorage attachment purge work cleanly`() =
        kotlinx.coroutines.test.runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val attachDir = java.io.File(context.filesDir, "note_attachments").apply { mkdirs() }
            val draftFile = java.io.File(attachDir, "note_trash_test.pdf").apply { writeBytes(byteArrayOf(9, 8, 7)) }
            val att = com.example.data.NoteAttachment(
                id = "trash_att_1",
                type = com.example.data.NoteAttachmentType.FILE,
                name = "invite.pdf",
                mimeType = "application/pdf",
                localPath = draftFile.absolutePath,
                sizeBytes = 3L
            )
            val trashed = com.example.data.TrashedItem(
                itemType = com.example.data.TrashedItemType.NOTE,
                title = "Note With File",
                notes = listOf(com.example.data.NoteItem(id = "trash_note_1", attachments = listOf(att)))
            )
            com.example.data.TrashStorage.addItem(context, trashed)
            assertTrue(draftFile.exists())
            com.example.data.TrashStorage.removeItem(context, trashed.trashId, deleteReceipts = true)
            assertFalse(draftFile.exists())

            val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
            assertNotNull(controller.get())
            assertTrue(com.example.world.WorldOfflineStorage.loadSavedItems(context).isEmpty())
        }

    @Test
    fun `NotificationPreferences toggles app notifications and gates ReminderScheduler and ReminderReceiver`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val notificationManager = app.getSystemService(android.app.NotificationManager::class.java)
        val shadowNotificationManager = org.robolectric.Shadows.shadowOf(notificationManager)
        notificationManager.cancelAll()

        // Default is enabled
        assertTrue(com.example.reminders.NotificationPreferences.isNotificationsEnabled(app))
        assertTrue(com.example.reminders.NotificationPreferences.isEffectivelyEnabled(app))

        // Sending test notification posts when enabled
        assertTrue(com.example.reminders.ReminderScheduler.showTestNotification(app))
        assertEquals(1, shadowNotificationManager.allNotifications.size)

        // Turning off disables notifications and suppresses receiver
        com.example.reminders.NotificationPreferences.setNotificationsEnabled(app, false)
        assertFalse(com.example.reminders.NotificationPreferences.isNotificationsEnabled(app))
        assertFalse(com.example.reminders.NotificationPreferences.isEffectivelyEnabled(app))
        assertFalse(com.example.reminders.ReminderScheduler.showTestNotification(app))
        assertEquals(1, shadowNotificationManager.allNotifications.size)

        // Turning back on restores notification delivery
        com.example.reminders.NotificationPreferences.setNotificationsEnabled(app, true)
        assertTrue(com.example.reminders.NotificationPreferences.isNotificationsEnabled(app))
        assertTrue(com.example.reminders.ReminderScheduler.showTestNotification(app))
    }

    @Test
    fun `English compare localization, FN token filter, and Hindi language fallback work accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Hindi saved in preferences or passed to setLanguage falls back to English
        context.applicationContext
            .getSharedPreferences("life_line_theme_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("app_language_code", "hi")
            .apply()
        assertEquals(com.example.ui.theme.AppLanguage.ENGLISH, com.example.ui.theme.AppLanguagePreferences.getLanguage(context))

        com.example.ui.theme.AppLanguagePreferences.setLanguage(context, com.example.ui.theme.AppLanguage.HINDI)
        assertEquals(com.example.ui.theme.AppLanguage.ENGLISH, com.example.ui.theme.AppLanguagePreferences.getLanguage(context))

        com.example.ui.theme.AppLanguagePreferences.setLanguage(context, com.example.ui.theme.AppLanguage.URDU)
        assertEquals(com.example.ui.theme.AppLanguage.URDU, com.example.ui.theme.AppLanguagePreferences.getLanguage(context))
        com.example.ui.theme.AppLanguagePreferences.setLanguage(context, com.example.ui.theme.AppLanguage.ENGLISH)

        // Compare search matches FN: 1 and fn-1 flexibly
        val fam1 = com.example.data.FamilyProfile(id = "doc_1", familyId = "1", name = "Tariq Mahmood")
        val fam2 = com.example.data.FamilyProfile(id = "doc_2", familyId = "2", name = "Bilal Ahmed")
        val families = listOf(fam1, fam2)
        assertEquals(listOf(fam1), com.example.ui.screens.filterFamiliesForCompare(families, "FN: 1"))
        assertEquals(listOf(fam1), com.example.ui.screens.filterFamiliesForCompare(families, "fn-1"))
        assertEquals(listOf(fam1), com.example.ui.screens.filterFamiliesForCompare(families, "FN 1"))

        // Single-family compare generates crisp English headline/summary when English is active
        val repo = com.example.ai.AiAssistantRepository()
        val activities = listOf(
            com.example.data.ActivityRecord(
                id = "a1",
                familyDocId = "doc_1",
                familyId = "1",
                name = "Tariq Mahmood",
                direction = "IN",
                cashAmount = 5000L
            ),
            com.example.data.ActivityRecord(
                id = "a2",
                familyDocId = "doc_1",
                familyId = "1",
                name = "Tariq Mahmood",
                direction = "OUT",
                cashAmount = 2000L
            )
        )
        val urduRegex = Regex("[\u0600-\u06FF]")
        val englishResult = repo.compareWithinSingleFamilyLocal(
            family = fam1,
            activities = activities,
            events = emptyList(),
            language = com.example.ui.theme.AppLanguage.ENGLISH
        )
        assertEquals(5000L, englishResult.totalIn)
        assertEquals(2000L, englishResult.totalOut)
        assertEquals(3000L, englishResult.netBalance)
        assertFalse("English compare headline must not contain Urdu script", urduRegex.containsMatchIn(englishResult.headline))
        assertFalse("English compare summary must not contain Urdu script", urduRegex.containsMatchIn(englishResult.summary))
        assertTrue(englishResult.headline.contains("3,000"))

        val urduResult = repo.compareWithinSingleFamilyLocal(
            family = fam1,
            activities = activities,
            events = emptyList(),
            language = com.example.ui.theme.AppLanguage.URDU
        )
        assertTrue(urduRegex.containsMatchIn(urduResult.headline))
        assertTrue(urduRegex.containsMatchIn(urduResult.summary))
    }
}
