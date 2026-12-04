package com.example.data

import android.content.Context
import com.example.ui.theme.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class TrashedItemType(val wireValue: String, val displayLabel: String) {
    ACTIVITY("ACTIVITY", "Entry"),
    FAMILY("FAMILY", "Family"),
    EVENT_GROUP("EVENT_GROUP", "Event"),
    DUE_ACCOUNT("DUE_ACCOUNT", "Dues Khata"),
    DUE_TRANSACTION("DUE_TRANSACTION", "Dues Entry"),
    NOTE("NOTE", "Note");

    fun localizedLabel(language: AppLanguage): String = when (this) {
        ACTIVITY -> language.pick("Entry", "اینٹری", "एंट्री")
        FAMILY -> language.pick("Family", "فیملی", "परिवार")
        EVENT_GROUP -> language.pick("Event", "ایونٹ", "इवेंट")
        DUE_ACCOUNT -> language.pick("Dues Khata", "ڈیوز کھاتہ", "बकाया खाता")
        DUE_TRANSACTION -> language.pick("Dues Entry", "ڈیوز اینٹری", "बकाया एंट्री")
        NOTE -> language.pick("Note", "نوٹ", "नोट")
    }

    companion object {
        fun fromWire(raw: String): TrashedItemType {
            return entries.firstOrNull { it.wireValue.equals(raw.trim(), ignoreCase = true) } ?: ACTIVITY
        }
    }
}

