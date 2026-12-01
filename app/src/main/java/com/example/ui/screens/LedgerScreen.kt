package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.automirrored.rounded.EventNote
import com.example.ui.icons.automirrored.rounded.Sort
import com.example.ui.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import com.example.ui.icons.rounded.BarChart
import com.example.ui.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import com.example.ui.icons.rounded.Event
import com.example.ui.icons.rounded.EventAvailable
import com.example.ui.icons.rounded.ExpandLess
import com.example.ui.icons.rounded.ExpandMore
import com.example.ui.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import com.example.ui.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import com.example.ui.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.EventEntry
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.data.UiState
import com.example.drive.PdfReportGenerator
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DirectionPill
import com.example.ui.components.HeroLedgerSummaryCard
import com.example.ui.components.ReminderStatusBadge
import com.example.ui.components.adaptiveCategoryColor
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.formatDisplayDateTime
import com.example.ui.components.formatNeondraAmount
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.InBadgeFgDark
import com.example.ui.theme.InBadgeFgLight
import com.example.ui.theme.JakartaSansFamily
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NotoArabicFamily
import com.example.ui.theme.OutBadgeFgDark
import com.example.ui.theme.OutBadgeFgLight
import com.example.ui.viewmodel.DateRangeFilter
import com.example.ui.viewmodel.LedgerDashboardData
import com.example.ui.viewmodel.LedgerFilter
import com.example.ui.viewmodel.LedgerSortOrder
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class EventsSectionViewMode(val label: String) {
    FAMILIES("Families"),
    EVENTS("Events"),
    ALL_ENTRIES("All Entries")
}

fun LedgerSortOrder.localizedLabel(lang: AppLanguage): String = when (this) {
    LedgerSortOrder.FN -> lang.pick("Sort by: FN", "ترتیب: FN", "क्रम: FN")
    LedgerSortOrder.NAME_AZ -> lang.pick("Sort by: Name (A-Z)", "ترتیب: نام (A-Z)", "क्रम: नाम (A-Z)")
    LedgerSortOrder.EVENT_NAME -> lang.pick("Sort by: Event Name", "ترتیب: تقریب کا نام", "क्रम: इवेंट नाम")
    LedgerSortOrder.EVENT_TYPE -> lang.pick("Sort by: Event Type", "ترتیب: تقریب کی قسم", "क्रम: इवेंट प्रकार")
}

fun LedgerSortOrder.localizedShortLabel(lang: AppLanguage): String = when (this) {
    LedgerSortOrder.FN -> "FN"
    LedgerSortOrder.NAME_AZ -> lang.pick("Name", "نام", "नाम")
    LedgerSortOrder.EVENT_NAME -> lang.pick("Event", "تقریب", "इवेंट")
    LedgerSortOrder.EVENT_TYPE -> lang.pick("Type", "قسم", "प्रकार")
}

data class SameDateEventGroup(
    val groupKey: String,
    val eventName: String,
    val eventDayStartMillis: Long,
    val eventTypes: List<String>,
    val entries: List<ActivityRecord>,
    val totalIn: Long,
    val totalOut: Long
) {
    val netBalance: Long get() = totalIn - totalOut
}

