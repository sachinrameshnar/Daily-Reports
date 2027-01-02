package com.uom.vvdmc.dr.data

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.uom.vvdmc.dr.model.AppClientDevice
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.DutyShift
import com.uom.vvdmc.dr.model.EmployeeMonthSetting
import com.uom.vvdmc.dr.model.MonthlyDutySchedule
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.reminder.AllowanceNotificationHelper
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import com.uom.vvdmc.dr.reminder.EmployeeAlertServiceController
import com.uom.vvdmc.dr.reminder.PaidAllowanceAlert
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.update.AppUpdateManager
import com.uom.vvdmc.dr.update.PushedAppUpdate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

data class CloudSyncStatus(
    val isOnline: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val pendingReportIds: Set<String> = emptySet(),
    val pendingReportsCount: Int = 0,
    val pendingStaffCount: Int = 0,
    val pendingSchedulesCount: Int = 0,
    val pendingHolidayLeavesCount: Int = 0,
    val pendingAllowanceCount: Int = 0,
    val pendingSettingsCount: Int = 0,
    val pendingPhotosCount: Int = 0,
    val lastError: String? = null
) {
    val totalPendingCount: Int
        get() = pendingReportsCount + pendingStaffCount + pendingSchedulesCount +
            pendingHolidayLeavesCount + pendingAllowanceCount + pendingSettingsCount + pendingPhotosCount

    val isAllSynced: Boolean
        get() = totalPendingCount == 0 && !isSyncing
}

object FirestoreSyncManager {
    private const val TAG = "FirestoreSyncManager"

    private const val COL_META = "meta"
    private const val DOC_BOOTSTRAP = "bootstrap"
    private const val COL_REPORTS = "reports"
    private const val COL_STAFF = "staff"
    private const val COL_SCHEDULES = "monthly_schedules"
    private const val COL_HOLIDAY_LEAVES = "holiday_special_leaves"
    private const val COL_ALLOWANCE_PAID = "allowance_paid"
    private const val COL_ALLOWANCE_ALERTS = "allowance_alerts"
    private const val COL_APP_CONFIG = "app_config"
    private const val DOC_SETTINGS = "settings"
    private const val COL_EMPLOYEE_PHOTOS = "employee_photos"
    private const val COL_DEVICE_SESSIONS = "device_sessions"
    private const val COL_APP_CLIENTS = "app_clients"

    private const val PREFS_SYNC = "cloud_sync_prefs"
    private const val KEY_BOOTSTRAP_DONE = "bootstrap_done"
    private const val KEY_KNOWN_CLOUD_REPORT_IDS = "known_cloud_report_ids"
    private const val KEY_KNOWN_CLOUD_STAFF_IDS = "known_cloud_staff_ids"
    private const val KEY_KNOWN_CLOUD_SCHEDULE_KEYS = "known_cloud_schedule_keys"
    private const val KEY_KNOWN_CLOUD_HOLIDAY_YEAR_KEYS = "known_cloud_holiday_year_keys"
    private const val KEY_TELEMETRY_LAST_SENT_AT = "telemetry_last_sent_at"
    private const val KEY_TELEMETRY_SIGNATURE = "telemetry_last_signature"
    private const val TELEMETRY_THROTTLE_MS = 15L * 60L * 1000L

    // Persistent Offline Sync Queue Keys
    private const val KEY_PENDING_REPORT_UPSERTS = "pending_report_upserts"
    private const val KEY_PENDING_REPORT_DELETES = "pending_report_deletes"
    private const val KEY_PENDING_STAFF_UPSERTS = "pending_staff_upserts"
    private const val KEY_PENDING_STAFF_DELETES = "pending_staff_deletes"
    private const val KEY_PENDING_SCHEDULE_UPSERTS = "pending_schedule_upserts"
    private const val KEY_PENDING_SCHEDULE_DELETES = "pending_schedule_deletes"
    private const val KEY_PENDING_HOLIDAY_YEAR_UPSERTS = "pending_holiday_year_upserts"
    private const val KEY_PENDING_HOLIDAY_YEAR_DELETES = "pending_holiday_year_deletes"
    private const val KEY_PENDING_ALLOWANCE_PAID = "pending_allowance_paid"
    private const val KEY_PENDING_ALERT_UPSERTS = "pending_alert_upserts"
    private const val KEY_PENDING_ALERT_DELETES = "pending_alert_deletes"
    private const val KEY_PENDING_RATES = "pending_rates"
    private const val KEY_PENDING_WA_SETTINGS = "pending_wa_settings"
    private const val KEY_PENDING_DRIVE_FOLDERS = "pending_drive_folders"
    private const val KEY_PENDING_ADMIN_CREDS = "pending_admin_creds"
    private const val KEY_PENDING_EMP_PINS = "pending_emp_pins"
    private const val KEY_PENDING_ADMIN_LOGOUT_ALL = "pending_admin_logout_all_at"
    private const val KEY_PENDING_EMP_LOGOUT_ALL = "pending_emp_logout_all"
    private const val KEY_PENDING_GITHUB_REPO = "pending_github_repo"
    private const val KEY_PENDING_APP_UPDATE_PUSH = "pending_app_update_push"
    private const val KEY_PENDING_PHOTO_UPSERTS = "pending_photo_upserts"
    private const val KEY_PENDING_PHOTO_DELETES = "pending_photo_deletes"
    private const val KEY_LAST_SYNCED_AT = "last_synced_at_ms"

    private val _reportsSyncVersion = MutableStateFlow(0)
    val reportsSyncVersion: StateFlow<Int> = _reportsSyncVersion.asStateFlow()

    private val _staffSyncVersion = MutableStateFlow(0)
    val staffSyncVersion: StateFlow<Int> = _staffSyncVersion.asStateFlow()

    fun notifyStaffChanged() {
        _staffSyncVersion.value++
    }

    private val _schedulesSyncVersion = MutableStateFlow(0)
    val schedulesSyncVersion: StateFlow<Int> = _schedulesSyncVersion.asStateFlow()

    private val _holidayLeaveSyncVersion = MutableStateFlow(0)
    val holidayLeaveSyncVersion: StateFlow<Int> = _holidayLeaveSyncVersion.asStateFlow()

    private val _allowancePaidSyncVersion = MutableStateFlow(0)
    val allowancePaidSyncVersion: StateFlow<Int> = _allowancePaidSyncVersion.asStateFlow()

    private val _allowanceAlertsSyncVersion = MutableStateFlow(0)
    val allowanceAlertsSyncVersion: StateFlow<Int> = _allowanceAlertsSyncVersion.asStateFlow()

    private val _settingsSyncVersion = MutableStateFlow(0)
    val settingsSyncVersion: StateFlow<Int> = _settingsSyncVersion.asStateFlow()

    private val _appUpdateSyncVersion = MutableStateFlow(0)
    val appUpdateSyncVersion: StateFlow<Int> = _appUpdateSyncVersion.asStateFlow()

    private val _photosSyncVersion = MutableStateFlow(0)
    val photosSyncVersion: StateFlow<Int> = _photosSyncVersion.asStateFlow()

    private val _appClients = MutableStateFlow<List<AppClientDevice>>(emptyList())
    val appClients: StateFlow<List<AppClientDevice>> = _appClients.asStateFlow()

    private val _deviceForceLogoutVersion = MutableStateFlow(0)
    val deviceForceLogoutVersion: StateFlow<Int> = _deviceForceLogoutVersion.asStateFlow()

    private val _syncStatus = MutableStateFlow(CloudSyncStatus())
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    @SuppressLint("StaticFieldLeak")
    @Volatile
    private var appCtx: Context? = null
    @Volatile
    private var started = false
    @Volatile
    private var listenersAttached = false
    @Volatile
    private var networkCallbackRegistered = false
    private val queueLock = Any()
    private val listeners = mutableListOf<ListenerRegistration>()
    @Volatile
    private var appClientsListener: ListenerRegistration? = null
    @Volatile
    private var selfClientListener: ListenerRegistration? = null
    @Volatile
    private var listeningSelfUid: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun db() = Firebase.firestore
    private fun auth() = FirebaseAuth.getInstance()

    private fun isAdminSession(): Boolean {
        return appCtx?.let { RoleAccessController.isAdminSession(it) } == true
    }

    private fun canModifyEmployee(employeeId: String): Boolean {
        return appCtx?.let { RoleAccessController.canModifyEmployee(it, employeeId) } == true
    }

    private fun canDeleteAlerts(): Boolean {
        val ctx = appCtx ?: return false
        return RoleAccessController.isAdminSession(ctx) || RoleAccessController.isEmployeeSession(ctx)
    }

    private fun canSyncHolidayLeave(): Boolean = true

    private fun scrubNonAdminPendingQueue(context: Context) {
        if (RoleAccessController.isAdminFlavor()) return
        val prefs = context.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
        prefs.edit {
            remove(KEY_PENDING_REPORT_UPSERTS)
            remove(KEY_PENDING_REPORT_DELETES)
            remove(KEY_PENDING_STAFF_DELETES)
            remove(KEY_PENDING_SCHEDULE_UPSERTS)
            remove(KEY_PENDING_SCHEDULE_DELETES)
            remove(KEY_PENDING_HOLIDAY_YEAR_DELETES)
            remove(KEY_PENDING_ALLOWANCE_PAID)
            remove(KEY_PENDING_ALERT_UPSERTS)
            remove(KEY_PENDING_RATES)
            remove(KEY_PENDING_WA_SETTINGS)
            remove(KEY_PENDING_DRIVE_FOLDERS)
            remove(KEY_PENDING_ADMIN_CREDS)
            remove(KEY_PENDING_ADMIN_LOGOUT_ALL)
            remove(KEY_PENDING_GITHUB_REPO)
            remove(KEY_PENDING_APP_UPDATE_PUSH)
        }
    }

    fun init(context: Context) {
        if (appCtx == null) {
            appCtx = context.applicationContext
        }
        FirebaseUsageTracker.init(context.applicationContext)
        RoleAccessController.sanitizeSession(context.applicationContext)
        scrubNonAdminPendingQueue(context.applicationContext)
        refreshSyncStatus(context.applicationContext)
    }

    private fun trackQuerySnapshotRead(
        appContext: Context,
        collectionName: String,
        snapshot: QuerySnapshot
    ) {
        val activeChanges = snapshot.documentChanges.filter { it.type != DocumentChange.Type.REMOVED }
        if (activeChanges.isEmpty()) return
        val bytes = activeChanges.sumOf { change ->
            FirebaseUsageTracker.estimateDocumentSizeBytes(
                collectionName = collectionName,
                docId = change.document.id,
                data = change.document.data
            )
        }
        FirebaseUsageTracker.recordRead(
            context = appContext,
            count = activeChanges.size.toLong(),
            estimatedBytes = bytes
        )
    }

    private fun trackDocumentRead(
        appContext: Context,
        collectionName: String,
        doc: DocumentSnapshot
    ) {
        val bytes = if (doc.exists()) {
            FirebaseUsageTracker.estimateDocumentSizeBytes(collectionName, doc.id, doc.data)
        } else {
            0L
        }
        FirebaseUsageTracker.recordRead(appContext, count = 1L, estimatedBytes = bytes)
    }

    private fun trackDocumentWrite(
        collectionName: String,
        docId: String,
        data: Map<String, Any?>
    ) {
        val bytes = FirebaseUsageTracker.estimateDocumentSizeBytes(collectionName, docId, data)
        FirebaseUsageTracker.recordWrite(appCtx, count = 1L, estimatedBytes = bytes)
    }

    private fun trackDocumentDelete() {
        FirebaseUsageTracker.recordDelete(appCtx, count = 1L)
    }

