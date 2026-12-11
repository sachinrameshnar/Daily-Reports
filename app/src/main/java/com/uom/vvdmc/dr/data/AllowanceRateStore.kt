package com.uom.vvdmc.dr.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.uom.vvdmc.dr.security.RoleAccessController
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class DateRateOverride(
    val date: String,
    val employeeName: String = "",
    val otRate: Double?,
    val foodRate: Double?,
    val note: String = "",
)

object AllowanceRateStore {
    private const val PREFS_BILLS = "pdf_bills_prefs"
    private const val KEY_DATE_RATE_OVERRIDES = "date_rate_overrides_json"

    fun normalizeDateKey(rawDate: String): String {
        val devanagariDigits = "०१२३४५६७८९"
        val sb = StringBuilder(rawDate.length)
        for (ch in rawDate.trim()) {
            val idx = devanagariDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        val ascii = sb.toString()
        val parts = ascii.split("-", "/", ".")
        if (parts.size == 3) {
            val d = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val y = parts[2].toIntOrNull()
            if (d != null && m != null && y != null && (d in 1..31) && (m in 1..12) && (y in 1900..2200)) {
                return String.format(Locale.US, "%02d-%02d-%04d", d, m, y)
            }
        }
        return ascii
    }

    fun normalizeEmployeeName(rawName: String?): String {
        return rawName?.trim()?.replace(Regex("\\s+"), " ") ?: ""
    }

    private fun overrideKey(date: String, employeeName: String): String {
        return "${normalizeDateKey(date)}|${normalizeEmployeeName(employeeName).lowercase(Locale.ROOT)}"
    }

    private fun matchesEmployeeName(overrideEmp: String, targetEmp: String?): Boolean {
        val cleanOverride = normalizeEmployeeName(overrideEmp)
        val cleanTarget = normalizeEmployeeName(targetEmp)
        if (cleanOverride.isBlank() || cleanTarget.isBlank()) return false
        return EmployeeNameMapper.matchesSamePerson(cleanOverride, cleanTarget)
    }

    fun sortableDateKey(rawDate: String): Long {
        val norm = normalizeDateKey(rawDate)
        val parts = norm.split("-")
        if (parts.size == 3) {
            val d = parts[0].toLongOrNull() ?: 0L
            val m = parts[1].toLongOrNull() ?: 0L
            val y = parts[2].toLongOrNull() ?: 0L
            return y * 10000L + m * 100L + d
        }
        return 0L
    }

    fun getOverridesJson(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_BILLS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DATE_RATE_OVERRIDES, "[]") ?: "[]"
    }

    fun parseOverridesJson(jsonText: String?): List<DateRateOverride> {
        if (jsonText.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(jsonText)
            val result = mutableListOf<DateRateOverride>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val date = normalizeDateKey(obj.optString("date", ""))
                if (date.isBlank()) continue
                val employeeName = normalizeEmployeeName(obj.optString("employeeName", ""))
                val otRate = if (obj.has("otRate") && !obj.isNull("otRate")) {
                    obj.optDouble("otRate").takeIf { !it.isNaN() && it >= 0.0 }
                } else {
                    null
                }
                val foodRate = if (obj.has("foodRate") && !obj.isNull("foodRate")) {
                    obj.optDouble("foodRate").takeIf { !it.isNaN() && it >= 0.0 }
                } else {
                    null
                }
                if (otRate == null && foodRate == null) continue
                val note = obj.optString("note", "").trim()
                result.add(
                    DateRateOverride(
                        date = date,
                        employeeName = employeeName,
                        otRate = otRate,
                        foodRate = foodRate,
                        note = note,
                    )
                )
            }
            result
                .distinctBy { overrideKey(it.date, it.employeeName) }
                .sortedWith(
                    compareByDescending<DateRateOverride> { sortableDateKey(it.date) }
                        .thenBy { it.employeeName.lowercase(Locale.ROOT) }
                )
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeOverrides(list: List<DateRateOverride>): String {
        val arr = JSONArray()
        list
            .distinctBy { overrideKey(it.date, it.employeeName) }
            .sortedWith(
                compareByDescending<DateRateOverride> { sortableDateKey(it.date) }
                    .thenBy { normalizeEmployeeName(it.employeeName).lowercase(Locale.ROOT) }
            )
            .forEach { item ->
                val date = normalizeDateKey(item.date)
                val empName = normalizeEmployeeName(item.employeeName)
                if (date.isBlank() || (item.otRate == null && item.foodRate == null)) return@forEach
                val obj = JSONObject().apply {
                    put("date", date)
                    if (empName.isNotBlank()) put("employeeName", empName)
                    if (item.otRate != null) put("otRate", item.otRate)
                    if (item.foodRate != null) put("foodRate", item.foodRate)
                    if (item.note.isNotBlank()) put("note", item.note.trim())
                }
                arr.put(obj)
            }
        return arr.toString()
    }

    fun getOverridesList(context: Context): List<DateRateOverride> {
        return parseOverridesJson(getOverridesJson(context))
    }

    fun getOverridesByDateMap(context: Context): Map<String, List<DateRateOverride>> {
        return getOverridesList(context).groupBy { it.date }
    }

    fun saveOverridesList(context: Context, list: List<DateRateOverride>): String {
        if (!RoleAccessController.isAdminSession(context)) {
            return getOverridesJson(context)
        }
        val json = serializeOverrides(list)
        val prefs = context.getSharedPreferences(PREFS_BILLS, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_DATE_RATE_OVERRIDES, json) }
        return json
    }

