package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import com.example.ui.icons.rounded.Category
import com.example.ui.icons.rounded.DarkMode
import com.example.ui.icons.rounded.DeleteOutline
import com.example.ui.icons.rounded.Download
import com.example.ui.icons.rounded.Fingerprint
import com.example.ui.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import com.example.ui.icons.rounded.LockOpen
import com.example.ui.icons.rounded.NotificationsActive
import com.example.ui.icons.rounded.NotificationsNone
import com.example.ui.icons.rounded.NotificationsOff
import com.example.ui.icons.rounded.OpenInNew
import com.example.ui.icons.rounded.Password
import com.example.ui.icons.rounded.PhoneAndroid
import com.example.ui.icons.rounded.Save
import com.example.ui.icons.rounded.Translate
import com.example.ui.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cloud.CloudSyncStatus
import com.example.data.ActivityRecord
import com.example.data.DropdownCatalog
import com.example.data.TrashedItem
import com.example.data.UiState
import com.example.drive.LocalBackupStatus
import com.example.reminders.NotificationPreferences
import com.example.reminders.ReminderScheduler
import com.example.security.AppLockManager
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CloudSyncBackupCard
import com.example.ui.components.DirectionPill
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.formatDisplayTime
import com.example.ui.components.formatReminderOffsetLabel
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.localizedEventTypeLabel
import com.example.ui.viewmodel.LedgerDashboardData

