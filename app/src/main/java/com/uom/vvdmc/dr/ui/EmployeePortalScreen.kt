@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.ui

import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Switch
import androidx.fragment.app.FragmentActivity
import com.uom.vvdmc.dr.security.BiometricAuthHelper
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Weekend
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import com.uom.vvdmc.dr.reminder.EmployeeAlertServiceController
import com.uom.vvdmc.dr.reminder.ShiftVoiceAlertHelper
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private data class EmpMonthOption(
    val sortKey: Int,
    val monthKey: String,
    val displayTitle: String,
    val shortTitle: String,
)

@Composable
fun EmployeeProfileScreen(
    employee: StaffMember,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPhotoUpdated: () -> Unit = {},
    onUpdateProfile: (StaffMember, (Boolean) -> Unit) -> Unit = { _, onCloudResult -> onCloudResult(false) },
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    val isDark = isAppDarkTheme()
    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF2F6FC)
    val topBarText = if (isDark) Color.White else Color(0xFF0F2942)
    val accentBlue = if (isDark) Color(0xFF64B5F6) else Color(0xFF1565C0)
    val avatarBlue = if (isDark) Color(0xFF0288D1) else Color(0xFF1976D2)
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5A6778)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f) else Color(0xFFE1E8F2)
    val warnOrange = if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
    val warnBg = if (isDark) Color(0xFF3A2811) else Color(0xFFFEF3C7)
    val logoutBg = if (isDark) Color(0xFF3A1A1C) else Color(0xFFFCE8E8)
    val logoutText = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)

    // Left banner gradient aligned with E8 / D1 / PB1 / AP2
    val railBrush = if (employee.isActive) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xFF0B1E33), Color(0xFF0F355C)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF0E2A47), Color(0xFF1565C0)))
        }
    } else {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF475569)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF64748B)))
        }
    }
    val railStatusBg = if (employee.isActive) {
        if (isDark) Color(0xFF15803D) else Color(0xFF16A34A)
    } else {
        if (isDark) Color(0xFFB45309) else Color(0xFFD97706)
    }
    val softBlueBg = if (isDark) Color(0xFF16283D) else Color(0xFFEFF6FF)
    val waGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val waSoftBg = if (isDark) Color(0xFF143322) else Color(0xFFE7F8EE)
    val voicePurple = if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
    val voiceSoftBg = if (isDark) Color(0xFF2B1B42) else Color(0xFFF3E8FF)
    val hapticOrange = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val hapticSoftBg = if (isDark) Color(0xFF3A2112) else Color(0xFFFFF1E6)
    val securityIndigo = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
    val securitySoftBg = if (isDark) Color(0xFF1F2246) else Color(0xFFEEF0FF)
    val avatarBg = if (isDark) Color(0xFF17324A) else Color(0xFFDBEAFE)

    val isBiometricSupported = remember(context) { BiometricAuthHelper.isBiometricHardwareAvailable(context) }
    var empBiometricEnabled by remember(employee.id) {
        mutableStateOf(BiometricAuthHelper.isEmployeeBiometricEnabled(context, employee.id))
    }
    var waVoiceEnabled by rememberSaveable {
        mutableStateOf(DailyReminderHelper.isVoiceReminderEnabled(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(EmployeeAlertServiceController.isBatteryOptimizationIgnored(context))
    }
    var canExactAlarm by remember {
        mutableStateOf(DailyReminderHelper.canScheduleExactAlarms(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isBatteryUnrestricted = EmployeeAlertServiceController.isBatteryOptimizationIgnored(context)
                canExactAlarm = DailyReminderHelper.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    var hapticSectionExpanded by rememberSaveable { mutableStateOf(false) }

    val displayFullName = remember(employee.fullName) {
        EmployeeNameMapper.toEnglishDisplayName(employee.fullName)
    }

    // Profile Photo State
    var photoBitmap by remember(employee.id) { mutableStateOf<ImageBitmap?>(null) }
    var showPhotoOptionsDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Edit Profile Dialog State
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editFullName by remember(displayFullName) { mutableStateOf(displayFullName) }
    var editEmployeeNo by remember { mutableStateOf(employee.employeeNo) }
    var editMobile by remember { mutableStateOf(employee.mobile) }
    var editJoiningDate by remember { mutableStateOf(employee.joiningDate) }
    var editBankName by remember { mutableStateOf(employee.bankName) }
    var editBankAccountNo by remember { mutableStateOf(employee.bankAccountNo) }
    var editIfscCode by remember { mutableStateOf(employee.ifscCode) }
    var editProfileError by remember { mutableStateOf<String?>(null) }

    fun openEditProfileDialog() {
        editFullName = displayFullName
        editEmployeeNo = employee.employeeNo
        editMobile = employee.mobile
        editJoiningDate = employee.joiningDate.ifBlank { "01-01-2024" }
        editBankName = employee.bankName
        editBankAccountNo = employee.bankAccountNo
        editIfscCode = employee.ifscCode
        editProfileError = null
        showEditProfileDialog = true
    }

    LaunchedEffect(employee.id, photosSyncVersion) {
        val loaded = withContext(Dispatchers.IO) {
            loadEmployeePhotoBitmap(context, employee.id)
        }
        photoBitmap = loaded
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    saveEmployeePhotoFromUri(context, employee.id, uri)
                }
                if (saved != null) {
                    photoBitmap = saved
                    onPhotoUpdated()
                    Toast.makeText(context, "Profile photo updated!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to save photo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (success && capturedUri != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    saveEmployeePhotoFromUri(context, employee.id, capturedUri)
                }
                if (saved != null) {
                    photoBitmap = saved
                    onPhotoUpdated()
                    Toast.makeText(context, "Profile photo updated!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to save photo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Password Change State inside Profile
    val authPrefs = remember { context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE) }
    val settingsSyncVersion by FirestoreSyncManager.settingsSyncVersion.collectAsState()
    val empPinKey = "emp_pin_${employee.id}"
    var localPinChangeVersion by remember { mutableIntStateOf(0) }
    val hasCustomPin = remember(employee.id, settingsSyncVersion, localPinChangeVersion) {
        !authPrefs.getString(empPinKey, null).isNullOrBlank()
    }
    val hapticIntensity by AppHaptics.intensityFlow.collectAsState()
    var passwordSectionExpanded by rememberSaveable { mutableStateOf(false) }
    var currentPinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var showCurrentPin by remember { mutableStateOf(false) }
    var showNewPin by remember { mutableStateOf(false) }
    var showConfirmPin by remember { mutableStateOf(false) }
    var pinErrorMsg by remember { mutableStateOf<String?>(null) }
    var showLogoutAllDialog by remember { mutableStateOf(false) }

    val empNoDisplay = employee.employeeNo.ifBlank { employee.id.take(8) }
    val avatarInitial = remember(employee.fullName) {
        val cleaned = employee.fullName
            .replace("श्री.", "")
            .replace("श्रीमती.", "")
            .replace("Mr.", "", ignoreCase = true)
            .replace("Mrs.", "", ignoreCase = true)
            .replace("Ms.", "", ignoreCase = true)
            .trim()
        cleaned.firstOrNull()?.uppercaseChar()?.toString() ?: "E"
    }

    val toggleBiometric: () -> Unit = {
        if (!isBiometricSupported) {
            Toast.makeText(context, "Biometric hardware not available on this device.", Toast.LENGTH_SHORT).show()
        } else {
            val isChecked = !empBiometricEnabled
            val activity = context as? FragmentActivity
            if (isChecked) {
                if (activity != null) {
                    BiometricAuthHelper.promptBiometricAuth(
                        activity = activity,
                        title = "Enable Biometric Unlock",
                        subtitle = "Scan fingerprint sensor to verify",
                        onSuccess = {
                            BiometricAuthHelper.setEmployeeBiometricEnabled(context, employee.id, true)
                            empBiometricEnabled = true
                            Toast.makeText(context, "Employee Biometric Unlock Enabled ✓", Toast.LENGTH_SHORT).show()
                        },
                        onError = { err ->
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                    )
                } else {
                    BiometricAuthHelper.setEmployeeBiometricEnabled(context, employee.id, true)
                    empBiometricEnabled = true
                }
            } else {
                BiometricAuthHelper.setEmployeeBiometricEnabled(context, employee.id, false)
                empBiometricEnabled = false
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

    val hasBankInfo = employee.bankName.isNotBlank() ||
        employee.bankAccountNo.isNotBlank() ||
        employee.ifscCode.isNotBlank()
    val bankSubParts = buildList {
        if (employee.bankAccountNo.isNotBlank()) add("A/C: ${employee.bankAccountNo}")
        if (employee.ifscCode.isNotBlank()) add(employee.ifscCode)
    }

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
                text = "My Profile & Settings",
                color = topBarText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. UP1 Left Banner Employee ID Card (cohesive with E8 / D1 / PB1 / AP2)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Left Full-Height Gradient Rail
                        Column(
                            modifier = Modifier
                                .width(82.dp)
                                .fillMaxHeight()
                                .background(railBrush),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = empNoDisplay,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 4.dp, top = 8.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .size(48.dp)
                                    .clickable {
                                        AppHaptics.trigger(context)
                                        showPhotoOptionsDialog = true
                                    }
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = CircleShape,
                                    color = avatarBg,
                                    border = BorderStroke(2.dp, Color.White)
                                ) {
                                    if (photoBitmap != null) {
                                        Image(
                                            bitmap = photoBitmap!!,
                                            contentDescription = employee.fullName,
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.TopCenter,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = avatarInitial,
                                                color = if (employee.isActive) {
                                                    if (isDark) Color.White else Color(0xFF1D4ED8)
                                                } else {
                                                    if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                                                },
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.BottomEnd),
                                    shape = CircleShape,
                                    color = avatarBlue,
                                    border = BorderStroke(1.5.dp, Color.White)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = "Change Photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(railStatusBg)
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (employee.isActive) "ACTIVE" else "INACTIVE",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    letterSpacing = 0.6.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Right Identity Column
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = displayFullName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            AppHaptics.trigger(context)
                                            openEditProfileDialog()
                                        },
                                    shape = CircleShape,
                                    color = softBlueBg
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Profile",
                                            tint = accentBlue,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "VVDMC Security Staff",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentBlue
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = labelMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = employee.mobile.ifBlank { "Mobile Not Set" },
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = labelMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Joined: ${employee.joiningDate.ifBlank { "Not Set" }}",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2. Compact Bank Details Card (tap to edit)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            openEditProfileDialog()
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (hasBankInfo) accentBlue.copy(alpha = if (isDark) 0.4f else 0.3f) else cardBorder
                    ),
                    shadowElevation = 0.5.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(softBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = if (hasBankInfo) {
                                    employee.bankName.ifBlank { "Bank Details" }
                                } else {
                                    "Add Bank Account Details"
                                },
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (bankSubParts.isNotEmpty()) {
                                    bankSubParts.joinToString("  •  ")
                                } else {
                                    "Tap to add Bank Name, A/C No. & IFSC"
                                },
                                fontSize = 11.sp,
                                fontWeight = if (hasBankInfo) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (hasBankInfo) accentBlue else labelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasBankInfo) "Edit" else "Add",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue
                        )
                    }
                }
            }

            // 3. 2x2 Quick Toggle & Action Bento Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmpBentoToggleCard(
                            title = "Dark Mode",
                            subtitle = if (isDarkMode) "Dark Theme" else "Light Theme",
                            icon = Icons.Default.DarkMode,
                            badgeText = if (isDarkMode) "ON" else "OFF",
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
                        EmpBentoToggleCard(
                            title = "Biometric",
                            subtitle = when {
                                !isBiometricSupported -> "Not Available"
                                empBiometricEnabled -> "Fingerprint Ready"
                                else -> "Tap to Enable"
                            },
                            icon = Icons.Default.Fingerprint,
                            badgeText = if (isBiometricSupported && empBiometricEnabled) "ON" else "OFF",
                            isOn = isBiometricSupported && empBiometricEnabled,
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmpBentoToggleCard(
                            title = "Voice Alert",
                            subtitle = if (waVoiceEnabled) "दर 10 मि. रिपीट" else "Voice Off",
                            icon = Icons.Default.RecordVoiceOver,
                            badgeText = if (waVoiceEnabled) "ON" else "OFF",
                            isOn = waVoiceEnabled,
                            accentColor = waGreen,
                            activeBg = waSoftBg,
                            cardBorder = cardBorder,
                            labelMuted = labelMuted,
                            onClick = {
                                AppHaptics.trigger(context)
                                toggleVoiceAlerts()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        EmpBentoToggleCard(
                            title = "Test Voice",
                            subtitle = "आवाज तपासा",
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            badgeText = "PLAY",
                            isOn = true,
                            accentColor = voicePurple,
                            activeBg = voiceSoftBg,
                            cardBorder = cardBorder,
                            labelMuted = labelMuted,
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
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Grouped Settings Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Row 1: Edit Profile Details
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppHaptics.trigger(context)
                                    openEditProfileDialog()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(softBlueBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Edit Profile Details",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Name, Mobile, Joining & Bank Info",
                                    fontSize = 11.5.sp,
                                    color = labelMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = labelMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = cardBorder.copy(alpha = 0.7f)
                        )

                        // Row 2: Haptic Feedback (expandable)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppHaptics.trigger(context)
                                    hapticSectionExpanded = !hapticSectionExpanded
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(hapticSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = null,
                                    tint = hapticOrange,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Haptic Feedback",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${hapticIntensity.label} — ${hapticIntensity.subtitle}",
                                    fontSize = 11.5.sp,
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
                                tint = labelMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = hapticSectionExpanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 62.dp, end = 14.dp, bottom = 12.dp),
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
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = cardBorder.copy(alpha = 0.7f)
                        )

                        // Row 3: Account Password (expandable)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppHaptics.trigger(context)
                                    passwordSectionExpanded = !passwordSectionExpanded
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(securitySoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = securityIndigo,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Account Password",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hasCustomPin) {
                                        "Personal password active — tap to change"
                                    } else {
                                        "Default password active"
                                    },
                                    fontSize = 11.5.sp,
                                    color = if (hasCustomPin) labelMuted else warnOrange,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!hasCustomPin) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = warnBg
                                ) {
                                    Text(
                                        text = "SET PIN",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = warnOrange,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Icon(
                                imageVector = if (passwordSectionExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = labelMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = passwordSectionExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                OutlinedTextField(
                                    value = currentPinInput,
                                    onValueChange = {
                                        currentPinInput = it
                                        pinErrorMsg = null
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
                                        pinErrorMsg = null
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
                                        pinErrorMsg = null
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

                                if (!pinErrorMsg.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = pinErrorMsg!!,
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
                                        val savedCustomPin = authPrefs.getString(empPinKey, null)?.trim()
                                        val enteredCur = currentPinInput.trim()
                                        val enteredNew = newPinInput.trim()
                                        val enteredConfirm = confirmPinInput.trim()

                                        val isCurrentValid = if (!savedCustomPin.isNullOrEmpty()) {
                                            enteredCur == savedCustomPin
                                        } else {
                                            val expectedDefault = when {
                                                employee.mobile.isNotBlank() -> employee.mobile.trim()
                                                employee.employeeNo.isNotBlank() -> employee.employeeNo.trim()
                                                else -> "1234"
                                            }
                                            enteredCur == expectedDefault ||
                                                (employee.employeeNo.isNotBlank() &&
                                                    enteredCur.equals(employee.employeeNo.trim(), ignoreCase = true))
                                        }

                                        when {
                                            !isCurrentValid -> pinErrorMsg = "Current password is incorrect."
                                            enteredNew.length < 4 -> pinErrorMsg = "New password must be at least 4 characters."
                                            enteredNew != enteredConfirm -> pinErrorMsg = "New password and confirm password do not match."
                                            else -> {
                                                authPrefs.edit(commit = true) {
                                                    putString(empPinKey, enteredNew)
                                                }
                                                FirestoreSyncManager.runWithSaveToast(
                                                    context,
                                                    "Password Updated"
                                                ) { onCloudResult ->
                                                    FirestoreSyncManager.pushEmployeePin(
                                                        employeeId = employee.id,
                                                        pin = enteredNew,
                                                        onCloudResult = onCloudResult
                                                    )
                                                }
                                                localPinChangeVersion++
                                                currentPinInput = ""
                                                newPinInput = ""
                                                confirmPinInput = ""
                                                pinErrorMsg = null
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
                                        text = "Save Password",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = cardBorder.copy(alpha = 0.7f)
                        )

                        // Row 4: Background Alerts & Exact Timing (Battery + Exact Alarm)
                        val alertsReady = isBatteryUnrestricted && canExactAlarm
                        val alertAccent = if (alertsReady) waGreen else warnOrange
                        val alertSoftBg = if (alertsReady) waSoftBg else warnBg
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppHaptics.trigger(context)
                                    val targetIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                    } else {
                                        EmployeeAlertServiceController.createBatteryOptimizationIntent(context)
                                    }
                                    try {
                                        context.startActivity(targetIntent)
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Settings मधून Battery Unrestricted आणि Alarms & Reminders परवानगी द्या.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(alertSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = alertAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Background Alerts & Timing",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        !canExactAlarm && !isBatteryUnrestricted ->
                                            "Exact Alarm व Battery Unrestricted परवानगी द्या"
                                        !canExactAlarm ->
                                            "अचूक ३० मि. अलार्मसाठी Exact Alarm सुरू करा"
                                        !isBatteryUnrestricted ->
                                            "अ‍ॅप बंद असताना अलर्टसाठी Battery Unrestricted करा"
                                        else ->
                                            "सक्रिय — OT/Food व Shift Voice अलर्ट तयार आहेत"
                                    },
                                    fontSize = 11.5.sp,
                                    color = if (alertsReady) waGreen else warnOrange,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = alertSoftBg
                            ) {
                                Text(
                                    text = if (alertsReady) "READY" else "FIX",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = alertAccent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Footer Buttons: Log Out All | Sign Out
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                showLogoutAllDialog = true
                            },
                        shape = RoundedCornerShape(13.dp),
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
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onLogout()
                            },
                        shape = RoundedCornerShape(13.dp),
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
            }
        }
    }

    if (showLogoutAllDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutAllDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Log out of all devices?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will sign out your account from all phones and devices, including this device."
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
                            FirestoreSyncManager.pushEmployeeLogoutAllDevices(
                                employeeId = employee.id,
                                timestampMs = ts,
                                onCloudResult = onCloudResult
                            )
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

    if (showPhotoOptionsDialog) {
        EmployeePhotoOptionsDialog(
            hasExistingPhoto = photoBitmap != null,
            accentBlue = accentBlue,
            avatarBlue = avatarBlue,
            onDismiss = { showPhotoOptionsDialog = false },
            onRemovePhoto = {
                showPhotoOptionsDialog = false
                deleteEmployeePhoto(context, employee.id)
                photoBitmap = null
                onPhotoUpdated()
                Toast.makeText(context, "Photo removed.", Toast.LENGTH_SHORT).show()
            },
            onTakeCamera = {
                showPhotoOptionsDialog = false
                try {
                    val uri = createTempCameraUri(context)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Camera app is not available.", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(context, "Failed to open camera.", Toast.LENGTH_SHORT).show()
                }
            },
            onChooseGallery = {
                showPhotoOptionsDialog = false
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Update Profile Details",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editFullName,
                        onValueChange = {
                            editFullName = it
                            editProfileError = null
                        },
                        label = { Text("Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editEmployeeNo,
                        onValueChange = { editEmployeeNo = it },
                        label = { Text("Employee No.") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editMobile,
                        onValueChange = { editMobile = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editJoiningDate,
                        onValueChange = { editJoiningDate = it },
                        label = { Text("Joining Date (DD-MM-YYYY)") },
                        trailingIcon = {
                            IconButton(onClick = {
                                AppHaptics.trigger(context)
                                val cal = Calendar.getInstance()
                                val parts = editJoiningDate.split("-")
                                var d = cal.get(Calendar.DAY_OF_MONTH)
                                var m = cal.get(Calendar.MONTH)
                                var y = cal.get(Calendar.YEAR)
                                if (parts.size == 3) {
                                    parts[0].toIntOrNull()?.let { d = it }
                                    parts[1].toIntOrNull()?.let { m = it - 1 }
                                    parts[2].toIntOrNull()?.let { y = it }
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        editJoiningDate = String.format(
                                            Locale.US,
                                            "%02d-%02d-%04d",
                                            dayOfMonth,
                                            month + 1,
                                            year
                                        )
                                    },
                                    y,
                                    m,
                                    d
                                ).show()
                            }) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Select Date",
                                    tint = accentBlue
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editBankName,
                        onValueChange = { editBankName = it },
                        label = { Text("Bank Name (बँकेचे नाव)") },
                        placeholder = { Text("उदा. State Bank of India") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editBankAccountNo,
                        onValueChange = { editBankAccountNo = it.filter { ch -> ch.isDigit() || ch.isLetter() } },
                        label = { Text("Bank Account No. (खाते क्रमांक)") },
                        placeholder = { Text("उदा. 10234567896") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editIfscCode,
                        onValueChange = { editIfscCode = it.uppercase(Locale.ROOT) },
                        label = { Text("IFSC Code (आयएफएससी कोड)") },
                        placeholder = { Text("उदा. SBIN0000300") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!editProfileError.isNullOrBlank()) {
                        Text(
                            text = editProfileError!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        val trimmedName = editFullName.trim()
                        if (trimmedName.isBlank()) {
                            editProfileError = "Full name cannot be empty."
                            return@Button
                        }
                        val updated = employee.copy(
                            fullName = trimmedName,
                            employeeNo = editEmployeeNo.trim(),
                            mobile = editMobile.trim(),
                            joiningDate = editJoiningDate.trim(),
                            bankName = editBankName.trim(),
                            bankAccountNo = editBankAccountNo.trim(),
                            ifscCode = editIfscCode.trim()
                        )
                        FirestoreSyncManager.runWithSaveToast(context, "Profile Updated") { onCloudResult ->
                            onUpdateProfile(updated, onCloudResult)
                        }
                        showEditProfileDialog = false
                        editProfileError = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    showEditProfileDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private data class EmpDutyDayLog(
    val date: String,
    val dayOfWeek: String,
    val regularShifts: List<String>,
    val otShifts: List<String>,
    val isReliever: Boolean,
    val isAbsent: Boolean,
    val isWeeklyOff: Boolean,
)

@Composable
fun EmployeeDutySummaryScreen(
    employee: StaffMember,
    reports: List<DailyReport>,
    staffRepository: StaffRepository,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF4F7FB)
    val cardBg = if (isDark) Color(0xFF131E33) else Color.White
    val cardBorder = if (isDark) Color(0xFF23324D) else Color(0xFFE2E8F0)
    val titleColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val labelMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val tabTrackBg = if (isDark) Color(0xFF17243B) else Color(0xFFE6ECF5)
    val activeTabBg = if (isDark) Color(0xFF233759) else Color.White
    val activeTabFg = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val inactiveTabFg = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val dividerColor = if (isDark) Color(0xFF223049) else Color(0xFFE8EEF5)
    val infoBlueBg = if (isDark) Color(0xFF132847) else Color(0xFFEFF6FF)
    val infoSlateBg = if (isDark) Color(0xFF1B273A) else Color(0xFFF1F5F9)
    val infoOrangeBg = if (isDark) Color(0xFF332013) else Color(0xFFFFF7ED)
    val infoSkyBg = if (isDark) Color(0xFF0F2B40) else Color(0xFFF0F9FF)
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val railBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF0B2545), Color(0xFF1565C0))
    )
    val regColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val otColor = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val relColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val absColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val offColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentLink = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)

    val reportMonthOptions = remember(reports) {
        reports.map { parseEmpMonthOption(it.date) }
            .distinctBy { it.monthKey }
            .sortedByDescending { it.sortKey }
    }
    val fallbackMonthKey = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MM-yyyy"))
    }
    val monthOptions = remember(reportMonthOptions, fallbackMonthKey) {
        buildDataOnlyMonthChoices(
            dataMonthKeys = reportMonthOptions.map { it.monthKey },
            fallbackMonthKey = fallbackMonthKey
        )
    }
    val defaultMonthKey = remember(reportMonthOptions, fallbackMonthKey) {
        reportMonthOptions.firstOrNull()?.monthKey ?: fallbackMonthKey
    }

    var selectedMonthKey by rememberSaveable { mutableStateOf(defaultMonthKey) }
    LaunchedEffect(monthOptions) {
        if (monthOptions.none { it.key == selectedMonthKey }) {
            selectedMonthKey = defaultMonthKey
        }
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val selectedMonthOption = remember(selectedMonthKey) { parseEmpMonthOption("01-$selectedMonthKey") }

    val monthReports = remember(reports, selectedMonthOption.monthKey) {
        reports.filter { parseEmpMonthOption(it.date).monthKey == selectedMonthOption.monthKey }
    }

    val schedulesSyncVersion by FirestoreSyncManager.schedulesSyncVersion.collectAsState()
    val monthSetting = remember(selectedMonthOption.monthKey, employee, schedulesSyncVersion) {
        val schedule = staffRepository.getMonthlySchedule(selectedMonthOption.monthKey)
        schedule.settings.find {
            it.employeeId == employee.id || EmployeeNameMapper.matchesSamePerson(it.employeeName, employee.fullName)
        }
    }

    var regularDutyCount = 0
    var otDutyCount = 0
    var relieverCount = 0
    var absentCount = 0
    val dutyLogs = mutableListOf<EmpDutyDayLog>()

    val englishToMarathiDay = mapOf(
        "Monday" to "सोमवार",
        "Tuesday" to "मंगळवार",
        "Wednesday" to "बुधवार",
        "Thursday" to "गुरुवार",
        "Friday" to "शुक्रवार",
        "Saturday" to "शनिवार",
        "Sunday" to "रविवार"
    )
    val marathiDayShort = mapOf(
        "Monday" to "सोम",
        "Tuesday" to "मंगळ",
        "Wednesday" to "बुध",
        "Thursday" to "गुरु",
        "Friday" to "शुक्र",
        "Saturday" to "शनि",
        "Sunday" to "रवि",
        "सोमवार" to "सोम",
        "मंगळवार" to "मंगळ",
        "बुधवार" to "बुध",
        "गुरुवार" to "गुरु",
        "शुक्रवार" to "शुक्र",
        "शनिवार" to "शनि",
        "रविवार" to "रवि"
    )
    val weeklyOffMarathi = monthSetting?.weeklyOffDay?.let { englishToMarathiDay[it.trim()] ?: it.trim() }

    monthReports.sortedByDescending { parseEmpSortDate(it.date) }.forEach { report ->
        // Regular Duty: only entries with plain employee name (no "(OT)" / "(OFF OT)")
        val regularShifts = buildList {
            if (report.shift1Staff.any { !isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }) add("Shift 1")
            if (report.shift2Staff.any { !isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }) add("Shift 2")
            if (report.shift3Staff.any { !isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }) add("Shift 3")
        }
        regularDutyCount += regularShifts.size

        // OT Duty: entries marked with (OT)/(OFF OT) in shift staff or in shiftXOt fields (avoid double-counting)
        val otShifts = buildList {
            val s1Field = report.shift1Ot.split("\n").count { it.trim().isNotBlank() && matchesEmpName(it, employee.fullName) }
            val s1Staff = report.shift1Staff.count { isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }
            val s2Field = report.shift2Ot.split("\n").count { it.trim().isNotBlank() && matchesEmpName(it, employee.fullName) }
            val s2Staff = report.shift2Staff.count { isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }
            val s3Field = report.shift3Ot.split("\n").count { it.trim().isNotBlank() && matchesEmpName(it, employee.fullName) }
            val s3Staff = report.shift3Staff.count { isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }
            val relOt = report.relievers.count { isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }
            repeat(maxOf(s1Field, s1Staff)) { add("OT Shift 1") }
            repeat(maxOf(s2Field, s2Staff)) { add("OT Shift 2") }
            repeat(maxOf(s3Field, s3Staff)) { add("OT Shift 3") }
            repeat(relOt) { add("OT Reliever") }
        }
        otDutyCount += otShifts.size

        // Reliever Duty: only plain reliever entries without OT tag
        val isReliever = report.relievers.any { !isEmpOtEntry(it) && matchesEmpName(it, employee.fullName) }
        if (isReliever) relieverCount++

        val isAbsent = listOf(report.shift1Absent, report.shift2Absent, report.shift3Absent).any { raw ->
            raw.split("\n", ",").any { part ->
                val trimmed = part.trim()
                trimmed.isNotBlank() &&
                    !trimmed.equals("OFF", ignoreCase = true) &&
                    !trimmed.contains("(OFF)", ignoreCase = true) &&
                    matchesEmpName(trimmed, employee.fullName)
            }
        }
        if (isAbsent) absentCount++

        val isMarkedOffInAbsent = listOf(report.shift1Absent, report.shift2Absent, report.shift3Absent).any { raw ->
            raw.split("\n", ",").any { part ->
                val trimmed = part.trim()
                trimmed.isNotBlank() &&
                    trimmed.contains("(OFF)", ignoreCase = true) &&
                    matchesEmpName(trimmed, employee.fullName)
            }
        }
        val isWeeklyOff = isMarkedOffInAbsent || (!weeklyOffMarathi.isNullOrBlank() &&
            (report.dayOfWeek.trim().equals(weeklyOffMarathi, ignoreCase = true) ||
                report.dayOfWeek.trim().equals(monthSetting.weeklyOffDay.trim(), ignoreCase = true)))

        if (regularShifts.isNotEmpty() || otShifts.isNotEmpty() || isReliever || isAbsent || isWeeklyOff) {
            dutyLogs.add(
                EmpDutyDayLog(
                    date = report.date,
                    dayOfWeek = report.dayOfWeek,
                    regularShifts = regularShifts,
                    otShifts = otShifts,
                    isReliever = isReliever,
                    isAbsent = isAbsent,
                    isWeeklyOff = isWeeklyOff
                )
            )
        }
    }

    val totalWorkedDuties = regularDutyCount + otDutyCount + relieverCount
    val totalCountForPct = totalWorkedDuties + absentCount
    val regFrac = if (totalCountForPct > 0) regularDutyCount.toFloat() / totalCountForPct else 0f
    val otFrac = if (totalCountForPct > 0) otDutyCount.toFloat() / totalCountForPct else 0f
    val relFrac = if (totalCountForPct > 0) relieverCount.toFloat() / totalCountForPct else 0f
    val absFrac = if (totalCountForPct > 0) absentCount.toFloat() / totalCountForPct else 0f
    val regPct = if (totalCountForPct > 0) ((regFrac * 100f).toInt()) else 0
    val otPct = if (totalCountForPct > 0) ((otFrac * 100f).toInt()) else 0
    val relPct = if (totalCountForPct > 0) ((relFrac * 100f).toInt()) else 0
    val absPct = if (totalCountForPct > 0) ((absFrac * 100f).toInt()) else 0
    val presentPercent = if (totalCountForPct > 0) {
        ((totalWorkedDuties * 100f) / totalCountForPct).toInt().coerceIn(0, 100)
    } else 0

    val shortTitleParts = selectedMonthOption.shortTitle.split(" ")
    val monthShort = shortTitleParts.getOrNull(0) ?: "DEC"
    val yearShort = shortTitleParts.getOrNull(1) ?: ""
    val displayMonthTitle = selectedMonthOption.displayTitle
        .lowercase(Locale.US)
        .replaceFirstChar { it.uppercaseChar() }

    val shiftCompact = monthSetting?.defaultShift?.label?.let { lbl ->
        val first = lbl.substringBefore(" ").trim()
        if (first.isNotBlank()) "$first Shift" else lbl
    } ?: "Shift N/A"
    val weeklyOffShortText = monthSetting?.weeklyOffDay?.trim()?.let { raw ->
        marathiDayShort[raw] ?: weeklyOffMarathi ?: raw
    }?.let { "$it Off" } ?: "Off N/A"
    val foodPageShort = monthSetting?.foodPageNo?.takeIf { it.isNotBlank() }?.let { "F:$it" } ?: "F:-"
    val otPageShort = monthSetting?.otPageNo?.takeIf { it.isNotBlank() }?.let { "OT:$it" } ?: "OT:-"

    val dutyByDay = remember(dutyLogs) {
        dutyLogs.associateBy { log ->
            normalizeEmpDigits(log.date).split("-").getOrNull(0)?.toIntOrNull() ?: -1
        }.filterKeys { it in 1..31 }
    }
    val selectedYearMonth = remember(selectedMonthOption.monthKey) {
        val parts = selectedMonthOption.monthKey.split("-")
        val m = (parts.getOrNull(0)?.toIntOrNull() ?: 1).coerceIn(1, 12)
        val y = parts.getOrNull(1)?.toIntOrNull() ?: LocalDate.now().year
        YearMonth.of(y, m)
    }
    var selectedCalendarDay by remember(selectedMonthOption.monthKey, dutyByDay) {
        val today = LocalDate.now()
        val defaultDay = when {
            dutyByDay.isNotEmpty() -> dutyByDay.keys.max()
            selectedYearMonth.year == today.year && selectedYearMonth.monthValue == today.monthValue -> today.dayOfMonth
            else -> 1
        }
        mutableIntStateOf(defaultDay)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Top Header Bar (matches other screens)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBlue)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = {
                    AppHaptics.trigger(context)
                    onOpenMenu()
                },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = Color.White
                )
            }

            Text(
                text = "Duty Summary",
                color = Color.White,
                fontSize = 18.5.sp,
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

        // Preserve MonthSwitcherCard right below header
        MonthSwitcherCard(
            selectedMonthKey = selectedMonthKey,
            monthOptions = monthOptions,
            onSelectMonthKey = { selectedMonthKey = it },
            restrictToMonthOptions = true,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)
        )

        // DS7 3-Tab Segmented Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tabTrackBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Summary", "Calendar", "Logs (${dutyLogs.size})").forEachIndexed { idx, label ->
                val active = idx == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) activeTabBg else Color.Transparent)
                        .clickable {
                            AppHaptics.trigger(context)
                            selectedTab = idx
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) activeTabFg else inactiveTabFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // Summary Tab: DS13 Left-Rail 4-Mini-Rings + DS7 Donut & % Bars + DS7 2x2 Roster + DS13 Recent Days
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        DsDutyLeftRailHero(
                            monthShort = monthShort,
                            yearShort = yearShort,
                            totalDuties = totalWorkedDuties,
                            regularCount = regularDutyCount,
                            otCount = otDutyCount,
                            relieverCount = relieverCount,
                            absentCount = absentCount,
                            regFrac = regFrac,
                            otFrac = otFrac,
                            relFrac = relFrac,
                            absFrac = absFrac,
                            compact = false,
                            isDark = isDark,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            labelMuted = labelMuted,
                            railBrush = railBrush,
                            regColor = regColor,
                            otColor = otColor,
                            relColor = relColor,
                            absColor = absColor
                        )
                    }

                    item {
                        DsDutyDonutBreakdownCard(
                            presentPercent = presentPercent,
                            totalCount = totalCountForPct,
                            regularCount = regularDutyCount,
                            otCount = otDutyCount,
                            relieverCount = relieverCount,
                            absentCount = absentCount,
                            regFrac = regFrac,
                            otFrac = otFrac,
                            relFrac = relFrac,
                            absFrac = absFrac,
                            regPct = regPct,
                            otPct = otPct,
                            relPct = relPct,
                            absPct = absPct,
                            isDark = isDark,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            labelMuted = labelMuted,
                            dividerColor = dividerColor,
                            regColor = regColor,
                            otColor = otColor,
                            relColor = relColor,
                            absColor = absColor
                        )
                    }

                    item {
                        DsDutyRosterGridCard(
                            assignedShift = monthSetting?.defaultShift?.label ?: "Not Assigned",
                            weeklyOff = weeklyOffMarathi ?: "Not Set",
                            foodPage = monthSetting?.foodPageNo?.takeIf { it.isNotBlank() }?.let { "Page $it" } ?: "-",
                            otPage = monthSetting?.otPageNo?.takeIf { it.isNotBlank() }?.let { "Page $it" } ?: "-",
                            isDark = isDark,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            labelMuted = labelMuted,
                            infoBlueBg = infoBlueBg,
                            infoSlateBg = infoSlateBg,
                            infoOrangeBg = infoOrangeBg,
                            infoSkyBg = infoSkyBg
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Days",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            if (dutyLogs.size > 3) {
                                Text(
                                    text = "View all (${dutyLogs.size}) →",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = activeTabFg,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            AppHaptics.trigger(context)
                                            selectedTab = 2
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (dutyLogs.isEmpty()) {
                        item {
                            DsDutyEmptyCard(
                                text = "या महिन्यासाठी कोणतीही ड्युटी नोंद उपलब्ध नाही.",
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                labelMuted = labelMuted
                            )
                        }
                    } else {
                        val previewLogs = dutyLogs.take(3)
                        items(previewLogs.size) { idx ->
                            DsDutyDayLogCard(
                                log = previewLogs[idx],
                                monthShort = monthShort,
                                isDark = isDark,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                titleColor = titleColor,
                                labelMuted = labelMuted
                            )
                        }
                    }
                }
            }

            1 -> {
                // Calendar Tab: Compact vertically-balanced DS13 Rail + Interactive Color Calendar + Selected Day Card
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        DsDutyLeftRailHero(
                            monthShort = monthShort,
                            yearShort = yearShort,
                            totalDuties = totalWorkedDuties,
                            regularCount = regularDutyCount,
                            otCount = otDutyCount,
                            relieverCount = relieverCount,
                            absentCount = absentCount,
                            regFrac = regFrac,
                            otFrac = otFrac,
                            relFrac = relFrac,
                            absFrac = absFrac,
                            compact = true,
                            isDark = isDark,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            labelMuted = labelMuted,
                            railBrush = railBrush,
                            regColor = regColor,
                            otColor = otColor,
                            relColor = relColor,
                            absColor = absColor
                        )
                    }

                    item {
                        DsDutyCalendarCard(
                            yearMonth = selectedYearMonth,
                            displayMonthTitle = displayMonthTitle,
                            shiftMeta = "$shiftCompact • $weeklyOffShortText",
                            dutyByDay = dutyByDay,
                            selectedDay = selectedCalendarDay,
                            onSelectDay = { day ->
                                AppHaptics.trigger(context)
                                selectedCalendarDay = day
                            },
                            isDark = isDark,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            labelMuted = labelMuted,
                            dividerColor = dividerColor,
                            emptyTileBg = infoSlateBg,
                            regColor = regColor,
                            otColor = otColor,
                            relColor = relColor,
                            absColor = absColor,
                            offColor = offColor
                        )
                    }

                    item {
                        Text(
                            text = "Selected Day",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                    }

                    item {
                        val selectedLog = dutyByDay[selectedCalendarDay]
                        if (selectedLog != null) {
                            DsDutyDayLogCard(
                                log = selectedLog,
                                monthShort = monthShort,
                                isDark = isDark,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                titleColor = titleColor,
                                labelMuted = labelMuted
                            )
                        } else {
                            DsDutyEmptyCard(
                                text = "$selectedCalendarDay $monthShort साठी कोणतीही ड्युटी नोंद उपलब्ध नाही.",
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                labelMuted = labelMuted
                            )
                        }
                    }
                }
            }

            else -> {
                // Logs Tab: Compact vertically-balanced DS13 Rail + Full Date-wise Tinted Pill Log List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    item {
                        DsDutyLeftRailHero(
                            monthShort = monthShort,
                            yearShort = yearShort,
                            totalDuties = totalWorkedDuties,
                            regularCount = regularDutyCount,
                            otCount = otDutyCount,
                            relieverCount = relieverCount,
                            absentCount = absentCount,
                            regFrac = regFrac,
                            otFrac = otFrac,
                            relFrac = relFrac,
                            absFrac = absFrac,
                            compact = true,
                            isDark = isDark,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            labelMuted = labelMuted,
                            railBrush = railBrush,
                            regColor = regColor,
                            otColor = otColor,
                            relColor = relColor,
                            absColor = absColor
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Date-wise Details",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                            Text(
                                text = "${dutyLogs.size} नोंदी  •  $foodPageShort • $otPageShort",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentLink
                            )
                        }
                    }

                    if (dutyLogs.isEmpty()) {
                        item {
                            DsDutyEmptyCard(
                                text = "या महिन्यासाठी कोणतीही ड्युटी नोंद उपलब्ध नाही.",
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                labelMuted = labelMuted
                            )
                        }
                    } else {
                        items(dutyLogs.size) { index ->
                            DsDutyDayLogCard(
                                log = dutyLogs[index],
                                monthShort = monthShort,
                                isDark = isDark,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                titleColor = titleColor,
                                labelMuted = labelMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DsDutyLeftRailHero(
    monthShort: String,
    yearShort: String,
    totalDuties: Int,
    regularCount: Int,
    otCount: Int,
    relieverCount: Int,
    absentCount: Int,
    regFrac: Float,
    otFrac: Float,
    relFrac: Float,
    absFrac: Float,
    compact: Boolean,
    isDark: Boolean,
    cardBg: Color,
    cardBorder: Color,
    labelMuted: Color,
    railBrush: Brush,
    regColor: Color,
    otColor: Color,
    relColor: Color,
    absColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Column(
                modifier = Modifier
                    .width(if (compact) 70.dp else 76.dp)
                    .fillMaxHeight()
                    .background(railBrush)
                    .padding(vertical = if (compact) 10.dp else 12.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(monthShort, color = Color(0xFFFACC15), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                if (yearShort.isNotBlank()) {
                    Text(yearShort, color = Color.White.copy(alpha = 0.85f), fontSize = 9.5.sp)
                }
                Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                Text(
                    text = totalDuties.toString(),
                    color = Color.White,
                    fontSize = if (compact) 22.sp else 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 26.sp
                )
                Text("DUTIES", color = Color.White.copy(alpha = 0.82f), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = if (compact) 10.dp else 6.dp, vertical = if (compact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                if (compact) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple(regularCount.toString(), "Reg", regColor),
                            Triple(otCount.toString(), "OT", otColor),
                            Triple(relieverCount.toString(), "Rel", relColor),
                            Triple(absentCount.toString(), "Abs", absColor)
                        ).forEach { (num, lbl, clr) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(num, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = clr)
                                Text(lbl, fontSize = 10.5.sp, color = labelMuted, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DsDutyMiniRing(regularCount.toString(), "Regular", regFrac, regColor, isDark, labelMuted)
                        DsDutyMiniRing(otCount.toString(), "OT", otFrac, otColor, isDark, labelMuted)
                        DsDutyMiniRing(relieverCount.toString(), "Reliever", relFrac, relColor, isDark, labelMuted)
                        DsDutyMiniRing(absentCount.toString(), "Absent", absFrac, absColor, isDark, labelMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun DsDutyMiniRing(
    value: String,
    label: String,
    fraction: Float,
    color: Color,
    isDark: Boolean,
    labelMuted: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 5.5.dp.toPx()
                val pad = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = color.copy(alpha = if (isDark) 0.24f else 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                if (fraction > 0f) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = (360f * fraction).coerceIn(12f, 360f),
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
        Spacer(Modifier.height(5.dp))
        Text(label, fontSize = 10.5.sp, color = labelMuted, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun DsDutyDonutBreakdownCard(
    presentPercent: Int,
    totalCount: Int,
    regularCount: Int,
    otCount: Int,
    relieverCount: Int,
    absentCount: Int,
    regFrac: Float,
    otFrac: Float,
    relFrac: Float,
    absFrac: Float,
    regPct: Int,
    otPct: Int,
    relPct: Int,
    absPct: Int,
    isDark: Boolean,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    labelMuted: Color,
    dividerColor: Color,
    regColor: Color,
    otColor: Color,
    relColor: Color,
    absColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    if (totalCount == 0) {
                        drawArc(
                            color = dividerColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke)
                        )
                    } else {
                        val segs = listOf(
                            regFrac to regColor,
                            otFrac to otColor,
                            relFrac to relColor,
                            absFrac to absColor
                        ).filter { it.first > 0f }
                        val gap = if (segs.size > 1) 4f else 0f
                        var start = -90f
                        segs.forEach { (f, clr) ->
                            val rawSweep = 360f * f
                            val sweep = (rawSweep - gap).coerceAtLeast(3f)
                            drawArc(
                                color = clr,
                                startAngle = start + gap / 2f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            start += rawSweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$presentPercent%", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = titleColor)
                    Text("Present", fontSize = 9.5.sp, color = labelMuted)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(
                    Triple("Regular", "$regularCount ($regPct%)", regFrac to regColor),
                    Triple("OT Duty", "$otCount ($otPct%)", otFrac to otColor),
                    Triple("Reliever", "$relieverCount ($relPct%)", relFrac to relColor),
                    Triple("Absent", "$absentCount ($absPct%)", absFrac to absColor)
                ).forEach { (name, valTxt, pair) ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(pair.second))
                                Text(name, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = titleColor)
                            }
                            Text(valTxt, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = pair.second)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(pair.second.copy(alpha = if (isDark) 0.22f else 0.14f))
                        ) {
                            if (pair.first > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pair.first.coerceAtLeast(0.05f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pair.second)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DsDutyRosterGridCard(
    assignedShift: String,
    weeklyOff: String,
    foodPage: String,
    otPage: String,
    isDark: Boolean,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    labelMuted: Color,
    infoBlueBg: Color,
    infoSlateBg: Color,
    infoOrangeBg: Color,
    infoSkyBg: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "MONTHLY ROSTER & BILL PAGES",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = labelMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DsDutyRosterTile(
                    label = "Assigned Shift",
                    value = assignedShift,
                    bg = infoBlueBg,
                    fg = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
                    labelMuted = labelMuted,
                    modifier = Modifier.weight(1f)
                )
                DsDutyRosterTile(
                    label = "Weekly Off",
                    value = weeklyOff,
                    bg = infoSlateBg,
                    fg = titleColor,
                    labelMuted = labelMuted,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DsDutyRosterTile(
                    label = "Food Bill Page",
                    value = foodPage,
                    bg = infoOrangeBg,
                    fg = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
                    labelMuted = labelMuted,
                    modifier = Modifier.weight(1f)
                )
                DsDutyRosterTile(
                    label = "OT Bill Page",
                    value = otPage,
                    bg = infoSkyBg,
                    fg = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                    labelMuted = labelMuted,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DsDutyRosterTile(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    labelMuted: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 10.sp, color = labelMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DsDutyCalendarCard(
    yearMonth: YearMonth,
    displayMonthTitle: String,
    shiftMeta: String,
    dutyByDay: Map<Int, EmpDutyDayLog>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    isDark: Boolean,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    labelMuted: Color,
    dividerColor: Color,
    emptyTileBg: Color,
    regColor: Color,
    otColor: Color,
    relColor: Color,
    absColor: Color,
    offColor: Color,
) {
    val weekHeaders = listOf("S", "M", "T", "W", "T", "F", "S")
    val firstOffset = yearMonth.atDay(1).dayOfWeek.value % 7
    val totalDays = yearMonth.lengthOfMonth()
    val cells: List<Int?> = buildList {
        repeat(firstOffset) { add(null) }
        for (d in 1..totalDays) add(d)
        while (size % 7 != 0) add(null)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(displayMonthTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = titleColor)
                Text(shiftMeta, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = regColor)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders.forEach { w ->
                    Text(
                        text = w,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = labelMuted
                    )
                }
            }
            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val log = dutyByDay[day]
                            val cellColor = when {
                                log == null -> null
                                log.isAbsent -> absColor
                                log.otShifts.isNotEmpty() -> otColor
                                log.isReliever -> relColor
                                log.regularShifts.isNotEmpty() -> regColor
                                log.isWeeklyOff -> offColor
                                else -> null
                            }
                            val isSelected = day == selectedDay
                            val bg = when {
                                isSelected && cellColor != null -> cellColor
                                isSelected -> if (isDark) Color(0xFF1D4ED8) else Color(0xFF0B2545)
                                cellColor != null -> cellColor.copy(alpha = if (isDark) 0.24f else 0.16f)
                                else -> emptyTileBg
                            }
                            val fg = when {
                                isSelected -> Color.White
                                cellColor != null -> cellColor
                                else -> labelMuted
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(bg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                2.dp,
                                                if (isDark) Color.White else Color(0xFF0B2545),
                                                RoundedCornerShape(9.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onSelectDay(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected || cellColor != null) FontWeight.Bold else FontWeight.Medium,
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = dividerColor)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(
                    "Reg" to regColor,
                    "OT" to otColor,
                    "Rel" to relColor,
                    "Abs" to absColor,
                    "Off" to offColor
                ).forEach { (lbl, clr) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(clr))
                        Text(lbl, fontSize = 10.5.sp, color = labelMuted, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DsDutyDayLogCard(
    log: EmpDutyDayLog,
    monthShort: String,
    isDark: Boolean,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    labelMuted: Color,
) {
    val dateParts = normalizeEmpDigits(log.date).split("-")
    val dayText = dateParts.getOrNull(0)?.padStart(2, '0') ?: log.date
    val yearText = dateParts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: ""
    val rawDay = log.dayOfWeek.trim()
    val dayShort = when {
        rawDay.contains("सोम") || rawDay.equals("Monday", ignoreCase = true) || rawDay.contains("Mon", ignoreCase = true) -> "सोम"
        rawDay.contains("मंगळ") || rawDay.equals("Tuesday", ignoreCase = true) || rawDay.contains("Tue", ignoreCase = true) -> "मंगळ"
        rawDay.contains("बुध") || rawDay.equals("Wednesday", ignoreCase = true) || rawDay.contains("Wed", ignoreCase = true) -> "बुध"
        rawDay.contains("गुरु") || rawDay.equals("Thursday", ignoreCase = true) || rawDay.contains("Thu", ignoreCase = true) -> "गुरु"
        rawDay.contains("शुक्र") || rawDay.equals("Friday", ignoreCase = true) || rawDay.contains("Fri", ignoreCase = true) -> "शुक्र"
        rawDay.contains("शनि") || rawDay.equals("Saturday", ignoreCase = true) || rawDay.contains("Sat", ignoreCase = true) -> "शनि"
        rawDay.contains("रवि") || rawDay.equals("Sunday", ignoreCase = true) || rawDay.contains("Sun", ignoreCase = true) -> "रवि"
        else -> rawDay.ifBlank { "-" }
    }

    val regColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val otColor = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val relColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val absColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val offColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val dividerColor = if (isDark) Color(0xFF223049) else Color(0xFFE8EEF5)

    val shiftRows = buildList<Triple<String, String, Color>> {
        log.regularShifts.forEach { shift ->
            val label = when {
                shift.contains("1") -> "☀️ 1st Shift"
                shift.contains("2") -> "🌤️ 2nd Shift"
                shift.contains("3") -> "🌙 3rd Shift"
                else -> "☀️ $shift"
            }
            add(Triple(label, "Regular Duty", regColor))
        }
        log.otShifts.forEach { ot ->
            val label = when {
                ot.contains("1") -> "☀️ 1st Shift"
                ot.contains("2") -> "🌤️ 2nd Shift"
                ot.contains("3") -> "🌙 3rd Shift"
                ot.contains("Reliever", ignoreCase = true) -> "🔄 Reliever"
                else -> "⏱️ $ot"
            }
            add(Triple(label, "OT Duty", otColor))
        }
        if (log.isReliever) {
            add(Triple("🔄 Reliever", "Reliever Duty", relColor))
        }
        if (log.isAbsent) {
            add(Triple("⚠️ Attendance", "Absent / Leave", absColor))
        }
        if (log.isWeeklyOff && isEmpty()) {
            add(Triple("🗓️ Weekly Off", "साप्ताहिक सुट्टी", offColor))
        }
        if (isEmpty()) {
            add(Triple("🗓️ Weekly Off", "साप्ताहिक सुट्टी", offColor))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Exact All Records Navy + Orange Date Badge
            Column(
                modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1B365D))
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = dayText,
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = monthShort,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 12.sp
                        )
                        if (yearText.isNotBlank()) {
                            Text(
                                text = yearText,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFF8C00))
                        .padding(horizontal = 4.dp, vertical = 3.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayShort,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                shiftRows.forEachIndexed { idx, (shiftPrefix, statusLabel, accent) ->
                    if (idx > 0) {
                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = shiftPrefix,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = if (isDark) 0.22f else 0.14f)
                        ) {
                            Text(
                                text = statusLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DsDutyEmptyCard(
    text: String,
    cardBg: Color,
    cardBorder: Color,
    labelMuted: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Text(
            text = text,
            fontSize = 13.5.sp,
            color = labelMuted,
            modifier = Modifier.padding(18.dp)
        )
    }
}

@Composable
private fun DutyStatusChip(
    text: String,
    textColor: Color,
    bgColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun parseEmpSortDate(dateStr: String): Int {
    return try {
        val parts = normalizeEmpDigits(dateStr).split("-")
        val day = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val year = parts.getOrNull(2)?.toIntOrNull() ?: 0
        (year * 10000) + (month * 100) + day
    } catch (_: Exception) {
        0
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    iconBg: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EmpStatBox(
    count: Int,
    label: String,
    icon: ImageVector,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = color
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

@Composable
fun EmployeePhotoOptionsDialog(
    hasExistingPhoto: Boolean,
    accentBlue: Color,
    avatarBlue: Color,
    onDismiss: () -> Unit,
    onRemovePhoto: () -> Unit,
    onTakeCamera: () -> Unit,
    onChooseGallery: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val removeRed = if (isDark) Color(0xFFF87171) else Color(0xFFD32F2F)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Profile Photo Options",
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasExistingPhoto) {
                    OutlinedButton(
                        onClick = {
                            AppHaptics.trigger(context)
                            onRemovePhoto()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = removeRed
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = removeRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Remove Profile Picture",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = removeRed
                        )
                    }
                }

                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        onTakeCamera()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = avatarBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Take Selfie / Camera",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        onChooseGallery()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = avatarBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Choose from Gallery",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                AppHaptics.trigger(context)
                onDismiss()
            }) {
                Text(
                    text = "Cancel",
                    color = accentBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun EmpBentoToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String,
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = borderStroke,
        shadowElevation = if (isOn) 1.5.dp else 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(35.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isOn) accentColor else labelMuted.copy(alpha = 0.75f),
                    letterSpacing = 0.4.sp
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = labelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_tmp")
    if (!dir.exists()) dir.mkdirs()
    dir.listFiles()?.forEach { it.delete() }
    val file = File(dir, "profile_capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun employeePhotoFile(context: Context, employeeId: String): File {
    val dir = File(context.filesDir, "emp_photos")
    if (!dir.exists()) dir.mkdirs()
    return File(dir, "emp_${employeeId}.jpg")
}

fun loadEmployeePhotoBitmap(context: Context, employeeId: String): ImageBitmap? {
    return try {
        val file = employeePhotoFile(context, employeeId)
        if (!file.exists()) return null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

fun decodeEmployeePhotoBitmapFromUri(context: Context, uri: Uri): ImageBitmap? {
    return try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val w = info.size.width
            val h = info.size.height
            val maxDim = 512
            if (w > maxDim || h > maxDim) {
                val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
                decoder.setTargetSize(
                    (w * ratio).toInt().coerceAtLeast(1),
                    (h * ratio).toInt().coerceAtLeast(1)
                )
            }
        }
        decoded.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

fun saveEmployeePhotoFromUri(context: Context, employeeId: String, uri: Uri): ImageBitmap? {
    return try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val w = info.size.width
            val h = info.size.height
            val maxDim = 512
            if (w > maxDim || h > maxDim) {
                val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
                decoder.setTargetSize(
                    (w * ratio).toInt().coerceAtLeast(1),
                    (h * ratio).toInt().coerceAtLeast(1)
                )
            }
        }
        val outFile = employeePhotoFile(context, employeeId)
        FileOutputStream(outFile).use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
            out.flush()
        }
        FirestoreSyncManager.pushEmployeePhoto(employeeId, outFile)
        decoded.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

fun deleteEmployeePhoto(context: Context, employeeId: String) {
    try {
        val file = employeePhotoFile(context, employeeId)
        if (file.exists()) file.delete()
        FirestoreSyncManager.deleteEmployeePhoto(employeeId)
    } catch (_: Exception) {
    }
}

private fun isEmpOtEntry(value: String): Boolean {
    val trimmed = value.trim()
    return trimmed.contains("(OT)", ignoreCase = true) ||
        trimmed.contains("(OFF OT)", ignoreCase = true) ||
        trimmed.endsWith(" OT", ignoreCase = true)
}

private fun matchesEmpName(rawEntry: String, employeeName: String): Boolean {
    return EmployeeNameMapper.matchesRawEntry(rawEntry, employeeName)
}

private fun normalizeEmpDigits(input: String): String {
    val devanagariDigits = "०१२३४५६७८९"
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val idx = devanagariDigits.indexOf(ch)
        if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
    }
    return sb.toString()
}

private fun parseEmpMonthOption(dateStr: String): EmpMonthOption {
    return try {
        val normalized = normalizeEmpDigits(dateStr)
        val parts = normalized.split("-")
        val monthNum = (parts.getOrNull(1)?.toIntOrNull() ?: 11).coerceIn(1, 12)
        val yearNum = parts.getOrNull(2)?.toIntOrNull() ?: 2026
        val engMonth = when (monthNum) {
            1 -> "JANUARY"
            2 -> "FEBRUARY"
            3 -> "MARCH"
            4 -> "APRIL"
            5 -> "MAY"
            6 -> "JUNE"
            7 -> "JULY"
            8 -> "AUGUST"
            9 -> "SEPTEMBER"
            10 -> "OCTOBER"
            11 -> "NOVEMBER"
            12 -> "DECEMBER"
            else -> "NOVEMBER"
        }
        val shortMonth = engMonth.take(3)
        val monthKey = String.format(Locale.US, "%02d-%04d", monthNum, yearNum)
        EmpMonthOption(
            sortKey = (yearNum * 100) + monthNum,
            monthKey = monthKey,
            displayTitle = "$engMonth $yearNum",
            shortTitle = "$shortMonth $yearNum"
        )
    } catch (_: Exception) {
        EmpMonthOption(202611, "11-2026", "NOVEMBER 2026", "NOV 2026")
    }
}
