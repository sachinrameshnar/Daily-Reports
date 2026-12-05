package com.uom.vvdmc.dr.data

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.Firebase
import com.google.firebase.app
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.uom.vvdmc.dr.security.RoleAccessController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.resume

object FirebaseQuotaLimits {
    const val DAILY_READ_LIMIT: Long = 50_000L
    const val DAILY_WRITE_LIMIT: Long = 20_000L
    const val DAILY_DELETE_LIMIT: Long = 20_000L
    const val STORAGE_LIMIT_BYTES: Long = 1_073_741_824L // 1 GiB (Spark free tier)
    const val MONTHLY_EGRESS_LIMIT_BYTES: Long = 10L * 1024L * 1024L * 1024L // 10 GiB / month
}

data class DailyFirebaseUsageRecord(
    val dateKey: String,
    val reads: Long,
    val writes: Long,
    val deletes: Long,
    val bytesIn: Long,
    val bytesOut: Long
)

data class FirebaseDailyUsageSummary(
    val todayDate: String = "",
    val todayReads: Long = 0L,
    val todayWrites: Long = 0L,
    val todayDeletes: Long = 0L,
    val todayBytesIn: Long = 0L,
    val todayBytesOut: Long = 0L,
    val monthReads: Long = 0L,
    val monthWrites: Long = 0L,
    val monthDeletes: Long = 0L,
    val monthBytesIn: Long = 0L,
    val monthBytesOut: Long = 0L,
    val recentDays: List<DailyFirebaseUsageRecord> = emptyList()
)

data class CollectionStorageStats(
    val collectionName: String,
    val displayName: String,
    val documentCount: Int,
    val sizeBytes: Long
)

data class CloudStorageScanResult(
    val projectId: String = "",
    val scannedAtMs: Long = 0L,
    val totalDocuments: Int = 0,
    val totalStorageBytes: Long = 0L,
    val remainingStorageBytes: Long = FirebaseQuotaLimits.STORAGE_LIMIT_BYTES,
    val collections: List<CollectionStorageStats> = emptyList(),
    val errorMessage: String? = null
)

object FirebaseUsageTracker {
    private const val PREFS_USAGE = "firebase_usage_prefs"
    private const val KEY_DAILY_RECORDS_JSON = "daily_records_json"
    private const val KEY_LAST_SCAN_JSON = "last_cloud_scan_json"
    private const val MAX_RETAINED_DAYS = 35

    private val lock = Any()
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val _usageSummary = MutableStateFlow(FirebaseDailyUsageSummary())
    val usageSummary: StateFlow<FirebaseDailyUsageSummary> = _usageSummary.asStateFlow()

