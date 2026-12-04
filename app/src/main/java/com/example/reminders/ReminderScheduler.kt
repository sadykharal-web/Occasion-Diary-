package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.data.ActivityRecord
import java.text.NumberFormat
import java.util.Locale

object ReminderScheduler {

    fun scheduleReminder(context: Context, record: ActivityRecord) {
        if (!NotificationPreferences.isNotificationsEnabled(context) ||
            !record.reminderEnabled ||
            record.reminderAtMillis <= System.currentTimeMillis()
        ) {
            cancelReminder(context, record.id)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = buildReminderIntent(context, record)
        val pending = PendingIntent.getBroadcast(
            context,
            record.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            record.reminderAtMillis,
            pending
        )
    }

    fun cancelReminder(context: Context, activityId: String) {
        if (activityId.isBlank()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            activityId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    fun rescheduleAllEnabledReminders(context: Context, records: List<ActivityRecord>) {
        if (!NotificationPreferences.isNotificationsEnabled(context)) {
            cancelAllScheduledReminders(context, records)
            return
        }
        records.forEach { record ->
            scheduleReminder(context, record)
        }
    }

    fun cancelAllScheduledReminders(context: Context, records: List<ActivityRecord>) {
        records.forEach { record ->
            cancelReminder(context, record.id)
        }
    }

    fun showImmediatePreviewNotification(context: Context, record: ActivityRecord): Boolean {
        if (!NotificationPreferences.isEffectivelyEnabled(context)) {
            return false
        }
        val intent = buildReminderIntent(context, record)
        ReminderReceiver().onReceive(context, intent)
        return true
    }

    fun showTestNotification(context: Context): Boolean {
        if (!NotificationPreferences.isEffectivelyEnabled(context)) {
            return false
        }
        val lang = com.example.ui.theme.AppLanguagePreferences.getLanguage(context)
        val title = lang.pick(
            "App Notifications Active",
            "ایپ نوٹیفکیشنز فعال ہیں",
            "ऐप नोटिफिकेशन सक्रिय हैं"
        )
        val body = lang.pick(
            "Family Events alerts and scheduled reminders are turned on.",
            "فیملی ایونٹس الرٹس اور مقررہ یاددہانیاں آن ہیں۔",
            "फैमिली इवेंट्स अलर्ट और निर्धारित रिमाइंडर चालू हैं।"
        )
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ACTIVITY_ID, "app_test_notification")
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
        }
        ReminderReceiver().onReceive(context, intent)
        return true
    }

    private fun buildReminderIntent(context: Context, record: ActivityRecord): Intent {
        val lang = com.example.ui.theme.AppLanguagePreferences.getLanguage(context)
        val strings = com.example.ui.theme.stringsForLanguage(lang)
        val formattedTotal = NumberFormat.getNumberInstance(Locale.US).format(record.totalAmount)
        val eventLabel = com.example.ui.theme.localizedEventTypeLabel(record.eventType, lang)
        val dirLabel = com.example.ui.theme.localizedDirectionLabel(record.parsedDirection, lang, short = true)
        val title = "$eventLabel: ${record.name}" +
            if (record.familyId.isNotBlank()) " (FN ${record.familyId})" else ""
        val details = buildList {
            if (record.eventDetail.isNotBlank()) {
                add("${lang.pick("Event Name", "تقریب کا نام", "इवेंट का नाम")}: ${record.eventDetail}")
            }
            if (record.address.isNotBlank()) {
                add("${lang.pick("Address", "پتہ", "पता")}: ${record.address}")
            }
            add("$dirLabel • ${strings.amountLabel}: $formattedTotal")
            if (record.homeItems.isNotBlank()) add(record.homeItems)
        }.joinToString("\n")

        return Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_ACTIVITY_ID, record.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, details)
        }
    }
}

object CalendarIntentHelper {
    fun buildInsertCalendarIntent(
        record: ActivityRecord,
        language: com.example.ui.theme.AppLanguage = com.example.ui.theme.AppLanguage.ENGLISH
    ): Intent {
        val strings = com.example.ui.theme.stringsForLanguage(language)
        val formattedTotal = NumberFormat.getNumberInstance(Locale.US).format(record.totalAmount)
        val eventLabel = com.example.ui.theme.localizedEventTypeLabel(record.eventType, language)
        val title = "$eventLabel - ${record.name}" +
            if (record.familyId.isNotBlank()) " (FN ${record.familyId})" else ""
        val description = buildString {
            if (record.familyId.isNotBlank()) appendLine("FN: ${record.familyId}")
            if (record.fatherName.isNotBlank()) appendLine("${strings.fatherPrefix} ${record.fatherName}")
            if (record.address.isNotBlank()) {
                appendLine("${language.pick("Address", "پتہ", "पता")}: ${record.address}")
            }
            if (record.eventDetail.isNotBlank()) {
                appendLine("${language.pick("Event Name", "تقریب کا نام", "इवेंट का नाम")}: ${record.eventDetail}")
            }
            appendLine("${language.pick("Type", "قسم", "प्रकार")}: ${com.example.ui.theme.localizedDirectionLabel(record.parsedDirection, language)}")
            if (record.homeItems.isNotBlank()) appendLine("${strings.giftsLabel}: ${record.homeItems}")
            appendLine("${strings.amountLabel}: $formattedTotal")
        }.trim()

        val beginMillis = record.eventDateMillis
        val endMillis = beginMillis + 60 * 60 * 1000L

        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            if (record.address.isNotBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, record.address)
            }
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        }
    }
}
