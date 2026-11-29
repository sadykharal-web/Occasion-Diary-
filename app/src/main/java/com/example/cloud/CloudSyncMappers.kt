package com.example.cloud

import com.example.data.ActivityCategory
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.EventEntry
import com.example.data.FamilyProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.util.UUID

data class CloudBundle(
    val families: List<FamilyProfile> = emptyList(),
    val categories: List<ActivityCategory> = emptyList(),
    val activities: List<ActivityRecord> = emptyList(),
    val events: List<EventEntry> = emptyList(),
    val existingFamilyIds: Set<String> = emptySet(),
    val existingCategoryIds: Set<String> = emptySet(),
    val existingActivityIds: Set<String> = emptySet(),
    val existingEventIds: Set<String> = emptySet()
)

data class CloudSyncDiff(
    val familiesToPush: List<FamilyProfile>,
    val categoriesToPush: List<ActivityCategory>,
    val activitiesToPush: List<ActivityRecord>,
    val eventsToPush: List<EventEntry>,
    val familiesToPull: List<FamilyProfile>,
    val categoriesToPull: List<ActivityCategory>,
    val activitiesToPull: List<ActivityRecord>,
    val eventsToPull: List<EventEntry>
) {
    val pushedCount: Int
        get() = familiesToPush.size + categoriesToPush.size + activitiesToPush.size + eventsToPush.size

    val pulledCount: Int
        get() = familiesToPull.size + categoriesToPull.size + activitiesToPull.size + eventsToPull.size
}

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

    fun computeBidirectionalSyncDiff(
        localFamilies: List<FamilyProfile>,
        localCategories: List<ActivityCategory>,
        localActivities: List<ActivityRecord>,
        localEvents: List<EventEntry>,
        cloud: CloudBundle
    ): CloudSyncDiff {
        val (famPush, famPull) = diffEntityLists(
            localItems = localFamilies,
            cloudItems = cloud.families,
            idOf = { toFirestoreDocId(it.id) },
            updatedAtOf = { it.updatedAtMillis }
        )
        val (catPush, catPull) = diffEntityLists(
            localItems = localCategories,
            cloudItems = cloud.categories,
            idOf = { toFirestoreDocId(it.id) },
            updatedAtOf = { it.updatedAtMillis }
        )
        val (actPush, actPull) = diffEntityLists(
            localItems = localActivities,
            cloudItems = cloud.activities,
            idOf = { toFirestoreDocId(it.id) },
            updatedAtOf = { it.updatedAtMillis }
        )
        val (evtPush, evtPull) = diffEntityLists(
            localItems = localEvents,
            cloudItems = cloud.events,
            idOf = { toFirestoreDocId(it.id) },
            updatedAtOf = { it.updatedAtMillis }
        )
        return CloudSyncDiff(
            familiesToPush = famPush,
            categoriesToPush = catPush,
            activitiesToPush = actPush,
            eventsToPush = evtPush,
            familiesToPull = famPull,
            categoriesToPull = catPull,
            activitiesToPull = actPull,
            eventsToPull = evtPull
        )
    }

    private fun <T> diffEntityLists(
        localItems: List<T>,
        cloudItems: List<T>,
        idOf: (T) -> String,
        updatedAtOf: (T) -> Long
    ): Pair<List<T>, List<T>> {
        val localById = localItems.associateBy(idOf)
        val cloudById = cloudItems.associateBy(idOf)
        val toPush = mutableListOf<T>()
        val toPull = mutableListOf<T>()

        for ((id, localItem) in localById) {
            val cloudItem = cloudById[id]
            if (cloudItem == null) {
                toPush.add(localItem)
            } else {
                val localTs = updatedAtOf(localItem)
                val cloudTs = updatedAtOf(cloudItem)
                if (localTs > cloudTs) {
                    toPush.add(localItem)
                } else if (cloudTs > localTs) {
                    toPull.add(cloudItem)
                }
            }
        }
        for ((id, cloudItem) in cloudById) {
            if (id !in localById) {
                toPull.add(cloudItem)
            }
        }
        return toPush to toPull
    }
}
