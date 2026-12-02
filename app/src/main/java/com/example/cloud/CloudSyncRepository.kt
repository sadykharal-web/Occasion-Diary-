package com.example.cloud

import android.content.Context
import com.example.R
import com.example.cloud.CloudSyncMappers.toActivityCategoryOrNull
import com.example.cloud.CloudSyncMappers.toActivityRecordOrNull
import com.example.cloud.CloudSyncMappers.toDueAccountOrNull
import com.example.cloud.CloudSyncMappers.toDueTransactionOrNull
import com.example.cloud.CloudSyncMappers.toEventEntryOrNull
import com.example.cloud.CloudSyncMappers.toFamilyProfileOrNull
import com.example.cloud.CloudSyncMappers.toNoteItemOrNull
import com.example.data.ActivityCategory
import com.example.data.ActivityRecord
import com.example.data.DueAccount
import com.example.data.DueTransaction
import com.example.data.EventEntry
import com.example.data.FamilyProfile
import com.example.data.NoteItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "Please sign in with Google before using cloud backup or sync."
        }
        return uid
    }

    private fun userDoc(uid: String): DocumentReference =
        db.collection("users").document(uid)

    fun observeCloudBundle(userId: String): Flow<CloudBundle> = flow {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank() && uid == userId) {
            "User session changed; refusing unauthenticated cloud listener."
        }
        val familiesFlow = userDoc(userId).collection("families").snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toFamilyProfileOrNull() } }
        val categoriesFlow = userDoc(userId).collection("categories").snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toActivityCategoryOrNull() } }
        val activitiesFlow = userDoc(userId).collection("activities").snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toActivityRecordOrNull() } }
        val eventsFlow = userDoc(userId).collection("events").snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toEventEntryOrNull() } }
        val dueAccountsFlow = userDoc(userId).collection("dueAccounts").snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toDueAccountOrNull() } }
        val dueTransactionsFlow = userDoc(userId).collection("dueTransactions").snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toDueTransactionOrNull() } }
        val notesFlow = userDoc(userId).collection("notes").snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toNoteItemOrNull() } }

        val ledgerCombined = combine(familiesFlow, categoriesFlow, activitiesFlow, eventsFlow) { fams, cats, acts, evts ->
            CloudBundle(
                families = fams,
                categories = cats,
                activities = acts,
                events = evts,
                existingFamilyIds = fams.map { it.id }.toSet(),
                existingCategoryIds = cats.map { it.id }.toSet(),
                existingActivityIds = acts.map { it.id }.toSet(),
                existingEventIds = evts.map { it.id }.toSet()
            )
        }
        val duesAndNotesCombined = combine(dueAccountsFlow, dueTransactionsFlow, notesFlow) { dueAccs, dueTxs, notes ->
            Triple(dueAccs, dueTxs, notes)
        }

        emitAll(
            combine(ledgerCombined, duesAndNotesCombined) { bundle, (dueAccs, dueTxs, notes) ->
                bundle.copy(
                    dueAccounts = dueAccs,
                    dueTransactions = dueTxs,
                    notes = notes,
                    existingDueAccountIds = dueAccs.map { it.id }.toSet(),
                    existingDueTransactionIds = dueTxs.map { it.id }.toSet(),
                    existingNoteIds = notes.map { it.id }.toSet()
                )
            }
        )
    }

    suspend fun fetchCloudBundle(): Result<CloudBundle> {
        var activePath = "users"
        return try {
            val uid = requireUserId()
            activePath = "users/$uid/families"
            val famSnap = userDoc(uid).collection("families").get().await()
            activePath = "users/$uid/categories"
            val catSnap = userDoc(uid).collection("categories").get().await()
            activePath = "users/$uid/activities"
            val actSnap = userDoc(uid).collection("activities").get().await()
            activePath = "users/$uid/events"
            val evtSnap = userDoc(uid).collection("events").get().await()
            activePath = "users/$uid/dueAccounts"
            val dueAccSnap = userDoc(uid).collection("dueAccounts").get().await()
            activePath = "users/$uid/dueTransactions"
            val dueTxSnap = userDoc(uid).collection("dueTransactions").get().await()
            activePath = "users/$uid/notes"
            val notesSnap = userDoc(uid).collection("notes").get().await()

            val fams = famSnap.documents.mapNotNull { it.toFamilyProfileOrNull() }
            val cats = catSnap.documents.mapNotNull { it.toActivityCategoryOrNull() }
            val acts = actSnap.documents.mapNotNull { it.toActivityRecordOrNull() }
            val evts = evtSnap.documents.mapNotNull { it.toEventEntryOrNull() }
            val dueAccs = dueAccSnap.documents.mapNotNull { it.toDueAccountOrNull() }
            val dueTxs = dueTxSnap.documents.mapNotNull { it.toDueTransactionOrNull() }
            val notes = notesSnap.documents.mapNotNull { it.toNoteItemOrNull() }

            Result.success(
                CloudBundle(
                    families = fams,
                    categories = cats,
                    activities = acts,
                    events = evts,
                    dueAccounts = dueAccs,
                    dueTransactions = dueTxs,
                    notes = notes,
                    existingFamilyIds = famSnap.documents.map { it.id }.toSet(),
                    existingCategoryIds = catSnap.documents.map { it.id }.toSet(),
                    existingActivityIds = actSnap.documents.map { it.id }.toSet(),
                    existingEventIds = evtSnap.documents.map { it.id }.toSet(),
                    existingDueAccountIds = dueAccSnap.documents.map { it.id }.toSet(),
                    existingDueTransactionIds = dueTxSnap.documents.map { it.id }.toSet(),
                    existingNoteIds = notesSnap.documents.map { it.id }.toSet()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, activePath, auth)
            Result.failure(e)
        }
    }

    suspend fun backupAllToCloud(
        families: List<FamilyProfile>,
        categories: List<ActivityCategory>,
        activities: List<ActivityRecord>,
        events: List<EventEntry>,
        dueAccounts: List<DueAccount> = emptyList(),
        dueTransactions: List<DueTransaction> = emptyList(),
        notes: List<NoteItem> = emptyList()
    ): Result<Int> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Please sign in with Google first."))
        }
        return try {
            val cloudBundle = fetchCloudBundle().getOrThrow()
            val backupPlan = CloudSyncMappers.prepareCloudBackupPlan(
                localFamilies = families,
                localCategories = categories,
                localActivities = activities,
                localEvents = events,
                existingCloud = cloudBundle,
                localDueAccounts = dueAccounts,
                localDueTransactions = dueTransactions,
                localNotes = notes
            )
            pushItemsInBatches(
                uid = uid,
                families = backupPlan.families,
                categories = backupPlan.categories,
                activities = backupPlan.activities,
                events = backupPlan.events,
                dueAccounts = backupPlan.dueAccounts,
                dueTransactions = backupPlan.dueTransactions,
                notes = backupPlan.notes,
                existingFamilyIds = cloudBundle.existingFamilyIds,
                existingCategoryIds = cloudBundle.existingCategoryIds,
                existingActivityIds = cloudBundle.existingActivityIds,
                existingEventIds = cloudBundle.existingEventIds,
                existingDueAccountIds = cloudBundle.existingDueAccountIds,
                existingDueTransactionIds = cloudBundle.existingDueTransactionIds,
                existingNoteIds = cloudBundle.existingNoteIds,
                deleteFamilyIds = backupPlan.duplicateCloudFamilyIdsToDelete,
                deleteCategoryIds = backupPlan.duplicateCloudCategoryIdsToDelete,
                deleteDueAccountIds = backupPlan.duplicateCloudDueAccountIdsToDelete,
                deleteDueTransactionIds = backupPlan.duplicateCloudDueTransactionIdsToDelete,
                deleteNoteIds = backupPlan.duplicateCloudNoteIdsToDelete
            )
            Result.success(
                backupPlan.families.size +
                    backupPlan.categories.size +
                    backupPlan.activities.size +
                    backupPlan.events.size +
                    backupPlan.dueAccounts.size +
                    backupPlan.dueTransactions.size +
                    backupPlan.notes.size
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    suspend fun cleanupCloudDuplicates(
        duplicateFamilyIds: List<String>,
        duplicateCategoryIds: List<String>,
        duplicateDueAccountIds: List<String> = emptyList(),
        duplicateDueTransactionIds: List<String> = emptyList(),
        duplicateNoteIds: List<String> = emptyList()
    ): Result<Int> {
        if (duplicateFamilyIds.isEmpty() &&
            duplicateCategoryIds.isEmpty() &&
            duplicateDueAccountIds.isEmpty() &&
            duplicateDueTransactionIds.isEmpty() &&
            duplicateNoteIds.isEmpty()
        ) {
            return Result.success(0)
        }
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Please sign in with Google first."))
        }
        return try {
            pushItemsInBatches(
                uid = uid,
                families = emptyList(),
                categories = emptyList(),
                activities = emptyList(),
                events = emptyList(),
                existingFamilyIds = emptySet(),
                existingCategoryIds = emptySet(),
                existingActivityIds = emptySet(),
                existingEventIds = emptySet(),
                deleteFamilyIds = duplicateFamilyIds,
                deleteCategoryIds = duplicateCategoryIds,
                deleteDueAccountIds = duplicateDueAccountIds,
                deleteDueTransactionIds = duplicateDueTransactionIds,
                deleteNoteIds = duplicateNoteIds
            )
            Result.success(
                duplicateFamilyIds.size +
                    duplicateCategoryIds.size +
                    duplicateDueAccountIds.size +
                    duplicateDueTransactionIds.size +
                    duplicateNoteIds.size
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    suspend fun clearAllCloudData(): Result<Int> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Please sign in with Google first."))
        }
        var activePath = "users/$uid"
        return try {
            val collections = listOf(
                "activities",
                "events",
                "families",
                "categories",
                "dueTransactions",
                "dueAccounts",
                "notes"
            )
            val refsToDelete = mutableListOf<DocumentReference>()
            for (collectionName in collections) {
                activePath = "users/$uid/$collectionName"
                val snap = userDoc(uid).collection(collectionName).get().await()
                snap.documents.forEach { doc ->
                    refsToDelete.add(doc.reference)
                }
            }
            for (chunk in refsToDelete.chunked(BATCH_LIMIT)) {
                val batch = db.batch()
                chunk.forEach { docRef -> batch.delete(docRef) }
                batch.commit().await()
            }
            Result.success(refsToDelete.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, activePath, auth)
            Result.failure(e)
        }
    }

    suspend fun pushDiffToCloud(
        diff: CloudSyncDiff,
        existingCloud: CloudBundle
    ): Result<Int> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Please sign in with Google first."))
        }
        return try {
            pushItemsInBatches(
                uid = uid,
                families = diff.familiesToPush,
                categories = diff.categoriesToPush,
                activities = diff.activitiesToPush,
                events = diff.eventsToPush,
                dueAccounts = diff.dueAccountsToPush,
                dueTransactions = diff.dueTransactionsToPush,
                notes = diff.notesToPush,
                existingFamilyIds = existingCloud.existingFamilyIds,
                existingCategoryIds = existingCloud.existingCategoryIds,
                existingActivityIds = existingCloud.existingActivityIds,
                existingEventIds = existingCloud.existingEventIds,
                existingDueAccountIds = existingCloud.existingDueAccountIds,
                existingDueTransactionIds = existingCloud.existingDueTransactionIds,
                existingNoteIds = existingCloud.existingNoteIds,
                deleteFamilyIds = diff.cloudFamilyIdsToDelete,
                deleteCategoryIds = diff.cloudCategoryIdsToDelete,
                deleteDueAccountIds = diff.cloudDueAccountIdsToDelete,
                deleteDueTransactionIds = diff.cloudDueTransactionIdsToDelete,
                deleteNoteIds = diff.cloudNoteIdsToDelete
            )
            Result.success(diff.pushedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    private suspend fun pushItemsInBatches(
        uid: String,
        families: List<FamilyProfile>,
        categories: List<ActivityCategory>,
        activities: List<ActivityRecord>,
        events: List<EventEntry>,
        existingFamilyIds: Set<String>,
        existingCategoryIds: Set<String>,
        existingActivityIds: Set<String>,
        existingEventIds: Set<String>,
        dueAccounts: List<DueAccount> = emptyList(),
        dueTransactions: List<DueTransaction> = emptyList(),
        notes: List<NoteItem> = emptyList(),
        existingDueAccountIds: Set<String> = emptySet(),
        existingDueTransactionIds: Set<String> = emptySet(),
        existingNoteIds: Set<String> = emptySet(),
        deleteFamilyIds: List<String> = emptyList(),
        deleteCategoryIds: List<String> = emptyList(),
        deleteDueAccountIds: List<String> = emptyList(),
        deleteDueTransactionIds: List<String> = emptyList(),
        deleteNoteIds: List<String> = emptyList()
    ) {
        val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

        families.forEach { family ->
            val docId = CloudSyncMappers.toFirestoreDocId(family.id)
            val docRef = userDoc(uid).collection("families").document(docId)
            val isExisting = docId in existingFamilyIds
            ops.add { batch ->
                if (isExisting) {
                    batch.update(docRef, CloudSyncMappers.familyToUpdateMap(family))
                } else {
                    batch.set(docRef, CloudSyncMappers.familyToCreateMap(family, uid))
                }
            }
        }

        categories.forEach { category ->
            val docId = CloudSyncMappers.toFirestoreDocId(category.id)
            val docRef = userDoc(uid).collection("categories").document(docId)
            val isExisting = docId in existingCategoryIds
            ops.add { batch ->
                if (isExisting) {
                    batch.update(docRef, CloudSyncMappers.categoryToUpdateMap(category))
                } else {
                    batch.set(docRef, CloudSyncMappers.categoryToCreateMap(category, uid))
                }
            }
        }

        activities.forEach { activity ->
            val docId = CloudSyncMappers.toFirestoreDocId(activity.id)
            val docRef = userDoc(uid).collection("activities").document(docId)
            val isExisting = docId in existingActivityIds
            ops.add { batch ->
                if (isExisting) {
                    batch.update(docRef, CloudSyncMappers.activityToUpdateMap(activity))
                } else {
                    batch.set(docRef, CloudSyncMappers.activityToCreateMap(activity, uid))
                }
            }
        }

        events.forEach { event ->
            val docId = CloudSyncMappers.toFirestoreDocId(event.id)
            val docRef = userDoc(uid).collection("events").document(docId)
            val isExisting = docId in existingEventIds
            ops.add { batch ->
                if (isExisting) {
                    batch.update(docRef, CloudSyncMappers.eventToUpdateMap(event))
                } else {
                    batch.set(docRef, CloudSyncMappers.eventToCreateMap(event, uid))
                }
            }
        }

        dueAccounts.forEach { account ->
            val docId = CloudSyncMappers.toFirestoreDocId(account.id)
            val docRef = userDoc(uid).collection("dueAccounts").document(docId)
            val isExisting = docId in existingDueAccountIds
            ops.add { batch ->
                if (isExisting) {
                    batch.update(docRef, CloudSyncMappers.dueAccountToUpdateMap(account))
                } else {
                    batch.set(docRef, CloudSyncMappers.dueAccountToCreateMap(account, uid))
                }
            }
        }

        dueTransactions.forEach { tx ->
            val docId = CloudSyncMappers.toFirestoreDocId(tx.id)
            val docRef = userDoc(uid).collection("dueTransactions").document(docId)
            val isExisting = docId in existingDueTransactionIds
            ops.add { batch ->
                if (isExisting) {
                    batch.update(docRef, CloudSyncMappers.dueTransactionToUpdateMap(tx))
                } else {
                    batch.set(docRef, CloudSyncMappers.dueTransactionToCreateMap(tx, uid))
                }
            }
        }

        notes.forEach { note ->
            val docId = CloudSyncMappers.toFirestoreDocId(note.id)
            val docRef = userDoc(uid).collection("notes").document(docId)
            val isExisting = docId in existingNoteIds
            ops.add { batch ->
                if (isExisting) {
                    batch.update(docRef, CloudSyncMappers.noteToUpdateMap(note))
                } else {
                    batch.set(docRef, CloudSyncMappers.noteToCreateMap(note, uid))
                }
            }
        }

        val pushedFamDocIds = families.map { CloudSyncMappers.toFirestoreDocId(it.id) }.toSet()
        deleteFamilyIds
            .map { CloudSyncMappers.toFirestoreDocId(it) }
            .distinct()
            .filter { it.isNotBlank() && it !in pushedFamDocIds }
            .forEach { docId ->
                val docRef = userDoc(uid).collection("families").document(docId)
                ops.add { batch -> batch.delete(docRef) }
            }

        val pushedCatDocIds = categories.map { CloudSyncMappers.toFirestoreDocId(it.id) }.toSet()
        deleteCategoryIds
            .map { CloudSyncMappers.toFirestoreDocId(it) }
            .distinct()
            .filter { it.isNotBlank() && it !in pushedCatDocIds }
            .forEach { docId ->
                val docRef = userDoc(uid).collection("categories").document(docId)
                ops.add { batch -> batch.delete(docRef) }
            }

        val pushedDueAccIds = dueAccounts.map { CloudSyncMappers.toFirestoreDocId(it.id) }.toSet()
        deleteDueAccountIds
            .map { CloudSyncMappers.toFirestoreDocId(it) }
            .distinct()
            .filter { it.isNotBlank() && it !in pushedDueAccIds }
            .forEach { docId ->
                val docRef = userDoc(uid).collection("dueAccounts").document(docId)
                ops.add { batch -> batch.delete(docRef) }
            }

        val pushedDueTxIds = dueTransactions.map { CloudSyncMappers.toFirestoreDocId(it.id) }.toSet()
        deleteDueTransactionIds
            .map { CloudSyncMappers.toFirestoreDocId(it) }
            .distinct()
            .filter { it.isNotBlank() && it !in pushedDueTxIds }
            .forEach { docId ->
                val docRef = userDoc(uid).collection("dueTransactions").document(docId)
                ops.add { batch -> batch.delete(docRef) }
            }

        val pushedNoteIds = notes.map { CloudSyncMappers.toFirestoreDocId(it.id) }.toSet()
        deleteNoteIds
            .map { CloudSyncMappers.toFirestoreDocId(it) }
            .distinct()
            .filter { it.isNotBlank() && it !in pushedNoteIds }
            .forEach { docId ->
                val docRef = userDoc(uid).collection("notes").document(docId)
                ops.add { batch -> batch.delete(docRef) }
            }

        for (chunk in ops.chunked(BATCH_LIMIT)) {
            val batch = db.batch()
            chunk.forEach { applyOp -> applyOp(batch) }
            batch.commit().await()
        }
    }

    suspend fun upsertFamily(family: FamilyProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/families"
        return try {
            val uid = requireUserId()
            val docId = CloudSyncMappers.toFirestoreDocId(family.id)
            val docRef = userDoc(uid).collection("families").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.update(CloudSyncMappers.familyToUpdateMap(family)).await()
            } else {
                docRef.set(CloudSyncMappers.familyToCreateMap(family, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun upsertCategory(category: ActivityCategory): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories"
        return try {
            val uid = requireUserId()
            val docId = CloudSyncMappers.toFirestoreDocId(category.id)
            val docRef = userDoc(uid).collection("categories").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.update(CloudSyncMappers.categoryToUpdateMap(category)).await()
            } else {
                docRef.set(CloudSyncMappers.categoryToCreateMap(category, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun upsertActivity(record: ActivityRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/activities"
        return try {
            val uid = requireUserId()
            val docId = CloudSyncMappers.toFirestoreDocId(record.id)
            val docRef = userDoc(uid).collection("activities").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.update(CloudSyncMappers.activityToUpdateMap(record)).await()
            } else {
                docRef.set(CloudSyncMappers.activityToCreateMap(record, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun upsertEvent(entry: EventEntry): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/events"
        return try {
            val uid = requireUserId()
            val docId = CloudSyncMappers.toFirestoreDocId(entry.id)
            val docRef = userDoc(uid).collection("events").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.update(CloudSyncMappers.eventToUpdateMap(entry)).await()
            } else {
                docRef.set(CloudSyncMappers.eventToCreateMap(entry, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteFamily(familyDocId: String): Result<Unit> {
        return deleteDoc("families", familyDocId)
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        return deleteDoc("categories", categoryId)
    }

    suspend fun deleteActivity(activityId: String): Result<Unit> {
        return deleteDoc("activities", activityId)
    }

    suspend fun deleteEvent(eventId: String): Result<Unit> {
        return deleteDoc("events", eventId)
    }

    suspend fun upsertDueAccount(account: DueAccount): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dueAccounts"
        return try {
            val uid = requireUserId()
            val docId = CloudSyncMappers.toFirestoreDocId(account.id)
            val docRef = userDoc(uid).collection("dueAccounts").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.update(CloudSyncMappers.dueAccountToUpdateMap(account)).await()
            } else {
                docRef.set(CloudSyncMappers.dueAccountToCreateMap(account, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun upsertDueTransaction(tx: DueTransaction): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dueTransactions"
        return try {
            val uid = requireUserId()
            val docId = CloudSyncMappers.toFirestoreDocId(tx.id)
            val docRef = userDoc(uid).collection("dueTransactions").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.update(CloudSyncMappers.dueTransactionToUpdateMap(tx)).await()
            } else {
                docRef.set(CloudSyncMappers.dueTransactionToCreateMap(tx, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteDueTransaction(txId: String): Result<Unit> {
        return deleteDoc("dueTransactions", txId)
    }

    suspend fun upsertNote(note: NoteItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val docId = CloudSyncMappers.toFirestoreDocId(note.id)
            val docRef = userDoc(uid).collection("notes").document(docId)
            docPath = docRef.path
            if (docRef.get().await().exists()) {
                docRef.update(CloudSyncMappers.noteToUpdateMap(note)).await()
            } else {
                docRef.set(CloudSyncMappers.noteToCreateMap(note, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        return deleteDoc("notes", noteId)
    }

    suspend fun deleteDueAccountAndTransactions(
        accountId: String,
        transactionIds: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("User not signed in."))
        }
        return try {
            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            val accDocId = CloudSyncMappers.toFirestoreDocId(accountId)
            transactionIds.filter { it.isNotBlank() }.distinct().forEach { rawTxId ->
                val ref = userDoc(uid).collection("dueTransactions")
                    .document(CloudSyncMappers.toFirestoreDocId(rawTxId))
                ops.add { it.delete(ref) }
            }
            // Also delete any remote transactions referencing this accountId in case some weren't passed
            val extraRemoteTxs = userDoc(uid).collection("dueTransactions")
                .whereEqualTo("accountId", accDocId)
                .get()
                .await()
            extraRemoteTxs.documents.forEach { doc ->
                ops.add { it.delete(doc.reference) }
            }
            val accRef = userDoc(uid).collection("dueAccounts").document(accDocId)
            ops.add { it.delete(accRef) }

            for (chunk in ops.chunked(BATCH_LIMIT)) {
                val batch = db.batch()
                chunk.forEach { it(batch) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/dueAccounts/$accountId", auth)
            Result.failure(e)
        }
    }

    suspend fun deleteEventGroup(activityIds: List<String>, eventIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("User not signed in."))
        }
        return try {
            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            activityIds.filter { it.isNotBlank() }.forEach { rawId ->
                val ref = userDoc(uid).collection("activities").document(CloudSyncMappers.toFirestoreDocId(rawId))
                ops.add { it.delete(ref) }
            }
            eventIds.filter { it.isNotBlank() }.forEach { rawId ->
                val ref = userDoc(uid).collection("events").document(CloudSyncMappers.toFirestoreDocId(rawId))
                ops.add { it.delete(ref) }
            }
            for (chunk in ops.chunked(BATCH_LIMIT)) {
                val batch = db.batch()
                chunk.forEach { it(batch) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    suspend fun renameEventGroup(
        activityIds: List<String>,
        eventIds: List<String>,
        newTitle: String,
        updatedAtMillis: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("User not signed in."))
        }
        val cleanTitle = newTitle.trim().replace(Regex("\\s+"), " ").take(120)
        return try {
            for (rawId in activityIds.filter { it.isNotBlank() }) {
                val ref = userDoc(uid).collection("activities").document(CloudSyncMappers.toFirestoreDocId(rawId))
                if (ref.get().await().exists()) {
                    ref.update(
                        mapOf(
                            "eventDetail" to cleanTitle,
                            "updatedAtMillis" to updatedAtMillis,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            for (rawId in eventIds.filter { it.isNotBlank() }) {
                val ref = userDoc(uid).collection("events").document(CloudSyncMappers.toFirestoreDocId(rawId))
                if (ref.get().await().exists()) {
                    ref.update(
                        mapOf(
                            "title" to cleanTitle,
                            "updatedAtMillis" to updatedAtMillis,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid", auth)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collectionName: String, rawId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName"
        return try {
            val uid = requireUserId()
            require(rawId.isNotBlank()) { "Document ID cannot be blank." }
            val docRef = userDoc(uid).collection(collectionName)
                .document(CloudSyncMappers.toFirestoreDocId(rawId))
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath, auth)
            Result.failure(e)
        }
    }

    private companion object {
        const val BATCH_LIMIT = 400
    }
}