data class TrashedItem(
    val trashId: String = UUID.randomUUID().toString(),
    val itemType: TrashedItemType = TrashedItemType.ACTIVITY,
    val title: String = "",
    val subtitle: String = "",
    val deletedAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = System.currentTimeMillis() + TrashStorage.RETENTION_MILLIS,
    val activities: List<ActivityRecord> = emptyList(),
    val families: List<FamilyProfile> = emptyList(),
    val events: List<EventEntry> = emptyList(),
    val dueAccounts: List<DueAccount> = emptyList(),
    val dueTransactions: List<DueTransaction> = emptyList(),
    val notes: List<NoteItem> = emptyList()
) {
    fun remainingDays(nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = (expiresAtMillis - nowMillis).coerceAtLeast(0L)
        return ((diff + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
    }
}

object TrashStorage {
    private const val FILE_NAME = "occasion_diary_trash.json"
    const val RETENTION_DAYS = 30L
    const val RETENTION_MILLIS = RETENTION_DAYS * 86_400_000L

    private val lock = Any()
    private val _itemsFlow = MutableStateFlow<List<TrashedItem>>(emptyList())

    fun observeItems(context: Context): StateFlow<List<TrashedItem>> {
        loadValidItems(context)
        return _itemsFlow.asStateFlow()
    }

    fun loadValidItems(context: Context, nowMillis: Long = System.currentTimeMillis()): List<TrashedItem> {
        val expiredNoteAttachments: List<String>
        val result: List<TrashedItem>
        synchronized(lock) {
            val collected = mutableListOf<String>()
            result = loadValidItemsLocked(context, nowMillis, collected).also { _itemsFlow.value = it }
            expiredNoteAttachments = collected
        }
        if (expiredNoteAttachments.isNotEmpty()) {
            NotesStorage.cleanupOrphanedAttachments(context, expiredNoteAttachments)
        }
        return result
    }

    private fun loadValidItemsLocked(
        context: Context,
        nowMillis: Long,
        expiredNoteAttachmentPaths: MutableList<String>? = null
    ): List<TrashedItem> {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
        if (raw.isBlank()) return emptyList()
        val all = parseJsonArray(raw)
        val parsed = filterNonExpired(all, nowMillis)
        val validIds = parsed.map { it.trashId }.toSet()
        val expired = all.filter { it.trashId !in validIds }
        if (expired.isNotEmpty()) {
            expired.flatMap { it.dueTransactions }.forEach { tx ->
                if (tx.receiptPath.isNotBlank()) {
                    DuesStorage.deleteReceiptFile(tx.receiptPath)
                }
            }
            expired.flatMap { it.notes }.flatMap { it.attachments }.forEach { att ->
                if (att.localPath.isNotBlank()) {
                    expiredNoteAttachmentPaths?.add(att.localPath)
                }
            }
            saveAllItemsLocked(context, parsed)
        }
        return parsed
    }

    fun addItem(context: Context, item: TrashedItem, nowMillis: Long = System.currentTimeMillis()): List<TrashedItem> {
        val expiredNoteAttachments = mutableListOf<String>()
        val result: List<TrashedItem>
        synchronized(lock) {
            val current = loadValidItemsLocked(context, nowMillis, expiredNoteAttachments).toMutableList()
            current.add(0, item)
            saveAllItemsLocked(context, current)
            _itemsFlow.value = current
            result = current
        }
        if (expiredNoteAttachments.isNotEmpty()) {
            NotesStorage.cleanupOrphanedAttachments(context, expiredNoteAttachments)
        }
        return result
    }

    fun removeItem(
        context: Context,
        trashId: String,
        nowMillis: Long = System.currentTimeMillis(),
        deleteReceipts: Boolean = true
    ): List<TrashedItem> {
        val noteAttachmentPathsToCleanup = mutableListOf<String>()
        val updated: List<TrashedItem>
        synchronized(lock) {
            val current = loadValidItemsLocked(context, nowMillis, noteAttachmentPathsToCleanup)
            val removed = current.filter { it.trashId == trashId }
            updated = current.filterNot { it.trashId == trashId }
            saveAllItemsLocked(context, updated)
            _itemsFlow.value = updated
            if (deleteReceipts) {
                removed.flatMap { it.dueTransactions }.forEach { tx ->
                    if (tx.receiptPath.isNotBlank()) {
                        DuesStorage.deleteReceiptFile(tx.receiptPath)
                    }
                }
                removed.flatMap { it.notes }.flatMap { it.attachments }.forEach { att ->
                    if (att.localPath.isNotBlank()) {
                        noteAttachmentPathsToCleanup.add(att.localPath)
                    }
                }
            }
        }
        if (noteAttachmentPathsToCleanup.isNotEmpty()) {
            NotesStorage.cleanupOrphanedAttachments(context, noteAttachmentPathsToCleanup)
        }
        return updated
    }

    fun clearAll(context: Context, nowMillis: Long = System.currentTimeMillis()): List<TrashedItem> {
        val noteAttachmentPathsToCleanup = mutableListOf<String>()
        synchronized(lock) {
            val current = loadValidItemsLocked(context, nowMillis, noteAttachmentPathsToCleanup)
            current.flatMap { it.dueTransactions }.forEach { tx ->
                if (tx.receiptPath.isNotBlank()) {
                    DuesStorage.deleteReceiptFile(tx.receiptPath)
                }
            }
            current.flatMap { it.notes }.flatMap { it.attachments }.forEach { att ->
                if (att.localPath.isNotBlank()) {
                    noteAttachmentPathsToCleanup.add(att.localPath)
                }
            }
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            if (file.exists()) {
                runCatching { file.delete() }
            }
            _itemsFlow.value = emptyList()
        }
        if (noteAttachmentPathsToCleanup.isNotEmpty()) {
            NotesStorage.cleanupOrphanedAttachments(context, noteAttachmentPathsToCleanup)
        }
        return emptyList()
    }

    fun filterNonExpired(items: List<TrashedItem>, nowMillis: Long = System.currentTimeMillis()): List<TrashedItem> {
        return items
            .filter { it.expiresAtMillis > nowMillis }
            .sortedByDescending { it.deletedAtMillis }
    }

    private fun saveAllItemsLocked(context: Context, items: List<TrashedItem>) {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        val array = JSONArray()
        items.forEach { array.put(itemToJson(it)) }
        runCatching { file.writeText(array.toString(), Charsets.UTF_8) }
    }

    private fun parseJsonArray(raw: String): List<TrashedItem> {
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(jsonToItem(obj))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun itemToJson(item: TrashedItem): JSONObject {
        return JSONObject().apply {
            put("trashId", item.trashId)
            put("itemType", item.itemType.wireValue)
            put("title", item.title)
            put("subtitle", item.subtitle)
            put("deletedAtMillis", item.deletedAtMillis)
            put("expiresAtMillis", item.expiresAtMillis)
            put("activities", JSONArray().apply { item.activities.forEach { put(activityToJson(it)) } })
            put("families", JSONArray().apply { item.families.forEach { put(familyToJson(it)) } })
            put("events", JSONArray().apply { item.events.forEach { put(eventToJson(it)) } })
            put("dueAccounts", JSONArray().apply { item.dueAccounts.forEach { put(dueAccountToJson(it)) } })
            put("dueTransactions", JSONArray().apply { item.dueTransactions.forEach { put(dueTransactionToJson(it)) } })
            put("notes", JSONArray().apply { item.notes.forEach { put(NotesStorage.noteToJson(it)) } })
        }
    }

    private fun jsonToItem(obj: JSONObject): TrashedItem {
        val acts = obj.optJSONArray("activities")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let(::jsonToActivity) }
        } ?: emptyList()
        val fams = obj.optJSONArray("families")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let(::jsonToFamily) }
        } ?: emptyList()
        val evts = obj.optJSONArray("events")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let(::jsonToEvent) }
        } ?: emptyList()
        val dueAccs = obj.optJSONArray("dueAccounts")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let(::jsonToDueAccount) }
        } ?: emptyList()
        val dueTxs = obj.optJSONArray("dueTransactions")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let(::jsonToDueTransaction) }
        } ?: emptyList()
        val trashedNotes = obj.optJSONArray("notes")?.let { arr ->
            (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let(NotesStorage::jsonToNote) }
        } ?: emptyList()

        return TrashedItem(
            trashId = obj.optString("trashId").ifBlank { UUID.randomUUID().toString() },
            itemType = TrashedItemType.fromWire(obj.optString("itemType")),
            title = obj.optString("title"),
            subtitle = obj.optString("subtitle"),
            deletedAtMillis = obj.optLong("deletedAtMillis", System.currentTimeMillis()),
            expiresAtMillis = obj.optLong("expiresAtMillis", System.currentTimeMillis() + RETENTION_MILLIS),
            activities = acts,
            families = fams,
            events = evts,
            dueAccounts = dueAccs,
            dueTransactions = dueTxs,
            notes = trashedNotes
        )
    }

    private fun dueAccountToJson(a: DueAccount): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("userId", a.userId)
        put("name", a.name)
        put("phone", a.phone)
        put("note", a.note)
        put("createdAtMillis", a.createdAtMillis)
        put("updatedAtMillis", a.updatedAtMillis)
    }

    private fun jsonToDueAccount(o: JSONObject): DueAccount = DueAccount(
        id = o.optString("id"),
        userId = o.optString("userId"),
        name = o.optString("name"),
        phone = o.optString("phone"),
        note = o.optString("note"),
        createdAtMillis = o.optLong("createdAtMillis"),
        updatedAtMillis = o.optLong("updatedAtMillis")
    )

    private fun dueTransactionToJson(t: DueTransaction): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("userId", t.userId)
        put("accountId", t.accountId)
        put("type", t.type.wireValue)
        put("amount", t.amount)
        put("note", t.note)
        put("dateMillis", t.dateMillis)
        put("createdAtMillis", t.createdAtMillis)
        put("updatedAtMillis", t.updatedAtMillis)
        put("receiptPath", t.receiptPath)
    }

    private fun jsonToDueTransaction(o: JSONObject): DueTransaction = DueTransaction(
        id = o.optString("id"),
        userId = o.optString("userId"),
        accountId = o.optString("accountId"),
        type = DueTransactionType.fromWire(o.optString("type")),
        amount = o.optLong("amount"),
        note = o.optString("note"),
        dateMillis = o.optLong("dateMillis"),
        createdAtMillis = o.optLong("createdAtMillis"),
        updatedAtMillis = o.optLong("updatedAtMillis"),
        receiptPath = o.optString("receiptPath")
    )

    private fun activityToJson(a: ActivityRecord): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("userId", a.userId)
        put("familyDocId", a.familyDocId ?: "")
        put("familyId", a.familyId)
        put("name", a.name)
        put("fatherName", a.fatherName)
        put("address", a.address)
        put("eventType", a.eventType)
        put("eventDetail", a.eventDetail)
        put("eventDateMillis", a.eventDateMillis)
        put("direction", a.direction)
        put("homeItems", a.homeItems)
        put("cashAmount", a.cashAmount)
        put("haarAmount", a.haarAmount)
        put("salamiAmount", a.salamiAmount)
        put("neondraAmount", a.neondraAmount)
        put("reminderEnabled", a.reminderEnabled)
        put("reminderAtMillis", a.reminderAtMillis)
        put("reminderMinutesBefore", a.reminderMinutesBefore)
        put("calendarSynced", a.calendarSynced)
        put("createdAtMillis", a.createdAtMillis)
        put("updatedAtMillis", a.updatedAtMillis)
    }

    private fun jsonToActivity(o: JSONObject): ActivityRecord = ActivityRecord(
        id = o.optString("id"),
        userId = o.optString("userId"),
        familyDocId = o.optString("familyDocId").ifBlank { null },
        familyId = o.optString("familyId"),
        name = o.optString("name"),
        fatherName = o.optString("fatherName"),
        address = o.optString("address"),
        eventType = o.optString("eventType"),
        eventDetail = o.optString("eventDetail"),
        eventDateMillis = o.optLong("eventDateMillis"),
        direction = o.optString("direction"),
        homeItems = o.optString("homeItems"),
        cashAmount = o.optLong("cashAmount"),
        haarAmount = o.optLong("haarAmount"),
        salamiAmount = o.optLong("salamiAmount"),
        neondraAmount = o.optLong("neondraAmount"),
        reminderEnabled = o.optBoolean("reminderEnabled"),
        reminderAtMillis = o.optLong("reminderAtMillis"),
        reminderMinutesBefore = o.optLong("reminderMinutesBefore"),
        calendarSynced = o.optBoolean("calendarSynced"),
        createdAtMillis = o.optLong("createdAtMillis"),
        updatedAtMillis = o.optLong("updatedAtMillis")
    )

    private fun familyToJson(f: FamilyProfile): JSONObject = JSONObject().apply {
        put("id", f.id)
        put("userId", f.userId)
        put("familyId", f.familyId)
        put("name", f.name)
        put("fatherName", f.fatherName)
        put("address", f.address)
        put("phone", f.phone ?: "")
        put("createdAtMillis", f.createdAtMillis)
        put("updatedAtMillis", f.updatedAtMillis)
    }

    private fun jsonToFamily(o: JSONObject): FamilyProfile = FamilyProfile(
        id = o.optString("id"),
        userId = o.optString("userId"),
        familyId = o.optString("familyId"),
        name = o.optString("name"),
        fatherName = o.optString("fatherName"),
        address = o.optString("address"),
        phone = o.optString("phone").ifBlank { null },
        createdAtMillis = o.optLong("createdAtMillis"),
        updatedAtMillis = o.optLong("updatedAtMillis")
    )

    private fun eventToJson(e: EventEntry): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("userId", e.userId)
        put("title", e.title)
        put("description", e.description)
        put("eventDateMillis", e.eventDateMillis)
        put("category", e.category)
        put("location", e.location)
        put("familyDocId", e.familyDocId ?: "")
        put("familyName", e.familyName)
        put("createdAtMillis", e.createdAtMillis)
        put("updatedAtMillis", e.updatedAtMillis)
    }

    private fun jsonToEvent(o: JSONObject): EventEntry = EventEntry(
        id = o.optString("id"),
        userId = o.optString("userId"),
        title = o.optString("title"),
        description = o.optString("description"),
        eventDateMillis = o.optLong("eventDateMillis"),
        category = o.optString("category"),
        location = o.optString("location"),
        familyDocId = o.optString("familyDocId").ifBlank { null },
        familyName = o.optString("familyName"),
        createdAtMillis = o.optLong("createdAtMillis"),
        updatedAtMillis = o.optLong("updatedAtMillis")
    )
}
