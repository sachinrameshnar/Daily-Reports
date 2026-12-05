package com.uom.vvdmc.dr.model

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

data class DailyReport(
    val id: String = UUID.randomUUID().toString(),
    val date: String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
    val dayOfWeek: String = getMarathiDay(LocalDate.now().dayOfWeek.value),
    val shift1Staff: List<String> = listOf(""),
    val shift2Staff: List<String> = listOf(""),
    val shift3Staff: List<String> = listOf(""),
    val relievers: List<String> = listOf(""),
    val shift1Absent: String = "",
    val shift1Ot: String = "",
    val shift2Absent: String = "",
    val shift2Ot: String = "",
    val shift3Absent: String = "",
    val shift3Ot: String = "",
    val specialNote: String = ""
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("date", date)
        obj.put("dayOfWeek", dayOfWeek)
        obj.put("shift1Staff", JSONArray(shift1Staff))
        obj.put("shift2Staff", JSONArray(shift2Staff))
        obj.put("shift3Staff", JSONArray(shift3Staff))
        obj.put("relievers", JSONArray(relievers))
        obj.put("shift1Absent", shift1Absent)
        obj.put("shift1Ot", shift1Ot)
        obj.put("shift2Absent", shift2Absent)
        obj.put("shift2Ot", shift2Ot)
        obj.put("shift3Absent", shift3Absent)
        obj.put("shift3Ot", shift3Ot)
        obj.put("specialNote", specialNote)
        return obj
    }

    companion object {
        fun docIdForDate(date: String): String {
            val ascii = buildString(date.length) {
                for (ch in date.trim()) {
                    when (ch) {
                        in '०'..'९' -> append(('0'.code + (ch.code - '०'.code)).toChar())
                        '/', '\\', ' ' -> append('-')
                        else -> append(ch)
                    }
                }
            }.trim('-')
            val parts = ascii.split("-").filter { it.isNotBlank() }
            if (parts.size == 3) {
                val d = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                val y = parts[2].toIntOrNull()
                if (d != null && m != null && y != null) {
                    return String.format(java.util.Locale.US, "%02d-%02d-%04d", d, m, y)
                }
            }
            return ascii.ifBlank { UUID.randomUUID().toString() }
        }

        private fun jsonArrayToList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                list.add(arr.getString(i))
            }
            return list
        }

        fun fromJson(obj: JSONObject): DailyReport {
            return DailyReport(
                id = obj.optString("id", UUID.randomUUID().toString()),
                date = obj.optString("date", ""),
                dayOfWeek = obj.optString("dayOfWeek", ""),
                shift1Staff = jsonArrayToList(obj.optJSONArray("shift1Staff")),
                shift2Staff = jsonArrayToList(obj.optJSONArray("shift2Staff")),
                shift3Staff = jsonArrayToList(obj.optJSONArray("shift3Staff")),
                relievers = jsonArrayToList(obj.optJSONArray("relievers")),
                shift1Absent = obj.optString("shift1Absent", ""),
                shift1Ot = obj.optString("shift1Ot", ""),
                shift2Absent = obj.optString("shift2Absent", ""),
                shift2Ot = obj.optString("shift2Ot", ""),
                shift3Absent = obj.optString("shift3Absent", ""),
                shift3Ot = obj.optString("shift3Ot", ""),
                specialNote = obj.optString("specialNote", "")
            )
        }
    }
}

fun getMarathiDay(dayOfWeekIso: Int): String {
    return when (dayOfWeekIso) {
        1 -> "सोमवार"
        2 -> "मंगळवार"
        3 -> "बुधवार"
        4 -> "गुरुवार"
        5 -> "शुक्रवार"
        6 -> "शनिवार"
        7 -> "रविवार"
        else -> "बुधवार"
    }
}
