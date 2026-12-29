package com.uom.vvdmc.dr.data

import android.content.Context
import android.content.SharedPreferences
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.widget.AllowanceWidgetUpdater
import org.json.JSONArray

class ReportRepository(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("reports_data_prefs", Context.MODE_PRIVATE)

    init {
        FirestoreSyncManager.init(appContext)
    }

    companion object {
        private const val KEY_REPORTS = "key_reports_list"
    }

    fun getAllReports(): List<DailyReport> {
        val jsonStr = prefs.getString(KEY_REPORTS, null) ?: return emptyList()
        return try {
            val list = mutableListOf<DailyReport>()
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(DailyReport.fromJson(obj))
            }
            list.sortedByDescending { dateSortKey(it.date) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun dateSortKey(dateStr: String): Int {
        val parts = dateStr.trim().split("-")
        val d = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val y = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return (y * 10000) + (m * 100) + d
    }

    fun saveReport(report: DailyReport, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!RoleAccessController.isAdminSession(appContext)) {
            onCloudResult?.invoke(false)
            return
        }
        val targetId = DailyReport.docIdForDate(report.date)
        val normalizedReport = if (report.id == targetId) report else report.copy(id = targetId)
        val current = getAllReports().toMutableList()
        val idsToDelete = mutableSetOf<String>()

        val matchingIndices = current.indices.filter { idx ->
            val existing = current[idx]
            existing.id == report.id ||
                existing.id == targetId ||
                (existing.date.isNotBlank() && DailyReport.docIdForDate(existing.date) == targetId)
        }

        if (matchingIndices.isNotEmpty()) {
            matchingIndices.forEach { idx ->
                val oldId = current[idx].id
                if (oldId != targetId) {
                    idsToDelete.add(oldId)
                }
            }
            val firstIdx = matchingIndices.first()
            current[firstIdx] = normalizedReport
            matchingIndices.drop(1).sortedDescending().forEach { idx ->
                current.removeAt(idx)
            }
        } else {
            current.add(0, normalizedReport)
        }
        if (report.id != targetId) {
            idsToDelete.add(report.id)
        }

        saveAll(current)
        AllowanceWidgetUpdater.refreshAll(appContext)
        idsToDelete.forEach { oldId ->
            FirestoreSyncManager.deleteReport(oldId)
        }
        FirestoreSyncManager.pushReport(normalizedReport, onCloudResult = onCloudResult)
    }

    fun deleteReport(reportId: String, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!RoleAccessController.isAdminSession(appContext)) {
            onCloudResult?.invoke(false)
            return
        }
        val current = getAllReports().filterNot { it.id == reportId }
        saveAll(current)
        AllowanceWidgetUpdater.refreshAll(appContext)
        FirestoreSyncManager.deleteReport(reportId, onCloudResult = onCloudResult)
    }

    private fun saveAll(reports: List<DailyReport>) {
        val jsonArray = JSONArray()
        reports.forEach { jsonArray.put(it.toJson()) }
        try {
            prefs.edit()?.putString(KEY_REPORTS, jsonArray.toString())?.apply()
        } catch (_: Exception) {}
    }
}
