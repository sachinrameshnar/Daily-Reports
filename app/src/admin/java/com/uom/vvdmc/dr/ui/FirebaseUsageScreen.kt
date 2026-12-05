package com.uom.vvdmc.dr.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuth
import com.uom.vvdmc.dr.data.FirebaseQuotaLimits
import com.uom.vvdmc.dr.data.FirebaseUsageTracker
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun FirebaseUsageScreen(
    onBack: () -> Unit,
    onUnauthorized: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAppUsers: () -> Unit = {}
) {
    val context = LocalContext.current
    if (!RoleAccessController.isAdminSession(context)) {
        LaunchedEffect(Unit) { onUnauthorized() }
        return
    }

    val coroutineScope = rememberCoroutineScope()
    val isDark = isAppDarkTheme()
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val buttonBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1B365D)
    val greenFg = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val greenBg = if (isDark) Color(0xFF143320) else Color(0xFFE8F5E9)
    val amberFg = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
    val amberBg = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF4E5)
    val redFg = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828)

    val usageSummary by FirebaseUsageTracker.usageSummary.collectAsState()
    val scanResult by FirebaseUsageTracker.lastScanResult.collectAsState()
    val isScanning by FirebaseUsageTracker.isScanning.collectAsState()
    val syncStatus by FirestoreSyncManager.syncStatus.collectAsState()

    var scanError by remember { mutableStateOf<String?>(null) }
    var isCleaningAlerts by remember { mutableStateOf(false) }
    var showCleanAlertsDialog by remember { mutableStateOf(false) }
    var showResetStatsDialog by remember { mutableStateOf(false) }

    val projectId = remember { FirebaseUsageTracker.getProjectIdSafe() }
    val authUid = remember { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    fun triggerScan() {
        scanError = null
        coroutineScope.launch {
            val res = FirebaseUsageTracker.scanCloudStorageUsage(context)
            if (!res.errorMessage.isNullOrBlank()) {
                scanError = res.errorMessage
            }
        }
    }

    LaunchedEffect(Unit) {
        FirebaseUsageTracker.init(context)
        FirestoreSyncManager.refreshSyncStatus(context)
        val cached = scanResult
        val isStale = cached == null ||
            (System.currentTimeMillis() - cached.scannedAtMs) >= 5 * 60 * 1000L
        if (isStale && syncStatus.isOnline && !isScanning) {
            triggerScan()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBlue)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = {
                    AppHaptics.trigger(context)
                    onBack()
                },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = "Firebase Usage & Storage",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            CloudSyncTopBarAction(
                compact = true,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live Cloud Storage Overview Card
            val usedBytes = scanResult?.totalStorageBytes ?: 0L
            val remainingBytes = scanResult?.remainingStorageBytes ?: FirebaseQuotaLimits.STORAGE_LIMIT_BYTES
            val storageFraction = (usedBytes.toFloat() / FirebaseQuotaLimits.STORAGE_LIMIT_BYTES.toFloat())
                .coerceIn(0f, 1f)
            val storageColor = when {
                storageFraction >= 0.85f -> redFg
                storageFraction >= 0.65f -> amberFg
                else -> greenFg
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = accentBlue
                            )
                            Text(
                                text = "Firestore Cloud Storage",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (scanResult != null) greenBg else amberBg
                        ) {
                            Text(
                                text = if (scanResult != null) "Spark 1 GB Free" else "Not Scanned",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (scanResult != null) greenFg else amberFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StorageStatTile(
                            label = "Storage Used",
                            value = if (scanResult != null) {
                                FirebaseUsageTracker.formatByteSize(usedBytes)
                            } else {
                                "—"
                            },
                            subValue = if (scanResult != null) {
                                "${scanResult!!.totalDocuments} docs"
                            } else {
                                "Tap Scan"
                            },
                            accentColor = accentBlue,
                            modifier = Modifier.weight(1f)
                        )
                        StorageStatTile(
                            label = "Remaining Free",
                            value = if (scanResult != null) {
                                FirebaseUsageTracker.formatByteSize(remainingBytes)
                            } else {
                                "1.00 GB"
                            },
                            subValue = String.format(
                                Locale.US,
                                "%.2f%% used",
                                storageFraction * 100f
                            ),
                            accentColor = greenFg,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    LinearProgressIndicator(
                        progress = { storageFraction },
                        color = storageColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Last scanned: ${formatScanTime(scanResult?.scannedAtMs ?: 0L)}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!scanError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = scanError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            triggerScan()
                        },
                        enabled = !isScanning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonBg,
                            contentColor = Color.White
                        )
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scanning Firestore Collections...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scan Live Cloud Storage", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Daily Read / Write / Delete Usage Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = null,
                                tint = accentBlue
                            )
                            Text(
                                text = "Daily Read / Write Usage",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = usageSummary.todayDate.ifBlank { "Today" },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentBlue
                        )
                    }

                    QuotaProgressRow(
                        title = "Daily Reads",
                        used = usageSummary.todayReads,
                        limit = FirebaseQuotaLimits.DAILY_READ_LIMIT,
                        numberFmt = numberFmt,
                        greenFg = greenFg,
                        amberFg = amberFg,
                        redFg = redFg
                    )

                    QuotaProgressRow(
                        title = "Daily Writes",
                        used = usageSummary.todayWrites,
                        limit = FirebaseQuotaLimits.DAILY_WRITE_LIMIT,
                        numberFmt = numberFmt,
                        greenFg = greenFg,
                        amberFg = amberFg,
                        redFg = redFg
                    )

                    QuotaProgressRow(
                        title = "Daily Deletes",
                        used = usageSummary.todayDeletes,
                        limit = FirebaseQuotaLimits.DAILY_DELETE_LIMIT,
                        numberFmt = numberFmt,
                        greenFg = greenFg,
                        amberFg = amberFg,
                        redFg = redFg
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Today Data (In / Out)",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${FirebaseUsageTracker.formatByteSize(usageSummary.todayBytesIn)} / ${FirebaseUsageTracker.formatByteSize(usageSummary.todayBytesOut)}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "This Month (Reads / Writes / Egress)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${numberFmt.format(usageSummary.monthReads)}R · ${numberFmt.format(usageSummary.monthWrites)}W · ${FirebaseUsageTracker.formatByteSize(usageSummary.monthBytesIn)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentBlue.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Read/Write counters track exact Firestore operations from this device. For combined project totals across all Employee phones, use 'Open Firebase Console' below.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // 3. Collection Storage Breakdown Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Collection Storage Breakdown",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    val collections = scanResult?.collections.orEmpty()
                    if (collections.isEmpty()) {
                        Text(
                            text = "Tap 'Scan Live Cloud Storage' above to inspect exact document count and storage per collection.",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val totalScanBytes = scanResult?.totalStorageBytes?.coerceAtLeast(1L) ?: 1L
                        collections.forEach { col ->
                            val pct = (col.sizeBytes.toFloat() / totalScanBytes.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = col.displayName,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${col.collectionName} · ${col.documentCount} docs",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = FirebaseUsageTracker.formatByteSize(col.sizeBytes),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentBlue
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f%%", pct * 100f),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = accentBlue,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }

            // 4. Smart Health & Admin Controls Card
            val photosBytes = scanResult?.collections
                ?.firstOrNull { it.collectionName == "employee_photos" }
                ?.sizeBytes ?: 0L
            val alertsDocs = scanResult?.collections
                ?.firstOrNull { it.collectionName == "allowance_alerts" }
                ?.documentCount ?: 0

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Firebase Project & Admin Tools",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    InfoPairRow("Project ID", projectId)
                    InfoPairRow(
                        "Connection",
                        if (syncStatus.isOnline) "Online" else "Offline",
                        valueColor = if (syncStatus.isOnline) greenFg else redFg
                    )
                    InfoPairRow(
                        "Auth UID",
                        if (authUid.isBlank()) "Signing in..." else "${authUid.take(10)}...${authUid.takeLast(4)}"
                    )
                    InfoPairRow(
                        "Pending Sync Items",
                        if (syncStatus.totalPendingCount == 0) "0 (All Synced)" else "${syncStatus.totalPendingCount} pending",
                        valueColor = if (syncStatus.totalPendingCount == 0) greenFg else amberFg
                    )

                    if (usedBytes > 0L && photosBytes > (usedBytes / 2L)) {
                        StatusBanner(
                            icon = Icons.Default.WarningAmber,
                            text = "Employee Photos currently use ${FirebaseUsageTracker.formatByteSize(photosBytes)} (${(photosBytes * 100 / usedBytes.coerceAtLeast(1L))}% of total storage).",
                            bg = amberBg,
                            fg = amberFg
                        )
                    } else if (scanResult != null) {
                        StatusBanner(
                            icon = Icons.Default.CheckCircle,
                            text = "Firebase usage is healthy and well within Spark Free Tier quotas.",
                            bg = greenBg,
                            fg = greenFg
                        )
                    }

                    if (syncStatus.totalPendingCount > 0) {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                FirestoreSyncManager.syncNow(context) { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync ${syncStatus.totalPendingCount} Pending Items Now")
                        }
                    }

                    if (alertsDocs > 0) {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                showCleanAlertsDialog = true
                            },
                            enabled = !isCleaningAlerts,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isCleaningAlerts) "Cleaning Alerts..."
                                else "Clean Up Paid Alert Docs ($alertsDocs)"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            AppHaptics.trigger(context)
                            onOpenAppUsers()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("App Users & Devices")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                val url = if (projectId != "Unknown") {
                                    "https://console.firebase.google.com/project/$projectId/firestore/usage"
                                } else {
                                    "https://console.firebase.google.com/"
                                }
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Could not open browser.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Firebase Console", fontSize = 12.5.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                showResetStatsDialog = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reset Counters", fontSize = 12.5.sp)
                        }
                    }
                }
            }

            // 5. Last 7 Days Device Activity Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = accentBlue
                        )
                        Text(
                            text = "Last 7 Days Activity (This Device)",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (usageSummary.recentDays.isEmpty()) {
                        Text(
                            text = "No Firestore activity recorded yet today.",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        usageSummary.recentDays.forEachIndexed { idx, rec ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = formatDayLabel(rec.dateKey, usageSummary.todayDate),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "In: ${FirebaseUsageTracker.formatByteSize(rec.bytesIn)} · Out: ${FirebaseUsageTracker.formatByteSize(rec.bytesOut)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${numberFmt.format(rec.reads)}R · ${numberFmt.format(rec.writes)}W · ${numberFmt.format(rec.deletes)}D",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentBlue
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showCleanAlertsDialog) {
        AlertDialog(
            onDismissRequest = { showCleanAlertsDialog = false },
            title = { Text("Clean Up Paid Alerts?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will delete old pending notification documents from the 'allowance_alerts' Firestore collection to free up space. Paid allowance history in 'allowance_paid' is NOT affected.")
            },
            confirmButton = {
                Button(onClick = {
                    AppHaptics.trigger(context)
                    showCleanAlertsDialog = false
                    isCleaningAlerts = true
                    FirestoreSyncManager.clearAllCloudAllowanceAlerts(context) { deleted ->
                        isCleaningAlerts = false
                        Toast.makeText(context, "Cleaned $deleted alert doc(s).", Toast.LENGTH_SHORT).show()
                        triggerScan()
                    }
                }) {
                    Text("Clean Up")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanAlertsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showResetStatsDialog) {
        AlertDialog(
            onDismissRequest = { showResetStatsDialog = false },
            title = { Text("Reset Local Counters?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This only clears the daily read/write history stored on this phone. Your actual cloud data in Firebase is not touched.")
            },
            confirmButton = {
                Button(onClick = {
                    AppHaptics.trigger(context)
                    showResetStatsDialog = false
                    FirebaseUsageTracker.resetLocalUsageStats(context)
                    Toast.makeText(context, "Local usage counters reset.", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetStatsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StorageStatTile(
    label: String,
    value: String,
    subValue: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor
            )
            Text(
                text = subValue,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuotaProgressRow(
    title: String,
    used: Long,
    limit: Long,
    numberFmt: NumberFormat,
    greenFg: Color,
    amberFg: Color,
    redFg: Color
) {
    val fraction = (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val remaining = (limit - used).coerceAtLeast(0L)
    val barColor = when {
        fraction >= 0.85f -> redFg
        fraction >= 0.65f -> amberFg
        else -> greenFg
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${numberFmt.format(used)} / ${numberFmt.format(limit)} (${numberFmt.format(remaining)} left)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun InfoPairRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun StatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Text(text = text, fontSize = 12.sp, color = fg, fontWeight = FontWeight.Medium)
        }
    }
}

private fun formatScanTime(timeMs: Long): String {
    if (timeMs <= 0L) return "Never"
    return try {
        SimpleDateFormat("dd-MM-yyyy, hh:mm a", Locale.ENGLISH).format(Date(timeMs))
    } catch (_: Exception) {
        "Just now"
    }
}

private fun formatDayLabel(dateKey: String, todayKey: String): String {
    if (dateKey == todayKey) return "Today ($dateKey)"
    return try {
        val date = LocalDate.parse(dateKey, DateTimeFormatter.ISO_LOCAL_DATE)
        val today = LocalDate.parse(todayKey, DateTimeFormatter.ISO_LOCAL_DATE)
        if (date == today.minusDays(1)) {
            "Yesterday ($dateKey)"
        } else {
            date.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
        }
    } catch (_: Exception) {
        dateKey
    }
}
