package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class ActivityDirection(val wireValue: String, val displayLabel: String, val shortLabel: String) {
    IN("IN", "In (Received)", "In"),
    OUT("OUT", "Out (Given)", "Out");

    companion object {
        fun fromWire(raw: String?): ActivityDirection {
            return entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: OUT
        }
    }
}

data class FamilyProfile(
    val id: String = "",
    val userId: String = "local",
    val familyId: String = "",
    val name: String = "",
    val fatherName: String = "",
    val address: String = "",
    val phone: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class FamilyIdentityResolution(
    val familyProfile: FamilyProfile,
    val matchedExisting: Boolean
)

/**
 * Enforces 3-field family identity:
 * A family is considered the same ONLY when normalized (Name, Father's Name, Address) match.
 * Every distinct (Name, Father's Name, Address) family receives a unique Family Number (FN).
 */
object FamilyIdentityMatcher {
    fun normalizeField(value: String): String {
        return value.trim().replace(Regex("\\s+"), " ").lowercase()
    }

    fun matchesThreeFields(
        family: FamilyProfile,
        name: String,
        fatherName: String,
        address: String
    ): Boolean {
        return normalizeField(family.name) == normalizeField(name) &&
            normalizeField(family.fatherName) == normalizeField(fatherName) &&
            normalizeField(family.address) == normalizeField(address)
    }

    fun findMatchingFamily(
        families: List<FamilyProfile>,
        name: String,
        fatherName: String,
        address: String
    ): FamilyProfile? {
        if (normalizeField(name).isEmpty()) return null
        return families.firstOrNull { matchesThreeFields(it, name, fatherName, address) }
    }

    fun nextUniqueFamilyNumber(
        existingFamilies: List<FamilyProfile>,
        existingActivities: List<ActivityRecord> = emptyList()
    ): String {
        val usedNumbers = (existingFamilies.mapNotNull { it.familyId.trim().toIntOrNull() } +
            existingActivities.mapNotNull { it.familyId.trim().toIntOrNull() }).toSet()
        var candidate = (usedNumbers.maxOrNull() ?: 0) + 1
        while (candidate in usedNumbers) {
            candidate++
        }
        return candidate.toString()
    }

    fun isFnUsedByDifferentFamily(
        candidateFn: String,
        targetFamilyDocId: String?,
        existingFamilies: List<FamilyProfile>
    ): Boolean {
        val cleanFn = candidateFn.trim()
        if (cleanFn.isEmpty()) return true
        return existingFamilies.any { fam ->
            fam.id != targetFamilyDocId && fam.familyId.trim().equals(cleanFn, ignoreCase = true)
        }
    }

    fun resolveForActivity(
        name: String,
        fatherName: String,
        address: String,
        requestedFn: String,
        existingFamilies: List<FamilyProfile>,
        existingActivities: List<ActivityRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): FamilyIdentityResolution {
        val cleanName = name.trim().take(100)
        val cleanFather = fatherName.trim().take(100)
        val cleanAddress = address.trim().take(200)
        val cleanFn = requestedFn.trim().take(40)

        val matched = findMatchingFamily(existingFamilies, cleanName, cleanFather, cleanAddress)
        if (matched != null) {
            val resolvedFn = matched.familyId.trim().takeIf { it.isNotEmpty() }
                ?: if (cleanFn.isNotEmpty() && !isFnUsedByDifferentFamily(cleanFn, matched.id, existingFamilies)) {
                    cleanFn
                } else {
                    nextUniqueFamilyNumber(existingFamilies, existingActivities)
                }

            val updatedProfile = matched.copy(
                familyId = resolvedFn,
                name = cleanName,
                fatherName = cleanFather.ifEmpty { matched.fatherName },
                address = cleanAddress.ifEmpty { matched.address },
                updatedAtMillis = nowMillis
            )
            return FamilyIdentityResolution(
                familyProfile = updatedProfile,
                matchedExisting = true
            )
        }

        val uniqueFn = if (cleanFn.isNotEmpty() && !isFnUsedByDifferentFamily(cleanFn, null, existingFamilies)) {
            cleanFn
        } else {
            nextUniqueFamilyNumber(existingFamilies, existingActivities)
        }
        val newProfile = FamilyProfile(
            id = UUID.randomUUID().toString(),
            userId = "local",
            familyId = uniqueFn,
            name = cleanName,
            fatherName = cleanFather,
            address = cleanAddress,
            phone = null,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
        return FamilyIdentityResolution(
            familyProfile = newProfile,
            matchedExisting = false
        )
    }

    fun activityBelongsToFamily(
        activity: ActivityRecord,
        family: FamilyProfile
    ): Boolean {
        if (!activity.familyDocId.isNullOrBlank()) {
            return activity.familyDocId == family.id
        }
        if (matchesThreeFields(family, activity.name, activity.fatherName, activity.address)) {
            return true
        }
        return activity.familyId.isNotBlank() &&
            family.familyId.isNotBlank() &&
            activity.familyId.trim().equals(family.familyId.trim(), ignoreCase = true) &&
            normalizeField(activity.name) == normalizeField(family.name)
    }

    fun areSameFamilyRecord(a: FamilyProfile, b: FamilyProfile): Boolean {
        val idA = a.id.trim()
        val idB = b.id.trim()
        if (idA.isNotEmpty() && idA == idB) return true

        val normNameA = normalizeField(a.name)
        val normNameB = normalizeField(b.name)
        if (normNameA.isEmpty() || normNameA != normNameB) return false

        val normFatherA = normalizeField(a.fatherName)
        val normFatherB = normalizeField(b.fatherName)
        val normAddressA = normalizeField(a.address)
        val normAddressB = normalizeField(b.address)

        if (normFatherA == normFatherB && normAddressA == normAddressB) {
            return true
        }

        val normFnA = normalizeField(a.familyId)
        val normFnB = normalizeField(b.familyId)
        if (normFnA.isNotEmpty() && normFnA == normFnB) {
            val fatherCompatible = normFatherA.isEmpty() || normFatherB.isEmpty() || normFatherA == normFatherB
            val addressCompatible = normAddressA.isEmpty() || normAddressB.isEmpty() || normAddressA == normAddressB
            if (fatherCompatible && addressCompatible) {
                return true
            }
        }
        return false
    }

    data class FamilyDeduplicationPlan(
        val canonicalFamilies: List<FamilyProfile>,
        val duplicateIdsToDelete: List<String>,
        val duplicateIdToKeeperId: Map<String, String>,
        val updatedCanonicalFamilies: List<FamilyProfile>,
        val updatedActivities: List<ActivityRecord>,
        val updatedEvents: List<EventEntry>
    )

    data class CategoryDeduplicationPlan(
        val canonicalCategories: List<ActivityCategory>,
        val duplicateIdsToDelete: List<String>,
        val duplicateIdToKeeperId: Map<String, String>
    )

    fun planFamilyDeduplication(
        families: List<FamilyProfile>,
        activities: List<ActivityRecord> = emptyList(),
        events: List<EventEntry> = emptyList(),
        preferredIds: Set<String> = emptySet(),
        idNormalizer: (String) -> String = { it.trim() }
    ): FamilyDeduplicationPlan {
        if (families.isEmpty()) {
            return FamilyDeduplicationPlan(
                canonicalFamilies = emptyList(),
                duplicateIdsToDelete = emptyList(),
                duplicateIdToKeeperId = emptyMap(),
                updatedCanonicalFamilies = emptyList(),
                updatedActivities = emptyList(),
                updatedEvents = emptyList()
            )
        }

        val activityCountByDocId = activities
            .mapNotNull { it.familyDocId?.trim()?.takeIf(String::isNotEmpty) }
            .groupingBy { idNormalizer(it) }
            .eachCount()

        val clusters = mutableListOf<MutableList<FamilyProfile>>()
        val clustersByName = linkedMapOf<String, MutableList<MutableList<FamilyProfile>>>()

        families.forEach { fam ->
            val cleanName = normalizeField(fam.name)
            if (cleanName.isEmpty()) return@forEach
            val bucket = clustersByName.getOrPut(cleanName) { mutableListOf() }
            val existingCluster = bucket.firstOrNull { cluster ->
                cluster.any { member -> areSameFamilyRecord(member, fam) }
            }
            if (existingCluster != null) {
                existingCluster.add(fam)
            } else {
                val created = mutableListOf(fam)
                bucket.add(created)
                clusters.add(created)
            }
        }

        val canonicalFamilies = mutableListOf<FamilyProfile>()
        val duplicateIdsToDelete = mutableListOf<String>()
        val duplicateIdToKeeperId = linkedMapOf<String, String>()
        val updatedCanonicalFamilies = mutableListOf<FamilyProfile>()

        clusters.forEach { cluster ->
            val sortedCluster = cluster.sortedWith(
                compareByDescending<FamilyProfile> { fam ->
                    fam.id in preferredIds || idNormalizer(fam.id) in preferredIds
                }
                    .thenByDescending { fam ->
                        val normId = idNormalizer(fam.id)
                        (activityCountByDocId[normId] ?: 0)
                    }
                    .thenByDescending { fam -> fam.familyId.isNotBlank() }
                    .thenByDescending { fam ->
                        (if (fam.fatherName.isNotBlank()) 1 else 0) +
                            (if (fam.address.isNotBlank()) 1 else 0) +
                            (if (!fam.phone.isNullOrBlank()) 1 else 0)
                    }
                    .thenByDescending { it.updatedAtMillis }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
            val keeper = sortedCluster.first()
            val mergedFamilyId = keeper.familyId.trim().takeIf { it.isNotEmpty() }
                ?: sortedCluster.firstNotNullOfOrNull { it.familyId.trim().takeIf(String::isNotEmpty) }
                ?: ""
            val mergedFather = keeper.fatherName.trim().takeIf { it.isNotEmpty() }
                ?: sortedCluster.firstNotNullOfOrNull { it.fatherName.trim().takeIf(String::isNotEmpty) }
                ?: ""
            val mergedAddress = keeper.address.trim().takeIf { it.isNotEmpty() }
                ?: sortedCluster.firstNotNullOfOrNull { it.address.trim().takeIf(String::isNotEmpty) }
                ?: ""
            val mergedPhone = keeper.phone?.trim()?.takeIf { it.isNotEmpty() }
                ?: sortedCluster.firstNotNullOfOrNull { it.phone?.trim()?.takeIf(String::isNotEmpty) }
            val minCreatedAt = sortedCluster.minOf { it.createdAtMillis }
            val maxUpdatedAt = sortedCluster.maxOf { it.updatedAtMillis }

            val mergedKeeper = keeper.copy(
                familyId = mergedFamilyId,
                name = keeper.name.trim(),
                fatherName = mergedFather,
                address = mergedAddress,
                phone = mergedPhone,
                createdAtMillis = minCreatedAt,
                updatedAtMillis = maxUpdatedAt
            )
            canonicalFamilies.add(mergedKeeper)

            val hasDuplicates = sortedCluster.size > 1
            if (hasDuplicates || mergedKeeper != keeper) {
                if (hasDuplicates) {
                    updatedCanonicalFamilies.add(mergedKeeper)
                }
            }

            sortedCluster.drop(1).forEach { dup ->
                if (dup.id != mergedKeeper.id) {
                    duplicateIdsToDelete.add(dup.id)
                    duplicateIdToKeeperId[dup.id] = mergedKeeper.id
                    val normDupId = idNormalizer(dup.id)
                    if (normDupId.isNotEmpty() && normDupId != mergedKeeper.id) {
                        duplicateIdToKeeperId[normDupId] = mergedKeeper.id
                    }
                }
            }
        }

        val canonicalByNormId = canonicalFamilies.associateBy { idNormalizer(it.id) }
        val updatedActivities = mutableListOf<ActivityRecord>()
        activities.forEach { act ->
            val currentDocId = act.familyDocId?.trim()?.takeIf { it.isNotEmpty() }
            val remappedId = currentDocId?.let { duplicateIdToKeeperId[it] ?: duplicateIdToKeeperId[idNormalizer(it)] }
            val targetFamily = when {
                remappedId != null -> canonicalByNormId[idNormalizer(remappedId)]
                    ?: canonicalFamilies.firstOrNull { it.id == remappedId }
                currentDocId != null -> canonicalByNormId[idNormalizer(currentDocId)]
                else -> findMatchingFamily(canonicalFamilies, act.name, act.fatherName, act.address)
            }
            if (targetFamily != null) {
                val resolvedFn = targetFamily.familyId.ifBlank { act.familyId }
                if (act.familyDocId != targetFamily.id || (resolvedFn.isNotBlank() && act.familyId != resolvedFn)) {
                    updatedActivities.add(
                        act.copy(
                            familyDocId = targetFamily.id,
                            familyId = resolvedFn
                        )
                    )
                }
            }
        }

        val updatedEvents = mutableListOf<EventEntry>()
        events.forEach { evt ->
            val currentDocId = evt.familyDocId?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            val remappedId = duplicateIdToKeeperId[currentDocId] ?: duplicateIdToKeeperId[idNormalizer(currentDocId)]
            if (remappedId != null && remappedId != evt.familyDocId) {
                updatedEvents.add(evt.copy(familyDocId = remappedId))
            }
        }

        return FamilyDeduplicationPlan(
            canonicalFamilies = canonicalFamilies,
            duplicateIdsToDelete = duplicateIdsToDelete.distinct(),
            duplicateIdToKeeperId = duplicateIdToKeeperId,
            updatedCanonicalFamilies = updatedCanonicalFamilies,
            updatedActivities = updatedActivities,
            updatedEvents = updatedEvents
        )
    }

    fun planCategoryDeduplication(
        categories: List<ActivityCategory>,
        preferredIds: Set<String> = emptySet(),
        idNormalizer: (String) -> String = { it.trim() }
    ): CategoryDeduplicationPlan {
        if (categories.isEmpty()) {
            return CategoryDeduplicationPlan(emptyList(), emptyList(), emptyMap())
        }
        val grouped = linkedMapOf<String, MutableList<ActivityCategory>>()
        categories.forEach { cat ->
            val normName = normalizeField(cat.name)
            if (normName.isEmpty()) return@forEach
            grouped.getOrPut(normName) { mutableListOf() }.add(cat)
        }
        val canonical = mutableListOf<ActivityCategory>()
        val dupIds = mutableListOf<String>()
        val dupMap = linkedMapOf<String, String>()
        grouped.values.forEach { cluster ->
            val sorted = cluster.sortedWith(
                compareByDescending<ActivityCategory> { it.id in preferredIds || idNormalizer(it.id) in preferredIds }
                    .thenByDescending { it.id.startsWith("default_") }
                    .thenByDescending { it.updatedAtMillis }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
            val keeper = sorted.first()
            canonical.add(keeper)
            sorted.drop(1).forEach { dup ->
                if (dup.id != keeper.id) {
                    dupIds.add(dup.id)
                    dupMap[dup.id] = keeper.id
                    val normDup = idNormalizer(dup.id)
                    if (normDup.isNotEmpty() && normDup != keeper.id) {
                        dupMap[normDup] = keeper.id
                    }
                }
            }
        }
        return CategoryDeduplicationPlan(
            canonicalCategories = canonical,
            duplicateIdsToDelete = dupIds.distinct(),
            duplicateIdToKeeperId = dupMap
        )
    }
}

object ActivityIdentityMatcher {
    private fun normalizeField(value: String): String {
        return FamilyIdentityMatcher.normalizeField(value)
    }

    private fun formatDay(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis.coerceAtLeast(0L) }
        return String.format(
            Locale.ENGLISH,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun formatSavedDateTimeSecond(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis.coerceAtLeast(0L) }
        return String.format(
            Locale.ENGLISH,
            "%04d-%02d-%02d %02d:%02d:%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            cal.get(Calendar.SECOND)
        )
    }

    /**
     * Auto-saved timestamp identity key using:
     * Name + Address + Event Type + Event Name + Event Date + Auto-Saved Date & Time (second precision).
     * Returns null if the entry has no explicit saved timestamp (<= 0L).
     */
    fun saveTimestampSignature(act: ActivityRecord): String? {
        if (act.createdAtMillis <= 0L) return null
        val normName = normalizeField(act.name)
        if (normName.isEmpty()) return null
        return listOf(
            normName,
            normalizeField(act.address),
            normalizeField(act.eventType.ifBlank { "شادی" }),
            normalizeField(act.eventDetail),
            formatDay(act.eventDateMillis),
            formatSavedDateTimeSecond(act.createdAtMillis)
        ).joinToString("|")
    }

    /**
     * Full content signature used as fallback when an imported legacy backup has no SavedDate/SavedTime.
     */
    fun contentSignature(act: ActivityRecord): String {
        return listOf(
            normalizeField(act.name),
            normalizeField(act.fatherName),
            normalizeField(act.address),
            formatDay(act.eventDateMillis),
            normalizeField(act.eventType.ifBlank { "شادی" }),
            normalizeField(act.eventDetail),
            ActivityDirection.fromWire(act.direction).wireValue,
            act.cashAmount.coerceIn(0L, 1_000_000_000L).toString(),
            act.haarAmount.coerceIn(0L, 1_000_000_000L).toString(),
            act.salamiAmount.coerceIn(0L, 1_000_000_000L).toString(),
            act.neondraAmount.coerceIn(0L, 1_000_000_000L).toString(),
            normalizeField(act.homeItems)
        ).joinToString("|")
    }

    data class ActivityDeduplicationPlan(
        val canonicalActivities: List<ActivityRecord>,
        val duplicateIdsToDelete: List<String>
    )

    /**
     * Identifies exact local duplicate entries sharing both saveTimestampSignature and full contentSignature.
     */
    fun planActivityDeduplication(activities: List<ActivityRecord>): ActivityDeduplicationPlan {
        if (activities.size <= 1) {
            return ActivityDeduplicationPlan(canonicalActivities = activities, duplicateIdsToDelete = emptyList())
        }
        val grouped = linkedMapOf<String, MutableList<ActivityRecord>>()
        val ungrouped = mutableListOf<ActivityRecord>()
        activities.forEach { act ->
            val saveSig = saveTimestampSignature(act)
            if (saveSig != null) {
                val strictKey = "$saveSig||${contentSignature(act)}"
                grouped.getOrPut(strictKey) { mutableListOf() }.add(act)
            } else {
                ungrouped.add(act)
            }
        }
        val canonical = mutableListOf<ActivityRecord>()
        val dupIds = mutableListOf<String>()
        grouped.values.forEach { cluster ->
            val sorted = cluster.sortedWith(
                compareByDescending<ActivityRecord> { !it.familyDocId.isNullOrBlank() }
                    .thenByDescending { it.reminderEnabled }
                    .thenByDescending { it.updatedAtMillis }
                    .thenBy { it.createdAtMillis }
                    .thenBy { it.id }
            )
            canonical.add(sorted.first())
            sorted.drop(1).forEach { dup ->
                if (dup.id.isNotBlank()) dupIds.add(dup.id)
            }
        }
        canonical.addAll(ungrouped)
        return ActivityDeduplicationPlan(
            canonicalActivities = canonical,
            duplicateIdsToDelete = dupIds.distinct()
        )
    }
}

data class ActivityCategory(
    val id: String = "",
    val userId: String = "local",
    val name: String = "",
    val colorHex: String = "#0F5C4D",
    val iconKey: String = "celebration",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val parsedColor: Color
        get() = CategoryStyleCatalog.parseColorOrDefault(colorHex)

    val parsedIcon: ImageVector
        get() = CategoryStyleCatalog.iconForKey(iconKey)
}

data class ActivityRecord(
    val id: String = "",
    val userId: String = "local",
    val familyDocId: String? = null,
    val familyId: String = "",
    val name: String = "",
    val fatherName: String = "",
    val address: String = "",
    val eventType: String = "",
    val eventDetail: String = "",
    val eventDateMillis: Long = System.currentTimeMillis(),
    val direction: String = ActivityDirection.OUT.wireValue,
    val homeItems: String = "",
    val cashAmount: Long = 0L,
    val haarAmount: Long = 0L,
    val salamiAmount: Long = 0L,
    val neondraAmount: Long = 0L,
    val reminderEnabled: Boolean = false,
    val reminderAtMillis: Long = 0L,
    val reminderMinutesBefore: Long = 0L,
    val calendarSynced: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val parsedDirection: ActivityDirection
        get() = ActivityDirection.fromWire(direction)

    val totalAmount: Long
        get() = cashAmount + haarAmount + salamiAmount + neondraAmount
}

data class EventEntry(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val description: String = "",
    val eventDateMillis: Long = System.currentTimeMillis(),
    val category: String = "شادی",
    val location: String = "",
    val familyDocId: String? = null,
    val familyName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CategoryColorOption(val hex: String, val label: String)
data class CategoryIconOption(val key: String, val label: String, val icon: ImageVector)
data class DefaultCategorySeed(val name: String, val colorHex: String, val iconKey: String)

object CategoryStyleCatalog {
    val COLOR_PALETTE = listOf(
        CategoryColorOption("#0F5C4D", "Emerald"),
        CategoryColorOption("#B87314", "Gold"),
        CategoryColorOption("#B83B2B", "Crimson"),
        CategoryColorOption("#1976D2", "Royal Blue"),
        CategoryColorOption("#6A4C93", "Plum"),
        CategoryColorOption("#00897B", "Teal"),
        CategoryColorOption("#D81B60", "Rose"),
        CategoryColorOption("#5D4037", "Umber"),
        CategoryColorOption("#2E7D32", "Forest"),
        CategoryColorOption("#EF6C00", "Amber"),
        CategoryColorOption("#28666E", "Deep Cyan"),
        CategoryColorOption("#455A64", "Slate")
    )

    val ICON_OPTIONS = listOf(
        CategoryIconOption("celebration", "Wedding / Party", Icons.Rounded.Celebration),
        CategoryIconOption("favorite", "Joy & Gift", Icons.Rounded.Favorite),
        CategoryIconOption("groups", "Family", Icons.Rounded.Groups),
        CategoryIconOption("mosque", "Religious / Condolence", Icons.Rounded.Mosque),
        CategoryIconOption("work", "Work / Meeting", Icons.Rounded.Work),
        CategoryIconOption("payments", "Neondra / Cash", Icons.Rounded.AccountBalanceWallet),
        CategoryIconOption("restaurant", "Dinner / Walima", Icons.Rounded.Restaurant),
        CategoryIconOption("shopping", "Gifts / Shopping", Icons.Rounded.ShoppingBag),
        CategoryIconOption("home", "Home", Icons.Rounded.Home),
        CategoryIconOption("school", "Education", Icons.Rounded.School),
        CategoryIconOption("medical", "Health", Icons.Rounded.MedicalServices),
        CategoryIconOption("flight", "Travel", Icons.Rounded.Flight),
        CategoryIconOption("sparkles", "Special Occasion", Icons.Rounded.AutoAwesome),
        CategoryIconOption("event", "General Event", Icons.Rounded.Event)
    )

    val DEFAULT_SEEDS = listOf(
        DefaultCategorySeed("شادی", "#D81B60", "celebration"),
        DefaultCategorySeed("نکاح", "#0F5C4D", "mosque"),
        DefaultCategorySeed("عقیقہ", "#00897B", "favorite"),
        DefaultCategorySeed("سالگرہ", "#6A4C93", "celebration")
    )

    private val LEGACY_SEEDS = listOf(
        DefaultCategorySeed("Aqiqah", "#00897B", "favorite"),
        DefaultCategorySeed("Birthday", "#6A4C93", "celebration"),
        DefaultCategorySeed("Shadi", "#D81B60", "celebration"),
        DefaultCategorySeed("Nikah", "#0F5C4D", "mosque"),
        DefaultCategorySeed("Wedding", "#D81B60", "celebration"),
        DefaultCategorySeed("Walima", "#0F5C4D", "restaurant"),
        DefaultCategorySeed("Neondra", "#0F5C4D", "payments"),
        DefaultCategorySeed("Gathering", "#B87314", "sparkles"),
        DefaultCategorySeed("Condolence", "#455A64", "mosque"),
        DefaultCategorySeed("Meeting", "#1976D2", "work"),
        DefaultCategorySeed("Personal", "#5D4037", "home"),
        DefaultCategorySeed("ولیمہ", "#0F5C4D", "restaurant"),
        DefaultCategorySeed("نیوندرا", "#0F5C4D", "payments"),
        DefaultCategorySeed("دعوت / تقریب", "#B87314", "sparkles"),
        DefaultCategorySeed("تعزیت / فوتگی", "#455A64", "mosque"),
        DefaultCategorySeed("میٹنگ", "#1976D2", "work"),
        DefaultCategorySeed("ذاتی", "#5D4037", "home")
    )

    fun parseColorOrDefault(hex: String?): Color {
        if (hex.isNullOrBlank()) return Color(0xFF0F5C4D)
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            Color(0xFF0F5C4D)
        }
    }

    fun iconForKey(key: String?): ImageVector {
        return ICON_OPTIONS.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Event
    }

    fun fallbackSeedFor(eventName: String): DefaultCategorySeed? {
        val clean = eventName.trim()
        return DEFAULT_SEEDS.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            ?: LEGACY_SEEDS.firstOrNull { it.name.equals(clean, ignoreCase = true) }
    }
}

data class DropdownCatalog(
    val families: List<FamilyProfile> = emptyList(),
    val categories: List<ActivityCategory> = emptyList(),
    val names: List<String> = emptyList(),
    val familyIds: List<String> = emptyList(),
    val addresses: List<String> = emptyList(),
    val fatherNames: List<String> = emptyList(),
    val eventTypes: List<String> = DEFAULT_EVENT_TYPES,
    val nextSuggestedFamilyId: String = "1"
) {
    fun resolveCategoryVisual(eventName: String): Pair<Color, ImageVector> {
        val custom = categories.firstOrNull { it.name.equals(eventName.trim(), ignoreCase = true) }
        if (custom != null) {
            return custom.parsedColor to custom.parsedIcon
        }
        val seed = CategoryStyleCatalog.fallbackSeedFor(eventName)
        if (seed != null) {
            return CategoryStyleCatalog.parseColorOrDefault(seed.colorHex) to
                CategoryStyleCatalog.iconForKey(seed.iconKey)
        }
        return Color(0xFF0F5C4D) to Icons.Rounded.Event
    }

    companion object {
        val DEFAULT_EVENT_TYPES = CategoryStyleCatalog.DEFAULT_SEEDS.map { it.name }
    }
}

data class LedgerSummary(
    val totalIn: Long = 0L,
    val totalOut: Long = 0L,
    val netBalance: Long = 0L,
    val totalEntries: Int = 0,
    val activeRemindersCount: Int = 0,
    val totalFamiliesCount: Int = 0,
    val totalCategoriesCount: Int = 0,
    val totalEventsCount: Int = 0
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