    fun saveOverridesJsonIfChanged(context: Context, rawJson: String): Boolean {
        val normalizedList = parseOverridesJson(rawJson)
        val normalizedJson = serializeOverrides(normalizedList)
        val prefs = context.getSharedPreferences(PREFS_BILLS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DATE_RATE_OVERRIDES, null)
        if (existing == normalizedJson) return false
        prefs.edit { putString(KEY_DATE_RATE_OVERRIDES, normalizedJson) }
        return true
    }

    fun upsertOverride(
        context: Context,
        override: DateRateOverride,
        previousOverride: DateRateOverride? = null,
    ): List<DateRateOverride> {
        if (!RoleAccessController.isAdminSession(context)) {
            return getOverridesList(context)
        }
        val norm = override.copy(
            date = normalizeDateKey(override.date),
            employeeName = normalizeEmployeeName(override.employeeName),
        )
        val newKey = overrideKey(norm.date, norm.employeeName)
        val prevKey = previousOverride?.let { overrideKey(it.date, it.employeeName) }
        val updated = getOverridesList(context)
            .filterNot {
                val key = overrideKey(it.date, it.employeeName)
                key == newKey || (prevKey != null && key == prevKey)
            }
            .toMutableList()
            .apply { add(norm) }
        saveOverridesList(context, updated)
        return parseOverridesJson(getOverridesJson(context))
    }

    fun deleteOverride(
        context: Context,
        date: String,
        employeeName: String = "",
    ): List<DateRateOverride> {
        if (!RoleAccessController.isAdminSession(context)) {
            return getOverridesList(context)
        }
        val targetKey = overrideKey(date, employeeName)
        val updated = getOverridesList(context).filterNot {
            overrideKey(it.date, it.employeeName) == targetKey
        }
        saveOverridesList(context, updated)
        return updated
    }

    private fun findMatchingOverrides(
        date: String,
        employeeName: String?,
        overridesByDate: Map<String, List<DateRateOverride>>,
    ): Pair<DateRateOverride?, DateRateOverride?> {
        if (overridesByDate.isEmpty()) return null to null
        val dayOverrides = overridesByDate[normalizeDateKey(date)] ?: return null to null
        val empSpecific = if (!employeeName.isNullOrBlank()) {
            val cleanTarget = normalizeEmployeeName(employeeName)
            dayOverrides.firstOrNull {
                it.employeeName.isNotBlank() &&
                    normalizeEmployeeName(it.employeeName).equals(cleanTarget, ignoreCase = true)
            } ?: dayOverrides.firstOrNull {
                it.employeeName.isNotBlank() && matchesEmployeeName(it.employeeName, cleanTarget)
            }
        } else {
            null
        }
        val allEmp = dayOverrides.firstOrNull { it.employeeName.isBlank() }
        return empSpecific to allEmp
    }

    fun resolveOtRate(
        date: String,
        employeeName: String?,
        defaultOtRate: Double,
        overridesByDate: Map<String, List<DateRateOverride>>,
    ): Double {
        val (empSpecific, allEmp) = findMatchingOverrides(date, employeeName, overridesByDate)
        return empSpecific?.otRate ?: allEmp?.otRate ?: defaultOtRate
    }

    fun resolveFoodRate(
        date: String,
        employeeName: String?,
        defaultFoodRate: Double,
        overridesByDate: Map<String, List<DateRateOverride>>,
    ): Double {
        val (empSpecific, allEmp) = findMatchingOverrides(date, employeeName, overridesByDate)
        return empSpecific?.foodRate ?: allEmp?.foodRate ?: defaultFoodRate
    }
}

enum class PaymentStatus(val label: String, val code: String) {
    PAID("PAID", "PAID"),
    UNPAID("UNPAID", "UNPAID"),
    PARTIAL("PARTIAL", "PARTIAL")
}

data class AllowancePaymentTransaction(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isFood: Boolean,
    val monthKey: String,
    val employeeName: String,
    val amountPaid: Int,
    val paymentDate: String,
    val paymentType: String = "Bank Transfer",
    val referenceNo: String = "",
    val remarks: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("isFood", isFood)
        obj.put("monthKey", monthKey)
        obj.put("employeeName", employeeName)
        obj.put("amountPaid", amountPaid)
        obj.put("paymentDate", paymentDate)
        obj.put("paymentType", paymentType)
        obj.put("referenceNo", referenceNo)
        obj.put("remarks", remarks)
        obj.put("timestamp", timestamp)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): AllowancePaymentTransaction {
            return AllowancePaymentTransaction(
                id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                isFood = obj.optBoolean("isFood", false),
                monthKey = obj.optString("monthKey", ""),
                employeeName = obj.optString("employeeName", ""),
                amountPaid = obj.optInt("amountPaid", 0),
                paymentDate = obj.optString("paymentDate", ""),
                paymentType = obj.optString("paymentType", "Bank Transfer"),
                referenceNo = obj.optString("referenceNo", ""),
                remarks = obj.optString("remarks", ""),
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        }
    }
}

