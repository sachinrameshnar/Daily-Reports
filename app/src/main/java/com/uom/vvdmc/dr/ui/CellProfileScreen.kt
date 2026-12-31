@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.fragment.app.FragmentActivity
import com.uom.vvdmc.dr.security.BiometricAuthHelper
import com.uom.vvdmc.dr.security.RoleAccessController
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import com.uom.vvdmc.dr.reminder.ShiftWhatsAppFormatter
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme

@Composable
fun CellProfileScreen(
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    activeStaffCount: Int = 0,
    savedReportsCount: Int = 0,
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF2F6FC)
    val topBarBg = if (isDark) Color(0xFF172638) else Color(0xFFE5EFFD)
    val topBarText = if (isDark) Color.White else Color(0xFF0F2942)
    val accentBlue = if (isDark) Color(0xFF64B5F6) else Color(0xFF1565C0)
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5A6778)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f) else Color(0xFFE3EAF3)
    val logoutBg = if (isDark) Color(0xFF3A1A1C) else Color(0xFFFCE8E8)
    val logoutText = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)

    val authPrefs = remember { context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE) }
    val billsPrefs = remember { context.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE) }
    val settingsSyncVersion by FirestoreSyncManager.settingsSyncVersion.collectAsState()
    var displayedAdminUsername by remember(settingsSyncVersion) {
        mutableStateOf(authPrefs.getString("admin_username", "admin") ?: "admin")
    }
    val otRate = remember(settingsSyncVersion) { billsPrefs.getString("ot_rate", "500") ?: "500" }
    val foodRate = remember(settingsSyncVersion) { billsPrefs.getString("food_rate", "100") ?: "100" }

    // Admin-only WhatsApp reminder lead time & location settings
    val isAdminOnly = remember(context) { RoleAccessController.isAdminSession(context) }
    var waLeadMinutes by rememberSaveable { mutableIntStateOf(DailyReminderHelper.getWaLeadMinutes(context)) }
    var waLocationInput by rememberSaveable { mutableStateOf(DailyReminderHelper.getWaLocationName(context)) }
    LaunchedEffect(settingsSyncVersion) {
        waLeadMinutes = DailyReminderHelper.getWaLeadMinutes(context)
        waLocationInput = DailyReminderHelper.getWaLocationName(context)
    }

    // Daily Duty Alert State (Admin Shift-Time Alerts)
    var reminderEnabled by rememberSaveable { mutableStateOf(DailyReminderHelper.isReminderEnabled(context)) }
    var canExactAlarm by remember { mutableStateOf(DailyReminderHelper.canScheduleExactAlarms(context)) }
    val hapticIntensity by AppHaptics.intensityFlow.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            reminderEnabled = true
            DailyReminderHelper.setShiftAlertsEnabled(context, true)
            canExactAlarm = DailyReminderHelper.canScheduleExactAlarms(context)
            Toast.makeText(context, "Daily Duty Alerts enabled!", Toast.LENGTH_SHORT).show()
        } else {
            reminderEnabled = false
            DailyReminderHelper.setShiftAlertsEnabled(context, false)
            Toast.makeText(context, "Notification permission is required for duty alerts.", Toast.LENGTH_SHORT).show()
        }
    }

    // Password change inside Profile
    var passwordSectionExpanded by rememberSaveable { mutableStateOf(false) }
    var adminIdInput by rememberSaveable { mutableStateOf(displayedAdminUsername) }
    var currentPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var showCurrentPin by remember { mutableStateOf(false) }
    var showNewPin by remember { mutableStateOf(false) }
    var showConfirmPin by remember { mutableStateOf(false) }
    var adminErrorMsg by remember { mutableStateOf<String?>(null) }
    var showLogoutAllDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Soft Ice-Blue Top Header Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(topBarBg)
                .padding(horizontal = 8.dp, vertical = 10.dp)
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
                    tint = topBarText
                )
            }
            Text(
                text = "Admin Profile & Preferences",
                color = topBarText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Clean Open Admin Profile Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(76.dp),
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.5.dp, cardBorder),
                    shadowElevation = 3.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.college_logo),
                        contentDescription = "University of Mumbai Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Administrator",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Vigilance & Disaster Management Cell",
                        fontSize = 13.5.sp,
                        color = labelMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Admin ID: $displayedAdminUsername  •  UoM VVDMC",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentBlue
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Staff: $activeStaffCount  •  Reports: $savedReportsCount",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                    )
                }
            }

            // 2. Section Heading
            Text(
                text = "Application Preferences & Settings",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentBlue,
                modifier = Modifier.padding(top = 4.dp)
            )

            // 3. Single Clean Preferences Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    // Row 1: Dark Mode Theme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.trigger(context)
                                onToggleDarkMode(!isDarkMode)
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dark Mode Theme",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Toggle between light and dark UI themes",
                                fontSize = 12.5.sp,
                                color = labelMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = {
                                AppHaptics.trigger(context)
                                onToggleDarkMode(it)
                            }
                        )
                    }

                    // Row 1a: Biometric Unlock Toggle
                    val isBiometricSupported = remember(context) { BiometricAuthHelper.isBiometricHardwareAvailable(context) }
                    val currentEmpId = remember(context) { RoleAccessController.currentEmployeeId(context).orEmpty() }
                    val isEmpSession = remember(context) { RoleAccessController.isEmployeeSession(context) }
                    var biometricEnabled by remember(context) {
                        mutableStateOf(
                            if (isEmpSession) BiometricAuthHelper.isEmployeeBiometricEnabled(context, currentEmpId)
                            else BiometricAuthHelper.isAdminBiometricEnabled(context)
                        )
                    }

                    if (isBiometricSupported) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Biometric Unlock 🔓",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Use fingerprint sensor to unlock app",
                                    fontSize = 12.5.sp,
                                    color = labelMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = biometricEnabled,
                                onCheckedChange = { isChecked ->
                                    AppHaptics.trigger(context)
                                    val activity = context as? FragmentActivity
                                    if (isChecked) {
                                        if (activity != null) {
                                            BiometricAuthHelper.promptBiometricAuth(
                                                activity = activity,
                                                title = "Enable Biometric Unlock",
                                                subtitle = "Scan fingerprint sensor to verify",
                                                onSuccess = {
                                                    if (isEmpSession) {
                                                        BiometricAuthHelper.setEmployeeBiometricEnabled(context, currentEmpId, true)
                                                    } else {
                                                        BiometricAuthHelper.setAdminBiometricEnabled(context, true)
                                                    }
                                                    biometricEnabled = true
                                                    Toast.makeText(context, "Biometric Unlock Enabled ✓", Toast.LENGTH_SHORT).show()
                                                },
                                                onError = { err ->
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        } else {
                                            if (isEmpSession) {
                                                BiometricAuthHelper.setEmployeeBiometricEnabled(context, currentEmpId, true)
                                            } else {
                                                BiometricAuthHelper.setAdminBiometricEnabled(context, true)
                                            }
                                            biometricEnabled = true
                                        }
                                    } else {
                                        if (isEmpSession) {
                                            BiometricAuthHelper.setEmployeeBiometricEnabled(context, currentEmpId, false)
                                        } else {
                                            BiometricAuthHelper.setAdminBiometricEnabled(context, false)
                                        }
                                        biometricEnabled = false
                                        Toast.makeText(context, "Biometric Unlock Disabled", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }

                    // Row 1b: Haptic Feedback Intensity
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Haptic Feedback Intensity",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${hapticIntensity.label} — ${hapticIntensity.subtitle}",
                                    fontSize = 12.5.sp,
                                    color = labelMuted
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 39.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HapticIntensity.entries.forEach { level ->
                                val selected = hapticIntensity == level
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            AppHaptics.setIntensity(context, level)
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) {
                                        accentBlue
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    },
                                    border = if (selected) {
                                        null
                                    } else {
                                        BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                ) {
                                    Text(
                                        text = level.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Row 2: Daily Duty Alert (Admin Shift-Time Notifications)
                    val toggleShiftAlerts: (Boolean) -> Unit = { wantEnable ->
                        if (wantEnable) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    reminderEnabled = true
                                    DailyReminderHelper.setShiftAlertsEnabled(context, true)
                                    canExactAlarm = DailyReminderHelper.canScheduleExactAlarms(context)
                                    Toast.makeText(context, "Daily Duty Alerts enabled!", Toast.LENGTH_SHORT).show()
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                reminderEnabled = true
                                DailyReminderHelper.setShiftAlertsEnabled(context, true)
                                canExactAlarm = DailyReminderHelper.canScheduleExactAlarms(context)
                                Toast.makeText(context, "Daily Duty Alerts enabled!", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            reminderEnabled = false
                            DailyReminderHelper.setShiftAlertsEnabled(context, false)
                            Toast.makeText(context, "Daily Duty Alerts disabled.", Toast.LENGTH_SHORT).show()
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.trigger(context)
                                toggleShiftAlerts(!reminderEnabled)
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Duty Alert",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (reminderEnabled) {
                                    val t1 = DailyReminderHelper.formatWaTime12h(1, waLeadMinutes)
                                    val t2 = DailyReminderHelper.formatWaTime12h(2, waLeadMinutes)
                                    val t3 = DailyReminderHelper.formatWaTime12h(3, waLeadMinutes)
                                    "Shift Alerts: 07:00 AM • 03:00 PM • 11:00 PM\nWhatsApp ($waLeadMinutes मि. आधी): $t1 • $t2 • $t3"
                                } else {
                                    "Off — turn on to receive shift-time & WhatsApp alerts"
                                },
                                fontSize = 12.sp,
                                color = labelMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = {
                                AppHaptics.trigger(context)
                                toggleShiftAlerts(it)
                            }
                        )
                    }

                    AnimatedVisibility(visible = reminderEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 57.dp, end = 18.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        val sent = DailyReminderHelper.sendTestShiftAlert(context)
                                        if (sent) {
                                            Toast.makeText(context, "Shift alert sent to notification panel.", Toast.LENGTH_SHORT).show()
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Test Alert", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        val sent = DailyReminderHelper.sendTestShiftWhatsAppReminder(context)
                                        if (sent) {
                                            Toast.makeText(context, "WhatsApp shift reminder sent.", Toast.LENGTH_SHORT).show()
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Test WA", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                                TextButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                        context.startActivity(intent)
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("Allow Exact Timing", fontSize = 12.sp, color = accentBlue)
                                }
                            }
                        }
                    }

                    // Row 3: Allowance Rates Summary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CurrencyRupee,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active Allowance Rates",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "OT Duty: ₹$otRate  •  Food Allowance: ₹$foodRate",
                                fontSize = 12.5.sp,
                                color = labelMuted
                            )
                        }
                    }

                    // Row 4: Institution Information
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vijayalakshmi Vishwanath Dalvie College",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "University of Mumbai • RUSA & Govt. of Maharashtra Funded",
                                fontSize = 12.sp,
                                color = labelMuted
                            )
                        }
                    }

                    // Row 5: Manage Admin ID & Password
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.trigger(context)
                                passwordSectionExpanded = !passwordSectionExpanded
                            }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Manage Admin ID & Password",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap to update Admin login ID or password",
                                fontSize = 12.5.sp,
                                color = labelMuted
                            )
                        }
                        Icon(
                            imageVector = if (passwordSectionExpanded) {
                                Icons.Default.KeyboardArrowUp
                            } else {
                                Icons.Default.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = accentBlue
                        )
                    }

                    AnimatedVisibility(visible = passwordSectionExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            OutlinedTextField(
                                value = adminIdInput,
                                onValueChange = {
                                    adminIdInput = it
                                    adminErrorMsg = null
                                },
                                label = { Text("Admin ID") },
                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = accentBlue) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = currentPinInput,
                                onValueChange = {
                                    currentPinInput = it
                                    adminErrorMsg = null
                                },
                                label = { Text("Current Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = accentBlue) },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        AppHaptics.trigger(context)
                                        showCurrentPin = !showCurrentPin
                                    }) {
                                        Icon(
                                            imageVector = if (showCurrentPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null
                                        )
                                    }
                                },
                                visualTransformation = if (showCurrentPin) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = {
                                    newPinInput = it
                                    adminErrorMsg = null
                                },
                                label = { Text("New Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = accentBlue) },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        AppHaptics.trigger(context)
                                        showNewPin = !showNewPin
                                    }) {
                                        Icon(
                                            imageVector = if (showNewPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null
                                        )
                                    }
                                },
                                visualTransformation = if (showNewPin) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = confirmPinInput,
                                onValueChange = {
                                    confirmPinInput = it
                                    adminErrorMsg = null
                                },
                                label = { Text("Confirm New Password") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = accentBlue) },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        AppHaptics.trigger(context)
                                        showConfirmPin = !showConfirmPin
                                    }) {
                                        Icon(
                                            imageVector = if (showConfirmPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null
                                        )
                                    }
                                },
                                visualTransformation = if (showConfirmPin) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!adminErrorMsg.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = adminErrorMsg!!,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    AppHaptics.trigger(context)
                                    val savedPin = authPrefs.getString("admin_pin", "1234") ?: "1234"
                                    val trimmedId = adminIdInput.trim()
                                    val curPin = currentPinInput.trim()
                                    val nPin = newPinInput.trim()
                                    val cPin = confirmPinInput.trim()

                                    when {
                                        trimmedId.isBlank() -> adminErrorMsg = "Please enter Admin ID."
                                        curPin != savedPin -> adminErrorMsg = "Current password is incorrect."
                                        nPin.length < 4 -> adminErrorMsg = "New password must be at least 4 characters."
                                        nPin != cPin -> adminErrorMsg = "New password and confirm password do not match."
                                        else -> {
                                            authPrefs.edit(commit = true) {
                                                putString("admin_username", trimmedId)
                                                putString("admin_pin", nPin)
                                            }
                                            FirestoreSyncManager.runWithSaveToast(
                                                context,
                                                "Admin Login Updated"
                                            ) { onCloudResult ->
                                                FirestoreSyncManager.pushAdminCredentials(trimmedId, nPin, onCloudResult)
                                            }
                                            displayedAdminUsername = trimmedId
                                            currentPinInput = ""
                                            newPinInput = ""
                                            confirmPinInput = ""
                                            adminErrorMsg = null
                                            passwordSectionExpanded = false
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Update Admin Password",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3b. Admin-Only WhatsApp & Reminder Customization Card (Option 2)
            if (isAdminOnly) {
                val waGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                val waSoftBg = if (isDark) Color(0xFF143322) else Color(0xFFE7F8EE)
                val waBorder = Color(0xFF25D366).copy(alpha = if (isDark) 0.45f else 0.40f)
                val waTitleColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                val waBodyColor = if (isDark) Color(0xFFDCFCE7) else Color(0xFF14532D)
                val pillTrackBg = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                val pillTrackBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                val slotBg = if (isDark) Color(0xFF16283D) else Color(0xFFEFF6FF)
                val slotBorder = if (isDark) Color(0xFF2B4C73) else Color(0xFFBFDBFE)
                val previewLocation = waLocationInput.trim().ifBlank { ShiftWhatsAppFormatter.DEFAULT_LOCATION_NAME }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(waSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    tint = waGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WhatsApp आणि सूचना सेटिंग्ज",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "वेळ आणि ठिकाणाचे नाव येथे बदला (फक्त Admin)",
                                    fontSize = 11.5.sp,
                                    color = labelMuted
                                )
                            }
                        }

                        // Lead Time Segmented Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "नोटिफिकेशन किती मिनिटे आधी यावे",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = pillTrackBg,
                                border = BorderStroke(1.dp, pillTrackBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DailyReminderHelper.ALLOWED_WA_LEAD_MINUTES.forEach { mins ->
                                        val selected = waLeadMinutes == mins
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable {
                                                    if (waLeadMinutes != mins) {
                                                        AppHaptics.trigger(context)
                                                        waLeadMinutes = mins
                                                        DailyReminderHelper.setWaLeadMinutes(context, mins)
                                                        val currentLoc = DailyReminderHelper.getWaLocationName(context)
                                                        FirestoreSyncManager.runWithSaveToast(
                                                            context,
                                                            "सूचना वेळ $mins मि. आधी सेव्ह"
                                                        ) { onCloudResult ->
                                                            FirestoreSyncManager.pushWaSettings(
                                                                leadMinutes = mins,
                                                                locationName = currentLoc,
                                                                onCloudResult = onCloudResult
                                                            )
                                                        }
                                                    }
                                                },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (selected) accentBlue else Color.Transparent,
                                            shadowElevation = if (selected) 1.dp else 0.dp
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "$mins मि.",
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) {
                                                        Color.White
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1 to "1st", 2 to "2nd", 3 to "3rd").forEach { (shiftNum, label) ->
                                    val timeText = DailyReminderHelper.formatWaTime12h(shiftNum, waLeadMinutes)
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        color = slotBg,
                                        border = BorderStroke(1.dp, slotBorder)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$label: $timeText",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentBlue,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Location inline edit + Save button
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ठिकाणाचे नाव (WhatsApp मॅसेजसाठी)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = waLocationInput,
                                    onValueChange = { waLocationInput = it },
                                    placeholder = { Text(ShiftWhatsAppFormatter.DEFAULT_LOCATION_NAME) },
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = accentBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accentBlue,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        val savedLoc = DailyReminderHelper.setWaLocationName(context, waLocationInput)
                                        waLocationInput = savedLoc
                                        FirestoreSyncManager.runWithSaveToast(
                                            context,
                                            "ठिकाणाचे नाव सेव्ह: $savedLoc"
                                        ) { onCloudResult ->
                                            FirestoreSyncManager.pushWaSettings(
                                                leadMinutes = waLeadMinutes,
                                                locationName = savedLoc,
                                                onCloudResult = onCloudResult
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentBlue,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("सेव्ह", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Live WhatsApp Message Preview
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = waSoftBg,
                            border = BorderStroke(1.dp, waBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "LIVE PREVIEW",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = waTitleColor
                                )
                                Text(
                                    text = "*$previewLocation* - *११:०० ते ०७:००*",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = waBodyColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "*श्री. सचिन रमेश नर* (ड्युटी)",
                                    fontSize = 12.sp,
                                    color = waBodyColor
                                )
                                Text(
                                    text = "*श्री. राजेंद्र दत्ताराम बावकर* (ओटी)",
                                    fontSize = 12.sp,
                                    color = waBodyColor
                                )
                            }
                        }
                    }
                }
            }

            // 4. Log out of all devices Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        AppHaptics.trigger(context)
                        showLogoutAllDialog = true
                    },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, logoutText.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Devices,
                        contentDescription = "Log out of all devices",
                        tint = logoutText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Log out of all devices",
                        color = logoutText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 5. Soft Red Sign Out / Switch Account Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        AppHaptics.trigger(context)
                        onLogout()
                    },
                shape = RoundedCornerShape(14.dp),
                color = logoutBg
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 15.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = logoutText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sign Out / Switch Account",
                        color = logoutText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showLogoutAllDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutAllDialog = false },
            title = {
                Text(
                    text = "Log out of all devices?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will sign out the Admin account from all phones and devices, including this device."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        showLogoutAllDialog = false
                        val ts = System.currentTimeMillis()
                        FirestoreSyncManager.runWithSaveToast(
                            context,
                            "Logged out of all devices"
                        ) { onCloudResult ->
                            FirestoreSyncManager.pushAdminLogoutAllDevices(ts, onCloudResult)
                        }
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = logoutText,
                        contentColor = Color.White
                    )
                ) {
                    Text("Log Out All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        AppHaptics.trigger(context)
                        showLogoutAllDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
