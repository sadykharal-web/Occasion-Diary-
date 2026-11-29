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
}

