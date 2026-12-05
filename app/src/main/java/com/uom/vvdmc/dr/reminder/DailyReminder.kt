package com.uom.vvdmc.dr.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.uom.vvdmc.dr.MainActivity
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.ReportRepository
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.security.RoleAccessController
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action == EmployeeAlertServiceController.ACTION_RESTART_EMPLOYEE_ALERT_SERVICE) {
            RoleAccessController.sanitizeSession(context)
            if (RoleAccessController.isEmployeeSession(context)) {
                EmployeeAlertServiceController.startIfEmployee(context)
                AllowanceAlertWorkScheduler.ensureScheduled(context, triggerImmediateCheck = true)
            } else {
                EmployeeAlertServiceController.stop(context)
                AllowanceAlertWorkScheduler.cancel(context)
            }
            return
        }

        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            RoleAccessController.sanitizeSession(context)
            if (DailyReminderHelper.isReminderEnabled(context) && DailyReminderHelper.isAdminLoggedIn(context)) {
                DailyReminderHelper.scheduleShiftDutyAlerts(context)
            } else {
                DailyReminderHelper.cancelDailyReminder(context)
            }
            if (RoleAccessController.isEmployeeSession(context)) {
                EmployeeAlertServiceController.startIfEmployee(context)
                AllowanceAlertWorkScheduler.ensureScheduled(context, triggerImmediateCheck = true)
            } else {
                EmployeeAlertServiceController.stop(context)
                AllowanceAlertWorkScheduler.cancel(context)
            }
            return
        }

        if (DailyReminderHelper.isReminderEnabled(context) && DailyReminderHelper.isAdminLoggedIn(context)) {
            val shiftNumber = intent?.getIntExtra(DailyReminderHelper.EXTRA_SHIFT_NUMBER, 0) ?: 0
            DailyReminderHelper.showShiftDutyNotification(context, shiftNumber)
            if (shiftNumber in 1..3) {
                DailyReminderHelper.scheduleSingleShiftAlarm(context, shiftNumber, forceNextDay = true)
            } else {
                DailyReminderHelper.scheduleShiftDutyAlerts(context)
            }
        } else {
            DailyReminderHelper.cancelDailyReminder(context)
        }
    }
}

object DailyReminderHelper {
    private const val PREFS_NAME = "pdf_bills_prefs"
    private const val KEY_REMINDER_ENABLED = "daily_reminder_enabled"
    private const val KEY_REMINDER_HOUR = "daily_reminder_hour"
    private const val KEY_REMINDER_MINUTE = "daily_reminder_minute"

    private const val CHANNEL_ID = "admin_shift_duty_alert_channel_v2"
    private const val LEGACY_CHANNEL_ID = "admin_shift_duty_alert_channel"
    private const val ACTION_SHIFT_DUTY_ALERT = "com.uom.vvdmc.dr.ACTION_SHIFT_DUTY_ALERT"
    const val EXTRA_SHIFT_NUMBER = "extra_shift_number"

    private const val REQUEST_CODE_SHIFT_1 = 1001
    private const val REQUEST_CODE_SHIFT_2 = 1002
    private const val REQUEST_CODE_SHIFT_3 = 1003

    private data class ShiftTiming(
        val shiftNumber: Int,
        val hour: Int,
        val minute: Int,
        val title: String,
        val requestCode: Int
    )

    private val SHIFT_TIMINGS = listOf(
        ShiftTiming(1, 7, 0, "Shift 1 Duty Alert (07:00 - 15:00)", REQUEST_CODE_SHIFT_1),
        ShiftTiming(2, 15, 0, "Shift 2 Duty Alert (15:00 - 23:00)", REQUEST_CODE_SHIFT_2),
        ShiftTiming(3, 23, 0, "Shift 3 Duty Alert (23:00 - 07:00)", REQUEST_CODE_SHIFT_3)
    )

    fun isAdminLoggedIn(context: Context): Boolean {
        return RoleAccessController.isAdminSession(context)
    }

