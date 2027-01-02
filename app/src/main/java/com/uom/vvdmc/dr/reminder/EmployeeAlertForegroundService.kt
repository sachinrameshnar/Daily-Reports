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
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.net.toUri
import com.uom.vvdmc.dr.MainActivity
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.security.RoleAccessController

class EmployeeAlertForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val appContext = applicationContext
        RoleAccessController.sanitizeSession(appContext)
        // Satisfy startForegroundService contract if revived by an older sticky restart, then immediately dismiss and stop.
        promoteToForeground()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        val manager = appContext.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(SERVICE_NOTIFICATION_ID)
        manager?.deleteNotificationChannel(CHANNEL_ID)
        stopSelf()
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val appContext = applicationContext
        RoleAccessController.sanitizeSession(appContext)
        if (RoleAccessController.isEmployeeSession(appContext)) {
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
        internal const val CHANNEL_ID = "employee_live_alert_service_v1"
        internal const val SERVICE_NOTIFICATION_ID = 4101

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
    const val ACTION_RESTART_EMPLOYEE_ALERT_SERVICE =
        "com.uom.vvdmc.dr.ACTION_RESTART_EMPLOYEE_ALERT_SERVICE"
    private const val RESTART_REQUEST_CODE = 3101

    /**
     * Persistent foreground notification ("भत्ता सूचना सेवा सुरू आहे") is disabled.
     * Background allowance alerts are handled silently by AllowanceAlertWorkScheduler (WorkManager).
     */
    fun startIfEmployee(context: Context) {
        stop(context.applicationContext)
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        cancelRestartAlarm(appContext)
        try {
            appContext.stopService(Intent(appContext, EmployeeAlertForegroundService::class.java))
        } catch (_: Exception) {
            // Ignore if service is not running
        }
        try {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(EmployeeAlertForegroundService.SERVICE_NOTIFICATION_ID)
            manager?.deleteNotificationChannel(EmployeeAlertForegroundService.CHANNEL_ID)
        } catch (_: Exception) {
            // Ignore notification cleanup errors
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun scheduleRestartAlarm(context: Context, delayMs: Long = 1500L) {
        cancelRestartAlarm(context.applicationContext)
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
