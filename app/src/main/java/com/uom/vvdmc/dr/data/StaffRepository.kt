package com.uom.vvdmc.dr.data

import android.content.Context
import android.content.SharedPreferences
import com.uom.vvdmc.dr.model.DutyShift
import com.uom.vvdmc.dr.model.EmployeeMonthSetting
import com.uom.vvdmc.dr.model.MonthlyDutySchedule
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.security.RoleAccessController
import org.json.JSONArray

class StaffRepository(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences("staff_prefs", Context.MODE_PRIVATE)

    init {
        FirestoreSyncManager.init(appContext)
    }

    companion object {
        private const val KEY_STAFF_MEMBERS_JSON = "key_staff_members_json"
        private const val KEY_SCHEDULES_JSON = "key_schedules_json"

        val DEFAULT_MEMBERS = listOf(
            StaffMember(id = "EMP001", fullName = "Mr. Sachin Ramesh Nar", mobile = "9876543210", joiningDate = "01-01-2024", isActive = true),
            StaffMember(id = "EMP002", fullName = "Mr. Rajendra Dattaram Bavkar", mobile = "9876543211", joiningDate = "01-01-2024", isActive = true),
            StaffMember(id = "EMP003", fullName = "Mr. Sameer Anaji Ghadi", mobile = "9876543212", joiningDate = "01-01-2024", isActive = true)
        )
    }

    // --- Staff Members ---
    fun getStaffMembers(): List<StaffMember> {
        val jsonStr = prefs.getString(KEY_STAFF_MEMBERS_JSON, null)
        if (jsonStr.isNullOrEmpty()) {
            saveStaffMembers(DEFAULT_MEMBERS)
            return DEFAULT_MEMBERS
        }
        return try {
            val list = mutableListOf<StaffMember>()
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val member = StaffMember.fromJson(arr.getJSONObject(i))
                list.add(member.copy(fullName = EmployeeNameMapper.toEnglishDisplayName(member.fullName)))
            }
            if (list.isEmpty()) DEFAULT_MEMBERS else list
        } catch (_: Exception) {
            DEFAULT_MEMBERS
        }
    }

    fun getStaffList(): List<String> {
        return getStaffMembers().filter { it.isActive }.map { it.fullName }
    }

    fun addStaffMember(member: StaffMember, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!RoleAccessController.isAdminSession(appContext)) {
            onCloudResult?.invoke(false)
            return
        }
        val current = getStaffMembers().toMutableList()
        current.add(member)
        saveStaffMembers(current)
        FirestoreSyncManager.notifyStaffChanged()
        FirestoreSyncManager.pushStaffMember(member, onCloudResult = onCloudResult)
    }

    fun updateStaffMember(updated: StaffMember, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!RoleAccessController.canModifyEmployee(appContext, updated.id)) {
            onCloudResult?.invoke(false)
            return
        }
        val current = getStaffMembers().toMutableList()
        val index = current.indexOfFirst { it.id == updated.id }
        if (index != -1) {
            val existing = current[index]
            val sanitized = if (RoleAccessController.isAdminSession(appContext)) {
                updated
            } else {
                updated.copy(id = existing.id, isActive = existing.isActive)
            }
            current[index] = sanitized
            saveStaffMembers(current)
            FirestoreSyncManager.notifyStaffChanged()
            FirestoreSyncManager.pushStaffMember(sanitized, onCloudResult = onCloudResult)
        } else {
            onCloudResult?.invoke(false)
        }
    }

    fun deleteStaffMember(id: String, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!RoleAccessController.isAdminSession(appContext)) {
            onCloudResult?.invoke(false)
            return
        }
        val current = getStaffMembers().filterNot { it.id == id }
        saveStaffMembers(current)
        FirestoreSyncManager.notifyStaffChanged()
        FirestoreSyncManager.deleteStaffMember(id, onCloudResult = onCloudResult)
    }

    private fun saveStaffMembers(members: List<StaffMember>) {
        val arr = JSONArray()
        members.forEach { arr.put(it.toJson()) }
        try {
            prefs.edit()?.putString(KEY_STAFF_MEMBERS_JSON, arr.toString())?.apply()
        } catch (_: Exception) {}
    }

    // --- Month-wise Duty Schedule ---
    private fun getAllSchedules(): List<MonthlyDutySchedule> {
        val jsonStr = prefs.getString(KEY_SCHEDULES_JSON, null) ?: return emptyList()
        return try {
            val list = mutableListOf<MonthlyDutySchedule>()
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                list.add(MonthlyDutySchedule.fromJson(arr.getJSONObject(i)))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getSavedMonthlySchedules(): List<MonthlyDutySchedule> {
        return getAllSchedules().map { schedule ->
            schedule.copy(
                settings = schedule.settings.map { setting ->
                    setting.copy(employeeName = EmployeeNameMapper.toEnglishDisplayName(setting.employeeName))
                }
            )
        }
    }

    fun getMonthlySchedule(monthYearKey: String): MonthlyDutySchedule {
        val all = getAllSchedules()
        val found = all.find { it.monthYearKey == monthYearKey }
        if (found != null) {
            return found.copy(
                settings = found.settings.map { setting ->
                    setting.copy(employeeName = EmployeeNameMapper.toEnglishDisplayName(setting.employeeName))
                }
            )
        }

        // Create default schedule for active members
        val defaultSettings = getStaffMembers().filter { it.isActive }.mapIndexed { idx, member ->
            val defaultShift = when (idx % 4) {
                0 -> DutyShift.FIRST
                1 -> DutyShift.SECOND
                2 -> DutyShift.THIRD
                else -> DutyShift.RELIEVER
            }
            val defaultOff = when (idx % 7) {
                0 -> "Monday"
                1 -> "Tuesday"
                2 -> "Wednesday"
                3 -> "Thursday"
                4 -> "Friday"
                5 -> "Saturday"
                else -> "Sunday"
            }
            EmployeeMonthSetting(
                employeeId = member.id,
                employeeName = member.fullName,
                weeklyOffDay = defaultOff,
                defaultShift = defaultShift
            )
        }
        val newSchedule = MonthlyDutySchedule(monthYearKey, defaultSettings)
        saveMonthlyScheduleLocal(newSchedule)
        return newSchedule
    }

    private fun saveMonthlyScheduleLocal(schedule: MonthlyDutySchedule) {
        val current = getAllSchedules().toMutableList()
        val idx = current.indexOfFirst { it.monthYearKey == schedule.monthYearKey }
        if (idx != -1) {
            current[idx] = schedule
        } else {
            current.add(schedule)
        }
        val arr = JSONArray()
        current.forEach { arr.put(it.toJson()) }
        try {
            prefs.edit()?.putString(KEY_SCHEDULES_JSON, arr.toString())?.apply()
        } catch (_: Exception) {}
    }

    fun saveMonthlySchedule(
        schedule: MonthlyDutySchedule,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        if (!RoleAccessController.isAdminSession(appContext)) {
            onCloudResult?.invoke(false)
            return
        }
        saveMonthlyScheduleLocal(schedule)
        FirestoreSyncManager.pushMonthlySchedule(schedule, onCloudResult = onCloudResult)
    }

    fun copyPreviousMonthSchedule(targetMonthKey: String, prevMonthKey: String) {
        if (!RoleAccessController.isAdminSession(appContext)) return
        val prevSchedule = getMonthlySchedule(prevMonthKey)
        val copiedSettings = prevSchedule.settings.map {
            it.copy(dateOverrides = emptyMap()) // Reset date overrides for new month
        }
        val targetSchedule = MonthlyDutySchedule(targetMonthKey, copiedSettings)
        saveMonthlySchedule(targetSchedule)
    }

    fun resetMonthlySchedule(monthYearKey: String) {
        if (!RoleAccessController.isAdminSession(appContext)) return
        val current = getAllSchedules().filterNot { it.monthYearKey == monthYearKey }
        val arr = JSONArray()
        current.forEach { arr.put(it.toJson()) }
        try {
            prefs.edit()?.putString(KEY_SCHEDULES_JSON, arr.toString())?.apply()
        } catch (_: Exception) {}
        FirestoreSyncManager.deleteMonthlySchedule(monthYearKey)
    }

    // --- Query Assigned Shift for Date ---
    data class DateShiftAssignments(
        val shift1Guards: List<String>,
        val shift2Guards: List<String>,
        val shift3Guards: List<String>,
        val relieverGuards: List<String>
    )

    fun getShiftAssignmentsForDate(dateStr: String, dayOfWeekStr: String): DateShiftAssignments {
        val parts = dateStr.split("-")
        val monthNum = parts.getOrNull(1)?.padStart(2, '0') ?: "11"
        val year = parts.getOrNull(2) ?: "2026"
        val monthKey = "$monthNum-$year"

        val schedule = getMonthlySchedule(monthKey)
        val englishDay = convertMarathiDayToEnglish(dayOfWeekStr)

        val s1 = mutableListOf<String>()
        val s2 = mutableListOf<String>()
        val s3 = mutableListOf<String>()
        val rel = mutableListOf<String>()

        schedule.settings.forEach { setting ->
            // Check Date Overrides FIRST
            val assignedShift = if (setting.dateOverrides.containsKey(dateStr)) {
                setting.dateOverrides[dateStr]!!
            } else if (setting.weeklyOffDay.equals(englishDay, ignoreCase = true)) {
                DutyShift.OFF
            } else {
                setting.defaultShift
            }

            when (assignedShift) {
                DutyShift.FIRST -> s1.add(setting.employeeName)
                DutyShift.SECOND -> s2.add(setting.employeeName)
                DutyShift.THIRD -> s3.add(setting.employeeName)
                DutyShift.RELIEVER -> rel.add(setting.employeeName)
                DutyShift.OFF, DutyShift.LEAVE -> { /* Excluded from default duty */ }
            }
        }

        return DateShiftAssignments(s1, s2, s3, rel)
    }

    private fun convertMarathiDayToEnglish(marathiDay: String): String {
        return when (marathiDay.trim()) {
            "सोमवार" -> "Monday"
            "मंगळवार" -> "Tuesday"
            "बुधवार" -> "Wednesday"
            "गुरुवार" -> "Thursday"
            "शुक्रवार" -> "Friday"
            "शनिवार" -> "Saturday"
            "रविवार" -> "Sunday"
            else -> marathiDay
        }
    }
}
