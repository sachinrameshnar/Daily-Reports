package com.uom.vvdmc.dr.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.uom.vvdmc.dr.MainActivity
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.security.RoleAccessController

class EmployeeAlertForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val appContext = applicationContext
        RoleAccessController.sanitizeSession(appContext)

        if (!promoteToForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!RoleAccessController.isEmployeeSession(appContext)) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        FirestoreSyncManager.startSync(appContext)
        AllowanceNotificationHelper.notifyActiveEmployeeForPendingAlerts(appContext)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val appContext = applicationContext
        RoleAccessController.sanitizeSession(appContext)
        if (RoleAccessController.isEmployeeSession(appContext)) {
            EmployeeAlertServiceController.scheduleRestartAlarm(appContext, delayMs = 1500L)
            AllowanceAlertWorkScheduler.ensureScheduled(appContext, triggerImmediateCheck = true)
        }
        super.onTaskRemoved(rootIntent)
    }

    private fun promoteToForeground(): Boolean {
        return try {
            ensureServiceChannel(this)
            val notification = buildServiceNotification(this)
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                SERVICE_NOTIFICATION_ID,
                notification,
                fgsType
            )
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start foreground notification", e)
            false
        }
    }

    companion object {
        private const val TAG = "EmpAlertFgService"
        private const val CHANNEL_ID = "employee_live_alert_service_v1"
        private const val SERVICE_NOTIFICATION_ID = 4101

        fun ensureServiceChannel(context: Context) {
            val manager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Live Allowance Alert Service",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "अॅप बंद असतानाही OT व Food Paid सूचना त्वरित मिळण्यासाठी सेवा सुरू ठेवते."
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }

        private fun buildServiceNotification(context: Context): Notification {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(AllowanceNotificationHelper.EXTRA_OPEN_ALLOWANCE_TAB, true)
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                SERVICE_NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_allowance)
                .setContentTitle("भत्ता सूचना सेवा सुरू आहे")
                .setContentText("OT / Food Paid होताच त्वरित Notification मिळेल")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setSilent(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(contentIntent)
                .build()
        }
    }
}

object EmployeeAlertServiceController {
    private const val TAG = "EmpAlertServiceCtrl"
    const val ACTION_RESTART_EMPLOYEE_ALERT_SERVICE =
        "com.uom.vvdmc.dr.ACTION_RESTART_EMPLOYEE_ALERT_SERVICE"
    private const val RESTART_REQUEST_CODE = 3101

    fun startIfEmployee(context: Context) {
        val appContext = context.applicationContext
        RoleAccessController.sanitizeSession(appContext)
        if (!RoleAccessController.isEmployeeSession(appContext)) {
            stop(appContext)
            return
        }
        val intent = Intent(appContext, EmployeeAlertForegroundService::class.java)
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start EmployeeAlertForegroundService from current state", e)
        }
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        cancelRestartAlarm(appContext)
        try {
            appContext.stopService(Intent(appContext, EmployeeAlertForegroundService::class.java))
        } catch (_: Exception) {
            // Ignore if service is not running
        }
    }

    fun scheduleRestartAlarm(context: Context, delayMs: Long = 1500L) {
        val appContext = context.applicationContext
        if (!RoleAccessController.isEmployeeSession(appContext)) return
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = restartPendingIntent(appContext)
        val triggerAt = SystemClock.elapsedRealtime() + delayMs.coerceAtLeast(500L)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }

    fun cancelRestartAlarm(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(restartPendingIntent(appContext))
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        val appContext = context.applicationContext
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(appContext.packageName)
    }

    @SuppressLint("BatteryLife")
    fun createBatteryOptimizationIntent(context: Context): Intent {
        val appContext = context.applicationContext
        return if (!isBatteryOptimizationIgnored(appContext)) {
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = "package:${appContext.packageName}".toUri()
            }
        } else {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }
    }

    private fun restartPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_RESTART_EMPLOYEE_ALERT_SERVICE
        }
        return PendingIntent.getBroadcast(
            context,
            RESTART_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