    fun isReminderEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMINDER_ENABLED, true)
    }

    fun getReminderTime(context: Context): Pair<Int, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hour = prefs.getInt(KEY_REMINDER_HOUR, 7).coerceIn(0, 23)
        val minute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
        return hour to minute
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun setShiftAlertsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_REMINDER_ENABLED, enabled)
        }
        if (enabled && isAdminLoggedIn(context)) {
            scheduleShiftDutyAlerts(context)
        } else {
            cancelDailyReminder(context)
        }
    }

    fun saveReminderSettings(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_REMINDER_ENABLED, enabled)
            putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23))
            putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 59))
        }
        if (enabled && isAdminLoggedIn(context)) {
            scheduleShiftDutyAlerts(context)
        } else {
            cancelDailyReminder(context)
        }
    }

    fun ensureNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Duty Alert (Admin)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies Admin at each shift start time (07:00, 15:00, 23:00)."
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleDailyReminder(context: Context, @Suppress("UNUSED_PARAMETER") hour: Int, @Suppress("UNUSED_PARAMETER") minute: Int) {
        scheduleShiftDutyAlerts(context)
    }

    fun scheduleShiftDutyAlerts(context: Context) {
        if (!isReminderEnabled(context) || !isAdminLoggedIn(context)) {
            cancelDailyReminder(context)
            return
        }
        ensureNotificationChannel(context)
        SHIFT_TIMINGS.forEach { shift ->
            scheduleSingleShiftAlarm(context, shift.shiftNumber, forceNextDay = false)
        }
    }

    fun scheduleSingleShiftAlarm(context: Context, shiftNumber: Int, forceNextDay: Boolean = false) {
        if (!isAdminLoggedIn(context)) return
        val shift = SHIFT_TIMINGS.find { it.shiftNumber == shiftNumber } ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = shiftPendingIntent(context, shift)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, shift.hour)
            set(Calendar.MINUTE, shift.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle alarm
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            pendingIntent
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        SHIFT_TIMINGS.forEach { shift ->
            alarmManager.cancel(shiftPendingIntent(context, shift))
        }
        // Also cancel any legacy single-alarm PendingIntent
        val legacyIntent = Intent(context, DailyReminderReceiver::class.java)
        val legacyPi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SHIFT_1,
            legacyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(legacyPi)
    }

    @SuppressLint("MissingPermission")
    fun showShiftDutyNotification(context: Context, requestedShiftNumber: Int): Boolean {
        if (!isAdminLoggedIn(context)) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        ensureNotificationChannel(context)

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val effectiveShiftNumber = if (requestedShiftNumber in 1..3) {
            requestedShiftNumber
        } else {
            when (currentHour) {
                in 7..14 -> 1
                in 15..22 -> 2
                else -> 3
            }
        }
        val shift = SHIFT_TIMINGS.find { it.shiftNumber == effectiveShiftNumber } ?: SHIFT_TIMINGS.first()

        val today = LocalDate.now()
        val todayStr = today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        val dayOfWeekStr = today.dayOfWeek.name.lowercase(Locale.ENGLISH)
            .replaceFirstChar { it.titlecase(Locale.ENGLISH) }

        val reports = ReportRepository(context).getAllReports()
        val todayReport = reports.find { normalizeDigits(it.date.trim()) == todayStr }

        val dutyGuards: List<String> = if (todayReport != null) {
            when (effectiveShiftNumber) {
                1 -> todayReport.shift1Staff
                2 -> todayReport.shift2Staff
                else -> todayReport.shift3Staff
            }.map { EmployeeNameMapper.toEnglishDisplayName(it.trim()) }.filter { it.isNotBlank() }
        } else {
            val assignments = StaffRepository(context).getShiftAssignmentsForDate(todayStr, dayOfWeekStr)
            when (effectiveShiftNumber) {
                1 -> assignments.shift1Guards
                2 -> assignments.shift2Guards
                else -> assignments.shift3Guards
            }.map { EmployeeNameMapper.toEnglishDisplayName(it.trim()) }.filter { it.isNotBlank() }
        }

        val statusNote = if (todayReport == null) {
            "Daily report pending — tap to enter"
        } else {
            "Daily report saved"
        }
        val bodyText = if (dutyGuards.isNotEmpty()) {
            "On Duty: ${dutyGuards.joinToString(", ")}\nDate: $todayStr • $statusNote"
        } else {
            "Shift ${shift.shiftNumber} started ($todayStr) • $statusNote"
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            shift.requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_daily_entry)
            .setContentTitle(shift.title)
            .setContentText(
                if (dutyGuards.isNotEmpty()) {
                    "On Duty: ${dutyGuards.joinToString(", ")}"
                } else {
                    "Shift ${shift.shiftNumber} started ($todayStr)"
                }
            )
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(shift.requestCode, notification)
        return true
    }

    fun sendTestShiftAlert(context: Context): Boolean {
        return showShiftDutyNotification(context, 0)
    }

    private fun shiftPendingIntent(context: Context, shift: ShiftTiming): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_SHIFT_DUTY_ALERT
            putExtra(EXTRA_SHIFT_NUMBER, shift.shiftNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            shift.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun normalizeDigits(input: String): String {
        val devanagariDigits = "०१२३४५६७८९"
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = devanagariDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return sb.toString()
    }
}

