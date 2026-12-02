package com.example.cloud

import com.example.data.ActivityCategory
import com.example.data.ActivityDirection
import com.example.data.ActivityIdentityMatcher
import com.example.data.ActivityRecord
import com.example.data.DueAccount
import com.example.data.DueTransaction
import com.example.data.DueTransactionType
import com.example.data.DuesIdentityMatcher
import com.example.data.EventEntry
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.data.NoteCategory
import com.example.data.NoteColorTone
import com.example.data.NoteItem
import com.example.data.NotesStorage
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CloudBundle(
    val families: List<FamilyProfile> = emptyList(),
    val categories: List<ActivityCategory> = emptyList(),
    val activities: List<ActivityRecord> = emptyList(),
    val events: List<EventEntry> = emptyList(),
    val dueAccounts: List<DueAccount> = emptyList(),
    val dueTransactions: List<DueTransaction> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val existingFamilyIds: Set<String> = emptySet(),
    val existingCategoryIds: Set<String> = emptySet(),
    val existingActivityIds: Set<String> = emptySet(),
    val existingEventIds: Set<String> = emptySet(),
    val existingDueAccountIds: Set<String> = emptySet(),
    val existingDueTransactionIds: Set<String> = emptySet(),
    val existingNoteIds: Set<String> = emptySet()
)

data class CloudSyncDiff(
    val familiesToPush: List<FamilyProfile>,
    val categoriesToPush: List<ActivityCategory>,
    val activitiesToPush: List<ActivityRecord>,
    val eventsToPush: List<EventEntry>,
    val familiesToPull: List<FamilyProfile>,
    val categoriesToPull: List<ActivityCategory>,
    val activitiesToPull: List<ActivityRecord>,
    val eventsToPull: List<EventEntry>,
    val dueAccountsToPush: List<DueAccount> = emptyList(),
    val dueTransactionsToPush: List<DueTransaction> = emptyList(),
    val dueAccountsToPull: List<DueAccount> = emptyList(),
    val dueTransactionsToPull: List<DueTransaction> = emptyList(),
    val notesToPush: List<NoteItem> = emptyList(),
    val notesToPull: List<NoteItem> = emptyList(),
    val localFamilyIdRemaps: Map<String, String> = emptyMap(),
    val localCategoryIdRemaps: Map<String, String> = emptyMap(),
    val localActivityIdRemaps: Map<String, String> = emptyMap(),
    val localEventIdRemaps: Map<String, String> = emptyMap(),
    val localDueAccountIdRemaps: Map<String, String> = emptyMap(),
    val localDueTransactionIdRemaps: Map<String, String> = emptyMap(),
    val localNoteIdRemaps: Map<String, String> = emptyMap(),
    val cloudFamilyIdsToDelete: List<String> = emptyList(),
    val cloudCategoryIdsToDelete: List<String> = emptyList(),
    val cloudDueAccountIdsToDelete: List<String> = emptyList(),
    val cloudDueTransactionIdsToDelete: List<String> = emptyList(),
    val cloudNoteIdsToDelete: List<String> = emptyList()
) {
    val pushedCount: Int
        get() = familiesToPush.size +
            categoriesToPush.size +
            activitiesToPush.size +
            eventsToPush.size +
            dueAccountsToPush.size +
            dueTransactionsToPush.size +
            notesToPush.size

    val pulledCount: Int
        get() = familiesToPull.size +
            categoriesToPull.size +
            activitiesToPull.size +
            eventsToPull.size +
            dueAccountsToPull.size +
            dueTransactionsToPull.size +
            notesToPull.size

    val hasCloudDeletes: Boolean
        get() = cloudFamilyIdsToDelete.isNotEmpty() ||
            cloudCategoryIdsToDelete.isNotEmpty() ||
            cloudDueAccountIdsToDelete.isNotEmpty() ||
            cloudDueTransactionIdsToDelete.isNotEmpty() ||
            cloudNoteIdsToDelete.isNotEmpty()

    val hasLocalRemaps: Boolean
        get() = localFamilyIdRemaps.isNotEmpty() ||
            localCategoryIdRemaps.isNotEmpty() ||
            localActivityIdRemaps.isNotEmpty() ||
            localEventIdRemaps.isNotEmpty() ||
            localDueAccountIdRemaps.isNotEmpty() ||
            localDueTransactionIdRemaps.isNotEmpty() ||
            localNoteIdRemaps.isNotEmpty()

    val hasDuesPullOrRemap: Boolean
        get() = dueAccountsToPull.isNotEmpty() ||
            dueTransactionsToPull.isNotEmpty() ||
            localDueAccountIdRemaps.isNotEmpty() ||
            localDueTransactionIdRemaps.isNotEmpty()

    val hasNotesPullOrRemap: Boolean
        get() = notesToPull.isNotEmpty() || localNoteIdRemaps.isNotEmpty()

    val hasLedgerPullOrRemap: Boolean
        get() = familiesToPull.isNotEmpty() ||
            categoriesToPull.isNotEmpty() ||
            activitiesToPull.isNotEmpty() ||
            eventsToPull.isNotEmpty() ||
            localFamilyIdRemaps.isNotEmpty() ||
            localCategoryIdRemaps.isNotEmpty() ||
            localActivityIdRemaps.isNotEmpty() ||
            localEventIdRemaps.isNotEmpty()
}

data class CloudBackupPlan(
    val families: List<FamilyProfile>,
    val categories: List<ActivityCategory>,
    val activities: List<ActivityRecord>,
    val events: List<EventEntry>,
    val dueAccounts: List<DueAccount> = emptyList(),
    val dueTransactions: List<DueTransaction> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val duplicateCloudFamilyIdsToDelete: List<String>,
    val duplicateCloudCategoryIdsToDelete: List<String>,
    val duplicateCloudDueAccountIdsToDelete: List<String> = emptyList(),
    val duplicateCloudDueTransactionIdsToDelete: List<String> = emptyList(),
    val duplicateCloudNoteIdsToDelete: List<String> = emptyList()
)

object CloudSyncMappers {
    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    private val HEX_COLOR_REGEX = Regex("^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$")

