package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.data.DueAccount
import com.example.data.DueAccountSummary
import com.example.data.DueTransaction
import com.example.data.DueTransactionType
import com.example.data.DuesKhataSnapshot
import com.example.data.DuesLedgerCalculator
import com.example.data.DuesOverallSummary
import com.example.data.DuesStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

class DuesViewModel : ViewModel() {
    private val _snapshot = MutableStateFlow(DuesKhataSnapshot())
    private val _uiState = MutableStateFlow(DuesUiState())
    val uiState: StateFlow<DuesUiState> = _uiState.asStateFlow()

    fun init(context: Context) {
        if (_uiState.value.initialized) return
        val loaded = DuesStorage.load(context)
        _snapshot.value = loaded
        publishState(loaded, initialized = true)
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
        val now = System.currentTimeMillis()
        val current = _snapshot.value
        val existing = accountId?.let { id -> current.accounts.firstOrNull { it.id == id } }
        val savedAccount = if (existing != null) {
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
        val nextAccounts = if (existing != null) {
            current.accounts.map { if (it.id == existing.id) savedAccount else it }
        } else {
            listOf(savedAccount) + current.accounts
        }
        val next = current.copy(accounts = nextAccounts)
        commit(context, next)
        return savedAccount
    }

    fun deleteAccount(context: Context, accountId: String) {
        val current = _snapshot.value
        val next = current.copy(
            accounts = current.accounts.filterNot { it.id == accountId },
            transactions = current.transactions.filterNot { it.accountId == accountId }
        )
        commit(context, next)
    }

    fun saveTransaction(
        context: Context,
        transactionId: String?,
        accountId: String,
        type: DueTransactionType,
        amount: Long,
        note: String,
        dateMillis: Long
    ) {
        if (amount <= 0L) return
        val now = System.currentTimeMillis()
        val current = _snapshot.value
        val existing = transactionId?.let { id -> current.transactions.firstOrNull { it.id == id } }
        val tx = if (existing != null) {
            existing.copy(
                type = type,
                amount = amount,
                note = note.trim(),
                dateMillis = dateMillis
            )
        } else {
            DueTransaction(
                id = UUID.randomUUID().toString(),
                accountId = accountId,
                type = type,
                amount = amount,
                note = note.trim(),
                dateMillis = dateMillis,
                createdAtMillis = now
            )
        }
        val nextTransactions = if (existing != null) {
            current.transactions.map { if (it.id == existing.id) tx else it }
        } else {
            listOf(tx) + current.transactions
        }
        val nextAccounts = current.accounts.map { acc ->
            if (acc.id == accountId) acc.copy(updatedAtMillis = now) else acc
        }
        commit(context, current.copy(accounts = nextAccounts, transactions = nextTransactions))
    }

    fun deleteTransaction(context: Context, transactionId: String) {
        val current = _snapshot.value
        val target = current.transactions.firstOrNull { it.id == transactionId } ?: return
        val now = System.currentTimeMillis()
        val nextAccounts = current.accounts.map { acc ->
            if (acc.id == target.accountId) acc.copy(updatedAtMillis = now) else acc
        }
        val next = current.copy(
            accounts = nextAccounts,
            transactions = current.transactions.filterNot { it.id == transactionId }
        )
        commit(context, next)
    }

    private fun commit(context: Context, next: DuesKhataSnapshot) {
        _snapshot.value = next
        DuesStorage.save(context, next)
        publishState(next, initialized = true)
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
}
