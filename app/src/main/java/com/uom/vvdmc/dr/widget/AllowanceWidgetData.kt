package com.uom.vvdmc.dr.widget

import android.content.Context
import com.uom.vvdmc.dr.data.AllowancePaidStore
import com.uom.vvdmc.dr.data.AllowanceRateStore
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.ReportRepository
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.security.RoleAccessController
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class AllowancePeriodSummary(
    val periodLabel: String,
    val earnedAmount: Int,
    val paidAmount: Int,
    val pendingAmount: Int,
    val paidPercent: Int,
    val pendingPercent: Int
)

data class AllowanceWidgetSnapshot(
    val isLoggedIn: Boolean,
    val isAdmin: Boolean,
    val displayOwnerLabel: String,
    val canSwitchEmployee: Boolean,
    val selectedIndex: Int,
    val totalChoices: Int,
    val monthly: AllowancePeriodSummary,
    val yearly: AllowancePeriodSummary,
    val updatedAtText: String
)

object AllowanceWidgetDataLoader {

    private fun normalizeDigits(input: String): String {
        val devanagariDigits = "०१२३४५६७८९"
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = devanagariDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun extractMonthKey(dateStr: String): String {
        val parts = normalizeDigits(dateStr.trim()).split("-")
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return ""
        val y = parts.getOrNull(2)?.toIntOrNull() ?: return ""
        return String.format(Locale.US, "%02d-%04d", m, y)
    }

    private fun extractYear(dateStr: String): Int {
        return normalizeDigits(dateStr.trim()).split("-").getOrNull(2)?.toIntOrNull() ?: 0
    }

    private fun formatShortOwnerName(rawName: String): String {
        val english = EmployeeNameMapper.toEnglishDisplayName(rawName)
            .replace(Regex("^(mr\\.?|mrs\\.?|ms\\.?|shri\\.?|smt\\.?)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
        val parts = english.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts.first()} ${parts.last()}".uppercase(Locale.ENGLISH)
            parts.size == 1 -> parts.first().uppercase(Locale.ENGLISH)
            else -> "EMPLOYEE"
        }
    }

    fun formatInr(amount: Int): String {
        return "₹${NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).format(amount)}"
    }

    fun loadSnapshot(context: Context, requestedEmpIndex: Int): AllowanceWidgetSnapshot {
        val appContext = context.applicationContext
        RoleAccessController.sanitizeSession(appContext)
        val role = RoleAccessController.getEffectiveSessionRole(appContext)
        val nowDate = LocalDate.now()
        val currentMonthKey = nowDate.format(DateTimeFormatter.ofPattern("MM-yyyy", Locale.US))
        val currentMonthLabel = nowDate.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
        val currentYear = nowDate.year
        val currentYearLabel = "YEAR $currentYear"
        val updatedTime = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))

        val emptyMonthly = AllowancePeriodSummary(currentMonthLabel, 0, 0, 0, 0, 0)
        val emptyYearly = AllowancePeriodSummary(currentYearLabel, 0, 0, 0, 0, 0)

        if (role == RoleAccessController.ROLE_NONE) {
            return AllowanceWidgetSnapshot(
                isLoggedIn = false,
                isAdmin = false,
                displayOwnerLabel = "",
                canSwitchEmployee = false,
                selectedIndex = 0,
                totalChoices = 0,
                monthly = emptyMonthly,
                yearly = emptyYearly,
                updatedAtText = updatedTime
            )
        }

