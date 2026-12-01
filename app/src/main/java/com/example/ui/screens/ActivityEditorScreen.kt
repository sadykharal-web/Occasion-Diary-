package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import com.example.ui.icons.rounded.Badge
import com.example.ui.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import com.example.ui.icons.rounded.Mic
import com.example.ui.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import com.example.ui.icons.rounded.PersonAdd
import com.example.ui.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.ActivityCategory
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.DropdownCatalog
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.reminders.CalendarIntentHelper
import com.example.ui.components.AutoCompleteDropdownField
import com.example.ui.components.DropdownOptionItem
import com.example.ui.components.adaptiveCategoryColor
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.formatDisplayDateTime
import com.example.ui.components.formatDisplayDateTimeShort
import com.example.ui.components.formatNeondraAmount
import com.example.ui.components.formatReminderOffsetLabel
import com.example.ui.components.parseVoiceQuickEntry
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NotoArabicFamily
import com.example.ui.theme.localizedDirectionLabel
import com.example.ui.theme.localizedEventTypeLabel
import java.util.Calendar

private val SUIT_COUNT_OPTIONS = (1..20).toList()
private val KG_COUNT_OPTIONS = (1..25).toList()

val SUIT_TYPE_OPTIONS = listOf(
    "زنانہ سوٹ",
    "مردانہ سوٹ",
    "بچگانہ سوٹ"
)

val FRUIT_GIFT_OPTIONS = listOf(
    "آم",
    "سیب",
    "کیلا",
    "مالٹا",
    "کینو",
    "موسمی",
    "انگور",
    "انار",
    "امرود",
    "آڑو",
    "خوبانی",
    "آلو بخارا",
    "تربوز",
    "خربوزہ",
    "سردا",
    "گرما",
    "پپیتا",
    "انناس",
    "کھجور",
    "چیکو",
    "لیچی",
    "اسٹرابیری",
    "ناشپاتی",
    "فالسہ",
    "جامن",
    "لوکاٹ",
    "انجیر",
    "ناریل",
    "چکوترہ",
    "شریفہ",
    "چیری",
    "پھل (مکس)"
)

private val URDU_NUMBER_WORDS = mapOf(
    1 to "ایک",
    2 to "دو",
    3 to "تین",
    4 to "چار",
    5 to "پانچ",
    6 to "چھ",
    7 to "سات",
    8 to "آٹھ",
    9 to "نو",
    10 to "دس",
    11 to "گیارہ",
    12 to "بارہ",
    13 to "تیرہ",
    14 to "چودہ",
    15 to "پندرہ",
    16 to "سولہ",
    17 to "سترہ",
    18 to "اٹھارہ",
    19 to "انیس",
    20 to "بیس",
    21 to "اکیس",
    22 to "بائیس",
    23 to "تیئیس",
    24 to "چوبیس",
    25 to "پچیس"
)

fun toUrduNumberWord(value: Int): String = URDU_NUMBER_WORDS[value] ?: value.toString()

fun toLocalizedNumberWord(value: Int, language: AppLanguage): String = when (language) {
    AppLanguage.ENGLISH -> value.toString()
    AppLanguage.URDU -> toUrduNumberWord(value)
    AppLanguage.HINDI -> value.toString()
}

fun localizedSuitType(raw: String, language: AppLanguage): String = when (raw) {
    "زنانہ سوٹ" -> language.pick("Ladies Suit", "زنانہ سوٹ", "महिला सूट")
    "مردانہ سوٹ" -> language.pick("Gents Suit", "مردانہ سوٹ", "पुरुष सूट")
    "بچگانہ سوٹ" -> language.pick("Kids Suit", "بچگانہ سوٹ", "बच्चों का सूट")
    else -> raw
}

