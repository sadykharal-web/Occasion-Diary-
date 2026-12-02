package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.icons.automirrored.rounded.Logout
import com.example.ui.icons.rounded.CloudDone
import com.example.ui.icons.rounded.CloudDownload
import com.example.ui.icons.rounded.CloudOff
import com.example.ui.icons.rounded.CloudUpload
import com.example.ui.icons.rounded.DeleteOutline
import com.example.ui.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cloud.CloudSyncStatus
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage

@Composable
fun CloudSyncBackupCard(
    status: CloudSyncStatus,
    onGoogleSignInClick: () -> Unit,
    onCloudSignOutClick: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onCloudSyncNowClick: () -> Unit,
    onCloudBackupClick: () -> Unit,
    onCloudRestoreClick: (replaceLocal: Boolean) -> Unit,
    onClearCloudDataClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showClearCloudDialog by remember { mutableStateOf(false) }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = {
                Text(
                    text = lang.pick("Restore from Cloud", "کلاؤڈ سے بحال کریں", "क्लाउड से रीस्टोर करें"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = lang.pick(
                        "Choose how to restore your cloud backup:\n\n" +
                            "• Merge: Keeps your current device records and imports missing or newer entries from Cloud.\n" +
                            "• Replace: Replaces all data on this device with your Cloud backup.",
                        "کلاؤڈ بیک اپ بحال کرنے کا طریقہ منتخب کریں:\n\n" +
                            "• ضم کریں (محفوظ): موبائل میں موجود ریکارڈز برقرار رکھے گا اور کلاؤڈ سے نئی اینٹریاں شامل کرے گا۔\n" +
                            "• تبدیل کریں: اس موبائل کے تمام ریکارڈز کو کلاؤڈ بیک اپ سے بدل دے گا۔",
                        "क्लाउड बैकअप रीस्टोर करने का तरीका चुनें:\n\n" +
                            "• मर्ज करें (सुरक्षित): इस डिवाइस के मौजूदा रिकॉर्ड सुरक्षित रहेंगे और क्लाउड से नई एंट्रियाँ जुड़ जाएँगी।\n" +
                            "• बदलें: इस डिवाइस का सारा डेटा क्लाउड बैकअप से बदल दिया जाएगा।"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreDialog = false
                        onCloudRestoreClick(false)
                    },
                    modifier = Modifier.testTag("cloud_restore_merge_confirm")
                ) {
                    Text(lang.pick("Merge (Safe)", "ضم کریں (محفوظ)", "मर्ज करें (सुरक्षित)"))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { showRestoreDialog = false }
                    ) {
                        Text(lang.pick("Cancel", "منسوخ", "रद्द करें"))
                    }
                    OutlinedButton(
                        onClick = {
                            showRestoreDialog = false
                            onCloudRestoreClick(true)
                        },
                        modifier = Modifier.testTag("cloud_restore_replace_confirm")
                    ) {
                        Text(lang.pick("Replace", "تبدیل کریں", "बदलें"))
                    }
                }
            }
        )
    }

    if (showClearCloudDialog) {
        AlertDialog(
            onDismissRequest = { showClearCloudDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = lang.pick("Delete Cloud Storage Data?", "کلاؤڈ ڈیٹا حذف کریں؟", "क्लाउड स्टोरेज डेटा हटाएँ?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = lang.pick(
                        "This will permanently delete all families, entries, events, event types, Notes, and Dues Khata records stored in your Google Cloud Sync storage.\n\n" +
                            "Your offline data saved on this device will remain safe, and Auto-Sync will be turned off.",
                        "اس سے آپ کے گوگل کلاؤڈ میں محفوظ تمام فیملیز، اینٹریاں، ایونٹس، اقسام، نوٹس اور ڈیوز کھاتہ ریکارڈز ہمیشہ کے لیے حذف ہو جائیں گے۔\n\n" +
                            "آپ کے موبائل میں محفوظ آف لائن ڈیٹا بالکل محفوظ رہے گا اور آٹو سنک بند ہو جائے گا۔",
                        "इससे आपके Google क्लाउड में सहेजे गए सभी परिवार, एंट्रियाँ, इवेंट्स, श्रेणियाँ, नोट्स और बकाया खाता रिकॉर्ड हमेशा के लिए हट जाएँगे।\n\n" +
                            "आपके मोबाइल पर सेव ऑफ़लाइन डेटा पूरी तरह सुरक्षित रहेगा और ऑटो-सिंक बंद हो जाएगा।"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCloudDialog = false
                        onClearCloudDataClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("cloud_clear_confirm_button")
                ) {
                    Text(lang.pick("Delete Cloud Data", "کلاؤڈ ڈیٹا حذف کریں", "क्लाउड डेटा हटाएँ"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearCloudDialog = false },
                    modifier = Modifier.testTag("cloud_clear_cancel_button")
                ) {
                    Text(lang.pick("Cancel", "منسوخ", "रद्द करें"))
                }
            }
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.38f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (status.isSignedIn) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Icon(
                        imageVector = if (status.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = if (status.isSignedIn) "Cloud Sync Connected" else "Cloud Sync Optional",
                        tint = if (status.isSignedIn) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = lang.pick("Cloud Backup & Sync", "کلاؤڈ بیک اپ اور سنک", "क्लाउड बैकअप और सिंक"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = lang.pick("Optional", "آپشنل", "वैकल्पिक"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    val subtitle = if (status.isSignedIn) {
                        val accountLabel = status.userEmail?.takeIf { it.isNotBlank() }
                            ?: status.userDisplayName?.takeIf { it.isNotBlank() }
                            ?: lang.pick("Google Account", "گوگل اکاؤنٹ", "Google खाता")
                        val syncInfo = if (status.lastSyncMillis > 0L) {
                            val d = formatDisplayDate(status.lastSyncMillis)
                            val t = formatDisplayTime(status.lastSyncMillis)
                            lang.pick(" • Synced $d $t", " • سنک شدہ $d $t", " • सिंक किया गया $d $t")
                        } else {
                            lang.pick(" • Connected", " • منسلک", " • जुड़ा हुआ है")
                        }
                        "$accountLabel$syncInfo"
                    } else {
                        lang.pick(
                            "Sign in with Google to back up & auto-sync Events, Families, Notes, and Dues Khata together.",
                            "ایونٹس، فیملیز، نوٹس اور ڈیوز کھاتہ بیک اپ اور آٹو سنک کرنے کے لیے گوگل سے سائن ان کریں",
                            "इवेंट्स, परिवार, नोट्स और बकाया खाता का बैकअप व ऑटो-सिंक करने के लिए Google से साइन इन करें।"
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!status.errorMessage.isNullOrBlank()) {
                Text(
                    text = status.errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (!status.statusMessage.isNullOrBlank()) {
                Text(
                    text = status.statusMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            if (!status.isSignedIn) {
                Button(
                    onClick = onGoogleSignInClick,
                    enabled = !status.isSigningIn && !status.isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cloud_google_signin_button")
                ) {
                    if (status.isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(lang.pick("Sign in with Google", "گوگل سے سائن ان کریں", "Google से साइन इन करें"))
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(enabled = !status.isBusy) {
                            onToggleAutoSync(!status.autoSyncEnabled)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lang.pick("Auto-Sync", "آٹو سنک (Auto-Sync)", "ऑटो-सिंक (Auto-Sync)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (status.autoSyncEnabled) {
                                lang.pick(
                                    "Automatically keeps Events, Families, Notes & Dues Khata synced",
                                    "ایونٹس، فیملیز، نوٹس اور ڈیوز کھاتہ خود بخود کلاؤڈ سے سنک رہتے ہیں",
                                    "इवेंट्स, परिवार, नोट्स और बकाया खाता स्वतः क्लाउड से सिंक रहते हैं"
                                )
                            } else {
                                lang.pick(
                                    "Manual backup & sync only",
                                    "صرف دستی بیک اپ اور سنک",
                                    "केवल मैनुअल बैकअप और सिंक"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = status.autoSyncEnabled,
                        enabled = !status.isBusy,
                        onCheckedChange = onToggleAutoSync,
                        modifier = Modifier.testTag("cloud_auto_sync_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCloudSyncNowClick,
                        enabled = !status.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_sync_now_button")
                    ) {
                        if (status.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lang.pick("Sync", "سنک", "सिंक"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onCloudBackupClick,
                        enabled = !status.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lang.pick("Backup", "بیک اپ", "बैकअप"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showRestoreDialog = true },
                        enabled = !status.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_restore_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lang.pick("Restore", "بحال", "रीस्टोर"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showClearCloudDialog = true },
                        enabled = !status.isBusy,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cloud_clear_data_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.pick("Clear Cloud Data", "کلاؤڈ ڈیٹا حذف", "क्लाउड डेटा हटाएँ"))
                    }

                    TextButton(
                        onClick = onCloudSignOutClick,
                        enabled = !status.isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cloud_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.pick("Sign Out", "سائن آؤٹ", "साइन आउट"))
                    }
                }
            }
        }
    }
}
