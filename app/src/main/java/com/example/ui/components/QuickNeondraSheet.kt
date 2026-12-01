package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.icons.rounded.AccountBalanceWallet
import com.example.ui.icons.rounded.ArrowDownward
import com.example.ui.icons.rounded.ArrowUpward
import com.example.ui.icons.rounded.Badge
import com.example.ui.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocationOn
import com.example.ui.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ActivityDirection
import com.example.data.DropdownCatalog
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NotoArabicFamily
import com.example.ui.theme.localizedDirectionLabel
import com.example.ui.theme.localizedEventTypeLabel

private val QUICK_NEONDRA_EVENT_TYPES = listOf("شادی", "نکاح", "عقیقہ", "سالگرہ")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickNeondraSheet(
    catalog: DropdownCatalog,
    isSaving: Boolean,
    prefilledFamily: FamilyProfile? = null,
    prefilledEventDateMillis: Long? = null,
    prefilledEventName: String? = null,
    prefilledEventType: String? = null,
    onDismiss: () -> Unit,
    onSaveNeondra: (
        name: String,
        fatherName: String,
        address: String,
        eventType: String,
        eventDetail: String,
        amount: Long,
        direction: ActivityDirection,
        keepOpenForNext: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        QuickNeondraContent(
            catalog = catalog,
            isSaving = isSaving,
            prefilledFamily = prefilledFamily,
            prefilledEventDateMillis = prefilledEventDateMillis,
            prefilledEventName = prefilledEventName,
            prefilledEventType = prefilledEventType,
            onDismiss = onDismiss,
            onSaveNeondra = onSaveNeondra,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickNeondraContent(
    catalog: DropdownCatalog,
    isSaving: Boolean,
    prefilledFamily: FamilyProfile? = null,
    prefilledEventDateMillis: Long? = null,
    prefilledEventName: String? = null,
    prefilledEventType: String? = null,
    onDismiss: () -> Unit,
    onSaveNeondra: (
        name: String,
        fatherName: String,
        address: String,
        eventType: String,
        eventDetail: String,
        amount: Long,
        direction: ActivityDirection,
        keepOpenForNext: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var name by remember(prefilledFamily) { mutableStateOf(prefilledFamily?.name.orEmpty()) }
    var fatherName by remember(prefilledFamily) { mutableStateOf(prefilledFamily?.fatherName.orEmpty()) }
    var address by remember(prefilledFamily) { mutableStateOf(prefilledFamily?.address.orEmpty()) }
    var eventType by remember(prefilledEventType) {
        mutableStateOf(
            prefilledEventType?.takeIf { it in QUICK_NEONDRA_EVENT_TYPES }
                ?: QUICK_NEONDRA_EVENT_TYPES.first()
        )
    }
    var eventDetail by remember(prefilledEventName) { mutableStateOf(prefilledEventName.orEmpty()) }
    var amountText by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(ActivityDirection.OUT) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val nameOptions = remember(catalog.families, catalog.names, strings.fatherPrefix) {
        val fromFamilies = catalog.families.map { fam ->
            DropdownOptionItem(
                primaryValue = fam.name,
                subtitle = buildList {
                    if (fam.familyId.isNotBlank()) add("FN ${fam.familyId}")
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

    val fatherOptions = remember(catalog.fatherNames) {
        catalog.fatherNames.map { DropdownOptionItem(primaryValue = it) }
    }

    val addressOptions = remember(catalog.addresses) {
        catalog.addresses.map { DropdownOptionItem(primaryValue = it) }
    }

    val matchedFamily = remember(catalog.families, name, fatherName, address) {
        if (name.isBlank() || fatherName.isBlank() || address.isBlank()) {
            null
        } else {
            FamilyIdentityMatcher.findMatchingFamily(
                families = catalog.families,
                name = name,
                fatherName = fatherName,
                address = address
            )
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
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
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = lang.pick("Neondra Entry", "نیوندرا اینٹری", "न्योंदरा एंट्री"),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lang.pick(
                            "Matching Name, Father's Name & Address automatically links to that family.",
                            "نام، ولدیت اور پتہ ملنے پر خودکار طریقے سے اسی خاندان سے جڑ جائے گا۔",
                            "नाम, पिता का नाम और पता मिलने पर यह अपने-आप उस परिवार से जुड़ जाएगा।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val launchVoiceQuickFill = rememberVoiceInputLauncher(
                prompt = lang.pick(
                    "Speak name and amount (e.g. Ali Ahmad 5000)",
                    "نام اور رقم بولیں (مثلاً علی احمد 5000)",
                    "नाम और राशि बोलें (जैसे अली अहमद 5000)"
                ),
                onResult = { spoken ->
                    val parsed = parseVoiceQuickEntry(spoken)
                    if (parsed.namePart.isNotBlank()) {
                        name = parsed.namePart.take(100)
                    }
                    if (parsed.amount != null && parsed.amount > 0L) {
                        amountText = parsed.amount.toString()
                    }
                    validationError = null
                }
            )
            IconButton(
                onClick = launchVoiceQuickFill,
                modifier = Modifier.testTag("quick_neondra_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = strings.voiceInputHint,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_quick_neondra_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel)
            }
        }

        if (prefilledEventDateMillis != null) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${lang.pick("Event Date", "تقریب کی تاریخ", "इवेंट की तारीख")}: ${formatDisplayDate(prefilledEventDateMillis)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        Surface(
            color = if (matchedFamily != null) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_neondra_fn_preview")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = if (matchedFamily != null) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (matchedFamily != null) {
                        "FN: ${matchedFamily.familyId} • ${lang.pick("Matched Existing Family", "موجودہ خاندان سے منسلک", "मौजूदा परिवार से जुड़ा")}"
                    } else {
                        "FN: ${catalog.nextSuggestedFamilyId} • ${lang.pick("Auto-assigned on save", "محفوظ کرتے وقت خودکار نمبر ملے گا", "सेव करने पर ऑटो-असाइन होगा")}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (matchedFamily != null) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
            }
        }

        AutoCompleteDropdownField(
            value = name,
            onValueChange = {
                name = it.take(100)
                if (validationError != null) validationError = null
            },
            label = lang.pick("Name *", "نام *", "नाम *"),
            placeholder = lang.pick("e.g. Rajab Ali", "مثلاً رجب علی", "जैसे रजब अली"),
            options = nameOptions,
            onOptionSelected = { opt ->
                name = opt.primaryValue
                val fam = catalog.families.firstOrNull {
                    it.id == opt.payloadTag || it.name.equals(opt.primaryValue, ignoreCase = true)
                }
                if (fam != null) {
                    if (fam.fatherName.isNotBlank()) fatherName = fam.fatherName
                    if (fam.address.isNotBlank()) address = fam.address
                }
                if (validationError != null) validationError = null
            },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            modifier = Modifier.testTag("quick_neondra_name_input")
        )

        AutoCompleteDropdownField(
            value = fatherName,
            onValueChange = {
                fatherName = it.take(100)
                if (validationError != null) validationError = null
            },
            label = lang.pick("Father's Name *", "والد کا نام *", "पिता का नाम *"),
            placeholder = lang.pick("e.g. Muhammad Ramzan", "مثلاً محمد رمضان", "जैसे मुहम्मद रमज़ान"),
            options = fatherOptions,
            onOptionSelected = { opt ->
                fatherName = opt.primaryValue
                if (validationError != null) validationError = null
            },
            modifier = Modifier.testTag("quick_neondra_father_input")
        )

        AutoCompleteDropdownField(
            value = address,
            onValueChange = {
                address = it.take(200)
                if (validationError != null) validationError = null
            },
            label = lang.pick("Address *", "پتہ *", "पता *"),
            placeholder = lang.pick("e.g. Kot Ramzan", "مثلاً کوٹ رمضان", "जैसे कोट रमज़ान"),
            options = addressOptions,
            onOptionSelected = { opt ->
                address = opt.primaryValue
                if (validationError != null) validationError = null
            },
            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
            modifier = Modifier.testTag("quick_neondra_address_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = lang.pick("Event Type *", "تقریب کی قسم *", "इवेंट का प्रकार *"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QUICK_NEONDRA_EVENT_TYPES.forEach { typeName ->
                    val isSelected = eventType == typeName
                    val (rawCatColor, catIcon) = catalog.resolveCategoryVisual(typeName)
                    val catColor = adaptiveCategoryColor(rawCatColor, isDark)
                    FilterChip(
                        selected = isSelected,
                        onClick = { eventType = typeName },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.Check else catIcon,
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = localizedEventTypeLabel(typeName, lang),
                                fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = catColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                            selectedLabelColor = catColor
                        ),
                        modifier = Modifier.testTag("quick_neondra_event_type_${typeName.lowercase()}")
                    )
                }
            }
        }

        val launchVoiceEventDetail = rememberVoiceInputLauncher(
            prompt = strings.voiceInputHint,
            onResult = { spoken ->
                eventDetail = spoken.take(200)
                if (validationError != null) validationError = null
            }
        )
        OutlinedTextField(
            value = eventDetail,
            onValueChange = {
                eventDetail = it.take(200)
                if (validationError != null) validationError = null
            },
            label = { Text(lang.pick("Event Name", "تقریب کا نام", "इवेंट का नाम")) },
            placeholder = { Text(lang.pick("e.g. Ali Raza Wedding", "مثلاً علی رضا شادی", "जैसे अली रज़ा शादी")) },
            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = launchVoiceEventDetail) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = strings.voiceInputHint,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            minLines = 1,
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_neondra_event_detail_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = lang.pick(
                    "Transaction Type (In / Out) *",
                    "لین دین کی قسم (آمدن / خرچ) *",
                    "लेन-देन का प्रकार (आवक / जावक) *"
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ActivityDirection.entries.forEach { dir ->
                    val selected = direction == dir
                    val dirIcon = if (dir == ActivityDirection.IN) {
                        Icons.Rounded.ArrowDownward
                    } else {
                        Icons.Rounded.ArrowUpward
                    }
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
                            .testTag(
                                if (dir == ActivityDirection.IN) "quick_neondra_dir_in"
                                else "quick_neondra_dir_out"
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.Check else dirIcon,
                                contentDescription = null,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localizedDirectionLabel(dir, lang),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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

        OutlinedTextField(
            value = amountText,
            onValueChange = { input ->
                amountText = input.filter { it.isDigit() }.take(9)
                if (validationError != null) validationError = null
            },
            label = {
                Text(
                    text = "${strings.neondraLabel} *",
                    fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                    fontWeight = FontWeight.SemiBold
                )
            },
            placeholder = { Text(lang.pick("e.g. 5000", "مثلاً 5000", "जैसे 5000")) },
            leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_neondra_amount_input")
        )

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

        Spacer(modifier = Modifier.height(2.dp))

        fun submitEntry(keepOpenForNext: Boolean) {
            val cleanName = name.trim()
            val cleanFather = fatherName.trim()
            val cleanAddress = address.trim()
            val cleanDetail = eventDetail.trim()
            val amount = amountText.toLongOrNull() ?: 0L

            when {
                cleanName.isEmpty() -> validationError = lang.pick("Please enter Name.", "براہ کرم نام درج کریں۔", "कृपया नाम दर्ज करें।")
                cleanFather.isEmpty() -> validationError = lang.pick("Please enter Father's Name.", "براہ کرم والد کا نام درج کریں۔", "कृपया पिता का नाम दर्ज करें।")
                cleanAddress.isEmpty() -> validationError = lang.pick("Please enter Address.", "براہ کرم پتہ درج کریں۔", "कृपया पता दर्ज करें।")
                amount <= 0L -> validationError = lang.pick(
                    "Please enter a valid Neondra amount.",
                    "براہ کرم درست نیوندرا رقم درج کریں۔",
                    "कृपया सही न्योंदरा राशि दर्ज करें।"
                )
                else -> {
                    validationError = null
                    onSaveNeondra(
                        cleanName,
                        cleanFather,
                        cleanAddress,
                        eventType,
                        cleanDetail,
                        amount,
                        direction,
                        keepOpenForNext
                    )
                    if (keepOpenForNext) {
                        name = ""
                        fatherName = ""
                        address = ""
                        amountText = ""
                    }
                }
            }
        }

        Button(
            onClick = { submitEntry(keepOpenForNext = false) },
            enabled = !isSaving,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_quick_neondra_button")
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = lang.pick("Save Neondra", "نیوندرا محفوظ کریں", "न्योंदरा सेव करें"),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        OutlinedButton(
            onClick = { submitEntry(keepOpenForNext = true) },
            enabled = !isSaving,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_and_next_quick_neondra_button")
        ) {
            Text(
                text = strings.saveAndNext,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
