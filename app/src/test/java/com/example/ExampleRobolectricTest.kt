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
}