object AllowancePaidStore {
    const val PREFS_NAME = "allowance_paid_prefs"

    fun allowancePaidKey(isFood: Boolean, monthKey: String, employeeName: String): String {
        val prefix = if (isFood) "emp_month_food" else "emp_month_ot"
        val canonicalName = EmployeeNameMapper.toMarathiPdfName(employeeName)
        return "${prefix}_${monthKey}_$canonicalName"
    }

    fun readAllowancePaidState(
        context: Context,
        isFood: Boolean,
        monthKey: String,
        employeeName: String
    ): Pair<Boolean, String?> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return readAllowancePaidState(prefs, isFood, monthKey, employeeName)
    }

    fun readAllowancePaidState(
        prefs: SharedPreferences,
        isFood: Boolean,
        monthKey: String,
        employeeName: String
    ): Pair<Boolean, String?> {
        val prefix = if (isFood) "emp_month_food" else "emp_month_ot"
        val keyPrefix = "${prefix}_${monthKey}_"
        val candidateKeys = listOf(
            "$keyPrefix${EmployeeNameMapper.toMarathiPdfName(employeeName)}",
            "$keyPrefix${EmployeeNameMapper.toEnglishDisplayName(employeeName)}",
            "$keyPrefix${employeeName.trim()}"
        ).distinct()

        for (key in candidateKeys) {
            if (prefs.contains(key)) {
                val isPaid = prefs.getBoolean(key, false)
                val paidDate = if (isPaid) prefs.getString("${key}_date", null) else null
                return isPaid to paidDate
            }
        }

        val matchingEntry = prefs.all.entries.firstOrNull { (k, v) ->
            k.startsWith(keyPrefix) &&
                !k.endsWith("_date") &&
                v is Boolean &&
                EmployeeNameMapper.matchesSamePerson(k.removePrefix(keyPrefix), employeeName)
        }
        if (matchingEntry != null) {
            val isPaid = matchingEntry.value as? Boolean ?: false
            val paidDate = if (isPaid) prefs.getString("${matchingEntry.key}_date", null) else null
            return isPaid to paidDate
        }

        return false to null
    }

    fun getPaymentTransactions(
        context: Context,
        isFood: Boolean,
        monthKey: String,
        employeeName: String
    ): List<AllowancePaymentTransaction> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString("key_payment_txns_v2", null) ?: return emptyList()
        val list = mutableListOf<AllowancePaymentTransaction>()
        try {
            val arr = JSONArray(rawJson)
            for (i in 0 until arr.length()) {
                val txn = AllowancePaymentTransaction.fromJson(arr.getJSONObject(i))
                if (txn.isFood == isFood && txn.monthKey == monthKey &&
                    EmployeeNameMapper.matchesSamePerson(txn.employeeName, employeeName)
                ) {
                    list.add(txn)
                }
            }
        } catch (_: Exception) {}
        return list.sortedBy { it.timestamp }
    }

    fun addPaymentTransaction(
        context: Context,
        transaction: AllowancePaymentTransaction
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString("key_payment_txns_v2", null)
        val list = mutableListOf<AllowancePaymentTransaction>()
        if (!rawJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(rawJson)
                for (i in 0 until arr.length()) {
                    list.add(AllowancePaymentTransaction.fromJson(arr.getJSONObject(i)))
                }
            } catch (_: Exception) {}
        }
        list.add(transaction)
        val newArr = JSONArray()
        list.forEach { newArr.put(it.toJson()) }
        prefs.edit { putString("key_payment_txns_v2", newArr.toString()) }
    }

    fun computeMonthPaymentStatus(
        context: Context,
        isFood: Boolean,
        monthKey: String,
        employeeName: String,
        totalDueAmount: Int
    ): Triple<PaymentStatus, Int, String> {
        val txns = getPaymentTransactions(context, isFood, monthKey, employeeName)
        val (isLegacyPaid, legacyDate) = readAllowancePaidState(context, isFood, monthKey, employeeName)

        val txnsPaidSum = txns.sumOf { it.amountPaid }

        val actualPaidAmount = when {
            txnsPaidSum > 0 -> txnsPaidSum
            isLegacyPaid -> totalDueAmount
            else -> 0
        }

        val status = when {
            totalDueAmount <= 0 -> PaymentStatus.UNPAID
            actualPaidAmount >= totalDueAmount -> PaymentStatus.PAID
            actualPaidAmount > 0 -> PaymentStatus.PARTIAL
            isLegacyPaid -> PaymentStatus.PAID
            else -> PaymentStatus.UNPAID
        }

        val dateText = when {
            txns.isNotEmpty() -> txns.last().paymentDate
            isLegacyPaid && !legacyDate.isNullOrBlank() -> legacyDate
            else -> "-"
        }

        return Triple(status, actualPaidAmount, dateText)
    }
}
