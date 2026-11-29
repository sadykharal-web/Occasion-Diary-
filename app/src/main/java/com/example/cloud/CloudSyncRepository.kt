package com.example.cloud

import android.content.Context
import com.example.R
import com.example.cloud.CloudSyncMappers.toActivityCategoryOrNull
import com.example.cloud.CloudSyncMappers.toActivityRecordOrNull
import com.example.cloud.CloudSyncMappers.toEventEntryOrNull
import com.example.cloud.CloudSyncMappers.toFamilyProfileOrNull
import com.example.data.ActivityCategory
import com.example.data.ActivityRecord
import com.example.data.EventEntry
import com.example.data.FamilyProfile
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

        emitAll(
            combine(familiesFlow, categoriesFlow, activitiesFlow, eventsFlow) { fams, cats, acts, evts ->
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

            val fams = famSnap.documents.mapNotNull { it.toFamilyProfileOrNull() }
            val cats = catSnap.documents.mapNotNull { it.toActivityCategoryOrNull() }
            val acts = actSnap.documents.mapNotNull { it.toActivityRecordOrNull() }
            val evts = evtSnap.documents.mapNotNull { it.toEventEntryOrNull() }

            Result.success(
                CloudBundle(
                    families = fams,
                    categories = cats,
                    activities = acts,
                    events = evts,
                    existingFamilyIds = famSnap.documents.map { it.id }.toSet(),
                    existingCategoryIds = catSnap.documents.map { it.id }.toSet(),
                    existingActivityIds = actSnap.documents.map { it.id }.toSet(),
                    existingEventIds = evtSnap.documents.map { it.id }.toSet()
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
        events: List<EventEntry>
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
                existingCloud = cloudBundle
            )
            pushItemsInBatches(
                uid = uid,
                families = backupPlan.families,
                categories = backupPlan.categories,
                activities = backupPlan.activities,
                events = backupPlan.events,
                existingFamilyIds = cloudBundle.existingFamilyIds,
                existingCategoryIds = cloudBundle.existingCategoryIds,
                existingActivityIds = cloudBundle.existingActivityIds,
                existingEventIds = cloudBundle.existingEventIds,
                deleteFamilyIds = backupPlan.duplicateCloudFamilyIdsToDelete,
                deleteCategoryIds = backupPlan.duplicateCloudCategoryIdsToDelete
            )
            Result.success(
                backupPlan.families.size +
                    backupPlan.categories.size +
                    backupPlan.activities.size +
                    backupPlan.events.size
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
        duplicateCategoryIds: List<String>
    ): Result<Int> {
        if (duplicateFamilyIds.isEmpty() && duplicateCategoryIds.isEmpty()) {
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
                deleteCategoryIds = duplicateCategoryIds
            )
            Result.success(duplicateFamilyIds.size + duplicateCategoryIds.size)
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
            val collections = listOf("activities", "events", "families", "categories")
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
                existingFamilyIds = existingCloud.existingFamilyIds,
                existingCategoryIds = existingCloud.existingCategoryIds,
                existingActivityIds = existingCloud.existingActivityIds,
                existingEventIds = existingCloud.existingEventIds,
                deleteFamilyIds = diff.cloudFamilyIdsToDelete,
                deleteCategoryIds = diff.cloudCategoryIdsToDelete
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
        deleteFamilyIds: List<String> = emptyList(),
        deleteCategoryIds: List<String> = emptyList()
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
