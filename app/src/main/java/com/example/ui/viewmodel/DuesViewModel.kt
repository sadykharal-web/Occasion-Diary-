package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.CloudSyncMappers
import com.example.cloud.CloudSyncPreferences
import com.example.cloud.CloudSyncRepository
import com.example.data.DueAccount
import com.example.data.DueAccountSummary
import com.example.data.DueTransaction
import com.example.data.DueTransactionType
import com.example.data.DuesKhataSnapshot
import com.example.data.DuesLedgerCalculator
import com.example.data.DuesOverallSummary
import com.example.data.DuesStorage
import com.example.data.TrashStorage
import com.example.data.TrashedItem
import com.example.data.TrashedItemType
import com.example.ui.components.formatNeondraAmount
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguagePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class DuesBalanceFilter {
    ALL,
    TO_GET,
    TO_GIVE,
    SETTLED
}

enum class DuesSortOrder {
    RECENT,
    HIGHEST_BALANCE,
    NAME_AZ
}

data class DuesUiState(
    val initialized: Boolean = false,
    val overallSummary: DuesOverallSummary = DuesOverallSummary(),
    val accountSummaries: List<DueAccountSummary> = emptyList(),
    val searchQuery: String = "",
    val balanceFilter: DuesBalanceFilter = DuesBalanceFilter.ALL,
    val sortOrder: DuesSortOrder = DuesSortOrder.RECENT
)