    fun toFirestoreDocId(rawId: String): String {
        val trimmed = rawId.trim()
        if (trimmed.matches(VALID_ID_REGEX)) {
            return trimmed
        }
        if (trimmed.isEmpty()) {
            return UUID.randomUUID().toString()
        }
        return UUID.nameUUIDFromBytes(trimmed.toByteArray(Charsets.UTF_8)).toString()
    }

    fun familyToCreateMap(family: FamilyProfile, uid: String): Map<String, Any> {
        val mutable = familyToMutableMap(family)
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun familyToUpdateMap(family: FamilyProfile): Map<String, Any> {
        val mutable = familyToMutableMap(family)
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun familyToMutableMap(family: FamilyProfile): MutableMap<String, Any> {
        val cleanName = family.name.trim().take(100).ifEmpty { "Unknown Family" }
        val cleanFn = family.familyId.trim().take(40).ifEmpty { toFirestoreDocId(family.id).take(12) }
        val cleanFather = family.fatherName.trim().take(100)
        val cleanAddress = family.address.trim().take(200)
        val cleanPhone = family.phone?.trim()?.take(30)?.takeIf { it.isNotEmpty() }

        val map = mutableMapOf<String, Any>(
            "familyId" to cleanFn,
            "name" to cleanName,
            "fatherName" to cleanFather,
            "address" to cleanAddress,
            "createdAtMillis" to family.createdAtMillis.coerceAtLeast(0L),
            "updatedAtMillis" to family.updatedAtMillis.coerceAtLeast(0L)
        )
        if (cleanPhone != null) {
            map["phone"] = cleanPhone
        }
        return map
    }

    fun categoryToCreateMap(category: ActivityCategory, uid: String): Map<String, Any> {
        val mutable = categoryToMutableMap(category)
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun categoryToUpdateMap(category: ActivityCategory): Map<String, Any> {
        val mutable = categoryToMutableMap(category)
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun categoryToMutableMap(category: ActivityCategory): MutableMap<String, Any> {
        val cleanName = category.name.trim().take(80).ifEmpty { "Event" }
        val cleanColor = category.colorHex.trim().take(9).takeIf { it.matches(HEX_COLOR_REGEX) } ?: "#0F5C4D"
        val cleanIcon = category.iconKey.trim().take(40).ifEmpty { "event" }
        return mutableMapOf(
            "name" to cleanName,
            "colorHex" to cleanColor,
            "iconKey" to cleanIcon,
            "createdAtMillis" to category.createdAtMillis.coerceAtLeast(0L),
            "updatedAtMillis" to category.updatedAtMillis.coerceAtLeast(0L)
        )
    }

    fun activityToCreateMap(record: ActivityRecord, uid: String): Map<String, Any> {
        val mutable = activityToMutableMap(record)
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun activityToUpdateMap(record: ActivityRecord): Map<String, Any> {
        val mutable = activityToMutableMap(record)
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun activityToMutableMap(record: ActivityRecord): MutableMap<String, Any> {
        val cleanName = record.name.trim().take(100).ifEmpty { "Unknown" }
        val cleanFamilyDocId = record.familyDocId?.trim()?.take(128)?.takeIf { it.isNotEmpty() }
            ?.let(::toFirestoreDocId)
        val cleanDirection = ActivityDirection.fromWire(record.direction).wireValue
        val safeReminderEnabled = record.reminderEnabled
        val safeReminderAt = if (safeReminderEnabled) record.reminderAtMillis.coerceAtLeast(0L) else 0L
        val safeReminderMinutes = if (safeReminderEnabled) record.reminderMinutesBefore.coerceIn(0L, 10080L) else 0L

        val map = mutableMapOf<String, Any>(
            "familyId" to record.familyId.trim().take(40),
            "name" to cleanName,
            "fatherName" to record.fatherName.trim().take(100),
            "address" to record.address.trim().take(200),
            "eventType" to record.eventType.trim().take(80).ifEmpty { "شادی" },
            "eventDetail" to record.eventDetail.trim().take(250),
            "eventDateMillis" to record.eventDateMillis.coerceAtLeast(0L),
            "direction" to cleanDirection,
            "homeItems" to record.homeItems.trim().take(1000),
            "cashAmount" to record.cashAmount.coerceIn(0L, 1_000_000_000L),
            "haarAmount" to record.haarAmount.coerceIn(0L, 1_000_000_000L),
            "salamiAmount" to record.salamiAmount.coerceIn(0L, 1_000_000_000L),
            "neondraAmount" to record.neondraAmount.coerceIn(0L, 1_000_000_000L),
            "reminderEnabled" to safeReminderEnabled,
            "reminderAtMillis" to safeReminderAt,
            "reminderMinutesBefore" to safeReminderMinutes,
            "calendarSynced" to record.calendarSynced,
            "createdAtMillis" to record.createdAtMillis.coerceAtLeast(0L),
            "updatedAtMillis" to record.updatedAtMillis.coerceAtLeast(0L)
        )
        if (cleanFamilyDocId != null) {
            map["familyDocId"] = cleanFamilyDocId
        }
        return map
    }

    fun eventToCreateMap(entry: EventEntry, uid: String): Map<String, Any> {
        val mutable = eventToMutableMap(entry)
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun eventToUpdateMap(entry: EventEntry): Map<String, Any> {
        val mutable = eventToMutableMap(entry)
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun eventToMutableMap(entry: EventEntry): MutableMap<String, Any> {
        val cleanTitle = entry.title.trim().take(120).ifEmpty { "Event" }
        val cleanFamilyDocId = entry.familyDocId?.trim()?.take(128)?.takeIf { it.isNotEmpty() }
            ?.let(::toFirestoreDocId)
        val map = mutableMapOf<String, Any>(
            "title" to cleanTitle,
            "description" to entry.description.trim().take(1000),
            "eventDateMillis" to entry.eventDateMillis.coerceAtLeast(0L),
            "category" to entry.category.trim().take(80),
            "location" to entry.location.trim().take(200),
            "familyName" to entry.familyName.trim().take(100),
            "createdAtMillis" to entry.createdAtMillis.coerceAtLeast(0L),
            "updatedAtMillis" to entry.updatedAtMillis.coerceAtLeast(0L)
        )
        if (cleanFamilyDocId != null) {
            map["familyDocId"] = cleanFamilyDocId
        }
        return map
    }

    fun dueAccountToCreateMap(account: DueAccount, uid: String): Map<String, Any> {
        val mutable = dueAccountToMutableMap(account)
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun dueAccountToUpdateMap(account: DueAccount): Map<String, Any> {
        val mutable = dueAccountToMutableMap(account)
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun dueAccountToMutableMap(account: DueAccount): MutableMap<String, Any> {
        return mutableMapOf(
            "name" to account.name.trim().take(100).ifEmpty { "Account" },
            "phone" to account.phone.trim().take(30),
            "note" to account.note.trim().take(300),
            "createdAtMillis" to account.createdAtMillis.coerceAtLeast(0L),
            "updatedAtMillis" to account.updatedAtMillis.coerceAtLeast(0L)
        )
    }

    fun dueTransactionToCreateMap(tx: DueTransaction, uid: String): Map<String, Any> {
        val mutable = dueTransactionToMutableMap(tx)
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun dueTransactionToUpdateMap(tx: DueTransaction): Map<String, Any> {
        val mutable = dueTransactionToMutableMap(tx)
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun dueTransactionToMutableMap(tx: DueTransaction): MutableMap<String, Any> {
        return mutableMapOf(
            "accountId" to toFirestoreDocId(tx.accountId),
            "type" to tx.type.wireValue,
            "amount" to tx.amount.coerceIn(1L, 1_000_000_000L),
            "note" to tx.note.trim().take(500),
            "dateMillis" to tx.dateMillis.coerceAtLeast(0L),
            "createdAtMillis" to tx.createdAtMillis.coerceAtLeast(0L),
            "updatedAtMillis" to tx.updatedAtMillis.coerceAtLeast(0L)
        )
    }

    fun noteToCreateMap(note: NoteItem, uid: String): Map<String, Any> {
        val mutable = noteToMutableMap(note)
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun noteToUpdateMap(note: NoteItem): Map<String, Any> {
        val mutable = noteToMutableMap(note)
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun noteToMutableMap(note: NoteItem): MutableMap<String, Any> {
        val serializedChecklist = NotesStorage.checklistToJsonString(note.checklist).let { json ->
            if (json.length <= 40_000) json else "[]"
        }
        return mutableMapOf(
            "title" to note.title.trim().take(200),
            "content" to note.content.trimEnd().take(40_000),
            "checklistJson" to serializedChecklist,
            "isChecklistMode" to note.isChecklistMode,
            "isPinned" to note.isPinned,
            "isArchived" to note.isArchived,
            "colorTone" to note.colorTone.wireValue,
            "category" to note.category.wireValue,
            "createdAtMillis" to note.createdAtMillis.coerceAtLeast(0L),
            "updatedAtMillis" to note.updatedAtMillis.coerceAtLeast(0L)
        )
    }

    fun DocumentSnapshot.toFamilyProfileOrNull(): FamilyProfile? {
        val name = getString("name")?.trim().orEmpty()
        if (name.isEmpty()) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = getLong("createdAtMillis") ?: createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = getLong("updatedAtMillis") ?: updatedTs?.toDate()?.time ?: createdMs
        return FamilyProfile(
            id = id,
            userId = getString("userId").orEmpty(),
            familyId = getString("familyId").orEmpty(),
            name = name,
            fatherName = getString("fatherName").orEmpty(),
            address = getString("address").orEmpty(),
            phone = getString("phone")?.takeIf { it.isNotBlank() },
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    fun DocumentSnapshot.toActivityCategoryOrNull(): ActivityCategory? {
        val name = getString("name")?.trim().orEmpty()
        if (name.isEmpty()) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = getLong("createdAtMillis") ?: createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = getLong("updatedAtMillis") ?: updatedTs?.toDate()?.time ?: createdMs
        return ActivityCategory(
            id = id,
            userId = getString("userId").orEmpty(),
            name = name,
            colorHex = getString("colorHex")?.ifBlank { "#0F5C4D" } ?: "#0F5C4D",
            iconKey = getString("iconKey")?.ifBlank { "event" } ?: "event",
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    fun DocumentSnapshot.toActivityRecordOrNull(): ActivityRecord? {
        val name = getString("name")?.trim().orEmpty()
        if (name.isEmpty()) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = getLong("createdAtMillis") ?: createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = getLong("updatedAtMillis") ?: updatedTs?.toDate()?.time ?: createdMs
        return ActivityRecord(
            id = id,
            userId = getString("userId").orEmpty(),
            familyDocId = getString("familyDocId")?.takeIf { it.isNotBlank() },
            familyId = getString("familyId").orEmpty(),
            name = name,
            fatherName = getString("fatherName").orEmpty(),
            address = getString("address").orEmpty(),
            eventType = getString("eventType")?.ifBlank { "شادی" } ?: "شادی",
            eventDetail = getString("eventDetail").orEmpty(),
            eventDateMillis = (get("eventDateMillis") as? Number)?.toLong() ?: createdMs,
            direction = ActivityDirection.fromWire(getString("direction")).wireValue,
            homeItems = getString("homeItems").orEmpty(),
            cashAmount = ((get("cashAmount") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            haarAmount = ((get("haarAmount") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            salamiAmount = ((get("salamiAmount") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            neondraAmount = ((get("neondraAmount") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            reminderEnabled = getBoolean("reminderEnabled") ?: false,
            reminderAtMillis = ((get("reminderAtMillis") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            reminderMinutesBefore = ((get("reminderMinutesBefore") as? Number)?.toLong() ?: 0L).coerceIn(0L, 10080L),
            calendarSynced = getBoolean("calendarSynced") ?: false,
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    fun DocumentSnapshot.toEventEntryOrNull(): EventEntry? {
        val title = getString("title")?.trim().orEmpty()
        if (title.isEmpty()) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = getLong("createdAtMillis") ?: createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = getLong("updatedAtMillis") ?: updatedTs?.toDate()?.time ?: createdMs
        return EventEntry(
            id = id,
            userId = getString("userId").orEmpty(),
            title = title,
            description = getString("description").orEmpty(),
            eventDateMillis = (get("eventDateMillis") as? Number)?.toLong() ?: createdMs,
            category = getString("category")?.ifBlank { "شادی" } ?: "شادی",
            location = getString("location").orEmpty(),
            familyDocId = getString("familyDocId")?.takeIf { it.isNotBlank() },
            familyName = getString("familyName").orEmpty(),
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    fun DocumentSnapshot.toDueAccountOrNull(): DueAccount? {
        val name = getString("name")?.trim().orEmpty()
        if (name.isEmpty()) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = getLong("createdAtMillis") ?: createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = getLong("updatedAtMillis") ?: updatedTs?.toDate()?.time ?: createdMs
        return DueAccount(
            id = id,
            userId = getString("userId").orEmpty(),
            name = name,
            phone = getString("phone").orEmpty(),
            note = getString("note").orEmpty(),
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    fun DocumentSnapshot.toDueTransactionOrNull(): DueTransaction? {
        val accountId = getString("accountId")?.trim().orEmpty()
        val amount = ((get("amount") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        if (accountId.isEmpty() || amount <= 0L) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = getLong("createdAtMillis") ?: createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = getLong("updatedAtMillis") ?: updatedTs?.toDate()?.time ?: createdMs
        val dateMs = (get("dateMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: createdMs
        return DueTransaction(
            id = id,
            userId = getString("userId").orEmpty(),
            accountId = accountId,
            type = DueTransactionType.fromWire(getString("type")),
            amount = amount,
            note = getString("note").orEmpty(),
            dateMillis = dateMs,
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    fun DocumentSnapshot.toNoteItemOrNull(): NoteItem? {
        val title = getString("title").orEmpty()
        val content = getString("content").orEmpty()
        val checklistJson = getString("checklistJson").orEmpty()
        val checklist = NotesStorage.checklistFromJsonString(checklistJson)
        if (title.isBlank() && content.isBlank() && checklist.isEmpty()) return null
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = getLong("createdAtMillis") ?: createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = getLong("updatedAtMillis") ?: updatedTs?.toDate()?.time ?: createdMs
        return NoteItem(
            id = id,
            userId = getString("userId").orEmpty(),
            title = title,
            content = content,
            checklist = checklist,
            isChecklistMode = getBoolean("isChecklistMode") ?: checklist.isNotEmpty(),
            isPinned = getBoolean("isPinned") ?: false,
            isArchived = getBoolean("isArchived") ?: false,
            colorTone = NoteColorTone.fromWire(getString("colorTone")),
            category = NoteCategory.fromWire(getString("category")),
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    fun activitySemanticSignature(act: ActivityRecord): String {
        return ActivityIdentityMatcher.saveTimestampSignature(act)
            ?: ActivityIdentityMatcher.contentSignature(act)
    }

    fun eventSemanticSignature(evt: EventEntry): String {
        val dayFmt = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH)
        return listOf(
            FamilyIdentityMatcher.normalizeField(evt.title),
            dayFmt.format(Date(evt.eventDateMillis.coerceAtLeast(0L))),
            FamilyIdentityMatcher.normalizeField(evt.category.ifBlank { "شادی" }),
            FamilyIdentityMatcher.normalizeField(evt.location)
        ).joinToString("|")
    }

    fun computeBidirectionalSyncDiff(
        localFamilies: List<FamilyProfile>,
        localCategories: List<ActivityCategory>,
        localActivities: List<ActivityRecord>,
        localEvents: List<EventEntry>,
        cloud: CloudBundle,
        localDueAccounts: List<DueAccount> = emptyList(),
        localDueTransactions: List<DueTransaction> = emptyList(),
        localNotes: List<NoteItem> = emptyList()
    ): CloudSyncDiff {
        val localFamDocIds = localFamilies.map { toFirestoreDocId(it.id) }.toSet()
        val localCatDocIds = localCategories.map { toFirestoreDocId(it.id) }.toSet()

        val localFamDedup = FamilyIdentityMatcher.planFamilyDeduplication(
            families = localFamilies,
            activities = localActivities,
            events = localEvents,
            idNormalizer = ::toFirestoreDocId
        )
        val cloudFamDedup = FamilyIdentityMatcher.planFamilyDeduplication(
            families = cloud.families,
            activities = cloud.activities,
            events = cloud.events,
            preferredIds = localFamDocIds,
            idNormalizer = ::toFirestoreDocId
        )

        val localCatDedup = FamilyIdentityMatcher.planCategoryDeduplication(
            categories = localCategories,
            idNormalizer = ::toFirestoreDocId
        )
        val cloudCatDedup = FamilyIdentityMatcher.planCategoryDeduplication(
            categories = cloud.categories,
            preferredIds = localCatDocIds,
            idNormalizer = ::toFirestoreDocId
        )

        val localFamilyIdRemaps = linkedMapOf<String, String>()
        localFamilyIdRemaps.putAll(localFamDedup.duplicateIdToKeeperId)

        val localCategoryIdRemaps = linkedMapOf<String, String>()
        localCategoryIdRemaps.putAll(localCatDedup.duplicateIdToKeeperId)

        val famResult = diffWithSemanticFallback(
            localItems = localFamDedup.canonicalFamilies,
            cloudItems = cloudFamDedup.canonicalFamilies,
            idOf = { toFirestoreDocId(it.id) },
            rawIdOf = { it.id },
            updatedAtOf = { it.updatedAtMillis },
            isSemanticMatch = { a, b -> FamilyIdentityMatcher.areSameFamilyRecord(a, b) },
            mergePushForMatchedIds = { localFam, cloudDocId, cloudFam ->
                localFam.copy(
                    id = cloudDocId,
                    familyId = localFam.familyId.ifBlank { cloudFam.familyId },
                    fatherName = localFam.fatherName.ifBlank { cloudFam.fatherName },
                    address = localFam.address.ifBlank { cloudFam.address },
                    phone = localFam.phone ?: cloudFam.phone
                )
            }
        )
        localFamilyIdRemaps.putAll(famResult.localIdRemaps)

        val catResult = diffWithSemanticFallback(
            localItems = localCatDedup.canonicalCategories,
            cloudItems = cloudCatDedup.canonicalCategories,
            idOf = { toFirestoreDocId(it.id) },
            rawIdOf = { it.id },
            updatedAtOf = { it.updatedAtMillis },
            isSemanticMatch = { a, b ->
                val nA = FamilyIdentityMatcher.normalizeField(a.name)
                nA.isNotEmpty() && nA == FamilyIdentityMatcher.normalizeField(b.name)
            },
            mergePushForMatchedIds = { localCat, cloudDocId, _ ->
                localCat.copy(id = cloudDocId)
            }
        )
        localCategoryIdRemaps.putAll(catResult.localIdRemaps)

        // Remap activity & event familyDocIds cleanly before comparing them
        val cloudRelinkedActById = cloudFamDedup.updatedActivities.associateBy { toFirestoreDocId(it.id) }
        val normalizedCloudActivities = cloud.activities.map { act ->
            cloudRelinkedActById[toFirestoreDocId(act.id)] ?: act
        }
        val normalizedLocalActivities = localActivities.map { act ->
            val remappedFamDocId = act.familyDocId?.let { id ->
                localFamilyIdRemaps[id] ?: localFamilyIdRemaps[toFirestoreDocId(id)] ?: id
            }
            if (remappedFamDocId != act.familyDocId) act.copy(familyDocId = remappedFamDocId) else act
        }

        val actResult = diffOneToOneBySignature(
            localItems = normalizedLocalActivities,
            cloudItems = normalizedCloudActivities,
            idOf = { toFirestoreDocId(it.id) },
            rawIdOf = { it.id },
            updatedAtOf = { it.updatedAtMillis },
            signatureOf = ::activitySemanticSignature,
            withCanonicalId = { item, targetId -> item.copy(id = targetId) }
        )
        val cloudRelinkedActsNeedPush = cloudFamDedup.updatedActivities.filter { updatedCloudAct ->
            val docId = toFirestoreDocId(updatedCloudAct.id)
            actResult.toPush.none { toFirestoreDocId(it.id) == docId }
        }

        val cloudRelinkedEvtById = cloudFamDedup.updatedEvents.associateBy { toFirestoreDocId(it.id) }
        val normalizedCloudEvents = cloud.events.map { evt ->
            cloudRelinkedEvtById[toFirestoreDocId(evt.id)] ?: evt
        }
        val normalizedLocalEvents = localEvents.map { evt ->
            val remappedFamDocId = evt.familyDocId?.let { id ->
                localFamilyIdRemaps[id] ?: localFamilyIdRemaps[toFirestoreDocId(id)] ?: id
            }
            if (remappedFamDocId != evt.familyDocId) evt.copy(familyDocId = remappedFamDocId) else evt
        }

        val evtResult = diffOneToOneBySignature(
            localItems = normalizedLocalEvents,
            cloudItems = normalizedCloudEvents,
            idOf = { toFirestoreDocId(it.id) },
            rawIdOf = { it.id },
            updatedAtOf = { it.updatedAtMillis },
            signatureOf = ::eventSemanticSignature,
            withCanonicalId = { item, targetId -> item.copy(id = targetId) }
        )
        val cloudRelinkedEvtsNeedPush = cloudFamDedup.updatedEvents.filter { updatedCloudEvt ->
            val docId = toFirestoreDocId(updatedCloudEvt.id)
            evtResult.toPush.none { toFirestoreDocId(it.id) == docId }
        }

        val extraFamiliesToPush = cloudFamDedup.updatedCanonicalFamilies.filter { canonicalCloudFam ->
            val docId = toFirestoreDocId(canonicalCloudFam.id)
            famResult.toPush.none { toFirestoreDocId(it.id) == docId }
        }

        val seenPullSaveSigs = normalizedLocalActivities
            .mapNotNull { ActivityIdentityMatcher.saveTimestampSignature(it) }
            .toMutableSet()
        val deduplicatedActivitiesToPull = actResult.toPull.filter { pulled ->
            val saveSig = ActivityIdentityMatcher.saveTimestampSignature(pulled)
            saveSig == null || seenPullSaveSigs.add(saveSig)
        }

        // --- Dues Khata (isolated subcollections) ---
        val localDueAccIds = localDueAccounts.map { toFirestoreDocId(it.id) }.toSet()
        val localDueTxIds = localDueTransactions.map { toFirestoreDocId(it.id) }.toSet()
        val localDueAccDedup = DuesIdentityMatcher.planAccountDeduplication(
            accounts = localDueAccounts,
            transactions = localDueTransactions,
            idNormalizer = ::toFirestoreDocId
        )
        val cloudDueAccDedup = DuesIdentityMatcher.planAccountDeduplication(
            accounts = cloud.dueAccounts,
            transactions = cloud.dueTransactions,
            preferredIds = localDueAccIds,
            idNormalizer = ::toFirestoreDocId
        )
        val localDueAccountIdRemaps = linkedMapOf<String, String>()
        localDueAccountIdRemaps.putAll(localDueAccDedup.duplicateIdToKeeperId)

        val dueAccResult = diffWithSemanticFallback(
            localItems = localDueAccDedup.canonicalAccounts,
            cloudItems = cloudDueAccDedup.canonicalAccounts,
            idOf = { toFirestoreDocId(it.id) },
            rawIdOf = { it.id },
            updatedAtOf = { it.updatedAtMillis },
            isSemanticMatch = { a, b -> DuesIdentityMatcher.areSameDueAccount(a, b) },
            mergePushForMatchedIds = { localAcc, cloudDocId, cloudAcc ->
                localAcc.copy(
                    id = cloudDocId,
                    phone = localAcc.phone.ifBlank { cloudAcc.phone },
                    note = localAcc.note.ifBlank { cloudAcc.note }
                )
            }
        )
        localDueAccountIdRemaps.putAll(dueAccResult.localIdRemaps)

        val validCloudDueAccIds = cloudDueAccDedup.canonicalAccounts.map { toFirestoreDocId(it.id) }.toSet()
        val normalizedCloudDueTxs = cloudDueAccDedup.updatedTransactions
            .map { tx -> tx.copy(accountId = toFirestoreDocId(tx.accountId)) }
            .filter { it.accountId in validCloudDueAccIds }
        val cloudDueTxDedup = DuesIdentityMatcher.planTransactionDeduplication(
            transactions = normalizedCloudDueTxs,
            preferredIds = localDueTxIds,
            idNormalizer = ::toFirestoreDocId
        )

        val normalizedLocalDueTxs = localDueAccDedup.updatedTransactions.map { tx ->
            val remappedAccId = localDueAccountIdRemaps[tx.accountId]
                ?: localDueAccountIdRemaps[toFirestoreDocId(tx.accountId)]
                ?: toFirestoreDocId(tx.accountId)
            if (remappedAccId != tx.accountId) tx.copy(accountId = remappedAccId) else tx
        }
        val localDueTxDedup = DuesIdentityMatcher.planTransactionDeduplication(
            transactions = normalizedLocalDueTxs,
            idNormalizer = ::toFirestoreDocId
        )

        val dueTxResult = diffOneToOneBySignature(
            localItems = localDueTxDedup.canonicalTransactions,
            cloudItems = cloudDueTxDedup.canonicalTransactions,
            idOf = { toFirestoreDocId(it.id) },
            rawIdOf = { it.id },
            updatedAtOf = { it.updatedAtMillis },
            signatureOf = { DuesIdentityMatcher.transactionSignature(it) },
            withCanonicalId = { item, targetId -> item.copy(id = targetId) }
        )

        val localDueTxIdRemaps = linkedMapOf<String, String>()
        localDueTxIdRemaps.putAll(localDueTxDedup.duplicateIdToKeeperId)
        localDueTxIdRemaps.putAll(dueTxResult.localIdRemaps)

        // --- Notes ---
        val notesResult = diffOneToOneBySignature(
            localItems = localNotes,
            cloudItems = cloud.notes,
            idOf = { toFirestoreDocId(it.id) },
            rawIdOf = { it.id },
            updatedAtOf = { it.updatedAtMillis },
            signatureOf = { NotesStorage.noteSemanticSignature(it) },
            withCanonicalId = { item, targetId -> item.copy(id = targetId) }
        )

        return CloudSyncDiff(
            familiesToPush = famResult.toPush + extraFamiliesToPush,
            categoriesToPush = catResult.toPush,
            activitiesToPush = actResult.toPush + cloudRelinkedActsNeedPush,
            eventsToPush = evtResult.toPush + cloudRelinkedEvtsNeedPush,
            familiesToPull = famResult.toPull,
            categoriesToPull = catResult.toPull,
            activitiesToPull = deduplicatedActivitiesToPull,
            eventsToPull = evtResult.toPull,
            dueAccountsToPush = dueAccResult.toPush,
            dueTransactionsToPush = dueTxResult.toPush,
            dueAccountsToPull = dueAccResult.toPull,
            dueTransactionsToPull = dueTxResult.toPull,
            notesToPush = notesResult.toPush,
            notesToPull = notesResult.toPull,
            localFamilyIdRemaps = localFamilyIdRemaps,
            localCategoryIdRemaps = localCategoryIdRemaps,
            localActivityIdRemaps = actResult.localIdRemaps,
            localEventIdRemaps = evtResult.localIdRemaps,
            localDueAccountIdRemaps = localDueAccountIdRemaps,
            localDueTransactionIdRemaps = localDueTxIdRemaps,
            localNoteIdRemaps = notesResult.localIdRemaps,
            cloudFamilyIdsToDelete = cloudFamDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct(),
            cloudCategoryIdsToDelete = cloudCatDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct(),
            cloudDueAccountIdsToDelete = cloudDueAccDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct(),
            cloudDueTransactionIdsToDelete = cloudDueTxDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct()
        )
    }

    fun prepareCloudBackupPlan(
        localFamilies: List<FamilyProfile>,
        localCategories: List<ActivityCategory>,
        localActivities: List<ActivityRecord>,
        localEvents: List<EventEntry>,
        existingCloud: CloudBundle,
        localDueAccounts: List<DueAccount> = emptyList(),
        localDueTransactions: List<DueTransaction> = emptyList(),
        localNotes: List<NoteItem> = emptyList()
    ): CloudBackupPlan {
        val localFamDocIds = localFamilies.map { toFirestoreDocId(it.id) }.toSet()
        val localCatDocIds = localCategories.map { toFirestoreDocId(it.id) }.toSet()

        val localFamDedup = FamilyIdentityMatcher.planFamilyDeduplication(
            families = localFamilies,
            activities = localActivities,
            events = localEvents,
            idNormalizer = ::toFirestoreDocId
        )
        val cloudFamDedup = FamilyIdentityMatcher.planFamilyDeduplication(
            families = existingCloud.families,
            activities = existingCloud.activities,
            events = existingCloud.events,
            preferredIds = localFamDocIds,
            idNormalizer = ::toFirestoreDocId
        )
        val localCatDedup = FamilyIdentityMatcher.planCategoryDeduplication(
            categories = localCategories,
            idNormalizer = ::toFirestoreDocId
        )
        val cloudCatDedup = FamilyIdentityMatcher.planCategoryDeduplication(
            categories = existingCloud.categories,
            preferredIds = localCatDocIds,
            idNormalizer = ::toFirestoreDocId
        )

        val cloudFamById = cloudFamDedup.canonicalFamilies.associateBy { toFirestoreDocId(it.id) }
        val famIdRemap = linkedMapOf<String, String>()
        famIdRemap.putAll(localFamDedup.duplicateIdToKeeperId)
        val mappedFamilies = localFamDedup.canonicalFamilies.map { localFam ->
            val docId = toFirestoreDocId(localFam.id)
            val targetCloud = cloudFamById[docId]
                ?: cloudFamDedup.canonicalFamilies.firstOrNull { FamilyIdentityMatcher.areSameFamilyRecord(localFam, it) }
            if (targetCloud != null && toFirestoreDocId(targetCloud.id) != docId) {
                val targetId = toFirestoreDocId(targetCloud.id)
                famIdRemap[localFam.id] = targetId
                famIdRemap[docId] = targetId
                localFam.copy(id = targetId)
            } else {
                localFam
            }
        }

        val cloudCatById = cloudCatDedup.canonicalCategories.associateBy { toFirestoreDocId(it.id) }
        val mappedCategories = localCatDedup.canonicalCategories.map { localCat ->
            val docId = toFirestoreDocId(localCat.id)
            val normName = FamilyIdentityMatcher.normalizeField(localCat.name)
            val targetCloud = cloudCatById[docId]
                ?: cloudCatDedup.canonicalCategories.firstOrNull {
                    FamilyIdentityMatcher.normalizeField(it.name) == normName
                }
            if (targetCloud != null && toFirestoreDocId(targetCloud.id) != docId) {
                localCat.copy(id = toFirestoreDocId(targetCloud.id))
            } else {
                localCat
            }
        }

        val remappedActivities = localActivities.map { act ->
            val newFamDocId = act.familyDocId?.let { famIdRemap[it] ?: famIdRemap[toFirestoreDocId(it)] ?: it }
            if (newFamDocId != act.familyDocId) act.copy(familyDocId = newFamDocId) else act
        }
        val cloudActById = existingCloud.activities.associateBy { toFirestoreDocId(it.id) }
        val unmatchedCloudActsBySig = linkedMapOf<String, ArrayDeque<ActivityRecord>>()
        existingCloud.activities.forEach { cAct ->
            if (remappedActivities.none { toFirestoreDocId(it.id) == toFirestoreDocId(cAct.id) }) {
                unmatchedCloudActsBySig.getOrPut(activitySemanticSignature(cAct)) { ArrayDeque() }.addLast(cAct)
            }
        }
        val mappedActivities = remappedActivities.map { act ->
            val docId = toFirestoreDocId(act.id)
            if (docId in cloudActById) {
                act
            } else {
                val matched = unmatchedCloudActsBySig[activitySemanticSignature(act)]?.removeFirstOrNull()
                if (matched != null) act.copy(id = toFirestoreDocId(matched.id)) else act
            }
        }

        val remappedEvents = localEvents.map { evt ->
            val newFamDocId = evt.familyDocId?.let { famIdRemap[it] ?: famIdRemap[toFirestoreDocId(it)] ?: it }
            if (newFamDocId != evt.familyDocId) evt.copy(familyDocId = newFamDocId) else evt
        }
        val cloudEvtById = existingCloud.events.associateBy { toFirestoreDocId(it.id) }
        val unmatchedCloudEvtsBySig = linkedMapOf<String, ArrayDeque<EventEntry>>()
        existingCloud.events.forEach { cEvt ->
            if (remappedEvents.none { toFirestoreDocId(it.id) == toFirestoreDocId(cEvt.id) }) {
                unmatchedCloudEvtsBySig.getOrPut(eventSemanticSignature(cEvt)) { ArrayDeque() }.addLast(cEvt)
            }
        }
        val mappedEvents = remappedEvents.map { evt ->
            val docId = toFirestoreDocId(evt.id)
            if (docId in cloudEvtById) {
                evt
            } else {
                val matched = unmatchedCloudEvtsBySig[eventSemanticSignature(evt)]?.removeFirstOrNull()
                if (matched != null) evt.copy(id = toFirestoreDocId(matched.id)) else evt
            }
        }

        // Dues Khata backup mapping
        val localDueAccIds = localDueAccounts.map { toFirestoreDocId(it.id) }.toSet()
        val localDueTxIds = localDueTransactions.map { toFirestoreDocId(it.id) }.toSet()
        val localDueAccDedup = DuesIdentityMatcher.planAccountDeduplication(
            accounts = localDueAccounts,
            transactions = localDueTransactions,
            idNormalizer = ::toFirestoreDocId
        )
        val cloudDueAccDedup = DuesIdentityMatcher.planAccountDeduplication(
            accounts = existingCloud.dueAccounts,
            transactions = existingCloud.dueTransactions,
            preferredIds = localDueAccIds,
            idNormalizer = ::toFirestoreDocId
        )
        val cloudDueAccById = cloudDueAccDedup.canonicalAccounts.associateBy { toFirestoreDocId(it.id) }
        val dueAccRemap = linkedMapOf<String, String>()
        dueAccRemap.putAll(localDueAccDedup.duplicateIdToKeeperId)
        val mappedDueAccounts = localDueAccDedup.canonicalAccounts.map { localAcc ->
            val docId = toFirestoreDocId(localAcc.id)
            val targetCloud = cloudDueAccById[docId]
                ?: cloudDueAccDedup.canonicalAccounts.firstOrNull { DuesIdentityMatcher.areSameDueAccount(localAcc, it) }
            if (targetCloud != null && toFirestoreDocId(targetCloud.id) != docId) {
                val targetId = toFirestoreDocId(targetCloud.id)
                dueAccRemap[localAcc.id] = targetId
                dueAccRemap[docId] = targetId
                localAcc.copy(id = targetId)
            } else {
                localAcc
            }
        }

        val cloudDueTxDedup = DuesIdentityMatcher.planTransactionDeduplication(
            transactions = cloudDueAccDedup.updatedTransactions,
            preferredIds = localDueTxIds,
            idNormalizer = ::toFirestoreDocId
        )
        val remappedDueTxs = localDueAccDedup.updatedTransactions.map { tx ->
            val newAccId = dueAccRemap[tx.accountId] ?: dueAccRemap[toFirestoreDocId(tx.accountId)] ?: toFirestoreDocId(tx.accountId)
            if (newAccId != tx.accountId) tx.copy(accountId = newAccId) else tx
        }
        val cloudDueTxById = cloudDueTxDedup.canonicalTransactions.associateBy { toFirestoreDocId(it.id) }
        val unmatchedCloudDueTxsBySig = linkedMapOf<String, ArrayDeque<DueTransaction>>()
        cloudDueTxDedup.canonicalTransactions.forEach { cTx ->
            if (remappedDueTxs.none { toFirestoreDocId(it.id) == toFirestoreDocId(cTx.id) }) {
                unmatchedCloudDueTxsBySig.getOrPut(DuesIdentityMatcher.transactionSignature(cTx)) { ArrayDeque() }.addLast(cTx)
            }
        }
        val mappedDueTransactions = remappedDueTxs.map { tx ->
            val docId = toFirestoreDocId(tx.id)
            if (docId in cloudDueTxById) {
                tx
            } else {
                val matched = unmatchedCloudDueTxsBySig[DuesIdentityMatcher.transactionSignature(tx)]?.removeFirstOrNull()
                if (matched != null) tx.copy(id = toFirestoreDocId(matched.id)) else tx
            }
        }

        val cloudNoteById = existingCloud.notes.associateBy { toFirestoreDocId(it.id) }
        val unmatchedCloudNotesBySig = linkedMapOf<String, ArrayDeque<NoteItem>>()
        existingCloud.notes.forEach { cNote ->
            if (localNotes.none { toFirestoreDocId(it.id) == toFirestoreDocId(cNote.id) }) {
                unmatchedCloudNotesBySig.getOrPut(NotesStorage.noteSemanticSignature(cNote)) { ArrayDeque() }.addLast(cNote)
            }
        }
        val mappedNotes = localNotes.map { note ->
            val docId = toFirestoreDocId(note.id)
            if (docId in cloudNoteById) {
                note
            } else {
                val matched = unmatchedCloudNotesBySig[NotesStorage.noteSemanticSignature(note)]?.removeFirstOrNull()
                if (matched != null) note.copy(id = toFirestoreDocId(matched.id)) else note
            }
        }

        return CloudBackupPlan(
            families = mappedFamilies,
            categories = mappedCategories,
            activities = mappedActivities,
            events = mappedEvents,
            dueAccounts = mappedDueAccounts,
            dueTransactions = mappedDueTransactions,
            notes = mappedNotes,
            duplicateCloudFamilyIdsToDelete = cloudFamDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct(),
            duplicateCloudCategoryIdsToDelete = cloudCatDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct(),
            duplicateCloudDueAccountIdsToDelete = cloudDueAccDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct(),
            duplicateCloudDueTransactionIdsToDelete = cloudDueTxDedup.duplicateIdsToDelete.map(::toFirestoreDocId).distinct()
        )
    }

    private data class SemanticDiffResult<T>(
        val toPush: List<T>,
        val toPull: List<T>,
        val localIdRemaps: Map<String, String>
    )

    private fun <T> diffWithSemanticFallback(
        localItems: List<T>,
        cloudItems: List<T>,
        idOf: (T) -> String,
        rawIdOf: (T) -> String,
        updatedAtOf: (T) -> Long,
        isSemanticMatch: (T, T) -> Boolean,
        mergePushForMatchedIds: (local: T, cloudDocId: String, cloud: T) -> T
    ): SemanticDiffResult<T> {
        val localById = localItems.associateBy(idOf)
        val cloudById = cloudItems.associateBy(idOf)
        val toPush = mutableListOf<T>()
        val toPull = mutableListOf<T>()
        val localIdRemaps = linkedMapOf<String, String>()

        val unmatchedLocal = mutableListOf<T>()
        for ((id, localItem) in localById) {
            val cloudItem = cloudById[id]
            if (cloudItem != null) {
                val localTs = updatedAtOf(localItem)
                val cloudTs = updatedAtOf(cloudItem)
                if (localTs > cloudTs) {
                    toPush.add(localItem)
                } else if (cloudTs > localTs) {
                    toPull.add(cloudItem)
                }
            } else {
                unmatchedLocal.add(localItem)
            }
        }

        val remainingCloud = cloudById
            .filterKeys { it !in localById }
            .values
            .toMutableList()

        for (localItem in unmatchedLocal) {
            val matchIndex = remainingCloud.indexOfFirst { cloudItem ->
                isSemanticMatch(localItem, cloudItem)
            }
            if (matchIndex >= 0) {
                val cloudItem = remainingCloud.removeAt(matchIndex)
                val cloudDocId = idOf(cloudItem)
                val rawLocalId = rawIdOf(localItem)
                if (rawLocalId.isNotBlank() && rawLocalId != cloudDocId) {
                    localIdRemaps[rawLocalId] = cloudDocId
                }
                val localDocId = idOf(localItem)
                if (localDocId.isNotBlank() && localDocId != cloudDocId) {
                    localIdRemaps[localDocId] = cloudDocId
                }
                val localTs = updatedAtOf(localItem)
                val cloudTs = updatedAtOf(cloudItem)
                if (localTs > cloudTs) {
                    toPush.add(mergePushForMatchedIds(localItem, cloudDocId, cloudItem))
                } else if (cloudTs > localTs) {
                    toPull.add(cloudItem)
                }
            } else {
                toPush.add(localItem)
            }
        }

        toPull.addAll(remainingCloud)
        return SemanticDiffResult(toPush, toPull, localIdRemaps)
    }

    private fun <T> diffOneToOneBySignature(
        localItems: List<T>,
        cloudItems: List<T>,
        idOf: (T) -> String,
        rawIdOf: (T) -> String,
        updatedAtOf: (T) -> Long,
        signatureOf: (T) -> String,
        withCanonicalId: (T, String) -> T
    ): SemanticDiffResult<T> {
        val localById = localItems.associateBy(idOf)
        val cloudById = cloudItems.associateBy(idOf)
        val toPush = mutableListOf<T>()
        val toPull = mutableListOf<T>()
        val localIdRemaps = linkedMapOf<String, String>()

        val unmatchedLocal = mutableListOf<T>()
        for ((id, localItem) in localById) {
            val cloudItem = cloudById[id]
            if (cloudItem != null) {
                val localTs = updatedAtOf(localItem)
                val cloudTs = updatedAtOf(cloudItem)
                if (localTs > cloudTs) {
                    toPush.add(localItem)
                } else if (cloudTs > localTs) {
                    toPull.add(cloudItem)
                }
            } else {
                unmatchedLocal.add(localItem)
            }
        }

        val remainingCloudBySig = linkedMapOf<String, ArrayDeque<T>>()
        cloudById.forEach { (id, item) ->
            if (id !in localById) {
                remainingCloudBySig.getOrPut(signatureOf(item)) { ArrayDeque() }.addLast(item)
            }
        }

        for (localItem in unmatchedLocal) {
            val queue = remainingCloudBySig[signatureOf(localItem)]
            val cloudItem = if (queue != null && queue.isNotEmpty()) queue.removeFirst() else null
            if (cloudItem != null) {
                val cloudDocId = idOf(cloudItem)
                val rawLocalId = rawIdOf(localItem)
                if (rawLocalId.isNotBlank() && rawLocalId != cloudDocId) {
                    localIdRemaps[rawLocalId] = cloudDocId
                }
                val localDocId = idOf(localItem)
                if (localDocId.isNotBlank() && localDocId != cloudDocId) {
                    localIdRemaps[localDocId] = cloudDocId
                }
                val localTs = updatedAtOf(localItem)
                val cloudTs = updatedAtOf(cloudItem)
                if (localTs > cloudTs) {
                    toPush.add(withCanonicalId(localItem, cloudDocId))
                } else if (cloudTs > localTs) {
                    toPull.add(cloudItem)
                }
            } else {
                toPush.add(localItem)
            }
        }

        remainingCloudBySig.values.forEach { queue ->
            toPull.addAll(queue)
        }
        return SemanticDiffResult(toPush, toPull, localIdRemaps)
    }
}
