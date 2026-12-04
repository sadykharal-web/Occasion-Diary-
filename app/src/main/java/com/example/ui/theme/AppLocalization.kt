package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.ActivityDirection

enum class AppLanguage(val code: String, val displayLabel: String) {
    ENGLISH("en", "English"),
    URDU("ur", "اردو"),
    HINDI("hi", "हिन्दी");

    fun pick(en: String, ur: String, hi: String): String = when (this) {
        ENGLISH -> en
        URDU -> ur
        HINDI -> hi
    }
}

data class AppStrings(
    val navEvents: String,
    val navFamilies: String,
    val navNotes: String,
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
    val neondraLabel: String,
    val cashLabel: String,
    val haarLabel: String,
    val salamiLabel: String,
    val giftsLabel: String,
    val homeGiftLabel: String,
    val fatherPrefix: String,
    val totalAmountLabel: String,
    val newEntryLabel: String,
    val amountLabel: String,
    val netLabel: String,
    val inShortLabel: String,
    val outShortLabel: String,
    val directionInLabel: String,
    val directionOutLabel: String,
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
    val undoLabel: String,
    val saveLabel: String,
    val cancelLabel: String,
    val closeLabel: String,
    val deleteLabel: String
)

val EnglishStrings = AppStrings(
    navEvents = "Events",
    navFamilies = "Families",
    navNotes = "Notes",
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
    neondraLabel = "Neondra",
    cashLabel = "Cash",
    haarLabel = "Haar",
    salamiLabel = "Salami",
    giftsLabel = "Gifts",
    homeGiftLabel = "Home Gifts",
    fatherPrefix = "S/O:",
    totalAmountLabel = "Total Amount",
    newEntryLabel = "New Entry",
    amountLabel = "Amount",
    netLabel = "Net",
    inShortLabel = "In",
    outShortLabel = "Out",
    directionInLabel = "In (Received)",
    directionOutLabel = "Out (Given)",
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
    appLanguageSubtitle = "Choose English or Urdu (اردو)",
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
    undoLabel = "Undo",
    saveLabel = "Save",
    cancelLabel = "Cancel",
    closeLabel = "Close",
    deleteLabel = "Delete"
)

val UrduStrings = AppStrings(
    navEvents = "ایونٹس",
    navFamilies = "فیملیز",
    navNotes = "نوٹس",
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
    neondraLabel = "نیوندرا",
    cashLabel = "نقد",
    haarLabel = "ہار",
    salamiLabel = "سلامی",
    giftsLabel = "تحائف",
    homeGiftLabel = "ہوم گفٹ",
    fatherPrefix = "ولد:",
    totalAmountLabel = "کل رقم",
    newEntryLabel = "نئی اینٹری",
    amountLabel = "رقم",
    netLabel = "خالص",
    inShortLabel = "آمدن",
    outShortLabel = "خرچ",
    directionInLabel = "آمدن (وصول)",
    directionOutLabel = "خرچ (دیا)",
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
    appLanguageSubtitle = "انگلش یا اردو زبان منتخب کریں",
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
    undoLabel = "واپس لائیں",
    saveLabel = "محفوظ کریں",
    cancelLabel = "منسوخ",
    closeLabel = "بند کریں",
    deleteLabel = "حذف کریں"
)

