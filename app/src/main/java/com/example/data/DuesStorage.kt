package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class DueTransactionType(val wireValue: String) {
    YOU_GAVE("YOU_GAVE"),
    YOU_GOT("YOU_GOT");

    companion object {
        fun fromWire(raw: String): DueTransactionType {
            return entries.firstOrNull { it.wireValue.equals(raw.trim(), ignoreCase = true) } ?: YOU_GAVE
        }
    }
}

data class DueAccount(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val phone: String = "",
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class DueTransaction(
    val id: String = UUID.randomUUID().toString(),
    val accountId: String = "",
    val type: DueTransactionType = DueTransactionType.YOU_GAVE,
    val amount: Long = 0L,
    val note: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis()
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

    fun load(context: Context): DuesKhataSnapshot {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return DuesKhataSnapshot()
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
        if (raw.isBlank()) return DuesKhataSnapshot()
        return parseJson(raw)
    }

    fun save(context: Context, snapshot: DuesKhataSnapshot) {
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

    fun toJsonString(snapshot: DuesKhataSnapshot): String = toJson(snapshot).toString()

    fun fromJsonString(raw: String): DuesKhataSnapshot = parseJson(raw)

    private fun toJson(snapshot: DuesKhataSnapshot): JSONObject {
        return JSONObject().apply {
            put("version", 1)
            put(
                "accounts",
                JSONArray().apply {
                    snapshot.accounts.forEach { acc ->
                        put(
                            JSONObject().apply {
                                put("id", acc.id)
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
                                put("accountId", tx.accountId)
                                put("type", tx.type.wireValue)
                                put("amount", tx.amount)
                                put("note", tx.note)
                                put("dateMillis", tx.dateMillis)
                                put("createdAtMillis", tx.createdAtMillis)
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
                        add(
                            DueAccount(
                                id = id,
                                name = name,
                                phone = obj.optString("phone"),
                                note = obj.optString("note"),
                                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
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
                        add(
                            DueTransaction(
                                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                accountId = accountId,
                                type = DueTransactionType.fromWire(obj.optString("type")),
                                amount = amount,
                                note = obj.optString("note"),
                                dateMillis = obj.optLong("dateMillis", System.currentTimeMillis()),
                                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
            DuesKhataSnapshot(accounts = accounts, transactions = transactions)
        }.getOrDefault(DuesKhataSnapshot())
    }
}