fun localizedFruitName(raw: String, language: AppLanguage): String = when (raw) {
    "آم" -> language.pick("Mango", "آم", "आम")
    "سیب" -> language.pick("Apple", "سیب", "सेब")
    "کیلا" -> language.pick("Banana", "کیلا", "केला")
    "مالٹا" -> language.pick("Orange", "مالٹا", "माल्टा")
    "کینو" -> language.pick("Kinnow", "کینو", "कीनो")
    "موسمی" -> language.pick("Sweet Lime", "موسمی", "मौसमी")
    "انگور" -> language.pick("Grapes", "انگور", "अंगूर")
    "انار" -> language.pick("Pomegranate", "انار", "अनार")
    "امرود" -> language.pick("Guava", "امرود", "अमरूद")
    "آڑو" -> language.pick("Peach", "آڑو", "आड़ू")
    "خوبانی" -> language.pick("Apricot", "خوبانی", "खुबानी")
    "آلو بخارا" -> language.pick("Plum", "آلو بخارا", "आलूबुखारा")
    "تربوز" -> language.pick("Watermelon", "تربوز", "तरबूज")
    "خربوزہ" -> language.pick("Melon", "خربوزہ", "खरबूजा")
    "سردا" -> language.pick("Sarda Melon", "سردا", "सरदा")
    "گرما" -> language.pick("Garma Melon", "گرما", "गरमा")
    "پپیتا" -> language.pick("Papaya", "پپیتا", "पपीता")
    "انناس" -> language.pick("Pineapple", "انناس", "अनानास")
    "کھجور" -> language.pick("Dates", "کھجور", "खजूर")
    "چیکو" -> language.pick("Chikoo", "چیکو", "चीकू")
    "لیچی" -> language.pick("Lychee", "لیچی", "लीची")
    "اسٹرابیری" -> language.pick("Strawberry", "اسٹرابیری", "स्ट्रॉबेरी")
    "ناشپاتی" -> language.pick("Pear", "ناشپاتی", "नाशपाती")
    "فالسہ" -> language.pick("Falsa", "فالسہ", "फालसा")
    "جامن" -> language.pick("Jamun", "جامن", "जामुन")
    "لوکاٹ" -> language.pick("Loquat", "لوکاٹ", "लोकाट")
    "انجیر" -> language.pick("Fig", "انجیر", "अंजीर")
    "ناریل" -> language.pick("Coconut", "ناریل", "नारियल")
    "چکوترہ" -> language.pick("Grapefruit", "چکوترہ", "चकोतरा")
    "شریفہ" -> language.pick("Custard Apple", "شریفہ", "शरीफा")
    "چیری" -> language.pick("Cherry", "چیری", "चेरी")
    "پھل (مکس)" -> language.pick("Mixed Fruit", "پھل (مکس)", "मिक्स फल")
    "مٹھائی" -> language.pick("Sweets", "مٹھائی", "मिठाई")
    else -> raw
}

fun appendHomeGiftItem(existing: String, newItem: String): String {
    val cleanItem = newItem.trim()
    if (cleanItem.isEmpty()) return existing
    val cleanExisting = existing.trimEnd().trimEnd(',').trimEnd()
    return if (cleanExisting.isEmpty()) cleanItem else "$cleanExisting, $cleanItem"
}

fun formatSuitGiftItem(
    label: String,
    count: Int,
    language: AppLanguage = AppLanguage.URDU
): String {
    val safeCount = count.coerceAtLeast(1)
    val localizedLabel = localizedSuitType(label, language)
    return "${toLocalizedNumberWord(safeCount, language)} $localizedLabel"
}

fun formatKgGiftItem(
    label: String,
    kg: Int,
    language: AppLanguage = AppLanguage.URDU
): String {
    val safeKg = kg.coerceAtLeast(1)
    val unit = language.pick("kg", "کلوگرام", "किलो")
    val localizedLabel = localizedFruitName(label, language)
    return "${toLocalizedNumberWord(safeKg, language)} $unit $localizedLabel"
}