    private val _lastScanResult = MutableStateFlow<CloudStorageScanResult?>(null)
    val lastScanResult: StateFlow<CloudStorageScanResult?> = _lastScanResult.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    fun init(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            val map = loadDailyMapLocked(appContext)
            _usageSummary.value = buildSummary(map, LocalDate.now())
            _lastScanResult.value = loadCachedScanLocked(appContext)
        }
    }

    fun recordRead(context: Context?, count: Long = 1L, estimatedBytes: Long = 0L) {
        if (context == null || count <= 0L) return
        val appContext = context.applicationContext
        synchronized(lock) {
            val today = LocalDate.now()
            val key = today.format(dateFormatter)
            val map = loadDailyMapLocked(appContext)
            val existing = map[key] ?: DailyFirebaseUsageRecord(key, 0L, 0L, 0L, 0L, 0L)
            map[key] = existing.copy(
                reads = existing.reads + count,
                bytesIn = existing.bytesIn + estimatedBytes.coerceAtLeast(0L)
            )
            pruneAndSaveDailyMapLocked(appContext, map, today)
            _usageSummary.value = buildSummary(map, today)
        }
    }

    fun recordWrite(context: Context?, count: Long = 1L, estimatedBytes: Long = 0L) {
        if (context == null || count <= 0L) return
        val appContext = context.applicationContext
        synchronized(lock) {
            val today = LocalDate.now()
            val key = today.format(dateFormatter)
            val map = loadDailyMapLocked(appContext)
            val existing = map[key] ?: DailyFirebaseUsageRecord(key, 0L, 0L, 0L, 0L, 0L)
            map[key] = existing.copy(
                writes = existing.writes + count,
                bytesOut = existing.bytesOut + estimatedBytes.coerceAtLeast(0L)
            )
            pruneAndSaveDailyMapLocked(appContext, map, today)
            _usageSummary.value = buildSummary(map, today)
        }
    }

    fun recordDelete(context: Context?, count: Long = 1L) {
        if (context == null || count <= 0L) return
        val appContext = context.applicationContext
        synchronized(lock) {
            val today = LocalDate.now()
            val key = today.format(dateFormatter)
            val map = loadDailyMapLocked(appContext)
            val existing = map[key] ?: DailyFirebaseUsageRecord(key, 0L, 0L, 0L, 0L, 0L)
            map[key] = existing.copy(
                deletes = existing.deletes + count
            )
            pruneAndSaveDailyMapLocked(appContext, map, today)
            _usageSummary.value = buildSummary(map, today)
        }
    }

    fun resetLocalUsageStats(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            appContext.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE).edit {
                remove(KEY_DAILY_RECORDS_JSON)
            }
            _usageSummary.value = buildSummary(emptyMap(), LocalDate.now())
        }
    }

    fun getProjectIdSafe(): String {
        return try {
            Firebase.app.options.projectId?.takeIf { it.isNotBlank() } ?: "Unknown"
        } catch (_: Exception) {
            "Unknown"
        }
    }

    suspend fun scanCloudStorageUsage(context: Context): CloudStorageScanResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        if (!RoleAccessController.isAdminSession(appContext)) {
            return@withContext CloudStorageScanResult(
                projectId = getProjectIdSafe(),
                errorMessage = "Admin access required."
            )
        }

        _isScanning.value = true
        try {
            val authReady = ensureAuthenticated()
            if (!authReady) {
                val errResult = CloudStorageScanResult(
                    projectId = getProjectIdSafe(),
                    scannedAtMs = System.currentTimeMillis(),
                    errorMessage = "Unable to authenticate with Firebase. Check internet connection."
                )
                return@withContext errResult
            }

            val collectionsToScan = listOf(
                "employee_photos" to "Employee Photos",
                "reports" to "Daily Reports",
                "monthly_schedules" to "Duty & Leave Schedules",
                "holiday_special_leaves" to "Public Holidays & Special Leaves",
                "staff" to "Staff Master",
                "allowance_paid" to "Paid Allowance Records",
                "allowance_alerts" to "Allowance Notifications",
                "app_clients" to "App Users & Devices"
            )

            val statsList = mutableListOf<CollectionStorageStats>()
            var totalReadOps = 0L
            var totalBytesIn = 0L

            for ((colName, displayName) in collectionsToScan) {
                val (docs, errMsg) = fetchCollectionFromServer(colName)
                if (docs == null) {
                    return@withContext CloudStorageScanResult(
                        projectId = getProjectIdSafe(),
                        scannedAtMs = System.currentTimeMillis(),
                        errorMessage = "Could not read '$colName' from server: ${errMsg ?: "Check internet or Firestore rules."}"
                    )
                }
                val docBytes = docs.sumOf { doc ->
                    estimateDocumentSizeBytes(colName, doc.id, doc.data)
                }
                totalReadOps += docs.size.coerceAtLeast(1).toLong()
                totalBytesIn += docBytes
                statsList.add(
                    CollectionStorageStats(
                        collectionName = colName,
                        displayName = displayName,
                        documentCount = docs.size,
                        sizeBytes = docBytes
                    )
                )
            }

            // Single-doc restricted collections (per firestore.rules: docId == 'settings' / 'bootstrap')
            val restrictedSingleDocs = listOf(
                Triple("app_config", "settings", "App Config & Updates"),
                Triple("meta", "bootstrap", "Bootstrap Metadata")
            )
            for ((colName, docId, displayName) in restrictedSingleDocs) {
                val (doc, errMsg) = fetchDocumentFromServer(colName, docId)
                if (doc == null) {
                    return@withContext CloudStorageScanResult(
                        projectId = getProjectIdSafe(),
                        scannedAtMs = System.currentTimeMillis(),
                        errorMessage = "Could not read '$colName/$docId' from server: ${errMsg ?: "Check internet or Firestore rules."}"
                    )
                }
                val docExists = doc.exists()
                val docBytes = if (docExists) {
                    estimateDocumentSizeBytes(colName, doc.id, doc.data)
                } else {
                    0L
                }
                totalReadOps += 1L
                totalBytesIn += docBytes
                statsList.add(
                    CollectionStorageStats(
                        collectionName = colName,
                        displayName = displayName,
                        documentCount = if (docExists) 1 else 0,
                        sizeBytes = docBytes
                    )
                )
            }

            // Current device session document (only owner-readable per Firestore rules)
            val currentUid = FirebaseAuth.getInstance().currentUser?.uid
            if (!currentUid.isNullOrBlank()) {
                val (sessionDoc, _) = fetchDocumentFromServer("device_sessions", currentUid)
                if (sessionDoc != null && sessionDoc.exists()) {
                    val sessionBytes = estimateDocumentSizeBytes("device_sessions", sessionDoc.id, sessionDoc.data)
                    totalReadOps += 1L
                    totalBytesIn += sessionBytes
                    statsList.add(
                        CollectionStorageStats(
                            collectionName = "device_sessions",
                            displayName = "This Device Session",
                            documentCount = 1,
                            sizeBytes = sessionBytes
                        )
                    )
                }
            }

            recordRead(appContext, count = totalReadOps, estimatedBytes = totalBytesIn)

            val sortedStats = statsList.sortedByDescending { it.sizeBytes }
            val totalDocs = sortedStats.sumOf { it.documentCount }
            val totalStorage = sortedStats.sumOf { it.sizeBytes }
            val remaining = (FirebaseQuotaLimits.STORAGE_LIMIT_BYTES - totalStorage).coerceAtLeast(0L)

            val result = CloudStorageScanResult(
                projectId = getProjectIdSafe(),
                scannedAtMs = System.currentTimeMillis(),
                totalDocuments = totalDocs,
                totalStorageBytes = totalStorage,
                remainingStorageBytes = remaining,
                collections = sortedStats,
                errorMessage = null
            )
            synchronized(lock) {
                saveCachedScanLocked(appContext, result)
                _lastScanResult.value = result
            }
            result
        } catch (e: Exception) {
            CloudStorageScanResult(
                projectId = getProjectIdSafe(),
                scannedAtMs = System.currentTimeMillis(),
                errorMessage = e.localizedMessage ?: "Cloud scan failed."
            )
        } finally {
            _isScanning.value = false
        }
    }

    private suspend fun ensureAuthenticated(): Boolean = suspendCancellableCoroutine { cont ->
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            cont.resume(true)
            return@suspendCancellableCoroutine
        }
        auth.signInAnonymously()
            .addOnSuccessListener { if (cont.isActive) cont.resume(true) }
            .addOnFailureListener { if (cont.isActive) cont.resume(false) }
    }

    private suspend fun fetchCollectionFromServer(collectionName: String): Pair<List<DocumentSnapshot>?, String?> =
        suspendCancellableCoroutine { cont ->
            Firebase.firestore.collection(collectionName)
                .get(Source.SERVER)
                .addOnSuccessListener { snap ->
                    if (cont.isActive) cont.resume(snap.documents to null)
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(null to e.localizedMessage)
                }
        }

    private suspend fun fetchDocumentFromServer(collectionName: String, docId: String): Pair<DocumentSnapshot?, String?> =
        suspendCancellableCoroutine { cont ->
            Firebase.firestore.collection(collectionName).document(docId)
                .get(Source.SERVER)
                .addOnSuccessListener { doc ->
                    if (cont.isActive) cont.resume(doc to null)
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resume(null to e.localizedMessage)
                }
        }

    fun estimateDocumentSizeBytes(
        collectionName: String,
        docId: String,
        data: Map<String, Any?>?
    ): Long {
        val docNameBytes = collectionName.toByteArray(Charsets.UTF_8).size.toLong() +
            docId.toByteArray(Charsets.UTF_8).size.toLong() + 16L
        val fieldsBytes = estimateMapSizeBytes(data)
        return docNameBytes + fieldsBytes + 32L
    }

    fun estimateMapSizeBytes(data: Map<*, *>?): Long {
        if (data == null) return 0L
        var total = 0L
        for ((k, v) in data) {
            val keyStr = k?.toString().orEmpty()
            total += keyStr.toByteArray(Charsets.UTF_8).size.toLong() + 1L
            total += estimateValueSizeBytes(v)
        }
        return total
    }

    fun estimateValueSizeBytes(value: Any?): Long {
        return when (value) {
            null -> 1L
            is Boolean -> 1L
            is Number -> 8L
            is String -> value.toByteArray(Charsets.UTF_8).size.toLong() + 1L
            is ByteArray -> value.size.toLong()
            is Map<*, *> -> estimateMapSizeBytes(value)
            is Iterable<*> -> value.sumOf { estimateValueSizeBytes(it) }
            else -> value.toString().toByteArray(Charsets.UTF_8).size.toLong() + 1L
        }
    }

    fun formatByteSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }

    internal fun buildSummary(
        recordsByDate: Map<String, DailyFirebaseUsageRecord>,
        today: LocalDate
    ): FirebaseDailyUsageSummary {
        val todayKey = today.format(dateFormatter)
        val monthPrefix = todayKey.substring(0, 7) // yyyy-MM
        val todayRec = recordsByDate[todayKey] ?: DailyFirebaseUsageRecord(todayKey, 0L, 0L, 0L, 0L, 0L)

        var monthReads = 0L
        var monthWrites = 0L
        var monthDeletes = 0L
        var monthBytesIn = 0L
        var monthBytesOut = 0L
        recordsByDate.values.forEach { rec ->
            if (rec.dateKey.startsWith(monthPrefix)) {
                monthReads += rec.reads
                monthWrites += rec.writes
                monthDeletes += rec.deletes
                monthBytesIn += rec.bytesIn
                monthBytesOut += rec.bytesOut
            }
        }

        val recent = recordsByDate.values
            .sortedByDescending { it.dateKey }
            .take(7)

        return FirebaseDailyUsageSummary(
            todayDate = todayKey,
            todayReads = todayRec.reads,
            todayWrites = todayRec.writes,
            todayDeletes = todayRec.deletes,
            todayBytesIn = todayRec.bytesIn,
            todayBytesOut = todayRec.bytesOut,
            monthReads = monthReads,
            monthWrites = monthWrites,
            monthDeletes = monthDeletes,
            monthBytesIn = monthBytesIn,
            monthBytesOut = monthBytesOut,
            recentDays = recent
        )
    }

    private fun loadDailyMapLocked(context: Context): MutableMap<String, DailyFirebaseUsageRecord> {
        val prefs = context.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DAILY_RECORDS_JSON, null) ?: return mutableMapOf()
        val result = mutableMapOf<String, DailyFirebaseUsageRecord>()
        return try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateKey = obj.optString("dateKey", "").trim()
                if (dateKey.isBlank()) continue
                result[dateKey] = DailyFirebaseUsageRecord(
                    dateKey = dateKey,
                    reads = obj.optLong("reads", 0L).coerceAtLeast(0L),
                    writes = obj.optLong("writes", 0L).coerceAtLeast(0L),
                    deletes = obj.optLong("deletes", 0L).coerceAtLeast(0L),
                    bytesIn = obj.optLong("bytesIn", 0L).coerceAtLeast(0L),
                    bytesOut = obj.optLong("bytesOut", 0L).coerceAtLeast(0L)
                )
            }
            result
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    private fun pruneAndSaveDailyMapLocked(
        context: Context,
        map: MutableMap<String, DailyFirebaseUsageRecord>,
        today: LocalDate
    ) {
        val cutoffKey = today.minusDays(MAX_RETAINED_DAYS.toLong()).format(dateFormatter)
        val iterator = map.keys.iterator()
        while (iterator.hasNext()) {
            if (iterator.next() < cutoffKey) {
                iterator.remove()
            }
        }
        val arr = JSONArray()
        map.values.sortedByDescending { it.dateKey }.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("dateKey", rec.dateKey)
                    put("reads", rec.reads)
                    put("writes", rec.writes)
                    put("deletes", rec.deletes)
                    put("bytesIn", rec.bytesIn)
                    put("bytesOut", rec.bytesOut)
                }
            )
        }
        context.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE).edit {
            putString(KEY_DAILY_RECORDS_JSON, arr.toString())
        }
    }

    private fun saveCachedScanLocked(context: Context, scan: CloudStorageScanResult) {
        val colArr = JSONArray()
        scan.collections.forEach { col ->
            colArr.put(
                JSONObject().apply {
                    put("collectionName", col.collectionName)
                    put("displayName", col.displayName)
                    put("documentCount", col.documentCount)
                    put("sizeBytes", col.sizeBytes)
                }
            )
        }
        val root = JSONObject().apply {
            put("projectId", scan.projectId)
            put("scannedAtMs", scan.scannedAtMs)
            put("totalDocuments", scan.totalDocuments)
            put("totalStorageBytes", scan.totalStorageBytes)
            put("remainingStorageBytes", scan.remainingStorageBytes)
            put("collections", colArr)
        }
        context.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE).edit {
            putString(KEY_LAST_SCAN_JSON, root.toString())
        }
    }

    private fun loadCachedScanLocked(context: Context): CloudStorageScanResult? {
        val prefs = context.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LAST_SCAN_JSON, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val colArr = root.optJSONArray("collections") ?: JSONArray()
            val cols = mutableListOf<CollectionStorageStats>()
            for (i in 0 until colArr.length()) {
                val obj = colArr.optJSONObject(i) ?: continue
                cols.add(
                    CollectionStorageStats(
                        collectionName = obj.optString("collectionName", ""),
                        displayName = obj.optString("displayName", ""),
                        documentCount = obj.optInt("documentCount", 0),
                        sizeBytes = obj.optLong("sizeBytes", 0L)
                    )
                )
            }
            val totalBytes = root.optLong("totalStorageBytes", 0L)
            CloudStorageScanResult(
                projectId = root.optString("projectId", getProjectIdSafe()),
                scannedAtMs = root.optLong("scannedAtMs", 0L),
                totalDocuments = root.optInt("totalDocuments", 0),
                totalStorageBytes = totalBytes,
                remainingStorageBytes = root.optLong(
                    "remainingStorageBytes",
                    (FirebaseQuotaLimits.STORAGE_LIMIT_BYTES - totalBytes).coerceAtLeast(0L)
                ),
                collections = cols,
                errorMessage = null
            )
        } catch (_: Exception) {
            null
        }
    }
}