    fun isOnline(context: Context? = appCtx): Boolean {
        val ctx = context?.applicationContext ?: appCtx ?: return false
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun refreshSyncStatus(
        context: Context? = appCtx,
        isSyncingOverride: Boolean? = null,
        lastError: String? = null,
        markSyncedNow: Boolean = false
    ) {
        val ctx = context?.applicationContext ?: appCtx ?: return
        synchronized(queueLock) {
            val prefs = ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            if (markSyncedNow) {
                prefs.edit { putLong(KEY_LAST_SYNCED_AT, nowMs) }
            }
            val reportUpserts = prefs.getStringSet(KEY_PENDING_REPORT_UPSERTS, emptySet())?.toSet() ?: emptySet()
            val reportDeletes = prefs.getStringSet(KEY_PENDING_REPORT_DELETES, emptySet())?.toSet() ?: emptySet()
            val staffUpserts = prefs.getStringSet(KEY_PENDING_STAFF_UPSERTS, emptySet())?.size ?: 0
            val staffDeletes = prefs.getStringSet(KEY_PENDING_STAFF_DELETES, emptySet())?.size ?: 0
            val scheduleUpserts = prefs.getStringSet(KEY_PENDING_SCHEDULE_UPSERTS, emptySet())?.size ?: 0
            val scheduleDeletes = prefs.getStringSet(KEY_PENDING_SCHEDULE_DELETES, emptySet())?.size ?: 0
            val holidayUpserts = prefs.getStringSet(KEY_PENDING_HOLIDAY_YEAR_UPSERTS, emptySet())?.size ?: 0
            val holidayDeletes = prefs.getStringSet(KEY_PENDING_HOLIDAY_YEAR_DELETES, emptySet())?.size ?: 0
            val paidPending = prefs.getStringSet(KEY_PENDING_ALLOWANCE_PAID, emptySet())?.size ?: 0
            val alertUpserts = prefs.getStringSet(KEY_PENDING_ALERT_UPSERTS, emptySet())?.size ?: 0
            val alertDeletes = prefs.getStringSet(KEY_PENDING_ALERT_DELETES, emptySet())?.size ?: 0
            val empPinsPending = prefs.getStringSet(KEY_PENDING_EMP_PINS, emptySet())?.size ?: 0
            val ratesPending = if (prefs.getBoolean(KEY_PENDING_RATES, false)) 1 else 0
            val waSettingsPending = if (prefs.getBoolean(KEY_PENDING_WA_SETTINGS, false)) 1 else 0
            val driveFoldersPending = if (prefs.getBoolean(KEY_PENDING_DRIVE_FOLDERS, false)) 1 else 0
            val adminCredsPending = if (prefs.getBoolean(KEY_PENDING_ADMIN_CREDS, false)) 1 else 0
            val adminLogoutAllPending = if (prefs.getLong(KEY_PENDING_ADMIN_LOGOUT_ALL, 0L) > 0L) 1 else 0
            val empLogoutAllPending = prefs.getStringSet(KEY_PENDING_EMP_LOGOUT_ALL, emptySet())?.size ?: 0
            val githubPending = if (prefs.getBoolean(KEY_PENDING_GITHUB_REPO, false)) 1 else 0
            val updatePushPending = if (prefs.getBoolean(KEY_PENDING_APP_UPDATE_PUSH, false)) 1 else 0
            val photoUpserts = prefs.getStringSet(KEY_PENDING_PHOTO_UPSERTS, emptySet())?.size ?: 0
            val photoDeletes = prefs.getStringSet(KEY_PENDING_PHOTO_DELETES, emptySet())?.size ?: 0
            val lastSynced = if (markSyncedNow) nowMs else prefs.getLong(KEY_LAST_SYNCED_AT, 0L)

            val pendingReportIds = reportUpserts + reportDeletes
            val prev = _syncStatus.value
            _syncStatus.value = CloudSyncStatus(
                isOnline = isOnline(ctx),
                isSyncing = isSyncingOverride ?: prev.isSyncing,
                lastSyncedAtMs = lastSynced,
                pendingReportIds = pendingReportIds,
                pendingReportsCount = pendingReportIds.size,
                pendingStaffCount = staffUpserts + staffDeletes,
                pendingSchedulesCount = scheduleUpserts + scheduleDeletes,
                pendingHolidayLeavesCount = holidayUpserts + holidayDeletes,
                pendingAllowanceCount = paidPending + alertUpserts + alertDeletes,
                pendingSettingsCount = ratesPending + waSettingsPending + driveFoldersPending + adminCredsPending + empPinsPending +
                    adminLogoutAllPending + empLogoutAllPending + githubPending + updatePushPending,
                pendingPhotosCount = photoUpserts + photoDeletes,
                lastError = lastError
            )
        }
    }

    fun runWithSaveToast(
        context: Context,
        actionLabel: String,
        action: (onCloudResult: (Boolean) -> Unit) -> Unit
    ) {
        val appContext = context.applicationContext
        if (!isOnline(appContext)) {
            action { }
            refreshSyncStatus(appContext)
            mainHandler.post {
                Toast.makeText(
                    appContext,
                    "$actionLabel (Offline — Will sync when online)",
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }

        val done = AtomicBoolean(false)
        val fallbackRunnable = Runnable {
            if (done.compareAndSet(false, true)) {
                Toast.makeText(
                    appContext,
                    "$actionLabel — Syncing to Cloud...",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        mainHandler.postDelayed(fallbackRunnable, 2200L)

        action { synced ->
            if (done.compareAndSet(false, true)) {
                mainHandler.removeCallbacks(fallbackRunnable)
                mainHandler.post {
                    val msg = if (synced) {
                        "$actionLabel & Synced to Cloud ✓"
                    } else {
                        "$actionLabel (Saved Offline — Will retry)"
                    }
                    Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun syncNow(
        context: Context,
        pushAllLocalIfRequested: Boolean = false,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        appCtx = appContext
        if (!isOnline(appContext)) {
            refreshSyncStatus(appContext, isSyncingOverride = false, lastError = "No internet connection")
            onComplete?.invoke(false, "Offline — Please connect to internet to sync.")
            return
        }

        refreshSyncStatus(appContext, isSyncingOverride = true, lastError = null)
        ensureAuth(
            onFailure = { e ->
                refreshSyncStatus(
                    appContext,
                    isSyncingOverride = false,
                    lastError = e.localizedMessage ?: "Cloud authentication failed"
                )
                onComplete?.invoke(false, "Cloud sync failed: ${e.localizedMessage ?: "Auth error"}")
            }
        ) {
            if (pushAllLocalIfRequested && RoleAccessController.isAdminSession(appContext)) {
                pushAllLocalDataToCloud(appContext) {
                    refreshSyncStatus(appContext, isSyncingOverride = false, lastError = null, markSyncedNow = true)
                    val remaining = _syncStatus.value.totalPendingCount
                    if (remaining == 0) {
                        onComplete?.invoke(true, "All data saved & synced to Cloud ✓")
                    } else {
                        onComplete?.invoke(false, "$remaining item(s) still pending. Please retry.")
                    }
                }
                return@ensureAuth
            }

            syncRoleSession(appContext) {
                checkBootstrapAndAttachListeners(appContext)
                flushPendingSync(appContext)
            }
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .get(Source.SERVER)
                .addOnSuccessListener { doc ->
                    trackDocumentRead(appContext, COL_APP_CONFIG, doc)
                    applyAppUpdateFromDocument(appContext, doc)
                    mainHandler.postDelayed({
                        refreshSyncStatus(appContext, isSyncingOverride = false, lastError = null, markSyncedNow = true)
                        val remaining = _syncStatus.value.totalPendingCount
                        if (remaining == 0) {
                            onComplete?.invoke(true, "All data synced to Cloud ✓")
                        } else {
                            onComplete?.invoke(false, "$remaining item(s) still uploading or pending.")
                        }
                    }, 700L)
                }
                .addOnFailureListener { e ->
                    refreshSyncStatus(
                        appContext,
                        isSyncingOverride = false,
                        lastError = e.localizedMessage ?: "Server unreachable"
                    )
                    onComplete?.invoke(false, "Sync failed: ${e.localizedMessage ?: "Check connection"}")
                }
        }
    }

    private fun ensureAuth(
        onFailure: ((Exception) -> Unit)? = null,
        onAuthenticated: () -> Unit
    ) {
        val firebaseAuth = auth()
        if (firebaseAuth.currentUser != null) {
            onAuthenticated()
            return
        }
        firebaseAuth.signInAnonymously()
            .addOnSuccessListener {
                onAuthenticated()
            }
            .addOnFailureListener { e ->
                started = false
                Log.w(TAG, "Anonymous auth failed (will retry when online)", e)
                refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                onFailure?.invoke(e)
            }
    }

    fun onAppForeground(context: Context) {
        val appContext = context.applicationContext
        appCtx = appContext
        RoleAccessController.sanitizeSession(appContext)
        scrubNonAdminPendingQueue(appContext)
        refreshSyncStatus(appContext)
        if (!started) {
            startSync(appContext)
        } else {
            syncRoleSession(appContext, forceTelemetry = false) {
                if (listenersAttached) {
                    flushPendingSync(appContext)
                }
            }
        }
    }

    fun startSync(context: Context) {
        val appContext = context.applicationContext
        appCtx = appContext
        RoleAccessController.sanitizeSession(appContext)
        scrubNonAdminPendingQueue(appContext)
        registerNetworkMonitor(appContext)
        refreshSyncStatus(appContext)

        if (started && listenersAttached) {
            syncRoleSession(appContext, forceTelemetry = false) {
                flushPendingSync(appContext)
            }
            return
        }
        started = true

        ensureAuth {
            syncRoleSession(appContext, forceTelemetry = false) {
                checkBootstrapAndAttachListeners(appContext)
            }
        }
    }

    fun syncRoleSession(
        context: Context,
        forceTelemetry: Boolean = true,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        appCtx = appContext
        RoleAccessController.sanitizeSession(appContext)
        scrubNonAdminPendingQueue(appContext)
        ensureAuth(
            onFailure = { onComplete?.invoke(false) }
        ) {
            val uid = auth().currentUser?.uid
            if (uid.isNullOrBlank()) {
                onComplete?.invoke(false)
                return@ensureAuth
            }
            val effectiveRole = RoleAccessController.getEffectiveSessionRole(appContext)
            val authPrefs = appContext.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            val data: Map<String, Any> = when (effectiveRole) {
                RoleAccessController.ROLE_ADMIN -> mapOf(
                    "uid" to uid,
                    "role" to "admin",
                    "adminUsername" to (authPrefs.getString("admin_username", "admin") ?: "admin"),
                    "adminPin" to (authPrefs.getString("admin_pin", "1234") ?: "1234"),
                    "updatedAt" to System.currentTimeMillis()
                )
                RoleAccessController.ROLE_EMPLOYEE -> {
                    val empId = RoleAccessController.currentEmployeeId(appContext)
                    if (empId.isNullOrBlank()) {
                        mapOf(
                            "uid" to uid,
                            "role" to "none",
                            "updatedAt" to System.currentTimeMillis()
                        )
                    } else {
                        mapOf(
                            "uid" to uid,
                            "role" to "employee",
                            "employeeId" to empId,
                            "updatedAt" to System.currentTimeMillis()
                        )
                    }
                }
                else -> mapOf(
                    "uid" to uid,
                    "role" to "none",
                    "updatedAt" to System.currentTimeMillis()
                )
            }
            db().collection(COL_DEVICE_SESSIONS).document(uid).set(data)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_DEVICE_SESSIONS, uid, data)
                    ensureSelfClientListener(appContext, uid)
                    updateAdminAppClientsListener(appContext)
                    syncAppClientTelemetry(appContext, force = forceTelemetry)
                    onComplete?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "syncRoleSession failed", e)
                    onComplete?.invoke(false)
                }
        }
    }

    fun clearRoleSession(context: Context, onComplete: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        appCtx = appContext
        updateAdminAppClientsListener(appContext)
        ensureAuth(
            onFailure = { onComplete?.invoke() }
        ) {
            val uid = auth().currentUser?.uid
            if (uid.isNullOrBlank()) {
                onComplete?.invoke()
                return@ensureAuth
            }
            val data = mapOf(
                "uid" to uid,
                "role" to "none",
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_DEVICE_SESSIONS).document(uid).set(data)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_DEVICE_SESSIONS, uid, data)
                    syncAppClientTelemetry(appContext, force = true)
                    onComplete?.invoke()
                }
                .addOnFailureListener { onComplete?.invoke() }
        }
    }

    private fun ensureSelfClientListener(appContext: Context, uid: String) {
        if (uid.isBlank()) return
        if (listeningSelfUid == uid && selfClientListener != null) return
        selfClientListener?.remove()
        listeningSelfUid = uid
        selfClientListener = db().collection(COL_APP_CLIENTS).document(uid)
            .addSnapshotListener { doc, error ->
                if (error != null || doc == null || !doc.exists() || doc.metadata.isFromCache) {
                    return@addSnapshotListener
                }
                val forceLogoutAt = doc.getLong("forceLogoutAt") ?: 0L
                val authPrefs = appContext.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                val prev = authPrefs.getLong("device_force_logout_at", 0L)
                if (forceLogoutAt > prev) {
                    authPrefs.edit { putLong("device_force_logout_at", forceLogoutAt) }
                    _deviceForceLogoutVersion.value++
                }
            }
    }

    private fun updateAdminAppClientsListener(appContext: Context) {
        if (!RoleAccessController.isAdminSession(appContext)) {
            appClientsListener?.remove()
            appClientsListener = null
            _appClients.value = emptyList()
            return
        }
        if (appClientsListener != null) return
        appClientsListener = db().collection(COL_APP_CLIENTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "App clients listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                trackQuerySnapshotRead(appContext, COL_APP_CLIENTS, snapshot)
                val parsed = snapshot.documents.mapNotNull { parseAppClientDocument(it) }
                _appClients.value = sortAppClients(parsed)
            }
    }

    fun syncAppClientTelemetry(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        appCtx = appContext
        if (!isOnline(appContext)) return
        ensureAuth {
            val uid = auth().currentUser?.uid
            if (uid.isNullOrBlank()) return@ensureAuth
            ensureSelfClientListener(appContext, uid)

            val effectiveRole = RoleAccessController.getEffectiveSessionRole(appContext)
            val roleStr = when (effectiveRole) {
                RoleAccessController.ROLE_ADMIN -> "admin"
                RoleAccessController.ROLE_EMPLOYEE -> "employee"
                else -> "none"
            }
            val flavorStr = AppUpdateManager.currentFlavor()
                .trim()
                .lowercase()
                .let { if (it == AppUpdateManager.FLAVOR_ADMIN) "admin" else "employee" }
            val empId = if (effectiveRole == RoleAccessController.ROLE_EMPLOYEE) {
                RoleAccessController.currentEmployeeId(appContext).orEmpty().trim().take(80)
            } else {
                ""
            }
            val empName = if (empId.isNotBlank()) {
                StaffRepository(appContext).getStaffMembers()
                    .firstOrNull { it.id == empId }
                    ?.fullName
                    .orEmpty()
                    .trim()
                    .take(150)
            } else {
                ""
            }
            val isLoggedIn = effectiveRole == RoleAccessController.ROLE_ADMIN ||
                (effectiveRole == RoleAccessController.ROLE_EMPLOYEE && empId.isNotBlank())
            val versionName = AppUpdateManager.getCurrentAppVersionName(appContext)
                .trim()
                .ifBlank { "1.0.0" }
                .take(40)
            val versionCode = AppUpdateManager.getCurrentAppVersionCode(appContext).coerceAtLeast(0L)
            val rawManufacturer = Build.MANUFACTURER.orEmpty().trim()
            val rawModel = Build.MODEL.orEmpty().trim()
            val deviceModel = when {
                rawModel.isBlank() && rawManufacturer.isBlank() -> "Android Device"
                rawModel.startsWith(rawManufacturer, ignoreCase = true) -> rawModel
                rawManufacturer.isBlank() -> rawModel
                else -> "$rawManufacturer $rawModel"
            }.take(120)
            val androidVersion = "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString()}"
                .trim()
                .take(40)
            val notificationsEnabled = try {
                NotificationManagerCompat.from(appContext).areNotificationsEnabled()
            } catch (_: Exception) {
                true
            }
            val batteryUnrestricted = try {
                EmployeeAlertServiceController.isBatteryOptimizationIgnored(appContext)
            } catch (_: Exception) {
                false
            }

            val signature = listOf(
                uid, roleStr, flavorStr, empId, empName, versionName, versionCode.toString(),
                deviceModel, androidVersion, isLoggedIn.toString(),
                notificationsEnabled.toString(), batteryUnrestricted.toString()
            ).joinToString("|")

            val syncPrefs = appContext.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
            val lastSentAt = syncPrefs.getLong(KEY_TELEMETRY_LAST_SENT_AT, 0L)
            val lastSignature = syncPrefs.getString(KEY_TELEMETRY_SIGNATURE, null)
            val nowMs = System.currentTimeMillis()
            if (!force && lastSignature == signature && (nowMs - lastSentAt) < TELEMETRY_THROTTLE_MS) {
                return@ensureAuth
            }

            val data = mapOf(
                "uid" to uid,
                "role" to roleStr,
                "flavor" to flavorStr,
                "employeeId" to empId,
                "employeeName" to empName,
                "appVersionName" to versionName,
                "appVersionCode" to versionCode,
                "deviceModel" to deviceModel,
                "androidVersion" to androidVersion,
                "isLoggedIn" to isLoggedIn,
                "notificationsEnabled" to notificationsEnabled,
                "batteryUnrestricted" to batteryUnrestricted,
                "lastActiveAt" to nowMs,
                "updatedAt" to nowMs
            )

            db().collection(COL_APP_CLIENTS).document(uid)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CLIENTS, uid, data)
                    syncPrefs.edit {
                        putLong(KEY_TELEMETRY_LAST_SENT_AT, nowMs)
                        putString(KEY_TELEMETRY_SIGNATURE, signature)
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "syncAppClientTelemetry failed", e)
                }
        }
    }

    suspend fun refreshAppClientsFromServer(context: Context): Result<List<AppClientDevice>> {
        val appContext = context.applicationContext
        appCtx = appContext
        if (!RoleAccessController.isAdminSession(appContext)) {
            return Result.failure(SecurityException("Admin access required"))
        }
        if (!ensureAuthSuspended()) {
            return Result.failure(IllegalStateException("Unable to authenticate with Firebase"))
        }
        val snapshot = fetchCollectionFromServer(COL_APP_CLIENTS)
            ?: return Result.failure(IllegalStateException("Could not load app users from server"))
        val bytes = snapshot.documents.sumOf { doc ->
            FirebaseUsageTracker.estimateDocumentSizeBytes(COL_APP_CLIENTS, doc.id, doc.data)
        }
        FirebaseUsageTracker.recordRead(
            context = appContext,
            count = snapshot.size().toLong().coerceAtLeast(1L),
            estimatedBytes = bytes
        )
        val parsed = sortAppClients(snapshot.documents.mapNotNull { parseAppClientDocument(it) })
        _appClients.value = parsed
        return Result.success(parsed)
    }

    fun forceLogoutAppClient(
        context: Context,
        targetUid: String,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val appContext = context.applicationContext
        appCtx = appContext
        if (!RoleAccessController.isAdminSession(appContext) || targetUid.isBlank()) {
            onComplete(false, "Admin access required.")
            return
        }
        ensureAuth(
            onFailure = { e -> onComplete(false, e.localizedMessage ?: "Auth failed") }
        ) {
            val nowMs = System.currentTimeMillis()
            val updateData = mapOf(
                "forceLogoutAt" to nowMs,
                "updatedAt" to nowMs
            )
            db().collection(COL_APP_CLIENTS).document(targetUid)
                .update(updateData)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CLIENTS, targetUid, updateData)
                    _appClients.value = _appClients.value.map {
                        if (it.uid == targetUid) it.copy(forceLogoutAt = nowMs, updatedAt = nowMs) else it
                    }
                    onComplete(true, "Remote logout signal sent ✓")
                }
                .addOnFailureListener { e ->
                    onComplete(false, e.localizedMessage ?: "Failed to send remote logout.")
                }
        }
    }

    fun deleteAppClient(
        context: Context,
        targetUid: String,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val appContext = context.applicationContext
        appCtx = appContext
        if (!RoleAccessController.isAdminSession(appContext) || targetUid.isBlank()) {
            onComplete(false, "Admin access required.")
            return
        }
        ensureAuth(
            onFailure = { e -> onComplete(false, e.localizedMessage ?: "Auth failed") }
        ) {
            db().collection(COL_APP_CLIENTS).document(targetUid)
                .delete()
                .addOnSuccessListener {
                    trackDocumentDelete()
                    _appClients.value = _appClients.value.filterNot { it.uid == targetUid }
                    onComplete(true, "Device record removed.")
                }
                .addOnFailureListener { e ->
                    onComplete(false, e.localizedMessage ?: "Failed to remove device record.")
                }
        }
    }

    private fun parseAppClientDocument(doc: DocumentSnapshot): AppClientDevice? {
        if (!doc.exists()) return null
        val uid = (doc.getString("uid") ?: doc.id).trim()
        if (uid.isBlank()) return null
        return AppClientDevice(
            uid = uid,
            role = doc.getString("role")?.trim().orEmpty().ifBlank { "none" },
            flavor = doc.getString("flavor")?.trim().orEmpty().ifBlank { "employee" },
            employeeId = doc.getString("employeeId")?.trim().orEmpty(),
            employeeName = doc.getString("employeeName")?.trim().orEmpty(),
            appVersionName = doc.getString("appVersionName")?.trim().orEmpty(),
            appVersionCode = (doc.getLong("appVersionCode") ?: 0L).coerceAtLeast(0L),
            deviceModel = doc.getString("deviceModel")?.trim().orEmpty(),
            androidVersion = doc.getString("androidVersion")?.trim().orEmpty(),
            isLoggedIn = doc.getBoolean("isLoggedIn") ?: false,
            notificationsEnabled = doc.getBoolean("notificationsEnabled") ?: true,
            batteryUnrestricted = doc.getBoolean("batteryUnrestricted") ?: false,
            lastActiveAt = doc.getLong("lastActiveAt") ?: 0L,
            updatedAt = doc.getLong("updatedAt") ?: 0L,
            forceLogoutAt = doc.getLong("forceLogoutAt") ?: 0L
        )
    }

    private fun sortAppClients(list: List<AppClientDevice>): List<AppClientDevice> {
        return list.sortedWith(
            compareByDescending<AppClientDevice> { it.isLoggedIn }
                .thenByDescending { it.lastActiveAt }
                .thenBy { it.employeeName.lowercase(java.util.Locale.ENGLISH) }
        )
    }

    private fun registerNetworkMonitor(appContext: Context) {
        if (networkCallbackRegistered) return
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val caps = cm.getNetworkCapabilities(network)
                    val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    refreshSyncStatus(appContext)
                    if (!hasInternet) return
                    ensureAuth {
                        checkBootstrapAndAttachListeners(appContext)
                        flushPendingSync(appContext)
                    }
                }

                override fun onLost(network: Network) {
                    refreshSyncStatus(appContext)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    refreshSyncStatus(appContext)
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            networkCallbackRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register network callback", e)
        }
    }

