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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Sync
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
                    text = if (lang == AppLanguage.URDU) "کلاؤڈ سے بحال کریں" else "Restore from Cloud",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (lang == AppLanguage.URDU) {
                        "کلاؤڈ بیک اپ بحال کرنے کا طریقہ منتخب کریں:\n\n" +
                            "• ضم کریں (محفوظ): موبائل میں موجود ریکارڈز برقرار رکھے گا اور کلاؤڈ سے نئی اینٹریاں شامل کرے گا۔\n" +
                            "• تبدیل کریں: اس موبائل کے تمام ریکارڈز کو کلاؤڈ بیک اپ سے بدل دے گا۔"
                    } else {
                        "Choose how to restore your cloud backup:\n\n" +
                            "• Merge: Keeps your current device records and imports missing or newer entries from Cloud.\n" +
                            "• Replace: Replaces all data on this device with your Cloud backup."
                    }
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
                    Text(if (lang == AppLanguage.URDU) "ضم کریں (محفوظ)" else "Merge (Safe)")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { showRestoreDialog = false }
                    ) {
                        Text(if (lang == AppLanguage.URDU) "منسوخ" else "Cancel")
                    }
                    OutlinedButton(
                        onClick = {
                            showRestoreDialog = false
                            onCloudRestoreClick(true)
                        },
                        modifier = Modifier.testTag("cloud_restore_replace_confirm")
                    ) {
                        Text(if (lang == AppLanguage.URDU) "تبدیل کریں" else "Replace")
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
                    text = if (lang == AppLanguage.URDU) "کلاؤڈ ڈیٹا حذف کریں؟" else "Delete Cloud Storage Data?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (lang == AppLanguage.URDU) {
                        "اس سے آپ کے گوگل کلاؤڈ میں محفوظ تمام فیملیز، اینٹریاں، ایونٹس، اقسام اور ڈیوز کھاتہ ریکارڈز ہمیشہ کے لیے حذف ہو جائیں گے۔\n\n" +
                            "آپ کے موبائل میں محفوظ آف لائن ڈیٹا بالکل محفوظ رہے گا اور آٹو سنک بند ہو جائے گا۔"
                    } else {
                        "This will permanently delete all families, entries, events, event types, and Dues Khata records stored in your Google Cloud Sync storage.\n\n" +
                            "Your offline data saved on this device will remain safe, and Auto-Sync will be turned off."
                    }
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
                    Text(if (lang == AppLanguage.URDU) "کلاؤڈ ڈیٹا حذف کریں" else "Delete Cloud Data")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearCloudDialog = false },
                    modifier = Modifier.testTag("cloud_clear_cancel_button")
                ) {
                    Text(if (lang == AppLanguage.URDU) "منسوخ" else "Cancel")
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
                            text = if (lang == AppLanguage.URDU) "کلاؤڈ بیک اپ اور سنک" else "Cloud Backup & Sync",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = if (lang == AppLanguage.URDU) "آپشنل" else "Optional",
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
                            ?: if (lang == AppLanguage.URDU) "گوگل اکاؤنٹ" else "Google Account"
                        val syncInfo = if (status.lastSyncMillis > 0L) {
                            if (lang == AppLanguage.URDU) {
                                " • سنک شدہ ${formatDisplayDate(status.lastSyncMillis)} ${formatDisplayTime(status.lastSyncMillis)}"
                            } else {
                                " • Synced ${formatDisplayDate(status.lastSyncMillis)} ${formatDisplayTime(status.lastSyncMillis)}"
                            }
                        } else {
                            if (lang == AppLanguage.URDU) " • منسلک" else " • Connected"
                        }
                        "$accountLabel$syncInfo"
                    } else {
                        if (lang == AppLanguage.URDU) {
                            "ایونٹس، فیملیز اور ڈیوز کھاتہ بیک اپ اور آٹو سنک کرنے کے لیے گوگل سے سائن ان کریں"
                        } else {
                            "Sign in with Google to back up & auto-sync Events, Families, and Dues Khata together."
                        }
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
                    Text(if (lang == AppLanguage.URDU) "گوگل سے سائن ان کریں" else "Sign in with Google")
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
                            text = if (lang == AppLanguage.URDU) "آٹو سنک (Auto-Sync)" else "Auto-Sync",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (status.autoSyncEnabled) {
                                if (lang == AppLanguage.URDU) {
                                    "ایونٹس، فیملیز اور ڈیوز کھاتہ خود بخود کلاؤڈ سے سنک رہتے ہیں"
                                } else {
                                    "Automatically keeps Events, Families & Dues Khata synced"
                                }
                            } else {
                                if (lang == AppLanguage.URDU) {
                                    "صرف دستی بیک اپ اور سنک"
                                } else {
                                    "Manual backup & sync only"
                                }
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
                            text = if (lang == AppLanguage.URDU) "سنک" else "Sync",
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
                            text = if (lang == AppLanguage.URDU) "بیک اپ" else "Backup",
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
                            text = if (lang == AppLanguage.URDU) "بحال" else "Restore",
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
                        Text(if (lang == AppLanguage.URDU) "کلاؤڈ ڈیٹا حذف" else "Clear Cloud Data")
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
                        Text(if (lang == AppLanguage.URDU) "سائن آؤٹ" else "Sign Out")
                    }
                }
            }
        }
    }
}