class DuesViewModel(
    private val cloudSyncRepository: CloudSyncRepository? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(DuesUiState())
    val uiState: StateFlow<DuesUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    fun init(context: Context) {
        val appContext = context.applicationContext
        if (observeJob != null) return
        val initial = DuesStorage.getCurrentSnapshot(appContext)
        publishState(initial, initialized = true)
        observeJob = viewModelScope.launch {
            DuesStorage.observeSnapshot(appContext).collect { snapshot ->
                publishState(snapshot, initialized = true)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setBalanceFilter(filter: DuesBalanceFilter) {
        _uiState.update { it.copy(balanceFilter = filter) }
    }

    fun setSortOrder(sortOrder: DuesSortOrder) {
        _uiState.update { it.copy(sortOrder = sortOrder) }
    }

    fun saveAccount(
        context: Context,
        accountId: String?,
        name: String,
        phone: String,
        note: String
    ): DueAccount? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        var savedAccount: DueAccount? = null
        DuesStorage.updateSnapshot(appContext) { current ->
            val existing = accountId?.let { id -> current.accounts.firstOrNull { it.id == id } }
            val nextAcc = if (existing != null) {
                existing.copy(
                    name = cleanName,
                    phone = phone.trim(),
                    note = note.trim(),
                    updatedAtMillis = now
                )
            } else {
                DueAccount(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    phone = phone.trim(),
                    note = note.trim(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
            savedAccount = nextAcc
            val nextAccounts = if (existing != null) {
                current.accounts.map { if (it.id == existing.id) nextAcc else it }
            } else {
                listOf(nextAcc) + current.accounts
            }
            current.copy(accounts = nextAccounts)
        }
        val toSync = savedAccount
        if (toSync != null && shouldAutoSync(appContext)) {
            viewModelScope.launch {
                cloudSyncRepository?.upsertDueAccount(toSync)
            }
        }
        return savedAccount
    }

    fun deleteAccount(
        context: Context,
        accountId: String,
        onMovedToTrash: (trashId: String, message: String) -> Unit = { _, _ -> }
    ) {
        val appContext = context.applicationContext
        var removedAccount: DueAccount? = null
        var removedTxs: List<DueTransaction> = emptyList()
        var removedTxIds: List<String> = emptyList()
        val pendingIds = listOf(accountId, CloudSyncMappers.toFirestoreDocId(accountId))
        DuesStorage.markPendingCloudDeletions(accountIds = pendingIds)
        DuesStorage.updateSnapshot(appContext) { current ->
            removedAccount = current.accounts.firstOrNull { it.id == accountId }
            removedTxs = current.transactions.filter { it.accountId == accountId }
            removedTxIds = removedTxs.map { it.id }
            if (removedTxIds.isNotEmpty()) {
                val txPending = removedTxIds.flatMap { listOf(it, CloudSyncMappers.toFirestoreDocId(it)) }
                DuesStorage.markPendingCloudDeletions(txIds = txPending)
            }
            current.copy(
                accounts = current.accounts.filterNot { it.id == accountId },
                transactions = current.transactions.filterNot { it.accountId == accountId }
            )
        }
        val archivedAcc = removedAccount
        if (archivedAcc != null) {
            val lang = AppLanguagePreferences.getLanguage(appContext)
            val trashed = TrashedItem(
                itemType = TrashedItemType.DUE_ACCOUNT,
                title = archivedAcc.name,
                subtitle = lang.pick(
                    en = "${removedTxs.size} entries • ${archivedAcc.phone.ifBlank { archivedAcc.note }}".trim(' ', '•'),
                    ur = "${removedTxs.size} اینٹریاں • ${archivedAcc.phone.ifBlank { archivedAcc.note }}".trim(' ', '•'),
                    hi = "${removedTxs.size} एंट्रियाँ • ${archivedAcc.phone.ifBlank { archivedAcc.note }}".trim(' ', '•')
                ),
                dueAccounts = listOf(archivedAcc),
                dueTransactions = removedTxs
            )
            TrashStorage.addItem(appContext, trashed)
            val msg = lang.pick(
                en = "\"${archivedAcc.name}\" moved to Trash.",
                ur = "\"${archivedAcc.name}\" ٹراش میں منتقل کر دیا گیا",
                hi = "\"${archivedAcc.name}\" ट्रैश में भेजा गया।"
            )
            onMovedToTrash(trashed.trashId, msg)
        }
        if (shouldAutoSync(appContext)) {
            viewModelScope.launch {
                val res = cloudSyncRepository?.deleteDueAccountAndTransactions(accountId, removedTxIds)
                if (res?.isSuccess == true) {
                    val txPending = removedTxIds.flatMap { listOf(it, CloudSyncMappers.toFirestoreDocId(it)) }
                    DuesStorage.clearPendingCloudDeletions(accountIds = pendingIds, txIds = txPending)
                }
            }
        }
    }

    fun saveTransaction(
        context: Context,
        transactionId: String?,
        accountId: String,
        type: DueTransactionType,
        amount: Long,
        note: String,
        dateMillis: Long,
        receiptPath: String = ""
    ) {
        if (amount <= 0L) return
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        var savedTx: DueTransaction? = null
        var updatedAccount: DueAccount? = null
        var replacedReceiptPath: String? = null
        DuesStorage.updateSnapshot(appContext) { current ->
            val existing = transactionId?.let { id -> current.transactions.firstOrNull { it.id == id } }
            val cleanReceipt = receiptPath.trim()
            if (existing != null && existing.receiptPath.isNotBlank() && existing.receiptPath != cleanReceipt) {
                replacedReceiptPath = existing.receiptPath
            }
            val tx = if (existing != null) {
                existing.copy(
                    type = type,
                    amount = amount,
                    note = note.trim(),
                    dateMillis = dateMillis,
                    updatedAtMillis = now,
                    receiptPath = cleanReceipt
                )
            } else {
                DueTransaction(
                    id = UUID.randomUUID().toString(),
                    accountId = accountId,
                    type = type,
                    amount = amount,
                    note = note.trim(),
                    dateMillis = dateMillis,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    receiptPath = cleanReceipt
                )
            }
            savedTx = tx
            val nextTransactions = if (existing != null) {
                current.transactions.map { if (it.id == existing.id) tx else it }
            } else {
                listOf(tx) + current.transactions
            }
            val nextAccounts = current.accounts.map { acc ->
                if (acc.id == accountId) {
                    acc.copy(updatedAtMillis = now).also { updatedAccount = it }
                } else {
                    acc
                }
            }
            current.copy(accounts = nextAccounts, transactions = nextTransactions)
        }
        replacedReceiptPath?.let { oldPath ->
            DuesStorage.cleanupOrphanedReceipt(appContext, oldPath)
        }
        val txToSync = savedTx
        val accToSync = updatedAccount
        if (txToSync != null && shouldAutoSync(appContext)) {
            viewModelScope.launch {
                cloudSyncRepository?.upsertDueTransaction(txToSync)
                if (accToSync != null) {
                    cloudSyncRepository?.upsertDueAccount(accToSync)
                }
            }
        }
    }

    fun deleteTransaction(
        context: Context,
        transactionId: String,
        onMovedToTrash: (trashId: String, message: String) -> Unit = { _, _ -> }
    ) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val pendingTxIds = listOf(transactionId, CloudSyncMappers.toFirestoreDocId(transactionId))
        var updatedAccount: DueAccount? = null
        var removedTx: DueTransaction? = null
        var parentAccountName = ""
        DuesStorage.markPendingCloudDeletions(txIds = pendingTxIds)
        DuesStorage.updateSnapshot(appContext) { current ->
            val target = current.transactions.firstOrNull { it.id == transactionId }
            if (target == null) {
                current
            } else {
                removedTx = target
                parentAccountName = current.accounts.firstOrNull { it.id == target.accountId }?.name.orEmpty()
                val nextAccounts = current.accounts.map { acc ->
                    if (acc.id == target.accountId) {
                        acc.copy(updatedAtMillis = now).also { updatedAccount = it }
                    } else {
                        acc
                    }
                }
                current.copy(
                    accounts = nextAccounts,
                    transactions = current.transactions.filterNot { it.id == transactionId }
                )
            }
        }
        val archivedTx = removedTx
        if (archivedTx != null) {
            val lang = AppLanguagePreferences.getLanguage(appContext)
            val directionLabel = if (archivedTx.type == DueTransactionType.YOU_GAVE) {
                lang.pick("You Gave", "دیا", "दिया")
            } else {
                lang.pick("You Got", "لیا", "लिया")
            }
            val title = buildString {
                if (parentAccountName.isNotBlank()) {
                    append(parentAccountName)
                    append(" • ")
                }
                append(formatNeondraAmount(archivedTx.amount))
            }
            val trashed = TrashedItem(
                itemType = TrashedItemType.DUE_TRANSACTION,
                title = title,
                subtitle = "$directionLabel${archivedTx.note.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()}",
                dueTransactions = listOf(archivedTx)
            )
            TrashStorage.addItem(appContext, trashed)
            val msg = lang.pick(
                en = "Dues entry moved to Trash.",
                ur = "ڈیوز اینٹری ٹراش میں منتقل کر دی گئی",
                hi = "ड्यूज़ एंट्री ट्रैश में भेजी गई।"
            )
            onMovedToTrash(trashed.trashId, msg)
        }
        val accToSync = updatedAccount
        if (shouldAutoSync(appContext)) {
            viewModelScope.launch {
                val res = cloudSyncRepository?.deleteDueTransaction(transactionId)
                if (res?.isSuccess == true) {
                    DuesStorage.clearPendingCloudDeletions(txIds = pendingTxIds)
                }
                if (accToSync != null) {
                    cloudSyncRepository?.upsertDueAccount(accToSync)
                }
            }
        }
    }

    private fun shouldAutoSync(appContext: Context): Boolean {
        if (cloudSyncRepository == null || !CloudSyncPreferences.isAutoSyncEnabled(appContext)) return false
        return runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
    }

    private fun publishState(snapshot: DuesKhataSnapshot, initialized: Boolean) {
        val (overall, summaries) = DuesLedgerCalculator.summarizeAll(
            accounts = snapshot.accounts,
            transactions = snapshot.transactions
        )
        _uiState.update {
            it.copy(
                initialized = initialized,
                overallSummary = overall,
                accountSummaries = summaries
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        observeJob?.cancel()
    }
}