    private fun checkBootstrapAndAttachListeners(appContext: Context) {
        val syncPrefs = appContext.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
        if (syncPrefs.getBoolean(KEY_BOOTSTRAP_DONE, false)) {
            attachAllListeners(appContext)
            flushPendingSync(appContext)
            return
        }

        db().collection(COL_META).document(DOC_BOOTSTRAP)
            .get(Source.SERVER)
            .addOnSuccessListener { doc ->
                trackDocumentRead(appContext, COL_META, doc)
                if (doc.exists() && doc.getBoolean("seeded") == true) {
                    syncPrefs.edit { putBoolean(KEY_BOOTSTRAP_DONE, true) }
                    attachAllListeners(appContext)
                    flushPendingSync(appContext)
                } else if (RoleAccessController.isAdminSession(appContext)) {
                    pushAllLocalDataToCloud(appContext) {
                        syncPrefs.edit { putBoolean(KEY_BOOTSTRAP_DONE, true) }
                        attachAllListeners(appContext)
                    }
                } else {
                    attachAllListeners(appContext)
                }
            }
            .addOnFailureListener { e ->
                // Offline or network issue: attach listeners and queue stays safely on disk
                Log.w(TAG, "Bootstrap check failed (attaching listeners offline)", e)
                attachAllListeners(appContext)
            }
    }

    private fun attachAllListeners(appContext: Context) {
        if (listenersAttached) return
        listenersAttached = true
        val firestore = db()

        auth().currentUser?.uid?.let { ensureSelfClientListener(appContext, it) }
        updateAdminAppClientsListener(appContext)

        // 1. Daily Reports (Offline-safe 3-way merge)
        listeners += firestore.collection(COL_REPORTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Reports listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                trackQuerySnapshotRead(appContext, COL_REPORTS, snapshot)

                val remoteReports = snapshot.documents.mapNotNull { doc ->
                    val id = doc.getString("id") ?: doc.id
                    val date = doc.getString("date") ?: return@mapNotNull null
                    DailyReport(
                        id = id,
                        date = date,
                        dayOfWeek = doc.getString("dayOfWeek").orEmpty(),
                        shift1Staff = readStringList(doc.get("shift1Staff")),
                        shift2Staff = readStringList(doc.get("shift2Staff")),
                        shift3Staff = readStringList(doc.get("shift3Staff")),
                        relievers = readStringList(doc.get("relievers")),
                        shift1Absent = doc.getString("shift1Absent").orEmpty(),
                        shift1Ot = doc.getString("shift1Ot").orEmpty(),
                        shift2Absent = doc.getString("shift2Absent").orEmpty(),
                        shift2Ot = doc.getString("shift2Ot").orEmpty(),
                        shift3Absent = doc.getString("shift3Absent").orEmpty(),
                        shift3Ot = doc.getString("shift3Ot").orEmpty(),
                        specialNote = doc.getString("specialNote").orEmpty()
                    )
                }

                val knownCloudIds = getSyncSet(appContext, KEY_KNOWN_CLOUD_REPORT_IDS)
                val pendingUpserts = getSyncSet(appContext, KEY_PENDING_REPORT_UPSERTS)
                val pendingDeletes = getSyncSet(appContext, KEY_PENDING_REPORT_DELETES)
                val remoteById = remoteReports.associateBy { it.id }

                val localReports = ReportRepository(appContext).getAllReports()

                // Auto-migrate legacy UUID reports to date-based document IDs (Admin only)
                val migratedReports = mutableListOf<DailyReport>()
                val migratedOldIds = mutableSetOf<String>()
                if (!snapshot.metadata.hasPendingWrites() && isAdminSession()) {
                    remoteReports.forEach { remote ->
                        if (remote.id in pendingDeletes) return@forEach
                        val targetId = DailyReport.docIdForDate(remote.date)
                        if (remote.id != targetId) {
                            migratedOldIds.add(remote.id)
                            val migrated = remote.copy(id = targetId)
                            if (targetId in remoteById) {
                                deleteReport(remote.id)
                            } else {
                                migratedReports.add(migrated)
                                if (targetId !in pendingUpserts) {
                                    pushReport(migrated) {
                                        deleteReport(remote.id)
                                    }
                                }
                            }
                        }
                    }
                }

                val preservedLocalReports = localReports.mapNotNull { local ->
                    if (local.id in pendingDeletes || local.id in migratedOldIds) return@mapNotNull null
                    val targetId = DailyReport.docIdForDate(local.date)
                    val shouldPreserve = isAdminSession() && (
                        local.id in pendingUpserts ||
                            targetId in pendingUpserts ||
                            (local.id !in remoteById && targetId !in remoteById && local.id !in knownCloudIds)
                        )
                    if (!shouldPreserve) return@mapNotNull null
                    if (local.id == targetId) local else local.copy(id = targetId)
                }

                if (!snapshot.metadata.hasPendingWrites() && isAdminSession()) {
                    val unqueuedLocal = localReports.filter {
                        it.id !in remoteById &&
                            it.id !in knownCloudIds &&
                            it.id !in pendingDeletes &&
                            it.id !in pendingUpserts &&
                            it.id !in migratedOldIds
                    }
                    unqueuedLocal.forEach { local ->
                        val targetId = DailyReport.docIdForDate(local.date)
                        val normalized = if (local.id == targetId) local else local.copy(id = targetId)
                        if (local.id != targetId && local.id in remoteById) {
                            pushReport(normalized) { deleteReport(local.id) }
                        } else {
                            pushReport(normalized)
                        }
                    }
                }

                val preservedIds = preservedLocalReports.map { it.id }.toSet()
                val migratedIds = migratedReports.map { it.id }.toSet()
                val acceptedRemote = remoteReports.filter {
                    it.id !in pendingDeletes &&
                        it.id !in preservedIds &&
                        it.id !in migratedIds &&
                        it.id !in migratedOldIds
                }

                val mergedReports = (acceptedRemote + migratedReports + preservedLocalReports)
                    .distinctBy { DailyReport.docIdForDate(it.date) }
                    .sortedByDescending { dateSortKey(it.date) }

                val arr = JSONArray()
                mergedReports.forEach { arr.put(it.toJson()) }
                val newJson = arr.toString()
                val prefs = appContext.getSharedPreferences("reports_data_prefs", Context.MODE_PRIVATE)
                val oldJson = prefs.getString("key_reports_list", null)
                if (newJson != oldJson) {
                    prefs.edit { putString("key_reports_list", newJson) }
                    _reportsSyncVersion.value++
                }

                if (!snapshot.metadata.hasPendingWrites()) {
                    setSyncSet(appContext, KEY_KNOWN_CLOUD_REPORT_IDS, remoteById.keys)
                }
                refreshSyncStatus(appContext, markSyncedNow = true)
            }

        // 2. Staff Members (Offline-safe 3-way merge)
        listeners += firestore.collection(COL_STAFF)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Staff listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                trackQuerySnapshotRead(appContext, COL_STAFF, snapshot)

                val remoteStaff = snapshot.documents.mapNotNull { doc ->
                    val id = doc.getString("id") ?: doc.id
                    val fullName = doc.getString("fullName") ?: return@mapNotNull null
                    StaffMember(
                        id = id,
                        employeeNo = doc.getString("employeeNo").orEmpty(),
                        fullName = fullName,
                        mobile = doc.getString("mobile").orEmpty(),
                        joiningDate = doc.getString("joiningDate").orEmpty(),
                        bankName = doc.getString("bankName").orEmpty(),
                        bankAccountNo = doc.getString("bankAccountNo").orEmpty(),
                        ifscCode = doc.getString("ifscCode").orEmpty(),
                        isActive = doc.getBoolean("isActive") ?: true
                    )
                }

                val knownCloudIds = getSyncSet(appContext, KEY_KNOWN_CLOUD_STAFF_IDS)
                val pendingUpserts = getSyncSet(appContext, KEY_PENDING_STAFF_UPSERTS)
                val pendingDeletes = getSyncSet(appContext, KEY_PENDING_STAFF_DELETES)
                val remoteById = remoteStaff.associateBy { it.id }

                val localStaff = StaffRepository(appContext).getStaffMembers()
                val preservedLocal = localStaff.filter { local ->
                    local.id !in pendingDeletes && (
                        (local.id in pendingUpserts && canModifyEmployee(local.id)) ||
                            (isAdminSession() && local.id !in remoteById && local.id !in knownCloudIds)
                        )
                }

                val preservedIds = preservedLocal.map { it.id }.toSet()
                val acceptedRemote = remoteStaff.filter {
                    it.id !in pendingDeletes && it.id !in preservedIds
                }

                val mergedStaff = (acceptedRemote + preservedLocal)
                    .distinctBy { it.id }
                    .sortedBy { it.id }
                if (mergedStaff.isNotEmpty()) {
                    val arr = JSONArray()
                    mergedStaff.forEach { arr.put(it.toJson()) }
                    val newJson = arr.toString()
                    val prefs = appContext.getSharedPreferences("staff_prefs", Context.MODE_PRIVATE)
                    val oldJson = prefs.getString("key_staff_members_json", null)
                    if (newJson != oldJson) {
                        prefs.edit { putString("key_staff_members_json", newJson) }
                        _staffSyncVersion.value++
                    }
                }
                AllowanceNotificationHelper.notifyActiveEmployeeForPendingAlerts(appContext)

                if (!snapshot.metadata.hasPendingWrites() && remoteStaff.isNotEmpty()) {
                    setSyncSet(appContext, KEY_KNOWN_CLOUD_STAFF_IDS, remoteById.keys)
                }
                refreshSyncStatus(appContext, markSyncedNow = true)
            }

        // 3. Monthly Duty Schedules (Offline-safe 3-way merge)
        listeners += firestore.collection(COL_SCHEDULES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Schedules listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                trackQuerySnapshotRead(appContext, COL_SCHEDULES, snapshot)

                val remoteSchedules = snapshot.documents.mapNotNull { doc ->
                    val key = doc.getString("monthYearKey") ?: doc.id
                    if (key.isBlank()) return@mapNotNull null
                    val rawSettings = doc.get("settings") as? List<*> ?: emptyList<Any>()
                    val settings = rawSettings.mapNotNull { item ->
                        val map = item as? Map<*, *> ?: return@mapNotNull null
                        val empId = map["employeeId"] as? String ?: return@mapNotNull null
                        val empName = map["employeeName"] as? String ?: ""
                        val weeklyOff = map["weeklyOffDay"] as? String ?: "Monday"
                        val shiftName = map["defaultShift"] as? String ?: DutyShift.FIRST.name
                        val defaultShift = try {
                            DutyShift.valueOf(shiftName)
                        } catch (_: Exception) {
                            DutyShift.FIRST
                        }
                        val foodPageNo = map["foodPageNo"] as? String ?: ""
                        val otPageNo = map["otPageNo"] as? String ?: ""
                        val rawOverrides = map["dateOverrides"] as? Map<*, *> ?: emptyMap<Any, Any>()
                        val overrides = mutableMapOf<String, DutyShift>()
                        rawOverrides.forEach { (k, v) ->
                            val dateKey = k as? String ?: return@forEach
                            val sName = v as? String ?: return@forEach
                            try {
                                overrides[dateKey] = DutyShift.valueOf(sName)
                            } catch (_: Exception) {
                            }
                        }
                        EmployeeMonthSetting(
                            employeeId = empId,
                            employeeName = empName,
                            weeklyOffDay = weeklyOff,
                            defaultShift = defaultShift,
                            foodPageNo = foodPageNo,
                            otPageNo = otPageNo,
                            dateOverrides = overrides
                        )
                    }
                    MonthlyDutySchedule(monthYearKey = key, settings = settings)
                }

                val knownCloudKeys = getSyncSet(appContext, KEY_KNOWN_CLOUD_SCHEDULE_KEYS)
                val pendingUpserts = getSyncSet(appContext, KEY_PENDING_SCHEDULE_UPSERTS)
                val pendingDeletes = getSyncSet(appContext, KEY_PENDING_SCHEDULE_DELETES)
                val remoteByKey = remoteSchedules.associateBy { it.monthYearKey }

                val staffPrefs = appContext.getSharedPreferences("staff_prefs", Context.MODE_PRIVATE)
                val localSchedules = readLocalSchedules(staffPrefs)
                val preservedLocal = localSchedules.filter { local ->
                    isAdminSession() &&
                        local.monthYearKey !in pendingDeletes && (
                            local.monthYearKey in pendingUpserts ||
                                (local.monthYearKey !in remoteByKey && local.monthYearKey !in knownCloudKeys)
                            )
                }

                val preservedKeys = preservedLocal.map { it.monthYearKey }.toSet()
                val acceptedRemote = remoteSchedules.filter {
                    it.monthYearKey !in pendingDeletes && it.monthYearKey !in preservedKeys
                }

                val mergedSchedules = (acceptedRemote + preservedLocal)
                    .distinctBy { it.monthYearKey }
                    .sortedBy { it.monthYearKey }

                val arr = JSONArray()
                mergedSchedules.forEach { arr.put(it.toJson()) }
                val newJson = arr.toString()
                val oldJson = staffPrefs.getString("key_schedules_json", null)
                if (newJson != oldJson) {
                    staffPrefs.edit { putString("key_schedules_json", newJson) }
                    _schedulesSyncVersion.value++
                }

                if (!snapshot.metadata.hasPendingWrites()) {
                    setSyncSet(appContext, KEY_KNOWN_CLOUD_SCHEDULE_KEYS, remoteByKey.keys)
                }
                refreshSyncStatus(appContext, markSyncedNow = true)
            }

