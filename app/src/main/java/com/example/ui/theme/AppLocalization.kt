package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val displayLabel: String) {
    ENGLISH("en", "English"),
    URDU("ur", "اردو")
}

data class AppStrings(
    val navEvents: String,
    val navFamilies: String,
    val navWorld: String,
    val navDues: String,
    val navSettings: String,
    val netBalanceLabel: String,
    val totalInLabel: String,
    val totalOutLabel: String,
    val familiesLabel: String,
    val entriesLabel: String,
    val remindersLabel: String,
    val fullEntry: String,
    val searchPlaceholder: String,
    val viewModeFamilies: String,
    val viewModeEvents: String,
    val viewModeAllEntries: String,
    val reset: String,
    val sortPrefix: String,
    val analyticsCharts: String,
    val dateFilter: String,
    val clearFilter: String,
    val appAppearance: String,
    val darkModeLabel: String,
    val lightModeLabel: String,
    val appLanguageTitle: String,
    val appLanguageSubtitle: String,
    val appLockTitle: String,
    val appLockEnabledSubtitle: String,
    val appLockDisabledSubtitle: String,
    val setPin: String,
    val changePin: String,
    val fingerprintUnlock: String,
    val lockNow: String,
    val recycleBinTitle: String,
    val recycleBinSubtitleEmpty: String,
    val offlineStorageTitle: String,
    val excelBackupTitle: String,
    val backupButton: String,
    val restoreButton: String,
    val manageEventTypesTitle: String,
    val upcomingRemindersTitle: String,
    val sharePdf: String,
    val shareText: String,
    val exportPdfReport: String,
    val saveAndNext: String,
    val voiceInputHint: String,
    val restoreAction: String,
    val deleteForever: String,
    val emptyTrash: String,
    val undoLabel: String
)

val EnglishStrings = AppStrings(
    navEvents = "Events",
    navFamilies = "Families",
    navWorld = "World",
    navDues = "Dues",
    navSettings = "Settings",
    netBalanceLabel = "Net Balance (In - Out)",
    totalInLabel = "Total In",
    totalOutLabel = "Total Out",
    familiesLabel = "Families",
    entriesLabel = "Entries",
    remindersLabel = "Reminders",
    fullEntry = "Full Entry",
    searchPlaceholder = "Search...",
    viewModeFamilies = "Families",
    viewModeEvents = "Events",
    viewModeAllEntries = "All Entries",
    reset = "Reset",
    sortPrefix = "Sort",
    analyticsCharts = "Charts",
    dateFilter = "Date Filter",
    clearFilter = "Clear",
    appAppearance = "App Appearance",
    darkModeLabel = "Dark Mode • Colorful Midnight",
    lightModeLabel = "Light Mode • Colorful Festive",
    appLanguageTitle = "App Language",
    appLanguageSubtitle = "Switch between English and Urdu (اردو)",
    appLockTitle = "App Lock (Optional)",
    appLockEnabledSubtitle = "Protected with PIN & Biometric lock",
    appLockDisabledSubtitle = "Off • Enable to lock app with PIN or Fingerprint",
    setPin = "Set PIN",
    changePin = "Change PIN",
    fingerprintUnlock = "Fingerprint / Biometric",
    lockNow = "Lock Now",
    recycleBinTitle = "Recycle Bin (Trash)",
    recycleBinSubtitleEmpty = "No deleted items • Kept for 30 days",
    offlineStorageTitle = "Offline Mobile Storage",
    excelBackupTitle = "Excel Backup & Restore",
    backupButton = "Backup",
    restoreButton = "Restore",
    manageEventTypesTitle = "Manage Event Types",
    upcomingRemindersTitle = "Upcoming Events & Reminders",
    sharePdf = "PDF",
    shareText = "Share",
    exportPdfReport = "Export PDF Report",
    saveAndNext = "Save & Add Next",
    voiceInputHint = "Voice input",
    restoreAction = "Restore",
    deleteForever = "Delete Forever",
    emptyTrash = "Empty Trash",
    undoLabel = "Undo"
)

val UrduStrings = AppStrings(
    navEvents = "ایونٹس",
    navFamilies = "فیملیز",
    navWorld = "ورلڈ",
    navDues = "ڈیوز",
    navSettings = "سیٹنگز",
    netBalanceLabel = "خالص بیلنس (آمدن - خرچ)",
    totalInLabel = "کل آمدن",
    totalOutLabel = "کل خرچ",
    familiesLabel = "خاندان",
    entriesLabel = "اینٹریاں",
    remindersLabel = "یاددہانی",
    fullEntry = "مکمل اینٹری",
    searchPlaceholder = "تلاش کریں...",
    viewModeFamilies = "فیملیز",
    viewModeEvents = "ایونٹس",
    viewModeAllEntries = "تمام اینٹریاں",
    reset = "ری سیٹ",
    sortPrefix = "ترتیب",
    analyticsCharts = "چارٹس",
    dateFilter = "تاریخ فلٹر",
    clearFilter = "صاف کریں",
    appAppearance = "ایپ کی شکل",
    darkModeLabel = "ڈارک موڈ • نائٹ تھیم",
    lightModeLabel = "لائٹ موڈ • برائٹ تھیم",
    appLanguageTitle = "ایپ کی زبان (Language)",
    appLanguageSubtitle = "اردو اور انگلش میں سے منتخب کریں",
    appLockTitle = "ایپ لاک (آپشنل)",
    appLockEnabledSubtitle = "پِن اور فنگرپرنٹ لاک فعال ہے",
    appLockDisabledSubtitle = "بند ہے • پِن یا فنگرپرنٹ سے ایپ محفوظ بنائیں",
    setPin = "پِن سیٹ کریں",
    changePin = "پِن تبدیل کریں",
    fingerprintUnlock = "فنگرپرنٹ / بائیومیٹرک",
    lockNow = "ابھی لاک کریں",
    recycleBinTitle = "ریسائیکل بن (Trash)",
    recycleBinSubtitleEmpty = "کوئی حذف شدہ چیز نہیں • 30 دن تک محفوظ",
    offlineStorageTitle = "آف لائن موبائل اسٹوریج",
    excelBackupTitle = "ایکسل بیک اپ اور بحالی",
    backupButton = "بیک اپ",
    restoreButton = "بحال کریں",
    manageEventTypesTitle = "ایونٹ کی اقسام",
    upcomingRemindersTitle = "آنے والے ایونٹس اور یاددہانی",
    sharePdf = "پی ڈی ایف",
    shareText = "شیئر",
    exportPdfReport = "PDF رپورٹ شیئر کریں",
    saveAndNext = "محفوظ اور اگلی اینٹری",
    voiceInputHint = "آواز سے لکھیں",
    restoreAction = "بحال کریں",
    deleteForever = "ہمیشہ حذف کریں",
    emptyTrash = "ٹراش خالی کریں",
    undoLabel = "واپس لائیں"
)

fun stringsForLanguage(language: AppLanguage): AppStrings {
    return when (language) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.URDU -> UrduStrings
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }

object AppLanguagePreferences {
    private const val PREFS_NAME = "life_line_theme_prefs"
    private const val KEY_LANGUAGE = "app_language_code"

    fun getLanguage(context: Context): AppLanguage {
        val code = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)
        return AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.ENGLISH
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.code)
            .apply()
    }
}
