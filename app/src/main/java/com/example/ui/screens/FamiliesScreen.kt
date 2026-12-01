package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.example.ui.icons.automirrored.rounded.CompareArrows
import com.example.ui.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import com.example.ui.icons.automirrored.rounded.Sort
import com.example.ui.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import com.example.ui.icons.rounded.BarChart
import com.example.ui.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import com.example.ui.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import com.example.ui.icons.rounded.EventNote
import com.example.ui.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import com.example.ui.icons.rounded.Mic
import com.example.ui.icons.rounded.PictureAsPdf
import com.example.ui.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.SingleFamilyInOutComparison
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.DropdownCatalog
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.data.UiState
import com.example.drive.PdfReportGenerator
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DirectionPill
import com.example.ui.components.HeroLedgerSummaryCard
import com.example.ui.components.ReminderStatusBadge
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

enum class FamiliesTab {
    FAMILIES,
    EVENTS,
    ALL_ENTRIES,
    COMPARE
}

enum class FamiliesSortOrder(val label: String) {
    FN("By FN"),
    NAME("By Name"),
    EVENT("By Event")
}

fun FamiliesSortOrder.localizedLabel(lang: AppLanguage): String = when (this) {
    FamiliesSortOrder.FN -> lang.pick("By FN", "FN کے مطابق", "FN के अनुसार")
    FamiliesSortOrder.NAME -> lang.pick("By Name", "نام کے مطابق", "नाम के अनुसार")
    FamiliesSortOrder.EVENT -> lang.pick("By Event", "تقریب کے مطابق", "इवेंट के अनुसार")
}

