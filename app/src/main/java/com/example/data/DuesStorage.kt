package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

enum class DueTransactionType(val wireValue: String) {
    YOU_GAVE("YOU_GAVE"),
    YOU_GOT("YOU_GOT");

    companion object {
        fun fromWire(raw: String?): DueTransactionType {
            return entries.firstOrNull { it.wireValue.equals(raw?.trim(), ignoreCase = true) } ?: YOU_GAVE
        }
    }
}

data class DueAccount(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class DueTransaction(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val accountId: String = "",
    val type: DueTransactionType = DueTransactionType.YOU_GAVE,
    val amount: Long = 0L,
    val note: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val receiptPath: String = ""
)

data class DueAccountSummary(
    val account: DueAccount,
    val transactions: List<DueTransaction>,
    val totalGave: Long,
    val totalGot: Long,
    val netBalance: Long,
    val lastActivityMillis: Long
)

data class DuesOverallSummary(
    val totalToGet: Long = 0L,
    val totalToGive: Long = 0L,
    val netBalance: Long = 0L,
    val accountsCount: Int = 0,
    val transactionsCount: Int = 0,
    val settledCount: Int = 0
)

data class DuesKhataSnapshot(
    val accounts: List<DueAccount> = emptyList(),
    val transactions: List<DueTransaction> = emptyList()
)

data class DueAccountsDeduplicationPlan(
    val canonicalAccounts: List<DueAccount>,
    val updatedTransactions: List<DueTransaction>,
    val duplicateIdToKeeperId: Map<String, String>,
    val duplicateIdsToDelete: List<String>
)

data class DueTransactionsDeduplicationPlan(
    val canonicalTransactions: List<DueTransaction>,
    val duplicateIdToKeeperId: Map<String, String>,
    val duplicateIdsToDelete: List<String>
)

object DuesIdentityMatcher {
    private val MULTISPACE_REGEX = Regex("\\s+")
    private val NON_DIGITS_REGEX = Regex("[^0-9]")

    fun normalizeName(raw: String): String =
        raw.trim().replace(MULTISPACE_REGEX, " ").lowercase(Locale.ENGLISH)

    fun normalizePhoneDigits(raw: String): String =
        raw.replace(NON_DIGITS_REGEX, "")

    fun phonesMatch(phoneA: String, phoneB: String): Boolean {
        val digitsA = normalizePhoneDigits(phoneA)
        val digitsB = normalizePhoneDigits(phoneB)
        if (digitsA.isEmpty() || digitsB.isEmpty()) return true
        if (digitsA == digitsB) return true
        return digitsA.length >= 9 && digitsB.length >= 9 &&
            digitsA.takeLast(10) == digitsB.takeLast(10)
    }

    fun areSameDueAccount(a: DueAccount, b: DueAccount): Boolean {
        val nameA = normalizeName(a.name)
        val nameB = normalizeName(b.name)
        if (nameA.isEmpty() || nameA != nameB) return false
        return phonesMatch(a.phone, b.phone)
    }

    fun transactionSignature(tx: DueTransaction): String {
        return listOf(
            tx.accountId.trim(),
            tx.type.wireValue,
            tx.amount.coerceAtLeast(0L).toString(),
            tx.dateMillis.coerceAtLeast(0L).toString(),
            tx.createdAtMillis.coerceAtLeast(0L).toString()
        ).joinToString("|")
    }

    fun planAccountDeduplication(
        accounts: List<DueAccount>,
        transactions: List<DueTransaction>,
        preferredIds: Set<String> = emptySet(),
        idNormalizer: (String) -> String = { it }
    ): DueAccountsDeduplicationPlan {
        val canonicalAccounts = mutableListOf<DueAccount>()
        val dupIdToKeeperId = linkedMapOf<String, String>()
        val dupIdsToDelete = mutableListOf<String>()

        val sorted = accounts.sortedWith(
            compareByDescending<DueAccount> { it.id in preferredIds || idNormalizer(it.id) in preferredIds }
                .thenByDescending { it.phone.isNotBlank() }
                .thenByDescending { it.updatedAtMillis }
                .thenBy { it.createdAtMillis }
        )

        for (account in sorted) {
            val existingIdx = canonicalAccounts.indexOfFirst { existing ->
                idNormalizer(existing.id) == idNormalizer(account.id) || areSameDueAccount(existing, account)
            }
            if (existingIdx < 0) {
                canonicalAccounts.add(account)
            } else {
                val keeper = canonicalAccounts[existingIdx]
                val keeperId = idNormalizer(keeper.id)
                val dupId = idNormalizer(account.id)
                if (account.id.isNotBlank() && account.id != keeper.id) {
                    dupIdToKeeperId[account.id] = keeper.id
                }
                if (dupId.isNotBlank() && dupId != keeperId) {
                    dupIdToKeeperId[dupId] = keeperId
                    dupIdsToDelete.add(dupId)
                }
                val merged = keeper.copy(
                    phone = keeper.phone.ifBlank { account.phone },
                    note = keeper.note.ifBlank { account.note },
                    createdAtMillis = minOf(keeper.createdAtMillis, account.createdAtMillis),
                    updatedAtMillis = maxOf(keeper.updatedAtMillis, account.updatedAtMillis)
                )
                canonicalAccounts[existingIdx] = merged
            }
        }

        val updatedTxs = transactions.map { tx ->
            val remapped = dupIdToKeeperId[tx.accountId] ?: dupIdToKeeperId[idNormalizer(tx.accountId)]
            if (remapped != null && remapped != tx.accountId) {
                tx.copy(accountId = remapped)
            } else {
                tx
            }
        }

        return DueAccountsDeduplicationPlan(
            canonicalAccounts = canonicalAccounts,
            updatedTransactions = updatedTxs,
            duplicateIdToKeeperId = dupIdToKeeperId,
            duplicateIdsToDelete = dupIdsToDelete.distinct()
        )
    }

    fun planTransactionDeduplication(
        transactions: List<DueTransaction>,
        preferredIds: Set<String> = emptySet(),
        idNormalizer: (String) -> String = { it }
    ): DueTransactionsDeduplicationPlan {
        val canonical = mutableListOf<DueTransaction>()
        val seenIds = HashMap<String, DueTransaction>()
        val seenSigs = HashMap<String, DueTransaction>()
        val dupIdToKeeperId = linkedMapOf<String, String>()
        val dupIdsToDelete = mutableListOf<String>()

        val sorted = transactions.sortedWith(
            compareByDescending<DueTransaction> { it.id in preferredIds || idNormalizer(it.id) in preferredIds }
                .thenByDescending { it.updatedAtMillis }
                .thenBy { it.createdAtMillis }
        )

        for (tx in sorted) {
            val normId = idNormalizer(tx.id)
            val sig = transactionSignature(tx)
            val keeper = seenIds[normId] ?: seenSigs[sig]
            if (keeper == null) {
                canonical.add(tx)
                if (normId.isNotBlank()) seenIds[normId] = tx
                seenSigs[sig] = tx
            } else {
                if (keeper.receiptPath.isBlank() && tx.receiptPath.isNotBlank()) {
                    val idx = canonical.indexOfFirst { it.id == keeper.id }
                    if (idx >= 0) {
                        val updatedKeeper = canonical[idx].copy(receiptPath = tx.receiptPath)
                        canonical[idx] = updatedKeeper
                        val keeperNorm = idNormalizer(keeper.id)
                        if (keeperNorm.isNotBlank()) seenIds[keeperNorm] = updatedKeeper
                        seenSigs[sig] = updatedKeeper
                    }
                }
                val keeperNormId = idNormalizer(keeper.id)
                if (tx.id.isNotBlank() && tx.id != keeper.id) {
                    dupIdToKeeperId[tx.id] = keeper.id
                }
                if (normId.isNotBlank() && normId != keeperNormId) {
                    dupIdToKeeperId[normId] = keeperNormId
                    dupIdsToDelete.add(normId)
                }
            }
        }

        return DueTransactionsDeduplicationPlan(
            canonicalTransactions = canonical,
            duplicateIdToKeeperId = dupIdToKeeperId,
            duplicateIdsToDelete = dupIdsToDelete.distinct()
        )
    }

    fun applyCloudSyncToSnapshot(
        current: DuesKhataSnapshot,
        accountsToPull: List<DueAccount>,
        transactionsToPull: List<DueTransaction>,
        localAccountIdRemaps: Map<String, String>,
        localTransactionIdRemaps: Map<String, String>,
        idNormalizer: (String) -> String = { it }
    ): DuesKhataSnapshot {
        val workingAccounts = current.accounts.map { acc ->
            val remappedId = localAccountIdRemaps[acc.id] ?: localAccountIdRemaps[idNormalizer(acc.id)]
            if (remappedId != null && remappedId != acc.id) acc.copy(id = remappedId) else acc
        }.associateBy { idNormalizer(it.id) }.toMutableMap()

        accountsToPull.forEach { pulled ->
            workingAccounts[idNormalizer(pulled.id)] = pulled
        }

        val workingTxs = current.transactions.map { tx ->
            val remappedAccId = localAccountIdRemaps[tx.accountId]
                ?: localAccountIdRemaps[idNormalizer(tx.accountId)]
                ?: tx.accountId
            val remappedTxId = localTransactionIdRemaps[tx.id]
                ?: localTransactionIdRemaps[idNormalizer(tx.id)]
                ?: tx.id
            tx.copy(id = remappedTxId, accountId = remappedAccId)
        }.associateBy { idNormalizer(it.id) }.toMutableMap()

        transactionsToPull.forEach { pulled ->
            val mappedAccId = localAccountIdRemaps[pulled.accountId]
                ?: localAccountIdRemaps[idNormalizer(pulled.accountId)]
                ?: pulled.accountId
            val key = idNormalizer(pulled.id)
            val existingReceipt = workingTxs[key]?.receiptPath.orEmpty()
            workingTxs[key] = pulled.copy(
                accountId = mappedAccId,
                receiptPath = pulled.receiptPath.ifBlank { existingReceipt }
            )
        }

        val dedupAcc = planAccountDeduplication(
            accounts = workingAccounts.values.toList(),
            transactions = workingTxs.values.toList(),
            idNormalizer = idNormalizer
        )
        val validAccIds = dedupAcc.canonicalAccounts.map { it.id }.toSet()
        val dedupTx = planTransactionDeduplication(
            transactions = dedupAcc.updatedTransactions.filter { it.accountId in validAccIds },
            idNormalizer = idNormalizer
        )
        return DuesKhataSnapshot(
            accounts = dedupAcc.canonicalAccounts,
            transactions = dedupTx.canonicalTransactions
        )
    }

    fun mergeCloudIntoSnapshot(
        current: DuesKhataSnapshot,
        cloudAccounts: List<DueAccount>,
        cloudTransactions: List<DueTransaction>,
        idNormalizer: (String) -> String = { it }
    ): Pair<DuesKhataSnapshot, Int> {
        val accDedup = planAccountDeduplication(
            accounts = current.accounts + cloudAccounts,
            transactions = current.transactions + cloudTransactions,
            preferredIds = current.accounts.map { it.id }.toSet(),
            idNormalizer = idNormalizer
        )
        val validAccIds = accDedup.canonicalAccounts.map { it.id }.toSet()
        val txDedup = planTransactionDeduplication(
            transactions = accDedup.updatedTransactions.filter { it.accountId in validAccIds },
            preferredIds = current.transactions.map { it.id }.toSet(),
            idNormalizer = idNormalizer
        )
        val merged = DuesKhataSnapshot(
            accounts = accDedup.canonicalAccounts,
            transactions = txDedup.canonicalTransactions
        )
        val restoredEstimate = (cloudAccounts.size + cloudTransactions.size)
            .coerceAtMost(merged.accounts.size + merged.transactions.size)
        return merged to restoredEstimate
    }

    fun replaceSnapshotFromCloud(
        cloudAccounts: List<DueAccount>,
        cloudTransactions: List<DueTransaction>,
        idNormalizer: (String) -> String = { it }
    ): Pair<DuesKhataSnapshot, Int> {
        val accDedup = planAccountDeduplication(
            accounts = cloudAccounts,
            transactions = cloudTransactions,
            idNormalizer = idNormalizer
        )
        val validAccIds = accDedup.canonicalAccounts.map { it.id }.toSet()
        val txDedup = planTransactionDeduplication(
            transactions = accDedup.updatedTransactions.filter { it.accountId in validAccIds },
            idNormalizer = idNormalizer
        )
        val replaced = DuesKhataSnapshot(
            accounts = accDedup.canonicalAccounts,
            transactions = txDedup.canonicalTransactions
        )
        return replaced to (replaced.accounts.size + replaced.transactions.size)
    }
}

object DuesLedgerCalculator {
    fun summarizeAccount(
        account: DueAccount,
        allTransactions: List<DueTransaction>
    ): DueAccountSummary {
        val txs = allTransactions
            .filter { it.accountId == account.id }
            .sortedWith(compareByDescending<DueTransaction> { it.dateMillis }.thenByDescending { it.createdAtMillis })
        val totalGave = txs.filter { it.type == DueTransactionType.YOU_GAVE }.sumOf { it.amount }
        val totalGot = txs.filter { it.type == DueTransactionType.YOU_GOT }.sumOf { it.amount }
        val netBalance = totalGave - totalGot
        val lastActivity = maxOf(
            account.updatedAtMillis,
            txs.maxOfOrNull { maxOf(it.dateMillis, it.createdAtMillis) } ?: 0L
        )
        return DueAccountSummary(
            account = account,
            transactions = txs,
            totalGave = totalGave,
            totalGot = totalGot,
            netBalance = netBalance,
            lastActivityMillis = lastActivity
        )
    }

    fun summarizeAll(
        accounts: List<DueAccount>,
        transactions: List<DueTransaction>
    ): Pair<DuesOverallSummary, List<DueAccountSummary>> {
        val accountSummaries = accounts.map { summarizeAccount(it, transactions) }
        val totalToGet = accountSummaries.filter { it.netBalance > 0L }.sumOf { it.netBalance }
        val totalToGive = accountSummaries.filter { it.netBalance < 0L }.sumOf { -it.netBalance }
        val settledCount = accountSummaries.count { it.netBalance == 0L }
        val overall = DuesOverallSummary(
            totalToGet = totalToGet,
            totalToGive = totalToGive,
            netBalance = totalToGet - totalToGive,
            accountsCount = accounts.size,
            transactionsCount = transactions.size,
            settledCount = settledCount
        )
        return overall to accountSummaries
    }
}

object DuesStorage {
    private const val FILE_NAME = "dues_khata_v1.json"
    private val lock = Any()

    @Volatile
    private var initializedFromDisk = false

    private val _snapshotFlow = MutableStateFlow(DuesKhataSnapshot())
    private val pendingCloudDeleteAccountIds = LinkedHashSet<String>()
    private val pendingCloudDeleteTxIds = LinkedHashSet<String>()

    fun observeSnapshot(context: Context): StateFlow<DuesKhataSnapshot> {
        ensureLoaded(context)
        return _snapshotFlow.asStateFlow()
    }

    fun getCurrentSnapshot(context: Context): DuesKhataSnapshot {
        return ensureLoaded(context)
    }

    fun load(context: Context): DuesKhataSnapshot {
        return ensureLoaded(context)
    }

    fun save(context: Context, snapshot: DuesKhataSnapshot) {
        synchronized(lock) {
            _snapshotFlow.value = snapshot
            initializedFromDisk = true
            writeToDisk(context, snapshot)
        }
    }

    fun updateSnapshot(
        context: Context,
        transform: (DuesKhataSnapshot) -> DuesKhataSnapshot
    ): DuesKhataSnapshot {
        synchronized(lock) {
            val current = ensureLoadedLocked(context)
            val next = transform(current)
            _snapshotFlow.value = next
            initializedFromDisk = true
            writeToDisk(context, next)
            return next
        }
    }

    fun markPendingCloudDeletions(accountIds: Collection<String> = emptyList(), txIds: Collection<String> = emptyList()) {
        synchronized(lock) {
            accountIds.filter { it.isNotBlank() }.forEach { pendingCloudDeleteAccountIds.add(it) }
            txIds.filter { it.isNotBlank() }.forEach { pendingCloudDeleteTxIds.add(it) }
        }
    }

    fun clearPendingCloudDeletions(accountIds: Collection<String> = emptyList(), txIds: Collection<String> = emptyList()) {
        synchronized(lock) {
            accountIds.forEach { pendingCloudDeleteAccountIds.remove(it) }
            txIds.forEach { pendingCloudDeleteTxIds.remove(it) }
        }
    }

    fun clearAllPendingCloudDeletions() {
        synchronized(lock) {
            pendingCloudDeleteAccountIds.clear()
            pendingCloudDeleteTxIds.clear()
        }
    }

    fun getPendingCloudDeleteAccountIds(): Set<String> = synchronized(lock) { pendingCloudDeleteAccountIds.toSet() }

    fun getPendingCloudDeleteTxIds(): Set<String> = synchronized(lock) { pendingCloudDeleteTxIds.toSet() }

    fun applyCloudSyncDiff(
        context: Context,
        accountsToPull: List<DueAccount>,
        transactionsToPull: List<DueTransaction>,
        localAccountIdRemaps: Map<String, String>,
        localTransactionIdRemaps: Map<String, String>,
        idNormalizer: (String) -> String
    ) {
        updateSnapshot(context) { current ->
            DuesIdentityMatcher.applyCloudSyncToSnapshot(
                current = current,
                accountsToPull = accountsToPull,
                transactionsToPull = transactionsToPull,
                localAccountIdRemaps = localAccountIdRemaps,
                localTransactionIdRemaps = localTransactionIdRemaps,
                idNormalizer = idNormalizer
            )
        }
    }

    fun mergeCloudRecords(
        context: Context,
        cloudAccounts: List<DueAccount>,
        cloudTransactions: List<DueTransaction>,
        idNormalizer: (String) -> String
    ): Int {
        var count = 0
        updateSnapshot(context) { current ->
            val (merged, restoredCount) = DuesIdentityMatcher.mergeCloudIntoSnapshot(
                current = current,
                cloudAccounts = cloudAccounts,
                cloudTransactions = cloudTransactions,
                idNormalizer = idNormalizer
            )
            count = restoredCount
            merged
        }
        return count
    }

    fun replaceWithCloudRecords(
        context: Context,
        cloudAccounts: List<DueAccount>,
        cloudTransactions: List<DueTransaction>,
        idNormalizer: (String) -> String
    ): Int {
        clearAllPendingCloudDeletions()
        var count = 0
        updateSnapshot(context) {
            val (replaced, restoredCount) = DuesIdentityMatcher.replaceSnapshotFromCloud(
                cloudAccounts = cloudAccounts,
                cloudTransactions = cloudTransactions,
                idNormalizer = idNormalizer
            )
            count = restoredCount
            replaced
        }
        return count
    }

    private fun ensureLoaded(context: Context): DuesKhataSnapshot {
        synchronized(lock) {
            return ensureLoadedLocked(context)
        }
    }

    private fun ensureLoadedLocked(context: Context): DuesKhataSnapshot {
        if (initializedFromDisk) return _snapshotFlow.value
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        val loaded = if (!file.exists()) {
            DuesKhataSnapshot()
        } else {
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
            if (raw.isBlank()) DuesKhataSnapshot() else parseJson(raw)
        }
        _snapshotFlow.value = loaded
        initializedFromDisk = true
        return loaded
    }

    private fun writeToDisk(context: Context, snapshot: DuesKhataSnapshot) {
        val dir = context.applicationContext.filesDir
        val target = File(dir, FILE_NAME)
        val tmp = File(dir, "$FILE_NAME.tmp")
        val json = toJson(snapshot).toString()
        runCatching {
            tmp.writeText(json, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(json, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    private const val RECEIPTS_DIR = "dues_receipts"

    fun saveReceiptPhoto(context: Context, sourceUri: Uri): String? {
        return runCatching {
            val appCtx = context.applicationContext
            val dir = File(appCtx.filesDir, RECEIPTS_DIR).apply { if (!exists()) mkdirs() }
            val destFile = File(dir, "rcpt_${UUID.randomUUID()}.jpg")

            val rawBytes = appCtx.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return null
            if (rawBytes.isEmpty()) return null

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1280) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            if (bitmap != null) {
                FileOutputStream(destFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
                bitmap.recycle()
            } else {
                destFile.writeBytes(rawBytes)
            }
            destFile.absolutePath
        }.getOrNull()
    }

    fun deleteReceiptFile(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.parentFile?.name == RECEIPTS_DIR && file.exists()) {
                file.delete()
            }
        }
    }

    fun cleanupOrphanedReceipt(context: Context, path: String) {
        if (path.isBlank()) return
        val inLive = getCurrentSnapshot(context).transactions.any { it.receiptPath == path }
        val inTrash = TrashStorage.loadValidItems(context).any { item ->
            item.dueTransactions.any { it.receiptPath == path }
        }
        if (!inLive && !inTrash) {
            deleteReceiptFile(path)
        }
    }

    fun toJsonString(snapshot: DuesKhataSnapshot): String = toJson(snapshot).toString()

    fun fromJsonString(raw: String): DuesKhataSnapshot = parseJson(raw)

    private fun toJson(snapshot: DuesKhataSnapshot): JSONObject {
        return JSONObject().apply {
            put("version", 3)
            put(
                "accounts",
                JSONArray().apply {
                    snapshot.accounts.forEach { acc ->
                        put(
                            JSONObject().apply {
                                put("id", acc.id)
                                put("userId", acc.userId)
                                put("name", acc.name)
                                put("phone", acc.phone)
                                put("note", acc.note)
                                put("createdAtMillis", acc.createdAtMillis)
                                put("updatedAtMillis", acc.updatedAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "transactions",
                JSONArray().apply {
                    snapshot.transactions.forEach { tx ->
                        put(
                            JSONObject().apply {
                                put("id", tx.id)
                                put("userId", tx.userId)
                                put("accountId", tx.accountId)
                                put("type", tx.type.wireValue)
                                put("amount", tx.amount)
                                put("note", tx.note)
                                put("dateMillis", tx.dateMillis)
                                put("createdAtMillis", tx.createdAtMillis)
                                put("updatedAtMillis", tx.updatedAtMillis)
                                if (tx.receiptPath.isNotBlank()) {
                                    put("receiptPath", tx.receiptPath)
                                }
                            }
                        )
                    }
                }
            )
        }
    }

    private fun parseJson(raw: String): DuesKhataSnapshot {
        return runCatching {
            val root = JSONObject(raw)
            val accountsArr = root.optJSONArray("accounts")
            val accounts = buildList {
                if (accountsArr != null) {
                    for (i in 0 until accountsArr.length()) {
                        val obj = accountsArr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                        val name = obj.optString("name").trim()
                        if (name.isEmpty()) continue
                        val createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        add(
                            DueAccount(
                                id = id,
                                userId = obj.optString("userId"),
                                name = name,
                                phone = obj.optString("phone"),
                                note = obj.optString("note"),
                                createdAtMillis = createdAt,
                                updatedAtMillis = obj.optLong("updatedAtMillis", createdAt)
                            )
                        )
                    }
                }
            }
            val validAccountIds = accounts.map { it.id }.toSet()
            val txArr = root.optJSONArray("transactions")
            val transactions = buildList {
                if (txArr != null) {
                    for (i in 0 until txArr.length()) {
                        val obj = txArr.optJSONObject(i) ?: continue
                        val accountId = obj.optString("accountId")
                        if (accountId.isBlank() || accountId !in validAccountIds) continue
                        val amount = obj.optLong("amount", 0L).coerceAtLeast(0L)
                        if (amount <= 0L) continue
                        val createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        add(
                            DueTransaction(
                                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                userId = obj.optString("userId"),
                                accountId = accountId,
                                type = DueTransactionType.fromWire(obj.optString("type")),
                                amount = amount,
                                note = obj.optString("note"),
                                dateMillis = obj.optLong("dateMillis", createdAt),
                                createdAtMillis = createdAt,
                                updatedAtMillis = obj.optLong("updatedAtMillis", createdAt),
                                receiptPath = obj.optString("receiptPath")
                            )
                        )
                    }
                }
            }
            DuesKhataSnapshot(accounts = accounts, transactions = transactions)
        }.getOrDefault(DuesKhataSnapshot())
    }
}