val HindiStrings = AppStrings(
    navEvents = "इवेंट्स",
    navFamilies = "परिवार",
    navNotes = "नोट्स",
    navWorld = "वर्ल्ड",
    navDues = "बकाया",
    navSettings = "सेटिंग्स",
    netBalanceLabel = "शुद्ध बैलेंस (आवक - जावक)",
    totalInLabel = "कुल आवक",
    totalOutLabel = "कुल जावक",
    familiesLabel = "परिवार",
    entriesLabel = "एंट्रियाँ",
    remindersLabel = "रिमाइंडर",
    fullEntry = "पूरी एंट्री",
    neondraLabel = "न्योंदरा",
    cashLabel = "नकद",
    haarLabel = "हार",
    salamiLabel = "सलामी",
    giftsLabel = "तोहफे",
    homeGiftLabel = "होम गिफ्ट",
    fatherPrefix = "पिता:",
    totalAmountLabel = "कुल राशि",
    newEntryLabel = "नई एंट्री",
    amountLabel = "राशि",
    netLabel = "शुद्ध",
    inShortLabel = "आवक",
    outShortLabel = "जावक",
    directionInLabel = "आवक (प्राप्त)",
    directionOutLabel = "जावक (दिया)",
    searchPlaceholder = "खोजें...",
    viewModeFamilies = "परिवार",
    viewModeEvents = "इवेंट्स",
    viewModeAllEntries = "सभी एंट्रियाँ",
    reset = "रीसेट",
    sortPrefix = "क्रम",
    analyticsCharts = "चार्ट्स",
    dateFilter = "तारीख फ़िल्टर",
    clearFilter = "साफ़ करें",
    appAppearance = "ऐप का रूप",
    darkModeLabel = "डार्क मोड • नाइट थीम",
    lightModeLabel = "लाइट मोड • ब्राइट थीम",
    appLanguageTitle = "ऐप की भाषा (Language)",
    appLanguageSubtitle = "अंग्रेज़ी, उर्दू या हिन्दी भाषा चुनें",
    appLockTitle = "ऐप लॉक (वैकल्पिक)",
    appLockEnabledSubtitle = "पिन और बायोमेट्रिक लॉक सक्रिय है",
    appLockDisabledSubtitle = "बंद है • पिन या फिंगरप्रिंट से ऐप सुरक्षित करें",
    setPin = "पिन सेट करें",
    changePin = "पिन बदलें",
    fingerprintUnlock = "फिंगरप्रिंट / बायोमेट्रिक",
    lockNow = "अभी लॉक करें",
    recycleBinTitle = "रीसायकल बिन (Trash)",
    recycleBinSubtitleEmpty = "कोई हटाया गया आइटम नहीं • 30 दिन तक सुरक्षित",
    offlineStorageTitle = "ऑफ़लाइन मोबाइल स्टोरेज",
    excelBackupTitle = "एक्सेल बैकअप और रीस्टोर",
    backupButton = "बैकअप",
    restoreButton = "रीस्टोर",
    manageEventTypesTitle = "इवेंट श्रेणियाँ",
    upcomingRemindersTitle = "आगामी इवेंट्स और रिमाइंडर",
    sharePdf = "पीडीएफ",
    shareText = "शेयर",
    exportPdfReport = "PDF रिपोर्ट शेयर करें",
    saveAndNext = "सेव और अगली एंट्री",
    voiceInputHint = "बोलकर लिखें",
    restoreAction = "रीस्टोर करें",
    deleteForever = "हमेशा हटाएँ",
    emptyTrash = "ट्रैश खाली करें",
    undoLabel = "वापस लाएँ",
    saveLabel = "सेव करें",
    cancelLabel = "रद्द करें",
    closeLabel = "बंद करें",
    deleteLabel = "हटाएँ"
)

fun stringsForLanguage(language: AppLanguage): AppStrings {
    return when (language) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.URDU -> UrduStrings
        AppLanguage.HINDI -> HindiStrings
    }
}

fun localizedEventTypeLabel(rawType: String, language: AppLanguage): String {
    val clean = rawType.trim()
    if (clean.isEmpty()) return rawType
    return when (clean.lowercase()) {
        "شادی", "wedding", "shadi", "शादी" -> language.pick("Wedding", "شادی", "शादी")
        "نکاح", "nikah", "निकाह" -> language.pick("Nikah", "نکاح", "निकाह")
        "عقیقہ", "aqiqah", "अक़ीक़ा", "अकीका" -> language.pick("Aqiqah", "عقیقہ", "अक़ीक़ा")
        "سالگرہ", "birthday", "जन्मदिन" -> language.pick("Birthday", "سالگرہ", "जन्मदिन")
        "ولیمہ", "walima", "वलीमा" -> language.pick("Walima", "ولیمہ", "वलीमा")
        "نیوندرا", "neondra", "न्योंदरा" -> language.pick("Neondra", "نیوندرا", "न्योंदरा")
        "دعوت / تقریب", "gathering", "feast / event", "दावत / समारोह" ->
            language.pick("Feast / Event", "دعوت / تقریب", "दावत / समारोह")
        "تعزیت / فوتگی", "condolence", "शोक / ताज़ियत" ->
            language.pick("Condolence", "تعزیت / فوتگی", "शोक / ताज़ियत")
        "میٹنگ", "meeting", "मीटिंग" -> language.pick("Meeting", "میٹنگ", "मीटिंग")
        "ذاتی", "personal", "निजी" -> language.pick("Personal", "ذاتی", "निजी")
        else -> rawType
    }
}

fun localizedDirectionLabel(
    direction: ActivityDirection,
    language: AppLanguage,
    short: Boolean = false
): String {
    val strings = stringsForLanguage(language)
    return when (direction) {
        ActivityDirection.IN -> if (short) strings.inShortLabel else strings.directionInLabel
        ActivityDirection.OUT -> if (short) strings.outShortLabel else strings.directionOutLabel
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
        return when (code) {
            AppLanguage.URDU.code -> AppLanguage.URDU
            else -> AppLanguage.ENGLISH
        }
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        val safeLanguage = if (language == AppLanguage.HINDI) AppLanguage.ENGLISH else language
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, safeLanguage.code)
            .apply()
    }
}