data class PaidAllowanceAlert(
    val key: String,
    val employeeName: String,
    val title: String,
    val monthTitle: String,
    val amount: Int,
    val paidDate: String,
    val timestamp: Long
)

object AllowanceNotificationHelper {
    const val EXTRA_OPEN_ALLOWANCE_TAB = "extra_open_allowance_tab"
    private const val PREFS_NAME = "allowance_notifications_prefs"
    private const val KEY_PENDING_ALERTS = "pending_employee_alerts"
    private const val KEY_NOTIFIED_ALERT_KEYS = "notified_alert_keys"
    private const val CHANNEL_ID = "allowance_paid_channel_v2"
    private const val LEGACY_CHANNEL_ID = "allowance_paid_channel"

    private val alertLock = Any()

    internal fun alertToken(key: String, timestamp: Long): String = "$key|$timestamp"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "भत्ता पेमेंट सूचना",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Admin ने OT किंवा Food Allowance Paid केल्यावर कर्मचाऱ्याला सूचना देते."
                enableVibration(true)
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun recordPaidAllowanceAndNotify(
        context: Context,
        key: String,
        employeeName: String,
        title: String,
        monthTitle: String,
        amount: Int,
        paidDate: String
    ) {
        if (!RoleAccessController.isAdminSession(context)) return
        val alert = PaidAllowanceAlert(
            key = key,
            employeeName = employeeName,
            title = title,
            monthTitle = monthTitle,
            amount = amount,
            paidDate = paidDate,
            timestamp = System.currentTimeMillis()
        )
        synchronized(alertLock) {
            val list = loadAllAlerts(context).filterNot { it.key == key }.toMutableList()
            list.add(alert)
            saveAllAlerts(context, list)
        }
        FirestoreSyncManager.pushAllowanceAlert(alert)
        showPaidNotification(context, alert)
    }

