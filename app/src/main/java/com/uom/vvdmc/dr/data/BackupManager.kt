package com.uom.vvdmc.dr.data

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import com.uom.vvdmc.dr.security.RoleAccessController
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class BackupSummary(
    val storeCount: Int,
    val entryCount: Int
)

object BackupManager {
    private val STORE_NAMES = listOf(
        "reports_data_prefs",
        "staff_prefs",
        "allowance_paid_prefs",
        "pdf_bills_prefs",
        "auth_prefs",
        PublicHolidayLeaveStore.PREFS_NAME
    )

    private val EXCLUDED_AUTH_KEYS = setOf("session_role", "session_employee_id")

    fun writeBackupToUri(context: Context, uri: Uri): Result<BackupSummary> {
        if (!RoleAccessController.isAdminSession(context)) {
            return Result.failure(SecurityException("Admin access required."))
        }
        return try {
            val (jsonString, summary) = buildBackupJson(context)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonString.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return Result.failure(IllegalStateException("फाइल लिहिता आली नाही"))
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri): Result<BackupSummary> {
        if (!RoleAccessController.isAdminSession(context)) {
            return Result.failure(SecurityException("Admin access required."))
        }
        return try {
            val jsonText = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return Result.failure(IllegalStateException("फाइल वाचता आली नाही"))

            val root = JSONObject(jsonText)
            if (root.optString("app") != context.packageName && !root.has("stores")) {
                return Result.failure(IllegalArgumentException("ही वैध DailyReports बॅकअप फाइल नाही"))
            }
            val storesObj = root.optJSONObject("stores")
                ?: return Result.failure(IllegalArgumentException("बॅकअप फाइलमध्ये डेटा आढळला नाही"))

            var restoredStores = 0
            var restoredEntries = 0

            STORE_NAMES.forEach { storeName ->
                if (!storesObj.has(storeName)) return@forEach
                val storeJson = storesObj.optJSONObject(storeName) ?: return@forEach
                val prefs = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)

                val preservedRole = if (storeName == "auth_prefs") prefs.getString("session_role", null) else null
                val preservedEmpId = if (storeName == "auth_prefs") prefs.getString("session_employee_id", null) else null

                prefs.edit(commit = true) {
                    clear()
                    val keys = storeJson.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        if (storeName == "auth_prefs" && key in EXCLUDED_AUTH_KEYS) continue
                        val typedObj = storeJson.optJSONObject(key) ?: continue
                        val type = typedObj.optString("t")
                        when (type) {
                            "B" -> putBoolean(key, typedObj.optBoolean("v"))
                            "I" -> putInt(key, typedObj.optInt("v"))
                            "L" -> putLong(key, typedObj.optLong("v"))
                            "F" -> putFloat(key, typedObj.optDouble("v").toFloat())
                            "S" -> putString(key, typedObj.optString("v"))
                            "SS" -> {
                                val arr = typedObj.optJSONArray("v") ?: JSONArray()
                                val set = mutableSetOf<String>()
                                for (i in 0 until arr.length()) {
                                    set.add(arr.optString(i))
                                }
                                putStringSet(key, set)
                            }
                        }
                        restoredEntries++
                    }

                    if (storeName == "auth_prefs") {
                        if (preservedRole != null) putString("session_role", preservedRole)
                        if (preservedEmpId != null) putString("session_employee_id", preservedEmpId)
                    }
                }
                restoredStores++
            }

            if (restoredStores == 0) {
                return Result.failure(IllegalArgumentException("बॅकअप फाइलमध्ये कोणताही वैध डेटा आढळला नाही"))
            }

            FirestoreSyncManager.pushAllLocalDataToCloud(context)
            Result.success(BackupSummary(restoredStores, restoredEntries))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildBackupJson(context: Context): Pair<String, BackupSummary> {
        val storesObj = JSONObject()
        var storeCount = 0
        var entryCount = 0

        STORE_NAMES.forEach { storeName ->
            val prefs = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)
            val allEntries = prefs.all
            val storeObj = JSONObject()

            allEntries.forEach { (key, value) ->
                if (storeName == "auth_prefs" && key in EXCLUDED_AUTH_KEYS) return@forEach
                val typed = JSONObject()
                when (value) {
                    is Boolean -> {
                        typed.put("t", "B")
                        typed.put("v", value)
                    }
                    is Int -> {
                        typed.put("t", "I")
                        typed.put("v", value)
                    }
                    is Long -> {
                        typed.put("t", "L")
                        typed.put("v", value)
                    }
                    is Float -> {
                        typed.put("t", "F")
                        typed.put("v", value.toDouble())
                    }
                    is String -> {
                        typed.put("t", "S")
                        typed.put("v", value)
                    }
                    is Set<*> -> {
                        typed.put("t", "SS")
                        val arr = JSONArray()
                        value.filterIsInstance<String>().forEach { arr.put(it) }
                        typed.put("v", arr)
                    }
                    else -> return@forEach
                }
                storeObj.put(key, typed)
                entryCount++
            }

            storesObj.put(storeName, storeObj)
            storeCount++
        }

        val root = JSONObject().apply {
            put("version", 1)
            put("app", context.packageName)
            put("exportedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            put("stores", storesObj)
        }
        return root.toString(2) to BackupSummary(storeCount, entryCount)
    }
}