private val REMINDER_OFFSETS = listOf(0L, 60L, 180L, 1440L, 2880L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityEditorScreen(
    initialRecord: ActivityRecord?,
    prefilledFamily: FamilyProfile?,
    prefilledDateMillis: Long?,
    prefilledEventName: String? = null,
    prefilledEventType: String? = null,
    catalog: DropdownCatalog,
    isSaving: Boolean,
    onBack: () -> Unit,
    onQuickCreateCategory: (ActivityCategory) -> Unit,
    onSave: (ActivityRecord, openCalendarAfterSave: Boolean, keepOpenForNext: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val isDark = LocalAppDarkTheme.current
    val isEditing = initialRecord != null && initialRecord.id.isNotBlank()

    var selectedFamilyDocId by remember {
        mutableStateOf(initialRecord?.familyDocId ?: prefilledFamily?.id)
    }
    var name by remember {
        mutableStateOf(initialRecord?.name ?: prefilledFamily?.name ?: "")
    }
    var familyId by remember {
        mutableStateOf(initialRecord?.familyId ?: prefilledFamily?.familyId ?: "")
    }
    var fatherName by remember {
        mutableStateOf(initialRecord?.fatherName ?: prefilledFamily?.fatherName ?: "")
    }
    var address by remember {
        mutableStateOf(initialRecord?.address ?: prefilledFamily?.address ?: "")
    }
    var eventType by remember {
        mutableStateOf(
            initialRecord?.eventType
                ?: prefilledEventType?.takeIf { it.isNotBlank() }
                ?: catalog.eventTypes.firstOrNull()
                ?: "شادی"
        )
    }
    var eventDetail by remember {
        mutableStateOf(initialRecord?.eventDetail ?: prefilledEventName ?: "")
    }
    var eventDateMillis by remember {
        mutableLongStateOf(
            initialRecord?.eventDateMillis
                ?: prefilledDateMillis
                ?: System.currentTimeMillis()
        )
    }
    var direction by remember {
        mutableStateOf(initialRecord?.parsedDirection ?: ActivityDirection.OUT)
    }
    var homeItems by remember {
        mutableStateOf(initialRecord?.homeItems ?: "")
    }
    var selectedSuitType by remember { mutableStateOf(SUIT_TYPE_OPTIONS.first()) }
    var selectedSuitCount by remember { mutableIntStateOf(1) }
    var selectedFruitType by remember { mutableStateOf(FRUIT_GIFT_OPTIONS.first()) }
    var selectedFruitsKg by remember { mutableIntStateOf(1) }
    var selectedSweetsKg by remember { mutableIntStateOf(1) }
    var cashAmountText by remember {
        mutableStateOf(initialRecord?.cashAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var haarAmountText by remember {
        mutableStateOf(initialRecord?.haarAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var salamiAmountText by remember {
        mutableStateOf(initialRecord?.salamiAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    var neondraText by remember {
        mutableStateOf(
            initialRecord?.neondraAmount?.takeIf { it > 0L }?.toString() ?: ""
        )
    }
    var reminderEnabled by remember {
        mutableStateOf(initialRecord?.reminderEnabled ?: false)
    }
    var reminderMinutesBefore by remember {
        mutableLongStateOf(
            initialRecord?.reminderMinutesBefore?.takeIf { it > 0L } ?: 1440L
        )
    }
    var alsoOpenDeviceCalendar by remember {
        mutableStateOf(false)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showQuickCategoryDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }

    if (showQuickCategoryDialog) {
        CategoryEditorDialog(
            initial = null,
            onDismiss = { showQuickCategoryDialog = false },
            onConfirm = { newCat ->
                showQuickCategoryDialog = false
                eventType = newCat.name
                onQuickCreateCategory(newCat)
            }
        )
    }

    val liveMatchedFamily = remember(catalog.families, name, fatherName, address) {
        FamilyIdentityMatcher.findMatchingFamily(
            families = catalog.families,
            name = name,
            fatherName = fatherName,
            address = address
        )
    }

    val nameOptions = remember(catalog.families, catalog.names, strings.fatherPrefix) {
        val fromFamilies = catalog.families.map { fam ->
            DropdownOptionItem(
                primaryValue = fam.name,
                subtitle = buildList {
                    if (fam.familyId.isNotBlank()) add("FN: ${fam.familyId}")
                    if (fam.fatherName.isNotBlank()) add("${strings.fatherPrefix} ${fam.fatherName}")
                    if (fam.address.isNotBlank()) add(fam.address)
                }.joinToString(" • "),
                payloadTag = fam.id
            )
        }
        val extraNames = catalog.names
            .filter { n -> catalog.families.none { it.name.equals(n, ignoreCase = true) } }
            .map { DropdownOptionItem(primaryValue = it) }
        fromFamilies + extraNames
    }

    val fnOptions = remember(catalog.families, catalog.familyIds, strings.fatherPrefix) {
        val fromFamilies = catalog.families.map { fam ->
            DropdownOptionItem(
                primaryValue = fam.familyId,
                subtitle = buildList {
                    add(fam.name)
                    if (fam.fatherName.isNotBlank()) add("${strings.fatherPrefix} ${fam.fatherName}")
                    if (fam.address.isNotBlank()) add(fam.address)
                }.joinToString(" • "),
                payloadTag = fam.id
            )
        }
        val extraFns = catalog.familyIds
            .filter { fn -> catalog.families.none { it.familyId == fn } }
            .map { DropdownOptionItem(primaryValue = it) }
        fromFamilies + extraFns
    }

    val fatherOptions = remember(catalog.fatherNames) {
        catalog.fatherNames.map { DropdownOptionItem(primaryValue = it) }
    }

    val addressOptions = remember(catalog.addresses, catalog.families, strings.familiesLabel) {
        catalog.addresses.map { addr ->
            val count = catalog.families.count { it.address.equals(addr, ignoreCase = true) }
            DropdownOptionItem(
                primaryValue = addr,
                subtitle = if (count > 0) "$count ${strings.familiesLabel}" else null
            )
        }
    }

    val eventOptions = remember(catalog.eventTypes, lang) {
        catalog.eventTypes.map { rawType ->
            DropdownOptionItem(
                primaryValue = localizedEventTypeLabel(rawType, lang),
                payloadTag = rawType
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = eventDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            val oldCal = Calendar.getInstance().apply { timeInMillis = eventDateMillis }
                            val newCal = Calendar.getInstance().apply {
                                timeInMillis = picked
                                set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                                set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                                set(Calendar.SECOND, 0)
                            }
                            eventDateMillis = newCal.timeInMillis
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(lang.pick("Select", "منتخب کریں", "चुनें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelLabel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) {
                            lang.pick("Edit Ledger Entry", "اینٹری میں ترمیم", "एंट्री संपादित करें")
                        } else {
                            lang.pick("New Ledger Entry", "نئی اینٹری", "नई एंट्री")
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lang.pick("Back", "واپس", "वापस")
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = lang.pick(
                                "Person & Family Details",
                                "فرد اور خاندان کی تفصیلات",
                                "व्यक्ति और परिवार का विवरण"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            AutoCompleteDropdownField(
                                value = familyId,
                                onValueChange = { familyId = it },
                                label = "FN",
                                placeholder = "${lang.pick("e.g.", "مثلاً", "जैसे")} ${catalog.nextSuggestedFamilyId}",
                                options = fnOptions,
                                onOptionSelected = { opt ->
                                    familyId = opt.primaryValue
                                    val matched = catalog.families.firstOrNull {
                                        it.id == opt.payloadTag || it.familyId == opt.primaryValue
                                    }
                                    if (matched != null) {
                                        selectedFamilyDocId = matched.id
                                        name = matched.name
                                        if (matched.fatherName.isNotBlank()) fatherName = matched.fatherName
                                        if (matched.address.isNotBlank()) address = matched.address
                                    }
                                },
                                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_fn_input")
                            )

                            AssistChip(
                                onClick = { familyId = catalog.nextSuggestedFamilyId },
                                label = {
                                    Text(
                                        "${lang.pick("Next FN", "اگلا FN", "अगला FN")}: ${catalog.nextSuggestedFamilyId}"
                                    )
                                },
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        AutoCompleteDropdownField(
                            value = name,
                            onValueChange = {
                                name = it
                                selectedFamilyDocId = null
                            },
                            label = lang.pick("Name *", "نام *", "नाम *"),
                            placeholder = lang.pick("e.g. Rajab Ali", "مثلاً رجب علی", "जैसे रजब अली"),
                            options = nameOptions,
                            onOptionSelected = { opt ->
                                name = opt.primaryValue
                                val matched = catalog.families.firstOrNull {
                                    it.id == opt.payloadTag || it.name.equals(opt.primaryValue, ignoreCase = true)
                                }
                                if (matched != null) {
                                    selectedFamilyDocId = matched.id
                                    if (matched.familyId.isNotBlank()) familyId = matched.familyId
                                    if (matched.fatherName.isNotBlank()) fatherName = matched.fatherName
                                    if (matched.address.isNotBlank()) address = matched.address
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            modifier = Modifier.testTag("editor_name_input")
                        )

                        AutoCompleteDropdownField(
                            value = fatherName,
                            onValueChange = {
                                fatherName = it
                                selectedFamilyDocId = null
                            },
                            label = lang.pick("Father's Name", "والد کا نام", "पिता का नाम"),
                            placeholder = lang.pick("e.g. Muhammad Ramzan", "مثلاً محمد رمضان", "जैसे मुहम्मद रमज़ान"),
                            options = fatherOptions,
                            onOptionSelected = { opt ->
                                fatherName = opt.primaryValue
                                selectedFamilyDocId = null
                            }
                        )

                        AutoCompleteDropdownField(
                            value = address,
                            onValueChange = {
                                address = it
                                selectedFamilyDocId = null
                            },
                            label = lang.pick("Address", "پتہ", "पता"),
                            placeholder = lang.pick("e.g. Kot Ramzan", "مثلاً کوٹ رمضان", "जैसे कोट रमज़ान"),
                            options = addressOptions,
                            onOptionSelected = { opt ->
                                address = opt.primaryValue
                                selectedFamilyDocId = null
                            },
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                            modifier = Modifier.testTag("editor_address_input")
                        )

                        if (name.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (liveMatchedFamily != null) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (liveMatchedFamily != null) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.PersonAdd
                                        },
                                        contentDescription = null,
                                        tint = if (liveMatchedFamily != null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (liveMatchedFamily != null) {
                                            lang.pick(
                                                "Matched existing family • FN ${liveMatchedFamily.familyId}",
                                                "موجودہ خاندان سے منسلک • FN ${liveMatchedFamily.familyId}",
                                                "मौजूदा परिवार से जुड़ा • FN ${liveMatchedFamily.familyId}"
                                            )
                                        } else {
                                            val suggested = familyId.trim().ifBlank { catalog.nextSuggestedFamilyId }
                                            lang.pick(
                                                "New family (Name + Father + Address) • Will use unique FN $suggested",
                                                "نیا خاندان (نام + ولدیت + پتہ) • منفرد FN $suggested ملے گا",
                                                "नया परिवार (नाम + पिता + पता) • यूनिक FN $suggested मिलेगा"
                                            )
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.pick("Event Type", "تقریب کی قسم", "इवेंट का प्रकार"),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { showQuickCategoryDialog = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(lang.pick("New Event Type", "نئی قسم", "नई श्रेणी"))
                            }
                        }

                        AutoCompleteDropdownField(
                            value = localizedEventTypeLabel(eventType, lang),
                            onValueChange = { eventType = it },
                            label = lang.pick("Event Type *", "تقریب کی قسم *", "इवेंट का प्रकार *"),
                            placeholder = lang.pick(
                                "e.g. Wedding, Nikah, Aqiqah, Birthday",
                                "مثلاً شادی، نکاح، عقیقہ، سالگرہ",
                                "जैसे शादी, निकाह, अक़ीक़ा, जन्मदिन"
                            ),
                            options = eventOptions,
                            onOptionSelected = { opt ->
                                eventType = opt.payloadTag ?: opt.primaryValue
                            },
                            leadingIcon = {
                                val (rawCatColor, catIcon) = catalog.resolveCategoryVisual(eventType)
                                Icon(catIcon, contentDescription = null, tint = adaptiveCategoryColor(rawCatColor, isDark))
                            },
                            modifier = Modifier.testTag("editor_event_type_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            catalog.eventTypes.take(12).forEach { ev ->
                                val (rawCatColor, catIcon) = catalog.resolveCategoryVisual(ev)
                                val catColor = adaptiveCategoryColor(rawCatColor, isDark)
                                FilterChip(
                                    selected = eventType == ev,
                                    onClick = { eventType = ev },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = catIcon,
                                            contentDescription = null,
                                            tint = catColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = localizedEventTypeLabel(ev, lang),
                                            fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = catColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                                        selectedLabelColor = catColor
                                    )
                                )
                            }
                        }

                        val launchVoiceEventName = rememberVoiceInputLauncher(
                            prompt = strings.voiceInputHint,
                            onResult = { spoken -> eventDetail = spoken }
                        )
                        OutlinedTextField(
                            value = eventDetail,
                            onValueChange = { eventDetail = it },
                            label = { Text(lang.pick("Event Name", "تقریب کا نام", "इवेंट का नाम")) },
                            placeholder = { Text(lang.pick("e.g. Ali Raza Wedding", "مثلاً علی رضا شادی", "जैसे अली रज़ा शादी")) },
                            trailingIcon = {
                                IconButton(onClick = launchVoiceEventName) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = strings.voiceInputHint,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            singleLine = false,
                            maxLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_event_name_input")
                        )

                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("editor_event_date_button")
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${lang.pick("Event Date", "تقریب کی تاریخ", "इवेंट की तारीख")}: ${formatDisplayDate(eventDateMillis)}")
                        }

                        val displaySavedMillis = remember(initialRecord) {
                            initialRecord?.createdAtMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_auto_save_datetime")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isEditing && initialRecord != null && initialRecord.createdAtMillis > 0L) {
                                        formatDisplayDateTime(displaySavedMillis)
                                    } else {
                                        formatDisplayDateTimeShort(displaySavedMillis)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = lang.pick(
                                "Transaction Direction (In / Out)",
                                "لین دین کی قسم (آمدن / خرچ)",
                                "लेन-देन का प्रकार (आवक / जावक)"
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActivityDirection.entries.forEach { dir ->
                                val selected = direction == dir
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { direction = dir }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = localizedDirectionLabel(dir, lang),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val urduFont = if (lang == AppLanguage.URDU) NotoArabicFamily else null
                        val kgUnitSuffix = " ${lang.pick("kg", "کلوگرام", "किलो")}"
                        val sweetsLabel = lang.pick("Sweets", "مٹھائی", "मिठाई")
                        val suitDisplayLabels = remember(lang) {
                            SUIT_TYPE_OPTIONS.map { localizedSuitType(it, lang) }
                        }
                        val fruitDisplayLabels = remember(lang) {
                            FRUIT_GIFT_OPTIONS.map { localizedFruitName(it, lang) }
                        }

                        Text(
                            text = "${strings.giftsLabel} & ${strings.amountLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = homeItems,
                            onValueChange = { homeItems = it },
                            label = { Text(strings.giftsLabel) },
                            placeholder = {
                                Text(
                                    lang.pick(
                                        "e.g. 2 Ladies Suit, 1 Kids Suit, 3 kg Mango, 2 kg Sweets...",
                                        "مثلاً دو زنانہ سوٹ, ایک بچگانہ سوٹ, تین کلوگرام آم, دو کلوگرام مٹھائی...",
                                        "जैसे 2 महिला सूट, 1 बच्चों का सूट, 3 किलो आम, 2 किलो मिठाई..."
                                    )
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_home_items_input")
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = lang.pick(
                                        "Gift Categories",
                                        "تحائف کی اقسام",
                                        "तोहफ़ों की श्रेणियाँ"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )

                                GiftItemAndQuantityRow(
                                    itemKeys = SUIT_TYPE_OPTIONS,
                                    itemDisplayLabels = suitDisplayLabels,
                                    selectedItemKey = selectedSuitType,
                                    onItemSelected = { selectedSuitType = it },
                                    quantityOptions = SUIT_COUNT_OPTIONS,
                                    selectedQuantity = selectedSuitCount,
                                    unitSuffix = "",
                                    language = lang,
                                    onQuantitySelected = { selectedSuitCount = it },
                                    onAddClick = {
                                        homeItems = appendHomeGiftItem(
                                            homeItems,
                                            formatSuitGiftItem(
                                                localizedSuitType(selectedSuitType, lang),
                                                selectedSuitCount,
                                                lang
                                            )
                                        )
                                    },
                                    itemWeight = 1.2f,
                                    quantityWeight = 0.8f,
                                    itemDropdownTag = "home_gift_suit_type_dropdown",
                                    quantityDropdownTag = "home_gift_suit_count_dropdown",
                                    addButtonTag = "home_gift_suit_add_button"
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                GiftItemAndQuantityRow(
                                    itemKeys = FRUIT_GIFT_OPTIONS,
                                    itemDisplayLabels = fruitDisplayLabels,
                                    selectedItemKey = selectedFruitType,
                                    onItemSelected = { selectedFruitType = it },
                                    quantityOptions = KG_COUNT_OPTIONS,
                                    selectedQuantity = selectedFruitsKg,
                                    unitSuffix = kgUnitSuffix,
                                    language = lang,
                                    onQuantitySelected = { selectedFruitsKg = it },
                                    onAddClick = {
                                        homeItems = appendHomeGiftItem(
                                            homeItems,
                                            formatKgGiftItem(
                                                localizedFruitName(selectedFruitType, lang),
                                                selectedFruitsKg,
                                                lang
                                            )
                                        )
                                    },
                                    itemWeight = 1.05f,
                                    quantityWeight = 0.95f,
                                    itemDropdownTag = "home_gift_fruit_type_dropdown",
                                    quantityDropdownTag = "home_gift_fruits_dropdown",
                                    addButtonTag = "home_gift_fruits_add_button"
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )

                                GiftCategoryQuantityRow(
                                    label = sweetsLabel,
                                    options = KG_COUNT_OPTIONS,
                                    selectedValue = selectedSweetsKg,
                                    unitSuffix = kgUnitSuffix,
                                    language = lang,
                                    onValueSelected = { selectedSweetsKg = it },
                                    onAddClick = {
                                        homeItems = appendHomeGiftItem(
                                            homeItems,
                                            formatKgGiftItem(sweetsLabel, selectedSweetsKg, lang)
                                        )
                                    },
                                    dropdownTag = "home_gift_sweets_dropdown",
                                    addButtonTag = "home_gift_sweets_add_button"
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            OutlinedTextField(
                                value = cashAmountText,
                                onValueChange = { input ->
                                    cashAmountText = input.filter { it.isDigit() }.take(9)
                                },
                                label = {
                                    Text(
                                        text = strings.cashLabel,
                                        fontFamily = urduFont,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_cash_amount_input")
                            )

                            OutlinedTextField(
                                value = salamiAmountText,
                                onValueChange = { input ->
                                    salamiAmountText = input.filter { it.isDigit() }.take(9)
                                },
                                label = {
                                    Text(
                                        text = strings.salamiLabel,
                                        fontFamily = urduFont,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_salami_amount_input")
                            )

                            OutlinedTextField(
                                value = haarAmountText,
                                onValueChange = { input ->
                                    haarAmountText = input.filter { it.isDigit() }.take(9)
                                },
                                label = {
                                    Text(
                                        text = strings.haarLabel,
                                        fontFamily = urduFont,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_haar_amount_input")
                            )
                        }

                        OutlinedTextField(
                            value = neondraText,
                            onValueChange = { input ->
                                neondraText = input.filter { it.isDigit() }.take(9)
                            },
                            label = {
                                Text(
                                    text = strings.neondraLabel,
                                    fontFamily = urduFont,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            placeholder = { Text(lang.pick("e.g. 5000", "مثلاً 5000", "जैसे 5000")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_neondra_amount_input")
                        )

                        val liveTotal = (cashAmountText.toLongOrNull() ?: 0L) +
                            (haarAmountText.toLongOrNull() ?: 0L) +
                            (salamiAmountText.toLongOrNull() ?: 0L) +
                            (neondraText.toLongOrNull() ?: 0L)
                        if (liveTotal > 0L) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.totalAmountLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = formatNeondraAmount(liveTotal),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = lang.pick("Add Reminder", "یاددہانی شامل کریں", "रिमाइंडर जोड़ें"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = lang.pick(
                                            "Schedule an alert notification before the event",
                                            "تقریب سے پہلے الرٹ نوٹیفکیشن شیڈول کریں",
                                            "इवेंट से पहले अलर्ट नोटिफ़िकेशन शेड्यूल करें"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { want ->
                                    if (want && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            reminderEnabled = true
                                        } else {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        reminderEnabled = want
                                    }
                                }
                            )
                        }

                        if (reminderEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                REMINDER_OFFSETS.forEach { offsetMin ->
                                    FilterChip(
                                        selected = reminderMinutesBefore == offsetMin,
                                        onClick = { reminderMinutesBefore = offsetMin },
                                        label = { Text(formatReminderOffsetLabel(offsetMin, lang)) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { alsoOpenDeviceCalendar = !alsoOpenDeviceCalendar },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = alsoOpenDeviceCalendar,
                                onCheckedChange = { alsoOpenDeviceCalendar = it }
                            )
                            Text(
                                text = lang.pick(
                                    "Also add to Device / Google Calendar after saving",
                                    "محفوظ کرنے کے بعد ڈیوائس / گوگل کیلنڈر میں بھی شامل کریں",
                                    "सेव करने के बाद डिवाइस / गूगल कैलेंडर में भी जोड़ें"
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                fun submitEditor(keepOpenForNext: Boolean) {
                    val trimmedName = name.trim()
                    val trimmedEvent = eventType.trim()
                    if (trimmedName.isEmpty()) {
                        validationError = lang.pick("Please enter a name.", "براہ کرم نام درج کریں۔", "कृपया नाम दर्ज करें।")
                        return
                    }
                    if (trimmedEvent.isEmpty()) {
                        validationError = lang.pick(
                            "Please select an event type.",
                            "براہ کرم تقریب کی قسم منتخب کریں۔",
                            "कृपया इवेंट का प्रकार चुनें।"
                        )
                        return
                    }
                    validationError = null
                    val cashAmount = cashAmountText.toLongOrNull() ?: 0L
                    val haarAmount = haarAmountText.toLongOrNull() ?: 0L
                    val salamiAmount = salamiAmountText.toLongOrNull() ?: 0L
                    val neondraAmount = neondraText.toLongOrNull() ?: 0L
                    val reminderAt = if (reminderEnabled) {
                        (eventDateMillis - reminderMinutesBefore * 60_000L)
                            .coerceAtLeast(System.currentTimeMillis() + 60_000L)
                    } else {
                        0L
                    }
                    val recordToSave = ActivityRecord(
                        id = initialRecord?.id ?: "",
                        userId = initialRecord?.userId ?: "",
                        familyDocId = selectedFamilyDocId,
                        familyId = familyId.trim(),
                        name = trimmedName,
                        fatherName = fatherName.trim(),
                        address = address.trim(),
                        eventType = trimmedEvent,
                        eventDetail = eventDetail.trim(),
                        eventDateMillis = eventDateMillis,
                        direction = direction.wireValue,
                        homeItems = homeItems.trim(),
                        cashAmount = cashAmount,
                        haarAmount = haarAmount,
                        salamiAmount = salamiAmount,
                        neondraAmount = neondraAmount,
                        reminderEnabled = reminderEnabled,
                        reminderAtMillis = reminderAt,
                        reminderMinutesBefore = if (reminderEnabled) reminderMinutesBefore else 0L,
                        calendarSynced = (initialRecord?.calendarSynced ?: false) || alsoOpenDeviceCalendar,
                        createdAtMillis = initialRecord?.createdAtMillis?.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    if (alsoOpenDeviceCalendar) {
                        runCatching {
                            context.startActivity(CalendarIntentHelper.buildInsertCalendarIntent(recordToSave, lang))
                        }
                    }
                    onSave(recordToSave, alsoOpenDeviceCalendar, keepOpenForNext)
                    if (keepOpenForNext) {
                        selectedFamilyDocId = null
                        familyId = ""
                        name = ""
                        fatherName = ""
                        address = ""
                        homeItems = ""
                        cashAmountText = ""
                        haarAmountText = ""
                        salamiAmountText = ""
                        neondraText = ""
                    }
                }

                val launchVoiceQuickFill = rememberVoiceInputLauncher(
                    prompt = lang.pick("Speak name and amount", "نام اور رقم بولیں", "नाम और राशि बोलें"),
                    onResult = { spoken ->
                        val parsed = parseVoiceQuickEntry(spoken)
                        if (parsed.namePart.isNotBlank()) name = parsed.namePart
                        if (parsed.amount != null && parsed.amount > 0L) neondraText = parsed.amount.toString()
                    }
                )

                Button(
                    onClick = { submitEditor(keepOpenForNext = false) },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_activity_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isEditing) {
                                lang.pick("Save Changes", "تبدیلیاں محفوظ کریں", "बदलाव सेव करें")
                            } else {
                                lang.pick("Save Entry", "اینٹری محفوظ کریں", "एंट्री सेव करें")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!isEditing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { submitEditor(keepOpenForNext = true) },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_and_next_editor_button")
                        ) {
                            Text(strings.saveAndNext, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = launchVoiceQuickFill,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_voice_quick_fill_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = strings.voiceInputHint, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun CompactLocalizedDropdownField(
    selectedLabel: String,
    options: List<String>,
    useUrduFont: Boolean,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (expanded) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    fontFamily = if (useUrduFont) NotoArabicFamily else null,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 160.dp)
                .heightIn(max = 320.dp)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = if (useUrduFont) NotoArabicFamily else null,
                            fontWeight = if (option == selectedLabel) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun GiftItemAndQuantityRow(
    itemKeys: List<String>,
    itemDisplayLabels: List<String>,
    selectedItemKey: String,
    onItemSelected: (String) -> Unit,
    quantityOptions: List<Int>,
    selectedQuantity: Int,
    unitSuffix: String,
    language: AppLanguage,
    onQuantitySelected: (Int) -> Unit,
    onAddClick: () -> Unit,
    itemWeight: Float,
    quantityWeight: Float,
    itemDropdownTag: String,
    quantityDropdownTag: String,
    addButtonTag: String
) {
    val useUrduFont = language == AppLanguage.URDU
    val selectedIndex = itemKeys.indexOf(selectedItemKey).coerceAtLeast(0)
    val selectedItemDisplay = itemDisplayLabels.getOrElse(selectedIndex) { selectedItemKey }
    val quantityLabels = remember(quantityOptions, unitSuffix, language) {
        quantityOptions.map { "${toLocalizedNumberWord(it, language)}$unitSuffix" }
    }
    val selectedQuantityLabel = "${toLocalizedNumberWord(selectedQuantity, language)}$unitSuffix"
    val addLabel = language.pick("Add", "شامل", "जोड़ें")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactLocalizedDropdownField(
            selectedLabel = selectedItemDisplay,
            options = itemDisplayLabels,
            useUrduFont = useUrduFont,
            onSelected = { chosenDisplay ->
                val idx = itemDisplayLabels.indexOf(chosenDisplay)
                if (idx in itemKeys.indices) {
                    onItemSelected(itemKeys[idx])
                }
            },
            modifier = Modifier
                .weight(itemWeight)
                .testTag(itemDropdownTag)
        )

        CompactLocalizedDropdownField(
            selectedLabel = selectedQuantityLabel,
            options = quantityLabels,
            useUrduFont = useUrduFont,
            onSelected = { chosenLabel ->
                val index = quantityLabels.indexOf(chosenLabel)
                if (index in quantityOptions.indices) {
                    onQuantitySelected(quantityOptions[index])
                }
            },
            modifier = Modifier
                .weight(quantityWeight)
                .testTag(quantityDropdownTag)
        )

        FilledTonalButton(
            onClick = onAddClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag(addButtonTag)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(2.dp))
            Text(addLabel, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun GiftCategoryQuantityRow(
    label: String,
    options: List<Int>,
    selectedValue: Int,
    unitSuffix: String,
    language: AppLanguage,
    onValueSelected: (Int) -> Unit,
    onAddClick: () -> Unit,
    dropdownTag: String,
    addButtonTag: String
) {
    val useUrduFont = language == AppLanguage.URDU
    val quantityLabels = remember(options, unitSuffix, language) {
        options.map { "${toLocalizedNumberWord(it, language)}$unitSuffix" }
    }
    val selectedLabel = "${toLocalizedNumberWord(selectedValue, language)}$unitSuffix"
    val addLabel = language.pick("Add", "شامل", "जोड़ें")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (useUrduFont) NotoArabicFamily else null,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.weight(0.9f)
        )

        CompactLocalizedDropdownField(
            selectedLabel = selectedLabel,
            options = quantityLabels,
            useUrduFont = useUrduFont,
            onSelected = { chosenLabel ->
                val index = quantityLabels.indexOf(chosenLabel)
                if (index in options.indices) {
                    onValueSelected(options[index])
                }
            },
            modifier = Modifier
                .weight(1.1f)
                .testTag(dropdownTag)
        )

        FilledTonalButton(
            onClick = onAddClick,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag(addButtonTag)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(2.dp))
            Text(addLabel, maxLines = 1, softWrap = false)
        }
    }
}
