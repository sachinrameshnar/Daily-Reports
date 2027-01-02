package com.uom.vvdmc.dr.data

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DriveFolderItem(
    val id: String,
    val title: String,
    val year: String,
    val url: String
)

object DriveFoldersStore {
    private const val PREFS_NAME = "pdf_bills_prefs"
    private const val KEY_DRIVE_FOLDERS_JSON = "drive_folders_json"
    private const val KEY_LEGACY_STAFF_CHANGES_URL = "staff_changes_drive_url"
    const val YEAR_ALL = "ALL"

    const val DEFAULT_STAFF_CHANGES_URL =
        "https://drive.google.com/drive/folders/1EtA5_CenLxOEW_3LRyVEld95y2_2_3En?usp=drive_link"

    private val lock = Any()

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isBlank() || clean.length > 1000) return false
        return try {
            val uri = Uri.parse(clean)
            uri.scheme?.equals("https", ignoreCase = true) == true &&
                !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeYearKey(rawYear: String): String {
        val trimmed = rawYear.trim()
        return if (trimmed.matches(Regex("\\d{4}"))) trimmed else YEAR_ALL
    }

    fun getFolders(context: Context): List<DriveFolderItem> {
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawJson = prefs.getString(KEY_DRIVE_FOLDERS_JSON, null)
            if (!rawJson.isNullOrBlank()) {
                val parsed = parseJson(rawJson)
                if (parsed.isNotEmpty()) return sortFolders(parsed)
                // Explicitly saved empty array should remain empty instead of re-seeding
                if (rawJson.trim() == "[]") return emptyList()
            }
            val legacyUrl = prefs.getString(KEY_LEGACY_STAFF_CHANGES_URL, DEFAULT_STAFF_CHANGES_URL)
                ?.trim()
                .takeIf { !it.isNullOrBlank() && isValidHttpsUrl(it) }
                ?: DEFAULT_STAFF_CHANGES_URL
            return listOf(
                DriveFolderItem(
                    id = "default_staff_changes",
                    title = "Staff Changes PDF",
                    year = YEAR_ALL,
                    url = legacyUrl
                )
            )
        }
    }

    fun filterForYear(folders: List<DriveFolderItem>, selectedYearKey: String): List<DriveFolderItem> {
        val filtered = if (selectedYearKey == YEAR_ALL || !selectedYearKey.matches(Regex("\\d{4}"))) {
            folders
        } else {
            folders.filter { it.year == selectedYearKey || it.year == YEAR_ALL }
        }
        return sortFolders(filtered)
    }

    fun getFoldersJson(context: Context): String {
        return toJsonString(getFolders(context))
    }

    fun upsertFolder(
        context: Context,
        id: String?,
        title: String,
        year: String,
        url: String
    ): String {
        synchronized(lock) {
            val cleanTitle = title.trim()
            val cleanYear = normalizeYearKey(year)
            val cleanUrl = url.trim()
            val current = getFolders(context).toMutableList()
            val targetId = id?.trim()?.takeIf { it.isNotBlank() }
                ?: "drive_${UUID.randomUUID().toString().take(12)}"
            val item = DriveFolderItem(
                id = targetId,
                title = cleanTitle,
                year = cleanYear,
                url = cleanUrl
            )
            val existingIdx = current.indexOfFirst { it.id == targetId }
            if (existingIdx >= 0) {
                current[existingIdx] = item
            } else {
                current.add(0, item)
            }
            val json = toJsonString(sortFolders(current))
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                putString(KEY_DRIVE_FOLDERS_JSON, json)
                if (targetId == "default_staff_changes" || current.size == 1) {
                    putString(KEY_LEGACY_STAFF_CHANGES_URL, cleanUrl)
                }
            }
            return json
        }
    }

    fun deleteFolder(context: Context, folderId: String): String {
        synchronized(lock) {
            val updated = getFolders(context).filterNot { it.id == folderId }
            val json = toJsonString(sortFolders(updated))
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
                putString(KEY_DRIVE_FOLDERS_JSON, json)
            }
            return json
        }
    }

    fun saveFoldersJsonIfChanged(context: Context, rawJson: String): Boolean {
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val trimmed = rawJson.trim()
            if (trimmed.isBlank()) return false
            val parsed = if (trimmed == "[]") emptyList() else parseJson(trimmed)
            if (trimmed != "[]" && parsed.isEmpty()) return false
            val canonical = toJsonString(sortFolders(parsed))
            val existing = prefs.getString(KEY_DRIVE_FOLDERS_JSON, null)
            if (existing == canonical) return false
            prefs.edit { putString(KEY_DRIVE_FOLDERS_JSON, canonical) }
            return true
        }
    }

    private fun sortFolders(folders: List<DriveFolderItem>): List<DriveFolderItem> {
        return folders.sortedWith(
            compareByDescending<DriveFolderItem> { item ->
                if (item.year == YEAR_ALL) Int.MAX_VALUE else item.year.toIntOrNull() ?: 0
            }.thenBy { it.title.lowercase() }
        )
    }

    private fun parseJson(rawJson: String): List<DriveFolderItem> {
        return try {
            val arr = JSONArray(rawJson)
            val list = mutableListOf<DriveFolderItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                val year = normalizeYearKey(obj.optString("year"))
                val url = obj.optString("url").trim()
                if (id.isNotBlank() && title.isNotBlank() && isValidHttpsUrl(url)) {
                    list.add(DriveFolderItem(id = id, title = title, year = year, url = url))
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun toJsonString(folders: List<DriveFolderItem>): String {
        val arr = JSONArray()
        folders.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("year", normalizeYearKey(item.year))
                    put("url", item.url)
                }
            )
        }
        return arr.toString()
    }
}
