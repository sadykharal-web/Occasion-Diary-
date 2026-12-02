package com.example

import com.example.ai.AiAssistantRepository
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.EventEntry
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.ui.components.formatNeondraAmount
import com.example.ui.components.formatReminderOffsetLabel
import com.example.ui.screens.UpcomingOccasionItem
import com.example.ui.screens.buildUpcomingOccasionItems
import com.example.ui.screens.formatKgGiftItem
import com.example.ui.screens.formatRelativeDayBadge
import com.example.ui.screens.formatSuitGiftItem
import com.example.ui.screens.localDayStartMillis
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.EnglishStrings
import com.example.ui.theme.HindiStrings
import com.example.ui.theme.UrduStrings
import com.example.ui.theme.localizedDirectionLabel
import com.example.ui.theme.localizedEventTypeLabel
import com.example.ui.theme.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class LedgerLogicTest {

    @Test
    fun `ActivityDirection fromWire handles valid and unknown values safely`() {
        assertEquals(ActivityDirection.IN, ActivityDirection.fromWire("IN"))
        assertEquals(ActivityDirection.IN, ActivityDirection.fromWire("in"))
        assertEquals(ActivityDirection.OUT, ActivityDirection.fromWire("OUT"))
        assertEquals(ActivityDirection.OUT, ActivityDirection.fromWire("unknown_value"))
        assertEquals(ActivityDirection.OUT, ActivityDirection.fromWire(null))
    }

    @Test
    fun `formatNeondraAmount formats numbers with commas`() {
        assertEquals("5,000", formatNeondraAmount(5000L))
        assertEquals("20,000", formatNeondraAmount(20000L))
        assertEquals("0", formatNeondraAmount(0L))
    }

    @Test
    fun `formatReminderOffsetLabel returns English labels`() {
        assertEquals("At event time", formatReminderOffsetLabel(0L))
        assertEquals("1 hour before", formatReminderOffsetLabel(60L))
        assertEquals("1 day before", formatReminderOffsetLabel(1440L))
    }

    @Test
    fun `EventEntry stores title date and description defaults properly`() {
        val event = EventEntry(
            id = "evt_1",
            userId = "user_1",
            title = "Family Dinner",
            description = "Annual family dinner at Pearl Hall",
            eventDateMillis = 1764000000000L,
            category = "Dinner"
        )
        assertEquals("Family Dinner", event.title)
        assertEquals("Annual family dinner at Pearl Hall", event.description)
        assertEquals(1764000000000L, event.eventDateMillis)
        assertEquals("Dinner", event.category)
    }

    @Test
    fun `buildUpcomingOccasionItems sorts upcoming occasions ascending and respects toggle`() {
        val now = 1_764_000_000_000L
        val todayNoon = localDayStartMillis(now) + TimeUnit.HOURS.toMillis(12)
        val tomorrow = todayNoon + TimeUnit.DAYS.toMillis(1)
        val nextWeek = todayNoon + TimeUnit.DAYS.toMillis(7)
        val lastWeek = todayNoon - TimeUnit.DAYS.toMillis(7)

        val events = listOf(
            EventEntry(id = "e_next", title = "Next Week Event", eventDateMillis = nextWeek, category = "Wedding"),
            EventEntry(id = "e_past", title = "Past Event", eventDateMillis = lastWeek, category = "Wedding"),
            EventEntry(id = "e_tomorrow", title = "Tomorrow Event", eventDateMillis = tomorrow, category = "Dinner")
        )
        val activities = listOf(
            ActivityRecord(id = "a_today", name = "Ali Khan", eventType = "Walima", eventDateMillis = todayNoon),
            ActivityRecord(id = "a_past", name = "Old Entry", eventType = "Wedding", eventDateMillis = lastWeek)
        )

        val upcomingOnly = buildUpcomingOccasionItems(
            events = events,
            activities = activities,
            showAllSavedEvents = false,
            searchQuery = "",
            selectedCategoryFilter = null,
            nowMillis = now
        )
        assertEquals(3, upcomingOnly.size)
        assertTrue(upcomingOnly[0] is UpcomingOccasionItem.Activity)
        assertEquals("event_e_tomorrow", upcomingOnly[1].uniqueKey)
        assertEquals("event_e_next", upcomingOnly[2].uniqueKey)

        val allSaved = buildUpcomingOccasionItems(
            events = events,
            activities = activities,
            showAllSavedEvents = true,
            searchQuery = "",
            selectedCategoryFilter = null,
            nowMillis = now
        )
        assertEquals(4, allSaved.size)
        assertEquals("event_e_past", allSaved.first().uniqueKey)
    }

    @Test
    fun `formatRelativeDayBadge produces clear relative English labels`() {
        val now = 1_764_000_000_000L
        val today = localDayStartMillis(now) + TimeUnit.HOURS.toMillis(10)
        assertEquals("Today", formatRelativeDayBadge(today, now))
        assertEquals("Tomorrow", formatRelativeDayBadge(today + TimeUnit.DAYS.toMillis(1), now))
        assertEquals("In 5 days", formatRelativeDayBadge(today + TimeUnit.DAYS.toMillis(5), now))
        assertEquals("Past", formatRelativeDayBadge(today - TimeUnit.DAYS.toMillis(2), now))
    }

    @Test
    fun `FamilyIdentityMatcher matches exact 3 fields and assigns distinct FN otherwise`() {
        val existingFamilies = listOf(
            FamilyProfile(
                id = "fam_1",
                familyId = "1",
                name = "Ali Raza",
                fatherName = "Muhammad Ramzan",
                address = "Kot Ramzan"
            )
        )

        val sameFamily = FamilyIdentityMatcher.resolveForActivity(
            name = "  ali   raza ",
            fatherName = "muhammad ramzan",
            address = "  kot  ramzan ",
            requestedFn = "",
            existingFamilies = existingFamilies,
            existingActivities = emptyList()
        )
        assertTrue(sameFamily.matchedExisting)
        assertEquals("fam_1", sameFamily.familyProfile.id)
        assertEquals("1", sameFamily.familyProfile.familyId)

        val differentFather = FamilyIdentityMatcher.resolveForActivity(
            name = "Ali Raza",
            fatherName = "Ghulam Rasool",
            address = "Kot Ramzan",
            requestedFn = "",
            existingFamilies = existingFamilies,
            existingActivities = emptyList()
        )
        assertFalse(differentFather.matchedExisting)
        assertNotEquals("fam_1", differentFather.familyProfile.id)
        assertEquals("2", differentFather.familyProfile.familyId)

        val differentAddress = FamilyIdentityMatcher.resolveForActivity(
            name = "Ali Raza",
            fatherName = "Muhammad Ramzan",
            address = "Lahore",
            requestedFn = "1",
            existingFamilies = existingFamilies,
            existingActivities = emptyList()
        )
        assertFalse(differentAddress.matchedExisting)
        assertNotEquals("fam_1", differentAddress.familyProfile.id)
        assertEquals("2", differentAddress.familyProfile.familyId)
    }

    @Test
    fun `offline smart search matches families upcoming occasions and highest In balance`() {
        val repo = AiAssistantRepository()
        val now = System.currentTimeMillis()
        val families = listOf(
            FamilyProfile(id = "f1", familyId = "101", name = "Ali Khan", address = "Lahore"),
            FamilyProfile(id = "f2", familyId = "102", name = "Bilal Ahmed", address = "Karachi")
        )
        val activities = listOf(
            ActivityRecord(id = "a1", familyDocId = "f1", familyId = "101", name = "Ali Khan", direction = "IN", neondraAmount = 15000L, eventType = "Wedding", eventDateMillis = now),
            ActivityRecord(id = "a2", familyDocId = "f2", familyId = "102", name = "Bilal Ahmed", direction = "OUT", neondraAmount = 8000L, eventType = "Walima", eventDateMillis = now)
        )
        val events = listOf(
            EventEntry(id = "e1", title = "Ali Wedding", eventDateMillis = now + TimeUnit.DAYS.toMillis(3), category = "Wedding"),
            EventEntry(id = "e2", title = "Past Function", eventDateMillis = now - TimeUnit.DAYS.toMillis(5), category = "Dinner")
        )

        val highestInResult = repo.searchFamiliesAndEvents("Who has the highest In balance?", families, activities, events).getOrThrow()
        assertEquals(listOf("f1"), highestInResult.matchedFamilyIds)

        val highestInUrduResult = repo.searchFamiliesAndEvents("سب سے زیادہ آمدن کس خاندان کی ہے؟", families, activities, events).getOrThrow()
        assertEquals(listOf("f1"), highestInUrduResult.matchedFamilyIds)

        val upcomingResult = repo.searchFamiliesAndEvents("upcoming events", families, activities, events).getOrThrow()
        assertEquals(listOf("e1"), upcomingResult.matchedEventIds)

        val upcomingUrduResult = repo.searchFamiliesAndEvents("آنے والی تقریبات", families, activities, events).getOrThrow()
        assertEquals(listOf("e1"), upcomingUrduResult.matchedEventIds)
    }

    @Test
    fun `offline balance comparison calculates exact In Out and Net totals`() {
        val repo = AiAssistantRepository()
        val fam1 = FamilyProfile(id = "f1", familyId = "101", name = "Ali Khan")
        val fam2 = FamilyProfile(id = "f2", familyId = "102", name = "Bilal Ahmed")
        val activities = listOf(
            ActivityRecord(id = "a1", familyDocId = "f1", name = "Ali Khan", direction = "IN", neondraAmount = 20000L),
            ActivityRecord(id = "a2", familyDocId = "f1", name = "Ali Khan", direction = "OUT", neondraAmount = 5000L),
            ActivityRecord(id = "a3", familyDocId = "f2", name = "Bilal Ahmed", direction = "OUT", neondraAmount = 10000L)
        )

        val comparison = repo.compareFamilyBalances(listOf(fam1, fam2), activities, emptyList()).getOrThrow()
        assertEquals("Ali Khan", comparison.higherNetFamilyName)
        val aliStats = comparison.familyBreakdowns.first { it.familyDocId == "f1" }
        assertEquals(20000L, aliStats.totalIn)
        assertEquals(5000L, aliStats.totalOut)
        assertEquals(15000L, aliStats.netBalance)

        val followUpUrdu = repo.answerMultiFamilyFollowUpOffline("Which family has highest In?", comparison)
        assertTrue(followUpUrdu.contains("Ali Khan"))
        assertTrue(followUpUrdu.contains("آمدن"))
    }

    @Test
    fun `single family In vs Out comparison and follow-up Urdu answers work accurately`() {
        val repo = AiAssistantRepository()
        val fam = FamilyProfile(id = "f1", familyId = "101", name = "Ali Khan")
        val activities = listOf(
            ActivityRecord(id = "a1", familyDocId = "f1", name = "Ali Khan", direction = "IN", neondraAmount = 25000L, eventType = "Wedding"),
            ActivityRecord(id = "a2", familyDocId = "f1", name = "Ali Khan", direction = "IN", neondraAmount = 5000L, eventType = "Dinner"),
            ActivityRecord(id = "a3", familyDocId = "f1", name = "Ali Khan", direction = "OUT", neondraAmount = 12000L, eventType = "Wedding")
        )

        val singleCmp = repo.compareWithinSingleFamilyLocal(fam, activities, emptyList())
        assertEquals(30000L, singleCmp.totalIn)
        assertEquals(12000L, singleCmp.totalOut)
        assertEquals(18000L, singleCmp.netBalance)
        assertEquals(2, singleCmp.inEntries.size)
        assertEquals(1, singleCmp.outEntries.size)
        val weddingBreakdown = singleCmp.categoryBreakdowns.first { it.categoryName == "Wedding" }
        assertEquals(25000L, weddingBreakdown.totalIn)
        assertEquals(12000L, weddingBreakdown.totalOut)
        assertEquals(13000L, weddingBreakdown.netBalance)

        val followUpUrdu = repo.answerSingleFamilyFollowUpOffline("How much should I give next?", singleCmp)
        assertTrue(followUpUrdu.contains("18,000"))
        assertTrue(followUpUrdu.contains("روپے"))
        assertTrue(singleCmp.insights.isEmpty())
    }

    @Test
    fun `filterLedgerActivities filters In and Out entries by inclusive date range`() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 1, 9, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nov1Morning = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 10, 14, 30, 0)
        val nov10Afternoon = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 15, 23, 50, 0)
        val nov15LateNight = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 20, 8, 0, 0)
        val nov20Morning = cal.timeInMillis

        val records = listOf(
            ActivityRecord(id = "r1", name = "A", direction = "IN", neondraAmount = 1000L, eventDateMillis = nov1Morning),
            ActivityRecord(id = "r2", name = "B", direction = "IN", neondraAmount = 2000L, eventDateMillis = nov10Afternoon),
            ActivityRecord(id = "r3", name = "C", direction = "OUT", neondraAmount = 3000L, eventDateMillis = nov15LateNight),
            ActivityRecord(id = "r4", name = "D", direction = "OUT", neondraAmount = 4000L, eventDateMillis = nov20Morning)
        )

        cal.set(2026, java.util.Calendar.NOVEMBER, 10, 0, 0, 0)
        val rangeStart = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 15, 0, 0, 0)
        val rangeEnd = cal.timeInMillis

        val rangeFilter = com.example.ui.viewmodel.DateRangeFilter(
            startDateMillis = rangeStart,
            endDateMillis = rangeEnd
        )

        val allInPeriod = com.example.ui.screens.filterLedgerActivities(
            activities = records,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.ALL,
            selectedAddress = null,
            selectedCategoryFilter = null,
            dateRangeFilter = rangeFilter
        )
        assertEquals(listOf("r3", "r2"), allInPeriod.map { it.id })

        val inOnlyInPeriod = com.example.ui.screens.filterLedgerActivities(
            activities = records,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.IN,
            selectedAddress = null,
            selectedCategoryFilter = null,
            dateRangeFilter = rangeFilter
        )
        assertEquals(listOf("r2"), inOnlyInPeriod.map { it.id })

        val outOnlyInPeriod = com.example.ui.screens.filterLedgerActivities(
            activities = records,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.OUT,
            selectedAddress = null,
            selectedCategoryFilter = null,
            dateRangeFilter = rangeFilter
        )
        assertEquals(listOf("r3"), outOnlyInPeriod.map { it.id })
    }

    @Test
    fun `utcPickerMillisToLocalDayStart round-trips local date cleanly`() {
        val sampleLocalStart = localDayStartMillis(1_764_000_000_000L)
        val utcMillis = com.example.ui.screens.localDayStartToUtcPickerMillis(sampleLocalStart)
        val backToLocal = com.example.ui.screens.utcPickerMillisToLocalDayStart(utcMillis)
        assertEquals(sampleLocalStart, backToLocal)
    }

    @Test
    fun `default event types contain only the 4 Urdu Neondra events`() {
        assertEquals(
            listOf("شادی", "نکاح", "عقیقہ", "سالگرہ"),
            com.example.data.DropdownCatalog.DEFAULT_EVENT_TYPES
        )
    }

    @Test
    fun `home gift item formatters and append helper build clean Urdu subcategory text`() {
        var items = ""
        items = com.example.ui.screens.appendHomeGiftItem(
            items,
            com.example.ui.screens.formatSuitGiftItem("زنانہ سوٹ", 2)
        )
        items = com.example.ui.screens.appendHomeGiftItem(
            items,
            com.example.ui.screens.formatSuitGiftItem("بچگانہ سوٹ", 1)
        )
        items = com.example.ui.screens.appendHomeGiftItem(
            items,
            com.example.ui.screens.formatKgGiftItem("آم", 3)
        )
        items = com.example.ui.screens.appendHomeGiftItem(
            items,
            com.example.ui.screens.formatKgGiftItem("مٹھائی", 5)
        )
        assertEquals("دو زنانہ سوٹ, ایک بچگانہ سوٹ, تین کلوگرام آم, پانچ کلوگرام مٹھائی", items)
        assertEquals(listOf("زنانہ سوٹ", "مردانہ سوٹ", "بچگانہ سوٹ"), com.example.ui.screens.SUIT_TYPE_OPTIONS)
        assertTrue(com.example.ui.screens.FRUIT_GIFT_OPTIONS.containsAll(listOf("آم", "سیب", "کیلا", "انار", "انگور")))
    }

    @Test
    fun `ActivityRecord totalAmount sums نقد ہار سلامی and Neondra accurately`() {
        val record = ActivityRecord(
            id = "a1",
            name = "Asif",
            cashAmount = 5000L,
            haarAmount = 2000L,
            salamiAmount = 1000L,
            neondraAmount = 3000L
        )
        assertEquals(11000L, record.totalAmount)
    }

    @Test
    fun `buildSameDateEventLists groups entries sharing same date and normalized Event Name`() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 10, 9, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val day1Morning = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 10, 20, 30, 0)
        val day1Evening = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 11, 12, 0, 0)
        val day2Noon = cal.timeInMillis

        val activities = listOf(
            ActivityRecord(
                id = "a1",
                name = "Ali",
                eventType = "شادی",
                eventDetail = "Bilal  Wedding",
                eventDateMillis = day1Morning,
                direction = "IN",
                cashAmount = 2000L,
                neondraAmount = 3000L
            ),
            ActivityRecord(
                id = "a2",
                name = "Usman",
                eventType = "شادی",
                eventDetail = " bilal wedding ",
                eventDateMillis = day1Evening,
                direction = "OUT",
                haarAmount = 1000L,
                salamiAmount = 500L,
                neondraAmount = 1500L
            ),
            ActivityRecord(
                id = "a3",
                name = "Tariq",
                eventType = "شادی",
                eventDetail = "Bilal Wedding",
                eventDateMillis = day2Noon,
                direction = "IN",
                neondraAmount = 4000L
            ),
            ActivityRecord(
                id = "a4",
                name = "No Event Name",
                eventType = "نکاح",
                eventDetail = "   ",
                eventDateMillis = day1Morning,
                direction = "IN",
                neondraAmount = 1000L
            )
        )

        val groups = com.example.ui.screens.buildSameDateEventLists(activities)
        assertEquals(2, groups.size)

        val day2Group = groups[0]
        assertEquals(localDayStartMillis(day2Noon), day2Group.eventDayStartMillis)
        assertEquals(1, day2Group.entries.size)
        assertEquals(4000L, day2Group.totalIn)

        val day1Group = groups[1]
        assertEquals(localDayStartMillis(day1Morning), day1Group.eventDayStartMillis)
        assertEquals(2, day1Group.entries.size)
        assertEquals(5000L, day1Group.totalIn)
        assertEquals(3000L, day1Group.totalOut)
        assertEquals(2000L, day1Group.netBalance)
    }

    @Test
    fun `LocalBackupManager exports valid Excel xlsx and round-trips all sheets cleanly`() {
        val now = 1_764_000_000_000L
        val categories = listOf(
            com.example.data.ActivityCategory(id = "c1", name = "شادی", colorHex = "#D81B60", iconKey = "celebration")
        )
        val families = listOf(
            FamilyProfile(
                id = "f1",
                familyId = "7",
                name = "Rajab Ali",
                fatherName = "Muhammad Ramzan",
                address = "Kot Ramzan",
                phone = "03001234567"
            )
        )
        val activities = listOf(
            ActivityRecord(
                id = "a1",
                familyDocId = "f1",
                familyId = "7",
                name = "Rajab Ali",
                fatherName = "Muhammad Ramzan",
                address = "Kot Ramzan",
                eventType = "شادی",
                eventDetail = "Asif & Bilal Wedding",
                eventDateMillis = now,
                direction = "OUT",
                homeItems = "2 زنانہ سوٹ, 3 KG مٹھائی",
                cashAmount = 5000L,
                haarAmount = 1500L,
                salamiAmount = 1000L,
                neondraAmount = 3000L,
                reminderEnabled = true,
                reminderAtMillis = now + 3600_000L,
                reminderMinutesBefore = 60L,
                calendarSynced = true
            )
        )
        val events = listOf(
            EventEntry(
                id = "e1",
                title = "Family Dinner",
                description = "Night dinner",
                eventDateMillis = now,
                category = "عقیقہ",
                location = "Pearl Hall",
                familyDocId = "f1",
                familyName = "Rajab Ali"
            )
        )

        val xlsxBytes = com.example.drive.LocalBackupManager.serializeBackupXlsxToBytes(
            exportedAtMillis = now,
            categories = categories,
            families = families,
            activities = activities,
            events = events
        )
        // Verify PK zip signature for .xlsx
        assertEquals(0x50.toByte(), xlsxBytes[0])
        assertEquals(0x4B.toByte(), xlsxBytes[1])

        // Verify single-sheet export, no extra/internal columns, and dd-MM-yyyy EventDate
        val expectedDateStr = com.example.ui.components.formatDisplayDate(now)
        assertTrue(expectedDateStr.matches(Regex("\\d{2}-\\d{2}-\\d{4}")))
        val sheetTexts = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(xlsxBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (entry.name.startsWith("xl/worksheets/")) {
                    sheetTexts[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                }
                zis.closeEntry()
            }
        }
        assertEquals(1, sheetTexts.size)
        val sheetXml = sheetTexts.values.first()
        listOf(
            "ID",
            "FamilyDocId",
            "ExportedAtMillis",
            "EventDateMillis",
            "ReminderEnabled",
            "ReminderAtMillis",
            "ReminderMinutesBefore",
            "CalendarSynced"
        ).forEach { forbiddenHeader ->
            assertFalse("Unexpected extra column: $forbiddenHeader", sheetXml.contains(">$forbiddenHeader<"))
        }
        assertTrue(sheetXml.contains(">$expectedDateStr<"))

        val restored = com.example.drive.LocalBackupManager.parseBackupAuto(xlsxBytes)
        assertEquals(1, restored.activities.size)
        val restoredAct = restored.activities.first()
        assertEquals("7", restoredAct.familyId)
        assertEquals("Rajab Ali", restoredAct.name)
        assertEquals("Asif & Bilal Wedding", restoredAct.eventDetail)
        assertEquals(5000L, restoredAct.cashAmount)
        assertEquals(1500L, restoredAct.haarAmount)
        assertEquals(1000L, restoredAct.salamiAmount)
        assertEquals(3000L, restoredAct.neondraAmount)
        assertEquals(10500L, restoredAct.totalAmount)
        assertEquals("2 زنانہ سوٹ, 3 KG مٹھائی", restoredAct.homeItems)
    }

    @Test
    fun `formatDisplayDate uses dd-MM-yyyy and Excel restore parses manual dd-MM-yyyy rows without EventDateMillis`() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 5, 14, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertEquals("05-11-2026", com.example.ui.components.formatDisplayDate(cal.timeInMillis))

        // Build a minimal manual Excel sheet without ID, FamilyDocId, ExportedAtMillis, or EventDateMillis
        val sheet1Xml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>
            <row r="1">
                <c r="A1" t="inlineStr"><is><t>FN</t></is></c>
                <c r="B1" t="inlineStr"><is><t>Name</t></is></c>
                <c r="C1" t="inlineStr"><is><t>FatherName</t></is></c>
                <c r="D1" t="inlineStr"><is><t>Address</t></is></c>
                <c r="E1" t="inlineStr"><is><t>EventType</t></is></c>
                <c r="F1" t="inlineStr"><is><t>Event Name</t></is></c>
                <c r="G1" t="inlineStr"><is><t>EventDate</t></is></c>
                <c r="H1" t="inlineStr"><is><t>Direction</t></is></c>
                <c r="I1" t="inlineStr"><is><t>NeondraAmount</t></is></c>
            </row>
            <row r="2">
                <c r="A2" t="inlineStr"><is><t>15</t></is></c>
                <c r="B2" t="inlineStr"><is><t>Imran</t></is></c>
                <c r="C2" t="inlineStr"><is><t>Aslam</t></is></c>
                <c r="D2" t="inlineStr"><is><t>Lahore</t></is></c>
                <c r="E2" t="inlineStr"><is><t>شادی</t></is></c>
                <c r="F2" t="inlineStr"><is><t>Imran Wedding</t></is></c>
                <c r="G2" t="inlineStr"><is><t>05-11-2026</t></is></c>
                <c r="H2" t="inlineStr"><is><t>IN</t></is></c>
                <c r="I2" t="n"><v>7500</v></c>
            </row>
            </sheetData></worksheet>""".trimIndent()
        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
            <sheets><sheet name="Ledger_Entries" sheetId="1" r:id="rId1"/></sheets></workbook>""".trimIndent()
        val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""".trimIndent()

        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(baos).use { zip ->
            listOf(
                "xl/workbook.xml" to workbookXml,
                "xl/_rels/workbook.xml.rels" to relsXml,
                "xl/worksheets/sheet1.xml" to sheet1Xml
            ).forEach { (name, content) ->
                zip.putNextEntry(java.util.zip.ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }

        val parsed = com.example.drive.LocalBackupManager.parseBackupAuto(baos.toByteArray())
        assertEquals(1, parsed.activities.size)
        val act = parsed.activities.first()
        assertEquals("15", act.familyId)
        assertEquals("Imran", act.name)
        assertEquals("05-11-2026", com.example.ui.components.formatDisplayDate(act.eventDateMillis))
        assertEquals(7500L, act.neondraAmount)
        assertEquals("IN", act.direction)
    }

    @Test
    fun `offline search matches Urdu event types and Urdu gift subcategories across English and Urdu queries`() {
        val repo = AiAssistantRepository()
        val families = listOf(FamilyProfile(id = "f1", familyId = "1", name = "Asif Ali"))
        val activities = listOf(
            ActivityRecord(
                id = "a1",
                familyDocId = "f1",
                familyId = "1",
                name = "Asif Ali",
                eventType = "شادی",
                homeItems = "2 زنانہ سوٹ, 3 KG پھل",
                direction = "OUT",
                cashAmount = 2000L,
                neondraAmount = 3000L
            )
        )
        val urduEventHit = repo.searchFamiliesAndEvents("شادی", families, activities, emptyList()).getOrThrow()
        assertEquals(listOf("a1"), urduEventHit.matchedActivityIds)

        val englishGiftHit = repo.searchFamiliesAndEvents("fruit", families, activities, emptyList()).getOrThrow()
        assertEquals(listOf("a1"), englishGiftHit.matchedActivityIds)
    }

    @Test
    fun `filterLedgerActivities supports multi-select eventTypes and FN EventName EventType sort orders`() {
        val base = 1_764_000_000_000L
        val r1 = ActivityRecord(
            id = "r1",
            familyId = "10",
            name = "Zafar",
            eventType = "شادی",
            eventDetail = "Zain Wedding",
            eventDateMillis = base + 1_000L,
            neondraAmount = 5000L
        )
        val r2 = ActivityRecord(
            id = "r2",
            familyId = "2",
            name = "Bilal",
            eventType = "نکاح",
            eventDetail = "Bilal Nikah",
            eventDateMillis = base + 3_000L,
            neondraAmount = 2000L
        )
        val r3 = ActivityRecord(
            id = "r3",
            familyId = "",
            name = "Asif",
            eventType = "عقیقہ",
            eventDetail = "Aqeeqah Ceremony",
            eventDateMillis = base + 2_000L,
            neondraAmount = 9000L
        )
        val all = listOf(r1, r2, r3)

        val multiFilteredByFn = com.example.ui.screens.filterLedgerActivities(
            activities = all,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.ALL,
            selectedAddress = null,
            dateRangeFilter = com.example.ui.viewmodel.DateRangeFilter(),
            selectedEventTypes = setOf("شادی", "عقیقہ"),
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.FN
        )
        assertEquals(listOf("r1", "r3"), multiFilteredByFn.map { it.id })

        val byFnNumeric = com.example.ui.screens.filterLedgerActivities(
            activities = all,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.ALL,
            selectedAddress = null,
            dateRangeFilter = com.example.ui.viewmodel.DateRangeFilter(),
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.FN
        )
        assertEquals(listOf("r2", "r1", "r3"), byFnNumeric.map { it.id })

        val byEventName = com.example.ui.screens.filterLedgerActivities(
            activities = all,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.ALL,
            selectedAddress = null,
            dateRangeFilter = com.example.ui.viewmodel.DateRangeFilter(),
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.EVENT_NAME
        )
        assertEquals(listOf("r3", "r2", "r1"), byEventName.map { it.id })

        val byEventType = com.example.ui.screens.filterLedgerActivities(
            activities = all,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.ALL,
            selectedAddress = null,
            dateRangeFilter = com.example.ui.viewmodel.DateRangeFilter(),
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.EVENT_TYPE
        )
        assertEquals(listOf("r1", "r3", "r2"), byEventType.map { it.id })

        val byNameAz = com.example.ui.screens.filterLedgerActivities(
            activities = all,
            searchQuery = "",
            selectedFilter = com.example.ui.viewmodel.LedgerFilter.ALL,
            selectedAddress = null,
            dateRangeFilter = com.example.ui.viewmodel.DateRangeFilter(),
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.NAME_AZ
        )
        assertEquals(listOf("r3", "r2", "r1"), byNameAz.map { it.id })
    }

    @Test
    fun `buildSameDateEventLists respects FN NameAZ EventName and EventType sort orders`() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 12, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val day1 = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 14, 10, 0, 0)
        val day2 = cal.timeInMillis

        val activities = listOf(
            ActivityRecord(id = "a1", familyId = "10", name = "Zaid", eventType = "شادی", eventDetail = "Walima", eventDateMillis = day1, direction = "IN", neondraAmount = 1000L),
            ActivityRecord(id = "a2", familyId = "2", name = "Ali", eventType = "نکاح", eventDetail = "Walima", eventDateMillis = day1 + 1000L, direction = "OUT", neondraAmount = 8000L),
            ActivityRecord(id = "a3", familyId = "5", name = "Bilal", eventType = "عقیقہ", eventDetail = "Aqeeqah", eventDateMillis = day2, direction = "IN", neondraAmount = 2000L)
        )

        val byFn = com.example.ui.screens.buildSameDateEventLists(
            activities = activities,
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.FN
        )
        assertEquals(listOf("Walima", "Aqeeqah"), byFn.map { it.eventName })
        assertEquals(listOf("a2", "a1"), byFn.first().entries.map { it.id })

        val byNameAz = com.example.ui.screens.buildSameDateEventLists(
            activities = activities,
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.NAME_AZ
        )
        assertEquals(listOf("Walima", "Aqeeqah"), byNameAz.map { it.eventName })
        assertEquals(listOf("a2", "a1"), byNameAz.first().entries.map { it.id })

        val byEventName = com.example.ui.screens.buildSameDateEventLists(
            activities = activities,
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.EVENT_NAME
        )
        assertEquals(listOf("Aqeeqah", "Walima"), byEventName.map { it.eventName })
        assertEquals(listOf("a2", "a1"), byEventName[1].entries.map { it.id })

        val byEventType = com.example.ui.screens.buildSameDateEventLists(
            activities = activities,
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.EVENT_TYPE
        )
        assertEquals(listOf("Walima", "Aqeeqah"), byEventType.map { it.eventName })
        assertEquals(listOf("a1", "a2"), byEventType[0].entries.map { it.id })
    }

    @Test
    fun `offline search matches کلوگرام and returns all In Out entries for a single matched family`() {
        val repo = AiAssistantRepository()
        val families = listOf(
            FamilyProfile(id = "f1", familyId = "12", name = "Haji Akram", fatherName = "Haji Yousaf", address = "Lahore"),
            FamilyProfile(id = "f2", familyId = "13", name = "Tariq Mehmood", fatherName = "Nazeer", address = "Multan")
        )
        val activities = listOf(
            ActivityRecord(
                id = "a1",
                familyDocId = "f1",
                familyId = "12",
                name = "Haji Akram",
                fatherName = "Haji Yousaf",
                direction = "IN",
                homeItems = "3 کلوگرام پھل",
                neondraAmount = 4000L
            ),
            ActivityRecord(
                id = "a2",
                familyDocId = "f1",
                familyId = "12",
                name = "Haji Akram",
                fatherName = "Haji Yousaf",
                direction = "OUT",
                neondraAmount = 6000L
            ),
            ActivityRecord(
                id = "a3",
                familyDocId = "f2",
                familyId = "13",
                name = "Tariq Mehmood",
                direction = "IN",
                homeItems = "2 کلوگرام مٹھائی",
                neondraAmount = 3000L
            )
        )

        val singleFamilyByName = repo.searchFamiliesAndEvents("Haji Akram", families, activities, emptyList()).getOrThrow()
        assertEquals(listOf("f1"), singleFamilyByName.matchedFamilyIds)
        assertEquals(setOf("a1", "a2"), singleFamilyByName.matchedActivityIds.toSet())

        val kgSynonymHit = repo.searchFamiliesAndEvents("kg", families, activities, emptyList()).getOrThrow()
        assertEquals(setOf("a1", "a3"), kgSynonymHit.matchedActivityIds.toSet())

        val urduKgHit = repo.searchFamiliesAndEvents("کلوگرام", families, activities, emptyList()).getOrThrow()
        assertEquals(setOf("a1", "a3"), urduKgHit.matchedActivityIds.toSet())
    }

    @Test
    fun `World website URL and Family Events backup filename are configured cleanly`() {
        assertEquals("https://raizan.gamer.free", com.example.ui.screens.WORLD_WEBSITE_URL)
        assertEquals("Family_Events_Backup.xlsx", com.example.drive.LocalBackupManager.DEFAULT_BACKUP_FILE_NAME)
    }

    @Test
    fun `filterFamiliesForCompare stays empty on blank query and matches by name or FN`() {
        val families = listOf(
            FamilyProfile(id = "f1", familyId = "101", name = "Ali Khan", fatherName = "Akram", address = "Lahore"),
            FamilyProfile(id = "f2", familyId = "102", name = "Bilal Ahmed", fatherName = "Nazeer", address = "Multan"),
            FamilyProfile(id = "f3", familyId = "205", name = "Usman Ali", fatherName = "Saeed", address = "Karachi")
        )

        assertTrue(com.example.ui.screens.filterFamiliesForCompare(families, "   ").isEmpty())

        val byName = com.example.ui.screens.filterFamiliesForCompare(families, "Ali")
        assertEquals(listOf("f1", "f3"), byName.map { it.id })

        val byFnNumber = com.example.ui.screens.filterFamiliesForCompare(families, "102")
        assertEquals(listOf("f2"), byFnNumber.map { it.id })

        val byFnPrefix = com.example.ui.screens.filterFamiliesForCompare(families, "FN 205")
        assertEquals(listOf("f3"), byFnPrefix.map { it.id })
    }

    @Test
    fun `buildEventDirectoryGroups computes In Out totals and entries count per event`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 11, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayOne = cal.timeInMillis
        val dayTwo = dayOne + 86_400_000L

        val activities = listOf(
            ActivityRecord(
                id = "a1",
                familyId = "2",
                name = "Bilal",
                eventType = "شادی",
                eventDetail = "Ali  Wedding",
                eventDateMillis = dayOne,
                direction = "IN",
                cashAmount = 5000L,
                neondraAmount = 2000L
            ),
            ActivityRecord(
                id = "a2",
                familyId = "1",
                name = "Akram",
                eventType = "شادی",
                eventDetail = "ali wedding",
                eventDateMillis = dayOne + 3_600_000L,
                direction = "OUT",
                salamiAmount = 1500L
            ),
            ActivityRecord(
                id = "a3",
                familyId = "3",
                name = "Saeed",
                eventType = "عقیقہ",
                eventDetail = "",
                eventDateMillis = dayTwo,
                direction = "IN",
                haarAmount = 1000L
            )
        )
        val standaloneEvents = listOf(
            EventEntry(id = "e1", title = "Ali Wedding", eventDateMillis = dayOne),
            EventEntry(id = "e2", title = "Walima Reception", eventDateMillis = dayTwo + 86_400_000L)
        )

        val groups = com.example.ui.screens.buildEventDirectoryGroups(activities, standaloneEvents)
        assertEquals(3, groups.size)

        val walima = groups[0]
        assertEquals("Walima Reception", walima.title)
        assertEquals(0, walima.entries.size)
        assertEquals(0L, walima.summary.totalIn)
        assertEquals(listOf("e2"), walima.matchingEventIds)

        val aqiqah = groups[1]
        assertEquals("عقیقہ", aqiqah.title)
        assertEquals(1, aqiqah.entries.size)
        assertEquals(1000L, aqiqah.summary.totalIn)
        assertTrue(aqiqah.matchingEventIds.isEmpty())

        val wedding = groups[2]
        assertEquals("Ali Wedding", wedding.title)
        assertEquals(2, wedding.entries.size)
        assertEquals(7000L, wedding.summary.totalIn)
        assertEquals(1500L, wedding.summary.totalOut)
        assertEquals(listOf("1", "2"), wedding.entries.map { it.familyId })
        assertEquals(listOf("e1"), wedding.matchingEventIds)
    }

    @Test
    fun `sortFamiliesDirectory and sortEventDirectoryGroups sort by Name and Events cleanly`() {
        assertEquals(
            listOf(
                com.example.ui.screens.FamiliesSortOrder.NAME,
                com.example.ui.screens.FamiliesSortOrder.EVENT
            ),
            com.example.ui.screens.FamiliesSortOrder.entries
        )
        assertEquals("By Name", com.example.ui.screens.FamiliesSortOrder.NAME.label)
        assertEquals("By Events", com.example.ui.screens.FamiliesSortOrder.EVENT.label)

        val fam1 = FamilyProfile(id = "f1", familyId = "10", name = "Zafar")
        val fam2 = FamilyProfile(id = "f2", familyId = "2", name = "Bilal")
        val fam3 = FamilyProfile(id = "f3", familyId = "5", name = "Asif")
        val families = listOf(fam1, fam2, fam3)

        val actByFam = mapOf(
            "f1" to listOf(ActivityRecord(id = "a1", familyDocId = "f1", familyId = "10", name = "Zafar", eventType = "شادی", eventDetail = "Walima", eventDateMillis = 3000L)),
            "f2" to listOf(ActivityRecord(id = "a2", familyDocId = "f2", familyId = "2", name = "Bilal", eventType = "نکاح", eventDetail = "Aqeeqah", eventDateMillis = 2000L)),
            "f3" to emptyList()
        )

        assertEquals(
            listOf("f3", "f2", "f1"),
            com.example.ui.screens.sortFamiliesDirectory(families, actByFam, com.example.ui.screens.FamiliesSortOrder.NAME).map { it.id }
        )
        assertEquals(
            listOf("f2", "f1", "f3"),
            com.example.ui.screens.sortFamiliesDirectory(families, actByFam, com.example.ui.screens.FamiliesSortOrder.EVENT).map { it.id }
        )

        val grp1 = com.example.ui.screens.EventDirectoryGroup(
            key = "g1",
            title = "Zain Wedding",
            dayStartMillis = 1000L,
            eventTypes = listOf("شادی"),
            entries = listOf(ActivityRecord(id = "a10", familyId = "10", name = "Bilal")),
            summary = com.example.ui.screens.computeFamilyFinancialSummary(emptyList())
        )
        val grp2 = com.example.ui.screens.EventDirectoryGroup(
            key = "g2",
            title = "Aqeeqah",
            dayStartMillis = 2000L,
            eventTypes = listOf("عقیقہ"),
            entries = listOf(ActivityRecord(id = "a2", familyId = "2", name = "Zafar")),
            summary = com.example.ui.screens.computeFamilyFinancialSummary(emptyList())
        )
        val groups = listOf(grp1, grp2)

        assertEquals(
            listOf("g1", "g2"),
            com.example.ui.screens.sortEventDirectoryGroups(groups, com.example.ui.screens.FamiliesSortOrder.NAME).map { it.key }
        )
        assertEquals(
            listOf("g2", "g1"),
            com.example.ui.screens.sortEventDirectoryGroups(groups, com.example.ui.screens.FamiliesSortOrder.EVENT).map { it.key }
        )
    }

    @Test
    fun `EventsSectionViewMode order and filterAndSortFamiliesForLedger work cleanly`() {
        assertEquals(
            listOf(
                com.example.ui.screens.EventsSectionViewMode.FAMILIES,
                com.example.ui.screens.EventsSectionViewMode.EVENTS,
                com.example.ui.screens.EventsSectionViewMode.ALL_ENTRIES
            ),
            com.example.ui.screens.EventsSectionViewMode.entries
        )

        val f1 = FamilyProfile(id = "f1", familyId = "10", name = "Zafar", address = "Lahore")
        val f2 = FamilyProfile(id = "f2", familyId = "2", name = "Bilal", address = "Multan")
        val f3 = FamilyProfile(id = "f3", familyId = "5", name = "Asif", address = "Lahore")
        val families = listOf(f1, f2, f3)
        val filteredActs = listOf(
            ActivityRecord(id = "a1", familyDocId = "f1", familyId = "10", name = "Zafar", eventType = "شادی", eventDetail = "Walima", eventDateMillis = 3000L),
            ActivityRecord(id = "a2", familyDocId = "f2", familyId = "2", name = "Bilal", eventType = "نکاح", eventDetail = "Nikah", eventDateMillis = 2000L)
        )

        val defaultByFn = com.example.ui.screens.filterAndSortFamiliesForLedger(
            families = families,
            filteredActivities = filteredActs,
            searchQuery = "",
            selectedAddress = null,
            hasEntryLevelFilters = false,
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.FN
        )
        assertEquals(listOf("f2", "f3", "f1"), defaultByFn.map { it.first.id })

        val onlyWithEntriesByName = com.example.ui.screens.filterAndSortFamiliesForLedger(
            families = families,
            filteredActivities = filteredActs,
            searchQuery = "",
            selectedAddress = null,
            hasEntryLevelFilters = true,
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.NAME_AZ
        )
        assertEquals(listOf("f2", "f1"), onlyWithEntriesByName.map { it.first.id })

        val byEventType = com.example.ui.screens.filterAndSortFamiliesForLedger(
            families = families,
            filteredActivities = filteredActs,
            searchQuery = "",
            selectedAddress = null,
            hasEntryLevelFilters = true,
            sortOrder = com.example.ui.viewmodel.LedgerSortOrder.EVENT_TYPE
        )
        assertEquals(listOf("f1", "f2"), byEventType.map { it.first.id })
    }

    @Test
    fun `CloudSyncMappers enforces Firestore rules parity and computes bidirectional diff cleanly`() {
        assertEquals("fam_1-abc", com.example.cloud.CloudSyncMappers.toFirestoreDocId("fam_1-abc"))
        val sanitized = com.example.cloud.CloudSyncMappers.toFirestoreDocId("family with spaces / #1")
        assertTrue(sanitized.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")))

        val act = ActivityRecord(
            id = "act_1",
            familyDocId = null,
            familyId = "5",
            name = "Bilal",
            fatherName = "Aslam",
            address = "Lahore",
            eventType = "شادی",
            eventDetail = "Bilal Wedding",
            eventDateMillis = 1700000000000L,
            direction = "IN",
            homeItems = "Sweets",
            cashAmount = 3000L,
            haarAmount = 500L,
            salamiAmount = 200L,
            neondraAmount = 1000L,
            createdAtMillis = 1700000001000L,
            updatedAtMillis = 1700000002000L
        )
        val createMap = com.example.cloud.CloudSyncMappers.activityToCreateMap(act, "uid_123")
        assertFalse("Create map must not contain @DocumentId id", "id" in createMap)
        assertFalse("Create map must omit null familyDocId", "familyDocId" in createMap)
        assertEquals("uid_123", createMap["userId"])
        assertEquals(3000L, createMap["cashAmount"])
        assertEquals(500L, createMap["haarAmount"])
        assertEquals(200L, createMap["salamiAmount"])
        assertEquals(1000L, createMap["neondraAmount"])
        assertTrue("createdAt" in createMap && "updatedAt" in createMap)

        val updateMap = com.example.cloud.CloudSyncMappers.activityToUpdateMap(act)
        assertFalse("Update map must not mutate userId", "userId" in updateMap)
        assertFalse("Update map must not mutate createdAt", "createdAt" in updateMap)
        assertTrue("updatedAt" in updateMap)

        // Bidirectional sync diff test
        val localFams = listOf(
            FamilyProfile(id = "f1", familyId = "1", name = "Local Newer", updatedAtMillis = 2000L),
            FamilyProfile(id = "f2", familyId = "2", name = "Local Older", updatedAtMillis = 1000L),
            FamilyProfile(id = "f3", familyId = "3", name = "Local Only", updatedAtMillis = 1500L)
        )
        val cloudFams = listOf(
            FamilyProfile(id = "f1", familyId = "1", name = "Cloud Older", updatedAtMillis = 1000L),
            FamilyProfile(id = "f2", familyId = "2", name = "Cloud Newer", updatedAtMillis = 3000L),
            FamilyProfile(id = "f4", familyId = "4", name = "Cloud Only", updatedAtMillis = 2500L)
        )
        val diff = com.example.cloud.CloudSyncMappers.computeBidirectionalSyncDiff(
            localFamilies = localFams,
            localCategories = emptyList(),
            localActivities = emptyList(),
            localEvents = emptyList(),
            cloud = com.example.cloud.CloudBundle(families = cloudFams)
        )
        assertEquals(setOf("f1", "f3"), diff.familiesToPush.map { it.id }.toSet())
        assertEquals(setOf("f2", "f4"), diff.familiesToPull.map { it.id }.toSet())
    }

    @Test
    fun `WorldOfflineStorage formatFileSize and filterSavedWorldItems search cleanly`() {
        assertEquals("0 B", com.example.world.WorldOfflineStorage.formatFileSize(0L))
        assertEquals("512 B", com.example.world.WorldOfflineStorage.formatFileSize(512L))
        assertEquals("2 KB", com.example.world.WorldOfflineStorage.formatFileSize(2048L))
        assertEquals("1.5 MB", com.example.world.WorldOfflineStorage.formatFileSize(1_572_864L))

        val items = listOf(
            com.example.world.SavedWorldItem(
                id = "p1",
                title = "Home Page",
                sourceUrl = "https://raizan.gamer.free/index.html",
                fileName = "page_1.mht",
                savedAtMillis = 1000L,
                sizeBytes = 2048L
            ),
            com.example.world.SavedWorldItem(
                id = "p2",
                title = "Arcade Hub",
                sourceUrl = "https://raizan.gamer.free/play",
                fileName = "page_2.html",
                savedAtMillis = 2000L,
                sizeBytes = 4096L
            )
        )

        assertEquals(2, com.example.world.filterSavedWorldItems(items, "   ").size)
        assertEquals(listOf("p1"), com.example.world.filterSavedWorldItems(items, "home").map { it.id })
        assertEquals(listOf("p2"), com.example.world.filterSavedWorldItems(items, "arcade").map { it.id })
        assertTrue(com.example.world.filterSavedWorldItems(items, "raizan.gamer.free").isEmpty())
        assertTrue(com.example.world.filterSavedWorldItems(items, "missing").isEmpty())
    }

    @Test
    fun `WorldOfflineStorage extracts linked HTML CSS JS game assets and resolves local bundle files`() {
        val baseUrl = "https://raizan.gamer.free/games/snake/index.html"
        val html = """
            <html>
              <head>
                <link rel="stylesheet" href="css/style.css?v=2">
                <script src="js/game.js"></script>
              </head>
              <body>
                <img src="images/logo.png">
                <iframe src="sub/frame.html"></iframe>
              </body>
            </html>
        """.trimIndent()
        val htmlAssets = com.example.world.WorldOfflineStorage.extractHtmlAssetUrls(html, baseUrl)
        assertTrue(htmlAssets.contains("https://raizan.gamer.free/games/snake/css/style.css?v=2"))
        assertTrue(htmlAssets.contains("https://raizan.gamer.free/games/snake/js/game.js"))
        assertTrue(htmlAssets.contains("https://raizan.gamer.free/games/snake/images/logo.png"))
        assertTrue(htmlAssets.contains("https://raizan.gamer.free/games/snake/sub/frame.html"))

        val css = """
            @import "fonts.css";
            body { background: url('../bg/tile.webp'); }
        """.trimIndent()
        val cssAssets = com.example.world.WorldOfflineStorage.extractCssAssetUrls(
            css,
            "https://raizan.gamer.free/games/snake/css/style.css"
        )
        assertTrue(cssAssets.contains("https://raizan.gamer.free/games/snake/css/fonts.css"))
        assertTrue(cssAssets.contains("https://raizan.gamer.free/games/snake/bg/tile.webp"))

        val js = """
            fetch("levels/level1.json");
            const sfx = new Audio("audio/jump.mp3");
        """.trimIndent()
        val jsAssets = com.example.world.WorldOfflineStorage.extractScriptAssetUrls(
            js,
            "https://raizan.gamer.free/games/snake/js/game.js",
            baseUrl
        )
        assertTrue(jsAssets.contains("https://raizan.gamer.free/games/snake/levels/level1.json"))
        assertTrue(jsAssets.contains("https://raizan.gamer.free/games/snake/audio/jump.mp3"))

        assertEquals(
            "application/javascript",
            com.example.world.WorldOfflineStorage.mimeTypeForUrlOrHeader("game.js?v=1", "text/plain")
        )
        assertEquals(
            "text/css",
            com.example.world.WorldOfflineStorage.mimeTypeForUrlOrHeader("style.css", null)
        )
        assertTrue(com.example.world.WorldOfflineStorage.isTextMimeType("application/javascript"))
        assertFalse(com.example.world.WorldOfflineStorage.isTextMimeType("image/png"))

        val tempDir = java.nio.file.Files.createTempDirectory("bundle_test").toFile()
        try {
            val assetsDir = java.io.File(tempDir, "assets").apply { mkdirs() }
            java.io.File(tempDir, "entry.html").writeText("<html></html>")
            java.io.File(assetsDir, "abc.js").writeText("console.log('ok');")

            val lookup = com.example.world.OfflineBundleLookup(
                bundleDir = tempDir,
                entryUrl = baseUrl,
                exactMap = mapOf(
                    "https://raizan.gamer.free/games/snake/js/game.js?v=1" to
                        com.example.world.LocalBundleAsset("assets/abc.js", "application/javascript")
                ),
                noQueryMap = mapOf(
                    "https://raizan.gamer.free/games/snake/js/game.js" to
                        com.example.world.LocalBundleAsset("assets/abc.js", "application/javascript")
                )
            )
            val resolvedNoQuery = lookup.resolveAsset(
                "https://raizan.gamer.free/games/snake/js/game.js?v=999",
                isMainFrame = false
            )
            assertEquals("assets/abc.js", resolvedNoQuery?.second?.relativePath)
            val resolvedEntry = lookup.resolveAsset(baseUrl, isMainFrame = true)
            assertEquals("entry.html", resolvedEntry?.second?.relativePath)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `FamilyIdentityMatcher planFamilyDeduplication merges exact duplicates and keeps distinct families separate`() {
        val f1Keep = FamilyProfile(
            id = "fam_local_1",
            familyId = "1",
            name = "Ali Raza",
            fatherName = "Muhammad Ramzan",
            address = "Kot Ramzan",
            createdAtMillis = 1000L,
            updatedAtMillis = 2000L
        )
        val f1Dup = FamilyProfile(
            id = "fam_cloud_dup_1",
            familyId = "1",
            name = "  ali   raza ",
            fatherName = "muhammad ramzan",
            address = "kot ramzan",
            phone = "03001112233",
            createdAtMillis = 1500L,
            updatedAtMillis = 3000L
        )
        val fDistinctFather = FamilyProfile(
            id = "fam_2",
            familyId = "2",
            name = "Ali Raza",
            fatherName = "Ghulam Rasool",
            address = "Kot Ramzan"
        )
        val fDistinctAddress = FamilyProfile(
            id = "fam_3",
            familyId = "3",
            name = "Ali Raza",
            fatherName = "Muhammad Ramzan",
            address = "Lahore"
        )

        val activities = listOf(
            ActivityRecord(id = "a1", familyDocId = "fam_local_1", familyId = "1", name = "Ali Raza", neondraAmount = 5000L),
            ActivityRecord(id = "a2", familyDocId = "fam_cloud_dup_1", familyId = "1", name = "Ali Raza", neondraAmount = 7000L)
        )
        val events = listOf(
            EventEntry(id = "e1", title = "Nikah", familyDocId = "fam_cloud_dup_1", familyName = "Ali Raza")
        )

        val plan = FamilyIdentityMatcher.planFamilyDeduplication(
            families = listOf(f1Keep, f1Dup, fDistinctFather, fDistinctAddress),
            activities = activities,
            events = events,
            preferredIds = setOf("fam_local_1")
        )

        assertEquals(3, plan.canonicalFamilies.size)
        assertEquals(listOf("fam_cloud_dup_1"), plan.duplicateIdsToDelete)
        assertEquals("fam_local_1", plan.duplicateIdToKeeperId["fam_cloud_dup_1"])
        val mergedAli = plan.canonicalFamilies.first { it.id == "fam_local_1" }
        assertEquals("03001112233", mergedAli.phone)
        assertEquals(1, plan.updatedActivities.size)
        assertEquals("fam_local_1", plan.updatedActivities.first().familyDocId)
        assertEquals(1, plan.updatedEvents.size)
        assertEquals("fam_local_1", plan.updatedEvents.first().familyDocId)
    }

    @Test
    fun `CloudSyncMappers prevents duplicating families across different UUIDs and cleans existing cloud duplicates`() {
        // Case 1: Same families & activities restored with different local UUIDs -> zero pushes, zero pulls, clean ID remaps
        val localFam = FamilyProfile(
            id = "local_uuid_1",
            familyId = "7",
            name = "Rajab Ali",
            fatherName = "Ramzan",
            address = "Kot Ramzan",
            updatedAtMillis = 2000L
        )
        val cloudFam = FamilyProfile(
            id = "cloud_uuid_1",
            familyId = "7",
            name = "Rajab Ali",
            fatherName = "Ramzan",
            address = "Kot Ramzan",
            updatedAtMillis = 2000L
        )
        val localAct = ActivityRecord(
            id = "local_act_1",
            familyDocId = "local_uuid_1",
            familyId = "7",
            name = "Rajab Ali",
            fatherName = "Ramzan",
            address = "Kot Ramzan",
            eventDateMillis = 1764000000000L,
            direction = "IN",
            neondraAmount = 5000L,
            updatedAtMillis = 2000L
        )
        val cloudAct = localAct.copy(
            id = "cloud_act_1",
            familyDocId = "cloud_uuid_1"
        )

        val diffNoDup = com.example.cloud.CloudSyncMappers.computeBidirectionalSyncDiff(
            localFamilies = listOf(localFam),
            localCategories = emptyList(),
            localActivities = listOf(localAct),
            localEvents = emptyList(),
            cloud = com.example.cloud.CloudBundle(
                families = listOf(cloudFam),
                activities = listOf(cloudAct)
            )
        )
        assertTrue(diffNoDup.familiesToPush.isEmpty())
        assertTrue(diffNoDup.familiesToPull.isEmpty())
        assertTrue(diffNoDup.activitiesToPush.isEmpty())
        assertTrue(diffNoDup.activitiesToPull.isEmpty())
        assertEquals("cloud_uuid_1", diffNoDup.localFamilyIdRemaps["local_uuid_1"])
        assertEquals("cloud_act_1", diffNoDup.localActivityIdRemaps["local_act_1"])

        // Case 2: Cloud already contains duplicate pair -> deletes duplicate cloud doc ID & re-links activity
        val cloudDupFam = cloudFam.copy(id = "cloud_dup_1", updatedAtMillis = 1500L)
        val actPointingToDup = cloudAct.copy(id = "cloud_act_dup_ref", familyDocId = "cloud_dup_1")
        val diffCleanup = com.example.cloud.CloudSyncMappers.computeBidirectionalSyncDiff(
            localFamilies = listOf(localFam.copy(id = "cloud_uuid_1")),
            localCategories = emptyList(),
            localActivities = emptyList(),
            localEvents = emptyList(),
            cloud = com.example.cloud.CloudBundle(
                families = listOf(cloudFam, cloudDupFam),
                activities = listOf(actPointingToDup)
            )
        )
        assertEquals(listOf("cloud_dup_1"), diffCleanup.cloudFamilyIdsToDelete)
        assertTrue(diffCleanup.activitiesToPush.any { it.id == "cloud_act_dup_ref" && it.familyDocId == "cloud_uuid_1" })

        val backupPlan = com.example.cloud.CloudSyncMappers.prepareCloudBackupPlan(
            localFamilies = listOf(localFam),
            localCategories = emptyList(),
            localActivities = listOf(localAct),
            localEvents = emptyList(),
            existingCloud = com.example.cloud.CloudBundle(
                families = listOf(cloudFam, cloudDupFam),
                activities = listOf(cloudAct)
            )
        )
        assertEquals(listOf("cloud_uuid_1"), backupPlan.families.map { it.id })
        assertEquals(listOf("cloud_dup_1"), backupPlan.duplicateCloudFamilyIdsToDelete)
        assertEquals("cloud_uuid_1", backupPlan.activities.first().familyDocId)
        assertEquals("cloud_act_1", backupPlan.activities.first().id)
    }

    @Test
    fun `ActivityIdentityMatcher and LocalBackupManager preserve SavedDate SavedTime and prevent duplicate restore`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 29, 15, 45, 18)
            set(Calendar.MILLISECOND, 0)
        }
        val savedTime1 = cal.timeInMillis
        val savedTime2 = savedTime1 + 65_000L // 1m 05s later

        val eventDay = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 10, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val entry1 = ActivityRecord(
            id = "a1",
            familyId = "1",
            name = "Rajab Ali",
            fatherName = "Ramzan",
            address = "Kot Ramzan",
            eventType = "شادی",
            eventDetail = "Bilal Wedding",
            eventDateMillis = eventDay,
            direction = "IN",
            cashAmount = 5000L,
            createdAtMillis = savedTime1,
            updatedAtMillis = savedTime1
        )
        val duplicateWithDifferentIdOrCase = entry1.copy(
            id = "a1_copy",
            name = "  rajab  ali ",
            address = "kot ramzan",
            eventDetail = "bilal wedding",
            cashAmount = 7000L
        )
        val distinctEntrySavedLater = entry1.copy(
            id = "a2",
            createdAtMillis = savedTime2,
            updatedAtMillis = savedTime2
        )

        val sig1 = com.example.data.ActivityIdentityMatcher.saveTimestampSignature(entry1)
        val sigDup = com.example.data.ActivityIdentityMatcher.saveTimestampSignature(duplicateWithDifferentIdOrCase)
        val sigLater = com.example.data.ActivityIdentityMatcher.saveTimestampSignature(distinctEntrySavedLater)

        assertEquals(sig1, sigDup)
        assertNotEquals(sig1, sigLater)

        val xlsxBytes = com.example.drive.LocalBackupManager.serializeBackupXlsxToBytes(
            exportedAtMillis = savedTime2,
            categories = emptyList(),
            families = emptyList(),
            activities = listOf(entry1, distinctEntrySavedLater),
            events = emptyList()
        )
        val imported = com.example.drive.LocalBackupManager.parseBackupAuto(xlsxBytes)
        assertEquals(2, imported.activities.size)
        assertEquals(savedTime1, imported.activities[0].createdAtMillis)
        assertEquals(savedTime2, imported.activities[1].createdAtMillis)
        assertEquals(
            sig1,
            com.example.data.ActivityIdentityMatcher.saveTimestampSignature(imported.activities[0])
        )
        assertEquals(
            sigLater,
            com.example.data.ActivityIdentityMatcher.saveTimestampSignature(imported.activities[1])
        )

        // Cloud sync also deduplicates cloud entries sharing same name, address, event, date & saved time
        val cloudDupBundle = com.example.cloud.CloudBundle(
            activities = listOf(
                entry1.copy(id = "cloud_1"),
                duplicateWithDifferentIdOrCase.copy(id = "cloud_2"),
                distinctEntrySavedLater.copy(id = "cloud_3")
            )
        )
        val syncDiff = com.example.cloud.CloudSyncMappers.computeBidirectionalSyncDiff(
            localFamilies = emptyList(),
            localCategories = emptyList(),
            localActivities = listOf(entry1),
            localEvents = emptyList(),
            cloud = cloudDupBundle
        )
        assertEquals(1, syncDiff.activitiesToPull.size)
        assertEquals("cloud_3", syncDiff.activitiesToPull.first().id)
    }

    @Test
    fun `AppLockManager hashes PIN deterministically and verifies matching or invalid PINs`() {
        val hash1234 = com.example.security.AppLockManager.hashPin("1234")
        val hash1234Trimmed = com.example.security.AppLockManager.hashPin(" 1234 ")
        val hash5678 = com.example.security.AppLockManager.hashPin("5678")

        assertEquals(64, hash1234.length)
        assertEquals(hash1234, hash1234Trimmed)
        assertNotEquals(hash1234, hash5678)
        assertTrue(com.example.security.AppLockManager.verifyPinHash("1234", hash1234))
        assertFalse(com.example.security.AppLockManager.verifyPinHash("9999", hash1234))
        assertFalse(com.example.security.AppLockManager.verifyPinHash("", hash1234))
    }

    @Test
    fun `parseVoiceQuickEntry extracts person name and optional amount`() {
        val withAmount = com.example.ui.components.parseVoiceQuickEntry("Ali Raza 5,000")
        assertEquals("Ali Raza", withAmount.namePart)
        assertEquals(5000L, withAmount.amount)

        val urduWithAmount = com.example.ui.components.parseVoiceQuickEntry("بلال احمد 2500")
        assertEquals("بلال احمد", urduWithAmount.namePart)
        assertEquals(2500L, urduWithAmount.amount)

        val nameOnly = com.example.ui.components.parseVoiceQuickEntry("Rajab Ali")
        assertEquals("Rajab Ali", nameOnly.namePart)
        assertEquals(null, nameOnly.amount)

        val empty = com.example.ui.components.parseVoiceQuickEntry("   ")
        assertEquals("", empty.namePart)
        assertEquals(null, empty.amount)
    }

    @Test
    fun `TrashStorage filterNonExpired keeps valid items sorted newest first and computes remainingDays`() {
        val now = 1_764_000_000_000L
        val dayMs = 86_400_000L
        val expiredItem = com.example.data.TrashedItem(
            trashId = "expired",
            title = "Old Entry",
            deletedAtMillis = now - 35 * dayMs,
            expiresAtMillis = now - 5 * dayMs
        )
        val validOlder = com.example.data.TrashedItem(
            trashId = "older",
            title = "Older Entry",
            deletedAtMillis = now - 10 * dayMs,
            expiresAtMillis = now + 20 * dayMs
        )
        val validNewer = com.example.data.TrashedItem(
            trashId = "newer",
            title = "Newer Entry",
            deletedAtMillis = now - 2 * dayMs,
            expiresAtMillis = now + 28 * dayMs
        )

        val filtered = com.example.data.TrashStorage.filterNonExpired(
            listOf(expiredItem, validOlder, validNewer),
            nowMillis = now
        )
        assertEquals(listOf("newer", "older"), filtered.map { it.trashId })
        assertEquals(28, validNewer.remainingDays(now))
        assertEquals(20, validOlder.remainingDays(now))
    }

    @Test
    fun `stringsForLanguage switches cleanly between English and Urdu`() {
        val en = com.example.ui.theme.stringsForLanguage(com.example.ui.theme.AppLanguage.ENGLISH)
        val ur = com.example.ui.theme.stringsForLanguage(com.example.ui.theme.AppLanguage.URDU)

        assertEquals("Events", en.navEvents)
        assertEquals("Dues", en.navDues)
        assertEquals("Settings", en.navSettings)
        assertEquals("ایونٹس", ur.navEvents)
        assertEquals("ڈیوز", ur.navDues)
        assertEquals("سیٹنگز", ur.navSettings)
        assertNotEquals(en.appLockTitle, ur.appLockTitle)
    }

    @Test
    fun `DuesLedgerCalculator and filterAndSortDueAccounts calculate separate khata balances cleanly`() {
        val acc1 = com.example.data.DueAccount(id = "d1", name = "Usman", phone = "03001112233", note = "Shop", updatedAtMillis = 2000L)
        val acc2 = com.example.data.DueAccount(id = "d2", name = "Bilal", note = "Friend", updatedAtMillis = 3000L)
        val acc3 = com.example.data.DueAccount(id = "d3", name = "Akram", updatedAtMillis = 1000L)

        val txs = listOf(
            com.example.data.DueTransaction(id = "t1", accountId = "d1", type = com.example.data.DueTransactionType.YOU_GAVE, amount = 5000L, dateMillis = 2500L),
            com.example.data.DueTransaction(id = "t2", accountId = "d1", type = com.example.data.DueTransactionType.YOU_GOT, amount = 1500L, dateMillis = 2600L),
            com.example.data.DueTransaction(id = "t3", accountId = "d2", type = com.example.data.DueTransactionType.YOU_GOT, amount = 2000L, dateMillis = 3100L),
            com.example.data.DueTransaction(id = "t4", accountId = "d3", type = com.example.data.DueTransactionType.YOU_GAVE, amount = 1000L, dateMillis = 1100L),
            com.example.data.DueTransaction(id = "t5", accountId = "d3", type = com.example.data.DueTransactionType.YOU_GOT, amount = 1000L, dateMillis = 1200L)
        )

        val (overall, summaries) = com.example.data.DuesLedgerCalculator.summarizeAll(listOf(acc1, acc2, acc3), txs)
        assertEquals(3500L, overall.totalToGet)
        assertEquals(2000L, overall.totalToGive)
        assertEquals(1500L, overall.netBalance)
        assertEquals(3, overall.accountsCount)
        assertEquals(5, overall.transactionsCount)
        assertEquals(1, overall.settledCount)

        val toGet = com.example.ui.screens.filterAndSortDueAccounts(
            summaries = summaries,
            searchQuery = "",
            balanceFilter = com.example.ui.viewmodel.DuesBalanceFilter.TO_GET,
            sortOrder = com.example.ui.viewmodel.DuesSortOrder.RECENT
        )
        assertEquals(listOf("d1"), toGet.map { it.account.id })

        val toGive = com.example.ui.screens.filterAndSortDueAccounts(
            summaries = summaries,
            searchQuery = "",
            balanceFilter = com.example.ui.viewmodel.DuesBalanceFilter.TO_GIVE,
            sortOrder = com.example.ui.viewmodel.DuesSortOrder.RECENT
        )
        assertEquals(listOf("d2"), toGive.map { it.account.id })

        val byName = com.example.ui.screens.filterAndSortDueAccounts(
            summaries = summaries,
            searchQuery = "",
            balanceFilter = com.example.ui.viewmodel.DuesBalanceFilter.ALL,
            sortOrder = com.example.ui.viewmodel.DuesSortOrder.NAME_AZ
        )
        assertEquals(listOf("d3", "d2", "d1"), byName.map { it.account.id })

        val byHighest = com.example.ui.screens.filterAndSortDueAccounts(
            summaries = summaries,
            searchQuery = "",
            balanceFilter = com.example.ui.viewmodel.DuesBalanceFilter.ALL,
            sortOrder = com.example.ui.viewmodel.DuesSortOrder.HIGHEST_BALANCE
        )
        assertEquals(listOf("d1", "d2", "d3"), byHighest.map { it.account.id })

        val settled = com.example.ui.screens.filterAndSortDueAccounts(
            summaries = summaries,
            searchQuery = "",
            balanceFilter = com.example.ui.viewmodel.DuesBalanceFilter.SETTLED,
            sortOrder = com.example.ui.viewmodel.DuesSortOrder.RECENT
        )
        assertEquals(listOf("d3"), settled.map { it.account.id })

        val byPhoneSearch = com.example.ui.screens.filterAndSortDueAccounts(
            summaries = summaries,
            searchQuery = "0300111",
            balanceFilter = com.example.ui.viewmodel.DuesBalanceFilter.ALL,
            sortOrder = com.example.ui.viewmodel.DuesSortOrder.RECENT
        )
        assertEquals(listOf("d1"), byPhoneSearch.map { it.account.id })

        assertEquals(
            com.example.data.DueTransactionType.YOU_GOT,
            com.example.data.DueTransactionType.fromWire("you_got")
        )
        assertEquals(
            com.example.data.DueTransactionType.YOU_GAVE,
            com.example.data.DueTransactionType.fromWire("unknown")
        )
    }

    @Test
    fun `DuesIdentityMatcher deduplicates matching phone accounts without merging distinct numbers`() {
        val acc1 = com.example.data.DueAccount(
            id = "local_acc_1",
            name = "  Usman Store ",
            phone = "0300-1234567",
            note = "",
            createdAtMillis = 1000L,
            updatedAtMillis = 2000L
        )
        val accDup = com.example.data.DueAccount(
            id = "cloud_acc_1",
            name = "usman   store",
            phone = "+92 300 1234567",
            note = "Grocery",
            createdAtMillis = 1000L,
            updatedAtMillis = 3000L
        )
        val accDifferentPhone = com.example.data.DueAccount(
            id = "acc_other",
            name = "Usman Store",
            phone = "03219998877",
            createdAtMillis = 1500L,
            updatedAtMillis = 1500L
        )
        assertTrue(com.example.data.DuesIdentityMatcher.areSameDueAccount(acc1, accDup))
        assertFalse(com.example.data.DuesIdentityMatcher.areSameDueAccount(acc1, accDifferentPhone))

        val tx1 = com.example.data.DueTransaction(
            id = "tx_1",
            accountId = "local_acc_1",
            type = com.example.data.DueTransactionType.YOU_GAVE,
            amount = 5000L,
            dateMillis = 4000L,
            createdAtMillis = 4100L,
            updatedAtMillis = 4100L
        )
        val txDup = tx1.copy(id = "tx_dup", accountId = "cloud_acc_1")
        val plan = com.example.data.DuesIdentityMatcher.planAccountDeduplication(
            accounts = listOf(acc1, accDup, accDifferentPhone),
            transactions = listOf(tx1, txDup),
            preferredIds = setOf("cloud_acc_1")
        )
        assertEquals(2, plan.canonicalAccounts.size)
        assertTrue(plan.updatedTransactions.all { it.accountId == "cloud_acc_1" || it.accountId == "acc_other" })
        val txPlan = com.example.data.DuesIdentityMatcher.planTransactionDeduplication(plan.updatedTransactions)
        assertEquals(1, txPlan.canonicalTransactions.size)
    }

    @Test
    fun `CloudSyncMappers syncs Dues Khata bidirectionally and cleanly isolated from Events and Families`() {
        val localAcc = com.example.data.DueAccount(
            id = "local_due_1",
            name = "Bilal Trader",
            phone = "03001112233",
            updatedAtMillis = 5000L
        )
        val localTx = com.example.data.DueTransaction(
            id = "local_tx_1",
            accountId = "local_due_1",
            type = com.example.data.DueTransactionType.YOU_GAVE,
            amount = 3000L,
            dateMillis = 5000L,
            createdAtMillis = 5000L,
            updatedAtMillis = 5000L
        )
        val cloudAccRemoteOnly = com.example.data.DueAccount(
            id = "cloud_due_2",
            name = "Tariq Dairy",
            phone = "03334445566",
            updatedAtMillis = 6000L
        )
        val cloudTxRemoteOnly = com.example.data.DueTransaction(
            id = "cloud_tx_2",
            accountId = "cloud_due_2",
            type = com.example.data.DueTransactionType.YOU_GOT,
            amount = 1200L,
            dateMillis = 6000L,
            createdAtMillis = 6000L,
            updatedAtMillis = 6000L
        )

        val diff = com.example.cloud.CloudSyncMappers.computeBidirectionalSyncDiff(
            localFamilies = emptyList(),
            localCategories = emptyList(),
            localActivities = emptyList(),
            localEvents = emptyList(),
            cloud = com.example.cloud.CloudBundle(
                dueAccounts = listOf(cloudAccRemoteOnly),
                dueTransactions = listOf(cloudTxRemoteOnly)
            ),
            localDueAccounts = listOf(localAcc),
            localDueTransactions = listOf(localTx)
        )

        assertEquals(listOf("local_due_1"), diff.dueAccountsToPush.map { it.id })
        assertEquals(listOf("local_tx_1"), diff.dueTransactionsToPush.map { it.id })
        assertEquals(listOf("cloud_due_2"), diff.dueAccountsToPull.map { it.id })
        assertEquals(listOf("cloud_tx_2"), diff.dueTransactionsToPull.map { it.id })
        assertTrue(diff.familiesToPull.isEmpty())
        assertTrue(diff.activitiesToPull.isEmpty())
        assertTrue(diff.eventsToPull.isEmpty())
        assertTrue(diff.hasDuesPullOrRemap)
        assertFalse(diff.hasLedgerPullOrRemap)

        val applied = com.example.data.DuesIdentityMatcher.applyCloudSyncToSnapshot(
            current = com.example.data.DuesKhataSnapshot(
                accounts = listOf(localAcc),
                transactions = listOf(localTx)
            ),
            accountsToPull = diff.dueAccountsToPull,
            transactionsToPull = diff.dueTransactionsToPull,
            localAccountIdRemaps = diff.localDueAccountIdRemaps,
            localTransactionIdRemaps = diff.localDueTransactionIdRemaps
        )
        assertEquals(2, applied.accounts.size)
        assertEquals(2, applied.transactions.size)

        val backupPlan = com.example.cloud.CloudSyncMappers.prepareCloudBackupPlan(
            localFamilies = emptyList(),
            localCategories = emptyList(),
            localActivities = emptyList(),
            localEvents = emptyList(),
            existingCloud = com.example.cloud.CloudBundle(),
            localDueAccounts = applied.accounts,
            localDueTransactions = applied.transactions
        )
        assertEquals(2, backupPlan.dueAccounts.size)
        assertEquals(2, backupPlan.dueTransactions.size)
    }

    @Test
    fun `LocalBackupManager exports and round-trips Dues Khata accounts and entries in Excel xlsx`() {
        val acc = com.example.data.DueAccount(
            id = "due_acc_1",
            name = "Haji Traders",
            phone = "03001234567",
            note = "Main Bazar, Lahore",
            createdAtMillis = 1764000000000L,
            updatedAtMillis = 1764000500000L
        )
        val txGave = com.example.data.DueTransaction(
            id = "due_tx_1",
            accountId = "due_acc_1",
            type = com.example.data.DueTransactionType.YOU_GAVE,
            amount = 15000L,
            note = "Cash udhar",
            dateMillis = 1764000000000L,
            createdAtMillis = 1764000100000L,
            updatedAtMillis = 1764000100000L
        )
        val txGot = com.example.data.DueTransaction(
            id = "due_tx_2",
            accountId = "due_acc_1",
            type = com.example.data.DueTransactionType.YOU_GOT,
            amount = 5000L,
            note = "Partial wapsi",
            dateMillis = 1764086400000L,
            createdAtMillis = 1764086500000L,
            updatedAtMillis = 1764086500000L
        )

        val xlsxBytes = com.example.drive.LocalBackupManager.serializeBackupXlsxToBytes(
            exportedAtMillis = 1764087000000L,
            categories = emptyList(),
            families = emptyList(),
            activities = emptyList(),
            events = emptyList(),
            dueAccounts = listOf(acc),
            dueTransactions = listOf(txGave, txGot)
        )

        val restored = com.example.drive.LocalBackupManager.parseBackupAuto(xlsxBytes)
        assertTrue(restored.activities.isEmpty())
        assertEquals(1, restored.dueAccounts.size)
        assertEquals("Haji Traders", restored.dueAccounts.first().name)
        assertEquals("03001234567", restored.dueAccounts.first().phone)
        assertEquals("Main Bazar, Lahore", restored.dueAccounts.first().note)
        assertEquals(2, restored.dueTransactions.size)
        assertEquals(15000L, restored.dueTransactions[0].amount)
        assertEquals(com.example.data.DueTransactionType.YOU_GAVE, restored.dueTransactions[0].type)
        assertEquals(5000L, restored.dueTransactions[1].amount)
        assertEquals(com.example.data.DueTransactionType.YOU_GOT, restored.dueTransactions[1].type)
    }

    @Test
    fun `AppLockManager hashPinWithRandomSalt produces distinct salted hashes and verifies accurately`() {
        val h1 = com.example.security.AppLockManager.hashPinWithRandomSalt("2580")
        val h2 = com.example.security.AppLockManager.hashPinWithRandomSalt("2580")
        assertTrue(h1.startsWith("v2:"))
        assertTrue(h2.startsWith("v2:"))
        assertNotEquals(h1, h2)
        assertTrue(com.example.security.AppLockManager.verifyPinHash("2580", h1))
        assertTrue(com.example.security.AppLockManager.verifyPinHash(" 2580 ", h2))
        assertFalse(com.example.security.AppLockManager.verifyPinHash("1234", h1))
        assertFalse(com.example.security.AppLockManager.verifyPinHash("", h1))
    }

    @Test
    fun `TrashedItemType localizedLabel returns accurate Urdu and English labels for Dues items`() {
        assertEquals(
            "ڈیوز کھاتہ",
            com.example.data.TrashedItemType.DUE_ACCOUNT.localizedLabel(com.example.ui.theme.AppLanguage.URDU)
        )
        assertEquals(
            "ڈیوز اینٹری",
            com.example.data.TrashedItemType.DUE_TRANSACTION.localizedLabel(com.example.ui.theme.AppLanguage.URDU)
        )
        assertEquals(
            "Dues Khata",
            com.example.data.TrashedItemType.DUE_ACCOUNT.localizedLabel(com.example.ui.theme.AppLanguage.ENGLISH)
        )
        assertEquals(
            "Dues Entry",
            com.example.data.TrashedItemType.DUE_TRANSACTION.localizedLabel(com.example.ui.theme.AppLanguage.ENGLISH)
        )
    }

    @Test
    fun `DuesIdentityMatcher preserves local receiptPath across cloud sync merge`() {
        val localAcc = com.example.data.DueAccount(
            id = "acc_1",
            name = "Karim Store",
            phone = "03001112233",
            updatedAtMillis = 1000L
        )
        val localTx = com.example.data.DueTransaction(
            id = "tx_1",
            accountId = "acc_1",
            type = com.example.data.DueTransactionType.YOU_GAVE,
            amount = 2000L,
            dateMillis = 1000L,
            createdAtMillis = 1000L,
            updatedAtMillis = 1000L,
            receiptPath = "/data/user/0/app/files/dues_receipts/receipt_1.jpg"
        )
        val newerCloudTx = localTx.copy(
            note = "Updated remotely",
            updatedAtMillis = 5000L,
            receiptPath = ""
        )
        val merged = com.example.data.DuesIdentityMatcher.applyCloudSyncToSnapshot(
            current = com.example.data.DuesKhataSnapshot(
                accounts = listOf(localAcc),
                transactions = listOf(localTx)
            ),
            accountsToPull = emptyList(),
            transactionsToPull = listOf(newerCloudTx),
            localAccountIdRemaps = emptyMap(),
            localTransactionIdRemaps = emptyMap()
        )
        assertEquals(1, merged.transactions.size)
        assertEquals("Updated remotely", merged.transactions.first().note)
        assertEquals(
            "/data/user/0/app/files/dues_receipts/receipt_1.jpg",
            merged.transactions.first().receiptPath
        )
    }

    @Test
    fun `EnglishStrings contain no Urdu script and HindiStrings localize core labels`() {
        val urduRegex = Regex("[\u0600-\u06FF]")
        val englishFields = listOf(
            EnglishStrings.navEvents,
            EnglishStrings.navFamilies,
            EnglishStrings.navWorld,
            EnglishStrings.navDues,
            EnglishStrings.navSettings,
            EnglishStrings.neondraLabel,
            EnglishStrings.cashLabel,
            EnglishStrings.haarLabel,
            EnglishStrings.salamiLabel,
            EnglishStrings.giftsLabel,
            EnglishStrings.homeGiftLabel,
            EnglishStrings.fatherPrefix,
            EnglishStrings.directionInLabel,
            EnglishStrings.directionOutLabel,
            EnglishStrings.fullEntry,
            EnglishStrings.newEntryLabel
        )
        englishFields.forEach { value ->
            assertFalse("Unexpected Urdu script in English label: $value", urduRegex.containsMatchIn(value))
        }

        assertEquals("Neondra", EnglishStrings.neondraLabel)
        assertEquals("Cash", EnglishStrings.cashLabel)
        assertEquals("S/O:", EnglishStrings.fatherPrefix)
        assertEquals("نیوندرا", UrduStrings.neondraLabel)
        assertEquals("نقد", UrduStrings.cashLabel)
        assertEquals("ولد:", UrduStrings.fatherPrefix)
        assertEquals("न्योंदरा", HindiStrings.neondraLabel)
        assertEquals("नकद", HindiStrings.cashLabel)
        assertEquals("पिता:", HindiStrings.fatherPrefix)
        assertEquals(HindiStrings, stringsForLanguage(AppLanguage.HINDI))
    }

    @Test
    fun `localizedEventTypeLabel and localizedDirectionLabel translate canonical keys across English Urdu and Hindi`() {
        assertEquals("Wedding", localizedEventTypeLabel("شادی", AppLanguage.ENGLISH))
        assertEquals("شادی", localizedEventTypeLabel("شادی", AppLanguage.URDU))
        assertEquals("शादी", localizedEventTypeLabel("شادی", AppLanguage.HINDI))

        assertEquals("Nikah", localizedEventTypeLabel("نکاح", AppLanguage.ENGLISH))
        assertEquals("निकाह", localizedEventTypeLabel("نکاح", AppLanguage.HINDI))

        assertEquals("Aqiqah", localizedEventTypeLabel("عقیقہ", AppLanguage.ENGLISH))
        assertEquals("अक़ीक़ा", localizedEventTypeLabel("عقیقہ", AppLanguage.HINDI))

        assertEquals("Birthday", localizedEventTypeLabel("سالگرہ", AppLanguage.ENGLISH))
        assertEquals("जन्मदिन", localizedEventTypeLabel("سالگرہ", AppLanguage.HINDI))

        assertEquals("In", localizedDirectionLabel(ActivityDirection.IN, AppLanguage.ENGLISH, short = true))
        assertEquals("Out (Given)", localizedDirectionLabel(ActivityDirection.OUT, AppLanguage.ENGLISH, short = false))
        assertEquals(HindiStrings.inShortLabel, localizedDirectionLabel(ActivityDirection.IN, AppLanguage.HINDI, short = true))
        assertEquals(HindiStrings.directionOutLabel, localizedDirectionLabel(ActivityDirection.OUT, AppLanguage.HINDI, short = false))
        assertEquals(UrduStrings.inShortLabel, localizedDirectionLabel(ActivityDirection.IN, AppLanguage.URDU, short = true))
    }

    @Test
    fun `formatReminderOffsetLabel formatRelativeDayBadge and gift formatters support English Urdu and Hindi`() {
        assertEquals("1 hour before", formatReminderOffsetLabel(60L, AppLanguage.ENGLISH))
        assertEquals("1 گھنٹہ پہلے", formatReminderOffsetLabel(60L, AppLanguage.URDU))
        assertEquals("1 घंटे पहले", formatReminderOffsetLabel(60L, AppLanguage.HINDI))

        val now = 1764000000000L
        val today = localDayStartMillis(now)
        assertEquals("Today", formatRelativeDayBadge(today, now, AppLanguage.ENGLISH))
        assertEquals("آج", formatRelativeDayBadge(today, now, AppLanguage.URDU))
        assertEquals("आज", formatRelativeDayBadge(today, now, AppLanguage.HINDI))
        assertEquals("2 दिन में", formatRelativeDayBadge(today + TimeUnit.DAYS.toMillis(2), now, AppLanguage.HINDI))

        assertEquals("2 Ladies Suit", formatSuitGiftItem("زنانہ سوٹ", 2, AppLanguage.ENGLISH))
        assertEquals("دو زنانہ سوٹ", formatSuitGiftItem("زنانہ سوٹ", 2, AppLanguage.URDU))
        assertEquals("2 महिला सूट", formatSuitGiftItem("زنانہ سوٹ", 2, AppLanguage.HINDI))

        assertEquals("3 kg Mango", formatKgGiftItem("آم", 3, AppLanguage.ENGLISH))
        assertEquals("تین کلوگرام آم", formatKgGiftItem("آم", 3, AppLanguage.URDU))
        assertEquals("3 किलो आम", formatKgGiftItem("آم", 3, AppLanguage.HINDI))
    }

    @Test
    fun `NoteItem checklistDoneCount wordCount and charCount compute accurately`() {
        val sample = com.example.data.NoteItem(
            id = "note_1",
            title = "Wedding Shopping",
            content = "Confirm tailor pickup",
            checklist = listOf(
                com.example.data.NoteChecklistItem(id = "c1", text = "Sherwani", isChecked = true),
                com.example.data.NoteChecklistItem(id = "c2", text = "Sweets", isChecked = false)
            ),
            isChecklistMode = true,
            isPinned = true,
            isArchived = false,
            colorTone = com.example.data.NoteColorTone.AMBER,
            category = com.example.data.NoteCategory.EVENT,
            createdAtMillis = 1000L,
            updatedAtMillis = 2000L
        )

        assertEquals(1, sample.checklistDoneCount())
        assertEquals(2, sample.checklistTotalCount())
        assertTrue(sample.wordCount() >= 6)
        assertTrue(sample.charCount() >= 40)
        assertTrue(sample.toShareText(AppLanguage.ENGLISH).contains("[x] Sherwani"))
    }

    @Test
    fun `NotesFilterHelper filters archive category search and sorts pinned notes first`() {
        val n1 = com.example.data.NoteItem(
            id = "n1",
            title = "Older Pinned",
            isPinned = true,
            isArchived = false,
            category = com.example.data.NoteCategory.FAMILY,
            updatedAtMillis = 1000L
        )
        val n2 = com.example.data.NoteItem(
            id = "n2",
            title = "Newer Regular",
            checklist = listOf(com.example.data.NoteChecklistItem(text = "Buy milk", isChecked = false)),
            isPinned = false,
            isArchived = false,
            category = com.example.data.NoteCategory.SHOPPING,
            updatedAtMillis = 5000L
        )
        val n3 = com.example.data.NoteItem(
            id = "n3",
            title = "Archived Secret",
            isPinned = false,
            isArchived = true,
            category = com.example.data.NoteCategory.PERSONAL,
            updatedAtMillis = 9000L
        )
        val all = listOf(n2, n1, n3)

        val active = com.example.data.NotesFilterHelper.filterAndSort(
            notes = all,
            searchQuery = "",
            selectedCategory = null,
            showArchived = false,
            sortOrder = com.example.data.NoteSortOrder.UPDATED_DESC
        )
        assertEquals(listOf("n1", "n2"), active.map { it.id })

        val shoppingMatch = com.example.data.NotesFilterHelper.filterAndSort(
            notes = all,
            searchQuery = "milk",
            selectedCategory = com.example.data.NoteCategory.SHOPPING,
            showArchived = false,
            sortOrder = com.example.data.NoteSortOrder.TITLE_AZ
        )
        assertEquals(listOf("n2"), shoppingMatch.map { it.id })

        val archived = com.example.data.NotesFilterHelper.filterAndSort(
            notes = all,
            searchQuery = "",
            selectedCategory = null,
            showArchived = true,
            sortOrder = com.example.data.NoteSortOrder.UPDATED_DESC
        )
        assertEquals(listOf("n3"), archived.map { it.id })

        val stats = com.example.data.NotesFilterHelper.summarize(all)
        assertEquals(2, stats.totalActive)
        assertEquals(1, stats.pinnedCount)
        assertEquals(1, stats.archivedCount)
        assertEquals(1, stats.totalTasks)
        assertEquals(0, stats.completedTasks)

        assertEquals("Notes", EnglishStrings.navNotes)
        assertEquals("نوٹس", UrduStrings.navNotes)
        assertEquals("नोट्स", HindiStrings.navNotes)
        assertEquals("نوٹ", com.example.data.TrashedItemType.NOTE.localizedLabel(AppLanguage.URDU))
    }

    @Test
    fun `CloudSyncMappers computes Notes bidirectional diff cleanly`() {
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
            createdAtMillis = 1000L,
            updatedAtMillis = 5000L
        )

        val localNewer = sampleNote.copy(id = "n_push", title = "Local Updated", updatedAtMillis = 9000L)
        val localOlder = sampleNote.copy(id = "n_pull", title = "Local Old", updatedAtMillis = 2000L)
        val localOnly = sampleNote.copy(id = "n_local", title = "Only Local", updatedAtMillis = 4000L)

        val cloudOlder = localNewer.copy(title = "Cloud Old", updatedAtMillis = 3000L)
        val cloudNewer = localOlder.copy(title = "Cloud Updated", updatedAtMillis = 8000L)
        val cloudOnly = sampleNote.copy(id = "n_cloud", title = "Only Cloud", updatedAtMillis = 7000L)

        val diff = com.example.cloud.CloudSyncMappers.computeBidirectionalSyncDiff(
            localFamilies = emptyList(),
            localCategories = emptyList(),
            localActivities = emptyList(),
            localEvents = emptyList(),
            cloud = com.example.cloud.CloudBundle(notes = listOf(cloudOlder, cloudNewer, cloudOnly)),
            localNotes = listOf(localNewer, localOlder, localOnly)
        )

        assertEquals(setOf("n_push", "n_local"), diff.notesToPush.map { it.id }.toSet())
        assertEquals(setOf("n_pull", "n_cloud"), diff.notesToPull.map { it.id }.toSet())
        assertTrue(diff.hasNotesPullOrRemap)
    }
}