        val staffRepo = StaffRepository(appContext)
        val allStaff = staffRepo.getStaffMembers()
        val reports = ReportRepository(appContext).getAllReports()
        val billsPrefs = appContext.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE)
        val paidPrefs = appContext.getSharedPreferences(AllowancePaidStore.PREFS_NAME, Context.MODE_PRIVATE)
        val defaultOtRate = billsPrefs.getString("ot_rate", "500")?.toDoubleOrNull() ?: 500.0
        val defaultFoodRate = billsPrefs.getString("food_rate", "100")?.toDoubleOrNull() ?: 100.0
        val dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(appContext)

        val yearReports = reports.filter { extractYear(it.date) == currentYear }
        val monthReports = yearReports.filter { extractMonthKey(it.date) == currentMonthKey }

        fun buildSummaryForEmployees(
            periodLabel: String,
            targetReports: List<com.uom.vvdmc.dr.model.DailyReport>,
            employees: List<String>
        ): AllowancePeriodSummary {
            val reportsByMonth = targetReports.groupBy { extractMonthKey(it.date) }
            var totalEarned = 0
            var totalPaid = 0
            var totalPending = 0

            employees.forEach { empName ->
                reportsByMonth.forEach { (monthKey, mReports) ->
                    var mOtDouble = 0.0
                    var mFoodDouble = 0.0
                    mReports.forEach { report ->
                        val dayCount = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                            raw.split("\n")
                                .map { it.trim() }
                                .count { it.isNotBlank() && EmployeeNameMapper.matchesRawEntry(it, empName) }
                        }
                        if (dayCount > 0) {
                            val dOt = AllowanceRateStore.resolveOtRate(report.date, empName, defaultOtRate, dateRateOverrides)
                            val dFood = AllowanceRateStore.resolveFoodRate(report.date, empName, defaultFoodRate, dateRateOverrides)
                            mOtDouble += dayCount * dOt
                            mFoodDouble += dayCount * dFood
                        }
                    }

                    val mOtAmt = mOtDouble.roundToInt()
                    val mFoodAmt = mFoodDouble.roundToInt()

                    if (mOtAmt > 0) {
                        val (isOtPaid, _) = AllowancePaidStore.readAllowancePaidState(paidPrefs, false, monthKey, empName)
                        totalEarned += mOtAmt
                        if (isOtPaid) totalPaid += mOtAmt else totalPending += mOtAmt
                    }
                    if (mFoodAmt > 0) {
                        val (isFoodPaid, _) = AllowancePaidStore.readAllowancePaidState(paidPrefs, true, monthKey, empName)
                        totalEarned += mFoodAmt
                        if (isFoodPaid) totalPaid += mFoodAmt else totalPending += mFoodAmt
                    }
                }
            }

            val paidPct = if (totalEarned > 0) {
                ((totalPaid.toFloat() / totalEarned.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            val pendingPct = if (totalEarned > 0) (100 - paidPct).coerceIn(0, 100) else 0

            return AllowancePeriodSummary(
                periodLabel = periodLabel,
                earnedAmount = totalEarned,
                paidAmount = totalPaid,
                pendingAmount = totalPending,
                paidPercent = paidPct,
                pendingPercent = pendingPct
            )
        }

        // Strict employee scoping: only the logged-in employee's own allowance data
        if (role == RoleAccessController.ROLE_EMPLOYEE) {
            val currentEmpId = RoleAccessController.currentEmployeeId(appContext)
            val member = allStaff.firstOrNull { it.id == currentEmpId && it.isActive }
            if (member == null) {
                return AllowanceWidgetSnapshot(
                    isLoggedIn = false,
                    isAdmin = false,
                    displayOwnerLabel = "",
                    canSwitchEmployee = false,
                    selectedIndex = 0,
                    totalChoices = 0,
                    monthly = emptyMonthly,
                    yearly = emptyYearly,
                    updatedAtText = updatedTime
                )
            }

            val empList = listOf(member.fullName)
            return AllowanceWidgetSnapshot(
                isLoggedIn = true,
                isAdmin = false,
                displayOwnerLabel = formatShortOwnerName(member.fullName),
                canSwitchEmployee = false,
                selectedIndex = 0,
                totalChoices = 1,
                monthly = buildSummaryForEmployees(currentMonthLabel, monthReports, empList),
                yearly = buildSummaryForEmployees(currentYearLabel, yearReports, empList),
                updatedAtText = updatedTime
            )
        }

        // Admin mode: index 0 = All Staff combined, indices 1..N = each employee individually
        val activeEmployees = allStaff
            .filter { it.isActive }
            .map { EmployeeNameMapper.toEnglishDisplayName(it.fullName) }
            .toMutableList()
        yearReports.forEach { report ->
            listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
                raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                    val base = EmployeeNameMapper.toEnglishDisplayName(entry.substringBefore(" (").trim())
                    if (base.isNotBlank() && activeEmployees.none { EmployeeNameMapper.matchesSamePerson(it, base) }) {
                        activeEmployees.add(base)
                    }
                }
            }
        }

        val totalChoices = 1 + activeEmployees.size
        val safeIndex = ((requestedEmpIndex % totalChoices) + totalChoices) % totalChoices
        val targetEmployees = if (safeIndex == 0) activeEmployees else listOf(activeEmployees[safeIndex - 1])
        val ownerLabel = if (safeIndex == 0) "ALL STAFF" else formatShortOwnerName(activeEmployees[safeIndex - 1])

        return AllowanceWidgetSnapshot(
            isLoggedIn = true,
            isAdmin = true,
            displayOwnerLabel = ownerLabel,
            canSwitchEmployee = activeEmployees.isNotEmpty(),
            selectedIndex = safeIndex,
            totalChoices = totalChoices,
            monthly = buildSummaryForEmployees(currentMonthLabel, monthReports, targetEmployees),
            yearly = buildSummaryForEmployees(currentYearLabel, yearReports, targetEmployees),
            updatedAtText = updatedTime
        )
    }
}
