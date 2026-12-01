package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.example.ui.icons.rounded.CalendarToday
import com.example.ui.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import com.example.ui.icons.rounded.NotificationsActive
import com.example.ui.icons.rounded.NotificationsOff
import com.example.ui.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.DropdownCatalog
import com.example.drive.PdfReportGenerator
import com.example.reminders.CalendarIntentHelper
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DirectionPill
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.formatDisplayDateTime
import com.example.ui.components.formatNeondraAmount
import com.example.ui.components.formatReminderOffsetLabel
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NotoArabicFamily
import com.example.ui.theme.localizedDirectionLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailScreen(
    record: ActivityRecord,
    relatedRecords: List<ActivityRecord>,
    catalog: DropdownCatalog,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onCalendarSynced: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleReminder(true)
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(lang.pick("Delete Entry?", "اینٹری حذف کریں؟", "एंट्री हटाएँ?")) },
            text = {
                Text(
                    lang.pick(
                        "Are you sure you want to permanently delete this entry for \"${record.name}\"?",
                        "کیا آپ واقعی \"${record.name}\" کی یہ اینٹری مستقل طور پر حذف کرنا چاہتے ہیں؟",
                        "क्या आप वाकई \"${record.name}\" की यह एंट्री हमेशा के लिए हटाना चाहते हैं?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text(strings.deleteLabel, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = record.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lang.pick("Back", "واپس", "वापस")
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { PdfReportGenerator.shareActivityTextSummary(context, record) },
                        modifier = Modifier.testTag("detail_share_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.shareText,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { PdfReportGenerator.shareActivityPdf(context, record) },
                        modifier = Modifier.testTag("detail_share_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = strings.sharePdf,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteLabel,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onEdit,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("edit_activity_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = lang.pick("Edit Entry", "اینٹری میں ترمیم", "एंट्री संपादित करें")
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
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        DetailFieldRow(label = "FN", value = record.familyId.ifBlank { "—" })
                        DetailFieldRow(
                            label = lang.pick("Name", "نام", "नाम"),
                            value = record.name.ifBlank { "—" }
                        )
                        DetailFieldRow(
                            label = lang.pick("Father's Name", "والد کا نام", "पिता का नाम"),
                            value = record.fatherName.ifBlank { "—" }
                        )
                        DetailFieldRow(
                            label = lang.pick("Address", "پتہ", "पता"),
                            value = record.address.ifBlank { "—" }
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = lang.pick("Event Type", "تقریب کی قسم", "इवेंट का प्रकार"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (record.eventType.isNotBlank()) {
                                val (catColor, catIcon) = catalog.resolveCategoryVisual(record.eventType)
                                CategoryBadge(
                                    label = record.eventType,
                                    color = catColor,
                                    icon = catIcon
                                )
                            } else {
                                Text(
                                    text = "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        DetailFieldRow(
                            label = lang.pick("Event Name", "تقریب کا نام", "इवेंट का नाम"),
                            value = record.eventDetail.ifBlank { "—" }
                        )
                        DetailFieldRow(
                            label = lang.pick("Event Date", "تقریب کی تاریخ", "इवेंट की तारीख"),
                            value = formatDisplayDate(record.eventDateMillis)
                        )
                        if (record.createdAtMillis > 0L) {
                            DetailFieldRow(
                                label = lang.pick("Date & Time", "تاریخ اور وقت", "तारीख और समय"),
                                value = formatDisplayDateTime(record.createdAtMillis)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = lang.pick("In / Out Type", "آمدن / خرچ کی قسم", "आवक / जावक प्रकार"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DirectionPill(direction = record.parsedDirection)
                                Text(
                                    text = localizedDirectionLabel(record.parsedDirection, lang),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        DetailFieldRow(
                            label = strings.giftsLabel,
                            value = record.homeItems.ifBlank {
                                lang.pick("No items listed", "کوئی تحائف درج نہیں", "कोई सामान दर्ज नहीं")
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val hasExtraMoney = record.cashAmount > 0L || record.haarAmount > 0L || record.salamiAmount > 0L
                            val urduFont = if (lang == AppLanguage.URDU) NotoArabicFamily else null
                            if (hasExtraMoney) {
                                if (record.cashAmount > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = strings.cashLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = urduFont,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatNeondraAmount(record.cashAmount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (record.haarAmount > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = strings.haarLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = urduFont,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatNeondraAmount(record.haarAmount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (record.salamiAmount > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = strings.salamiLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = urduFont,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatNeondraAmount(record.salamiAmount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (record.neondraAmount > 0L) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = strings.neondraLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = urduFont,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatNeondraAmount(record.neondraAmount),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (hasExtraMoney) strings.totalAmountLabel else strings.neondraLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = if (hasExtraMoney) null else urduFont,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatNeondraAmount(record.totalAmount),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                    imageVector = if (record.reminderEnabled) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = strings.remindersLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (record.reminderEnabled) {
                                            "${formatReminderOffsetLabel(record.reminderMinutesBefore, lang)} (${formatDisplayDate(record.reminderAtMillis)})"
                                        } else {
                                            lang.pick("Currently Off", "فی الحال بند ہے", "फिलहाल बंद है")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = record.reminderEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            onToggleReminder(true)
                                        } else {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        onToggleReminder(wantEnable)
                                    }
                                },
                                modifier = Modifier.testTag("detail_reminder_switch")
                            )
                        }

                        Button(
                            onClick = {
                                val intent = CalendarIntentHelper.buildInsertCalendarIntent(record, lang)
                                runCatching { context.startActivity(intent) }
                                onCalendarSynced()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_to_calendar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (record.calendarSynced) {
                                    lang.pick(
                                        "Open Calendar Again (Saved)",
                                        "کیلنڈر دوبارہ کھولیں (محفوظ)",
                                        "कैलेंडर फिर खोलें (सेव है)"
                                    )
                                } else {
                                    lang.pick(
                                        "Add to Device Calendar",
                                        "ڈیوائس کیلنڈر میں شامل کریں",
                                        "डिवाइस कैलेंडर में जोड़ें"
                                    )
                                }
                            )
                        }
                    }
                }

                if (relatedRecords.size > 1) {
                    val familyIn = relatedRecords
                        .filter { it.parsedDirection == ActivityDirection.IN }
                        .sumOf { it.totalAmount }
                    val familyOut = relatedRecords
                        .filter { it.parsedDirection == ActivityDirection.OUT }
                        .sumOf { it.totalAmount }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = lang.pick(
                                    "Family Balance Summary (${relatedRecords.size} entries)",
                                    "خاندانی بیلنس کا خلاصہ (${relatedRecords.size} اینٹریاں)",
                                    "पारिवारिक बैलेंस सारांश (${relatedRecords.size} एंट्रियाँ)"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.totalInLabel}: ${formatNeondraAmount(familyIn)}  •  ${strings.totalOutLabel}: ${formatNeondraAmount(familyOut)}  •  ${strings.netLabel}: ${formatNeondraAmount(familyIn - familyOut)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { PdfReportGenerator.shareActivityPdf(context, record) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_bottom_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.sharePdf)
                    }

                    OutlinedButton(
                        onClick = { PdfReportGenerator.shareActivityTextSummary(context, record) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_bottom_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.shareText)
                    }
                }

                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(lang.pick("Edit Entry", "اینٹری میں ترمیم", "एंट्री संपादित करें"))
                }

                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun DetailFieldRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Normal
        )
    }
}
