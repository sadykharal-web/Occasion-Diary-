package com.example.world

import org.json.JSONArray
import org.json.JSONObject

enum class OfflineItemType(val wireValue: String, val label: String) {
    READING_PAGE("READING_PAGE", "Reading Page"),
    GAME("GAME", "Offline Game");

    companion object {
        fun fromWire(raw: String?): OfflineItemType {
            return entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: READING_PAGE
        }
    }
}

data class SavedWorldItem(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val type: OfflineItemType,
    val fileName: String,
    val summary: String,
    val savedAtMillis: Long,
    val sizeBytes: Long,
    val isStarterPack: Boolean = false
) {
    val isWebArchive: Boolean
        get() = fileName.endsWith(".mht", ignoreCase = true) || fileName.endsWith(".mhtml", ignoreCase = true)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("sourceUrl", sourceUrl)
        put("type", type.wireValue)
        put("fileName", fileName)
        put("summary", summary)
        put("savedAtMillis", savedAtMillis)
        put("sizeBytes", sizeBytes)
        put("isStarterPack", isStarterPack)
    }

    companion object {
        fun fromJsonOrNull(obj: JSONObject): SavedWorldItem? {
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            val fileName = obj.optString("fileName").trim()
            if (id.isEmpty() || title.isEmpty() || fileName.isEmpty()) return null
            return SavedWorldItem(
                id = id,
                title = title,
                sourceUrl = obj.optString("sourceUrl"),
                type = OfflineItemType.fromWire(obj.optString("type")),
                fileName = fileName,
                summary = obj.optString("summary"),
                savedAtMillis = obj.optLong("savedAtMillis", 0L),
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                isStarterPack = obj.optBoolean("isStarterPack", false)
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
