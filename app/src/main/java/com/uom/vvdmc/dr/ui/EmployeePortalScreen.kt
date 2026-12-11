@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.ui

import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.filled.CalendarMonth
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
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
    val topBarBg = if (isDark) Color(0xFF172638) else Color(0xFFE5EFFD)
    val topBarText = if (isDark) Color.White else Color(0xFF0F2942)
    val accentBlue = if (isDark) Color(0xFF64B5F6) else Color(0xFF1565C0)
    val avatarBlue = if (isDark) Color(0xFF0288D1) else Color(0xFF1976D2)
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5A6778)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else Color(0xFFE3EAF3)
    val warnOrange = if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
    val logoutBg = if (isDark) Color(0xFF3A1A1C) else Color(0xFFFCE8E8)
    val logoutText = if (isDark) Color(0xFFF87171) else Color(0xFFB91C1C)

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Soft Ice-Blue Top Header Bar (matching reference design)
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
                text = "User Profile & Preferences",
                color = topBarText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Clean Open Profile Header Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clickable {
                                AppHaptics.trigger(context)
                                showPhotoOptionsDialog = true
                            }
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = CircleShape,
                            color = avatarBlue,
                            shadowElevation = 3.dp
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
                                        color = Color.White,
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd),
                            shape = CircleShape,
                            color = avatarBlue,
                            border = BorderStroke(2.dp, pageBg),
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Change Photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = displayFullName,
                            fontSize = 18.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "VVDMC Security Staff",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = labelMuted
                        )
                        Text(
                            text = "Employee ID: $empNoDisplay",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentBlue
                        )
                        Text(
                            text = "Mobile: ${employee.mobile.ifBlank { "Not Set" }}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "Joining: ${employee.joiningDate.ifBlank { "Not Set" }} (${if (employee.isActive) "Active" else "Inactive"})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                        )
                        if (employee.bankName.isNotBlank()) {
                            Text(
                                text = "Bank Name: ${employee.bankName}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentBlue
                            )
                        }
                        if (employee.bankAccountNo.isNotBlank()) {
                            Text(
                                text = "Bank Account No: ${employee.bankAccountNo}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentBlue
                            )
                        }
                        if (employee.ifscCode.isNotBlank()) {
                            Text(
                                text = "IFSC Code: ${employee.ifscCode}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentBlue
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable {
                                AppHaptics.trigger(context)
                                openEditProfileDialog()
                            },
                        shape = CircleShape,
                        color = accentBlue.copy(alpha = 0.12f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profile",
                                tint = accentBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // 2. Section Heading
            item {
                Text(
                    text = "Application Preferences & Settings",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentBlue,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 3. Single Clean Preferences Card
            item {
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
                        // Row 0: Edit Profile Details
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppHaptics.trigger(context)
                                    openEditProfileDialog()
                                }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Edit Profile Details",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Update full name, employee no., mobile & joining date",
                                    fontSize = 12.5.sp,
                                    color = labelMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = accentBlue
                            )
                        }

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

                        // Row 1: Biometric Unlock Toggle
                        val isBiometricSupported = remember(context) { BiometricAuthHelper.isBiometricHardwareAvailable(context) }
                        var empBiometricEnabled by remember(employee.id) {
                            mutableStateOf(BiometricAuthHelper.isEmployeeBiometricEnabled(context, employee.id))
                        }

                        if (isBiometricSupported) {
                            HorizontalDivider(color = cardBorder.copy(alpha = 0.5f))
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
                                    checked = empBiometricEnabled,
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

                        // Row 2: Manage Account Password (Expandable)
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
                                    text = "Manage Account Password",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hasCustomPin) {
                                        "Personal password active — tap to change"
                                    } else {
                                        "Default password active — tap to set a personal password"
                                    },
                                    fontSize = 12.5.sp,
                                    color = if (hasCustomPin) labelMuted else warnOrange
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
                    }
                }
            }

            // 4. Log out of all devices Button
            item {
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
            }

            // 5. Soft Red Sign Out / Switch Account Button
            item {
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
    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF3F6FA)
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF64B5F6) else Color(0xFF1565C0)
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5A6778)
    val avatarBg = if (isDark) Color(0xFF1A324D) else Color(0xFFEDF4FF)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else Color(0xFFE3EAF3)
    val heroBrush = Brush.horizontalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF0B2545), Color(0xFF01579B))
        } else {
            listOf(Color(0xFF0F2942), Color(0xFF0288D1))
        }
    )

    val reportMonthOptions = remember(reports) {
        reports.map { parseEmpMonthOption(it.date) }
            .distinctBy { it.monthKey }
            .sortedByDescending { it.sortKey }
    }
    val monthOptions = remember(reportMonthOptions) {
        mergeDynamicAndReportMonthChoices(reportMonthOptions.map { it.monthKey })
    }
    val defaultMonthKey = remember(reportMonthOptions) {
        reportMonthOptions.firstOrNull()?.monthKey
            ?: LocalDate.now().format(DateTimeFormatter.ofPattern("MM-yyyy"))
    }

    var selectedMonthKey by rememberSaveable { mutableStateOf(defaultMonthKey) }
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
    val marathiDays = mapOf(
        "Monday" to "सोमवार (Monday)",
        "Tuesday" to "मंगळवार (Tuesday)",
        "Wednesday" to "बुधवार (Wednesday)",
        "Thursday" to "गुरुवार (Thursday)",
        "Friday" to "शुक्रवार (Friday)",
        "Saturday" to "शनिवार (Saturday)",
        "Sunday" to "रविवार (Sunday)"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Top Header Bar with Menu + Centered Title + Cloud Sync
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

        MonthSwitcherCard(
            selectedMonthKey = selectedMonthKey,
            monthOptions = monthOptions,
            onSelectMonthKey = { selectedMonthKey = it },
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Monthly Duty Hero Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroBrush)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedMonthOption.displayTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD54F),
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Total Duty Summary",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Reports Available for ${monthReports.size} ${if (monthReports.size == 1) "Day" else "Days"}",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = totalWorkedDuties.toString(),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD54F)
                                )
                                Text(
                                    text = "Total Duties",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // 2. 4 Stat Boxes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmpStatBox(
                            count = regularDutyCount,
                            label = "Regular Duties",
                            icon = Icons.Default.VerifiedUser,
                            color = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0277BD),
                            bgColor = if (isDark) Color(0xFF152A3F) else Color(0xFFEAF4FF),
                            modifier = Modifier.weight(1f)
                        )
                        EmpStatBox(
                            count = otDutyCount,
                            label = "OT Duties",
                            icon = Icons.Default.MoreTime,
                            color = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408),
                            bgColor = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF1DF),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmpStatBox(
                            count = relieverCount,
                            label = "Reliever Duties",
                            icon = Icons.Default.Refresh,
                            color = if (isDark) Color(0xFF81C784) else Color(0xFF237A32),
                            bgColor = if (isDark) Color(0xFF143320) else Color(0xFFEBF7EE),
                            modifier = Modifier.weight(1f)
                        )
                        EmpStatBox(
                            count = absentCount,
                            label = "Absent / Leave",
                            icon = Icons.Default.EventBusy,
                            color = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828),
                            bgColor = if (isDark) Color(0xFF3B1A1D) else Color(0xFFFFEBEE),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Assigned Monthly Duty Roster Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "MONTHLY ROSTER",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = labelMuted
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = avatarBg
                            ) {
                                Text(
                                    text = selectedMonthOption.displayTitle,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        ProfileInfoRow(
                            icon = Icons.Default.Schedule,
                            label = "Assigned Shift",
                            value = monthSetting?.defaultShift?.label ?: "Not Assigned",
                            accentColor = accentBlue,
                            iconBg = avatarBg
                        )
                        ProfileInfoRow(
                            icon = Icons.Default.Weekend,
                            label = "Weekly Off",
                            value = monthSetting?.weeklyOffDay?.let { marathiDays[it] ?: it } ?: "Not Set",
                            accentColor = accentBlue,
                            iconBg = avatarBg
                        )
                        if (monthSetting != null && (monthSetting.foodPageNo.isNotBlank() || monthSetting.otPageNo.isNotBlank())) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = avatarBg
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Food Bill Page", fontSize = 11.5.sp, color = labelMuted)
                                        Text(
                                            text = monthSetting.foodPageNo.ifBlank { "-" },
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentBlue
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = avatarBg
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("OT Bill Page", fontSize = 11.5.sp, color = labelMuted)
                                        Text(
                                            text = monthSetting.otPageNo.ifBlank { "-" },
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentBlue
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Date-wise Duty Log Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Date-wise Duty Details",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${dutyLogs.size} नोंदी",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = labelMuted
                    )
                }
            }

            if (dutyLogs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Text(
                            text = "या महिन्यासाठी कोणतीही ड्युटी नोंद उपलब्ध नाही.",
                            fontSize = 14.sp,
                            color = labelMuted,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(dutyLogs.size) { index ->
                    val log = dutyLogs[index]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = log.date,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = log.dayOfWeek,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = labelMuted
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                log.regularShifts.forEach { shift ->
                                    DutyStatusChip(
                                        text = shift,
                                        textColor = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0277BD),
                                        bgColor = if (isDark) Color(0xFF152A3F) else Color(0xFFEAF4FF)
                                    )
                                }
                                log.otShifts.forEach { ot ->
                                    DutyStatusChip(
                                        text = ot,
                                        textColor = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408),
                                        bgColor = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF1DF)
                                    )
                                }
                                if (log.isReliever) {
                                    DutyStatusChip(
                                        text = "Reliever",
                                        textColor = if (isDark) Color(0xFF81C784) else Color(0xFF237A32),
                                        bgColor = if (isDark) Color(0xFF143320) else Color(0xFFEBF7EE)
                                    )
                                }
                                if (log.isAbsent) {
                                    DutyStatusChip(
                                        text = "Absent",
                                        textColor = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828),
                                        bgColor = if (isDark) Color(0xFF3B1A1D) else Color(0xFFFFEBEE)
                                    )
                                }
                                if (log.isWeeklyOff && log.regularShifts.isEmpty() && log.otShifts.isEmpty() && !log.isReliever && !log.isAbsent) {
                                    DutyStatusChip(
                                        text = "Weekly Off",
                                        textColor = labelMuted,
                                        bgColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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
