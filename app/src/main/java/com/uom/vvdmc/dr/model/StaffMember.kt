package com.uom.vvdmc.dr.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class StaffMember(
    val id: String = UUID.randomUUID().toString(),
    val employeeNo: String = "",
    val fullName: String,
    val mobile: String = "",
    val joiningDate: String = "",
    val bankName: String = "",
    val bankAccountNo: String = "",
    val ifscCode: String = "",
    val isActive: Boolean = true
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("employeeNo", employeeNo)
        obj.put("fullName", fullName)
        obj.put("mobile", mobile)
        obj.put("joiningDate", joiningDate)
        obj.put("bankName", bankName)
        obj.put("bankAccountNo", bankAccountNo)
        obj.put("ifscCode", ifscCode)
        obj.put("isActive", isActive)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): StaffMember {
            return StaffMember(
                id = obj.optString("id", UUID.randomUUID().toString()),
                employeeNo = obj.optString("employeeNo", ""),
                fullName = obj.optString("fullName", ""),
                mobile = obj.optString("mobile", ""),
                joiningDate = obj.optString("joiningDate", ""),
                bankName = obj.optString("bankName", ""),
                bankAccountNo = obj.optString("bankAccountNo", ""),
                ifscCode = obj.optString("ifscCode", ""),
                isActive = obj.optBoolean("isActive", true)
            )
        }
    }
}

enum class DutyShift(val label: String, val code: String) {
    FIRST("पहिली पाळी (07:00-03:00)", "07:00-03:00"),
    SECOND("दुसरी पाळी (03:00-11:00)", "03:00-11:00"),
    THIRD("तिसरी पाळी (11:00-07:00)", "11:00-07:00"),
    RELIEVER("रिलीव्हर", "REL"),
    OFF("OFF (सुट्टी)", "OFF"),
    LEAVE("LEAVE (रजा)", "LEAVE")
}

data class EmployeeMonthSetting(
    val employeeId: String,
    val employeeName: String,
    val weeklyOffDay: String = "Monday", // "Monday", "Tuesday", etc.
    val defaultShift: DutyShift = DutyShift.FIRST,
    val foodPageNo: String = "",
    val otPageNo: String = "",
    val dateOverrides: Map<String, DutyShift> = emptyMap() // "DD-MM-YYYY" -> DutyShift
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("employeeId", employeeId)
        obj.put("employeeName", employeeName)
        obj.put("weeklyOffDay", weeklyOffDay)
        obj.put("defaultShift", defaultShift.name)
        obj.put("foodPageNo", foodPageNo)
        obj.put("otPageNo", otPageNo)
        val overridesObj = JSONObject()
        dateOverrides.forEach { (date, shift) ->
            overridesObj.put(date, shift.name)
        }
        obj.put("dateOverrides", overridesObj)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): EmployeeMonthSetting {
            val overridesMap = mutableMapOf<String, DutyShift>()
            val overridesObj = obj.optJSONObject("dateOverrides")
            if (overridesObj != null) {
                overridesObj.keys().forEach { date ->
                    val shiftName = overridesObj.optString(date)
                    try {
                        overridesMap[date] = DutyShift.valueOf(shiftName)
                    } catch (_: Exception) {}
                }
            }
            return EmployeeMonthSetting(
                employeeId = obj.optString("employeeId"),
                employeeName = obj.optString("employeeName"),
                weeklyOffDay = obj.optString("weeklyOffDay", "Monday"),
                defaultShift = try { DutyShift.valueOf(obj.optString("defaultShift", "FIRST")) } catch (_: Exception) { DutyShift.FIRST },
                foodPageNo = obj.optString("foodPageNo", ""),
                otPageNo = obj.optString("otPageNo", ""),
                dateOverrides = overridesMap
            )
        }
    }
}

data class MonthlyDutySchedule(
    val monthYearKey: String, // e.g. "11-2026"
    val settings: List<EmployeeMonthSetting> = emptyList()
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("monthYearKey", monthYearKey)
        val arr = JSONArray()
        settings.forEach { arr.put(it.toJson()) }
        obj.put("settings", arr)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): MonthlyDutySchedule {
            val key = obj.optString("monthYearKey", "")
            val settingsList = mutableListOf<EmployeeMonthSetting>()
            val arr = obj.optJSONArray("settings")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    settingsList.add(EmployeeMonthSetting.fromJson(arr.getJSONObject(i)))
                }
            }
            return MonthlyDutySchedule(key, settingsList)
        }
    }
}
