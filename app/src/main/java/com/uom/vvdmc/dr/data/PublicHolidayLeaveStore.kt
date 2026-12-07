@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.data

import android.content.Context
import androidx.core.content.edit
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.model.getMarathiDay
import com.uom.vvdmc.dr.security.RoleAccessController
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.UUID

enum class YearPeriodType(val label: String) {
    CALENDAR("Calendar Year"),
    ACADEMIC("Academic Year")
}

data class PublicHoliday(
    val id: String = UUID.randomUUID().toString(),
    val yearKey: String,
    val name: String,
    val date: String, // "dd-MM-yyyy"
    val dayName: String = ""
) {
    fun resolvedEnglishDay(): String = PublicHolidayLeaveStore.getEnglishDayName(date).ifBlank { dayName }
    fun resolvedMarathiDay(): String = PublicHolidayLeaveStore.getMarathiDayName(date)
    fun resolvedCombinedDay(): String = PublicHolidayLeaveStore.formatCombinedDayName(date).ifBlank { dayName }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("yearKey", yearKey)
        put("name", name)
        put("date", date)
        put("dayName", dayName)
    }

    companion object {
        fun fromJson(obj: JSONObject, fallbackYearKey: String): PublicHoliday {
            val date = PublicHolidayLeaveStore.normalizeDate(obj.optString("date", ""))
            return PublicHoliday(
                id = obj.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() },
                yearKey = obj.optString("yearKey", fallbackYearKey).ifBlank { fallbackYearKey },
                name = obj.optString("name", "").trim(),
                date = date,
                dayName = obj.optString("dayName", "").ifBlank {
                    PublicHolidayLeaveStore.formatCombinedDayName(date)
                }
            )
        }
    }
}

data class PublicHolidayEntry(
    val holiday: PublicHoliday,
    val availedDate: String = "",
    val availedDayEnglish: String = "",
    val availedDayMarathi: String = ""
) {
    val isAvailed: Boolean get() = availedDate.isNotBlank()
}

data class SpecialLeaveSlot(
    val slotNumber: Int,
    val availedDate: String = "",
    val dayEnglish: String = "",
    val dayMarathi: String = ""
) {
    val isAvailed: Boolean get() = availedDate.isNotBlank()
    val label: String get() = String.format(Locale.US, "Special Leave %02d", slotNumber)
}

data class EmployeeHolidayLeaveSummary(
    val yearKey: String,
    val employeeId: String,
    val employeeName: String,
    val employeeNo: String,
    val holidays: List<PublicHolidayEntry>,
    val specialLeaves: List<SpecialLeaveSlot>,
    val totalSpecialLeaves: Int = PublicHolidayLeaveStore.TOTAL_SPECIAL_LEAVES_PER_YEAR,
    val availedSpecialLeaves: Int,
    val remainingSpecialLeaves: Int,
    val isLocked: Boolean = false
)

data class YearHolidayLeaveData(
    val yearKey: String,
    val holidays: List<PublicHoliday>,
    val phAvailedByEmployee: Map<String, Map<String, String>>,
    val specialLeavesByEmployee: Map<String, Map<String, String>>,
    val isLockedByEmployee: Map<String, Boolean> = emptyMap()
)

object PublicHolidayLeaveStore {
    const val PREFS_NAME = "public_holiday_leave_prefs"
    const val TOTAL_SPECIAL_LEAVES_PER_YEAR = 10

    private const val KEY_HOLIDAYS_BY_YEAR = "holidays_by_year_json"
    private const val KEY_PH_AVAILED_BY_YEAR_EMP = "ph_availed_by_year_emp_json"
    private const val KEY_SPECIAL_LEAVE_BY_YEAR_EMP = "special_leave_by_year_emp_json"
    private const val KEY_LOCKED_BY_YEAR_EMP = "locked_by_year_emp_json"

    private val strictDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd-MM-uuuu", Locale.US)
            .withResolverStyle(ResolverStyle.STRICT)

    private val lock = Any()

    fun normalizeDate(rawDate: String): String {
        val trimmed = rawDate.trim()
        if (trimmed.isBlank()) return ""
        return AllowanceRateStore.normalizeDateKey(trimmed)
    }

    fun parseDateOrNull(rawDate: String): LocalDate? {
        val norm = normalizeDate(rawDate)
        if (norm.isBlank()) return null
        return try {
            LocalDate.parse(norm, strictDateFormatter)
        } catch (_: Exception) {
            null
        }
    }

    fun isValidDate(rawDate: String): Boolean = parseDateOrNull(rawDate) != null

