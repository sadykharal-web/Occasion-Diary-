package com.example.world

import org.json.JSONArray
import org.json.JSONObject

data class SavedWorldItem(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val fileName: String,
    val savedAtMillis: Long,
    val sizeBytes: Long,
    val isBundle: Boolean = false
) {
    val isWebArchive: Boolean
        get() = !isBundle && (fileName.endsWith(".mht", ignoreCase = true) || fileName.endsWith(".mhtml", ignoreCase = true))

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("sourceUrl", sourceUrl)
        put("fileName", fileName)
        put("savedAtMillis", savedAtMillis)
        put("sizeBytes", sizeBytes)
        put("isBundle", isBundle)
    }

    companion object {
        fun fromJsonOrNull(obj: JSONObject): SavedWorldItem? {
            if (obj.optBoolean("isStarterPack", false)) return null
            val id = obj.optString("id").trim()
            if (id.startsWith("starter_")) return null
            val title = obj.optString("title").trim()
            val fileName = obj.optString("fileName").trim()
            if (id.isEmpty() || title.isEmpty() || fileName.isEmpty()) return null
            return SavedWorldItem(
                id = id,
                title = title,
                sourceUrl = obj.optString("sourceUrl"),
                fileName = fileName,
                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                isBundle = obj.optBoolean("isBundle", false)
            )
        }

        fun listToJsonString(items: List<SavedWorldItem>): String {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJsonString(raw: String): List<SavedWorldItem> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        fromJsonOrNull(obj)?.let(::add)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

fun filterSavedWorldItems(items: List<SavedWorldItem>, query: String): List<SavedWorldItem> {
    val normalized = query.trim()
    if (normalized.isEmpty()) return items
    return items.filter { item ->
        item.title.contains(normalized, ignoreCase = true)
    }
}