    fun removePendingAlert(context: Context, key: String) {
        if (!RoleAccessController.isAdminSession(context)) return
        synchronized(alertLock) {
            val list = loadAllAlerts(context).filterNot { it.key == key }
            saveAllAlerts(context, list)
            removeNotifiedKeys(context, setOf(key))
        }
        FirestoreSyncManager.deleteAllowanceAlerts(setOf(key))
        val notificationId = 2000 + (key.hashCode() and 0x7FFF)
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun getAllPendingAlerts(context: Context): List<PaidAllowanceAlert> {
        synchronized(alertLock) {
            return loadAllAlerts(context)
        }
    }

    fun replacePendingAlertsFromCloud(context: Context, cloudAlerts: List<PaidAllowanceAlert>): Boolean {
        synchronized(alertLock) {
            val existing = loadAllAlerts(context).sortedBy { it.key }
            val sortedCloud = cloudAlerts.sortedBy { it.key }
            val activeTokens = cloudAlerts.map { alertToken(it.key, it.timestamp) }.toSet()
            val activeKeys = cloudAlerts.map { it.key }.toSet()
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prevNotified = prefs.getStringSet(KEY_NOTIFIED_ALERT_KEYS, emptySet()).orEmpty()
            val pruned = prevNotified.filter { entry ->
                entry in activeTokens || entry in activeKeys
            }.toSet()
            if (pruned.size != prevNotified.size) {
                prefs.edit { putStringSet(KEY_NOTIFIED_ALERT_KEYS, pruned) }
            }
            if (existing == sortedCloud) return false
            saveAllAlerts(context, cloudAlerts)
            return true
        }
    }

    fun getPendingAlertsForEmployee(context: Context, employeeName: String): List<PaidAllowanceAlert> {
        val cleanEmp = employeeName.trim()
        if (cleanEmp.isBlank()) return emptyList()
        synchronized(alertLock) {
            return loadAllAlerts(context).filter { alert ->
                EmployeeNameMapper.matchesSamePerson(alert.employeeName, cleanEmp)
            }
        }
    }

    fun notifyActiveEmployeeForPendingAlerts(context: Context) {
        val appContext = context.applicationContext
        RoleAccessController.sanitizeSession(appContext)
        if (!RoleAccessController.isEmployeeSession(appContext)) return
        val empId = RoleAccessController.currentEmployeeId(appContext) ?: return
        val empName = StaffRepository(appContext).getStaffMembers()
            .find { it.id == empId && it.isActive }
            ?.fullName
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return
        val alerts = getPendingAlertsForEmployee(appContext, empName)
        if (alerts.isNotEmpty()) {
            notifyUnnotifiedAlertsForEmployee(appContext, alerts)
        }
    }

    fun notifyUnnotifiedAlertsForEmployee(context: Context, alerts: List<PaidAllowanceAlert>) {
        if (alerts.isEmpty()) return
        val appContext = context.applicationContext
        synchronized(alertLock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val notified = prefs.getStringSet(KEY_NOTIFIED_ALERT_KEYS, emptySet()).orEmpty().toMutableSet()
            var added = false
            alerts.forEach { alert ->
                val token = alertToken(alert.key, alert.timestamp)
                val alreadyNotified = token in notified || alert.key in notified
                if (!alreadyNotified && showPaidNotification(appContext, alert)) {
                    notified.add(token)
                    added = true
                }
            }
            if (added) {
                prefs.edit { putStringSet(KEY_NOTIFIED_ALERT_KEYS, notified) }
            }
        }
    }

    fun markAlertsSeen(context: Context, keys: Set<String>) {
        if (keys.isEmpty()) return
        val appContext = context.applicationContext
        val allowedKeys: Set<String>
        synchronized(alertLock) {
            val allAlerts = loadAllAlerts(appContext)
            allowedKeys = if (RoleAccessController.isAdminSession(appContext)) {
                keys
            } else {
                val empId = RoleAccessController.currentEmployeeId(appContext) ?: return
                val empName = StaffRepository(appContext).getStaffMembers()
                    .find { it.id == empId && it.isActive }
                    ?.fullName
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: return
                allAlerts
                    .filter { it.key in keys && EmployeeNameMapper.matchesSamePerson(it.employeeName, empName) }
                    .map { it.key }
                    .toSet()
            }
            if (allowedKeys.isEmpty()) return
            val remaining = allAlerts.filterNot { it.key in allowedKeys }
            saveAllAlerts(appContext, remaining)
            removeNotifiedKeys(appContext, allowedKeys)
        }
        allowedKeys.forEach { key ->
            val notificationId = 2000 + (key.hashCode() and 0x7FFF)
            NotificationManagerCompat.from(appContext).cancel(notificationId)
        }
        FirestoreSyncManager.deleteAllowanceAlerts(allowedKeys)
    }

    private fun removeNotifiedKeys(context: Context, keysToRemove: Set<String>) {
        if (keysToRemove.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_NOTIFIED_ALERT_KEYS, emptySet()).orEmpty()
        val updated = current.filterNot { entry ->
            entry in keysToRemove || keysToRemove.any { key -> entry.startsWith("$key|") }
        }.toSet()
        if (updated.size != current.size) {
            prefs.edit { putStringSet(KEY_NOTIFIED_ALERT_KEYS, updated) }
        }
    }

    @SuppressLint("MissingPermission")
    fun showPaidNotification(context: Context, alert: PaidAllowanceAlert): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        ensureChannel(appContext)

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ALLOWANCE_TAB, true)
        }
        val notificationId = 2000 + (alert.key.hashCode() and 0x7FFF)
        val contentIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayEmpName = EmployeeNameMapper.toEnglishDisplayName(alert.employeeName)
        val body = "$displayEmpName यांचा ${alert.monthTitle} चा ${alert.title} (₹${alert.amount}) Paid झाला आहे (${alert.paidDate})."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_allowance)
            .setContentTitle("भत्ता जमा झाला (Paid)")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(appContext).notify(notificationId, notification)
        return true
    }

    private fun loadAllAlerts(context: Context): List<PaidAllowanceAlert> {
        val raw = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PENDING_ALERTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<PaidAllowanceAlert>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    PaidAllowanceAlert(
                        key = obj.optString("key"),
                        employeeName = obj.optString("employeeName"),
                        title = obj.optString("title"),
                        monthTitle = obj.optString("monthTitle"),
                        amount = obj.optInt("amount", 0),
                        paidDate = obj.optString("paidDate"),
                        timestamp = obj.optLong("timestamp", 0L)
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAllAlerts(context: Context, alerts: List<PaidAllowanceAlert>) {
        val arr = JSONArray()
        alerts.forEach { alert ->
            val obj = JSONObject()
            obj.put("key", alert.key)
            obj.put("employeeName", alert.employeeName)
            obj.put("title", alert.title)
            obj.put("monthTitle", alert.monthTitle)
            obj.put("amount", alert.amount)
            obj.put("paidDate", alert.paidDate)
            obj.put("timestamp", alert.timestamp)
            arr.put(obj)
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_PENDING_ALERTS, arr.toString())
        }
    }
}