internal fun sortFamiliesDirectory(
    families: List<FamilyProfile>,
    activitiesByFamilyDocId: Map<String, List<ActivityRecord>>,
    sortOrder: FamiliesSortOrder
): List<FamilyProfile> {
    return when (sortOrder) {
        FamiliesSortOrder.FN -> families.sortedWith(
            compareBy<FamilyProfile> { it.familyId.trim().isEmpty() }
                .thenBy { it.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { it.familyId.trim().lowercase(Locale.ENGLISH) }
                .thenBy { it.name.trim().lowercase(Locale.ENGLISH) }
        )
        FamiliesSortOrder.NAME -> families.sortedWith(
            compareBy<FamilyProfile> { it.name.trim().isEmpty() }
                .thenBy { it.name.trim().lowercase(Locale.ENGLISH) }
                .thenBy { it.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { it.familyId.trim().lowercase(Locale.ENGLISH) }
        )
        FamiliesSortOrder.EVENT -> families.sortedWith(
            compareBy<FamilyProfile> { fam ->
                val famActs = activitiesByFamilyDocId[fam.id].orEmpty()
                val latest = famActs.maxByOrNull { it.eventDateMillis }
                val label = latest?.eventDetail?.trim()?.replace(Regex("\\s+"), " ")
                    ?.takeIf { it.isNotEmpty() }
                    ?: latest?.eventType?.trim().orEmpty()
                label.isEmpty()
            }
                .thenBy { fam ->
                    val famActs = activitiesByFamilyDocId[fam.id].orEmpty()
                    val latest = famActs.maxByOrNull { it.eventDateMillis }
                    val label = latest?.eventDetail?.trim()?.replace(Regex("\\s+"), " ")
                        ?.takeIf { it.isNotEmpty() }
                        ?: latest?.eventType?.trim().orEmpty()
                    label.lowercase(Locale.ENGLISH)
                }
                .thenByDescending { fam ->
                    activitiesByFamilyDocId[fam.id].orEmpty().maxOfOrNull { it.eventDateMillis } ?: Long.MIN_VALUE
                }
                .thenBy { it.familyId.trim().toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { it.name.trim().lowercase(Locale.ENGLISH) }
        )
    }
}

internal fun sortEventDirectoryGroups(
    groups: List<EventDirectoryGroup>,
    sortOrder: FamiliesSortOrder
): List<EventDirectoryGroup> {
    return when (sortOrder) {
        FamiliesSortOrder.FN -> groups.sortedWith(
            compareBy<EventDirectoryGroup> { grp ->
                grp.entries.mapNotNull { it.familyId.trim().toIntOrNull() }.minOrNull() ?: Int.MAX_VALUE
            }
                .thenBy { grp -> grp.entries.none { it.familyId.isNotBlank() } }
                .thenBy { grp ->
                    grp.entries.filter { it.familyId.isNotBlank() }
                        .minOfOrNull { it.familyId.trim().lowercase(Locale.ENGLISH) }
                        .orEmpty()
                }
                .thenByDescending { it.dayStartMillis }
                .thenBy { it.title.trim().lowercase(Locale.ENGLISH) }
        )
        FamiliesSortOrder.NAME -> groups.sortedWith(
            compareBy<EventDirectoryGroup> { grp ->
                grp.entries.none { it.name.isNotBlank() }
            }
                .thenBy { grp ->
                    grp.entries.mapNotNull {
                        it.name.trim().takeIf { n -> n.isNotEmpty() }?.lowercase(Locale.ENGLISH)
                    }.minOrNull().orEmpty()
                }
                .thenBy { it.title.trim().lowercase(Locale.ENGLISH) }
                .thenByDescending { it.dayStartMillis }
        )
        FamiliesSortOrder.EVENT -> groups.sortedWith(
            compareBy<EventDirectoryGroup> { it.title.trim().isEmpty() }
                .thenBy { it.title.trim().lowercase(Locale.ENGLISH) }
                .thenByDescending { it.dayStartMillis }
        )
    }
}

data class FamilyFinancialSummary(
    val totalIn: Long,
    val totalOut: Long,
    val cashIn: Long,
    val cashOut: Long,
    val haarIn: Long,
    val haarOut: Long,
    val salamiIn: Long,
    val salamiOut: Long,
    val neondraIn: Long,
    val neondraOut: Long,
    val homeGiftInCount: Int,
    val homeGiftOutCount: Int
)

internal fun computeFamilyFinancialSummary(entries: List<ActivityRecord>): FamilyFinancialSummary {
    val inList = entries.filter { it.parsedDirection == ActivityDirection.IN }
    val outList = entries.filter { it.parsedDirection == ActivityDirection.OUT }
    return FamilyFinancialSummary(
        totalIn = inList.sumOf { it.totalAmount },
        totalOut = outList.sumOf { it.totalAmount },
        cashIn = inList.sumOf { it.cashAmount },
        cashOut = outList.sumOf { it.cashAmount },
        haarIn = inList.sumOf { it.haarAmount },
        haarOut = outList.sumOf { it.haarAmount },
        salamiIn = inList.sumOf { it.salamiAmount },
        salamiOut = outList.sumOf { it.salamiAmount },
        neondraIn = inList.sumOf { it.neondraAmount },
        neondraOut = outList.sumOf { it.neondraAmount },
        homeGiftInCount = inList.count { it.homeItems.isNotBlank() },
        homeGiftOutCount = outList.count { it.homeItems.isNotBlank() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamiliesScreen(
    state: UiState<LedgerDashboardData>,
    onSaveFamily: (FamilyProfile) -> Unit,
    onDeleteFamily: (String) -> Unit,
    onNewActivityForFamily: (FamilyProfile) -> Unit,
    onQuickNeondraForFamily: (FamilyProfile) -> Unit = {},
    onQuickNeondraForEvent: (eventName: String, eventDateMillis: Long, eventType: String?) -> Unit = { _, _, _ -> },
    onNewActivityForEvent: (eventName: String, eventDateMillis: Long, eventType: String?) -> Unit = { _, _, _ -> },
    onQuickNeondraClick: () -> Unit = {},
    onAddClick: () -> Unit = {},
    onEditActivityClick: (ActivityRecord) -> Unit = {},
    dateRangeFilter: DateRangeFilter = DateRangeFilter(),
    onDateRangeChange: (startMillis: Long?, endMillis: Long?, presetLabel: String?) -> Unit = { _, _, _ -> },
    onClearDateRange: () -> Unit = {},
    onRenameEventGroup: (activityIds: List<String>, eventIds: List<String>, newTitle: String) -> Unit = { _, _, _ -> },
    onDeleteEventGroup: (activityIds: List<String>, eventIds: List<String>) -> Unit = { _, _ -> },
    selectedSingleFamilyId: String? = null,
    singleFamilyComparisonState: UiState<SingleFamilyInOutComparison>? = null,
    onSelectSingleFamily: (String) -> Unit = {},
    onActivityClick: (ActivityRecord) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var selectedTab by rememberSaveable { mutableStateOf(FamiliesTab.FAMILIES) }
    var search by rememberSaveable { mutableStateOf("") }
    var compareFamilyQuery by rememberSaveable { mutableStateOf("") }
    var sortOrder by rememberSaveable { mutableStateOf(FamiliesSortOrder.FN) }
    var showDateFilterMenu by remember { mutableStateOf(false) }
    var showCustomDatePicker by remember { mutableStateOf(false) }
    var showAnalyticsSheet by remember { mutableStateOf(false) }
    var editingFamily by remember { mutableStateOf<FamilyProfile?>(null) }
    var showFamilyDialog by remember { mutableStateOf(false) }
    var deletingFamily by remember { mutableStateOf<FamilyProfile?>(null) }
    var inspectingFamily by remember { mutableStateOf<FamilyProfile?>(null) }
    var inspectingEventGroup by remember { mutableStateOf<EventDirectoryGroup?>(null) }
    var editingEventGroup by remember { mutableStateOf<EventDirectoryGroup?>(null) }
    var deletingEventGroup by remember { mutableStateOf<EventDirectoryGroup?>(null) }

    BackHandler(enabled = selectedTab != FamiliesTab.FAMILIES && inspectingEventGroup == null && inspectingFamily == null) {
        selectedTab = FamiliesTab.FAMILIES
    }

    val data = (state as? UiState.Success)?.data
    val families = data?.families ?: emptyList()
    val activities = data?.activities ?: emptyList()
    val events = data?.events ?: emptyList()
    val catalog = data?.catalog ?: DropdownCatalog()

    val ledgerSortOrder = when (sortOrder) {
        FamiliesSortOrder.FN -> LedgerSortOrder.FN
        FamiliesSortOrder.NAME -> LedgerSortOrder.NAME_AZ
        FamiliesSortOrder.EVENT -> LedgerSortOrder.EVENT_NAME
    }

    val dateFilteredActivities = remember(activities, dateRangeFilter) {
        if (!dateRangeFilter.isActive) activities
        else filterLedgerActivities(
            activities = activities,
            searchQuery = "",
            selectedFilter = LedgerFilter.ALL,
            selectedAddress = null,
            dateRangeFilter = dateRangeFilter
        )
    }

    val filteredEntries = remember(activities, search, dateRangeFilter, ledgerSortOrder) {
        filterLedgerActivities(
            activities = activities,
            searchQuery = search,
            selectedFilter = LedgerFilter.ALL,
            selectedAddress = null,
            dateRangeFilter = dateRangeFilter,
            sortOrder = ledgerSortOrder
        )
    }

    val activitiesByFamilyDocId = remember(families, dateFilteredActivities) {
        families.associate { fam ->
            fam.id to dateFilteredActivities.filter { act ->
                FamilyIdentityMatcher.activityBelongsToFamily(act, fam)
            }
        }
    }

    val eventGroups = remember(dateFilteredActivities, events, dateRangeFilter) {
        val visibleEvents = if (!dateRangeFilter.isActive) events else {
            val rangeStart = dateRangeFilter.startDateMillis?.let(::localDayStartMillis)
            val rangeEnd = (dateRangeFilter.endDateMillis ?: dateRangeFilter.startDateMillis)?.let(::localDayEndMillis)
            events.filter { evt ->
                (rangeStart == null || evt.eventDateMillis >= rangeStart) &&
                    (rangeEnd == null || evt.eventDateMillis <= rangeEnd)
            }
        }
        buildEventDirectoryGroups(activities = dateFilteredActivities, events = visibleEvents)
    }

    val filteredFamilies = remember(families, activitiesByFamilyDocId, search, sortOrder, dateRangeFilter) {
        val q = search.trim()
        val matched = families.filter { fam ->
            val famActs = activitiesByFamilyDocId[fam.id].orEmpty()
            val matchesDate = !dateRangeFilter.isActive || famActs.isNotEmpty()
            val matchesSearch = q.isEmpty() ||
                fam.name.contains(q, ignoreCase = true) ||
                fam.familyId.contains(q, ignoreCase = true) ||
                fam.fatherName.contains(q, ignoreCase = true) ||
                fam.address.contains(q, ignoreCase = true)
            matchesDate && matchesSearch
        }
        sortFamiliesDirectory(
            families = matched,
            activitiesByFamilyDocId = activitiesByFamilyDocId,
            sortOrder = sortOrder
        )
    }

    val filteredEventGroups = remember(eventGroups, search, sortOrder) {
        val q = search.trim()
        val matched = if (q.isEmpty()) eventGroups
        else eventGroups.filter { grp ->
            grp.title.contains(q, ignoreCase = true) ||
                formatDisplayDate(grp.dayStartMillis).contains(q, ignoreCase = true) ||
                grp.eventTypes.any { it.contains(q, ignoreCase = true) } ||
                grp.entries.any { act ->
                    act.name.contains(q, ignoreCase = true) ||
                        act.familyId.contains(q, ignoreCase = true)
                }
        }
        sortEventDirectoryGroups(
            groups = matched,
            sortOrder = sortOrder
        )
    }

    if (showAnalyticsSheet && data != null) {
        AnalyticsBottomSheet(
            activities = data.activities,
            familiesCount = data.families.size,
            catalog = data.catalog,
            onExportPdfReport = {
                PdfReportGenerator.shareLedgerReportPdf(
                    context = context,
                    title = "Family Events Report",
                    entries = data.activities,
                    familiesCount = data.families.size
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

    if (showFamilyDialog) {
        FamilyEditorDialog(
            initial = editingFamily,
            suggestedFn = data?.catalog?.nextSuggestedFamilyId ?: "1",
            onDismiss = { showFamilyDialog = false },
            onConfirm = { profile ->
                showFamilyDialog = false
                onSaveFamily(profile)
            }
        )
    }

    deletingFamily?.let { famToDelete ->
        val linkedCount = activities.count { FamilyIdentityMatcher.activityBelongsToFamily(it, famToDelete) }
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
                    },
                    modifier = Modifier.testTag("confirm_delete_family_button")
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
        val famActs = activities
            .filter { FamilyIdentityMatcher.activityBelongsToFamily(it, fam) }
            .sortedByDescending { it.eventDateMillis }
        FamilyEntriesBottomSheet(
            family = fam,
            entries = famActs,
            catalog = catalog,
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

    editingEventGroup?.let { grp ->
        EventGroupEditorDialog(
            initialTitle = grp.title,
            onDismiss = { editingEventGroup = null },
            onConfirm = { newTitle ->
                editingEventGroup = null
                onRenameEventGroup(
                    grp.entries.map { it.id },
                    grp.matchingEventIds,
                    newTitle
                )
            }
        )
    }

    deletingEventGroup?.let { grp ->
        AlertDialog(
            onDismissRequest = { deletingEventGroup = null },
            title = { Text(lang.pick("Delete Event?", "ایونٹ حذف کریں؟", "इवेंट हटाएँ?")) },
            text = {
                Text(
                    buildString {
                        append(
                            lang.pick(
                                "Are you sure you want to delete \"${grp.title}\" (${formatDisplayDate(grp.dayStartMillis)})?",
                                "کیا آپ واقعی \"${grp.title}\" (${formatDisplayDate(grp.dayStartMillis)}) کو حذف کرنا چاہتے ہیں؟",
                                "क्या आप वाकई \"${grp.title}\" (${formatDisplayDate(grp.dayStartMillis)}) को हटाना चाहते हैं?"
                            )
                        )
                        if (grp.entries.isNotEmpty()) {
                            append(
                                lang.pick(
                                    "\n\nThis will also delete ${grp.entries.size} ledger ${if (grp.entries.size == 1) "entry" else "entries"} in this event.",
                                    "\n\nاس سے اس تقریب کی ${grp.entries.size} اینٹریاں بھی حذف ہو جائیں گی۔",
                                    "\n\nइससे इस इवेंट की ${grp.entries.size} एंट्रियाँ भी हट जाएँगी।"
                                )
                            )
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingEventGroup = null
                        onDeleteEventGroup(
                            grp.entries.map { it.id },
                            grp.matchingEventIds
                        )
                    },
                    modifier = Modifier.testTag("confirm_delete_event_button")
                ) {
                    Text(strings.deleteLabel, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingEventGroup = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }

    inspectingEventGroup?.let { evtGroup ->
        EventEntriesBottomSheet(
            group = evtGroup,
            catalog = catalog,
            onDismiss = { inspectingEventGroup = null },
            onQuickNeondra = {
                inspectingEventGroup = null
                onQuickNeondraForEvent(
                    evtGroup.title,
                    evtGroup.dayStartMillis,
                    evtGroup.eventTypes.firstOrNull()
                )
            },
            onNewEntry = {
                inspectingEventGroup = null
                onNewActivityForEvent(
                    evtGroup.title,
                    evtGroup.dayStartMillis,
                    evtGroup.eventTypes.firstOrNull()
                )
            },
            onEntryClick = { record ->
                inspectingEventGroup = null
                onActivityClick(record)
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            when (selectedTab) {
                FamiliesTab.FAMILIES -> {
                    FloatingActionButton(
                        onClick = {
                            editingFamily = null
                            showFamilyDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_family_fab")
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = lang.pick("Add New Family", "نئی فیملی شامل کریں", "नया परिवार जोड़ें")
                        )
                    }
                }
                FamiliesTab.EVENTS, FamiliesTab.ALL_ENTRIES -> {
                    FloatingActionButton(
                        onClick = onAddClick,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_activity_fab")
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = strings.newEntryLabel
                        )
                    }
                }
                FamiliesTab.COMPARE -> Unit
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
                    val hasAnyActiveFilterOrSort = search.isNotBlank() ||
                        dateRangeFilter.isActive ||
                        sortOrder != FamiliesSortOrder.FN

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
                            HeroLedgerSummaryCard(summary = state.data.summary)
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
                                    Text(
                                        text = strings.fullEntry,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        item(key = "families_section_tabs") {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.42f else 0.55f)
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    val tabItems = listOf(
                                        Triple(FamiliesTab.FAMILIES, Icons.Rounded.Groups, strings.viewModeFamilies to "${filteredFamilies.size}"),
                                        Triple(FamiliesTab.EVENTS, Icons.Rounded.EventNote, strings.viewModeEvents to "${filteredEventGroups.size}"),
                                        Triple(FamiliesTab.ALL_ENTRIES, Icons.AutoMirrored.Rounded.EventNote, strings.entriesLabel to "${filteredEntries.size}"),
                                        Triple(FamiliesTab.COMPARE, Icons.AutoMirrored.Rounded.CompareArrows, lang.pick("Compare", "موازنہ", "तुलना") to "${strings.inShortLabel}/${strings.outShortLabel}")
                                    )
                                    tabItems.forEach { (tab, icon, labels) ->
                                        val isTabSelected = selectedTab == tab
                                        val (titleText, countText) = labels
                                        val tag = when (tab) {
                                            FamiliesTab.FAMILIES -> "families_tab_button"
                                            FamiliesTab.EVENTS -> "event_list_tab_button"
                                            FamiliesTab.ALL_ENTRIES -> "entries_tab_button"
                                            FamiliesTab.COMPARE -> "families_compare_tab_button"
                                        }
                                        Surface(
                                            onClick = { selectedTab = tab },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isTabSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                            },
                                            border = if (isTabSelected) null else BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 54.dp)
                                                .testTag(tag)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (isTabSelected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    },
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Text(
                                                    text = titleText,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isTabSelected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = countText,
                                                    fontSize = 10.sp,
                                                    fontFamily = JakartaSansFamily,
                                                    color = if (isTabSelected) {
                                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedTab != FamiliesTab.COMPARE) {
                            item(key = "families_search_bar") {
                                val launchVoiceSearch = rememberVoiceInputLauncher(
                                    prompt = strings.voiceInputHint,
                                    onResult = { spoken -> search = spoken }
                                )
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    placeholder = {
                                        Text(
                                            when (selectedTab) {
                                                FamiliesTab.FAMILIES -> lang.pick("Search families...", "فیملی تلاش کریں...", "परिवार खोजें...")
                                                FamiliesTab.EVENTS -> lang.pick("Search events...", "ایونٹ تلاش کریں...", "इवेंट खोजें...")
                                                else -> strings.searchPlaceholder
                                            }
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (search.isNotEmpty()) {
                                                IconButton(onClick = { search = "" }) {
                                                    Icon(Icons.Rounded.Clear, contentDescription = strings.clearFilter)
                                                }
                                            }
                                            IconButton(
                                                onClick = launchVoiceSearch,
                                                modifier = Modifier.testTag("families_voice_search_button")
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
                                        .testTag("families_search_input")
                                )
                            }

                            item(key = "families_tools_and_sort_row") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            label = { Text(strings.analyticsCharts, fontWeight = FontWeight.SemiBold) },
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
                                                        onDateRangeChange(cal.timeInMillis, System.currentTimeMillis(), lang.pick("This Month", "اس ماہ", "इस महीने"))
                                                        showDateFilterMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(lang.pick("This Year", "اس سال", "इस साल")) },
                                                    onClick = {
                                                        val cal = Calendar.getInstance()
                                                        cal.set(Calendar.MONTH, Calendar.JANUARY)
                                                        cal.set(Calendar.DAY_OF_MONTH, 1)
                                                        onDateRangeChange(cal.timeInMillis, System.currentTimeMillis(), lang.pick("This Year", "اس سال", "इस साल"))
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
                                                onClick = {
                                                    search = ""
                                                    onClearDateRange()
                                                    sortOrder = FamiliesSortOrder.FN
                                                },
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
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "${strings.sortPrefix}:",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FamiliesSortOrder.entries.forEach { option ->
                                            val isSelected = sortOrder == option
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { sortOrder = option },
                                                label = {
                                                    Text(
                                                        text = option.localizedLabel(lang),
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                },
                                                leadingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("families_sort_${option.name.lowercase(Locale.ENGLISH)}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        when (selectedTab) {
                            FamiliesTab.FAMILIES -> {
                                if (filteredFamilies.isEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(32.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Groups,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Text(
                                                text = lang.pick("No families saved yet", "ابھی کوئی فیملی محفوظ نہیں ہے", "अभी कोई परिवार सेव नहीं है"),
                                                style = MaterialTheme.typography.titleMedium,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    items(filteredFamilies, key = { it.id }) { family ->
                                        val famActs = activitiesByFamilyDocId[family.id].orEmpty()
                                        val summary = computeFamilyFinancialSummary(famActs)

                                        FamilyDirectoryCard(
                                            family = family,
                                            entriesCount = famActs.size,
                                            summary = summary,
                                            isDark = isDark,
                                            onCardClick = { inspectingFamily = family },
                                            onEditClick = {
                                                editingFamily = family
                                                showFamilyDialog = true
                                            },
                                            onDeleteClick = { deletingFamily = family },
                                            onQuickNeondraClick = { onQuickNeondraForFamily(family) },
                                            onNewEntryClick = { onNewActivityForFamily(family) }
                                        )
                                    }
                                }
                            }

                            FamiliesTab.EVENTS -> {
                                if (filteredEventGroups.isEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(32.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EventNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Text(
                                                text = lang.pick("No events found yet", "ابھی کوئی ایونٹ موجود نہیں ہے", "अभी कोई इवेंट नहीं मिला"),
                                                style = MaterialTheme.typography.titleMedium,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    items(filteredEventGroups, key = { it.key }) { eventGroup ->
                                        EventDirectoryCard(
                                            group = eventGroup,
                                            catalog = catalog,
                                            isDark = isDark,
                                            onCardClick = { inspectingEventGroup = eventGroup },
                                            onEditClick = { editingEventGroup = eventGroup },
                                            onDeleteClick = { deletingEventGroup = eventGroup },
                                            onQuickNeondraClick = {
                                                onQuickNeondraForEvent(
                                                    eventGroup.title,
                                                    eventGroup.dayStartMillis,
                                                    eventGroup.eventTypes.firstOrNull()
                                                )
                                            },
                                            onNewEntryClick = {
                                                onNewActivityForEvent(
                                                    eventGroup.title,
                                                    eventGroup.dayStartMillis,
                                                    eventGroup.eventTypes.firstOrNull()
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            FamiliesTab.ALL_ENTRIES -> {
                                if (filteredEntries.isEmpty()) {
                                    item(key = "entries_empty") {
                                        EmptyLedgerState(
                                            hasAnyData = activities.isNotEmpty(),
                                            onAddClick = onAddClick
                                        )
                                    }
                                } else {
                                    items(filteredEntries, key = { "entry_${it.id}" }) { activity ->
                                        val (catColor, catIcon) = catalog.resolveCategoryVisual(activity.eventType)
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

                            FamiliesTab.COMPARE -> {
                                familiesCompareContent(
                                    families = families,
                                    catalog = catalog,
                                    isDark = isDark,
                                    lang = lang,
                                    strings = strings,
                                    compareFamilyQuery = compareFamilyQuery,
                                    onCompareFamilyQueryChange = { compareFamilyQuery = it },
                                    selectedSingleFamilyId = selectedSingleFamilyId,
                                    singleFamilyComparisonState = singleFamilyComparisonState,
                                    onSelectSingleFamily = onSelectSingleFamily,
                                    onActivityClick = onActivityClick
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FamilyDirectoryCard(
    family: FamilyProfile,
    entriesCount: Int,
    summary: FamilyFinancialSummary,
    isDark: Boolean,
    onCardClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onQuickNeondraClick: () -> Unit,
    onNewEntryClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val inColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val outColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight
    val cashAccent = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    val haarAccent = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val salamiAccent = if (isDark) Color(0xFFC084FC) else Color(0xFF7E22CE)
    val neondraAccent = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
    val homeGiftAccent = if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("family_card_${family.id}")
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "FN ${family.familyId}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontFamily = JakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Column {
                        Text(
                            text = family.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (family.fatherName.isNotBlank()) {
                            Text(
                                text = "${strings.fatherPrefix} ${family.fatherName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = lang.pick("Edit Family", "فیملی ترمیم کریں", "परिवार संपादित करें")
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_family_${family.id}")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = lang.pick("Delete Family", "فیملی حذف کریں", "परिवार हटाएँ"),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (family.address.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = family.address,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            FamilyFinancialSummarySection(
                summary = summary,
                isDark = isDark
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.55f else 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clickable(onClick = onCardClick)
                        .testTag("family_entries_pill_${family.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "$entriesCount ${if (entriesCount == 1) lang.pick("entry", "اینٹری", "एंट्री") else lang.pick("entries", "اینٹریاں", "एंट्रियाँ")}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = lang.pick("View Entries", "اینٹریاں دیکھیں", "एंट्रियाँ देखें"),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onQuickNeondraClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("family_neondra_button_${family.id}")
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = strings.neondraLabel,
                            fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    OutlinedButton(
                        onClick = onNewEntryClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("family_new_entry_button_${family.id}")
                    ) {
                        Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = strings.newEntryLabel,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FamilyTotalInOutRow(
    summary: FamilyFinancialSummary,
    isDark: Boolean
) {
    if (summary.totalIn <= 0L && summary.totalOut <= 0L) return
    val strings = LocalAppStrings.current
    val inColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val outColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (summary.totalIn > 0L) {
            Surface(
                color = inColor.copy(alpha = if (isDark) 0.16f else 0.11f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(strings.totalInLabel, style = MaterialTheme.typography.labelSmall, color = inColor)
                    Text(
                        text = formatNeondraAmount(summary.totalIn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JakartaSansFamily,
                        color = inColor
                    )
                }
            }
        }
        if (summary.totalOut > 0L) {
            Surface(
                color = outColor.copy(alpha = if (isDark) 0.16f else 0.11f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(strings.totalOutLabel, style = MaterialTheme.typography.labelSmall, color = outColor)
                    Text(
                        text = formatNeondraAmount(summary.totalOut),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JakartaSansFamily,
                        color = outColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FamilyFinancialSummarySection(
    summary: FamilyFinancialSummary,
    isDark: Boolean
) {
    val strings = LocalAppStrings.current
    val cashAccent = if (isDark) Color(0xFF34D399) else Color(0xFF047857)
    val haarAccent = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val salamiAccent = if (isDark) Color(0xFFC084FC) else Color(0xFF7E22CE)
    val neondraAccent = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
    val homeGiftAccent = if (isDark) Color(0xFFFB7185) else Color(0xFFBE123C)

    FamilyTotalInOutRow(summary = summary, isDark = isDark)

    val hasAnyCategory = summary.cashIn > 0L || summary.cashOut > 0L ||
        summary.haarIn > 0L || summary.haarOut > 0L ||
        summary.salamiIn > 0L || summary.salamiOut > 0L ||
        summary.neondraIn > 0L || summary.neondraOut > 0L ||
        summary.homeGiftInCount > 0 || summary.homeGiftOutCount > 0

    if (hasAnyCategory) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (summary.cashIn > 0L || summary.cashOut > 0L) {
                FamilyCategoryInOutChip(
                    label = strings.cashLabel,
                    inText = if (summary.cashIn > 0L) formatNeondraAmount(summary.cashIn) else null,
                    outText = if (summary.cashOut > 0L) formatNeondraAmount(summary.cashOut) else null,
                    accent = cashAccent,
                    isDark = isDark
                )
            }
            if (summary.haarIn > 0L || summary.haarOut > 0L) {
                FamilyCategoryInOutChip(
                    label = strings.haarLabel,
                    inText = if (summary.haarIn > 0L) formatNeondraAmount(summary.haarIn) else null,
                    outText = if (summary.haarOut > 0L) formatNeondraAmount(summary.haarOut) else null,
                    accent = haarAccent,
                    isDark = isDark
                )
            }
            if (summary.salamiIn > 0L || summary.salamiOut > 0L) {
                FamilyCategoryInOutChip(
                    label = strings.salamiLabel,
                    inText = if (summary.salamiIn > 0L) formatNeondraAmount(summary.salamiIn) else null,
                    outText = if (summary.salamiOut > 0L) formatNeondraAmount(summary.salamiOut) else null,
                    accent = salamiAccent,
                    isDark = isDark
                )
            }
            if (summary.neondraIn > 0L || summary.neondraOut > 0L) {
                FamilyCategoryInOutChip(
                    label = strings.neondraLabel,
                    inText = if (summary.neondraIn > 0L) formatNeondraAmount(summary.neondraIn) else null,
                    outText = if (summary.neondraOut > 0L) formatNeondraAmount(summary.neondraOut) else null,
                    accent = neondraAccent,
                    isDark = isDark
                )
            }
            if (summary.homeGiftInCount > 0 || summary.homeGiftOutCount > 0) {
                FamilyCategoryInOutChip(
                    label = strings.homeGiftLabel,
                    inText = if (summary.homeGiftInCount > 0) "${summary.homeGiftInCount}" else null,
                    outText = if (summary.homeGiftOutCount > 0) "${summary.homeGiftOutCount}" else null,
                    accent = homeGiftAccent,
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
internal fun FamilyCategoryInOutChip(
    label: String,
    inText: String?,
    outText: String?,
    accent: Color,
    isDark: Boolean
) {
    if (inText == null && outText == null) return
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val inColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val outColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight

    Surface(
        color = accent.copy(alpha = if (isDark) 0.14f else 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.42f else 0.25f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (inText != null) {
                    Text(
                        text = "${strings.inShortLabel}: $inText",
                        style = MaterialTheme.typography.labelSmall,
                        color = inColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (outText != null) {
                    Text(
                        text = "${strings.outShortLabel}: $outText",
                        style = MaterialTheme.typography.labelSmall,
                        color = outColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun FamilyEntriesBottomSheet(
    family: FamilyProfile,
    entries: List<ActivityRecord>,
    catalog: DropdownCatalog,
    onDismiss: () -> Unit,
    onQuickNeondra: () -> Unit,
    onNewEntry: () -> Unit,
    onEntryClick: (ActivityRecord) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val isDark = LocalAppDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val inColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val outColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight
    val summary = remember(entries) { computeFamilyFinancialSummary(entries) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "FN ${family.familyId}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontFamily = JakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Column {
                        Text(
                            text = family.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val meta = buildList {
                            if (family.fatherName.isNotBlank()) add("${strings.fatherPrefix} ${family.fatherName}")
                            if (family.address.isNotBlank()) add(family.address)
                        }.joinToString(" • ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { PdfReportGenerator.shareFamilyTextSummary(context, family, entries) },
                        modifier = Modifier.testTag("family_sheet_share_text")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.shareText,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { PdfReportGenerator.shareFamilyPdf(context, family, entries) },
                        modifier = Modifier.testTag("family_sheet_share_pdf")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = strings.sharePdf,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
                    }
                }
            }

            FamilyTotalInOutRow(summary = summary, isDark = isDark)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.entriesLabel} (${entries.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onQuickNeondra,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = strings.neondraLabel,
                            fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onNewEntry,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(strings.newEntryLabel, fontSize = 12.sp)
                    }
                }
            }

            if (entries.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lang.pick(
                            "No entries recorded for this family yet.",
                            "اس فیملی کے لیے ابھی کوئی اینٹری درج نہیں ہے۔",
                            "इस परिवार के लिए अभी कोई एंट्री दर्ज नहीं है।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(entries, key = { it.id }) { record ->
                        val (catColor, catIcon) = catalog.resolveCategoryVisual(record.eventType)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.45f)
                            ),
                            border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEntryClick(record) }
                                .testTag("family_sheet_entry_${record.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        DirectionPill(direction = record.parsedDirection)
                                        CategoryBadge(label = record.eventType, color = catColor, icon = catIcon)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatDisplayDate(record.eventDateMillis),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (record.createdAtMillis > 0L) {
                                            Text(
                                                text = formatDisplayDateTime(record.createdAtMillis),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }

                                if (record.eventDetail.isNotBlank()) {
                                    Text(
                                        text = "${lang.pick("Event", "تقریب", "इवेंट")}: ${record.eventDetail}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (record.homeItems.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CardGiftcard,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${strings.giftsLabel}: ${record.homeItems}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val moneyParts = buildList {
                                    if (record.cashAmount > 0L) add("${strings.cashLabel}: ${formatNeondraAmount(record.cashAmount)}")
                                    if (record.haarAmount > 0L) add("${strings.haarLabel}: ${formatNeondraAmount(record.haarAmount)}")
                                    if (record.salamiAmount > 0L) add("${strings.salamiLabel}: ${formatNeondraAmount(record.salamiAmount)}")
                                    if (record.neondraAmount > 0L) add("${strings.neondraLabel}: ${formatNeondraAmount(record.neondraAmount)}")
                                }
                                if (moneyParts.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        moneyParts.forEach { part ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = part,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (record.reminderEnabled) {
                                        ReminderStatusBadge()
                                    } else {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }
                                    Text(
                                        text = "${lang.pick("Total", "کل", "कुल")}: ${formatNeondraAmount(record.totalAmount)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JakartaSansFamily,
                                        color = if (record.parsedDirection == ActivityDirection.IN) inColor else outColor
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
internal fun FamilyEditorDialog(
    initial: FamilyProfile?,
    suggestedFn: String,
    onDismiss: () -> Unit,
    onConfirm: (FamilyProfile) -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var fn by remember { mutableStateOf(initial?.familyId ?: suggestedFn) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var father by remember { mutableStateOf(initial?.fatherName ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) {
                    lang.pick("Add New Family", "نئی فیملی شامل کریں", "नया परिवार जोड़ें")
                } else {
                    lang.pick("Edit Family", "فیملی ترمیم کریں", "परिवार संपादित करें")
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fn,
                    onValueChange = { fn = it },
                    label = { Text("FN *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(lang.pick("Name *", "نام *", "नाम *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = father,
                    onValueChange = { father = it },
                    label = { Text(lang.pick("Father's Name *", "والد کا نام *", "पिता का नाम *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(lang.pick("Address *", "پتہ *", "पता *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (fn.trim().isEmpty() || name.trim().isEmpty()) {
                        error = lang.pick(
                            "FN and Name are required.",
                            "FN اور نام درج کرنا ضروری ہے۔",
                            "FN और नाम दर्ज करना आवश्यक है।"
                        )
                        return@TextButton
                    }
                    onConfirm(
                        FamilyProfile(
                            id = initial?.id ?: "",
                            userId = initial?.userId ?: "",
                            familyId = fn.trim(),
                            name = name.trim(),
                            fatherName = father.trim(),
                            address = address.trim()
                        )
                    )
                }
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}