internal fun filterAndSortFamiliesForLedger(
    families: List<FamilyProfile>,
    filteredActivities: List<ActivityRecord>,
    searchQuery: String,
    selectedAddress: String?,
    hasEntryLevelFilters: Boolean,
    sortOrder: LedgerSortOrder
): List<Pair<FamilyProfile, List<ActivityRecord>>> {
    val q = searchQuery.trim()
    val matched = families.mapNotNull { family ->
        val famActs = filteredActivities.filter { act ->
            FamilyIdentityMatcher.activityBelongsToFamily(act, family)
        }
        val matchesSearch = q.isEmpty() ||
            family.name.contains(q, ignoreCase = true) ||
            family.familyId.contains(q, ignoreCase = true) ||
            family.fatherName.contains(q, ignoreCase = true) ||
            family.address.contains(q, ignoreCase = true) ||
            famActs.isNotEmpty()
        val matchesAddress = selectedAddress == null ||
            family.address.equals(selectedAddress, ignoreCase = true) ||
            famActs.isNotEmpty()
        val matchesEntryFilter = !hasEntryLevelFilters || famActs.isNotEmpty()
        if (matchesSearch && matchesAddress && matchesEntryFilter) {
            family to famActs
        } else {
            null
        }
    }

    return when (sortOrder) {
        LedgerSortOrder.FN -> matched.sortedWith(
            compareBy<Pair<FamilyProfile, List<ActivityRecord>>> { it.first.familyId.trim().isEmpty() }
                .thenBy { it.first.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { it.first.familyId.trim().lowercase(Locale.ENGLISH) }
                .thenBy { it.first.name.trim().lowercase(Locale.ENGLISH) }
        )
        LedgerSortOrder.NAME_AZ -> matched.sortedWith(
            compareBy<Pair<FamilyProfile, List<ActivityRecord>>> { it.first.name.trim().isEmpty() }
                .thenBy { it.first.name.trim().lowercase(Locale.ENGLISH) }
                .thenBy { it.first.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE }
        )
        LedgerSortOrder.EVENT_NAME -> matched.sortedWith(
            compareBy<Pair<FamilyProfile, List<ActivityRecord>>> { (_, acts) ->
                val latest = acts.maxByOrNull { it.eventDateMillis }
                val label = latest?.eventDetail?.trim()?.takeIf { it.isNotEmpty() }
                    ?: latest?.eventType?.trim().orEmpty()
                label.isEmpty()
            }
                .thenBy { (_, acts) ->
                    val latest = acts.maxByOrNull { it.eventDateMillis }
                    val label = latest?.eventDetail?.trim()?.takeIf { it.isNotEmpty() }
                        ?: latest?.eventType?.trim().orEmpty()
                    label.lowercase(Locale.ENGLISH)
                }
                .thenByDescending { (_, acts) -> acts.maxOfOrNull { it.eventDateMillis } ?: Long.MIN_VALUE }
                .thenBy { it.first.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE }
        )
        LedgerSortOrder.EVENT_TYPE -> matched.sortedWith(
            compareBy<Pair<FamilyProfile, List<ActivityRecord>>> { (_, acts) ->
                val latest = acts.maxByOrNull { it.eventDateMillis }
                latest?.eventType?.trim().orEmpty().isEmpty()
            }
                .thenBy { (_, acts) ->
                    val latest = acts.maxByOrNull { it.eventDateMillis }
                    latest?.eventType?.trim().orEmpty().lowercase(Locale.ENGLISH)
                }
                .thenByDescending { (_, acts) -> acts.maxOfOrNull { it.eventDateMillis } ?: Long.MIN_VALUE }
                .thenBy { it.first.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE }
        )
    }
}

private fun compareByFnRecord(a: ActivityRecord, b: ActivityRecord): Int {
    val aBlank = a.familyId.trim().isEmpty()
    val bBlank = b.familyId.trim().isEmpty()
    if (aBlank != bBlank) return if (aBlank) 1 else -1
    val aNum = a.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE
    val bNum = b.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE
    if (aNum != bNum) return aNum.compareTo(bNum)
    val strCmp = a.familyId.trim().lowercase(Locale.ENGLISH).compareTo(b.familyId.trim().lowercase(Locale.ENGLISH))
    if (strCmp != 0) return strCmp
    return b.eventDateMillis.compareTo(a.eventDateMillis)
}

fun buildSameDateEventLists(
    activities: List<ActivityRecord>,
    sortOrder: LedgerSortOrder = LedgerSortOrder.FN
): List<SameDateEventGroup> {
    val groups = activities
        .filter { it.eventDetail.trim().isNotEmpty() }
        .groupBy { act ->
            val dayStart = localDayStartMillis(act.eventDateMillis)
            val normalizedName = act.eventDetail.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ENGLISH)
            "${dayStart}__$normalizedName"
        }
        .map { (key, groupEntries) ->
            val sortedEntries = when (sortOrder) {
                LedgerSortOrder.FN -> groupEntries.sortedWith(::compareByFnRecord)
                LedgerSortOrder.NAME_AZ -> groupEntries.sortedWith(
                    compareBy<ActivityRecord> { it.name.trim().isEmpty() }
                        .thenBy { it.name.trim().lowercase(Locale.ENGLISH) }
                        .thenComparator(::compareByFnRecord)
                )
                LedgerSortOrder.EVENT_NAME -> groupEntries.sortedWith(
                    compareBy<ActivityRecord> { it.eventDetail.trim().lowercase(Locale.ENGLISH) }
                        .thenComparator(::compareByFnRecord)
                )
                LedgerSortOrder.EVENT_TYPE -> groupEntries.sortedWith(
                    compareBy<ActivityRecord> { it.eventType.trim().lowercase(Locale.ENGLISH) }
                        .thenComparator(::compareByFnRecord)
                )
            }
            val displayName = sortedEntries.first().eventDetail.trim().replace(Regex("\\s+"), " ")
            val dayStart = localDayStartMillis(sortedEntries.first().eventDateMillis)
            val eventTypes = sortedEntries.map { it.eventType.trim() }.filter { it.isNotEmpty() }.distinct()
            val totalIn = sortedEntries.filter { it.parsedDirection == ActivityDirection.IN }.sumOf { it.totalAmount }
            val totalOut = sortedEntries.filter { it.parsedDirection == ActivityDirection.OUT }.sumOf { it.totalAmount }
            SameDateEventGroup(
                groupKey = key,
                eventName = displayName,
                eventDayStartMillis = dayStart,
                eventTypes = eventTypes,
                entries = sortedEntries,
                totalIn = totalIn,
                totalOut = totalOut
            )
        }

    return when (sortOrder) {
        LedgerSortOrder.FN -> groups.sortedWith(
            compareBy<SameDateEventGroup> { grp ->
                grp.entries.mapNotNull { it.familyId.trim().toIntOrNull() }.minOrNull() ?: Int.MAX_VALUE
            }
                .thenBy { grp -> grp.entries.none { it.familyId.isNotBlank() } }
                .thenBy { grp -> grp.entries.firstOrNull { it.familyId.isNotBlank() }?.familyId?.trim().orEmpty() }
                .thenByDescending { it.eventDayStartMillis }
        )
        LedgerSortOrder.NAME_AZ -> groups.sortedWith(
            compareBy<SameDateEventGroup> { grp ->
                grp.entries.firstOrNull { it.name.isNotBlank() }?.name?.trim()?.lowercase(Locale.ENGLISH).orEmpty()
            }
                .thenBy { it.eventName.lowercase(Locale.ENGLISH) }
                .thenByDescending { it.eventDayStartMillis }
        )
        LedgerSortOrder.EVENT_NAME -> groups.sortedWith(
            compareBy<SameDateEventGroup> { it.eventName.lowercase(Locale.ENGLISH) }
                .thenByDescending { it.eventDayStartMillis }
        )
        LedgerSortOrder.EVENT_TYPE -> groups.sortedWith(
            compareBy<SameDateEventGroup> { it.eventTypes.firstOrNull().orEmpty().lowercase(Locale.ENGLISH) }
                .thenBy { it.eventName.lowercase(Locale.ENGLISH) }
                .thenByDescending { it.eventDayStartMillis }
        )
    }
}

sealed interface UpcomingOccasionItem {
    val uniqueKey: String
    val eventDateMillis: Long

    data class Event(val entry: EventEntry) : UpcomingOccasionItem {
        override val uniqueKey: String = "event_${entry.id}"
        override val eventDateMillis: Long = entry.eventDateMillis
    }

    data class Activity(val record: ActivityRecord) : UpcomingOccasionItem {
        override val uniqueKey: String = "act_${record.id}"
        override val eventDateMillis: Long = record.eventDateMillis
    }
}

