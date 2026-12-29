package com.uom.vvdmc.dr.reminder

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.widget.AllowanceWidgetUpdater
import java.util.concurrent.TimeUnit

class AllowanceAlertSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        RoleAccessController.sanitizeSession(ctx)
        if (!RoleAccessController.isEmployeeSession(ctx)) {
            EmployeeAlertServiceController.stop(ctx)
            AllowanceAlertWorkScheduler.cancel(ctx)
            return Result.success()
        }

        EmployeeAlertServiceController.startIfEmployee(ctx)

        return try {
            val synced = FirestoreSyncManager.syncAllowanceAlertsOnceForEmployee(ctx)
            AllowanceWidgetUpdater.refreshAllSuspend(ctx)
            if (synced) Result.success() else Result.retry()
        } catch (e: Exception) {
            Log.w(TAG, "Background allowance alert sync failed", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "AllowanceAlertWorker"
    }
}

object AllowanceAlertWorkScheduler {
    private const val PERIODIC_WORK_NAME = "employee_allowance_alert_periodic_sync"
    private const val IMMEDIATE_WORK_NAME = "employee_allowance_alert_immediate_sync"

    fun ensureScheduled(context: Context, triggerImmediateCheck: Boolean = false) {
        val appContext = context.applicationContext
        RoleAccessController.sanitizeSession(appContext)
        if (!RoleAccessController.isEmployeeSession(appContext)) {
            cancel(appContext)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<AllowanceAlertSyncWorker>(
            15, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        val workManager = WorkManager.getInstance(appContext)
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )

        if (triggerImmediateCheck) {
            val immediateRequest = OneTimeWorkRequestBuilder<AllowanceAlertSyncWorker>()
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                immediateRequest
            )
        }
    }

    fun cancel(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }
}
