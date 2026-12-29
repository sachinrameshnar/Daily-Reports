package com.uom.vvdmc.dr.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.data.CloudSyncStatus
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.ReportRepository
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudSyncTopBarAction(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val status by FirestoreSyncManager.syncStatus.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        FirestoreSyncManager.refreshSyncStatus(context)
    }

    val pendingCount = status.totalPendingCount
    val targetTint = when {
        status.isSyncing -> Color.White
        pendingCount > 0 -> Color(0xFFFFE082)
        !status.isOnline -> Color(0xFFFFCDD2)
        else -> Color(0xFFB9F6CA)
    }
    val tint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(durationMillis = 260),
        label = "cloud_sync_tint"
    )
    val visualState = when {
        status.isSyncing -> "SYNCING"
        pendingCount > 0 -> "PENDING"
        !status.isOnline -> "OFFLINE"
        else -> "SYNCED"
    }
    val shouldPulse = pendingCount > 0 && !status.isSyncing
    val infiniteTransition = rememberInfiniteTransition(label = "cloud_sync_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_sync_pulse_alpha"
    )
    val pillBg = if (shouldPulse) Color(0xFFFFE082).copy(alpha = pulseAlpha) else Color.Transparent

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                AppHaptics.trigger(context)
                FirestoreSyncManager.refreshSyncStatus(context)
                showDialog = true
            },
        shape = RoundedCornerShape(20.dp),
        color = pillBg
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AnimatedContent(
                targetState = visualState,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.8f)) togetherWith
                        (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.8f))
                },
                label = "cloud_sync_icon"
            ) { state ->
                when (state) {
                    "SYNCING" -> CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    "PENDING" -> Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Cloud Sync Pending",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                    "OFFLINE" -> Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = "Offline",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = "Cloud Synced",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (pendingCount > 0) {
                Text(
                    text = if (compact) "$pendingCount" else "$pendingCount Pending",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            } else if (!compact) {
                Text(
                    text = when {
                        status.isSyncing -> "Syncing"
                        !status.isOnline -> "Offline"
                        else -> "Synced"
                    },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showDialog) {
        CloudSyncStatusDialog(
            status = status,
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
fun CloudSyncStatusDialog(
    status: CloudSyncStatus,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val pendingCount = status.totalPendingCount
    val greenFg = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val greenBg = if (isDark) Color(0xFF143320) else Color(0xFFE8F5E9)
    val amberFg = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
    val amberBg = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF4E5)
    val redFg = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828)

    val statusBg = if (pendingCount == 0) greenBg else amberBg
    val statusFg = if (pendingCount == 0) greenFg else amberFg

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
                )
                Text(
                    text = "Cloud Sync Status",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusBg,
                    border = BorderStroke(1.dp, statusFg.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (pendingCount == 0) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    status.isSyncing -> "Syncing with Cloud..."
                                    pendingCount == 0 -> "All Data Saved to Cloud"
                                    else -> "$pendingCount Item(s) Pending Cloud Upload"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = statusFg
                            )
                            Text(
                                text = if (pendingCount == 0) {
                                    "Your reports, staff, schedules & settings are backed up."
                                } else {
                                    "Saved locally on device. Will upload automatically when online."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Network",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (status.isOnline) "Online" else "Offline",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (status.isOnline) greenFg else redFg
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Last Synced",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatSyncTime(status.lastSyncedAtMs),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (pendingCount > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Text(
                        text = "Pending Breakdown",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (status.pendingReportsCount > 0) {
                            PendingCountRow("Daily Reports", status.pendingReportsCount, amberFg)
                        }
                        if (status.pendingStaffCount > 0) {
                            PendingCountRow("Staff Members", status.pendingStaffCount, amberFg)
                        }
                        if (status.pendingSchedulesCount > 0) {
                            PendingCountRow("Monthly Schedules", status.pendingSchedulesCount, amberFg)
                        }
                        if (status.pendingHolidayLeavesCount > 0) {
                            PendingCountRow("Holidays & Special Leave", status.pendingHolidayLeavesCount, amberFg)
                        }
                        if (status.pendingAllowanceCount > 0) {
                            PendingCountRow("Allowance & Alerts", status.pendingAllowanceCount, amberFg)
                        }
                        if (status.pendingSettingsCount > 0) {
                            PendingCountRow("Settings & Passwords", status.pendingSettingsCount, amberFg)
                        }
                        if (status.pendingPhotosCount > 0) {
                            PendingCountRow("Employee Photos", status.pendingPhotosCount, amberFg)
                        }
                    }
                }

                status.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                    Text(
                        text = "Note: $err",
                        fontSize = 11.5.sp,
                        color = redFg
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !status.isSyncing,
                onClick = {
                    AppHaptics.trigger(context)
                    FirestoreSyncManager.syncNow(
                        context = context,
                        pushAllLocalIfRequested = RoleAccessController.isAdminSession(context) && pendingCount == 0
                    ) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                if (status.isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Syncing...")
                } else {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Now")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                AppHaptics.trigger(context)
                onDismiss()
            }) {
                Text("Close")
            }
        }
    )
}

@Composable
fun CloudSyncStatusCard(
    accentBlue: Color,
    buttonBg: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val status by FirestoreSyncManager.syncStatus.collectAsState()
    val reportsSyncVersion by FirestoreSyncManager.reportsSyncVersion.collectAsState()
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()

    LaunchedEffect(Unit) {
        FirestoreSyncManager.refreshSyncStatus(context)
    }

    val totalReports = remember(reportsSyncVersion, status.pendingReportsCount) {
        ReportRepository(context).getAllReports().size
    }
    val totalStaff = remember(staffSyncVersion, status.pendingStaffCount) {
        StaffRepository(context).getStaffMembers().size
    }

    val pendingCount = status.totalPendingCount
    val greenFg = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val greenBg = if (isDark) Color(0xFF143320) else Color(0xFFE8F5E9)
    val amberFg = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
    val amberBg = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF4E5)
    val redFg = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828)

    val badgeBg = if (pendingCount == 0) greenBg else amberBg
    val badgeFg = if (pendingCount == 0) greenFg else amberFg

    Card(
        modifier = modifier.fillMaxWidth(),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (pendingCount == 0) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = if (pendingCount == 0) greenFg else amberFg
                    )
                    Text(
                        text = "Cloud Sync Status",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = when {
                            status.isSyncing -> "Syncing..."
                            pendingCount == 0 -> "All Synced"
                            else -> "$pendingCount Pending"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentBlue.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SyncInfoRow(
                        label = "Connection",
                        value = if (status.isOnline) "Online" else "Offline",
                        valueColor = if (status.isOnline) greenFg else redFg
                    )
                    SyncInfoRow(
                        label = "Last Synced",
                        value = formatSyncTime(status.lastSyncedAtMs),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                    SyncInfoRow(
                        label = "Saved Reports",
                        value = "$totalReports (${status.pendingReportsCount} pending)",
                        valueColor = if (status.pendingReportsCount == 0) greenFg else amberFg
                    )
                    SyncInfoRow(
                        label = "Staff Members",
                        value = "$totalStaff (${status.pendingStaffCount} pending)",
                        valueColor = if (status.pendingStaffCount == 0) greenFg else amberFg
                    )
                    if (status.pendingSchedulesCount + status.pendingHolidayLeavesCount +
                        status.pendingAllowanceCount + status.pendingSettingsCount +
                        status.pendingPhotosCount > 0
                    ) {
                        val otherPending = status.pendingSchedulesCount + status.pendingHolidayLeavesCount +
                            status.pendingAllowanceCount + status.pendingSettingsCount +
                            status.pendingPhotosCount
                        SyncInfoRow(
                            label = "Schedules / Holidays / Settings",
                            value = "$otherPending pending",
                            valueColor = amberFg
                        )
                    }
                }
            }

            Button(
                enabled = !status.isSyncing,
                onClick = {
                    AppHaptics.trigger(context)
                    FirestoreSyncManager.syncNow(
                        context = context,
                        pushAllLocalIfRequested = RoleAccessController.isAdminSession(context) && pendingCount == 0
                    ) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonBg,
                    contentColor = Color.White
                )
            ) {
                if (status.isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Syncing to Cloud...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (pendingCount > 0) "Sync Pending Data Now" else "Sync to Cloud Now",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingCountRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "• $label",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "$count pending",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun SyncInfoRow(label: String, value: String, valueColor: Color) {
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

private fun formatSyncTime(timeMs: Long): String {
    if (timeMs <= 0L) return "Not synced yet"
    return try {
        SimpleDateFormat("dd-MM-yyyy, hh:mm a", Locale.ENGLISH).format(Date(timeMs))
    } catch (_: Exception) {
        "Just now"
    }
}