        // 4. Allowance Paid Status
        listeners += firestore.collection(COL_ALLOWANCE_PAID)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                trackQuerySnapshotRead(appContext, COL_ALLOWANCE_PAID, snapshot)

                val pendingPaidKeys = getSyncSet(appContext, KEY_PENDING_ALLOWANCE_PAID)
                val prefs = appContext.getSharedPreferences("allowance_paid_prefs", Context.MODE_PRIVATE)

                val docsById = snapshot.documents.associateBy { it.id }
                val latestByKey = linkedMapOf<String, com.google.firebase.firestore.DocumentSnapshot>()
                snapshot.documents.forEach { doc ->
                    val key = doc.getString("key") ?: return@forEach
                    val expectedId = readableAllowanceDocId(key)
                    val existing = latestByKey[key]
                    if (existing == null || doc.id == expectedId) {
                        latestByKey[key] = doc
                    }
                    if (!snapshot.metadata.hasPendingWrites() && doc.id != expectedId && isAdminSession()) {
                        val isPaid = doc.getBoolean("isPaid") ?: false
                        val paidDate = doc.getString("paidDate")?.takeIf { it.isNotBlank() }
                        if (expectedId !in docsById && key !in pendingPaidKeys) {
                            pushAllowancePaid(key, isPaid, paidDate) {
                                db().collection(COL_ALLOWANCE_PAID).document(doc.id).delete()
                                    .addOnSuccessListener { trackDocumentDelete() }
                            }
                        } else if (expectedId in docsById) {
                            db().collection(COL_ALLOWANCE_PAID).document(doc.id).delete()
                                .addOnSuccessListener { trackDocumentDelete() }
                        }
                    }
                }

