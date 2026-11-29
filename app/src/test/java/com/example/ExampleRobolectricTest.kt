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
    fun `SavedWorldItem JSON round-trip and WorldOfflineStorage persist reading pages and games locally`() =
        kotlinx.coroutines.test.runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()

            val sample = listOf(
                com.example.world.SavedWorldItem(
                    id = "read_1",
                    title = "Offline Guide",
                    sourceUrl = "https://raizan.gamer.free/guide",
                    type = com.example.world.OfflineItemType.READING_PAGE,
                    fileName = "read_1.html",
                    summary = "Guide summary",
                    savedAtMillis = 1_700_000_000_000L,
                    sizeBytes = 1024L,
                    isStarterPack = false
                ),
                com.example.world.SavedWorldItem(
                    id = "game_1",
                    title = "Archived Game",
                    sourceUrl = "https://raizan.gamer.free/game",
                    type = com.example.world.OfflineItemType.GAME,
                    fileName = "game_1.mht",
                    summary = "Game summary",
                    savedAtMillis = 1_700_000_001_000L,
                    sizeBytes = 2048L,
                    isStarterPack = true
                )
            )
            val json = com.example.world.SavedWorldItem.listToJsonString(sample)
            val decoded = com.example.world.SavedWorldItem.listFromJsonString(json)
            assertEquals(sample, decoded)
            assertFalse(decoded[0].isWebArchive)
            assertTrue(decoded[1].isWebArchive)

            val seeded = com.example.world.WorldOfflineStorage.loadOrSeedSavedItems(context)
            assertTrue(seeded.any { it.type == com.example.world.OfflineItemType.READING_PAGE })
            assertTrue(seeded.any { it.type == com.example.world.OfflineItemType.GAME })

            val custom = com.example.world.WorldOfflineStorage.saveCustomReadingPage(
                context = context,
                title = "Family Notes",
                bodyText = "Keep track of upcoming family events offline."
            ).getOrThrow()
            val savedHtml = com.example.world.WorldOfflineStorage.readSavedHtml(context, custom)
            assertNotNull(savedHtml)
            assertTrue(savedHtml!!.contains("Keep track of upcoming family events offline."))

            val afterDelete = com.example.world.WorldOfflineStorage.deleteSavedItem(context, custom.id)
            assertFalse(afterDelete.any { it.id == custom.id })

            val restored = com.example.world.WorldOfflineStorage.restoreStarterPack(context)
            assertTrue(restored.any { it.id == "starter_game_2048" })
            assertTrue(restored.any { it.id == "starter_read_neondra_guide" })
        }
}