fun localDayStartMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun localDayEndMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
}

fun utcPickerMillisToLocalDayStart(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun localDayStartToUtcPickerMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply {
        timeInMillis = localMillis
    }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun filterLedgerActivities(
    activities: List<ActivityRecord>,
    searchQuery: String,
    selectedFilter: LedgerFilter,
    selectedAddress: String?,
    selectedCategoryFilter: String? = null,
    dateRangeFilter: DateRangeFilter,
    selectedEventTypes: Set<String> = emptySet(),
    sortOrder: LedgerSortOrder = LedgerSortOrder.FN
): List<ActivityRecord> {
    val q = searchQuery.trim()
    val rangeStart = dateRangeFilter.startDateMillis?.let(::localDayStartMillis)
    val rangeEnd = (dateRangeFilter.endDateMillis ?: dateRangeFilter.startDateMillis)?.let(::localDayEndMillis)

    val filtered = activities.filter { act ->
        val matchesDirection = when (selectedFilter) {
            LedgerFilter.ALL -> true
            LedgerFilter.IN -> act.parsedDirection == ActivityDirection.IN
            LedgerFilter.OUT -> act.parsedDirection == ActivityDirection.OUT
            LedgerFilter.REMINDERS -> act.reminderEnabled
        }
        val matchesAddress = selectedAddress == null ||
            act.address.equals(selectedAddress, ignoreCase = true)
        val matchesEventType = when {
            selectedEventTypes.isNotEmpty() -> selectedEventTypes.any {
                act.eventType.trim().equals(it.trim(), ignoreCase = true)
            }
            selectedCategoryFilter != null ->
                act.eventType.trim().equals(selectedCategoryFilter.trim(), ignoreCase = true)
            else -> true
        }
        val matchesDateRange = (rangeStart == null || act.eventDateMillis >= rangeStart) &&
            (rangeEnd == null || act.eventDateMillis <= rangeEnd)
        val matchesSearch = q.isEmpty() ||
            act.name.contains(q, ignoreCase = true) ||
            act.familyId.contains(q, ignoreCase = true) ||
            act.fatherName.contains(q, ignoreCase = true) ||
            act.address.contains(q, ignoreCase = true) ||
            act.eventType.contains(q, ignoreCase = true) ||
            act.eventDetail.contains(q, ignoreCase = true) ||
            act.homeItems.contains(q, ignoreCase = true)
        matchesDirection && matchesAddress && matchesEventType && matchesDateRange && matchesSearch
    }

    return when (sortOrder) {
        LedgerSortOrder.FN -> filtered.sortedWith(::compareByFnRecord)
        LedgerSortOrder.NAME_AZ -> filtered.sortedWith(
            compareBy<ActivityRecord> { it.name.trim().isEmpty() }
                .thenBy { it.name.trim().lowercase(Locale.ENGLISH) }
                .thenComparator(::compareByFnRecord)
        )
        LedgerSortOrder.EVENT_NAME -> filtered.sortedWith(
            compareBy<ActivityRecord> { it.eventDetail.trim().isEmpty() }
                .thenBy { it.eventDetail.trim().lowercase(Locale.ENGLISH) }
                .thenByDescending { it.eventDateMillis }
        )
        LedgerSortOrder.EVENT_TYPE -> filtered.sortedWith(
            compareBy<ActivityRecord> { it.eventType.trim().isEmpty() }
                .thenBy { it.eventType.trim().lowercase(Locale.ENGLISH) }
                .thenByDescending { it.eventDateMillis }
        )
    }
}

fun formatRelativeDayBadge(
    eventDateMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    language: AppLanguage = AppLanguage.ENGLISH
): String {
    val todayStart = localDayStartMillis(nowMillis)
    val eventStart = localDayStartMillis(eventDateMillis)
    val deltaDays = TimeUnit.MILLISECONDS.toDays(eventStart - todayStart)
    return when {
        deltaDays < 0L -> language.pick("Past", "گزشتہ", "बीता हुआ")
        deltaDays == 0L -> language.pick("Today", "آج", "आज")
        deltaDays == 1L -> language.pick("Tomorrow", "کل", "कल")
        deltaDays <= 365L -> language.pick("In $deltaDays days", "$deltaDays دن بعد", "$deltaDays दिन में")
        else -> language.pick("In ${deltaDays / 30} mo", "${deltaDays / 30} ماہ بعد", "${deltaDays / 30} माह में")
    }
}

fun buildUpcomingOccasionItems(
    events: List<EventEntry>,
    activities: List<ActivityRecord>,
    showAllSavedEvents: Boolean,
    searchQuery: String,
    selectedCategoryFilter: String?,
    nowMillis: Long = System.currentTimeMillis()
): List<UpcomingOccasionItem> {
    val todayStart = localDayStartMillis(nowMillis)
    val q = searchQuery.trim()

    val eventItems = events
        .filter { evt ->
            val matchesTime = showAllSavedEvents || evt.eventDateMillis >= todayStart
            val matchesCategory = selectedCategoryFilter == null ||
                evt.category.equals(selectedCategoryFilter, ignoreCase = true)
            val matchesSearch = q.isEmpty() ||
                evt.title.contains(q, ignoreCase = true) ||
                evt.description.contains(q, ignoreCase = true) ||
                evt.category.contains(q, ignoreCase = true) ||
                evt.location.contains(q, ignoreCase = true) ||
                evt.familyName.contains(q, ignoreCase = true)
            matchesTime && matchesCategory && matchesSearch
        }
        .map { UpcomingOccasionItem.Event(it) }

    val activityItems = activities
        .filter { act ->
            val matchesTime = act.eventDateMillis >= todayStart
            val matchesCategory = selectedCategoryFilter == null ||
                act.eventType.equals(selectedCategoryFilter, ignoreCase = true)
            val matchesSearch = q.isEmpty() ||
                act.name.contains(q, ignoreCase = true) ||
                act.eventType.contains(q, ignoreCase = true) ||
                act.eventDetail.contains(q, ignoreCase = true) ||
                act.address.contains(q, ignoreCase = true)
            matchesTime && matchesCategory && matchesSearch
        }
        .map { UpcomingOccasionItem.Activity(it) }

    return (eventItems + activityItems).sortedBy { it.eventDateMillis }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    state: UiState<LedgerDashboardData>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: LedgerFilter,
    onFilterChange: (LedgerFilter) -> Unit,
    selectedAddress: String?,
    onAddressFilterChange: (String?) -> Unit,
    selectedEventTypes: Set<String> = emptySet(),
    onToggleEventTypeFilter: (String) -> Unit = {},
    onClearEventTypeFilters: () -> Unit = {},
    sortOrder: LedgerSortOrder = LedgerSortOrder.FN,
    onSortOrderChange: (LedgerSortOrder) -> Unit = {},
    dateRangeFilter: DateRangeFilter = DateRangeFilter(),
    onDateRangeChange: (startMillis: Long?, endMillis: Long?, presetLabel: String?) -> Unit = { _, _, _ -> },
    onClearDateRange: () -> Unit = {},
    onClearAllFilters: () -> Unit = {},
    onManageCategoriesClick: () -> Unit,
    onQuickNeondraClick: () -> Unit = {},
    onActivityClick: (ActivityRecord) -> Unit,
    onEditActivityClick: (ActivityRecord) -> Unit = onActivityClick,
    onAddNeondraToEventList: (eventName: String, eventDateMillis: Long, eventType: String) -> Unit = { _, _, _ -> },
    onAddToEventList: (eventName: String, eventDateMillis: Long, eventType: String) -> Unit = { _, _, _ -> },
    onSaveFamily: (FamilyProfile) -> Unit = {},
    onDeleteFamily: (String) -> Unit = {},
    onQuickNeondraForFamily: (FamilyProfile) -> Unit = {},
    onNewActivityForFamily: (FamilyProfile) -> Unit = {},
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val isDark = LocalAppDarkTheme.current
    var viewMode by rememberSaveable { mutableStateOf(EventsSectionViewMode.FAMILIES) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDateFilterMenu by remember { mutableStateOf(false) }
    var showCustomDatePicker by remember { mutableStateOf(false) }
    var showAnalyticsSheet by remember { mutableStateOf(false) }
    var inspectingFamily by remember { mutableStateOf<FamilyProfile?>(null) }
    var editingFamily by remember { mutableStateOf<FamilyProfile?>(null) }
    var deletingFamily by remember { mutableStateOf<FamilyProfile?>(null) }

    val successData = (state as? UiState.Success)?.data

    if (showAnalyticsSheet && successData != null) {
        AnalyticsBottomSheet(
            activities = successData.activities,
            familiesCount = successData.families.size,
            catalog = successData.catalog,
            onExportPdfReport = {
                PdfReportGenerator.shareLedgerReportPdf(
                    context = context,
                    title = "Family Events Report",
                    entries = successData.activities,
                    familiesCount = successData.families.size
                )
            },
            onDismiss = { showAnalyticsSheet = false }
        )
    }

    if (showCustomDatePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = dateRangeFilter.startDateMillis,
            initialSelectedEndDateMillis = dateRangeFilter.endDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showCustomDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis
                        val e = pickerState.selectedEndDateMillis ?: s
                        if (s != null) {
                            val label = if (e != null && e != s) {
                                "${formatDisplayDate(s)} - ${formatDisplayDate(e)}"
                            } else {
                                formatDisplayDate(s)
                            }
                            onDateRangeChange(s, e, label)
                        }
                        showCustomDatePicker = false
                    }
                ) {
                    Text(lang.pick("Apply", "لاگو کریں", "लागू करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDatePicker = false }) {
                    Text(strings.cancelLabel)
                }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
        }
    }
    editingFamily?.let { famToEdit ->
        FamilyEditorDialog(
            initial = famToEdit,
            suggestedFn = successData?.catalog?.nextSuggestedFamilyId ?: "1",
            onDismiss = { editingFamily = null },
            onConfirm = { profile ->
                editingFamily = null
                onSaveFamily(profile)
            }
        )
    }

    deletingFamily?.let { famToDelete ->
        val linkedCount = successData?.activities?.count {
            FamilyIdentityMatcher.activityBelongsToFamily(it, famToDelete)
        } ?: 0
        AlertDialog(
            onDismissRequest = { deletingFamily = null },
            title = {
                Text(
                    lang.pick(
                        "Delete Family (FN ${famToDelete.familyId})?",
                        "فیملی (FN ${famToDelete.familyId}) حذف کریں؟",
                        "परिवार (FN ${famToDelete.familyId}) हटाएँ?"
                    )
                )
            },
            text = {
                Text(
                    buildString {
                        append(
                            lang.pick(
                                "Are you sure you want to delete \"${famToDelete.name}\" (FN ${famToDelete.familyId})?",
                                "کیا آپ واقعی \"${famToDelete.name}\" (FN ${famToDelete.familyId}) کو حذف کرنا چاہتے ہیں؟",
                                "क्या आप वाकई \"${famToDelete.name}\" (FN ${famToDelete.familyId}) को हटाना चाहते हैं?"
                            )
                        )
                        if (linkedCount > 0) {
                            append(
                                lang.pick(
                                    "\n\nThis family currently has $linkedCount ledger ${if (linkedCount == 1) "entry." else "entries."}",
                                    "\n\nاس فیملی کی فی الحال $linkedCount اینٹریاں موجود ہیں۔",
                                    "\n\nइस परिवार में वर्तमान में $linkedCount लेजर एंट्रियाँ हैं।"
                                )
                            )
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingFamily = null
                        onDeleteFamily(famToDelete.id)
                    }
                ) {
                    Text(strings.deleteLabel, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingFamily = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }

    inspectingFamily?.let { fam ->
        val famActs = (successData?.activities ?: emptyList())
            .filter { FamilyIdentityMatcher.activityBelongsToFamily(it, fam) }
            .sortedByDescending { it.eventDateMillis }
        FamilyEntriesBottomSheet(
            family = fam,
            entries = famActs,
            catalog = successData?.catalog ?: com.example.data.DropdownCatalog(),
            onDismiss = { inspectingFamily = null },
            onQuickNeondra = {
                inspectingFamily = null
                onQuickNeondraForFamily(fam)
            },
            onNewEntry = {
                inspectingFamily = null
                onNewActivityForFamily(fam)
            },
            onEntryClick = { record ->
                inspectingFamily = null
                onActivityClick(record)
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_activity_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.newEntryLabel
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (state) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is UiState.Success -> {
                    val data = state.data

                    val filteredList = remember(
                        data.activities,
                        searchQuery,
                        selectedFilter,
                        selectedAddress,
                        selectedEventTypes,
                        dateRangeFilter,
                        sortOrder
                    ) {
                        filterLedgerActivities(
                            activities = data.activities,
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter,
                            selectedAddress = selectedAddress,
                            dateRangeFilter = dateRangeFilter,
                            selectedEventTypes = selectedEventTypes,
                            sortOrder = sortOrder
                        )
                    }

                    val sameDateEventLists = remember(filteredList, sortOrder) {
                        buildSameDateEventLists(filteredList, sortOrder)
                    }

                    val hasEntryLevelFilters = selectedFilter != LedgerFilter.ALL ||
                        selectedEventTypes.isNotEmpty() ||
                        dateRangeFilter.isActive

                    val ledgerFamilies = remember(
                        data.families,
                        filteredList,
                        searchQuery,
                        selectedAddress,
                        hasEntryLevelFilters,
                        sortOrder
                    ) {
                        filterAndSortFamiliesForLedger(
                            families = data.families,
                            filteredActivities = filteredList,
                            searchQuery = searchQuery,
                            selectedAddress = selectedAddress,
                            hasEntryLevelFilters = hasEntryLevelFilters,
                            sortOrder = sortOrder
                        )
                    }

                    val hasAnyActiveFilterOrSort = selectedFilter != LedgerFilter.ALL ||
                        selectedAddress != null ||
                        selectedEventTypes.isNotEmpty() ||
                        dateRangeFilter.isActive ||
                        searchQuery.isNotBlank() ||
                        sortOrder != LedgerSortOrder.FN

                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .testTag("main_occasions_lazy_column"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "hero_summary") {
                            HeroLedgerSummaryCard(summary = data.summary)
                        }

                        item(key = "quick_actions_row") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onQuickNeondraClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("ledger_quick_neondra_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.neondraLabel,
                                        fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = onAddClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("ledger_new_entry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.fullEntry, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        item(key = "search_bar") {
                            val launchVoiceSearch = rememberVoiceInputLauncher(
                                prompt = strings.voiceInputHint,
                                onResult = onSearchQueryChange
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = { Text(strings.searchPlaceholder) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onSearchQueryChange("") }) {
                                                Icon(Icons.Rounded.Clear, contentDescription = strings.clearFilter)
                                            }
                                        }
                                        IconButton(
                                            onClick = launchVoiceSearch,
                                            modifier = Modifier.testTag("ledger_voice_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Mic,
                                                contentDescription = strings.voiceInputHint,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ledger_search_input")
                            )
                        }

                        item(key = "ledger_view_mode_toggle") {
                            val modes = EventsSectionViewMode.entries
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                modes.forEachIndexed { index, mode ->
                                    val count = when (mode) {
                                        EventsSectionViewMode.FAMILIES -> ledgerFamilies.size
                                        EventsSectionViewMode.EVENTS -> sameDateEventLists.size
                                        EventsSectionViewMode.ALL_ENTRIES -> filteredList.size
                                    }
                                    val modeTitle = when (mode) {
                                        EventsSectionViewMode.FAMILIES -> strings.viewModeFamilies
                                        EventsSectionViewMode.EVENTS -> strings.viewModeEvents
                                        EventsSectionViewMode.ALL_ENTRIES -> strings.viewModeAllEntries
                                    }
                                    val isSelected = viewMode == mode
                                    SegmentedButton(
                                        selected = isSelected,
                                        onClick = { viewMode = mode },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                        icon = {},
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("events_mode_${mode.name.lowercase(Locale.ENGLISH)}")
                                    ) {
                                        Text(
                                            text = "$modeTitle ($count)",
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "ledger_filters_header") {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                        AssistChip(
                                            onClick = { showAnalyticsSheet = true },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.BarChart,
                                                    contentDescription = strings.analyticsCharts,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(strings.analyticsCharts, fontWeight = FontWeight.SemiBold)
                                            },
                                            modifier = Modifier.testTag("ledger_analytics_button")
                                        )

                                        Box {
                                            AssistChip(
                                                onClick = { showDateFilterMenu = true },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DateRange,
                                                        contentDescription = strings.dateFilter,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = dateRangeFilter.presetLabel ?: strings.dateFilter,
                                                        fontWeight = if (dateRangeFilter.isActive) FontWeight.Bold else FontWeight.SemiBold
                                                    )
                                                },
                                                modifier = Modifier.testTag("ledger_date_filter_button")
                                            )
                                            DropdownMenu(
                                                expanded = showDateFilterMenu,
                                                onDismissRequest = { showDateFilterMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(lang.pick("All Dates", "تمام تاریخیں", "सभी तारीखें")) },
                                                    onClick = {
                                                        onClearDateRange()
                                                        showDateFilterMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(lang.pick("Today", "آج", "आज")) },
                                                    onClick = {
                                                        val now = System.currentTimeMillis()
                                                        onDateRangeChange(now, now, lang.pick("Today", "آج", "आज"))
                                                        showDateFilterMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(lang.pick("Last 7 Days", "آخری 7 دن", "पिछले 7 दिन")) },
                                                    onClick = {
                                                        val now = System.currentTimeMillis()
                                                        onDateRangeChange(now - 6L * 86_400_000L, now, lang.pick("7 Days", "7 دن", "7 दिन"))
                                                        showDateFilterMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(lang.pick("This Month", "اس ماہ", "इस महीने")) },
                                                    onClick = {
                                                        val cal = Calendar.getInstance()
                                                        cal.set(Calendar.DAY_OF_MONTH, 1)
                                                        val start = cal.timeInMillis
                                                        val end = System.currentTimeMillis()
                                                        onDateRangeChange(start, end, lang.pick("This Month", "اس ماہ", "इस महीने"))
                                                        showDateFilterMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(lang.pick("This Year", "اس سال", "इस साल")) },
                                                    onClick = {
                                                        val cal = Calendar.getInstance()
                                                        cal.set(Calendar.MONTH, Calendar.JANUARY)
                                                        cal.set(Calendar.DAY_OF_MONTH, 1)
                                                        val start = cal.timeInMillis
                                                        val end = System.currentTimeMillis()
                                                        onDateRangeChange(start, end, lang.pick("This Year", "اس سال", "इस साल"))
                                                        showDateFilterMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(lang.pick("Custom Date Range...", "اپنی مرضی کی تاریخ...", "कस्टम तारीख चुनें...")) },
                                                    onClick = {
                                                        showDateFilterMenu = false
                                                        showCustomDatePicker = true
                                                    }
                                                )
                                            }
                                        }

                                        if (hasAnyActiveFilterOrSort) {
                                            AssistChip(
                                                onClick = onClearAllFilters,
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Clear,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                },
                                                label = { Text(strings.reset) },
                                                modifier = Modifier.testTag("ledger_clear_filters_button")
                                            )
                                        }

                                        Box {
                                            AssistChip(
                                                onClick = { showSortMenu = true },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                                        contentDescription = strings.sortPrefix,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = "${strings.sortPrefix}: ${sortOrder.localizedShortLabel(lang)}",
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                modifier = Modifier.testTag("ledger_sort_button")
                                            )
                                            DropdownMenu(
                                                expanded = showSortMenu,
                                                onDismissRequest = { showSortMenu = false }
                                            ) {
                                                LedgerSortOrder.entries.forEach { option ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = option.localizedLabel(lang),
                                                                fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal
                                                            )
                                                        },
                                                        trailingIcon = if (option == sortOrder) {
                                                            {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                        } else null,
                                                        onClick = {
                                                            onSortOrderChange(option)
                                                            showSortMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                        when (viewMode) {
                            EventsSectionViewMode.FAMILIES -> {
                                if (ledgerFamilies.isEmpty()) {
                                    item(key = "ledger_families_empty") {
                                        EmptyLedgerState(
                                            hasAnyData = data.families.isNotEmpty() || data.activities.isNotEmpty(),
                                            onAddClick = onAddClick
                                        )
                                    }
                                } else {
                                    items(
                                        items = ledgerFamilies,
                                        key = { "events_family_${it.first.id}" }
                                    ) { (family, famActs) ->
                                        val summary = computeFamilyFinancialSummary(famActs)
                                        FamilyDirectoryCard(
                                            family = family,
                                            entriesCount = famActs.size,
                                            summary = summary,
                                            isDark = isDark,
                                            onCardClick = { inspectingFamily = family },
                                            onEditClick = { editingFamily = family },
                                            onDeleteClick = { deletingFamily = family },
                                            onQuickNeondraClick = { onQuickNeondraForFamily(family) },
                                            onNewEntryClick = { onNewActivityForFamily(family) }
                                        )
                                    }
                                }
                            }

                            EventsSectionViewMode.EVENTS -> {
                                if (sameDateEventLists.isEmpty()) {
                                    item(key = "event_lists_empty") {
                                        EmptyEventListsCard(
                                            onQuickNeondraClick = onQuickNeondraClick,
                                            onAddClick = onAddClick
                                        )
                                    }
                                } else {
                                    items(
                                        items = sameDateEventLists,
                                        key = { "event_group_${it.groupKey}" }
                                    ) { group ->
                                        SameDateEventGroupCard(
                                            group = group,
                                            catalog = data.catalog,
                                            onEntryClick = onActivityClick,
                                            onAddNeondraClick = {
                                                onAddNeondraToEventList(
                                                    group.eventName,
                                                    group.eventDayStartMillis,
                                                    group.eventTypes.firstOrNull().orEmpty()
                                                )
                                            },
                                            onAddFullEntryClick = {
                                                onAddToEventList(
                                                    group.eventName,
                                                    group.eventDayStartMillis,
                                                    group.eventTypes.firstOrNull().orEmpty()
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            EventsSectionViewMode.ALL_ENTRIES -> {
                                if (filteredList.isEmpty()) {
                                    item(key = "ledger_empty") {
                                        EmptyLedgerState(
                                            hasAnyData = data.activities.isNotEmpty(),
                                            onAddClick = onAddClick
                                        )
                                    }
                                } else {
                                    items(
                                        items = filteredList,
                                        key = { "ledger_${it.id}" }
                                    ) { activity ->
                                        val (catColor, catIcon) = data.catalog.resolveCategoryVisual(activity.eventType)
                                        SwipeToEditContainer(
                                            editLabel = lang.pick("Edit", "ترمیم", "संपादित करें"),
                                            onEdit = { onEditActivityClick(activity) }
                                        ) {
                                            ActivitySummaryCard(
                                                record = activity,
                                                categoryColor = catColor,
                                                categoryIcon = catIcon,
                                                onClick = { onActivityClick(activity) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeToEditContainer(
    editLabel: String,
    onEdit: () -> Unit,
    content: @Composable () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) {
                onEdit()
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = editLabel,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = editLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    ) {
        content()
    }
}

@Composable
private fun RelativeDayPill(
    label: String,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isUrgent = label == lang.pick("Today", "آج", "आज") ||
        label == lang.pick("Tomorrow", "کل", "कल")
    val isPast = label == lang.pick("Past", "گزشتہ", "बीता हुआ")
    val containerColor = when {
        isUrgent -> MaterialTheme.colorScheme.tertiaryContainer
        isPast -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = when {
        isUrgent -> MaterialTheme.colorScheme.onTertiaryContainer
        isPast -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun UpcomingEventOccasionCard(
    event: EventEntry,
    categoryColor: Color,
    categoryIcon: ImageVector,
    relativeBadge: String,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("upcoming_event_card_${event.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    RelativeDayPill(label = relativeBadge)
                    CategoryBadge(
                        label = event.category.ifBlank { "Event" },
                        color = categoryColor,
                        icon = categoryIcon
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_upcoming_event_${event.id}")
                ) {
                    val lang = LocalAppLanguage.current
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = lang.pick("Edit Event", "ایونٹ ترمیم کریں", "इवेंट संपादित करें"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (event.description.isNotBlank()) {
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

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
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatDisplayDate(event.eventDateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = JakartaSansFamily
                    )
                }
            }

            if (event.location.isNotBlank() || event.familyName.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (event.location.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = event.location,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (event.familyName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = event.familyName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingActivityOccasionCard(
    record: ActivityRecord,
    categoryColor: Color,
    categoryIcon: ImageVector,
    relativeBadge: String,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("upcoming_activity_card_${record.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    RelativeDayPill(label = relativeBadge)
                    CategoryBadge(
                        label = record.eventType,
                        color = categoryColor,
                        icon = categoryIcon
                    )
                    DirectionPill(direction = record.parsedDirection)
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_upcoming_activity_${record.id}")
                ) {
                    val lang = LocalAppLanguage.current
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = lang.pick("Edit Entry", "اینٹری ترمیم کریں", "एंट्री संपादित करें"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = if (record.eventDetail.isNotBlank()) {
                    "${record.name} — ${record.eventDetail}"
                } else {
                    record.name
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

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
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatDisplayDate(record.eventDateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = JakartaSansFamily
                    )
                }
                Text(
                    text = formatNeondraAmount(record.totalAmount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EmptyUpcomingOccasionsCard(
    hasSavedEvents: Boolean,
    onNewEventClick: () -> Unit,
    onShowAllSaved: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EventAvailable,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = lang.pick("No upcoming occasions yet", "ابھی کوئی آنے والی تقریب نہیں ہے", "अभी कोई आगामी कार्यक्रम नहीं है"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (hasSavedEvents) {
                    lang.pick(
                        "All saved events are in the past. Tap \"All Saved\" above or add a new event.",
                        "تمام محفوظ ایونٹس گزر چکے ہیں۔ اوپر \"تمام محفوظ\" دیکھیں یا نیا ایونٹ شامل کریں۔",
                        "सभी सहेजे गए इवेंट बीत चुके हैं। ऊपर \"सभी सेव\" देखें या नया इवेंट जोड़ें।"
                    )
                } else {
                    lang.pick(
                        "Add a wedding, dinner, birthday, or family gathering to keep it saved offline on your device.",
                        "شادی، دعوت، سالگرہ یا خاندانی تقریب اپنے فون پر آف لائن محفوظ کرنے کے لیے شامل کریں۔",
                        "शादी, दावत, जन्मदिन या पारिवारिक कार्यक्रम को अपने डिवाइस पर ऑफ़लाइन सहेजने के लिए जोड़ें।"
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onNewEventClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_upcoming_add_event_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lang.pick("Add Event", "ایونٹ شامل کریں", "इवेंट जोड़ें"))
                }
                if (hasSavedEvents) {
                    AssistChip(
                        onClick = onShowAllSaved,
                        label = { Text(lang.pick("View Past", "گزشتہ دیکھیں", "पिछले देखें")) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ActivitySummaryCard(
    record: ActivityRecord,
    categoryColor: Color,
    categoryIcon: ImageVector,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("activity_card_${record.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (record.familyId.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "FN ${record.familyId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontFamily = JakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = record.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildList {
                            if (record.fatherName.isNotBlank()) add("${strings.fatherPrefix} ${record.fatherName}")
                            if (record.address.isNotBlank()) add(record.address)
                        }.joinToString(" • ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                DirectionPill(direction = record.parsedDirection)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(
                    label = record.eventType,
                    color = categoryColor,
                    icon = categoryIcon
                )
                if (record.eventDetail.isNotBlank()) {
                    Text(
                        text = record.eventDetail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (record.homeItems.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.giftsLabel}: ${record.homeItems}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            val hasMoneyBreakdown = record.cashAmount > 0L || record.haarAmount > 0L || record.salamiAmount > 0L
            if (hasMoneyBreakdown) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (record.cashAmount > 0L) {
                        MoneyTagChip(label = strings.cashLabel, amount = record.cashAmount, tone = 0)
                    }
                    if (record.haarAmount > 0L) {
                        MoneyTagChip(label = strings.haarLabel, amount = record.haarAmount, tone = 1)
                    }
                    if (record.salamiAmount > 0L) {
                        MoneyTagChip(label = strings.salamiLabel, amount = record.salamiAmount, tone = 2)
                    }
                    if (record.neondraAmount > 0L) {
                        MoneyTagChip(label = strings.neondraLabel, amount = record.neondraAmount, tone = 3)
                    }
                }
            }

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
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatDisplayDate(record.eventDateMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = JakartaSansFamily
                    )
                    if (record.reminderEnabled) {
                        ReminderStatusBadge(label = lang.pick("Reminder", "یاددہانی", "रिमाइंडर"))
                    }
                }

                Text(
                    text = "${strings.amountLabel}: ${formatNeondraAmount(record.totalAmount)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (record.createdAtMillis > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = formatDisplayDateTime(record.createdAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = JakartaSansFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun MoneyTagChip(label: String, amount: Long, tone: Int = 0) {
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val (bg, fg) = when (tone % 4) {
        1 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.72f else 0.75f) to MaterialTheme.colorScheme.onSecondaryContainer
        2 -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = if (isDark) 0.72f else 0.75f) to MaterialTheme.colorScheme.onTertiaryContainer
        3 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.75f else 0.65f) to MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f) to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = if (isDark) BorderStroke(0.75.dp, fg.copy(alpha = 0.3f)) else null
    ) {
        Text(
            text = "$label ${formatNeondraAmount(amount)}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SameDateEventGroupCard(
    group: SameDateEventGroup,
    catalog: com.example.data.DropdownCatalog,
    onEntryClick: (ActivityRecord) -> Unit,
    onAddNeondraClick: () -> Unit,
    onAddFullEntryClick: () -> Unit
) {
    var expanded by remember(group.groupKey) { mutableStateOf(true) }
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val inColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val outColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight
    val netPrefix = if (group.netBalance >= 0L) "+" else ""

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_list_card_${group.groupKey}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = group.eventName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatDisplayDate(group.eventDayStartMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = JakartaSansFamily
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${group.entries.size} ${if (group.entries.size == 1) lang.pick("entry", "اینٹری", "एंट्री") else lang.pick("entries", "اینٹریاں", "एंट्रियाँ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) {
                            lang.pick("Collapse event list", "فہرست سمیٹیں", "लिस्ट समेटें")
                        } else {
                            lang.pick("Expand event list", "فہرست کھولیں", "लिस्ट खोलें")
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onAddNeondraClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("event_add_neondra_${group.groupKey}")
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.neondraLabel,
                        fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onAddFullEntryClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("event_add_full_${group.groupKey}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.fullEntry, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (group.eventTypes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    group.eventTypes.forEach { evType ->
                        val (catColor, catIcon) = catalog.resolveCategoryVisual(evType)
                        CategoryBadge(label = evType, color = catColor, icon = catIcon)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.inShortLabel}: ${formatNeondraAmount(group.totalIn)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = inColor
                    )
                    Text(
                        text = "${strings.outShortLabel}: ${formatNeondraAmount(group.totalOut)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = outColor
                    )
                    Text(
                        text = "${strings.netLabel}: $netPrefix${formatNeondraAmount(group.netBalance)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                group.entries.forEach { entry ->
                    val (catColor, catIcon) = catalog.resolveCategoryVisual(entry.eventType)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.35f),
                        border = if (isDark) BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onEntryClick(entry) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (entry.familyId.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "FN ${entry.familyId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontFamily = JakartaSansFamily,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = buildList {
                                            if (entry.fatherName.isNotBlank()) add("${strings.fatherPrefix} ${entry.fatherName}")
                                            if (entry.address.isNotBlank()) add(entry.address)
                                        }.joinToString(" • ")
                                        if (sub.isNotEmpty()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                DirectionPill(direction = entry.parsedDirection)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (entry.eventType.isNotBlank()) {
                                    CategoryBadge(label = entry.eventType, color = catColor, icon = catIcon)
                                }
                                if (entry.reminderEnabled) {
                                    ReminderStatusBadge(label = lang.pick("Reminder", "یاددہانی", "रिमाइंडर"))
                                }
                            }

                            if (entry.homeItems.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${strings.giftsLabel}: ${entry.homeItems}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            val hasAnyMoney = entry.cashAmount > 0L || entry.haarAmount > 0L ||
                                entry.salamiAmount > 0L || entry.neondraAmount > 0L
                            if (hasAnyMoney) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (entry.cashAmount > 0L) {
                                        MoneyTagChip(label = strings.cashLabel, amount = entry.cashAmount, tone = 0)
                                    }
                                    if (entry.haarAmount > 0L) {
                                        MoneyTagChip(label = strings.haarLabel, amount = entry.haarAmount, tone = 1)
                                    }
                                    if (entry.salamiAmount > 0L) {
                                        MoneyTagChip(label = strings.salamiLabel, amount = entry.salamiAmount, tone = 2)
                                    }
                                    if (entry.neondraAmount > 0L) {
                                        MoneyTagChip(label = strings.neondraLabel, amount = entry.neondraAmount, tone = 3)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = formatDisplayDate(entry.eventDateMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = JakartaSansFamily
                                    )
                                    if (entry.createdAtMillis > 0L) {
                                        Text(
                                            text = formatDisplayDateTime(entry.createdAtMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            fontFamily = JakartaSansFamily
                                        )
                                    }
                                }
                                Text(
                                    text = "${strings.amountLabel}: ${formatNeondraAmount(entry.totalAmount)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyEventListsCard(
    onQuickNeondraClick: () -> Unit,
    onAddClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = lang.pick("No Event Lists Yet", "ابھی کوئی ایونٹ لسٹ نہیں ہے", "अभी कोई इवेंट लिस्ट नहीं है"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onQuickNeondraClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        strings.neondraLabel,
                        fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.fullEntry)
                }
            }
        }
    }
}

@Composable
internal fun EmptyLedgerState(
    hasAnyData: Boolean,
    onAddClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (hasAnyData) Icons.Rounded.Search else Icons.AutoMirrored.Rounded.EventNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = if (hasAnyData) {
                    lang.pick("No matching entries found", "کوئی مماثل اینٹری نہیں ملی", "कोई मिलती-जुलती एंट्री नहीं मिली")
                } else {
                    lang.pick("No ledger entries yet", "ابھی کوئی اینٹری درج نہیں ہے", "अभी कोई एंट्री दर्ज नहीं है")
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (!hasAnyData) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable(onClick = onAddClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = lang.pick("Add First Entry", "پہلی اینٹری شامل کریں", "पहली एंट्री जोड़ें"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}