                var changed = false
                prefs.edit {
                    latestByKey.forEach { (key, doc) ->
                        if (key in pendingPaidKeys) return@forEach
                        val isPaid = doc.getBoolean("isPaid") ?: false
                        val paidDate = doc.getString("paidDate")?.takeIf { it.isNotBlank() }

                        if (prefs.getBoolean(key, false) != isPaid) {
                            putBoolean(key, isPaid)
                            changed = true
                        }
                        val existingDate = prefs.getString("${key}_date", null)
                        if (isPaid && paidDate != null) {
                            if (existingDate != paidDate) {
                                putString("${key}_date", paidDate)
                                changed = true
                            }
                        } else if (!isPaid && existingDate != null) {
                            remove("${key}_date")
                            changed = true
                        }
                    }
                }
                if (changed) {
                    _allowancePaidSyncVersion.value++
                }
            }

        // 5. Allowance Paid Notifications / Alerts
        listeners += firestore.collection(COL_ALLOWANCE_ALERTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                trackQuerySnapshotRead(appContext, COL_ALLOWANCE_ALERTS, snapshot)

                val pendingUpserts = getSyncSet(appContext, KEY_PENDING_ALERT_UPSERTS)
                val pendingDeletes = getSyncSet(appContext, KEY_PENDING_ALERT_DELETES)
                val docsById = snapshot.documents.associateBy { it.id }

                val remoteAlerts = snapshot.documents.mapNotNull { doc ->
                    val key = doc.getString("key") ?: return@mapNotNull null
                    val empName = doc.getString("employeeName") ?: return@mapNotNull null
                    val alert = PaidAllowanceAlert(
                        key = key,
                        employeeName = empName,
                        title = doc.getString("title").orEmpty(),
                        monthTitle = doc.getString("monthTitle").orEmpty(),
                        amount = (doc.getLong("amount") ?: 0L).toInt(),
                        paidDate = doc.getString("paidDate").orEmpty(),
                        timestamp = doc.getLong("timestamp") ?: 0L
                    )
                    val expectedId = readableAllowanceDocId(key)
                    if (!snapshot.metadata.hasPendingWrites() &&
                        doc.id != expectedId &&
                        key !in pendingDeletes &&
                        isAdminSession()
                    ) {
                        if (expectedId in docsById) {
                            db().collection(COL_ALLOWANCE_ALERTS).document(doc.id).delete()
                                .addOnSuccessListener { trackDocumentDelete() }
                        } else if (key !in pendingUpserts) {
                            pushAllowanceAlert(alert) {
                                db().collection(COL_ALLOWANCE_ALERTS).document(doc.id).delete()
                                    .addOnSuccessListener { trackDocumentDelete() }
                            }
                        }
                    }
                    alert
                }.filter { it.key !in pendingDeletes && it.key !in pendingUpserts }

                val localPendingAlerts = AllowanceNotificationHelper.getAllPendingAlerts(appContext)
                    .filter { it.key in pendingUpserts && it.key !in pendingDeletes }

                val mergedAlerts = (remoteAlerts + localPendingAlerts).distinctBy { it.key }
                val changed = AllowanceNotificationHelper.replacePendingAlertsFromCloud(appContext, mergedAlerts)
                if (changed) {
                    _allowanceAlertsSyncVersion.value++
                }
                AllowanceNotificationHelper.notifyActiveEmployeeForPendingAlerts(appContext)
            }

        // 6. App Config (OT/Food Rates & Login Credentials)
        listeners += firestore.collection(COL_APP_CONFIG).document(DOC_SETTINGS)
            .addSnapshotListener { doc, error ->
                if (error != null || doc == null || !doc.exists() || doc.metadata.isFromCache) return@addSnapshotListener
                trackDocumentRead(appContext, COL_APP_CONFIG, doc)
                var changed = false

                val syncPrefs = appContext.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
                val pendingRates = syncPrefs.getBoolean(KEY_PENDING_RATES, false)
                val pendingWaSettings = syncPrefs.getBoolean(KEY_PENDING_WA_SETTINGS, false)
                val pendingDriveFolders = syncPrefs.getBoolean(KEY_PENDING_DRIVE_FOLDERS, false)
                val pendingAdminCreds = syncPrefs.getBoolean(KEY_PENDING_ADMIN_CREDS, false)
                val pendingEmpPins = getSyncSet(appContext, KEY_PENDING_EMP_PINS)
                val pendingAdminLogoutAll = syncPrefs.getLong(KEY_PENDING_ADMIN_LOGOUT_ALL, 0L) > 0L
                val pendingEmpLogoutAll = getSyncSet(appContext, KEY_PENDING_EMP_LOGOUT_ALL)

                val billsPrefs = appContext.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE)
                if (!pendingRates) {
                    val otRate = doc.getString("otRate")
                    val foodRate = doc.getString("foodRate")
                    val dateRateOverrides = doc.getString("dateRateOverrides")
                    val staffChangesDriveUrl = doc.getString("staffChangesDriveUrl")
                    billsPrefs.edit {
                        if (!otRate.isNullOrBlank() && billsPrefs.getString("ot_rate", null) != otRate) {
                            putString("ot_rate", otRate)
                            changed = true
                        }
                        if (!foodRate.isNullOrBlank() && billsPrefs.getString("food_rate", null) != foodRate) {
                            putString("food_rate", foodRate)
                            changed = true
                        }
                        if (!staffChangesDriveUrl.isNullOrBlank() && billsPrefs.getString("staff_changes_drive_url", null) != staffChangesDriveUrl) {
                            putString("staff_changes_drive_url", staffChangesDriveUrl)
                            changed = true
                        }
                    }
                    if (dateRateOverrides != null &&
                        AllowanceRateStore.saveOverridesJsonIfChanged(appContext, dateRateOverrides)
                    ) {
                        changed = true
                    }
                }
                if (!pendingWaSettings) {
                    val remoteLead = (doc.getLong("waLeadMinutes") ?: -1L).toInt()
                    val remoteLocation = doc.getString("waLocationName")?.trim()
                    if (remoteLead in DailyReminderHelper.ALLOWED_WA_LEAD_MINUTES &&
                        DailyReminderHelper.getWaLeadMinutes(appContext) != remoteLead
                    ) {
                        DailyReminderHelper.setWaLeadMinutes(appContext, remoteLead)
                        changed = true
                    }
                    if (!remoteLocation.isNullOrBlank() &&
                        billsPrefs.getString(DailyReminderHelper.KEY_WA_LOCATION_NAME, null) != remoteLocation
                    ) {
                        DailyReminderHelper.setWaLocationName(appContext, remoteLocation)
                        changed = true
                    }
                }
                if (!pendingDriveFolders) {
                    val remoteDriveJson = doc.getString("driveFoldersJson")
                    if (remoteDriveJson != null &&
                        DriveFoldersStore.saveFoldersJsonIfChanged(appContext, remoteDriveJson)
                    ) {
                        changed = true
                    }
                }

                val authPrefs = appContext.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                val adminUser = doc.getString("adminUsername")
                val adminPin = doc.getString("adminPin")
                val empPins = doc.get("employeePins") as? Map<*, *>
                val adminLogoutAllAt = doc.getLong("adminLogoutAllAt") ?: 0L
                val empLogoutAllMap = doc.get("employeeLogoutAllAt") as? Map<*, *>
                var adminCredsChanged = false
                authPrefs.edit {
                    if (RoleAccessController.isAdminFlavor()) {
                        if (!pendingAdminCreds) {
                            if (!adminUser.isNullOrBlank() && authPrefs.getString("admin_username", null) != adminUser) {
                                putString("admin_username", adminUser)
                                changed = true
                                adminCredsChanged = true
                            }
                            if (!adminPin.isNullOrBlank() && authPrefs.getString("admin_pin", null) != adminPin) {
                                putString("admin_pin", adminPin)
                                changed = true
                                adminCredsChanged = true
                            }
                        }
                        if (!pendingAdminLogoutAll && adminLogoutAllAt > authPrefs.getLong("admin_logout_all_at", 0L)) {
                            putLong("admin_logout_all_at", adminLogoutAllAt)
                            changed = true
                        }
                    } else {
                        remove("admin_username")
                        remove("admin_pin")
                        remove("admin_logout_all_at")
                    }
                    empPins?.forEach { (k, v) ->
                        val empId = k as? String ?: return@forEach
                        if (empId in pendingEmpPins) return@forEach
                        val pin = v as? String ?: return@forEach
                        val prefKey = "emp_pin_$empId"
                        if (pin.isNotBlank() && authPrefs.getString(prefKey, null) != pin) {
                            putString(prefKey, pin)
                            changed = true
                        }
                    }
                    empLogoutAllMap?.forEach { (k, v) ->
                        val empId = k as? String ?: return@forEach
                        if (empId in pendingEmpLogoutAll) return@forEach
                        val ts = (v as? Number)?.toLong() ?: return@forEach
                        val prefKey = "emp_logout_all_$empId"
                        if (ts > authPrefs.getLong(prefKey, 0L)) {
                            putLong(prefKey, ts)
                            changed = true
                        }
                    }
                }

                if (adminCredsChanged && RoleAccessController.isAdminSession(appContext)) {
                    syncRoleSession(appContext)
                }

                if (changed) {
                    _settingsSyncVersion.value++
                }

                applyAppUpdateFromDocument(appContext, doc, syncPrefs)
                refreshSyncStatus(appContext, markSyncedNow = true)
            }

        // 7. Employee Photos
        listeners += firestore.collection(COL_EMPLOYEE_PHOTOS)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                trackQuerySnapshotRead(appContext, COL_EMPLOYEE_PHOTOS, snapshot)

                val pendingUpserts = getSyncSet(appContext, KEY_PENDING_PHOTO_UPSERTS)
                val pendingDeletes = getSyncSet(appContext, KEY_PENDING_PHOTO_DELETES)

                val dir = File(appContext.filesDir, "emp_photos")
                if (!dir.exists()) dir.mkdirs()

                var changed = false
                val remoteIds = mutableSetOf<String>()

                snapshot.documents.forEach { doc ->
                    val empId = doc.getString("employeeId") ?: doc.id
                    val b64 = doc.getString("photoBase64") ?: return@forEach
                    if (empId.isBlank() || b64.isBlank()) return@forEach
                    remoteIds.add(empId)
                    if (empId in pendingUpserts || empId in pendingDeletes) return@forEach
                    try {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        val file = File(dir, "emp_$empId.jpg")
                        val existingBytes = if (file.exists()) file.readBytes() else null
                        if (existingBytes == null || !existingBytes.contentEquals(bytes)) {
                            file.writeBytes(bytes)
                            changed = true
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to decode photo for $empId", e)
                    }
                }

                dir.listFiles()?.forEach { file ->
                    val name = file.name
                    if (name.startsWith("emp_") && name.endsWith(".jpg")) {
                        val empId = name.removePrefix("emp_").removeSuffix(".jpg")
                        if (empId !in remoteIds && empId !in pendingUpserts && file.delete()) {
                            changed = true
                        }
                    }
                }

                if (changed) {
                    _photosSyncVersion.value++
                }
            }

        // 8. Public Holidays & Special Leaves (Disabled)
        if (canSyncHolidayLeave()) {
            listeners += firestore.collection(COL_HOLIDAY_LEAVES)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Holiday/Special Leave listener error", error)
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    trackQuerySnapshotRead(appContext, COL_HOLIDAY_LEAVES, snapshot)

                val remoteYears = snapshot.documents.mapNotNull { doc ->
                    val yearKey = (doc.getString("yearKey") ?: doc.id).trim()
                    if (yearKey.isBlank()) return@mapNotNull null

                    val rawHolidays = doc.get("holidays") as? List<*> ?: emptyList<Any>()
                    val holidays = rawHolidays.mapNotNull { item ->
                        val map = item as? Map<*, *> ?: return@mapNotNull null
                        val id = (map["id"] as? String)?.trim().orEmpty()
                        val name = (map["name"] as? String)?.trim().orEmpty()
                        val rawDate = (map["date"] as? String)?.trim().orEmpty()
                        val normDate = PublicHolidayLeaveStore.normalizeDate(rawDate)
                        if (id.isBlank() || name.isBlank() || !PublicHolidayLeaveStore.isValidDate(normDate)) {
                            return@mapNotNull null
                        }
                        val hYearKey = (map["yearKey"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: yearKey
                        val dayName = (map["dayName"] as? String)?.trim()?.takeIf { it.isNotBlank() }
                            ?: PublicHolidayLeaveStore.formatCombinedDayName(normDate)
                        PublicHoliday(
                            id = id,
                            yearKey = hYearKey,
                            name = name,
                            date = normDate,
                            dayName = dayName
                        )
                    }

                    val phAvailed = parseNestedStringMap(doc.get("phAvailed"))
                    val specialLeaves = parseNestedStringMap(doc.get("specialLeaves"))
                    val isLockedMap = parseNestedBooleanMap(doc.get("isLocked"))

                    YearHolidayLeaveData(
                        yearKey = yearKey,
                        holidays = holidays,
                        phAvailedByEmployee = phAvailed,
                        specialLeavesByEmployee = specialLeaves,
                        isLockedByEmployee = isLockedMap
                    )
                }

                val pendingDeletes = getSyncSet(appContext, KEY_PENDING_HOLIDAY_YEAR_DELETES)
                val remoteByKey = remoteYears.associateBy { it.yearKey }

                val localYears = PublicHolidayLeaveStore.getAllYearHolidayLeaveData(appContext)

                val allYearKeys = (remoteByKey.keys + localYears.map { it.yearKey }).distinct() - pendingDeletes
                val mergedYears = allYearKeys.map { yearKey ->
                    val remoteData = remoteByKey[yearKey]
                    val localData = localYears.firstOrNull { it.yearKey == yearKey }
                    mergeYearHolidayLeaveData(remoteData, localData)
                }.sortedBy { PublicHolidayLeaveStore.extractStartYear(it.yearKey) }

                if (PublicHolidayLeaveStore.replaceAllFromCloud(appContext, mergedYears)) {
                    _holidayLeaveSyncVersion.value++
                }

                if (!snapshot.metadata.hasPendingWrites()) {
                    setSyncSet(appContext, KEY_KNOWN_CLOUD_HOLIDAY_YEAR_KEYS, remoteByKey.keys)
                }
                refreshSyncStatus(appContext, markSyncedNow = true)
            }
        }
    }

    private fun mergeYearHolidayLeaveData(
        remote: YearHolidayLeaveData?,
        local: YearHolidayLeaveData?
    ): YearHolidayLeaveData {
        if (remote == null && local == null) {
            return YearHolidayLeaveData(
                yearKey = "",
                holidays = emptyList(),
                phAvailedByEmployee = emptyMap(),
                specialLeavesByEmployee = emptyMap()
            )
        }
        if (remote == null) return local!!
        if (local == null) return remote

        val combinedHolidays = if (remote.holidays.isNotEmpty()) {
            remote.holidays
        } else {
            local.holidays
        }
        val deduplicatedHolidays = combinedHolidays
            .distinctBy { it.id }
            .distinctBy { it.date }
            .sortedWith(
                compareBy<PublicHoliday> { PublicHolidayLeaveStore.sortableDateKey(it.date) }
                    .thenBy { it.name.trim().lowercase(java.util.Locale.ROOT) }
            )

        val allPhEmpIds = (local.phAvailedByEmployee.keys + remote.phAvailedByEmployee.keys).distinct()
        val mergedPhAvailed = allPhEmpIds.associateWith { empId ->
            val remoteMap = remote.phAvailedByEmployee[empId].orEmpty()
            val localMap = local.phAvailedByEmployee[empId].orEmpty()
            remoteMap + localMap
        }

        val allSpEmpIds = (local.specialLeavesByEmployee.keys + remote.specialLeavesByEmployee.keys).distinct()
        val mergedSpecialLeaves = allSpEmpIds.associateWith { empId ->
            val remoteMap = remote.specialLeavesByEmployee[empId].orEmpty()
            val localMap = local.specialLeavesByEmployee[empId].orEmpty()
            remoteMap + localMap
        }

        val allLockEmpIds = (local.isLockedByEmployee.keys + remote.isLockedByEmployee.keys).distinct()
        val mergedIsLocked = allLockEmpIds.associateWith { empId ->
            val localVal = local.isLockedByEmployee[empId]
            val remoteVal = remote.isLockedByEmployee[empId]
            localVal ?: remoteVal ?: false
        }

        return YearHolidayLeaveData(
            yearKey = remote.yearKey.ifBlank { local.yearKey },
            holidays = deduplicatedHolidays,
            phAvailedByEmployee = mergedPhAvailed,
            specialLeavesByEmployee = mergedSpecialLeaves,
            isLockedByEmployee = mergedIsLocked
        )
    }

    // --- Flush Offline Pending Queue When Online ---

    fun flushPendingSync(context: Context? = appCtx) {
        val appContext = context?.applicationContext ?: appCtx ?: return
        scrubNonAdminPendingQueue(appContext)
        val isAdmin = RoleAccessController.isAdminSession(appContext)
        val isEmployee = RoleAccessController.isEmployeeSession(appContext)
        if (!isAdmin && !isEmployee) return

        ensureAuth {
            if (isAdmin) {
                // 1. Pending Reports (Admin only)
                val pendingReportDeletes = getSyncSet(appContext, KEY_PENDING_REPORT_DELETES)
                pendingReportDeletes.forEach { deleteReport(it) }

                val pendingReportUpserts = getSyncSet(appContext, KEY_PENDING_REPORT_UPSERTS)
                if (pendingReportUpserts.isNotEmpty()) {
                    val reportsById = ReportRepository(appContext).getAllReports().associateBy { it.id }
                    pendingReportUpserts.forEach { id ->
                        val report = reportsById[id]
                        if (report != null) {
                            pushReport(report)
                        } else {
                            removeFromSyncSet(appContext, KEY_PENDING_REPORT_UPSERTS, id)
                        }
                    }
                }

                // 2. Pending Staff Deletes (Admin only)
                val pendingStaffDeletes = getSyncSet(appContext, KEY_PENDING_STAFF_DELETES)
                pendingStaffDeletes.forEach { deleteStaffMember(it) }
            }

            // 2b. Pending Staff Upserts (Admin or self Employee)
            val pendingStaffUpserts = getSyncSet(appContext, KEY_PENDING_STAFF_UPSERTS)
            if (pendingStaffUpserts.isNotEmpty()) {
                val staffById = StaffRepository(appContext).getStaffMembers().associateBy { it.id }
                pendingStaffUpserts.forEach { id ->
                    if (!RoleAccessController.canModifyEmployee(appContext, id)) return@forEach
                    val member = staffById[id]
                    if (member != null) {
                        pushStaffMember(member)
                    } else {
                        removeFromSyncSet(appContext, KEY_PENDING_STAFF_UPSERTS, id)
                    }
                }
            }

            if (isAdmin) {
                // 3. Pending Schedules (Admin only)
                val pendingScheduleDeletes = getSyncSet(appContext, KEY_PENDING_SCHEDULE_DELETES)
                pendingScheduleDeletes.forEach { deleteMonthlySchedule(it) }

                val pendingScheduleUpserts = getSyncSet(appContext, KEY_PENDING_SCHEDULE_UPSERTS)
                if (pendingScheduleUpserts.isNotEmpty()) {
                    val staffPrefs = appContext.getSharedPreferences("staff_prefs", Context.MODE_PRIVATE)
                    val schedulesByKey = readLocalSchedules(staffPrefs).associateBy { it.monthYearKey }
                    pendingScheduleUpserts.forEach { key ->
                        val schedule = schedulesByKey[key]
                        if (schedule != null) {
                            pushMonthlySchedule(schedule)
                        } else {
                            removeFromSyncSet(appContext, KEY_PENDING_SCHEDULE_UPSERTS, key)
                        }
                    }
                }

                // 3b. Pending Public Holidays & Special Leaves (Admin only)
                val pendingHolidayDeletes = getSyncSet(appContext, KEY_PENDING_HOLIDAY_YEAR_DELETES)
                pendingHolidayDeletes.forEach { deleteHolidayLeaveYear(it) }

                val pendingHolidayUpserts = getSyncSet(appContext, KEY_PENDING_HOLIDAY_YEAR_UPSERTS)
                if (pendingHolidayUpserts.isNotEmpty()) {
                    pendingHolidayUpserts.forEach { yearKey ->
                        val yearData = PublicHolidayLeaveStore.getYearHolidayLeaveData(appContext, yearKey)
                        pushHolidayLeaveYearData(yearData)
                    }
                }

                // 4. Pending Allowance Paid (Admin only)
                val pendingPaidKeys = getSyncSet(appContext, KEY_PENDING_ALLOWANCE_PAID)
                if (pendingPaidKeys.isNotEmpty()) {
                    val paidPrefs = appContext.getSharedPreferences("allowance_paid_prefs", Context.MODE_PRIVATE)
                    pendingPaidKeys.forEach { key ->
                        val isPaid = paidPrefs.getBoolean(key, false)
                        val paidDate = if (isPaid) paidPrefs.getString("${key}_date", null) else null
                        pushAllowancePaid(key, isPaid, paidDate)
                    }
                }
            }

            // 5. Pending Allowance Alerts (Delete allowed for Admin & Employee; Upsert Admin only)
            val pendingAlertDeletes = getSyncSet(appContext, KEY_PENDING_ALERT_DELETES)
            if (pendingAlertDeletes.isNotEmpty()) {
                deleteAllowanceAlerts(pendingAlertDeletes)
            }
            if (isAdmin) {
                val pendingAlertUpserts = getSyncSet(appContext, KEY_PENDING_ALERT_UPSERTS)
                if (pendingAlertUpserts.isNotEmpty()) {
                    val alertsByKey = AllowanceNotificationHelper.getAllPendingAlerts(appContext).associateBy { it.key }
                    pendingAlertUpserts.forEach { key ->
                        val alert = alertsByKey[key]
                        if (alert != null) {
                            pushAllowanceAlert(alert)
                        } else {
                            removeFromSyncSet(appContext, KEY_PENDING_ALERT_UPSERTS, key)
                        }
                    }
                }
            }

            // 6. Pending App Config
            val syncPrefs = appContext.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
            val authPrefs = appContext.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            if (isAdmin && syncPrefs.getBoolean(KEY_PENDING_RATES, false)) {
                val billsPrefs = appContext.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE)
                val ot = billsPrefs.getString("ot_rate", "500") ?: "500"
                val food = billsPrefs.getString("food_rate", "100") ?: "100"
                val overridesJson = AllowanceRateStore.getOverridesJson(appContext)
                pushRates(ot, food, overridesJson)
            }
            if (isAdmin && syncPrefs.getBoolean(KEY_PENDING_WA_SETTINGS, false)) {
                val lead = DailyReminderHelper.getWaLeadMinutes(appContext)
                val loc = DailyReminderHelper.getWaLocationName(appContext)
                pushWaSettings(lead, loc)
            }
            if (isAdmin && syncPrefs.getBoolean(KEY_PENDING_DRIVE_FOLDERS, false)) {
                pushDriveFolders(DriveFoldersStore.getFoldersJson(appContext))
            }
            if (isAdmin && syncPrefs.getBoolean(KEY_PENDING_ADMIN_CREDS, false)) {
                val user = authPrefs.getString("admin_username", "admin") ?: "admin"
                val pin = authPrefs.getString("admin_pin", "1234") ?: "1234"
                pushAdminCredentials(user, pin)
            }
            val pendingEmpPins = getSyncSet(appContext, KEY_PENDING_EMP_PINS)
            pendingEmpPins.forEach { empId ->
                if (!RoleAccessController.canModifyEmployee(appContext, empId)) return@forEach
                val pin = authPrefs.getString("emp_pin_$empId", null)
                if (!pin.isNullOrBlank()) {
                    pushEmployeePin(empId, pin)
                } else {
                    removeFromSyncSet(appContext, KEY_PENDING_EMP_PINS, empId)
                }
            }
            if (isAdmin) {
                val pendingAdminLogoutAt = syncPrefs.getLong(KEY_PENDING_ADMIN_LOGOUT_ALL, 0L)
                if (pendingAdminLogoutAt > 0L) {
                    pushAdminLogoutAllDevices(pendingAdminLogoutAt)
                }
            }
            val pendingEmpLogoutAllIds = getSyncSet(appContext, KEY_PENDING_EMP_LOGOUT_ALL)
            pendingEmpLogoutAllIds.forEach { empId ->
                if (!RoleAccessController.canModifyEmployee(appContext, empId)) return@forEach
                val ts = authPrefs.getLong("emp_logout_all_$empId", 0L)
                if (ts > 0L) {
                    pushEmployeeLogoutAllDevices(empId, ts)
                } else {
                    removeFromSyncSet(appContext, KEY_PENDING_EMP_LOGOUT_ALL, empId)
                }
            }
            if (isAdmin) {
                if (syncPrefs.getBoolean(KEY_PENDING_APP_UPDATE_PUSH, false)) {
                    val pushed = AppUpdateManager.getPushedUpdate(appContext)
                    if (pushed != null) {
                        pushAppUpdateToEmployees(pushed)
                    } else {
                        syncPrefs.edit { putBoolean(KEY_PENDING_APP_UPDATE_PUSH, false) }
                    }
                } else if (syncPrefs.getBoolean(KEY_PENDING_GITHUB_REPO, false)) {
                    val repo = AppUpdateManager.getConfiguredRepo(appContext)
                    if (repo.isNotBlank()) {
                        pushGitHubRepo(repo)
                    } else {
                        syncPrefs.edit { putBoolean(KEY_PENDING_GITHUB_REPO, false) }
                    }
                }
            }

            // 7. Pending Photos (Admin or self Employee)
            val pendingPhotoDeletes = getSyncSet(appContext, KEY_PENDING_PHOTO_DELETES)
            pendingPhotoDeletes.forEach { empId ->
                if (RoleAccessController.canModifyEmployee(appContext, empId)) {
                    deleteEmployeePhoto(empId)
                }
            }

            val pendingPhotoUpserts = getSyncSet(appContext, KEY_PENDING_PHOTO_UPSERTS)
            if (pendingPhotoUpserts.isNotEmpty()) {
                val dir = File(appContext.filesDir, "emp_photos")
                pendingPhotoUpserts.forEach { empId ->
                    if (!RoleAccessController.canModifyEmployee(appContext, empId)) return@forEach
                    val file = File(dir, "emp_$empId.jpg")
                    if (file.exists()) {
                        pushEmployeePhoto(empId, file)
                    } else {
                        removeFromSyncSet(appContext, KEY_PENDING_PHOTO_UPSERTS, empId)
                    }
                }
            }
        }
    }

    // --- Push Individual Updates (Auto Cloud Sync + Offline Queue Fallback) ---

    fun pushReport(
        report: DailyReport,
        onSuccess: (() -> Unit)? = null,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        val targetId = DailyReport.docIdForDate(report.date)
        val normalizedReport = if (report.id == targetId) report else report.copy(id = targetId)
        appCtx?.let { ctx ->
            if (report.id != normalizedReport.id) {
                removeFromSyncSet(ctx, KEY_PENDING_REPORT_UPSERTS, report.id)
            }
            addToSyncSet(ctx, KEY_PENDING_REPORT_UPSERTS, normalizedReport.id)
            removeFromSyncSet(ctx, KEY_PENDING_REPORT_DELETES, normalizedReport.id)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val data = mapOf(
                "id" to normalizedReport.id,
                "date" to normalizedReport.date,
                "dayOfWeek" to normalizedReport.dayOfWeek,
                "shift1Staff" to normalizedReport.shift1Staff,
                "shift2Staff" to normalizedReport.shift2Staff,
                "shift3Staff" to normalizedReport.shift3Staff,
                "relievers" to normalizedReport.relievers,
                "shift1Absent" to normalizedReport.shift1Absent,
                "shift1Ot" to normalizedReport.shift1Ot,
                "shift2Absent" to normalizedReport.shift2Absent,
                "shift2Ot" to normalizedReport.shift2Ot,
                "shift3Absent" to normalizedReport.shift3Absent,
                "shift3Ot" to normalizedReport.shift3Ot,
                "specialNote" to normalizedReport.specialNote,
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_REPORTS).document(normalizedReport.id).set(data)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_REPORTS, normalizedReport.id, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_REPORT_UPSERTS, normalizedReport.id)
                        addToSyncSet(ctx, KEY_KNOWN_CLOUD_REPORT_IDS, normalizedReport.id)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onSuccess?.invoke()
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushReport(${normalizedReport.id}) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun deleteReport(reportId: String, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!isAdminSession() || reportId.isBlank()) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_REPORT_DELETES, reportId)
            removeFromSyncSet(ctx, KEY_PENDING_REPORT_UPSERTS, reportId)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            db().collection(COL_REPORTS).document(reportId).delete()
                .addOnSuccessListener {
                    trackDocumentDelete()
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_REPORT_DELETES, reportId)
                        removeFromSyncSet(ctx, KEY_KNOWN_CLOUD_REPORT_IDS, reportId)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred deleteReport($reportId) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushStaffMember(member: StaffMember, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!canModifyEmployee(member.id)) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_STAFF_UPSERTS, member.id)
            removeFromSyncSet(ctx, KEY_PENDING_STAFF_DELETES, member.id)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val data = mapOf(
                "id" to member.id,
                "employeeNo" to member.employeeNo,
                "fullName" to member.fullName,
                "mobile" to member.mobile,
                "joiningDate" to member.joiningDate,
                "bankName" to member.bankName,
                "bankAccountNo" to member.bankAccountNo,
                "ifscCode" to member.ifscCode,
                "isActive" to member.isActive,
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_STAFF).document(member.id).set(data)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_STAFF, member.id, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_STAFF_UPSERTS, member.id)
                        addToSyncSet(ctx, KEY_KNOWN_CLOUD_STAFF_IDS, member.id)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushStaffMember(${member.id}) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun deleteStaffMember(memberId: String, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!isAdminSession() || memberId.isBlank()) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_STAFF_DELETES, memberId)
            removeFromSyncSet(ctx, KEY_PENDING_STAFF_UPSERTS, memberId)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            db().collection(COL_STAFF).document(memberId).delete()
                .addOnSuccessListener {
                    trackDocumentDelete()
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_STAFF_DELETES, memberId)
                        removeFromSyncSet(ctx, KEY_KNOWN_CLOUD_STAFF_IDS, memberId)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred deleteStaffMember($memberId) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushMonthlySchedule(schedule: MonthlyDutySchedule, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!isAdminSession() || schedule.monthYearKey.isBlank()) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_SCHEDULE_UPSERTS, schedule.monthYearKey)
            removeFromSyncSet(ctx, KEY_PENDING_SCHEDULE_DELETES, schedule.monthYearKey)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val settingsList = schedule.settings.map { setting ->
                mapOf(
                    "employeeId" to setting.employeeId,
                    "employeeName" to setting.employeeName,
                    "weeklyOffDay" to setting.weeklyOffDay,
                    "defaultShift" to setting.defaultShift.name,
                    "foodPageNo" to setting.foodPageNo,
                    "otPageNo" to setting.otPageNo,
                    "dateOverrides" to setting.dateOverrides.mapValues { it.value.name }
                )
            }
            val data = mapOf(
                "monthYearKey" to schedule.monthYearKey,
                "settings" to settingsList,
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_SCHEDULES).document(schedule.monthYearKey).set(data)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_SCHEDULES, schedule.monthYearKey, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_SCHEDULE_UPSERTS, schedule.monthYearKey)
                        addToSyncSet(ctx, KEY_KNOWN_CLOUD_SCHEDULE_KEYS, schedule.monthYearKey)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushMonthlySchedule(${schedule.monthYearKey}) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun deleteMonthlySchedule(monthYearKey: String) {
        if (!isAdminSession() || monthYearKey.isBlank()) return
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_SCHEDULE_DELETES, monthYearKey)
            removeFromSyncSet(ctx, KEY_PENDING_SCHEDULE_UPSERTS, monthYearKey)
        }
        ensureAuth {
            db().collection(COL_SCHEDULES).document(monthYearKey).delete()
                .addOnSuccessListener {
                    trackDocumentDelete()
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_SCHEDULE_DELETES, monthYearKey)
                        removeFromSyncSet(ctx, KEY_KNOWN_CLOUD_SCHEDULE_KEYS, monthYearKey)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred deleteMonthlySchedule($monthYearKey) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                }
        }
    }

    fun pushHolidayLeaveYear(
        context: Context,
        yearKey: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        if (appCtx == null) appCtx = appContext
        val cleanKey = yearKey.trim()
        if (!canSyncHolidayLeave() || cleanKey.isBlank()) {
            onCloudResult?.invoke(false)
            return
        }
        val snapshot = PublicHolidayLeaveStore.getYearHolidayLeaveData(appContext, cleanKey)
        pushHolidayLeaveYearData(snapshot, onCloudResult = onCloudResult)
    }

    fun pushHolidayLeaveYearData(
        yearData: YearHolidayLeaveData,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        val cleanKey = yearData.yearKey.trim().replace("/", "-")
        if (!canSyncHolidayLeave() || cleanKey.isBlank()) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_HOLIDAY_YEAR_UPSERTS, cleanKey)
            removeFromSyncSet(ctx, KEY_PENDING_HOLIDAY_YEAR_DELETES, cleanKey)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val holidaysList = yearData.holidays.map { holiday ->
                mapOf(
                    "id" to holiday.id,
                    "yearKey" to cleanKey,
                    "name" to holiday.name,
                    "date" to holiday.date,
                    "dayName" to holiday.dayName
                )
            }
            val data = mapOf(
                "yearKey" to cleanKey,
                "holidays" to holidaysList,
                "phAvailed" to yearData.phAvailedByEmployee,
                "specialLeaves" to yearData.specialLeavesByEmployee,
                "isLocked" to yearData.isLockedByEmployee,
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_HOLIDAY_LEAVES).document(cleanKey).set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_HOLIDAY_LEAVES, cleanKey, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_HOLIDAY_YEAR_UPSERTS, cleanKey)
                        addToSyncSet(ctx, KEY_KNOWN_CLOUD_HOLIDAY_YEAR_KEYS, cleanKey)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushHolidayLeaveYearData($cleanKey) - queued for retry", e)
                    if (e is com.google.firebase.firestore.FirebaseFirestoreException &&
                        e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
                    ) {
                        appCtx?.let { ctx ->
                            removeFromSyncSet(ctx, KEY_PENDING_HOLIDAY_YEAR_UPSERTS, cleanKey)
                        }
                    }
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun deleteHolidayLeaveYear(yearKey: String) {
        val cleanKey = yearKey.trim().replace("/", "-")
        if (!isAdminSession() || cleanKey.isBlank()) return
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_HOLIDAY_YEAR_DELETES, cleanKey)
            removeFromSyncSet(ctx, KEY_PENDING_HOLIDAY_YEAR_UPSERTS, cleanKey)
        }
        ensureAuth {
            db().collection(COL_HOLIDAY_LEAVES).document(cleanKey).delete()
                .addOnSuccessListener {
                    trackDocumentDelete()
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_HOLIDAY_YEAR_DELETES, cleanKey)
                        removeFromSyncSet(ctx, KEY_KNOWN_CLOUD_HOLIDAY_YEAR_KEYS, cleanKey)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred deleteHolidayLeaveYear($cleanKey) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                }
        }
    }

    fun pushAllowancePaid(
        key: String,
        isPaid: Boolean,
        paidDate: String?,
        onSuccess: (() -> Unit)? = null,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx -> addToSyncSet(ctx, KEY_PENDING_ALLOWANCE_PAID, key) }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val docId = readableAllowanceDocId(key)
            val data = mapOf(
                "key" to key,
                "isPaid" to isPaid,
                "paidDate" to (paidDate ?: ""),
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_ALLOWANCE_PAID).document(docId).set(data)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_ALLOWANCE_PAID, docId, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_ALLOWANCE_PAID, key)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onSuccess?.invoke()
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushAllowancePaid($key) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushAllowanceAlert(alert: PaidAllowanceAlert, onSuccess: (() -> Unit)? = null) {
        if (!isAdminSession()) return
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_ALERT_UPSERTS, alert.key)
            removeFromSyncSet(ctx, KEY_PENDING_ALERT_DELETES, alert.key)
        }
        ensureAuth {
            val docId = readableAllowanceDocId(alert.key)
            val data = mapOf(
                "key" to alert.key,
                "employeeName" to alert.employeeName,
                "title" to alert.title,
                "monthTitle" to alert.monthTitle,
                "amount" to alert.amount.toLong(),
                "paidDate" to alert.paidDate,
                "timestamp" to alert.timestamp
            )
            db().collection(COL_ALLOWANCE_ALERTS).document(docId).set(data)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_ALLOWANCE_ALERTS, docId, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_ALERT_UPSERTS, alert.key)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onSuccess?.invoke()
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushAllowanceAlert(${alert.key}) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                }
        }
    }

    fun deleteAllowanceAlerts(keys: Set<String>) {
        if (!canDeleteAlerts() || keys.isEmpty()) return
        appCtx?.let { ctx ->
            keys.forEach { key ->
                addToSyncSet(ctx, KEY_PENDING_ALERT_DELETES, key)
                removeFromSyncSet(ctx, KEY_PENDING_ALERT_UPSERTS, key)
            }
        }
        ensureAuth {
            val firestore = db()
            keys.forEach { key ->
                firestore.collection(COL_ALLOWANCE_ALERTS).document(readableAllowanceDocId(key)).delete()
                    .addOnSuccessListener {
                        trackDocumentDelete()
                        appCtx?.let { ctx ->
                            removeFromSyncSet(ctx, KEY_PENDING_ALERT_DELETES, key)
                            refreshSyncStatus(ctx, markSyncedNow = true)
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.w(TAG, "Deferred deleteAllowanceAlerts($key) - queued for retry", e)
                        refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    }
            }
        }
    }

    fun pushStaffChangesDriveUrl(url: String, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val nowMs = System.currentTimeMillis()
            val data = mapOf(
                "staffChangesDriveUrl" to url.trim(),
                "updatedAt" to nowMs
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { ctx -> refreshSyncStatus(ctx, markSyncedNow = true) }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to push staffChangesDriveUrl", e)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushWaSettings(
        leadMinutes: Int,
        locationName: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        val ctx = appCtx
        if (ctx != null) {
            ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                putBoolean(KEY_PENDING_WA_SETTINGS, true)
            }
            refreshSyncStatus(ctx)
        }
        val validLead = if (leadMinutes in DailyReminderHelper.ALLOWED_WA_LEAD_MINUTES) {
            leadMinutes
        } else {
            DailyReminderHelper.DEFAULT_WA_LEAD_MINUTES
        }
        val cleanLocation = locationName.trim().ifBlank { "तळेरे" }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val nowMs = System.currentTimeMillis()
            val data = mapOf(
                "waLeadMinutes" to validLead,
                "waLocationName" to cleanLocation,
                "updatedAt" to nowMs
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { app ->
                        app.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                            putBoolean(KEY_PENDING_WA_SETTINGS, false)
                        }
                        refreshSyncStatus(app, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to push WA settings", e)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushDriveFolders(
        foldersJson: String,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        val ctx = appCtx
        if (ctx != null) {
            ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                putBoolean(KEY_PENDING_DRIVE_FOLDERS, true)
            }
            refreshSyncStatus(ctx)
        }
        _settingsSyncVersion.value++
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val nowMs = System.currentTimeMillis()
            val data = mapOf(
                "driveFoldersJson" to foldersJson,
                "updatedAt" to nowMs
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { app ->
                        app.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                            putBoolean(KEY_PENDING_DRIVE_FOLDERS, false)
                        }
                        refreshSyncStatus(app, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to push drive folders", e)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushRates(
        otRate: String,
        foodRate: String,
        dateRateOverridesJson: String? = null,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx ->
            ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                putBoolean(KEY_PENDING_RATES, true)
            }
            refreshSyncStatus(ctx)
        }
        val resolvedOverridesJson = dateRateOverridesJson
            ?: appCtx?.let { AllowanceRateStore.getOverridesJson(it) }
            ?: "[]"
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val nowMs = System.currentTimeMillis()
            val fullData = mapOf(
                "otRate" to otRate,
                "foodRate" to foodRate,
                "dateRateOverrides" to resolvedOverridesJson,
                "updatedAt" to nowMs
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(fullData, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, fullData)
                    appCtx?.let { ctx ->
                        ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                            putBoolean(KEY_PENDING_RATES, false)
                        }
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    val isPermissionDenied = (e as? FirebaseFirestoreException)?.code ==
                        FirebaseFirestoreException.Code.PERMISSION_DENIED
                    if (isPermissionDenied) {
                        val basicData = mapOf(
                            "otRate" to otRate,
                            "foodRate" to foodRate,
                            "updatedAt" to nowMs
                        )
                        db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                            .set(basicData, SetOptions.merge())
                            .addOnSuccessListener {
                                trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, basicData)
                                appCtx?.let { ctx ->
                                    ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                                        putBoolean(KEY_PENDING_RATES, false)
                                    }
                                    refreshSyncStatus(ctx, markSyncedNow = true)
                                }
                                onCloudResult?.invoke(true)
                            }
                            .addOnFailureListener { basicErr ->
                                Log.w(TAG, "Deferred pushRates - queued for retry", basicErr)
                                refreshSyncStatus(appCtx, lastError = basicErr.localizedMessage)
                                onCloudResult?.invoke(false)
                            }
                    } else {
                        Log.w(TAG, "Deferred pushRates - queued for retry", e)
                        refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                        onCloudResult?.invoke(false)
                    }
                }
        }
    }

    fun pushAdminCredentials(username: String, pin: String, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx ->
            ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                putBoolean(KEY_PENDING_ADMIN_CREDS, true)
            }
            refreshSyncStatus(ctx)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val data = mapOf(
                "adminUsername" to username,
                "adminPin" to pin,
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { ctx ->
                        ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                            putBoolean(KEY_PENDING_ADMIN_CREDS, false)
                        }
                        syncRoleSession(ctx)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushAdminCredentials - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushEmployeePin(employeeId: String, pin: String, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!canModifyEmployee(employeeId)) {
            onCloudResult?.invoke(false)
            return
        }
        appCtx?.let { ctx -> addToSyncSet(ctx, KEY_PENDING_EMP_PINS, employeeId) }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val data = mapOf(
                "employeePins" to mapOf(employeeId to pin),
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_EMP_PINS, employeeId)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushEmployeePin($employeeId) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushAdminLogoutAllDevices(timestampMs: Long, onCloudResult: ((Boolean) -> Unit)? = null) {
        if (!isAdminSession()) {
            onCloudResult?.invoke(false)
            return
        }
        val ts = timestampMs.coerceAtLeast(1L)
        appCtx?.let { ctx ->
            ctx.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE).edit {
                putLong("admin_logout_all_at", ts)
            }
            ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                putLong(KEY_PENDING_ADMIN_LOGOUT_ALL, ts)
            }
            refreshSyncStatus(ctx)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val data = mapOf(
                "adminLogoutAllAt" to ts,
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { ctx ->
                        ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                            putLong(KEY_PENDING_ADMIN_LOGOUT_ALL, 0L)
                        }
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushAdminLogoutAllDevices - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushEmployeeLogoutAllDevices(
        employeeId: String,
        timestampMs: Long,
        onCloudResult: ((Boolean) -> Unit)? = null
    ) {
        if (!canModifyEmployee(employeeId) || employeeId.isBlank()) {
            onCloudResult?.invoke(false)
            return
        }
        val ts = timestampMs.coerceAtLeast(1L)
        appCtx?.let { ctx ->
            ctx.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE).edit {
                putLong("emp_logout_all_$employeeId", ts)
            }
            addToSyncSet(ctx, KEY_PENDING_EMP_LOGOUT_ALL, employeeId)
        }
        ensureAuth(
            onFailure = { onCloudResult?.invoke(false) }
        ) {
            val data = mapOf(
                "employeeLogoutAllAt" to mapOf(employeeId to ts),
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { ctx ->
                        removeFromSyncSet(ctx, KEY_PENDING_EMP_LOGOUT_ALL, employeeId)
                        refreshSyncStatus(ctx, markSyncedNow = true)
                    }
                    onCloudResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushEmployeeLogoutAllDevices($employeeId) - queued for retry", e)
                    refreshSyncStatus(appCtx, lastError = e.localizedMessage)
                    onCloudResult?.invoke(false)
                }
        }
    }

    fun pushGitHubRepo(repo: String) {
        if (!isAdminSession()) return
        val normalized = AppUpdateManager.normalizeGitHubRepo(repo)
        if (normalized.isBlank()) return
        appCtx?.let { ctx ->
            ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                putBoolean(KEY_PENDING_GITHUB_REPO, true)
            }
        }
        ensureAuth {
            val data = mapOf(
                "githubRepo" to normalized,
                "updatedAt" to System.currentTimeMillis()
            )
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { ctx ->
                        ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                            putBoolean(KEY_PENDING_GITHUB_REPO, false)
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushGitHubRepo($normalized) - queued for retry", e)
                }
        }
    }

    private fun applyAppUpdateFromDocument(
        appContext: Context,
        doc: DocumentSnapshot,
        syncPrefs: android.content.SharedPreferences = appContext.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
    ) {
        if (!doc.exists()) return
        var appUpdateChanged = false
        val pendingGithubRepo = syncPrefs.getBoolean(KEY_PENDING_GITHUB_REPO, false)
        val pendingAppUpdatePush = syncPrefs.getBoolean(KEY_PENDING_APP_UPDATE_PUSH, false)
        val remoteRepo = AppUpdateManager.normalizeGitHubRepo(doc.getString("githubRepo").orEmpty())
        if (!pendingGithubRepo && !pendingAppUpdatePush && remoteRepo.isNotBlank()) {
            if (remoteRepo != AppUpdateManager.getConfiguredRepo(appContext)) {
                AppUpdateManager.saveConfiguredRepo(appContext, remoteRepo)
                appUpdateChanged = true
            }
        }

        if (!pendingAppUpdatePush) {
            val updateVersion = doc.getString("updateVersion")?.trim().orEmpty()
            val updatePushedAt = doc.getLong("updatePushedAt") ?: 0L
            if (updateVersion.isNotBlank() && updatePushedAt > 0L) {
                val effectiveRepo = remoteRepo.ifBlank { AppUpdateManager.getConfiguredRepo(appContext) }
                val pushed = PushedAppUpdate(
                    repo = effectiveRepo,
                    version = updateVersion,
                    releaseTitle = doc.getString("updateReleaseTitle").orEmpty().ifBlank { "v$updateVersion" },
                    releaseNotes = doc.getString("updateReleaseNotes").orEmpty(),
                    apkDownloadUrl = doc.getString("updateApkUrl")?.takeIf { it.isNotBlank() },
                    apkName = doc.getString("updateApkName")?.takeIf { it.isNotBlank() },
                    apkSizeBytes = doc.getLong("updateApkSizeBytes") ?: 0L,
                    releasePageUrl = doc.getString("updateReleasePageUrl").orEmpty()
                        .ifBlank {
                            if (effectiveRepo.isNotBlank()) "https://github.com/$effectiveRepo/releases/latest" else ""
                        },
                    pushedAt = updatePushedAt
                )
                if (AppUpdateManager.savePushedUpdate(appContext, pushed)) {
                    appUpdateChanged = true
                }
                AppUpdateManager.notifyIfNewPushedUpdate(appContext, pushed)
            }
        }

        if (appUpdateChanged) {
            _appUpdateSyncVersion.value++
        }
    }

    suspend fun refreshAppUpdateFromCloud(context: Context): Boolean {
        val appContext = context.applicationContext
        appCtx = appContext
        return suspendCancellableCoroutine { cont ->
            fun fetchFromServer() {
                db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                    .get(Source.SERVER)
                    .addOnSuccessListener { doc ->
                        trackDocumentRead(appContext, COL_APP_CONFIG, doc)
                        applyAppUpdateFromDocument(appContext, doc)
                        if (cont.isActive) cont.resume(true)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(false)
                    }
            }

            val firebaseAuth = auth()
            if (firebaseAuth.currentUser != null) {
                fetchFromServer()
            } else {
                firebaseAuth.signInAnonymously()
                    .addOnSuccessListener { fetchFromServer() }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(false)
                    }
            }
        }
    }

    fun pushAppUpdateToEmployees(
        update: PushedAppUpdate,
        onSuccess: (() -> Unit)? = null,
        onQueuedOffline: ((Exception) -> Unit)? = null
    ) {
        if (!isAdminSession()) {
            onQueuedOffline?.invoke(SecurityException("Admin access required"))
            return
        }
        val normalizedRepo = AppUpdateManager.normalizeGitHubRepo(update.repo)
        val normalizedUpdate = update.copy(repo = normalizedRepo)
        appCtx?.let { ctx ->
            AppUpdateManager.savePushedUpdate(ctx, normalizedUpdate)
            ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                putBoolean(KEY_PENDING_APP_UPDATE_PUSH, true)
            }
        }
        ensureAuth {
            val data = mutableMapOf<String, Any>(
                "updateVersion" to normalizedUpdate.version,
                "updateReleaseTitle" to normalizedUpdate.releaseTitle.take(200),
                "updateReleaseNotes" to normalizedUpdate.releaseNotes.take(3900),
                "updateApkUrl" to (normalizedUpdate.apkDownloadUrl ?: "").take(500),
                "updateApkName" to (normalizedUpdate.apkName ?: "").take(200),
                "updateApkSizeBytes" to normalizedUpdate.apkSizeBytes.coerceAtLeast(0L),
                "updateReleasePageUrl" to normalizedUpdate.releasePageUrl.take(500),
                "updatePushedAt" to normalizedUpdate.pushedAt.coerceAtLeast(1L),
                "updatedAt" to System.currentTimeMillis()
            )
            if (normalizedRepo.isNotBlank()) {
                data["githubRepo"] = normalizedRepo
            }
            db().collection(COL_APP_CONFIG).document(DOC_SETTINGS)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, data)
                    appCtx?.let { ctx ->
                        ctx.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE).edit {
                            putBoolean(KEY_PENDING_APP_UPDATE_PUSH, false)
                            putBoolean(KEY_PENDING_GITHUB_REPO, false)
                        }
                    }
                    onSuccess?.invoke()
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Deferred pushAppUpdateToEmployees(${normalizedUpdate.version}) - queued for retry", e)
                    onQueuedOffline?.invoke(e)
                }
        }
    }

    fun pushEmployeePhoto(employeeId: String, photoFile: File) {
        if (!canModifyEmployee(employeeId) || !photoFile.exists()) return
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_PHOTO_UPSERTS, employeeId)
            removeFromSyncSet(ctx, KEY_PENDING_PHOTO_DELETES, employeeId)
        }
        ensureAuth {
            try {
                val bytes = photoFile.readBytes()
                if (bytes.size > 700_000) return@ensureAuth
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val data = mapOf(
                    "employeeId" to employeeId,
                    "photoBase64" to b64,
                    "updatedAt" to System.currentTimeMillis()
                )
                db().collection(COL_EMPLOYEE_PHOTOS).document(employeeId).set(data)
                    .addOnSuccessListener {
                        trackDocumentWrite(COL_EMPLOYEE_PHOTOS, employeeId, data)
                        appCtx?.let { ctx -> removeFromSyncSet(ctx, KEY_PENDING_PHOTO_UPSERTS, employeeId) }
                    }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to upload photo for $employeeId", e)
            }
        }
    }

    fun deleteEmployeePhoto(employeeId: String) {
        if (!canModifyEmployee(employeeId) || employeeId.isBlank()) return
        appCtx?.let { ctx ->
            addToSyncSet(ctx, KEY_PENDING_PHOTO_DELETES, employeeId)
            removeFromSyncSet(ctx, KEY_PENDING_PHOTO_UPSERTS, employeeId)
        }
        ensureAuth {
            db().collection(COL_EMPLOYEE_PHOTOS).document(employeeId).delete()
                .addOnSuccessListener {
                    trackDocumentDelete()
                    appCtx?.let { ctx -> removeFromSyncSet(ctx, KEY_PENDING_PHOTO_DELETES, employeeId) }
                }
        }
    }

    fun clearAllCloudAllowanceAlerts(context: Context, onComplete: (Int) -> Unit = {}) {
        val appContext = context.applicationContext
        appCtx = appContext
        if (!RoleAccessController.isAdminSession(appContext)) {
            onComplete(0)
            return
        }
        ensureAuth(
            onFailure = { onComplete(0) }
        ) {
            db().collection(COL_ALLOWANCE_ALERTS)
                .get(Source.SERVER)
                .addOnSuccessListener { snap ->
                    FirebaseUsageTracker.recordRead(
                        appContext,
                        count = snap.size().coerceAtLeast(1).toLong(),
                        estimatedBytes = snap.documents.sumOf {
                            FirebaseUsageTracker.estimateDocumentSizeBytes(COL_ALLOWANCE_ALERTS, it.id, it.data)
                        }
                    )
                    if (snap.isEmpty) {
                        onComplete(0)
                        return@addOnSuccessListener
                    }
                    val total = snap.documents.size
                    var completed = 0
                    var deleted = 0
                    snap.documents.forEach { doc ->
                        db().collection(COL_ALLOWANCE_ALERTS).document(doc.id).delete()
                            .addOnSuccessListener {
                                trackDocumentDelete()
                                deleted++
                            }
                            .addOnCompleteListener {
                                completed++
                                if (completed >= total) {
                                    AllowanceNotificationHelper.replacePendingAlertsFromCloud(appContext, emptyList())
                                    _allowanceAlertsSyncVersion.value++
                                    onComplete(deleted)
                                }
                            }
                    }
                }
                .addOnFailureListener { onComplete(0) }
        }
    }

    // --- Full Push (Initial Bootstrap / Backup Restore) ---

    fun pushAllLocalDataToCloud(context: Context, onComplete: () -> Unit = {}) {
        val appContext = context.applicationContext
        appCtx = appContext
        if (!RoleAccessController.isAdminSession(appContext)) {
            onComplete()
            return
        }

        // SAFETY GUARD: If local database is empty (e.g. app data was cleared),
        // NEVER push empty local state to cloud! Restore from cloud instead.
        val reports = ReportRepository(appContext).getAllReports()
        val staffRepo = StaffRepository(appContext)
        val members = staffRepo.getStaffMembers()
        if (reports.isEmpty() && members.isEmpty()) {
            Log.i(TAG, "Local database is empty (e.g. app storage cleared). Skipping pushAllLocalDataToCloud to protect cloud data.")
            onComplete()
            return
        }

        ensureAuth {
            val firestore = db()

            // Reports
            reports.forEach { pushReport(it) }

            // Staff
            members.forEach { pushStaffMember(it) }

            // Schedules
            val staffPrefs = appContext.getSharedPreferences("staff_prefs", Context.MODE_PRIVATE)
            readLocalSchedules(staffPrefs).forEach { pushMonthlySchedule(it) }

            // Public Holidays & Special Leaves
            PublicHolidayLeaveStore.getAllYearHolidayLeaveData(appContext).forEach {
                pushHolidayLeaveYearData(it)
            }

            // Allowance Paid
            val paidPrefs = appContext.getSharedPreferences("allowance_paid_prefs", Context.MODE_PRIVATE)
            paidPrefs.all.forEach { (k, v) ->
                if (!k.endsWith("_date") && v is Boolean) {
                    pushAllowancePaid(k, v, paidPrefs.getString("${k}_date", null))
                }
            }

            // Pending Alerts
            AllowanceNotificationHelper.getAllPendingAlerts(appContext).forEach { alert ->
                pushAllowanceAlert(alert)
            }

            // App Config
            val billsPrefs = appContext.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE)
            val authPrefs = appContext.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            val empPinsMap = mutableMapOf<String, String>()
            authPrefs.all.forEach { (k, v) ->
                if (k.startsWith("emp_pin_") && v is String && v.isNotBlank()) {
                    empPinsMap[k.removePrefix("emp_pin_")] = v
                }
            }
            val configData = mutableMapOf<String, Any>(
                "otRate" to (billsPrefs.getString("ot_rate", "500") ?: "500"),
                "foodRate" to (billsPrefs.getString("food_rate", "100") ?: "100"),
                "dateRateOverrides" to AllowanceRateStore.getOverridesJson(appContext),
                "adminUsername" to (authPrefs.getString("admin_username", "admin") ?: "admin"),
                "adminPin" to (authPrefs.getString("admin_pin", "1234") ?: "1234"),
                "employeePins" to empPinsMap,
                "updatedAt" to System.currentTimeMillis()
            )
            val configuredRepo = AppUpdateManager.getConfiguredRepo(appContext)
            if (configuredRepo.isNotBlank()) {
                configData["githubRepo"] = configuredRepo
            }
            AppUpdateManager.getPushedUpdate(appContext)?.let { pushed ->
                if (pushed.repo.isNotBlank()) configData["githubRepo"] = pushed.repo
                configData["updateVersion"] = pushed.version
                configData["updateReleaseTitle"] = pushed.releaseTitle.take(200)
                configData["updateReleaseNotes"] = pushed.releaseNotes.take(3900)
                configData["updateApkUrl"] = (pushed.apkDownloadUrl ?: "").take(500)
                configData["updateApkName"] = (pushed.apkName ?: "").take(200)
                configData["updateApkSizeBytes"] = pushed.apkSizeBytes.coerceAtLeast(0L)
                configData["updateReleasePageUrl"] = pushed.releasePageUrl.take(500)
                configData["updatePushedAt"] = pushed.pushedAt.coerceAtLeast(1L)
            }
            firestore.collection(COL_APP_CONFIG).document(DOC_SETTINGS).set(configData, SetOptions.merge())
                .addOnSuccessListener { trackDocumentWrite(COL_APP_CONFIG, DOC_SETTINGS, configData) }

            // Photos
            val photoDir = File(appContext.filesDir, "emp_photos")
            photoDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("emp_") && file.name.endsWith(".jpg")) {
                    val empId = file.name.removePrefix("emp_").removeSuffix(".jpg")
                    pushEmployeePhoto(empId, file)
                }
            }

            // Mark bootstrap seeded only when server accepts
            val bootstrapData = mapOf("seeded" to true, "updatedAt" to System.currentTimeMillis())
            firestore.collection(COL_META).document(DOC_BOOTSTRAP)
                .set(bootstrapData)
                .addOnSuccessListener {
                    trackDocumentWrite(COL_META, DOC_BOOTSTRAP, bootstrapData)
                    onComplete()
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to write bootstrap marker", e)
                }
        }
    }

    private fun readLocalSchedules(staffPrefs: android.content.SharedPreferences): List<MonthlyDutySchedule> {
        val localJson = staffPrefs.getString("key_schedules_json", null) ?: return emptyList()
        return try {
            val list = mutableListOf<MonthlyDutySchedule>()
            val arr = JSONArray(localJson)
            for (i in 0 until arr.length()) {
                list.add(MonthlyDutySchedule.fromJson(arr.getJSONObject(i)))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getSyncSet(context: Context, key: String): Set<String> = synchronized(queueLock) {
        val prefs = context.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
        prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    }

    private fun setSyncSet(context: Context, key: String, values: Set<String>) {
        synchronized(queueLock) {
            val prefs = context.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
            prefs.edit { putStringSet(key, values.toSet()) }
        }
        refreshSyncStatus(context)
    }

    private fun addToSyncSet(context: Context, key: String, value: String) {
        var changed = false
        synchronized(queueLock) {
            val prefs = context.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
            val updated = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
            if (updated.add(value)) {
                prefs.edit { putStringSet(key, updated) }
                changed = true
            }
        }
        if (changed) refreshSyncStatus(context)
    }

    private fun removeFromSyncSet(context: Context, key: String, value: String) {
        var changed = false
        synchronized(queueLock) {
            val prefs = context.getSharedPreferences(PREFS_SYNC, Context.MODE_PRIVATE)
            val existing = prefs.getStringSet(key, emptySet()) ?: return@synchronized
            if (value in existing) {
                val updated = existing.toMutableSet()
                updated.remove(value)
                prefs.edit { putStringSet(key, updated) }
                changed = true
            }
        }
        if (changed) refreshSyncStatus(context)
    }

    private fun readStringList(value: Any?): List<String> {
        val raw = value as? List<*> ?: return emptyList()
        return raw.filterIsInstance<String>()
    }

    private fun parseNestedStringMap(value: Any?): Map<String, Map<String, String>> {
        val outer = value as? Map<*, *> ?: return emptyMap()
        val result = linkedMapOf<String, Map<String, String>>()
        outer.forEach { (empKey, innerAny) ->
            val empId = (empKey as? String)?.trim().orEmpty()
            val innerMap = innerAny as? Map<*, *> ?: return@forEach
            if (empId.isBlank()) return@forEach
            val parsedInner = linkedMapOf<String, String>()
            innerMap.forEach { (kAny, vAny) ->
                val k = (kAny as? String)?.trim().orEmpty()
                val v = (vAny as? String)?.trim().orEmpty()
                if (k.isNotBlank() && v.isNotBlank()) {
                    parsedInner[k] = v
                }
            }
            if (parsedInner.isNotEmpty()) {
                result[empId] = parsedInner
            }
        }
        return result
    }

    private fun parseNestedBooleanMap(value: Any?): Map<String, Boolean> {
        val outer = value as? Map<*, *> ?: return emptyMap()
        val result = linkedMapOf<String, Boolean>()
        outer.forEach { (empKey, boolVal) ->
            val empId = (empKey as? String)?.trim().orEmpty()
            val isLocked = boolVal as? Boolean ?: (boolVal as? String)?.toBoolean() ?: false
            if (empId.isNotBlank() && isLocked) {
                result[empId] = true
            }
        }
        return result
    }

    private fun dateSortKey(dateStr: String): Int {
        val parts = dateStr.trim().split("-")
        val d = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val y = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return (y * 10000) + (m * 100) + d
    }

    private fun readableAllowanceDocId(rawKey: String): String {
        val formatted = when {
            rawKey.startsWith("emp_month_ot_") -> {
                val rest = rawKey.removePrefix("emp_month_ot_")
                val monthYear = rest.substringBefore("_")
                val empName = rest.substringAfter("_", "")
                if (monthYear.isNotBlank() && empName.isNotBlank()) {
                    "${monthYear}_OT_$empName"
                } else {
                    rawKey
                }
            }
            rawKey.startsWith("emp_month_food_") -> {
                val rest = rawKey.removePrefix("emp_month_food_")
                val monthYear = rest.substringBefore("_")
                val empName = rest.substringAfter("_", "")
                if (monthYear.isNotBlank() && empName.isNotBlank()) {
                    "${monthYear}_FOOD_$empName"
                } else {
                    rawKey
                }
            }
            else -> rawKey
        }
        val sanitized = formatted
            .replace("/", "-")
            .replace("\\", "-")
            .trim()
        return if (
            sanitized.isBlank() ||
            sanitized == "." ||
            sanitized == ".." ||
            (sanitized.startsWith("__") && sanitized.endsWith("__"))
        ) {
            safeDocId(rawKey)
        } else {
            sanitized.take(300)
        }
    }

    suspend fun syncAllowanceAlertsOnceForEmployee(context: Context): Boolean {
        val appContext = context.applicationContext
        init(appContext)
        if (!RoleAccessController.isEmployeeSession(appContext)) return true
        val empId = RoleAccessController.currentEmployeeId(appContext) ?: return true
        val empName = StaffRepository(appContext).getStaffMembers()
            .find { it.id == empId && it.isActive }
            ?.fullName
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: return true
        if (!isOnline(appContext)) return false

        val authed = ensureAuthSuspended()
        if (!authed) return false

        val snapshot = fetchCollectionFromServer(COL_ALLOWANCE_ALERTS) ?: return false
        val bytes = snapshot.documents.sumOf { doc ->
            FirebaseUsageTracker.estimateDocumentSizeBytes(COL_ALLOWANCE_ALERTS, doc.id, doc.data)
        }
        FirebaseUsageTracker.recordRead(
            context = appContext,
            count = snapshot.size().toLong().coerceAtLeast(1L),
            estimatedBytes = bytes
        )

        val pendingUpserts = getSyncSet(appContext, KEY_PENDING_ALERT_UPSERTS)
        val pendingDeletes = getSyncSet(appContext, KEY_PENDING_ALERT_DELETES)
        val remoteAlerts = snapshot.documents.mapNotNull { doc ->
            val key = doc.getString("key") ?: return@mapNotNull null
            val alertEmpName = doc.getString("employeeName") ?: return@mapNotNull null
            PaidAllowanceAlert(
                key = key,
                employeeName = alertEmpName,
                title = doc.getString("title").orEmpty(),
                monthTitle = doc.getString("monthTitle").orEmpty(),
                amount = (doc.getLong("amount") ?: 0L).toInt(),
                paidDate = doc.getString("paidDate").orEmpty(),
                timestamp = doc.getLong("timestamp") ?: 0L
            )
        }.filter { it.key !in pendingDeletes && it.key !in pendingUpserts }

        val localPendingAlerts = AllowanceNotificationHelper.getAllPendingAlerts(appContext)
            .filter { it.key in pendingUpserts && it.key !in pendingDeletes }
        val mergedAlerts = (remoteAlerts + localPendingAlerts).distinctBy { it.key }

        val changed = AllowanceNotificationHelper.replacePendingAlertsFromCloud(appContext, mergedAlerts)
        if (changed) {
            _allowanceAlertsSyncVersion.value++
        }
        AllowanceNotificationHelper.notifyActiveEmployeeForPendingAlerts(appContext)

        if (AllowanceNotificationHelper.getPendingAlertsForEmployee(appContext, empName).isNotEmpty()) {
            val paidSnapshot = fetchCollectionFromServer(COL_ALLOWANCE_PAID)
            if (paidSnapshot != null) {
                val paidBytes = paidSnapshot.documents.sumOf { doc ->
                    FirebaseUsageTracker.estimateDocumentSizeBytes(COL_ALLOWANCE_PAID, doc.id, doc.data)
                }
                FirebaseUsageTracker.recordRead(
                    context = appContext,
                    count = paidSnapshot.size().toLong().coerceAtLeast(1L),
                    estimatedBytes = paidBytes
                )
                val pendingPaidKeys = getSyncSet(appContext, KEY_PENDING_ALLOWANCE_PAID)
                val paidPrefs = appContext.getSharedPreferences("allowance_paid_prefs", Context.MODE_PRIVATE)
                val latestByKey = linkedMapOf<String, DocumentSnapshot>()
                paidSnapshot.documents.forEach { doc ->
                    val key = doc.getString("key") ?: return@forEach
                    val expectedId = readableAllowanceDocId(key)
                    val existing = latestByKey[key]
                    if (existing == null || doc.id == expectedId) {
                        latestByKey[key] = doc
                    }
                }
                var paidChanged = false
                paidPrefs.edit {
                    latestByKey.forEach { (key, doc) ->
                        if (key in pendingPaidKeys) return@forEach
                        val isPaid = doc.getBoolean("isPaid") ?: false
                        val paidDate = doc.getString("paidDate")?.takeIf { it.isNotBlank() }
                        if (paidPrefs.getBoolean(key, false) != isPaid) {
                            putBoolean(key, isPaid)
                            paidChanged = true
                        }
                        val existingDate = paidPrefs.getString("${key}_date", null)
                        if (isPaid && paidDate != null) {
                            if (existingDate != paidDate) {
                                putString("${key}_date", paidDate)
                                paidChanged = true
                            }
                        } else if (!isPaid && existingDate != null) {
                            remove("${key}_date")
                            paidChanged = true
                        }
                    }
                }
                if (paidChanged) {
                    _allowancePaidSyncVersion.value++
                }
            }
        }
        return true
    }

    /**
     * Lightweight 2-document fetch used right before a shift WhatsApp reminder fires
     * so employees with closed apps always see the latest duty/OT assignment.
     */
    suspend fun syncShiftDataOnceForReminder(
        context: Context,
        todayDateStr: String,
        monthYearKey: String
    ): Boolean {
        val appContext = context.applicationContext
        init(appContext)
        if (!isOnline(appContext)) return false
        val authed = ensureAuthSuspended()
        if (!authed) return false

        val reportDocId = DailyReport.docIdForDate(todayDateStr)
        var anyFetched = false

        // 1. Fetch today's report document (single read)
        val reportDoc = fetchDocumentFromServer(COL_REPORTS, reportDocId)
        if (reportDoc != null) {
            anyFetched = true
            FirebaseUsageTracker.recordRead(
                context = appContext,
                count = 1L,
                estimatedBytes = if (reportDoc.exists()) {
                    FirebaseUsageTracker.estimateDocumentSizeBytes(COL_REPORTS, reportDoc.id, reportDoc.data)
                } else {
                    0L
                }
            )
            if (reportDoc.exists()) {
                val pendingDeletes = getSyncSet(appContext, KEY_PENDING_REPORT_DELETES)
                val pendingUpserts = getSyncSet(appContext, KEY_PENDING_REPORT_UPSERTS)
                val date = reportDoc.getString("date")
                val id = reportDoc.getString("id") ?: reportDoc.id
                if (!date.isNullOrBlank() && id !in pendingDeletes && reportDocId !in pendingUpserts) {
                    val remoteReport = DailyReport(
                        id = id,
                        date = date,
                        dayOfWeek = reportDoc.getString("dayOfWeek").orEmpty(),
                        shift1Staff = readStringList(reportDoc.get("shift1Staff")),
                        shift2Staff = readStringList(reportDoc.get("shift2Staff")),
                        shift3Staff = readStringList(reportDoc.get("shift3Staff")),
                        relievers = readStringList(reportDoc.get("relievers")),
                        shift1Absent = reportDoc.getString("shift1Absent").orEmpty(),
                        shift1Ot = reportDoc.getString("shift1Ot").orEmpty(),
                        shift2Absent = reportDoc.getString("shift2Absent").orEmpty(),
                        shift2Ot = reportDoc.getString("shift2Ot").orEmpty(),
                        shift3Absent = reportDoc.getString("shift3Absent").orEmpty(),
                        shift3Ot = reportDoc.getString("shift3Ot").orEmpty(),
                        specialNote = reportDoc.getString("specialNote").orEmpty()
                    )
                    val targetId = DailyReport.docIdForDate(remoteReport.date)
                    val prefs = appContext.getSharedPreferences("reports_data_prefs", Context.MODE_PRIVATE)
                    val existing = ReportRepository(appContext).getAllReports()
                        .filterNot { DailyReport.docIdForDate(it.date) == targetId }
                    val merged = (existing + remoteReport)
                        .distinctBy { DailyReport.docIdForDate(it.date) }
                        .sortedByDescending { dateSortKey(it.date) }
                    val arr = JSONArray()
                    merged.forEach { arr.put(it.toJson()) }
                    val newJson = arr.toString()
                    if (newJson != prefs.getString("key_reports_list", null)) {
                        prefs.edit { putString("key_reports_list", newJson) }
                        _reportsSyncVersion.value++
                    }
                }
            }
        }

        // 2. Fetch current month's duty schedule document (single read)
        if (monthYearKey.matches(Regex("\\d{2}-\\d{4}"))) {
            val scheduleDoc = fetchDocumentFromServer(COL_SCHEDULES, monthYearKey)
            if (scheduleDoc != null) {
                anyFetched = true
                FirebaseUsageTracker.recordRead(
                    context = appContext,
                    count = 1L,
                    estimatedBytes = if (scheduleDoc.exists()) {
                        FirebaseUsageTracker.estimateDocumentSizeBytes(COL_SCHEDULES, scheduleDoc.id, scheduleDoc.data)
                    } else {
                        0L
                    }
                )
                if (scheduleDoc.exists()) {
                    val pendingDeletes = getSyncSet(appContext, KEY_PENDING_SCHEDULE_DELETES)
                    val pendingUpserts = getSyncSet(appContext, KEY_PENDING_SCHEDULE_UPSERTS)
                    if (monthYearKey !in pendingDeletes && monthYearKey !in pendingUpserts) {
                        val rawSettings = scheduleDoc.get("settings") as? List<*> ?: emptyList<Any>()
                        val settings = rawSettings.mapNotNull { item ->
                            val map = item as? Map<*, *> ?: return@mapNotNull null
                            val empId = map["employeeId"] as? String ?: return@mapNotNull null
                            val empName = map["employeeName"] as? String ?: ""
                            val weeklyOff = map["weeklyOffDay"] as? String ?: "Monday"
                            val shiftName = map["defaultShift"] as? String ?: DutyShift.FIRST.name
                            val defaultShift = try {
                                DutyShift.valueOf(shiftName)
                            } catch (_: Exception) {
                                DutyShift.FIRST
                            }
                            val foodPageNo = map["foodPageNo"] as? String ?: ""
                            val otPageNo = map["otPageNo"] as? String ?: ""
                            val rawOverrides = map["dateOverrides"] as? Map<*, *> ?: emptyMap<Any, Any>()
                            val overrides = mutableMapOf<String, DutyShift>()
                            rawOverrides.forEach { (k, v) ->
                                val dateKey = k as? String ?: return@forEach
                                val sName = v as? String ?: return@forEach
                                try {
                                    overrides[dateKey] = DutyShift.valueOf(sName)
                                } catch (_: Exception) {
                                }
                            }
                            EmployeeMonthSetting(
                                employeeId = empId,
                                employeeName = empName,
                                weeklyOffDay = weeklyOff,
                                defaultShift = defaultShift,
                                foodPageNo = foodPageNo,
                                otPageNo = otPageNo,
                                dateOverrides = overrides
                            )
                        }
                        val remoteSchedule = MonthlyDutySchedule(
                            monthYearKey = monthYearKey,
                            settings = settings
                        )
                        val staffPrefs = appContext.getSharedPreferences("staff_prefs", Context.MODE_PRIVATE)
                        val existing = readLocalSchedules(staffPrefs)
                            .filterNot { it.monthYearKey == monthYearKey }
                        val merged = (existing + remoteSchedule).sortedBy { it.monthYearKey }
                        val arr = JSONArray()
                        merged.forEach { arr.put(it.toJson()) }
                        val newJson = arr.toString()
                        if (newJson != staffPrefs.getString("key_schedules_json", null)) {
                            staffPrefs.edit { putString("key_schedules_json", newJson) }
                            _schedulesSyncVersion.value++
                        }
                    }
                }
            }
        }

        return anyFetched
    }

    private suspend fun fetchDocumentFromServer(
        collectionName: String,
        documentId: String
    ): DocumentSnapshot? = suspendCancellableCoroutine { cont ->
        db().collection(collectionName)
            .document(documentId)
            .get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                if (cont.isActive) cont.resume(snapshot)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Background doc fetch failed for $collectionName/$documentId", e)
                if (cont.isActive) cont.resume(null)
            }
    }

    private suspend fun ensureAuthSuspended(): Boolean = suspendCancellableCoroutine { cont ->
        val firebaseAuth = auth()
        if (firebaseAuth.currentUser != null) {
            if (cont.isActive) cont.resume(true)
            return@suspendCancellableCoroutine
        }
        firebaseAuth.signInAnonymously()
            .addOnSuccessListener {
                if (cont.isActive) cont.resume(true)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Background anonymous auth failed", e)
                if (cont.isActive) cont.resume(false)
            }
    }

    private suspend fun fetchCollectionFromServer(collectionName: String): QuerySnapshot? =
        suspendCancellableCoroutine { cont ->
            db().collection(collectionName)
                .get(Source.SERVER)
                .addOnSuccessListener { snapshot ->
                    if (cont.isActive) cont.resume(snapshot)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Background fetch failed for $collectionName", e)
                    if (cont.isActive) cont.resume(null)
                }
        }

    private fun safeDocId(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