@Composable
fun RemindersScreen(
    state: UiState<LedgerDashboardData>,
    backupStatus: LocalBackupStatus,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    isDarkMode: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {},
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    appLockEnabled: Boolean = false,
    hasAppPin: Boolean = false,
    biometricUnlockEnabled: Boolean = true,
    onEnableAppLockWithPin: (String) -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onToggleBiometricUnlock: (Boolean) -> Unit = {},
    onLockAppNow: () -> Unit = {},
    trashItems: List<TrashedItem> = emptyList(),
    onRestoreTrashItem: (String) -> Unit = {},
    onDeleteTrashItemForever: (String) -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onGoogleSignInClick: () -> Unit = {},
    onCloudSignOutClick: () -> Unit = {},
    onToggleAutoSync: (Boolean) -> Unit = {},
    onCloudSyncNowClick: () -> Unit = {},
    onCloudBackupClick: () -> Unit = {},
    onCloudRestoreClick: (Boolean) -> Unit = {},
    onClearCloudDataClick: () -> Unit = {},
    onManageCategoriesClick: () -> Unit,
    onActivityClick: (ActivityRecord) -> Unit,
    onToggleReminder: (ActivityRecord, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val biometricSupported = remember(context) { AppLockManager.isBiometricSupported(context) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showTrashSheet by remember { mutableStateOf(false) }

    if (showSetPinDialog) {
        SetPinDialog(
            isChangingExisting = hasAppPin,
            onDismiss = { showSetPinDialog = false },
            onConfirmPin = { newPin ->
                showSetPinDialog = false
                onEnableAppLockWithPin(newPin)
            }
        )
    }

    if (showTrashSheet) {
        TrashBottomSheet(
            items = trashItems,
            onRestore = onRestoreTrashItem,
            onDeleteForever = onDeleteTrashItemForever,
            onEmptyTrash = onEmptyTrash,
            onDismiss = { showTrashSheet = false }
        )
    }

    val dashboardData = (state as? UiState.Success)?.data
    val activities = dashboardData?.activities ?: emptyList()
    val catalog = dashboardData?.catalog ?: DropdownCatalog()
    val categoriesCount = dashboardData?.categories?.size ?: 0
    val eventsCount = dashboardData?.events?.size ?: 0
    val familiesCount = dashboardData?.families?.size ?: 0

    val reminderItems = remember(activities) {
        activities
            .filter { it.reminderEnabled || it.eventDateMillis >= System.currentTimeMillis() - 86_400_000L }
            .sortedBy { it.eventDateMillis }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var appNotificationsEnabled by remember {
        mutableStateOf(NotificationPreferences.isNotificationsEnabled(context))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationPreferences.hasNotificationPermission(context))
    }
    var systemNotificationsAllowed by remember {
        mutableStateOf(NotificationPreferences.areSystemNotificationsAllowed(context))
    }
    var notificationChannelEnabled by remember {
        mutableStateOf(NotificationPreferences.isNotificationChannelEnabled(context))
    }

    fun refreshNotificationStatus() {
        appNotificationsEnabled = NotificationPreferences.isNotificationsEnabled(context)
        hasNotificationPermission = NotificationPreferences.hasNotificationPermission(context)
        systemNotificationsAllowed = NotificationPreferences.areSystemNotificationsAllowed(context)
        notificationChannelEnabled = NotificationPreferences.isNotificationChannelEnabled(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshNotificationStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshNotificationStatus()
        if (granted) {
            appNotificationsEnabled = true
            NotificationPreferences.setNotificationsEnabled(context, true)
            ReminderScheduler.rescheduleAllEnabledReminders(context, activities)
        } else {
            Toast.makeText(
                context,
                lang.pick(
                    "Allow notifications in Android System Settings to receive alerts",
                    "نوٹیفکیشن حاصل کرنے کے لیے اینڈرائیڈ سسٹم سیٹنگز سے اجازت دیں",
                    "अलर्ट पाने के लिए Android सिस्टम सेटिंग्स से नोटिफिकेशन की अनुमति दें"
                ),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.52f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDarkMode(!isDarkMode) }
                        .testTag("settings_dark_mode_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDarkMode) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    contentDescription = if (isDarkMode) "Dark Mode" else "Light Mode",
                                    tint = if (isDarkMode) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.appAppearance,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isDarkMode) strings.darkModeLabel else strings.lightModeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                            ) {
                                Text(
                                    text = if (isDarkMode) {
                                        lang.pick("Dark", "ڈارک", "डार्क")
                                    } else {
                                        lang.pick("Light", "لائٹ", "लाइट")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkMode) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Switch(
                                checked = isDarkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("settings_dark_mode_switch")
                            )
                        }
                    }
                }
            }

            // App Language Card (English / اردو)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.testTag("settings_language_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appLanguageTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.appLanguageSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(AppLanguage.ENGLISH, AppLanguage.URDU).forEach { option ->
                                val selected = appLanguage == option
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectAppLanguage(option) },
                                    label = {
                                        Text(
                                            text = option.displayLabel,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("language_chip_${option.code}")
                                )
                            }
                        }
                    }
                }
            }

            // Optional App Lock Card (PIN + Fingerprint)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (appLockEnabled) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.testTag("settings_app_lock_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (appLockEnabled) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (appLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        tint = if (appLockEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = strings.appLockTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (appLockEnabled) strings.appLockEnabledSubtitle else strings.appLockDisabledSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = appLockEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && !hasAppPin) {
                                        showSetPinDialog = true
                                    } else {
                                        onToggleAppLock(wantEnable)
                                    }
                                },
                                modifier = Modifier.testTag("settings_app_lock_switch")
                            )
                        }

                        if (appLockEnabled || hasAppPin) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                            if (biometricSupported && appLockEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fingerprint,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = strings.fingerprintUnlock,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Switch(
                                        checked = biometricUnlockEnabled,
                                        onCheckedChange = onToggleBiometricUnlock
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showSetPinDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_change_pin_button")
                                ) {
                                    Icon(Icons.Rounded.Password, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (hasAppPin) strings.changePin else strings.setPin)
                                }
                                if (appLockEnabled) {
                                    Button(
                                        onClick = onLockAppNow,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_lock_now_button")
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.lockNow)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // App Notifications Card
            item {
                val notificationsBlockedBySystem =
                    appNotificationsEnabled && (!systemNotificationsAllowed || !notificationChannelEnabled)
                val notificationsEffectivelyActive =
                    appNotificationsEnabled && systemNotificationsAllowed && notificationChannelEnabled

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            notificationsEffectivelyActive ->
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                            notificationsBlockedBySystem ->
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.30f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.testTag("settings_app_notifications_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        notificationsEffectivelyActive -> MaterialTheme.colorScheme.primaryContainer
                                        notificationsBlockedBySystem -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (notificationsEffectivelyActive) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsOff
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            notificationsEffectivelyActive -> MaterialTheme.colorScheme.primary
                                            notificationsBlockedBySystem -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = lang.pick(
                                            "App Notifications",
                                            "ایپ نوٹیفکیشنز",
                                            "ऐप नोटिफिकेशन"
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when {
                                            !appNotificationsEnabled -> lang.pick(
                                                "Off • Event alerts & reminders are muted",
                                                "بند • ایونٹ الرٹس اور یاددہانیاں بند ہیں",
                                                "बंद • इवेंट अलर्ट और रिमाइंडर बंद हैं"
                                            )
                                            notificationsBlockedBySystem -> lang.pick(
                                                "Blocked in Android Settings • Tap System Settings to allow",
                                                "اینڈرائیڈ سیٹنگز میں بند ہیں • اجازت کے لیے سسٹم سیٹنگز کھولیں",
                                                "Android सेटिंग्स में बंद हैं • अनुमति देने के लिए सिस्टम सेटिंग्स खोलें"
                                            )
                                            else -> lang.pick(
                                                "On • Event alerts & reminders are active",
                                                "آن • ایونٹ الرٹس اور یاددہانیاں فعال ہیں",
                                                "चालू • इवेंट अलर्ट और रिमाइंडर सक्रिय हैं"
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (notificationsBlockedBySystem) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Switch(
                                checked = appNotificationsEnabled,
                                onCheckedChange = { wantEnable ->
                                    appNotificationsEnabled = wantEnable
                                    NotificationPreferences.setNotificationsEnabled(context, wantEnable)
                                    if (wantEnable) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !NotificationPreferences.hasNotificationPermission(context)
                                        ) {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        }
                                        ReminderScheduler.rescheduleAllEnabledReminders(context, activities)
                                    } else {
                                        ReminderScheduler.cancelAllScheduledReminders(context, activities)
                                    }
                                    refreshNotificationStatus()
                                },
                                modifier = Modifier.testTag("settings_app_notifications_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    when {
                                        !appNotificationsEnabled -> {
                                            Toast.makeText(
                                                context,
                                                lang.pick(
                                                    "Turn on App Notifications first",
                                                    "پہلے ایپ نوٹیفکیشنز آن کریں",
                                                    "पहले ऐप नोटिफिकेशन चालू करें"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !hasNotificationPermission -> {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        }
                                        !systemNotificationsAllowed || !notificationChannelEnabled -> {
                                            Toast.makeText(
                                                context,
                                                lang.pick(
                                                    "Enable notifications in Android Settings",
                                                    "اینڈرائیڈ سیٹنگز میں نوٹیفکیشن آن کریں",
                                                    "Android सेटिंग्स में नोटिफिकेशन चालू करें"
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            NotificationPreferences.openAppNotificationSettings(context)
                                        }
                                        else -> {
                                            val sent = ReminderScheduler.showTestNotification(context)
                                            if (sent) {
                                                Toast.makeText(
                                                    context,
                                                    lang.pick(
                                                        "Test notification sent",
                                                        "ٹیسٹ نوٹیفکیشن بھیج دیا گیا",
                                                        "टेस्ट नोटिफिकेशन भेज दिया गया"
                                                    ),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_test_notification_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lang.pick(
                                        "Test Alert",
                                        "ٹیسٹ الرٹ",
                                        "टेस्ट अलर्ट"
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    NotificationPreferences.openAppNotificationSettings(context)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_system_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lang.pick(
                                        "System Settings",
                                        "سسٹم سیٹنگز",
                                        "सिस्टम सेटिंग्स"
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Recycle Bin / Trash Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTrashSheet = true }
                        .testTag("settings_trash_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = strings.recycleBinTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (trashItems.isEmpty()) {
                                        strings.recycleBinSubtitleEmpty
                                    } else {
                                        lang.pick(
                                            "${trashItems.size} deleted items • Tap to restore or delete",
                                            "${trashItems.size} حذف شدہ آئٹمز • بحال کرنے کے لیے کھولیں",
                                            "${trashItems.size} हटाए गए आइटम • रीस्टोर करने के लिए खोलें"
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Trash",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.offlineStorageTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lang.pick(
                                    "Saved locally • ${activities.size} entries, $familiesCount families, $eventsCount events",
                                    "مقامی طور پر محفوظ • ${activities.size} اینٹریاں، $familiesCount خاندان، $eventsCount ایونٹس",
                                    "डिवाइस पर सेव • ${activities.size} एंट्रियाँ, $familiesCount परिवार, $eventsCount इवेंट्स"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.excelBackupTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (backupStatus.lastBackupMillis > 0L) {
                                        val d = formatDisplayDate(backupStatus.lastBackupMillis)
                                        val t = formatDisplayTime(backupStatus.lastBackupMillis)
                                        lang.pick(
                                            "Last backup: $d • $t",
                                            "آخری بیک اپ: $d • $t",
                                            "अंतिम बैकअप: $d • $t"
                                        )
                                    } else {
                                        lang.pick(
                                            "Export or restore Excel (.xlsx) backup including Events, Families & Dues Khata.",
                                            "ایونٹس، فیملیز اور ڈیوز کھاتہ سمیت ایکسل (.xlsx) بیک اپ محفوظ یا بحال کریں",
                                            "इवेंट्स, परिवार और बकाया खाता सहित एक्सेल (.xlsx) बैकअप सेव या रीस्टोर करें।"
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!backupStatus.statusMessage.isNullOrBlank()) {
                            Text(
                                text = backupStatus.statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onExportBackupClick,
                                enabled = !backupStatus.isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("local_backup_export_button")
                            ) {
                                if (backupStatus.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.backupButton)
                            }

                            OutlinedButton(
                                onClick = onImportBackupClick,
                                enabled = !backupStatus.isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("local_backup_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.restoreButton)
                            }
                        }
                    }
                }
            }

            item {
                CloudSyncBackupCard(
                    status = cloudSyncStatus,
                    onGoogleSignInClick = onGoogleSignInClick,
                    onCloudSignOutClick = onCloudSignOutClick,
                    onToggleAutoSync = onToggleAutoSync,
                    onCloudSyncNowClick = onCloudSyncNowClick,
                    onCloudBackupClick = onCloudBackupClick,
                    onCloudRestoreClick = onCloudRestoreClick,
                    onClearCloudDataClick = onClearCloudDataClick
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onManageCategoriesClick)
                        .testTag("manage_categories_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Category,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = strings.manageEventTypesTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = lang.pick(
                                        "$categoriesCount event types • Customize colors & icons",
                                        "$categoriesCount اقسام • رنگ اور آئیکن تبدیل کریں",
                                        "$categoriesCount श्रेणियाँ • रंग और आइकन बदलें"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open event types",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    text = "${strings.upcomingRemindersTitle} (${reminderItems.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (reminderItems.isEmpty()) {
                item {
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
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = lang.pick(
                                    "No active reminders or upcoming events yet",
                                    "ابھی کوئی فعال یاددہانی یا آنے والا ایونٹ نہیں ہے",
                                    "अभी कोई सक्रिय रिमाइंडर या आगामी इवेंट नहीं है"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(reminderItems, key = { it.id }) { item ->
                    val (catColor, catIcon) = catalog.resolveCategoryVisual(item.eventType)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onActivityClick(item) }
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
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (item.eventType.isNotBlank()) {
                                        CategoryBadge(
                                            label = localizedEventTypeLabel(item.eventType, lang),
                                            color = catColor,
                                            icon = catIcon
                                        )
                                    }
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = formatDisplayDate(item.eventDateMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = item.reminderEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            appNotificationsEnabled = true
                                            NotificationPreferences.setNotificationsEnabled(context, true)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !NotificationPreferences.hasNotificationPermission(context)
                                            ) {
                                                notificationPermissionLauncher.launch(
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                )
                                            }
                                            refreshNotificationStatus()
                                        }
                                        onToggleReminder(item, enable)
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DirectionPill(direction = item.parsedDirection)
                                if (item.reminderEnabled) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = formatReminderOffsetLabel(item.reminderMinutesBefore, lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val sent = ReminderScheduler.showImmediatePreviewNotification(
                                                    context,
                                                    item
                                                )
                                                if (!sent) {
                                                    if (!appNotificationsEnabled) {
                                                        Toast.makeText(
                                                            context,
                                                            lang.pick(
                                                                "Turn on App Notifications above first",
                                                                "پہلے اوپر ایپ نوٹیفکیشنز آن کریں",
                                                                "पहले ऊपर ऐप नोटिफिकेशन चालू करें"
                                                            ),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                        !NotificationPreferences.hasNotificationPermission(context)
                                                    ) {
                                                        notificationPermissionLauncher.launch(
                                                            Manifest.permission.POST_NOTIFICATIONS
                                                        )
                                                    } else {
                                                        NotificationPreferences.openAppNotificationSettings(context)
                                                    }
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = lang.pick("Test Alert", "ٹیسٹ الرٹ", "टेस्ट अलर्ट"),
                                                style = MaterialTheme.typography.labelSmall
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