    fun sortableDateKey(rawDate: String): String {
        val parsed = parseDateOrNull(rawDate) ?: return "9999-99-99"
        return parsed.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun getEnglishDayName(rawDate: String): String {
        val parsed = parseDateOrNull(rawDate) ?: return ""
        return when (parsed.dayOfWeek) {
            DayOfWeek.MONDAY -> "Monday"
            DayOfWeek.TUESDAY -> "Tuesday"
            DayOfWeek.WEDNESDAY -> "Wednesday"
            DayOfWeek.THURSDAY -> "Thursday"
            DayOfWeek.FRIDAY -> "Friday"
            DayOfWeek.SATURDAY -> "Saturday"
            DayOfWeek.SUNDAY -> "Sunday"
        }
    }

    fun getMarathiDayName(rawDate: String): String {
        val parsed = parseDateOrNull(rawDate) ?: return ""
        return getMarathiDay(parsed.dayOfWeek.value)
    }

    fun formatCombinedDayName(rawDate: String): String {
        val eng = getEnglishDayName(rawDate)
        val mar = getMarathiDayName(rawDate)
        if (eng.isBlank() || mar.isBlank()) return ""
        return "$eng ($mar)"
    }

    fun formatCalendarYearKey(year: Int): String = year.toString()

    fun formatAcademicYearKey(startYear: Int): String {
        val nextShort = ((startYear + 1) % 100).toString().padStart(2, '0')
        return "$startYear-$nextShort"
    }

    fun detectYearType(yearKey: String): YearPeriodType {
        return if (yearKey.contains("-")) YearPeriodType.ACADEMIC else YearPeriodType.CALENDAR
    }

    fun getYearOptions(context: Context, mode: YearPeriodType): List<String> {
        val currentYear = LocalDate.now().year
        val baseYears = (currentYear - 2)..(currentYear + 3)
        val generated = baseYears.map { yr ->
            if (mode == YearPeriodType.ACADEMIC) formatAcademicYearKey(yr) else formatCalendarYearKey(yr)
        }.toMutableSet()

        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            collectKeysFromJson(prefs.getString(KEY_HOLIDAYS_BY_YEAR, null))
                .filter { detectYearType(it) == mode }
                .forEach { generated.add(it) }
            collectYearPrefixesFromCompositeJson(prefs.getString(KEY_PH_AVAILED_BY_YEAR_EMP, null))
                .filter { detectYearType(it) == mode }
                .forEach { generated.add(it) }
            collectYearPrefixesFromCompositeJson(prefs.getString(KEY_SPECIAL_LEAVE_BY_YEAR_EMP, null))
                .filter { detectYearType(it) == mode }
                .forEach { generated.add(it) }
        }

        return generated.sortedBy { extractStartYear(it) }
    }

    fun extractStartYear(yearKey: String): Int {
        return yearKey.substringBefore("-").trim().toIntOrNull() ?: LocalDate.now().year
    }

