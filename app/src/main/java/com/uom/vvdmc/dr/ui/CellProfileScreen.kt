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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.ReportRepository
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import com.uom.vvdmc.dr.reminder.ShiftVoiceAlertHelper
import com.uom.vvdmc.dr.reminder.ShiftWhatsAppFormatter
import com.uom.vvdmc.dr.security.BiometricAuthHelper
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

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
    val topBarText = if (isDark) Color.White else Color(0xFF0F2942)
    val accentBlue = if (isDark) Color(0xFF64B5F6) else Color(0xFF1565C0)
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5A6778)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f) else Color(0xFFE1E8F2)
    val logoutBg = if (isDark) Color(0xFF3A1A1C) else Color(0xFFFCE8E8)
    val logoutText = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)

    // Left banner gradient aligned with E8 / D1 / PB1
    val bannerBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF0B1E33), Color(0xFF0F355C)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF0E2A47), Color(0xFF1565C0)))
    }
    val adminStripBg = if (isDark) Color(0xFF15803D) else Color(0xFF16A34A)
    val statBlueBg = if (isDark) Color(0xFF16283D) else Color(0xFFEFF6FF)
    val statGreenBg = if (isDark) Color(0xFF143322) else Color(0xFFE7F8EE)
    val waGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val waTitleColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val waBodyColor = if (isDark) Color(0xFFDCFCE7) else Color(0xFF14532D)
    val waBorder = Color(0xFF25D366).copy(alpha = if (isDark) 0.45f else 0.40f)
    val voicePurple = if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
    val hapticOrange = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val hapticSoftBg = if (isDark) Color(0xFF3A2112) else Color(0xFFFFF1E6)
    val ratesGreen = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val ratesSoftBg = if (isDark) Color(0xFF113328) else Color(0xFFE6F9F1)
    val securityIndigo = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
    val securitySoftBg = if (isDark) Color(0xFF1F2246) else Color(0xFFEEF0FF)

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
    var waLocationSaved by rememberSaveable { mutableStateOf(DailyReminderHelper.getWaLocationName(context)) }
    var waLocationInput by rememberSaveable { mutableStateOf(waLocationSaved) }
    var locationEditorOpen by rememberSaveable { mutableStateOf(false) }
    var waVoiceEnabled by rememberSaveable { mutableStateOf(DailyReminderHelper.isVoiceReminderEnabled(context)) }
    LaunchedEffect(settingsSyncVersion) {
        waLeadMinutes = DailyReminderHelper.getWaLeadMinutes(context)
        val latestLoc = DailyReminderHelper.getWaLocationName(context)
        waLocationSaved = latestLoc
        if (!locationEditorOpen) {
            waLocationInput = latestLoc
        }
    }

    // Biometric state
    val isBiometricSupported = remember(context) { BiometricAuthHelper.isBiometricHardwareAvailable(context) }
    val currentEmpId = remember(context) { RoleAccessController.currentEmployeeId(context).orEmpty() }
    val isEmpSession = remember(context) { RoleAccessController.isEmployeeSession(context) }
    var biometricEnabled by remember(context) {
        mutableStateOf(
            if (isEmpSession) BiometricAuthHelper.isEmployeeBiometricEnabled(context, currentEmpId)
            else BiometricAuthHelper.isAdminBiometricEnabled(context)
        )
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

    val toggleBiometric: () -> Unit = {
        if (!isBiometricSupported) {
            Toast.makeText(context, "Biometric hardware not available on this device.", Toast.LENGTH_SHORT).show()
        } else {
            val isChecked = !biometricEnabled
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
    }

    val toggleVoiceAlerts: () -> Unit = {
        val next = !waVoiceEnabled
        waVoiceEnabled = next
        DailyReminderHelper.setVoiceReminderEnabled(context, next)
        Toast.makeText(
            context,
            if (next) "Voice Notification ON" else "Voice Notification OFF",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Expandable rows inside grouped settings card
    var hapticSectionExpanded by rememberSaveable { mutableStateOf(false) }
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

    val previewLocation = waLocationSaved.trim().ifBlank { ShiftWhatsAppFormatter.DEFAULT_LOCATION_NAME }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Clean Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(pageBg)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    AppHaptics.trigger(context)
                    onBack()
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = topBarText
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Admin Profile & Settings",
                color = topBarText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. AP2 Left Banner ID Card (cohesive with E8 / D1 / PB1)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Left Full-Height Navy Gradient Rail
                    Column(
                        modifier = Modifier
                            .width(82.dp)
                            .fillMaxHeight()
                            .background(bannerBrush),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(50.dp),
                                shape = CircleShape,
                                color = Color.White,
                                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                                shadowElevation = 2.dp
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.college_logo),
                                    contentDescription = "University of Mumbai Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(adminStripBg)
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "ADMIN",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Right Identity & Stats Area
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Administrator",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "UoM VVDMC • Admin ID: $displayedAdminUsername",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "V. V. Dalvie College, $previewLocation",
                            fontSize = 11.5.sp,
                            color = labelMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statBlueBg
                            ) {
                                Text(
                                    text = "$activeStaffCount Staff",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentBlue,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statGreenBg
                            ) {
                                Text(
                                    text = "$savedReportsCount Reports",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = waTitleColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. 2x2 Quick Toggle Bento Grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoToggleCard(
                        title = "Dark Mode",
                        subtitle = if (isDarkMode) "Dark Theme" else "Light Theme",
                        icon = Icons.Default.DarkMode,
                        isOn = isDarkMode,
                        accentColor = accentBlue,
                        activeBg = if (isDark) Color(0xFF172B44) else Color(0xFFE0EDFF),
                        cardBorder = cardBorder,
                        labelMuted = labelMuted,
                        onClick = {
                            AppHaptics.trigger(context)
                            onToggleDarkMode(!isDarkMode)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BentoToggleCard(
                        title = "Biometric",
                        subtitle = when {
                            !isBiometricSupported -> "Not Available"
                            biometricEnabled -> "Fingerprint Ready"
                            else -> "Tap to Enable"
                        },
                        icon = Icons.Default.Fingerprint,
                        isOn = isBiometricSupported && biometricEnabled,
                        accentColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        activeBg = if (isDark) Color(0xFF0F2D42) else Color(0xFFE0F2FE),
                        cardBorder = cardBorder,
                        labelMuted = labelMuted,
                        enabled = isBiometricSupported,
                        onClick = {
                            AppHaptics.trigger(context)
                            toggleBiometric()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoToggleCard(
                        title = "Duty Alerts",
                        subtitle = if (reminderEnabled) "$waLeadMinutes मि. आधी (3 शिफ्ट)" else "Alerts Off",
                        icon = Icons.Default.NotificationsActive,
                        isOn = reminderEnabled,
                        accentColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                        activeBg = if (isDark) Color(0xFF172554) else Color(0xFFDBEAFE),
                        cardBorder = cardBorder,
                        labelMuted = labelMuted,
                        onClick = {
                            AppHaptics.trigger(context)
                            toggleShiftAlerts(!reminderEnabled)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    BentoToggleCard(
                        title = "Voice Alert",
                        subtitle = if (waVoiceEnabled) "दर 10 मि. रिपीट" else "Voice Off",
                        icon = Icons.Default.RecordVoiceOver,
                        isOn = waVoiceEnabled,
                        accentColor = waGreen,
                        activeBg = statGreenBg,
                        cardBorder = cardBorder,
                        labelMuted = labelMuted,
                        onClick = {
                            AppHaptics.trigger(context)
                            toggleVoiceAlerts()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. WhatsApp वेळ व ठिकाण Card (Admin-only)
            if (isAdminOnly) {
                val pillTrackBg = if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                val pillTrackBorder = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                val slotBg = if (isDark) Color(0xFF16283D) else Color(0xFFEFF6FF)
                val slotBorder = if (isDark) Color(0xFF2B4C73) else Color(0xFFBFDBFE)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header + Clickable Location Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(statGreenBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    tint = waGreen,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "WhatsApp वेळ व ठिकाण",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        AppHaptics.trigger(context)
                                        if (!locationEditorOpen) {
                                            waLocationInput = waLocationSaved
                                        }
                                        locationEditorOpen = !locationEditorOpen
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = slotBg,
                                border = BorderStroke(1.dp, slotBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = previewLocation,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentBlue,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit location",
                                        tint = accentBlue,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }

                        // Inline Location Editor (opens when tapping location pill)
                        AnimatedVisibility(visible = locationEditorOpen) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = waLocationInput,
                                    onValueChange = { waLocationInput = it },
                                    placeholder = { Text(ShiftWhatsAppFormatter.DEFAULT_LOCATION_NAME) },
                                    label = { Text("ठिकाणाचे नाव") },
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
                                        waLocationSaved = savedLoc
                                        waLocationInput = savedLoc
                                        locationEditorOpen = false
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

                        // Lead Time Segmented Selector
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

                        // Compact Shift Reminder Times Row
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

                        if (reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                            TextButton(
                                onClick = {
                                    AppHaptics.trigger(context)
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = "package:${context.packageName}".toUri()
                                    }
                                    context.startActivity(intent)
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    text = "Allow Exact Timing for Shift Alerts",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentBlue
                                )
                            }
                        }

                        // Dynamic Live WhatsApp Message Preview (currently active shift & staff)
                        val reportsSyncVersion by FirestoreSyncManager.reportsSyncVersion.collectAsState()
                        val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
                        var previewNow by remember { mutableStateOf(LocalDateTime.now()) }
                        LaunchedEffect(waLeadMinutes) {
                            while (true) {
                                val current = LocalDateTime.now()
                                previewNow = current
                                val today = current.toLocalDate()
                                val (h1, m1) = DailyReminderHelper.waReminderHourMinute(1, waLeadMinutes)
                                val (h2, m2) = DailyReminderHelper.waReminderHourMinute(2, waLeadMinutes)
                                val (h3, m3) = DailyReminderHelper.waReminderHourMinute(3, waLeadMinutes)
                                val boundaries = listOf(
                                    LocalDateTime.of(today, LocalTime.of(h1, m1)),
                                    LocalDateTime.of(today, LocalTime.of(h2, m2)),
                                    LocalDateTime.of(today, LocalTime.of(h3, m3)),
                                    LocalDateTime.of(today.plusDays(1), LocalTime.MIDNIGHT),
                                    LocalDateTime.of(today.plusDays(1), LocalTime.of(h1, m1))
                                )
                                val next = boundaries.firstOrNull { it.isAfter(current) }
                                    ?: LocalDateTime.of(today.plusDays(1), LocalTime.of(h1, m1))
                                delay(Duration.between(current, next).toMillis().coerceIn(1_000L, 30_000L).milliseconds)
                            }
                        }

                        val (activeShiftNumber, activeShiftDate) = remember(previewNow, waLeadMinutes) {
                            val today = previewNow.toLocalDate()
                            val minutesNow = previewNow.hour * 60 + previewNow.minute
                            val safeLead = waLeadMinutes.coerceIn(1, 120)
                            val s1Start = 7 * 60 - safeLead
                            val s2Start = 15 * 60 - safeLead
                            val s3Start = 23 * 60 - safeLead
                            when {
                                minutesNow in s1Start until s2Start -> 1 to today
                                minutesNow in s2Start until s3Start -> 2 to today
                                minutesNow >= s3Start -> 3 to today
                                else -> 3 to today.minusDays(1)
                            }
                        }
                        val activeShiftTime = remember(activeShiftNumber) {
                            ShiftWhatsAppFormatter.shiftTimeLabel(activeShiftNumber)
                        }
                        val activeShiftData = remember(
                            activeShiftNumber,
                            activeShiftDate,
                            reportsSyncVersion,
                            staffSyncVersion
                        ) {
                            val dateStr = activeShiftDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                            val dayOfWeekStr = activeShiftDate.dayOfWeek.name.lowercase(Locale.ENGLISH)
                                .replaceFirstChar { it.titlecase(Locale.ENGLISH) }
                            val devDigits = "०१२३४५६७८९"
                            fun normDigits(s: String): String = buildString(s.length) {
                                s.forEach { ch ->
                                    val i = devDigits.indexOf(ch)
                                    append(if (i >= 0) ('0'.code + i).toChar() else ch)
                                }
                            }
                            val targetReport = ReportRepository(context).getAllReports()
                                .find { normDigits(it.date.trim()) == dateStr }
                            val staff = if (targetReport != null) {
                                when (activeShiftNumber) {
                                    1 -> targetReport.shift1Staff
                                    2 -> targetReport.shift2Staff
                                    else -> targetReport.shift3Staff
                                }
                            } else {
                                val assignments = StaffRepository(context).getShiftAssignmentsForDate(dateStr, dayOfWeekStr)
                                when (activeShiftNumber) {
                                    1 -> assignments.shift1Guards
                                    2 -> assignments.shift2Guards
                                    else -> assignments.shift3Guards
                                }
                            }.filter { it.isNotBlank() }
                            Triple(staff, targetReport != null, dateStr)
                        }
                        val liveStaff = activeShiftData.first
                        val isSavedReport = activeShiftData.second
                        val activeDateLabel = activeShiftData.third
                        val livePreviewMsg = remember(activeShiftTime, liveStaff, previewLocation) {
                            ShiftWhatsAppFormatter.buildMessage(activeShiftTime, liveStaff, previewLocation)
                        }
                        val shiftOrdinal = when (activeShiftNumber) {
                            1 -> "1ST SHIFT"
                            2 -> "2ND SHIFT"
                            else -> "3RD SHIFT"
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = statGreenBg,
                            border = BorderStroke(1.dp, waBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(waGreen)
                                        )
                                        Text(
                                            text = "LIVE PREVIEW • $shiftOrdinal",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = waTitleColor
                                        )
                                    }
                                    Text(
                                        text = if (isSavedReport) activeDateLabel else "$activeDateLabel (शेड्यूल)",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = waTitleColor.copy(alpha = 0.8f)
                                    )
                                }
                                Text(
                                    text = livePreviewMsg,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = waBodyColor
                                )
                                if (liveStaff.isEmpty()) {
                                    Text(
                                        text = "सध्या या शिफ्टमध्ये कर्मचारी नोंद नाही.",
                                        fontSize = 11.sp,
                                        color = waTitleColor.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        // Test Action Pills Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = slotBg.copy(alpha = 0.55f),
                                    contentColor = accentBlue
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Test Alert",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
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
                                border = BorderStroke(1.dp, waGreen.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = statGreenBg.copy(alpha = 0.55f),
                                    contentColor = waTitleColor
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Test WA",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    AppHaptics.trigger(context)
                                    Toast.makeText(context, "Voice चाचणी सुरू...", Toast.LENGTH_SHORT).show()
                                    ShiftVoiceAlertHelper.speak(
                                        context = context,
                                        message = DailyReminderHelper.WA_VOICE_MESSAGE,
                                        forceMediaStream = true,
                                        onStatusError = { errMsg ->
                                            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, voicePurple.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = voicePurple.copy(alpha = if (isDark) 0.14f else 0.08f),
                                    contentColor = voicePurple
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Test Voice",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 4. Grouped Settings Card (Haptic Feedback / Allowance Rates / Admin ID & Password)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 1: Haptic Feedback (expandable)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.trigger(context)
                                hapticSectionExpanded = !hapticSectionExpanded
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(hapticSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                tint = hapticOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Haptic Feedback",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${hapticIntensity.label} — ${hapticIntensity.subtitle}",
                                fontSize = 12.sp,
                                color = labelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (hapticSectionExpanded) {
                                Icons.Default.KeyboardArrowUp
                            } else {
                                Icons.Default.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = labelMuted
                        )
                    }

                    AnimatedVisibility(visible = hapticSectionExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 68.dp, end = 16.dp, bottom = 14.dp),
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
                                        hapticOrange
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
                                        fontSize = 11.5.sp,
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

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )

                    // Row 2: Allowance Rates
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(ratesSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CurrencyRupee,
                                contentDescription = null,
                                tint = ratesGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Allowance Rates",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "OT ₹$otRate  •  Food ₹$foodRate",
                                fontSize = 12.sp,
                                color = labelMuted
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )

                    // Row 3: Admin ID & Password (expandable)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.trigger(context)
                                passwordSectionExpanded = !passwordSectionExpanded
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(securitySoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = securityIndigo,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin ID & Password",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Change login credentials",
                                fontSize = 12.sp,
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
                            tint = labelMuted
                        )
                    }

                    AnimatedVisibility(visible = passwordSectionExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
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

            // 5. Footer Buttons: Log Out All | Sign Out
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            showLogoutAllDialog = true
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, logoutText.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 13.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Devices,
                            contentDescription = "Log out of all devices",
                            tint = logoutText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Log Out All",
                            color = logoutText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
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
                            .padding(vertical = 13.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out",
                            tint = logoutText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sign Out",
                            color = logoutText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Text(
                text = "Vijayalakshmi Vishwanath Dalvie College\nUniversity of Mumbai • RUSA & Govt. of Maharashtra Funded",
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                color = labelMuted.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 10.dp)
            )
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

@Composable
private fun BentoToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isOn: Boolean,
    accentColor: Color,
    activeBg: Color,
    cardBorder: Color,
    labelMuted: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val isDark = isAppDarkTheme()
    val containerColor = if (isOn) activeBg else MaterialTheme.colorScheme.surface
    val borderStroke = if (isOn) {
        BorderStroke(1.2.dp, accentColor.copy(alpha = if (isDark) 0.55f else 0.45f))
    } else {
        BorderStroke(1.dp, cardBorder)
    }
    val iconBg = if (isOn) {
        accentColor
    } else {
        if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    }
    val iconTint = if (isOn) Color.White else labelMuted

    Surface(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.65f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = borderStroke,
        shadowElevation = if (isOn) 1.5.dp else 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (isOn) "ON" else "OFF",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isOn) accentColor else labelMuted.copy(alpha = 0.75f),
                    letterSpacing = 0.4.sp
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = labelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
