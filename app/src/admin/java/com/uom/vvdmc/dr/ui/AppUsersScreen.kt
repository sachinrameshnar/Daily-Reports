package com.uom.vvdmc.dr.ui

import java.util.Date
import java.util.Locale
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.AppClientDevice
import com.uom.vvdmc.dr.model.AppClientStatusHelper
import com.uom.vvdmc.dr.model.DeviceActivityStatus
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import com.uom.vvdmc.dr.update.AppUpdateManager
import com.uom.vvdmc.dr.update.UpdateCheckResult
import kotlinx.coroutines.launch

private enum class AppUsersFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    OUTDATED("Outdated"),
    NOT_INSTALLED("Not Logged In")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUsersScreen(
    onBack: () -> Unit,
    onOpenAppUpdate: () -> Unit,
    onUnauthorized: () -> Unit,
    modifier: Modifier = Modifier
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
    val greenFg = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val greenBg = if (isDark) Color(0xFF143320) else Color(0xFFE8F5E9)
    val amberFg = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
    val amberBg = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF4E5)
    val redFg = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828)
    val redBg = if (isDark) Color(0xFF3D1719) else Color(0xFFFFEBEE)
    val mutedFg = MaterialTheme.colorScheme.onSurfaceVariant
    val mutedBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    val devices by FirestoreSyncManager.appClients.collectAsState()
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val appUpdateSyncVersion by FirestoreSyncManager.appUpdateSyncVersion.collectAsState()
    val syncStatus by FirestoreSyncManager.syncStatus.collectAsState()

    val staffRepository = remember { StaffRepository(context) }
    val allStaff = remember(staffSyncVersion) { staffRepository.getStaffMembers() }
    val currentAuthUid = remember { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }
    val currentAdminVersion = remember { AppUpdateManager.getCurrentAppVersionName(context) }
    val pushedEmployeeVersion = remember(appUpdateSyncVersion) {
        AppUpdateManager.getPushedUpdate(context)?.version
    }

    var githubLatestVersion by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf(AppUsersFilter.ALL) }
    var actionInProgressUid by remember { mutableStateOf<String?>(null) }
    var confirmLogoutDevice by remember { mutableStateOf<AppClientDevice?>(null) }
    var confirmDeleteDevice by remember { mutableStateOf<AppClientDevice?>(null) }

    fun refreshUsersAndVersion() {
        if (isRefreshing) return
        isRefreshing = true
        errorMessage = null
        FirestoreSyncManager.syncAppClientTelemetry(context, force = true)
        coroutineScope.launch {
            val res = FirestoreSyncManager.refreshAppClientsFromServer(context)
            res.onFailure { e ->
                errorMessage = e.localizedMessage ?: "Failed to load devices from cloud."
            }
            val repo = AppUpdateManager.getConfiguredRepo(context)
            if (repo.isNotBlank()) {
                when (
                    val updateRes = AppUpdateManager.checkForUpdate(
                        context = context,
                        repoOverride = repo,
                        targetFlavor = AppUpdateManager.FLAVOR_EMPLOYEE
                    )
                ) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        githubLatestVersion = updateRes.latestVersion
                    }
                    is UpdateCheckResult.UpToDate -> {
                        githubLatestVersion = updateRes.latestVersion
                    }
                    is UpdateCheckResult.Error -> Unit
                }
            }
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        refreshUsersAndVersion()
    }

    val latestKnownVersion = remember(currentAdminVersion, pushedEmployeeVersion, githubLatestVersion) {
        AppClientStatusHelper.resolveLatestKnownVersion(
            currentAdminVersion = currentAdminVersion,
            pushedVersion = pushedEmployeeVersion,
            githubLatestVersion = githubLatestVersion
        )
    }

    val nowMs = System.currentTimeMillis()
    val activeDevices = remember(devices, nowMs) {
        devices.filter { AppClientStatusHelper.isDeviceActive(it, nowMs) }
    }
    val inactiveOrSignedOutDevices = remember(devices, nowMs) {
        devices.filterNot { AppClientStatusHelper.isDeviceActive(it, nowMs) }
    }
    val outdatedDevices = remember(devices, latestKnownVersion) {
        devices.filter { AppClientStatusHelper.isDeviceOutdated(it.appVersionName, latestKnownVersion) }
    }
    val updatedDevicesCount = remember(devices, outdatedDevices) {
        (devices.size - outdatedDevices.size).coerceAtLeast(0)
    }
    val unregisteredStaff = remember(allStaff, devices) {
        AppClientStatusHelper.findUnregisteredStaff(allStaff, devices)
    }

    val filteredDevices = remember(devices, selectedFilter, latestKnownVersion, nowMs) {
        when (selectedFilter) {
            AppUsersFilter.ALL -> devices
            AppUsersFilter.ACTIVE -> devices.filter { AppClientStatusHelper.isDeviceActive(it, nowMs) }
            AppUsersFilter.INACTIVE -> devices.filterNot { AppClientStatusHelper.isDeviceActive(it, nowMs) }
            AppUsersFilter.OUTDATED -> devices.filter {
                AppClientStatusHelper.isDeviceOutdated(it.appVersionName, latestKnownVersion)
            }
            AppUsersFilter.NOT_INSTALLED -> emptyList()
        }
    }

    val showUnregisteredSection = selectedFilter == AppUsersFilter.ALL ||
        selectedFilter == AppUsersFilter.NOT_INSTALLED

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
                text = "App Users & Devices",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        AppHaptics.trigger(context)
                        refreshUsersAndVersion()
                    },
                    enabled = !isRefreshing
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Users",
                            tint = Color.White
                        )
                    }
                }
                CloudSyncTopBarAction(
                    compact = true,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                // Summary KPI Card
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Devices,
                                    contentDescription = null,
                                    tint = accentBlue
                                )
                                Text(
                                    text = "App Adoption & Health",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentBlue.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Latest: v$latestKnownVersion",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentBlue,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserKpiTile(
                                label = "Active Devices",
                                value = "${activeDevices.size}",
                                subValue = "of ${devices.size} total",
                                color = greenFg,
                                modifier = Modifier.weight(1f)
                            )
                            UserKpiTile(
                                label = "Inactive / Out",
                                value = "${inactiveOrSignedOutDevices.size}",
                                subValue = ">3d or signed out",
                                color = if (inactiveOrSignedOutDevices.isNotEmpty()) amberFg else mutedFg,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserKpiTile(
                                label = "Updated App",
                                value = "$updatedDevicesCount",
                                subValue = if (outdatedDevices.isEmpty()) "All updated ✓" else "${outdatedDevices.size} outdated",
                                color = if (outdatedDevices.isEmpty()) greenFg else amberFg,
                                modifier = Modifier.weight(1f)
                            )
                            UserKpiTile(
                                label = "Not Logged In",
                                value = "${unregisteredStaff.size}",
                                subValue = "active staff left",
                                color = if (unregisteredStaff.isEmpty()) greenFg else redFg,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (outdatedDevices.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = amberBg,
                                border = BorderStroke(1.dp, amberFg.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = amberFg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${outdatedDevices.size} device(s) running an older app version below v$latestKnownVersion.",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = amberFg
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            AppHaptics.trigger(context)
                                            onOpenAppUpdate()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = amberFg,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SystemUpdate,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Push Update to Outdated Users", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (!syncStatus.isOnline) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = redBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Device is offline. Connect to internet and tap Refresh to see live user status.",
                                    color = redFg,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips Row
            item {
                val filterCounts = mapOf(
                    AppUsersFilter.ALL to devices.size,
                    AppUsersFilter.ACTIVE to activeDevices.size,
                    AppUsersFilter.INACTIVE to inactiveOrSignedOutDevices.size,
                    AppUsersFilter.OUTDATED to outdatedDevices.size,
                    AppUsersFilter.NOT_INSTALLED to unregisteredStaff.size
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppUsersFilter.entries.forEach { filter ->
                        val count = filterCounts[filter] ?: 0
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = {
                                AppHaptics.trigger(context)
                                selectedFilter = filter
                            },
                            label = {
                                Text(
                                    text = "${filter.label} ($count)",
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selectedFilter == filter) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentBlue.copy(alpha = 0.18f),
                                selectedLabelColor = accentBlue
                            )
                        )
                    }
                }
            }

            if (selectedFilter != AppUsersFilter.NOT_INSTALLED) {
                if (filteredDevices.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Devices,
                                    contentDescription = null,
                                    tint = mutedFg,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = if (devices.isEmpty()) {
                                        "No app devices registered yet."
                                    } else {
                                        "No devices match '${selectedFilter.label}'."
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Devices appear automatically as soon as staff or admin open the updated app online.",
                                    fontSize = 12.sp,
                                    color = mutedFg
                                )
                            }
                        }
                    }
                } else {
                    items(filteredDevices, key = { it.uid }) { device ->
                        AppClientDeviceCard(
                            device = device,
                            isCurrentDevice = device.uid == currentAuthUid,
                            latestKnownVersion = latestKnownVersion,
                            nowMs = nowMs,
                            isActionBusy = actionInProgressUid == device.uid,
                            accentBlue = accentBlue,
                            greenFg = greenFg,
                            greenBg = greenBg,
                            amberFg = amberFg,
                            amberBg = amberBg,
                            redFg = redFg,
                            redBg = redBg,
                            mutedFg = mutedFg,
                            mutedBg = mutedBg,
                            onPushUpdate = {
                                AppHaptics.trigger(context)
                                onOpenAppUpdate()
                            },
                            onForceLogout = {
                                AppHaptics.trigger(context)
                                confirmLogoutDevice = device
                            },
                            onDelete = {
                                AppHaptics.trigger(context)
                                confirmDeleteDevice = device
                            }
                        )
                    }
                }
            }

            if (showUnregisteredSection && unregisteredStaff.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                                    imageVector = Icons.Default.PersonOff,
                                    contentDescription = null,
                                    tint = redFg
                                )
                                Column {
                                    Text(
                                        text = "Staff Not Logged In (${unregisteredStaff.size})",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Active staff from Staff Master not currently logged into the app",
                                        fontSize = 11.5.sp,
                                        color = mutedFg
                                    )
                                }
                            }

                            unregisteredStaff.forEachIndexed { idx, member ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                }
                                UnregisteredStaffRow(
                                    member = member,
                                    redFg = redFg,
                                    redBg = redBg,
                                    mutedFg = mutedFg
                                )
                            }
                        }
                    }
                }
            } else if (selectedFilter == AppUsersFilter.NOT_INSTALLED && unregisteredStaff.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, greenFg.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = greenFg
                            )
                            Text(
                                text = "All active staff members are logged into the app ✓",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = greenFg
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    confirmLogoutDevice?.let { target ->
        val displayTitle = resolveDeviceDisplayName(target)
        AlertDialog(
            onDismissRequest = { confirmLogoutDevice = null },
            title = { Text("Force Logout Device?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will remotely sign out $displayTitle on ${target.deviceModel.ifBlank { "this phone" }} the next time the app is active or receives sync.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        confirmLogoutDevice = null
                        actionInProgressUid = target.uid
                        FirestoreSyncManager.forceLogoutAppClient(context, target.uid) { _, msg ->
                            actionInProgressUid = null
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = redFg)
                ) {
                    Text("Force Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogoutDevice = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    confirmDeleteDevice?.let { target ->
        val displayTitle = resolveDeviceDisplayName(target)
        AlertDialog(
            onDismissRequest = { confirmDeleteDevice = null },
            title = { Text("Remove Device Record?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove $displayTitle (${target.deviceModel.ifBlank { target.uid.take(8) }}) from the cloud device list? If they open the app again, it will re-register automatically.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        confirmDeleteDevice = null
                        actionInProgressUid = target.uid
                        FirestoreSyncManager.deleteAppClient(context, target.uid) { _, msg ->
                            actionInProgressUid = null
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = redFg)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDevice = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun UserKpiTile(
    label: String,
    value: String,
    subValue: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = subValue,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppClientDeviceCard(
    device: AppClientDevice,
    isCurrentDevice: Boolean,
    latestKnownVersion: String,
    nowMs: Long,
    isActionBusy: Boolean,
    accentBlue: Color,
    greenFg: Color,
    greenBg: Color,
    amberFg: Color,
    amberBg: Color,
    redFg: Color,
    redBg: Color,
    mutedFg: Color,
    mutedBg: Color,
    onPushUpdate: () -> Unit,
    onForceLogout: () -> Unit,
    onDelete: () -> Unit
) {
    val activityStatus = AppClientStatusHelper.getActivityStatus(device, nowMs)
    val isOutdated = AppClientStatusHelper.isDeviceOutdated(device.appVersionName, latestKnownVersion)
    val displayName = resolveDeviceDisplayName(device)
    val roleLabel = when {
        device.role == "admin" -> "Admin"
        device.role == "employee" -> "Employee"
        else -> "Signed Out"
    }
    val flavorLabel = if (device.flavor == "admin") "Admin App" else "Employee App"

    val (statusText, statusFg, statusBg) = when (activityStatus) {
        DeviceActivityStatus.ACTIVE_NOW -> Triple("Active Now", greenFg, greenBg)
        DeviceActivityStatus.ACTIVE_RECENT -> Triple("Active", greenFg, greenBg)
        DeviceActivityStatus.INACTIVE -> Triple("Inactive", amberFg, amberBg)
        DeviceActivityStatus.SIGNED_OUT -> Triple("Signed Out", mutedFg, mutedBg)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            1.dp,
            if (isOutdated) amberFg.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentBlue.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (device.role == "admin") {
                                    Icons.Default.AdminPanelSettings
                                } else {
                                    Icons.Default.Person
                                },
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayName,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isCurrentDevice) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accentBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "You",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentBlue,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "$roleLabel · $flavorLabel · Last seen ${AppClientStatusHelper.formatRelativeTime(device.lastActiveAt, nowMs)}",
                            fontSize = 11.5.sp,
                            color = mutedFg
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    tint = mutedFg,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${device.deviceModel.ifBlank { "Android Device" }} · ${device.androidVersion.ifBlank { "Android" }} · Build ${device.appVersionCode}",
                    fontSize = 11.5.sp,
                    color = mutedFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Version pill
                val verText = if (isOutdated) {
                    "v${device.appVersionName.ifBlank { "?" }} · Outdated"
                } else {
                    "v${device.appVersionName.ifBlank { "?" }} · Updated"
                }
                StatusChip(
                    icon = if (isOutdated) Icons.Default.SystemUpdate else Icons.Default.CheckCircle,
                    text = verText,
                    fg = if (isOutdated) amberFg else greenFg,
                    bg = if (isOutdated) amberBg else greenBg
                )

                // Notifications pill
                StatusChip(
                    icon = if (device.notificationsEnabled) {
                        Icons.Default.NotificationsActive
                    } else {
                        Icons.Default.NotificationsOff
                    },
                    text = if (device.notificationsEnabled) "Notifications On" else "Notifications Off",
                    fg = if (device.notificationsEnabled) greenFg else redFg,
                    bg = if (device.notificationsEnabled) greenBg else redBg
                )

                // Battery unrestricted pill
                if (device.flavor == "employee" || device.role == "employee") {
                    StatusChip(
                        icon = if (device.batteryUnrestricted) {
                            Icons.Default.BatteryChargingFull
                        } else {
                            Icons.Default.BatteryAlert
                        },
                        text = if (device.batteryUnrestricted) "Battery Unrestricted" else "Battery Restricted",
                        fg = if (device.batteryUnrestricted) greenFg else amberFg,
                        bg = if (device.batteryUnrestricted) greenBg else amberBg
                    )
                }
            }

            if (isOutdated || !isCurrentDevice) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isOutdated) {
                        OutlinedButton(
                            onClick = onPushUpdate,
                            enabled = !isActionBusy,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Push Update", fontSize = 12.sp)
                        }
                    }

                    if (device.isLoggedIn && !isCurrentDevice) {
                        OutlinedButton(
                            onClick = onForceLogout,
                            enabled = !isActionBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = redFg),
                            border = BorderStroke(1.dp, redFg.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Force Logout", fontSize = 12.sp)
                        }
                    }

                    if (!isCurrentDevice) {
                        IconButton(
                            onClick = onDelete,
                            enabled = !isActionBusy
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove Device",
                                tint = mutedFg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    icon: ImageVector,
    text: String,
    fg: Color,
    bg: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
private fun UnregisteredStaffRow(
    member: StaffMember,
    redFg: Color,
    redBg: Color,
    mutedFg: Color
) {
    val displayName = EmployeeNameMapper.toEnglishDisplayName(member.fullName)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subParts = listOfNotNull(
                member.employeeNo.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                member.mobile.takeIf { it.isNotBlank() }
            )
            if (subParts.isNotEmpty()) {
                Text(
                    text = subParts.joinToString(" · "),
                    fontSize = 11.5.sp,
                    color = mutedFg
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = redBg
        ) {
            Text(
                text = "Not Logged In",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = redFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

private fun resolveDeviceDisplayName(device: AppClientDevice): String {
    return when {
        device.role == "employee" && device.employeeName.isNotBlank() ->
            EmployeeNameMapper.toEnglishDisplayName(device.employeeName)
        device.role == "admin" -> "Administrator"
        device.employeeName.isNotBlank() ->
            EmployeeNameMapper.toEnglishDisplayName(device.employeeName)
        else -> "Signed-Out Device (${device.uid.take(6)})"
    }
}

@Composable
private fun AppUserLoginLogCard(
    device: AppClientDevice,
    nowMs: Long,
    accentColor: Color,
    isDark: Boolean,
    onForceLogout: () -> Unit
) {
    val isActive = AppClientStatusHelper.isDeviceActive(device, nowMs)
    val statusBg = if (isActive) (if (isDark) Color(0xFF143320) else Color(0xFFE8F5E9)) else (if (isDark) Color(0xFF3A2512) else Color(0xFFFFF4E5))
    val statusFg = if (isActive) (if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)) else (if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408))
    val statusText = if (isActive) "Active Now 🟢" else "Signed Out ⚪"

    val sdf = remember { java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH) }
    val lastActiveStr = if (device.lastActiveAt > 0) sdf.format(Date(device.lastActiveAt)) else "No record"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (device.role == "admin") Icons.Default.AdminPanelSettings else Icons.Default.Person,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.employeeName.ifBlank { if (device.role == "admin") "Admin" else device.uid.take(10) },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${device.deviceModel} • Android ${device.androidVersion} • v${device.appVersionName}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg
                ) {
                    Text(
                        text = statusText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last Active / Login: $lastActiveStr",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (device.isLoggedIn) {
                    OutlinedButton(
                        onClick = onForceLogout,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Force Logout", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