    private fun collectKeysFromJson(jsonStr: String?): Set<String> {
        if (jsonStr.isNullOrBlank()) return emptySet()
        return try {
            val obj = JSONObject(jsonStr)
            val set = linkedSetOf<String>()
            obj.keys().forEach { k -> if (k.isNotBlank()) set.add(k) }
            set
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun collectYearPrefixesFromCompositeJson(jsonStr: String?): Set<String> {
        if (jsonStr.isNullOrBlank()) return emptySet()
        return try {
            val obj = JSONObject(jsonStr)
            val set = linkedSetOf<String>()
            obj.keys().forEach { k ->
                val prefix = k.substringBefore("|").trim()
                if (prefix.isNotBlank()) set.add(prefix)
            }
            set
        } catch (_: Exception) {
            emptySet()
        }
    }

    // --- Record Lock & Unlock Management ---

    fun isRecordLocked(context: Context, yearKey: String, employeeId: String): Boolean {
        if (employeeId.isBlank() || yearKey.isBlank()) return false
        synchronized(lock) {
            val root = readJsonObject(context, KEY_LOCKED_BY_YEAR_EMP)
            return root.optBoolean("$yearKey|$employeeId", false)
        }
    }

    fun setRecordLocked(
        context: Context,
        yearKey: String,
        employeeId: String,
        isLocked: Boolean,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<Unit> {
        val appContext = context.applicationContext
        if (!RoleAccessController.isAdminSession(appContext) && !RoleAccessController.isEmployeeSession(appContext)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        if (employeeId.isBlank() || yearKey.isBlank()) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("Invalid employee or year."))
        }
        synchronized(lock) {
            val root = readJsonObject(appContext, KEY_LOCKED_BY_YEAR_EMP)
            val compositeKey = "$yearKey|$employeeId"
            root.put(compositeKey, isLocked)
            writeJsonObject(appContext, KEY_LOCKED_BY_YEAR_EMP, root)
        }
        FirestoreSyncManager.pushHolidayLeaveYear(appContext, yearKey, onCloudResult = onCloudResult)
        return Result.success(Unit)
    }

    // --- Public Holiday CRUD ---

    private fun ensureDefaultPublicHolidays(context: Context, yearKey: String): Boolean {
        val startYr = extractStartYear(yearKey)
        val defaultList = listOf(
            PublicHoliday("ph_default_${startYr}_01", yearKey, "Republic Day (प्रजासत्ताक दिन)", String.format(Locale.US, "26-01-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "26-01-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_02", yearKey, "Chhatrapati Shivaji Maharaj Jayanti (शिवजयंती)", String.format(Locale.US, "19-02-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "19-02-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_03", yearKey, "Good Friday (गुड फ्रायडे)", String.format(Locale.US, "03-04-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "03-04-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_04", yearKey, "Dr. Babasaheb Ambedkar Jayanti (आंबेडकर जयंती)", String.format(Locale.US, "14-04-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "14-04-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_05", yearKey, "Maharashtra Din (महाराष्ट्र दिन)", String.format(Locale.US, "01-05-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "01-05-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_06", yearKey, "Bakri Eid (बकरी ईद)", String.format(Locale.US, "27-05-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "27-05-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_07", yearKey, "Independence Day (स्वातंत्र्य दिन)", String.format(Locale.US, "15-08-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "15-08-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_08", yearKey, "Ganesh Chaturthi (गणेश चतुर्थी)", String.format(Locale.US, "14-09-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "14-09-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_09", yearKey, "Mahatma Gandhi Jayanti (गांधी जयंती)", String.format(Locale.US, "02-10-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "02-10-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_10", yearKey, "Diwali Laxmi Pujan (दिवाळी लक्ष्मीपूजन)", String.format(Locale.US, "08-11-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "08-11-%04d", startYr))),
            PublicHoliday("ph_default_${startYr}_11", yearKey, "Christmas (नाताळ)", String.format(Locale.US, "25-12-%04d", startYr), formatCombinedDayName(String.format(Locale.US, "25-12-%04d", startYr)))
        )
        val appContext = context.applicationContext
        val root = readJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR)
        val arr = root.optJSONArray(yearKey) ?: JSONArray()
        val existingList = mutableListOf<PublicHoliday>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            existingList.add(PublicHoliday.fromJson(obj, yearKey))
        }

        val existingKeys = existingList.map { "${it.date}|${it.name.trim().lowercase(Locale.ROOT)}" }.toSet()
        val missingDefaults = defaultList.filter { "${it.date}|${it.name.trim().lowercase(Locale.ROOT)}" !in existingKeys }

        if (missingDefaults.isNotEmpty()) {
            val combined = (existingList + missingDefaults).sortedWith(
                compareBy<PublicHoliday> { sortableDateKey(it.date) }
                    .thenBy { it.name.trim().lowercase(Locale.ROOT) }
            )
            val newArr = JSONArray()
            combined.forEach { newArr.put(it.toJson()) }
            root.put(yearKey, newArr)
            writeJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR, root)
            return true
        }
        return false
    }

    fun getPublicHolidays(context: Context, yearKey: String): List<PublicHoliday> {
        synchronized(lock) {
            val seeded = ensureDefaultPublicHolidays(context, yearKey)
            val root = readJsonObject(context, KEY_HOLIDAYS_BY_YEAR)
            val arr = root.optJSONArray(yearKey) ?: return emptyList()
            if (seeded) {
                FirestoreSyncManager.pushHolidayLeaveYear(context, yearKey)
            }
            val list = mutableListOf<PublicHoliday>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(PublicHoliday.fromJson(obj, yearKey))
            }
            return list
                .distinctBy { it.id }
                .distinctBy { it.date }
                .sortedWith(
                    compareBy<PublicHoliday> { sortableDateKey(it.date) }
                        .thenBy { it.name.lowercase(Locale.ROOT) }
                )
        }
    }

    fun addPublicHoliday(
        context: Context,
        yearKey: String,
        name: String,
        rawDate: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<PublicHoliday> {
        val appContext = context.applicationContext
        if (!RoleAccessController.isAdminSession(appContext) && !RoleAccessController.isEmployeeSession(appContext)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("कृपया सुट्टीचे नाव टाका (Enter Holiday Name)."))
        }
        val normDate = normalizeDate(rawDate)
        if (!isValidDate(normDate)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("कृपया वैध तारीख निवडा (Select Valid Date)."))
        }

        val targetYearKey = parseDateOrNull(normDate)?.let { formatCalendarYearKey(it.year) } ?: yearKey
        if (isRecordLocked(appContext, targetYearKey, "")) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalStateException("ही नोंद लॉक आहे. बदलांसाठी प्रथम Unlock करा."))
        }

        val addedHoliday = synchronized(lock) {
            val root = readJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR)
            val existing = getPublicHolidays(appContext, targetYearKey).toMutableList()
            val duplicate = existing.firstOrNull {
                it.date == normDate && it.name.equals(cleanName, ignoreCase = true)
            }
            if (duplicate != null) {
                return@synchronized null to Result.failure<PublicHoliday>(
                    IllegalArgumentException("ही सुट्टी ($cleanName - $normDate) आधीच नोंदवलेली आहे.")
                )
            }

            val holiday = PublicHoliday(
                id = UUID.randomUUID().toString(),
                yearKey = targetYearKey,
                name = cleanName,
                date = normDate,
                dayName = formatCombinedDayName(normDate)
            )
            existing.add(holiday)
            val sorted = existing.sortedBy { sortableDateKey(it.date) }
            val arr = JSONArray()
            sorted.forEach { arr.put(it.toJson()) }
            root.put(targetYearKey, arr)
            writeJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR, root)
            holiday to Result.success(holiday)
        }
        if (addedHoliday.second.isSuccess) {
            FirestoreSyncManager.pushHolidayLeaveYear(appContext, targetYearKey, onCloudResult = onCloudResult)
        } else {
            onCloudResult?.invoke(false)
        }
        return addedHoliday.second
    }

    fun updatePublicHoliday(
        context: Context,
        yearKey: String,
        holidayId: String,
        newName: String,
        newRawDate: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<PublicHoliday> {
        val appContext = context.applicationContext
        if (!RoleAccessController.isAdminSession(appContext) && !RoleAccessController.isEmployeeSession(appContext)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        val cleanName = newName.trim()
        if (cleanName.isBlank()) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("कृपया सुट्टीचे नाव टाका (Enter Holiday Name)."))
        }
        val normDate = normalizeDate(newRawDate)
        if (!isValidDate(normDate)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("कृपया वैध तारीख निवडा (Select Valid Date)."))
        }

        val outcome = synchronized(lock) {
            val root = readJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR)
            val existing = getPublicHolidays(appContext, yearKey).toMutableList()
            val idx = existing.indexOfFirst { it.id == holidayId }
            if (idx < 0) {
                return@synchronized Result.failure<PublicHoliday>(IllegalStateException("सुट्टी सापडली नाही."))
            }
            val duplicate = existing.firstOrNull {
                it.id != holidayId && it.date == normDate && it.name.equals(cleanName, ignoreCase = true)
            }
            if (duplicate != null) {
                return@synchronized Result.failure<PublicHoliday>(
                    IllegalArgumentException("ही सुट्टी ($cleanName - $normDate) आधीच नोंदवलेली आहे.")
                )
            }
            val updated = existing[idx].copy(
                name = cleanName,
                date = normDate,
                dayName = formatCombinedDayName(normDate)
            )
            existing[idx] = updated
            val sorted = existing.sortedBy { sortableDateKey(it.date) }
            val arr = JSONArray()
            sorted.forEach { arr.put(it.toJson()) }
            root.put(yearKey, arr)
            writeJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR, root)
            Result.success(updated)
        }
        if (outcome.isSuccess) {
            FirestoreSyncManager.pushHolidayLeaveYear(appContext, yearKey, onCloudResult = onCloudResult)
        } else {
            onCloudResult?.invoke(false)
        }
        return outcome
    }

    fun deletePublicHoliday(
        context: Context,
        yearKey: String,
        holidayId: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<Unit> {
        val appContext = context.applicationContext
        if (!RoleAccessController.isAdminSession(appContext) && !RoleAccessController.isEmployeeSession(appContext)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        synchronized(lock) {
            val root = readJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR)
            val existing = getPublicHolidays(appContext, yearKey).filterNot { it.id == holidayId }
            val arr = JSONArray()
            existing.forEach { arr.put(it.toJson()) }
            root.put(yearKey, arr)
            writeJsonObject(appContext, KEY_HOLIDAYS_BY_YEAR, root)

            // Clean up any employee availed dates linked to this deleted holiday
            val availedRoot = readJsonObject(appContext, KEY_PH_AVAILED_BY_YEAR_EMP)
            val prefix = "$yearKey|"
            var changed = false
            val keysToInspect = mutableListOf<String>()
            availedRoot.keys().forEach { k -> if (k.startsWith(prefix)) keysToInspect.add(k) }
            keysToInspect.forEach { compositeKey ->
                val mapObj = availedRoot.optJSONObject(compositeKey) ?: return@forEach
                if (mapObj.has(holidayId)) {
                    mapObj.remove(holidayId)
                    availedRoot.put(compositeKey, mapObj)
                    changed = true
                }
            }
            if (changed) {
                writeJsonObject(appContext, KEY_PH_AVAILED_BY_YEAR_EMP, availedRoot)
            }
        }
        FirestoreSyncManager.pushHolidayLeaveYear(appContext, yearKey, onCloudResult = onCloudResult)
        return Result.success(Unit)
    }

    // --- Public Holiday Availed Date (Per Staff, Per Year) ---

    fun getHolidayAvailedDatesMap(
        context: Context,
        yearKey: String,
        employeeId: String
    ): Map<String, String> {
        if (employeeId.isBlank()) return emptyMap()
        synchronized(lock) {
            val root = readJsonObject(context, KEY_PH_AVAILED_BY_YEAR_EMP)
            val empObj = root.optJSONObject("$yearKey|$employeeId") ?: return emptyMap()
            val result = linkedMapOf<String, String>()
            empObj.keys().forEach { holidayId ->
                val date = normalizeDate(empObj.optString(holidayId, ""))
                if (isValidDate(date)) {
                    result[holidayId] = date
                }
            }
            return result
        }
    }

    fun setHolidayAvailedDate(
        context: Context,
        yearKey: String,
        employeeId: String,
        holidayId: String,
        rawDate: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<Unit> {
        val appContext = context.applicationContext
        if (!RoleAccessController.canModifyEmployee(appContext, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        if (isRecordLocked(appContext, yearKey, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalStateException("ही नोंद लॉक आहे. बदलांसाठी प्रथम Unlock करा."))
        }
        if (employeeId.isBlank() || holidayId.isBlank()) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("Invalid employee or holiday."))
        }
        val normDate = normalizeDate(rawDate)
        if (!isValidDate(normDate)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("कृपया वैध तारीख निवडा."))
        }

        val outcome = synchronized(lock) {
            // Check duplicate with other Public Holiday availed dates for this employee & year
            val currentPhMap = getHolidayAvailedDatesMap(appContext, yearKey, employeeId)
            val dupPh = currentPhMap.entries.firstOrNull { (hid, d) -> hid != holidayId && d == normDate }
            if (dupPh != null) {
                return@synchronized Result.failure<Unit>(
                    IllegalArgumentException("ही तारीख ($normDate) आधीच दुसऱ्या Public Holiday रजेसाठी नोंदवली आहे.")
                )
            }
            // Check duplicate with Special Leave dates for this employee & year
            val currentSpecialMap = getSpecialLeaveDatesMapLocked(appContext, yearKey, employeeId)
            val dupSpecialSlot = currentSpecialMap.entries.firstOrNull { it.value == normDate }?.key
            if (dupSpecialSlot != null) {
                return@synchronized Result.failure<Unit>(
                    IllegalArgumentException(
                        "ही तारीख ($normDate) आधीच Special Leave ${String.format(Locale.US, "%02d", dupSpecialSlot)} मध्ये नोंदवलेली आहे."
                    )
                )
            }

            val root = readJsonObject(appContext, KEY_PH_AVAILED_BY_YEAR_EMP)
            val compositeKey = "$yearKey|$employeeId"
            val empObj = root.optJSONObject(compositeKey) ?: JSONObject()
            empObj.put(holidayId, normDate)
            root.put(compositeKey, empObj)
            writeJsonObject(appContext, KEY_PH_AVAILED_BY_YEAR_EMP, root)
            Result.success(Unit)
        }
        if (outcome.isSuccess) {
            FirestoreSyncManager.pushHolidayLeaveYear(appContext, yearKey, onCloudResult = onCloudResult)
        } else {
            onCloudResult?.invoke(false)
        }
        return outcome
    }

    fun clearHolidayAvailedDate(
        context: Context,
        yearKey: String,
        employeeId: String,
        holidayId: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<Unit> {
        val appContext = context.applicationContext
        if (!RoleAccessController.canModifyEmployee(appContext, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        if (isRecordLocked(appContext, yearKey, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalStateException("ही नोंद लॉक आहे. बदलांसाठी प्रथम Unlock करा."))
        }
        val modified = synchronized(lock) {
            val root = readJsonObject(appContext, KEY_PH_AVAILED_BY_YEAR_EMP)
            val compositeKey = "$yearKey|$employeeId"
            val empObj = root.optJSONObject(compositeKey) ?: return@synchronized false
            if (!empObj.has(holidayId)) return@synchronized false
            empObj.remove(holidayId)
            root.put(compositeKey, empObj)
            writeJsonObject(appContext, KEY_PH_AVAILED_BY_YEAR_EMP, root)
            true
        }
        if (modified) {
            FirestoreSyncManager.pushHolidayLeaveYear(appContext, yearKey, onCloudResult = onCloudResult)
        } else {
            onCloudResult?.invoke(true)
        }
        return Result.success(Unit)
    }

    // --- Special Leave Management (01..10 Per Staff, Per Year) ---

    fun getSpecialLeaveSlots(
        context: Context,
        yearKey: String,
        employeeId: String
    ): List<SpecialLeaveSlot> {
        synchronized(lock) {
            val map = getSpecialLeaveDatesMapLocked(context, yearKey, employeeId)
            return buildSpecialLeaveSlots(map)
        }
    }

    internal fun buildSpecialLeaveSlots(datesBySlot: Map<Int, String>): List<SpecialLeaveSlot> {
        return (1..TOTAL_SPECIAL_LEAVES_PER_YEAR).map { slot ->
            val date = normalizeDate(datesBySlot[slot].orEmpty())
            val validDate = if (isValidDate(date)) date else ""
            SpecialLeaveSlot(
                slotNumber = slot,
                availedDate = validDate,
                dayEnglish = getEnglishDayName(validDate),
                dayMarathi = getMarathiDayName(validDate)
            )
        }
    }

    fun setSpecialLeaveDate(
        context: Context,
        yearKey: String,
        employeeId: String,
        slotNumber: Int,
        rawDate: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<Unit> {
        val appContext = context.applicationContext
        if (!RoleAccessController.canModifyEmployee(appContext, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        if (isRecordLocked(appContext, yearKey, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalStateException("ही नोंद लॉक आहे. बदलांसाठी प्रथम Unlock करा."))
        }
        if (employeeId.isBlank() || slotNumber !in 1..TOTAL_SPECIAL_LEAVES_PER_YEAR) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("Invalid special leave slot."))
        }
        val normDate = normalizeDate(rawDate)
        if (!isValidDate(normDate)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("कृपया वैध तारीख निवडा."))
        }

        val outcome = synchronized(lock) {
            val existingSlots = getSpecialLeaveDatesMapLocked(appContext, yearKey, employeeId)
            val validation = validateSpecialLeaveDateEntry(
                candidateDate = normDate,
                targetSlot = slotNumber,
                existingSpecialDatesBySlot = existingSlots,
                existingPhAvailedDates = getHolidayAvailedDatesMap(appContext, yearKey, employeeId).values
            )
            if (validation.isFailure) {
                return@synchronized validation
            }

            val root = readJsonObject(appContext, KEY_SPECIAL_LEAVE_BY_YEAR_EMP)
            val compositeKey = "$yearKey|$employeeId"
            val empObj = root.optJSONObject(compositeKey) ?: JSONObject()
            empObj.put(slotNumber.toString(), normDate)
            root.put(compositeKey, empObj)
            writeJsonObject(appContext, KEY_SPECIAL_LEAVE_BY_YEAR_EMP, root)
            Result.success(Unit)
        }
        if (outcome.isSuccess) {
            FirestoreSyncManager.pushHolidayLeaveYear(appContext, yearKey, onCloudResult = onCloudResult)
        } else {
            onCloudResult?.invoke(false)
        }
        return outcome
    }

    internal fun validateSpecialLeaveDateEntry(
        candidateDate: String,
        targetSlot: Int,
        existingSpecialDatesBySlot: Map<Int, String>,
        existingPhAvailedDates: Collection<String>
    ): Result<Unit> {
        val normDate = normalizeDate(candidateDate)
        if (!isValidDate(normDate)) {
            return Result.failure(IllegalArgumentException("कृपया वैध तारीख निवडा."))
        }
        val duplicateSlot = existingSpecialDatesBySlot.entries
            .firstOrNull { (slot, d) -> slot != targetSlot && normalizeDate(d) == normDate }
            ?.key
        if (duplicateSlot != null) {
            val slotLabel = String.format(Locale.US, "%02d", duplicateSlot)
            return Result.failure(
                IllegalArgumentException("Duplicate Leave Entry! तारीख $normDate आधीच Special Leave $slotLabel मध्ये नोंदवलेली आहे.")
            )
        }
        if (existingPhAvailedDates.any { normalizeDate(it) == normDate }) {
            return Result.failure(
                IllegalArgumentException("Duplicate Leave Entry! तारीख $normDate आधीच Public Holiday रजेसाठी वापरलेली आहे.")
            )
        }
        return Result.success(Unit)
    }

    fun clearSpecialLeaveDate(
        context: Context,
        yearKey: String,
        employeeId: String,
        slotNumber: Int,
        onCloudResult: ((Boolean) -> Unit)? = null
    ): Result<Unit> {
        val appContext = context.applicationContext
        if (!RoleAccessController.canModifyEmployee(appContext, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(SecurityException("Permission denied."))
        }
        if (isRecordLocked(appContext, yearKey, employeeId)) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalStateException("ही नोंद लॉक आहे. बदलांसाठी प्रथम Unlock करा."))
        }
        if (employeeId.isBlank() || slotNumber !in 1..TOTAL_SPECIAL_LEAVES_PER_YEAR) {
            onCloudResult?.invoke(false)
            return Result.failure(IllegalArgumentException("Invalid special leave slot."))
        }
        val modified = synchronized(lock) {
            val root = readJsonObject(appContext, KEY_SPECIAL_LEAVE_BY_YEAR_EMP)
            val compositeKey = "$yearKey|$employeeId"
            val empObj = root.optJSONObject(compositeKey) ?: return@synchronized false
            if (!empObj.has(slotNumber.toString())) return@synchronized false
            empObj.remove(slotNumber.toString())
            root.put(compositeKey, empObj)
            writeJsonObject(appContext, KEY_SPECIAL_LEAVE_BY_YEAR_EMP, root)
            true
        }
        if (modified) {
            FirestoreSyncManager.pushHolidayLeaveYear(appContext, yearKey, onCloudResult = onCloudResult)
        } else {
            onCloudResult?.invoke(true)
        }
        return Result.success(Unit)
    }

    // --- Combined Summary for UI & PDF ---

    fun getEmployeeSummary(
        context: Context,
        yearKey: String,
        member: StaffMember
    ): EmployeeHolidayLeaveSummary {
        val holidays = getPublicHolidays(context, yearKey)
        val availedMap = getHolidayAvailedDatesMap(context, yearKey, member.id)
        val holidayEntries = holidays.map { holiday ->
            val availed = availedMap[holiday.id].orEmpty()
            PublicHolidayEntry(
                holiday = holiday,
                availedDate = availed,
                availedDayEnglish = getEnglishDayName(availed),
                availedDayMarathi = getMarathiDayName(availed)
            )
        }
        val specialSlots = getSpecialLeaveSlots(context, yearKey, member.id)
        val availedCount = specialSlots.count { it.isAvailed }
        val remainingCount = (TOTAL_SPECIAL_LEAVES_PER_YEAR - availedCount).coerceAtLeast(0)
        return EmployeeHolidayLeaveSummary(
            yearKey = yearKey,
            employeeId = member.id,
            employeeName = member.fullName,
            employeeNo = member.employeeNo.ifBlank { member.id },
            holidays = holidayEntries,
            specialLeaves = specialSlots,
            totalSpecialLeaves = TOTAL_SPECIAL_LEAVES_PER_YEAR,
            availedSpecialLeaves = availedCount,
            remainingSpecialLeaves = remainingCount
        )
    }

    // --- Cloud Sync Snapshot & Restore Helpers ---

    fun getAllStoredYearKeys(context: Context): Set<String> {
        val appContext = context.applicationContext
        synchronized(lock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val keys = linkedSetOf<String>()
            collectKeysFromJson(prefs.getString(KEY_HOLIDAYS_BY_YEAR, null)).forEach { keys.add(it) }
            collectYearPrefixesFromCompositeJson(prefs.getString(KEY_PH_AVAILED_BY_YEAR_EMP, null)).forEach { keys.add(it) }
            collectYearPrefixesFromCompositeJson(prefs.getString(KEY_SPECIAL_LEAVE_BY_YEAR_EMP, null)).forEach { keys.add(it) }
            return keys.sortedBy { extractStartYear(it) }.toSet()
        }
    }

    fun getYearHolidayLeaveData(context: Context, yearKey: String): YearHolidayLeaveData {
        val appContext = context.applicationContext
        synchronized(lock) {
            return getYearHolidayLeaveDataLocked(appContext, yearKey)
        }
    }

    fun getAllYearHolidayLeaveData(context: Context): List<YearHolidayLeaveData> {
        val appContext = context.applicationContext
        synchronized(lock) {
            val keys = getAllStoredYearKeys(appContext)
            return keys.map { getYearHolidayLeaveDataLocked(appContext, it) }
        }
    }

    fun replaceAllFromCloud(context: Context, years: List<YearHolidayLeaveData>): Boolean {
        val appContext = context.applicationContext
        synchronized(lock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val oldHolidaysJson = prefs.getString(KEY_HOLIDAYS_BY_YEAR, null)
            val oldPhJson = prefs.getString(KEY_PH_AVAILED_BY_YEAR_EMP, null)
            val oldSpJson = prefs.getString(KEY_SPECIAL_LEAVE_BY_YEAR_EMP, null)

            val holidaysRoot = JSONObject()
            val phRoot = JSONObject()
            val spRoot = JSONObject()
            val lockedRoot = JSONObject()

            val sortedYears = years
                .filter { it.yearKey.isNotBlank() }
                .distinctBy { it.yearKey }
                .sortedBy { extractStartYear(it.yearKey) }

            sortedYears.forEach { yearData ->
                val yearKey = yearData.yearKey
                val sortedHolidays = yearData.holidays
                    .map { holiday ->
                        val normDate = normalizeDate(holiday.date)
                        holiday.copy(
                            yearKey = yearKey,
                            date = normDate,
                            dayName = holiday.dayName.ifBlank { formatCombinedDayName(normDate) }
                        )
                    }
                    .sortedWith(
                        compareBy<PublicHoliday> { sortableDateKey(it.date) }
                            .thenBy { it.name.lowercase(Locale.ROOT) }
                            .thenBy { it.id }
                    )
                if (sortedHolidays.isNotEmpty()) {
                    val arr = JSONArray()
                    sortedHolidays.forEach { arr.put(it.toJson()) }
                    holidaysRoot.put(yearKey, arr)
                }

                yearData.phAvailedByEmployee.entries
                    .sortedBy { it.key }
                    .forEach { (empId, holidayMap) ->
                        if (empId.isBlank()) return@forEach
                        val validEntries = holidayMap.entries
                            .mapNotNull { (holidayId, rawDate) ->
                                val normDate = normalizeDate(rawDate)
                                if (holidayId.isNotBlank() && isValidDate(normDate)) {
                                    holidayId to normDate
                                } else {
                                    null
                                }
                            }
                            .sortedBy { it.first }
                        if (validEntries.isNotEmpty()) {
                            val empObj = JSONObject()
                            validEntries.forEach { (hid, d) -> empObj.put(hid, d) }
                            phRoot.put("$yearKey|$empId", empObj)
                        }
                    }

                yearData.specialLeavesByEmployee.entries
                    .sortedBy { it.key }
                    .forEach { (empId, slotMap) ->
                        if (empId.isBlank()) return@forEach
                        val validEntries = slotMap.entries
                            .mapNotNull { (slotKey, rawDate) ->
                                val slotNum = slotKey.toIntOrNull()
                                val normDate = normalizeDate(rawDate)
                                if (slotNum != null && slotNum in 1..TOTAL_SPECIAL_LEAVES_PER_YEAR && isValidDate(normDate)) {
                                    slotNum to normDate
                                } else {
                                    null
                                }
                            }
                            .sortedBy { it.first }
                        if (validEntries.isNotEmpty()) {
                            val empObj = JSONObject()
                            validEntries.forEach { (slotNum, d) -> empObj.put(slotNum.toString(), d) }
                            spRoot.put("$yearKey|$empId", empObj)
                        }
                    }

                yearData.isLockedByEmployee.forEach { (empId, isLocked) ->
                    if (empId.isNotBlank() && isLocked) {
                        lockedRoot.put("$yearKey|$empId", true)
                    }
                }
            }

            val newHolidaysJson = holidaysRoot.toString()
            val newPhJson = phRoot.toString()
            val newSpJson = spRoot.toString()
            val newLockedJson = lockedRoot.toString()

            val oldLockedJson = prefs.getString(KEY_LOCKED_BY_YEAR_EMP, null)
            val changed = newHolidaysJson != (oldHolidaysJson ?: "{}") ||
                newPhJson != (oldPhJson ?: "{}") ||
                newSpJson != (oldSpJson ?: "{}") ||
                newLockedJson != (oldLockedJson ?: "{}")

            if (changed) {
                prefs.edit {
                    putString(KEY_HOLIDAYS_BY_YEAR, newHolidaysJson)
                    putString(KEY_PH_AVAILED_BY_YEAR_EMP, newPhJson)
                    putString(KEY_SPECIAL_LEAVE_BY_YEAR_EMP, newSpJson)
                    putString(KEY_LOCKED_BY_YEAR_EMP, newLockedJson)
                }
            }
            return changed
        }
    }

    private fun getYearHolidayLeaveDataLocked(context: Context, yearKey: String): YearHolidayLeaveData {
        val holidays = getPublicHolidays(context, yearKey)
        val prefix = "$yearKey|"

        val phRoot = readJsonObject(context, KEY_PH_AVAILED_BY_YEAR_EMP)
        val phByEmp = linkedMapOf<String, Map<String, String>>()
        phRoot.keys().asSequence().filter { it.startsWith(prefix) }.sorted().forEach { compositeKey ->
            val empId = compositeKey.removePrefix(prefix)
            if (empId.isBlank()) return@forEach
            val empObj = phRoot.optJSONObject(compositeKey) ?: return@forEach
            val map = linkedMapOf<String, String>()
            empObj.keys().asSequence().sorted().forEach { holidayId ->
                val normDate = normalizeDate(empObj.optString(holidayId, ""))
                if (holidayId.isNotBlank() && isValidDate(normDate)) {
                    map[holidayId] = normDate
                }
            }
            if (map.isNotEmpty()) {
                phByEmp[empId] = map
            }
        }

        val spRoot = readJsonObject(context, KEY_SPECIAL_LEAVE_BY_YEAR_EMP)
        val spByEmp = linkedMapOf<String, Map<String, String>>()
        spRoot.keys().asSequence().filter { it.startsWith(prefix) }.sorted().forEach { compositeKey ->
            val empId = compositeKey.removePrefix(prefix)
            if (empId.isBlank()) return@forEach
            val empObj = spRoot.optJSONObject(compositeKey) ?: return@forEach
            val map = linkedMapOf<String, String>()
            empObj.keys().asSequence().sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }.forEach { slotKey ->
                val slotNum = slotKey.toIntOrNull()
                val normDate = normalizeDate(empObj.optString(slotKey, ""))
                if (slotNum != null && slotNum in 1..TOTAL_SPECIAL_LEAVES_PER_YEAR && isValidDate(normDate)) {
                    map[slotNum.toString()] = normDate
                }
            }
            if (map.isNotEmpty()) {
                spByEmp[empId] = map
            }
        }

        val lockedRoot = readJsonObject(context, KEY_LOCKED_BY_YEAR_EMP)
        val lockedByEmp = linkedMapOf<String, Boolean>()
        lockedRoot.keys().asSequence().filter { it.startsWith(prefix) }.sorted().forEach { compositeKey ->
            val empId = compositeKey.removePrefix(prefix)
            if (empId.isNotBlank()) {
                lockedByEmp[empId] = lockedRoot.optBoolean(compositeKey, false)
            }
        }

        return YearHolidayLeaveData(
            yearKey = yearKey,
            holidays = holidays,
            phAvailedByEmployee = phByEmp,
            specialLeavesByEmployee = spByEmp,
            isLockedByEmployee = lockedByEmp
        )
    }

    private fun getSpecialLeaveDatesMapLocked(
        context: Context,
        yearKey: String,
        employeeId: String
    ): Map<Int, String> {
        if (employeeId.isBlank()) return emptyMap()
        val root = readJsonObject(context, KEY_SPECIAL_LEAVE_BY_YEAR_EMP)
        val empObj = root.optJSONObject("$yearKey|$employeeId") ?: return emptyMap()
        val result = linkedMapOf<Int, String>()
        empObj.keys().forEach { slotKey ->
            val slotNum = slotKey.toIntOrNull()
            val date = normalizeDate(empObj.optString(slotKey, ""))
            if (slotNum != null && slotNum in 1..TOTAL_SPECIAL_LEAVES_PER_YEAR && isValidDate(date)) {
                result[slotNum] = date
            }
        }
        return result
    }

    private fun readJsonObject(context: Context, key: String): JSONObject {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, null)
            ?: return JSONObject()
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun writeJsonObject(context: Context, key: String, obj: JSONObject) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(key, obj.toString())
            }
    }
}
