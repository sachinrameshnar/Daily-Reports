package com.uom.vvdmc.dr.ui

import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.DutyShift
import com.uom.vvdmc.dr.model.EmployeeMonthSetting
import com.uom.vvdmc.dr.model.MonthlyDutySchedule
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.model.getMarathiDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun StaffMasterScreen(
    repository: StaffRepository,
    modifier: Modifier = Modifier,
    reports: List<DailyReport> = emptyList(),
    onOpenMenu: () -> Unit = {}
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    PagerSwipeHaptics(pagerState)
    val coroutineScope = rememberCoroutineScope()

    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val pageBgColor = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF3F6FA)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBgColor)
    ) {
        // Top Blue Header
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
                text = "Staff Master",
                color = Color.White,
                fontSize = 20.sp,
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

        PrimaryScrollableTabRow(
            selectedTabIndex = pagerState.currentPage.coerceIn(0, 3),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = accentBlue,
            edgePadding = 8.dp
        ) {
            Tab(
                selected = pagerState.currentPage == 0,
                onClick = {
                    AppHaptics.trigger(context)
                    coroutineScope.launch { pagerState.animateScrollToPage(0) }
                },
                text = {
                    Text(
                        text = "Employee Info",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = pagerState.currentPage == 1,
                onClick = {
                    AppHaptics.trigger(context)
                    coroutineScope.launch { pagerState.animateScrollToPage(1) }
                },
                text = {
                    Text(
                        text = "Monthly Duty Table",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = pagerState.currentPage == 2,
                onClick = {
                    AppHaptics.trigger(context)
                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                },
                text = {
                    Text(
                        text = "Leave Record",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = { Icon(Icons.Default.EventBusy, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = pagerState.currentPage == 3,
                onClick = {
                    AppHaptics.trigger(context)
                    coroutineScope.launch { pagerState.animateScrollToPage(3) }
                },
                text = {
                    Text(
                        text = "Holiday & Special Leave",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = { Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            when (page) {
                0 -> StaffMemberListSection(repository = repository)
                1 -> MonthlyScheduleTableSection(repository = repository)
                2 -> LeaveRecordSection(repository = repository, reports = reports)
                else -> PublicHolidaySpecialLeaveSection(repository = repository)
            }
        }
    }
}

// --- TAB 1: Staff Members List ---
@Composable
private fun StaffMemberListSection(
    repository: StaffRepository
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val authPrefs = remember { context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE) }
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    val settingsSyncVersion by FirestoreSyncManager.settingsSyncVersion.collectAsState()
    var localPinVersion by remember { mutableIntStateOf(0) }
    var membersList by remember { mutableStateOf(repository.getStaffMembers()) }

    LaunchedEffect(staffSyncVersion) {
        membersList = repository.getStaffMembers()
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var memberToEdit by remember { mutableStateOf<StaffMember?>(null) }
    var memberToDelete by remember { mutableStateOf<StaffMember?>(null) }

    var photoRefreshVersion by remember { mutableIntStateOf(0) }
    var empPhotosMap by remember { mutableStateOf<Map<String, ImageBitmap?>>(emptyMap()) }
    var photoTargetMember by remember { mutableStateOf<StaffMember?>(null) }
    var activePhotoEmployeeId by rememberSaveable { mutableStateOf<String?>(null) }
    var isPickingForNewMember by rememberSaveable { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var pendingNewMemberPhotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var pendingNewMemberPhotoBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var showNewMemberPhotoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(membersList, photoRefreshVersion, photosSyncVersion) {
        val loadedMap = withContext(Dispatchers.IO) {
            membersList.associate { member ->
                member.id to loadEmployeePhotoBitmap(context, member.id)
            }
        }
        empPhotosMap = loadedMap
    }

    val handleSelectedPhotoUri: (Uri) -> Unit = { uri ->
        if (isPickingForNewMember) {
            isPickingForNewMember = false
            coroutineScope.launch {
                val preview = withContext(Dispatchers.IO) {
                    decodeEmployeePhotoBitmapFromUri(context, uri)
                }
                if (preview != null) {
                    pendingNewMemberPhotoUri = uri
                    pendingNewMemberPhotoBitmap = preview
                } else {
                    Toast.makeText(context, "Failed to load photo.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            val targetId = activePhotoEmployeeId
            activePhotoEmployeeId = null
            if (!targetId.isNullOrBlank()) {
                coroutineScope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        saveEmployeePhotoFromUri(context, targetId, uri)
                    }
                    if (saved != null) {
                        photoRefreshVersion++
                        Toast.makeText(context, "Employee photo updated!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to save photo.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handleSelectedPhotoUri(uri)
        } else {
            isPickingForNewMember = false
            activePhotoEmployeeId = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (success && capturedUri != null) {
            handleSelectedPhotoUri(capturedUri)
        } else {
            isPickingForNewMember = false
            activePhotoEmployeeId = null
        }
    }

    var nameInput by remember { mutableStateOf("") }
    var employeeNoInput by remember { mutableStateOf("") }
    var mobileInput by remember { mutableStateOf("") }
    var joiningDateInput by remember { mutableStateOf("01-01-2024") }
    var bankNameInput by remember { mutableStateOf("") }
    var bankAccountNoInput by remember { mutableStateOf("") }
    var ifscCodeInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var originalPasswordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(true) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    fun defaultPasswordFor(member: StaffMember): String = when {
        member.mobile.isNotBlank() -> member.mobile.trim()
        member.employeeNo.isNotBlank() -> member.employeeNo.trim()
        else -> "1234"
    }

    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val activeGreenText = if (isDark) Color(0xFF81C784) else Color(0xFF15803D)
    val activeGreenBg = if (isDark) Color(0xFF143524) else Color(0xFFDCFCE7)
    val inactiveAmberText = if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
    val avatarBg = if (isDark) Color(0xFF17324A) else Color(0xFFE8F4FD)
    val deleteRed = if (isDark) Color(0xFFEF9A9A) else Color(0xFFD32F2F)
    val cardSurface = MaterialTheme.colorScheme.surface

    val activeCount = membersList.count { it.isActive }

    val openJoiningDatePicker: () -> Unit = {
        val cal = Calendar.getInstance()
        val parts = joiningDateInput.split("-")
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
                joiningDateInput = String.format(Locale.US, "%02d-%02d-%04d", dayOfMonth, month + 1, year)
            },
            y,
            m,
            d
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Section Header: Employee List + Active Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Employee List",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = activeGreenBg
            ) {
                Text(
                    text = "$activeCount Active",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeGreenText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Employee Cards List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            if (membersList.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No employees found",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(membersList, key = { it.id }) { member ->
                    val empNoDisplay = member.employeeNo.ifBlank { member.id.take(8) }
                    val mobileDisplay = member.mobile.ifBlank { "N/A" }
                    val savedCustomPin = remember(member.id, settingsSyncVersion, localPinVersion) {
                        authPrefs.getString("emp_pin_${member.id}", null)?.trim()?.takeIf { it.isNotBlank() }
                    }
                    val effectivePassword = savedCustomPin ?: defaultPasswordFor(member)
                    val isCustomPassword = savedCustomPin != null

                    var menuExpanded by remember { mutableStateOf(false) }

                    fun openEditDialog() {
                        memberToEdit = member
                        nameInput = EmployeeNameMapper.toEnglishDisplayName(member.fullName)
                        employeeNoInput = member.employeeNo
                        mobileInput = member.mobile
                        joiningDateInput = member.joiningDate
                        bankNameInput = member.bankName
                        bankAccountNoInput = member.bankAccountNo
                        ifscCodeInput = member.ifscCode
                        originalPasswordInput = effectivePassword
                        passwordInput = effectivePassword
                        passwordVisible = true
                        passwordError = null
                    }

                    val displayName = EmployeeNameMapper.toEnglishDisplayName(member.fullName)
                    val initials = remember(displayName) {
                        val words = displayName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
                        when {
                            words.size >= 2 -> "${words.first().first()}${words.last().first()}".uppercase()
                            words.size == 1 -> words.first().take(2).uppercase()
                            else -> ""
                        }
                    }
                    val dialDigits = remember(member.mobile) {
                        member.mobile.filter { it.isDigit() || it == '+' }
                    }
                    val canCall = dialDigits.any { it.isDigit() }
                    val empPhoto = empPhotosMap[member.id]
                    val railBrush = if (member.isActive) {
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
                    val railStatusBg = if (member.isActive) {
                        if (isDark) Color(0xFF15803D) else Color(0xFF16A34A)
                    } else {
                        if (isDark) Color(0xFFB45309) else Color(0xFFD97706)
                    }
                    val passBg = if (isCustomPassword) {
                        if (isDark) accentBlue.copy(alpha = 0.16f) else Color(0xFFEFF6FF)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                    val passBorder = if (isCustomPassword) {
                        if (isDark) accentBlue.copy(alpha = 0.45f) else Color(0xFF93C5FD)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                    val passFg = if (isCustomPassword) {
                        if (isDark) accentBlue else Color(0xFF1565C0)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val callBg = if (canCall) {
                        if (isDark) Color(0xFF143322) else Color(0xFFE7F8EE)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    }
                    val callBorder = if (canCall) {
                        if (isDark) Color(0xFF22C55E).copy(alpha = 0.45f) else Color(0xFF86EFAC)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                    val callFg = if (canCall) {
                        if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    }

                    // E8 — Left Portrait Banner Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                openEditDialog()
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            if (isDark) 0.7.dp else 1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.7f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            // Left Full-Height Portrait Rail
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

                                // Avatar circle (clickable to set/change photo)
                                Box(
                                    modifier = Modifier
                                        .padding(vertical = 8.dp)
                                        .size(46.dp)
                                        .clickable {
                                            AppHaptics.trigger(context)
                                            photoTargetMember = member
                                        }
                                ) {
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        shape = CircleShape,
                                        color = avatarBg,
                                        border = BorderStroke(2.dp, Color.White)
                                    ) {
                                        if (empPhoto != null) {
                                            Image(
                                                bitmap = empPhoto,
                                                contentDescription = member.fullName,
                                                contentScale = ContentScale.Crop,
                                                alignment = Alignment.TopCenter,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        } else if (initials.isNotEmpty()) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = initials,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (member.isActive) {
                                                        if (isDark) Color.White else Color(0xFF1D4ED8)
                                                    } else {
                                                        if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                                                    }
                                                )
                                            }
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Person,
                                                    contentDescription = null,
                                                    tint = if (member.isActive) accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .align(Alignment.BottomEnd),
                                        shape = CircleShape,
                                        color = Color(0xFF0288D1),
                                        border = BorderStroke(1.2.dp, Color.White)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CameraAlt,
                                                contentDescription = "Change Photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(8.dp)
                                            )
                                        }
                                    }
                                }

                                // Bottom ACTIVE / INACTIVE strip (clickable to toggle)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(railStatusBg)
                                        .clickable {
                                            AppHaptics.trigger(context)
                                            val updated = member.copy(isActive = !member.isActive)
                                            repository.updateStaffMember(updated)
                                            membersList = repository.getStaffMembers()
                                        }
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (member.isActive) "ACTIVE" else "INACTIVE",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        letterSpacing = 0.5.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Right Details Column
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayName,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (member.isActive) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    // 3-dot Menu
                                    Box {
                                        IconButton(
                                            onClick = {
                                                AppHaptics.trigger(context)
                                                menuExpanded = true
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "More Options",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Add / Change Photo") },
                                                leadingIcon = {
                                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = accentBlue)
                                                },
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    menuExpanded = false
                                                    photoTargetMember = member
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Edit") },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Edit, contentDescription = null, tint = accentBlue)
                                                },
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    menuExpanded = false
                                                    openEditDialog()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(if (member.isActive) "Mark Inactive" else "Mark Active")
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (member.isActive) Icons.Default.PauseCircle else Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = if (member.isActive) inactiveAmberText else activeGreenText
                                                    )
                                                },
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    menuExpanded = false
                                                    val updated = member.copy(isActive = !member.isActive)
                                                    repository.updateStaffMember(updated)
                                                    membersList = repository.getStaffMembers()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Delete", color = deleteRed) },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Delete, contentDescription = null, tint = deleteRed)
                                                },
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    menuExpanded = false
                                                    memberToDelete = member
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = mobileDisplay,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Joining: ${member.joiningDate.ifBlank { "N/A" }}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(7.dp),
                                        color = passBg,
                                        border = BorderStroke(0.7.dp, passBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = passFg,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Pass: $effectivePassword",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = passFg,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = callBg,
                                        border = BorderStroke(0.7.dp, callBorder),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .then(
                                                if (canCall) {
                                                    Modifier.clickable {
                                                        AppHaptics.trigger(context)
                                                        try {
                                                            val dialIntent = Intent(
                                                                Intent.ACTION_DIAL,
                                                                "tel:$dialDigits".toUri()
                                                            )
                                                            context.startActivity(dialIntent)
                                                        } catch (_: ActivityNotFoundException) {
                                                            Toast.makeText(
                                                                context,
                                                                "डायलर अ‍ॅप आढळले नाही",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = "Call $displayName",
                                                tint = callFg,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Call",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = callFg,
                                                maxLines = 1,
                                                softWrap = false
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

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Full-Width Pill CTA Button
        Button(
            onClick = {
                AppHaptics.trigger(context)
                nameInput = ""
                employeeNoInput = ""
                mobileInput = ""
                joiningDateInput = "01-01-2024"
                bankNameInput = ""
                bankAccountNoInput = ""
                ifscCodeInput = ""
                passwordInput = ""
                originalPasswordInput = ""
                passwordVisible = true
                passwordError = null
                pendingNewMemberPhotoUri = null
                pendingNewMemberPhotoBitmap = null
                showAddDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF0288D1),
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Add New Employee",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // Add Dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                pendingNewMemberPhotoUri = null
                pendingNewMemberPhotoBitmap = null
            },
            title = {
                Text(
                    text = "Add New Employee",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clickable {
                                    AppHaptics.trigger(context)
                                    showNewMemberPhotoDialog = true
                                }
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape,
                                color = avatarBg
                            ) {
                                if (pendingNewMemberPhotoBitmap != null) {
                                    Image(
                                        bitmap = pendingNewMemberPhotoBitmap!!,
                                        contentDescription = "Employee Photo",
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = null,
                                            tint = accentBlue,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd),
                                shape = CircleShape,
                                color = accentBlue,
                                border = BorderStroke(2.dp, cardSurface)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Select Photo",
                                        tint = if (isDark) Color(0xFF0B1929) else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (pendingNewMemberPhotoBitmap != null) "Change Photo" else "Add Photo (Optional)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentBlue
                        )
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = employeeNoInput,
                        onValueChange = { employeeNoInput = it },
                        label = { Text("Employee No.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mobileInput,
                        onValueChange = { mobileInput = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = joiningDateInput,
                        onValueChange = { joiningDateInput = it },
                        label = { Text("Joining Date (DD-MM-YYYY)") },
                        trailingIcon = {
                            IconButton(onClick = {
                                AppHaptics.trigger(context)
                                openJoiningDatePicker()
                            }) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = "Select Date", tint = accentBlue)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bankNameInput,
                        onValueChange = { bankNameInput = it },
                        label = { Text("Bank Name (बँकेचे नाव)") },
                        placeholder = { Text("उदा. State Bank of India") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bankAccountNoInput,
                        onValueChange = { bankAccountNoInput = it.filter { ch -> ch.isDigit() || ch.isLetter() } },
                        label = { Text("Bank Account No. (खाते क्रमांक)") },
                        placeholder = { Text("उदा. 10234567896") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ifscCodeInput,
                        onValueChange = { ifscCodeInput = it.uppercase(Locale.ROOT) },
                        label = { Text("IFSC Code (आयएफएससी कोड)") },
                        placeholder = { Text("उदा. SBIN0000300") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            passwordError = null
                        },
                        label = { Text("Login Password (Optional)") },
                        supportingText = {
                            Text("Leave blank to use Mobile Number as default password (min 4 characters)")
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = accentBlue)
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                AppHaptics.trigger(context)
                                passwordVisible = !passwordVisible
                            }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) "Hide Password" else "Show Password"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!passwordError.isNullOrBlank()) {
                        Text(
                            text = passwordError!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    AppHaptics.trigger(context)
                    val trimmedPass = passwordInput.trim()
                    if (trimmedPass.isNotEmpty() && trimmedPass.length < 4) {
                        passwordError = "Password must be at least 4 characters."
                        return@Button
                    }
                    if (nameInput.isNotBlank()) {
                        val newMember = StaffMember(
                            employeeNo = employeeNoInput.trim(),
                            fullName = nameInput.trim(),
                            mobile = mobileInput.trim(),
                            joiningDate = joiningDateInput.trim(),
                            bankName = bankNameInput.trim(),
                            bankAccountNo = bankAccountNoInput.trim(),
                            ifscCode = ifscCodeInput.trim(),
                            isActive = true
                        )
                        val draftUri = pendingNewMemberPhotoUri
                        FirestoreSyncManager.runWithSaveToast(context, "Employee Added") { onCloudResult ->
                            repository.addStaffMember(newMember, onCloudResult)
                        }
                        if (trimmedPass.isNotEmpty()) {
                            authPrefs.edit(commit = true) {
                                putString("emp_pin_${newMember.id}", trimmedPass)
                            }
                            FirestoreSyncManager.pushEmployeePin(newMember.id, trimmedPass)
                            localPinVersion++
                        }
                        membersList = repository.getStaffMembers()
                        pendingNewMemberPhotoUri = null
                        pendingNewMemberPhotoBitmap = null
                        passwordInput = ""
                        passwordError = null
                        showAddDialog = false
                        if (draftUri != null) {
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    saveEmployeePhotoFromUri(context, newMember.id, draftUri)
                                }
                                photoRefreshVersion++
                            }
                        }
                    }
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    showAddDialog = false
                    pendingNewMemberPhotoUri = null
                    pendingNewMemberPhotoBitmap = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Dialog
    memberToEdit?.let { oldMember ->
        val editPhoto = empPhotosMap[oldMember.id]
        AlertDialog(
            onDismissRequest = { memberToEdit = null },
            title = {
                Text(
                    text = "Update Employee Details",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clickable {
                                    AppHaptics.trigger(context)
                                    photoTargetMember = oldMember
                                }
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape,
                                color = avatarBg
                            ) {
                                if (editPhoto != null) {
                                    Image(
                                        bitmap = editPhoto,
                                        contentDescription = oldMember.fullName,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = null,
                                            tint = accentBlue,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd),
                                shape = CircleShape,
                                color = accentBlue,
                                border = BorderStroke(2.dp, cardSurface)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Change Photo",
                                        tint = if (isDark) Color(0xFF0B1929) else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (editPhoto != null) "Change / Remove Photo" else "Add Photo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentBlue
                        )
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = employeeNoInput,
                        onValueChange = { employeeNoInput = it },
                        label = { Text("Employee No.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mobileInput,
                        onValueChange = { mobileInput = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = joiningDateInput,
                        onValueChange = { joiningDateInput = it },
                        label = { Text("Joining Date (DD-MM-YYYY)") },
                        trailingIcon = {
                            IconButton(onClick = {
                                AppHaptics.trigger(context)
                                openJoiningDatePicker()
                            }) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = "Select Date", tint = accentBlue)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bankNameInput,
                        onValueChange = { bankNameInput = it },
                        label = { Text("Bank Name (बँकेचे नाव)") },
                        placeholder = { Text("उदा. State Bank of India") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bankAccountNoInput,
                        onValueChange = { bankAccountNoInput = it.filter { ch -> ch.isDigit() || ch.isLetter() } },
                        label = { Text("Bank Account No. (खाते क्रमांक)") },
                        placeholder = { Text("उदा. 10234567896") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ifscCodeInput,
                        onValueChange = { ifscCodeInput = it.uppercase(Locale.ROOT) },
                        label = { Text("IFSC Code (आयएफएससी कोड)") },
                        placeholder = { Text("उदा. SBIN0000300") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            passwordError = null
                        },
                        label = { Text("Login Password") },
                        supportingText = {
                            Text("Updating this also updates the employee's login password (min 4 characters)")
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = accentBlue)
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                AppHaptics.trigger(context)
                                passwordVisible = !passwordVisible
                            }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) "Hide Password" else "Show Password"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!passwordError.isNullOrBlank()) {
                        Text(
                            text = passwordError!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    AppHaptics.trigger(context)
                    val trimmedPass = passwordInput.trim()
                    val passChanged = trimmedPass != originalPasswordInput
                    if (passChanged && trimmedPass.length < 4) {
                        passwordError = "Password must be at least 4 characters."
                        return@Button
                    }
                    if (nameInput.isNotBlank()) {
                        val updated = oldMember.copy(
                            employeeNo = employeeNoInput.trim(),
                            fullName = nameInput.trim(),
                            mobile = mobileInput.trim(),
                            joiningDate = joiningDateInput.trim(),
                            bankName = bankNameInput.trim(),
                            bankAccountNo = bankAccountNoInput.trim(),
                            ifscCode = ifscCodeInput.trim()
                        )
                        FirestoreSyncManager.runWithSaveToast(
                            context,
                            if (passChanged) "Employee & Password Updated" else "Employee Updated"
                        ) { onCloudResult ->
                            repository.updateStaffMember(updated, onCloudResult)
                        }
                        if (passChanged) {
                            authPrefs.edit(commit = true) {
                                putString("emp_pin_${oldMember.id}", trimmedPass)
                            }
                            FirestoreSyncManager.pushEmployeePin(oldMember.id, trimmedPass)
                            localPinVersion++
                        }
                        membersList = repository.getStaffMembers()
                        memberToEdit = null
                        passwordError = null
                    }
                }) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    memberToEdit = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    memberToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { memberToDelete = null },
            title = {
                Text(
                    text = "Delete Employee?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = { Text("${EmployeeNameMapper.toEnglishDisplayName(target.fullName)}'s details will be permanently removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        FirestoreSyncManager.runWithSaveToast(context, "Employee Deleted") { onCloudResult ->
                            repository.deleteStaffMember(target.id, onCloudResult)
                        }
                        deleteEmployeePhoto(context, target.id)
                        photoRefreshVersion++
                        membersList = repository.getStaffMembers()
                        memberToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = deleteRed, contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    memberToDelete = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Photo Options Dialog for existing employee
    photoTargetMember?.let { target ->
        val hasPhoto = empPhotosMap[target.id] != null
        val dialogBlue = if (isDark) Color(0xFF0288D1) else Color(0xFF1976D2)
        EmployeePhotoOptionsDialog(
            hasExistingPhoto = hasPhoto,
            accentBlue = accentBlue,
            avatarBlue = dialogBlue,
            onDismiss = { photoTargetMember = null },
            onRemovePhoto = {
                photoTargetMember = null
                deleteEmployeePhoto(context, target.id)
                photoRefreshVersion++
                Toast.makeText(context, "Photo removed.", Toast.LENGTH_SHORT).show()
            },
            onTakeCamera = {
                photoTargetMember = null
                try {
                    val uri = createTempCameraUri(context)
                    pendingCameraUri = uri
                    isPickingForNewMember = false
                    activePhotoEmployeeId = target.id
                    cameraLauncher.launch(uri)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Camera app is not available.", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(context, "Failed to open camera.", Toast.LENGTH_SHORT).show()
                }
            },
            onChooseGallery = {
                photoTargetMember = null
                isPickingForNewMember = false
                activePhotoEmployeeId = target.id
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }

    // Photo Options Dialog while adding new employee
    if (showNewMemberPhotoDialog) {
        val dialogBlue = if (isDark) Color(0xFF0288D1) else Color(0xFF1976D2)
        EmployeePhotoOptionsDialog(
            hasExistingPhoto = pendingNewMemberPhotoBitmap != null,
            accentBlue = accentBlue,
            avatarBlue = dialogBlue,
            onDismiss = { showNewMemberPhotoDialog = false },
            onRemovePhoto = {
                showNewMemberPhotoDialog = false
                pendingNewMemberPhotoUri = null
                pendingNewMemberPhotoBitmap = null
            },
            onTakeCamera = {
                showNewMemberPhotoDialog = false
                try {
                    val uri = createTempCameraUri(context)
                    pendingCameraUri = uri
                    isPickingForNewMember = true
                    activePhotoEmployeeId = null
                    cameraLauncher.launch(uri)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Camera app is not available.", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(context, "Failed to open camera.", Toast.LENGTH_SHORT).show()
                }
            },
            onChooseGallery = {
                showNewMemberPhotoDialog = false
                isPickingForNewMember = true
                activePhotoEmployeeId = null
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }
}

// --- TAB 2: Monthly Schedule Table ---
internal data class MonthChoice(
    val key: String,
    val label: String
)

@Composable
internal fun MonthSwitcherCard(
    selectedMonthKey: String,
    monthOptions: List<MonthChoice>,
    onSelectMonthKey: (String) -> Unit,
    modifier: Modifier = Modifier,
    includeAllOption: Boolean = false,
    allOptionKey: String = "ALL",
    allOptionLabel: String = "All Months",
    fallbackStepMonthKey: String = "",
    restrictToMonthOptions: Boolean = false
) {
    val context = LocalContext.current
    var expandedMonthMenu by remember { mutableStateOf(false) }
    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else Color(0xFFE2EAF4)
    val heroBrush = Brush.horizontalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF0B2545), Color(0xFF01579B))
        } else {
            listOf(Color(0xFF0F2942), Color(0xFF0288D1))
        }
    )
    val selectedMonthLabel = if (includeAllOption && selectedMonthKey == allOptionKey) {
        allOptionLabel
    } else {
        monthOptions.find { it.key == selectedMonthKey }?.label ?: formatMonthDisplay(selectedMonthKey)
    }

    val orderedOptionKeys = remember(monthOptions) { monthOptions.map { it.key } }
    val currentOptionIdx = orderedOptionKeys.indexOf(selectedMonthKey)
    val isAllSelectedNow = includeAllOption && selectedMonthKey == allOptionKey
    val canStepPrev = if (!restrictToMonthOptions) {
        true
    } else if (isAllSelectedNow) {
        orderedOptionKeys.isNotEmpty()
    } else {
        currentOptionIdx > 0
    }
    val canStepNext = if (!restrictToMonthOptions) {
        true
    } else if (isAllSelectedNow) {
        false
    } else {
        currentOptionIdx >= 0 && currentOptionIdx < orderedOptionKeys.lastIndex
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canStepPrev) {
                        AppHaptics.trigger(context)
                        if (restrictToMonthOptions) {
                            val targetKey = if (isAllSelectedNow) {
                                orderedOptionKeys.lastOrNull()
                            } else {
                                orderedOptionKeys.getOrNull(currentOptionIdx - 1)
                            }
                            if (!targetKey.isNullOrBlank()) {
                                onSelectMonthKey(targetKey)
                            }
                        } else {
                            val baseKey = if (isAllSelectedNow) {
                                fallbackStepMonthKey.ifBlank { SimpleDateFormat("MM-yyyy", Locale.US).format(Date()) }
                            } else {
                                selectedMonthKey
                            }
                            onSelectMonthKey(getPreviousMonthKey(baseKey))
                        }
                    },
                shape = CircleShape,
                color = Color.White.copy(alpha = if (canStepPrev) 0.18f else 0.08f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous Month",
                        tint = Color.White.copy(alpha = if (canStepPrev) 1f else 0.35f)
                    )
                }
            }

            Box {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            AppHaptics.trigger(context)
                            expandedMonthMenu = true
                        },
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = selectedMonthLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = expandedMonthMenu,
                    onDismissRequest = { expandedMonthMenu = false }
                ) {
                    if (includeAllOption && (!restrictToMonthOptions || monthOptions.size > 1)) {
                        val isAllSelected = selectedMonthKey == allOptionKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = allOptionLabel,
                                    fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isAllSelected) accentBlue else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = {
                                if (isAllSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                AppHaptics.trigger(context)
                                onSelectMonthKey(allOptionKey)
                                expandedMonthMenu = false
                            }
                        )
                    }
                    monthOptions.forEach { option ->
                        val isSelected = option.key == selectedMonthKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accentBlue else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                AppHaptics.trigger(context)
                                onSelectMonthKey(option.key)
                                expandedMonthMenu = false
                            }
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canStepNext) {
                        AppHaptics.trigger(context)
                        if (restrictToMonthOptions) {
                            val targetKey = orderedOptionKeys.getOrNull(currentOptionIdx + 1)
                            if (!targetKey.isNullOrBlank()) {
                                onSelectMonthKey(targetKey)
                            }
                        } else {
                            val baseKey = if (isAllSelectedNow) {
                                fallbackStepMonthKey.ifBlank { SimpleDateFormat("MM-yyyy", Locale.US).format(Date()) }
                            } else {
                                selectedMonthKey
                            }
                            onSelectMonthKey(getNextMonthKey(baseKey))
                        }
                    },
                shape = CircleShape,
                color = Color.White.copy(alpha = if (canStepNext) 0.18f else 0.08f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next Month",
                        tint = Color.White.copy(alpha = if (canStepNext) 1f else 0.35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyScheduleTableSection(repository: StaffRepository) {
    val context = LocalContext.current
    val schedulesSyncVersion by FirestoreSyncManager.schedulesSyncVersion.collectAsState()
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    val monthOptions = remember { buildDynamicMonthChoices() }
    val currentMonthKey = remember {
        SimpleDateFormat("MM-yyyy", Locale.US).format(Date())
    }
    var selectedMonthKey by remember { mutableStateOf(currentMonthKey) }
    var isTableView by rememberSaveable { mutableStateOf(false) }
    var pageEditTargetIndex by remember { mutableStateOf<Int?>(null) }

    var currentSchedule by remember(selectedMonthKey, schedulesSyncVersion) {
        mutableStateOf(repository.getMonthlySchedule(selectedMonthKey))
    }

    val settingsList = remember { mutableStateListOf<EmployeeMonthSetting>() }

    fun syncFromSchedule(schedule: MonthlyDutySchedule) {
        settingsList.clear()
        settingsList.addAll(schedule.settings)
    }

    remember(currentSchedule) {
        syncFromSchedule(currentSchedule)
        true
    }

    val allStaffMembers = remember(currentSchedule, staffSyncVersion) { repository.getStaffMembers() }
    val staffById = remember(allStaffMembers) { allStaffMembers.associateBy { it.id } }
    var empPhotosMap by remember { mutableStateOf<Map<String, ImageBitmap?>>(emptyMap()) }
    LaunchedEffect(allStaffMembers, photosSyncVersion) {
        val loaded = withContext(Dispatchers.IO) {
            allStaffMembers.associate { it.id to loadEmployeePhotoBitmap(context, it.id) }
        }
        empPhotosMap = loaded
    }

    val missingActiveStaff = remember(allStaffMembers, settingsList.size, currentSchedule) {
        allStaffMembers.filter { member ->
            member.isActive && settingsList.none {
                it.employeeId == member.id || EmployeeNameMapper.matchesSamePerson(it.employeeName, member.fullName)
            }
        }
    }

    val hasUnsavedChanges = settingsList.toList() != currentSchedule.settings

    val marathiDays = remember {
        listOf(
            "Monday" to "सोमवार",
            "Tuesday" to "मंगळवार",
            "Wednesday" to "बुधवार",
            "Thursday" to "गुरुवार",
            "Friday" to "शुक्रवार",
            "Saturday" to "शनिवार",
            "Sunday" to "रविवार"
        )
    }
    val marathiShortDays = remember {
        mapOf(
            "Monday" to "सोम",
            "Tuesday" to "मंगळ",
            "Wednesday" to "बुध",
            "Thursday" to "गुरु",
            "Friday" to "शुक्र",
            "Saturday" to "शनि",
            "Sunday" to "रवि"
        )
    }

    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val accentOrange = if (isDark) Color(0xFFFFB74D) else Color(0xFFD97706)
    val offChipBg = if (isDark) Color(0xFF3A2810) else Color(0xFFFFF4E5)
    val avatarBg = if (isDark) Color(0xFF17324A) else Color(0xFFE8F4FD)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else Color(0xFFE2EAF4)
    val tableHeaderBg = if (isDark) Color(0xFF152A3F) else Color(0xFFEAF4FF)
    val altRowBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f) else Color(0xFFF8FBFF)

    val indexedSettings = settingsList.mapIndexed { index, setting -> index to setting }
    val assignableShifts = remember { listOf(DutyShift.FIRST, DutyShift.SECOND, DutyShift.THIRD) }

    fun saveCurrentSchedule() {
        val updatedSchedule = MonthlyDutySchedule(selectedMonthKey, settingsList.toList())
        currentSchedule = updatedSchedule
        FirestoreSyncManager.runWithSaveToast(context, "Monthly Duty Schedule Saved") { onCloudResult ->
            repository.saveMonthlySchedule(updatedSchedule, onCloudResult)
        }
    }

    @Composable
    fun shiftColors(shift: DutyShift): Pair<Color, Color> = when (shift) {
        DutyShift.FIRST -> if (isDark) Color(0xFF4FC3F7) to Color(0xFF152A3F) else Color(0xFF0277BD) to Color(0xFFEAF4FF)
        DutyShift.SECOND -> if (isDark) Color(0xFF4DB6AC) to Color(0xFF123430) else Color(0xFF00796B) to Color(0xFFE0F2F1)
        DutyShift.THIRD -> if (isDark) Color(0xFFB39DDB) to Color(0xFF281F3D) else Color(0xFF5E35B1) to Color(0xFFEDE7F6)
        DutyShift.RELIEVER -> if (isDark) Color(0xFF81C784) to Color(0xFF143320) else Color(0xFF2E7D32) to Color(0xFFE8F5E9)
        DutyShift.OFF, DutyShift.LEAVE -> if (isDark) Color(0xFFEF9A9A) to Color(0xFF3B1A1D) else Color(0xFFC62828) to Color(0xFFFFEBEE)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Hero Month Selector Card
        MonthSwitcherCard(
            selectedMonthKey = selectedMonthKey,
            monthOptions = monthOptions,
            onSelectMonthKey = { selectedMonthKey = it }
        )

        // 2. Roster Header + Missing Staff Chip + Card/Table Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Duty List (${settingsList.size})",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (missingActiveStaff.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                AppHaptics.trigger(context)
                                missingActiveStaff.forEach { member ->
                                    settingsList.add(
                                        EmployeeMonthSetting(
                                            employeeId = member.id,
                                            employeeName = member.fullName,
                                            weeklyOffDay = "Monday",
                                            defaultShift = DutyShift.FIRST
                                        )
                                    )
                                }
                                Toast.makeText(
                                    context,
                                    "${missingActiveStaff.size} नवीन कर्मचारी यादीत जोडले!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                        shape = RoundedCornerShape(50),
                        color = accentBlue.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "+ ${missingActiveStaff.size} New",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentBlue
                            )
                        }
                    }
                }

                // Segmented Cards vs Table Toggle
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    AppHaptics.trigger(context)
                                    isTableView = false
                                },
                            shape = RoundedCornerShape(50),
                            color = if (!isTableView) accentBlue else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ViewAgenda,
                                    contentDescription = "Cards",
                                    tint = if (!isTableView) {
                                        if (isDark) Color(0xFF0B1929) else Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Cards",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isTableView) {
                                        if (isDark) Color(0xFF0B1929) else Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    AppHaptics.trigger(context)
                                    isTableView = true
                                },
                            shape = RoundedCornerShape(50),
                            color = if (isTableView) accentBlue else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TableChart,
                                    contentDescription = "Table",
                                    tint = if (isTableView) {
                                        if (isDark) Color(0xFF0B1929) else Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Table",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTableView) {
                                        if (isDark) Color(0xFF0B1929) else Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Roster Content (Card View or Compact Interactive Table View)
        if (settingsList.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "कोणताही कर्मचारी जोडलेला नाही.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (isTableView) {
            // --- COMPACT INTERACTIVE TABLE VIEW ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Table Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tableHeaderBg)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "क्र.",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            modifier = Modifier.width(26.dp)
                        )
                        Text(
                            text = "कर्मचारी",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            modifier = Modifier.weight(1.35f)
                        )
                        Text(
                            text = "पाळी",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(86.dp)
                        )
                        Text(
                            text = "सुट्टी",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(52.dp)
                        )
                        Text(
                            text = "पान (F/O)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(56.dp)
                        )
                    }
                    HorizontalDivider(color = cardBorder)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 10.dp)
                    ) {
                        items(
                            items = indexedSettings,
                            key = { (_, setting) -> "tbl_${setting.employeeId}_${setting.employeeName}" }
                        ) { (idx, setting) ->
                            val (shiftColor, shiftBg) = shiftColors(setting.defaultShift)
                            val shortOff = marathiShortDays[setting.weeklyOffDay] ?: setting.weeklyOffDay.take(3)
                            val empNo = staffById[setting.employeeId]?.employeeNo.orEmpty()

                            var shiftMenuOpen by remember { mutableStateOf(false) }
                            var offMenuOpen by remember { mutableStateOf(false) }

                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (idx % 2 == 1) altRowBg else Color.Transparent)
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(26.dp)
                                    )

                                    Column(
                                        modifier = Modifier
                                            .weight(1.35f)
                                            .padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = EmployeeNameMapper.toEnglishDisplayName(setting.employeeName),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (empNo.isNotBlank()) {
                                            Text(
                                                text = empNo,
                                                fontSize = 10.sp,
                                                color = accentBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Tappable Shift Badge
                                    Box(
                                        modifier = Modifier.width(86.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    AppHaptics.trigger(context)
                                                    shiftMenuOpen = true
                                                },
                                            shape = RoundedCornerShape(50),
                                            color = shiftBg,
                                            border = BorderStroke(0.8.dp, shiftColor.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = setting.defaultShift.code,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = shiftColor,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = shiftMenuOpen,
                                            onDismissRequest = { shiftMenuOpen = false }
                                        ) {
                                            assignableShifts.forEach { shift ->
                                                DropdownMenuItem(
                                                    text = { Text(shift.label) },
                                                    trailingIcon = {
                                                        if (setting.defaultShift == shift) {
                                                            Icon(Icons.Default.Check, contentDescription = null, tint = shiftColor)
                                                        }
                                                    },
                                                    onClick = {
                                                        AppHaptics.trigger(context)
                                                        settingsList[idx] = setting.copy(defaultShift = shift)
                                                        shiftMenuOpen = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Tappable Off Day Badge
                                    Box(
                                        modifier = Modifier.width(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    AppHaptics.trigger(context)
                                                    offMenuOpen = true
                                                },
                                            shape = RoundedCornerShape(50),
                                            color = offChipBg,
                                            border = BorderStroke(0.8.dp, accentOrange.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = shortOff,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accentOrange,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = offMenuOpen,
                                            onDismissRequest = { offMenuOpen = false }
                                        ) {
                                            marathiDays.forEach { (engDay, marDay) ->
                                                DropdownMenuItem(
                                                    text = { Text(marDay) },
                                                    trailingIcon = {
                                                        if (setting.weeklyOffDay.equals(engDay, ignoreCase = true)) {
                                                            Icon(Icons.Default.Check, contentDescription = null, tint = accentOrange)
                                                        }
                                                    },
                                                    onClick = {
                                                        AppHaptics.trigger(context)
                                                        settingsList[idx] = setting.copy(weeklyOffDay = engDay)
                                                        offMenuOpen = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Tappable Page No / Overrides Pill
                                    Box(
                                        modifier = Modifier.width(56.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        val pageText = if (setting.foodPageNo.isBlank() && setting.otPageNo.isBlank()) {
                                            "+ Page"
                                        } else {
                                            "${setting.foodPageNo.ifBlank { "-" }}/${setting.otPageNo.ifBlank { "-" }}"
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    AppHaptics.trigger(context)
                                                    pageEditTargetIndex = idx
                                                },
                                            shape = RoundedCornerShape(8.dp),
                                            color = avatarBg
                                        ) {
                                            Text(
                                                text = pageText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accentBlue,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.6.dp, color = cardBorder.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        } else {
            // --- CARD VIEW ---
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                items(
                    items = indexedSettings,
                    key = { (_, setting) -> "${setting.employeeId}_${setting.employeeName}" }
                ) { (idx, setting) ->
                    val empNo = staffById[setting.employeeId]?.employeeNo.orEmpty()
                    val empPhoto = empPhotosMap[setting.employeeId]
                    val displayName = EmployeeNameMapper.toEnglishDisplayName(setting.employeeName)
                    val initials = remember(displayName) {
                        val words = displayName.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
                        when {
                            words.size >= 2 -> "${words.first().first()}${words.last().first()}".uppercase()
                            words.size == 1 -> words.first().take(2).uppercase()
                            else -> ""
                        }
                    }
                    val (fallbackColor, fallbackBg) = shiftColors(setting.defaultShift)
                    val d1ShiftColor = when (setting.defaultShift) {
                        DutyShift.FIRST -> if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
                        DutyShift.SECOND -> if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                        DutyShift.THIRD -> if (isDark) Color(0xFFA5B4FC) else Color(0xFF4338CA)
                        else -> fallbackColor
                    }
                    val d1ShiftBg = when (setting.defaultShift) {
                        DutyShift.FIRST -> if (isDark) Color(0xFF0F2D42) else Color(0xFFE0F2FE)
                        DutyShift.SECOND -> if (isDark) Color(0xFF3B2112) else Color(0xFFFFF7ED)
                        DutyShift.THIRD -> if (isDark) Color(0xFF232046) else Color(0xFFEEF2FF)
                        else -> fallbackBg
                    }
                    val railBrush = when (setting.defaultShift) {
                        DutyShift.FIRST -> if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF0B1E33), Color(0xFF0369A1)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF0E2A47), Color(0xFF0288D1)))
                        }
                        DutyShift.SECOND -> if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF5A1E0B), Color(0xFFC2410C)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF7C2D12), Color(0xFFEA580C)))
                        }
                        DutyShift.THIRD -> if (isDark) {
                            Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF4338CA)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFF312E81), Color(0xFF4F46E5)))
                        }
                        else -> Brush.verticalGradient(listOf(fallbackColor.copy(alpha = 0.85f), fallbackColor))
                    }
                    val shiftBadgeText = when (setting.defaultShift) {
                        DutyShift.FIRST -> "1ST SHIFT"
                        DutyShift.SECOND -> "2ND SHIFT"
                        DutyShift.THIRD -> "3RD SHIFT"
                        else -> setting.defaultShift.code
                    }
                    val shiftChipLabel = when (setting.defaultShift) {
                        DutyShift.FIRST -> "1ST (07–15)"
                        DutyShift.SECOND -> "2ND (15–23)"
                        DutyShift.THIRD -> "3RD (23–07)"
                        else -> setting.defaultShift.code
                    }
                    val initialsFg = when (setting.defaultShift) {
                        DutyShift.FIRST -> if (isDark) Color.White else Color(0xFF1D4ED8)
                        DutyShift.SECOND -> if (isDark) Color.White else Color(0xFFC2410C)
                        DutyShift.THIRD -> if (isDark) Color.White else Color(0xFF3730A3)
                        else -> if (isDark) Color.White else fallbackColor
                    }
                    val shortOff = marathiShortDays[setting.weeklyOffDay] ?: setting.weeklyOffDay.take(3)

                    // D1 — Left Shift Banner Card (Matches E8)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            // Left Full-Height Shift-Colored Portrait Rail
                            Column(
                                modifier = Modifier
                                    .width(76.dp)
                                    .fillMaxHeight()
                                    .background(railBrush),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = empNo.ifBlank { "#${idx + 1}" },
                                    fontSize = 9.sp,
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

                                Surface(
                                    modifier = Modifier
                                        .padding(vertical = 6.dp)
                                        .size(40.dp),
                                    shape = CircleShape,
                                    color = avatarBg,
                                    border = BorderStroke(1.8.dp, Color.White)
                                ) {
                                    if (empPhoto != null) {
                                        Image(
                                            bitmap = empPhoto,
                                            contentDescription = setting.employeeName,
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.TopCenter,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else if (initials.isNotEmpty()) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initials,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = initialsFg
                                            )
                                        }
                                    } else {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = setting.employeeName,
                                                tint = initialsFg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.25f))
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shiftBadgeText,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        letterSpacing = 0.3.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Card Header: Name + Saved / Save Pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Spacer(modifier = Modifier.width(6.dp))

                                    val savedSetting = currentSchedule.settings.find {
                                        (setting.employeeId.isNotBlank() && it.employeeId == setting.employeeId) ||
                                            EmployeeNameMapper.matchesSamePerson(it.employeeName, setting.employeeName)
                                    }
                                    val isCardDirty = setting != savedSetting
                                    val saveBtnColor = if (isCardDirty) {
                                        Color(0xFFD97706)
                                    } else {
                                        if (isDark) accentBlue else Color(0xFF1565C0)
                                    }
                                    val saveBtnFg = if (!isCardDirty && isDark) Color(0xFF0B1929) else Color.White
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                AppHaptics.trigger(context)
                                                saveCurrentSchedule()
                                            },
                                        shape = RoundedCornerShape(50),
                                        color = saveBtnColor
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isCardDirty) Icons.Default.Save else Icons.Default.Check,
                                                contentDescription = if (isCardDirty) "Save" else "Saved",
                                                tint = saveBtnFg,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = if (isCardDirty) "Save" else "Saved",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = saveBtnFg,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                // Interactive Dropdown Pills: Weekly Off & Duty Shift
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    var offExpanded by remember { mutableStateOf(false) }
                                    Box(modifier = Modifier.weight(0.95f)) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    AppHaptics.trigger(context)
                                                    offExpanded = true
                                                },
                                            shape = RoundedCornerShape(8.dp),
                                            color = offChipBg,
                                            border = BorderStroke(0.8.dp, accentOrange.copy(alpha = 0.4f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Weekend,
                                                        contentDescription = null,
                                                        tint = accentOrange,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = shortOff,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentOrange,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = accentOrange,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = offExpanded,
                                            onDismissRequest = { offExpanded = false }
                                        ) {
                                            marathiDays.forEach { (engDay, marDay) ->
                                                val isDaySelected = setting.weeklyOffDay.equals(engDay, ignoreCase = true)
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = marDay,
                                                            fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isDaySelected) accentOrange else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        if (isDaySelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = accentOrange,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    },
                                                    onClick = {
                                                        AppHaptics.trigger(context)
                                                        settingsList[idx] = setting.copy(weeklyOffDay = engDay)
                                                        offExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    var shiftExpanded by remember { mutableStateOf(false) }
                                    Box(modifier = Modifier.weight(1.2f)) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    AppHaptics.trigger(context)
                                                    shiftExpanded = true
                                                },
                                            shape = RoundedCornerShape(8.dp),
                                            color = d1ShiftBg,
                                            border = BorderStroke(0.8.dp, d1ShiftColor.copy(alpha = 0.4f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Schedule,
                                                        contentDescription = null,
                                                        tint = d1ShiftColor,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = shiftChipLabel,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = d1ShiftColor,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = d1ShiftColor,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = shiftExpanded,
                                            onDismissRequest = { shiftExpanded = false }
                                        ) {
                                            assignableShifts.forEach { shift ->
                                                val isShiftSelected = setting.defaultShift == shift
                                                val (optColor, _) = shiftColors(shift)
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = shift.label,
                                                            fontWeight = if (isShiftSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isShiftSelected) optColor else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        if (isShiftSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = optColor,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    },
                                                    onClick = {
                                                        AppHaptics.trigger(context)
                                                        settingsList[idx] = setting.copy(defaultShift = shift)
                                                        shiftExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Compact Page Numbers Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompactPageNoField(
                                        label = "Food Pg",
                                        value = setting.foodPageNo,
                                        onValueChange = { newVal ->
                                            settingsList[idx] = setting.copy(foodPageNo = newVal.filter { it.isDigit() })
                                        },
                                        accentColor = accentBlue,
                                        borderColor = cardBorder,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CompactPageNoField(
                                        label = "OT Pg",
                                        value = setting.otPageNo,
                                        onValueChange = { newVal ->
                                            settingsList[idx] = setting.copy(otPageNo = newVal.filter { it.isDigit() })
                                        },
                                        accentColor = accentBlue,
                                        borderColor = cardBorder,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Save Bar for Table View when there are unsaved changes
        if (isTableView && hasUnsavedChanges) {
            Button(
                onClick = {
                    AppHaptics.trigger(context)
                    saveCurrentSchedule()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD97706),
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Save Changes",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Quick Page Numbers & Overrides Dialog (from Table View)
    pageEditTargetIndex?.let { idx ->
        if (idx in settingsList.indices) {
            val target = settingsList[idx]
            var foodInput by remember(idx, target.foodPageNo) { mutableStateOf(target.foodPageNo) }
            var otInput by remember(idx, target.otPageNo) { mutableStateOf(target.otPageNo) }

            AlertDialog(
                onDismissRequest = { pageEditTargetIndex = null },
                title = {
                    Text(
                        text = EmployeeNameMapper.toEnglishDisplayName(target.employeeName),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = foodInput,
                            onValueChange = { foodInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Food Page No.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = otInput,
                            onValueChange = { otInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("OT Page No.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            settingsList[idx] = target.copy(
                                foodPageNo = foodInput.trim(),
                                otPageNo = otInput.trim()
                            )
                            pageEditTargetIndex = null
                        }
                    ) {
                        Text("Apply")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        AppHaptics.trigger(context)
                        pageEditTargetIndex = null
                    }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun CompactPageNoField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    accentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(31.dp),
        shape = RoundedCornerShape(7.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(0.7.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = "-",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    cursorBrush = SolidColor(accentColor),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private data class LeaveDayRecord(
    val date: String,
    val dayOfWeek: String,
    val monthKey: String,
    val shiftSources: List<String>,
    val isScheduledLeave: Boolean,
    val scheduleRawKeys: List<String>
)

private data class EmployeeLeaveSummary(
    val member: StaffMember,
    val leaves: List<LeaveDayRecord>
)

private fun extractLeaveMonthKey(dateStr: String): String {
    val parts = DailyReport.docIdForDate(dateStr).split("-")
    val m = parts.getOrNull(1)?.padStart(2, '0') ?: ""
    val y = parts.getOrNull(2) ?: ""
    return if (m.length == 2 && y.length == 4) "$m-$y" else ""
}

private fun parseLeaveSortableDate(dateStr: String): Int {
    val parts = DailyReport.docIdForDate(dateStr).split("-")
    val d = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val y = parts.getOrNull(2)?.toIntOrNull() ?: 0
    return (y * 10000) + (m * 100) + d
}

private fun resolveLeaveDayOfWeek(dateStr: String, fallbackDay: String): String {
    if (fallbackDay.isNotBlank()) return fallbackDay.trim()
    return try {
        val parts = DailyReport.docIdForDate(dateStr).split("-")
        val d = parts[0].toInt()
        val m = parts[1].toInt()
        val y = parts[2].toInt()
        getMarathiDay(LocalDate.of(y, m, d).dayOfWeek.value)
    } catch (_: Exception) {
        ""
    }
}

@Composable
private fun LeaveRecordSection(
    repository: StaffRepository,
    reports: List<DailyReport>
) {
    val context = LocalContext.current
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val schedulesSyncVersion by FirestoreSyncManager.schedulesSyncVersion.collectAsState()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    var localScheduleVersion by remember { mutableIntStateOf(0) }

    val currentMonthKey = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MM-yyyy"))
    }

    val allStaffMembers = remember(staffSyncVersion) {
        repository.getStaffMembers()
    }
    val activeStaffMembers = remember(allStaffMembers) {
        allStaffMembers.filter { it.isActive }.ifEmpty { allStaffMembers }
    }

    var empPhotosMap by remember { mutableStateOf<Map<String, ImageBitmap?>>(emptyMap()) }
    LaunchedEffect(activeStaffMembers, photosSyncVersion) {
        val loaded = withContext(Dispatchers.IO) {
            activeStaffMembers.associate { it.id to loadEmployeePhotoBitmap(context, it.id) }
        }
        empPhotosMap = loaded
    }

    val savedSchedules = remember(schedulesSyncVersion, localScheduleVersion) {
        repository.getSavedMonthlySchedules()
    }

    val extraMonthKeys = remember(reports, savedSchedules) {
        val keys = linkedSetOf<String>()
        reports.forEach { report ->
            val mk = extractLeaveMonthKey(report.date)
            if (mk.isNotBlank()) keys.add(mk)
        }
        savedSchedules.forEach { schedule ->
            if (schedule.monthYearKey.matches(Regex("\\d{2}-\\d{4}"))) {
                keys.add(schedule.monthYearKey)
            }
        }
        keys
    }
    val monthOptions = remember(extraMonthKeys, currentMonthKey) {
        buildDataOnlyMonthChoices(extraMonthKeys, fallbackMonthKey = currentMonthKey)
    }
    var selectedMonthKey by rememberSaveable {
        mutableStateOf(monthOptions.lastOrNull()?.key ?: currentMonthKey)
    }
    LaunchedEffect(monthOptions) {
        if (selectedMonthKey != "ALL" && monthOptions.none { it.key == selectedMonthKey }) {
            selectedMonthKey = monthOptions.lastOrNull()?.key ?: currentMonthKey
        }
    }

    var showAddLeaveDialog by remember { mutableStateOf(false) }
    var addLeaveTargetEmployee by remember { mutableStateOf<StaffMember?>(null) }

    val leaveSummaries = remember(activeStaffMembers, reports, savedSchedules, selectedMonthKey) {
        activeStaffMembers.map { member ->
            val byDate = linkedMapOf<String, MutableList<Pair<String, String>>>()
            val dayOfWeekByDate = mutableMapOf<String, String>()
            val scheduledRawKeysByDate = mutableMapOf<String, MutableList<Pair<String, String>>>()

            // 1. Leaves / Absences from Daily Reports
            reports.forEach { report ->
                val normDate = DailyReport.docIdForDate(report.date)
                val monthKey = extractLeaveMonthKey(normDate)
                if (selectedMonthKey == "ALL" || monthKey == selectedMonthKey) {
                    val shiftFields = listOf(
                        "Shift 1" to report.shift1Absent,
                        "Shift 2" to report.shift2Absent,
                        "Shift 3" to report.shift3Absent
                    )
                    shiftFields.forEach { (shiftLabel, rawAbsent) ->
                        val matched = rawAbsent.split("\n", ",").any { part ->
                            val trimmed = part.trim()
                            trimmed.isNotBlank() &&
                                !trimmed.equals("OFF", ignoreCase = true) &&
                                !trimmed.contains("(OFF)", ignoreCase = true) &&
                                !trimmed.contains("Weekly OFF OT", ignoreCase = true) &&
                                trimmed != "अतिरिक्त काम" &&
                                EmployeeNameMapper.matchesSamePerson(trimmed, member.fullName)
                        }
                        if (matched) {
                            dayOfWeekByDate.putIfAbsent(normDate, report.dayOfWeek)
                            byDate.getOrPut(normDate) { mutableListOf() }.add(shiftLabel to monthKey)
                        }
                    }
                }
            }

            // 2. Scheduled Leaves from MonthlyDutySchedule.dateOverrides (DutyShift.LEAVE)
            savedSchedules.forEach { schedule ->
                val setting = schedule.settings.find {
                    it.employeeId == member.id ||
                        EmployeeNameMapper.matchesSamePerson(it.employeeName, member.fullName)
                } ?: return@forEach

                setting.dateOverrides.forEach { (rawDate, shift) ->
                    if (shift == DutyShift.LEAVE) {
                        val normDate = DailyReport.docIdForDate(rawDate)
                        val dateMonthKey = extractLeaveMonthKey(normDate).ifBlank { schedule.monthYearKey }
                        if (selectedMonthKey == "ALL" || dateMonthKey == selectedMonthKey || schedule.monthYearKey == selectedMonthKey) {
                            scheduledRawKeysByDate.getOrPut(normDate) { mutableListOf() }
                                .add(schedule.monthYearKey to rawDate)
                            byDate.putIfAbsent(normDate, mutableListOf())
                        }
                    }
                }
            }

            val records = byDate.keys
                .sortedByDescending { parseLeaveSortableDate(it) }
                .map { normDate ->
                    val shiftEntries = byDate[normDate].orEmpty()
                    val shifts = shiftEntries.map { it.first }.distinct()
                    val scheduledKeys = scheduledRawKeysByDate[normDate].orEmpty()
                    val monthKey = shiftEntries.firstOrNull()?.second?.takeIf { it.isNotBlank() }
                        ?: scheduledKeys.firstOrNull()?.first
                        ?: extractLeaveMonthKey(normDate)
                    LeaveDayRecord(
                        date = normDate,
                        dayOfWeek = resolveLeaveDayOfWeek(normDate, dayOfWeekByDate[normDate].orEmpty()),
                        monthKey = monthKey,
                        shiftSources = shifts,
                        isScheduledLeave = scheduledKeys.isNotEmpty(),
                        scheduleRawKeys = scheduledKeys.map { "${it.first}|${it.second}" }
                    )
                }

            EmployeeLeaveSummary(
                member = member,
                leaves = records
            )
        }
    }

    val totalLeaveDays = remember(leaveSummaries) {
        leaveSummaries.sumOf { it.leaves.size }
    }
    val employeesWithLeaves = remember(leaveSummaries) {
        leaveSummaries.count { it.leaves.isNotEmpty() }
    }

    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val leaveRed = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828)
    val leaveBg = if (isDark) Color(0xFF3B1A1D) else Color(0xFFFFEBEE)
    val zeroGreen = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val zeroBg = if (isDark) Color(0xFF143320) else Color(0xFFE8F5E9)
    val avatarBg = if (isDark) Color(0xFF17324A) else Color(0xFFE8F4FD)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else Color(0xFFE2EAF4)

    fun saveScheduledLeave(member: StaffMember, formattedDate: String) {
        val normDate = DailyReport.docIdForDate(formattedDate)
        val targetMonthKey = extractLeaveMonthKey(normDate).ifBlank { currentMonthKey }
        val schedule = repository.getMonthlySchedule(targetMonthKey)
        val updatedSettings = schedule.settings.toMutableList()
        val existingIdx = updatedSettings.indexOfFirst {
            it.employeeId == member.id ||
                EmployeeNameMapper.matchesSamePerson(it.employeeName, member.fullName)
        }
        if (existingIdx >= 0) {
            val currentSetting = updatedSettings[existingIdx]
            updatedSettings[existingIdx] = currentSetting.copy(
                dateOverrides = currentSetting.dateOverrides + (normDate to DutyShift.LEAVE)
            )
        } else {
            updatedSettings.add(
                EmployeeMonthSetting(
                    employeeId = member.id,
                    employeeName = member.fullName,
                    dateOverrides = mapOf(normDate to DutyShift.LEAVE)
                )
            )
        }
        val updatedSchedule = schedule.copy(settings = updatedSettings)
        FirestoreSyncManager.runWithSaveToast(context, "Leave Record Saved") { onCloudResult ->
            repository.saveMonthlySchedule(updatedSchedule, onCloudResult)
        }
        localScheduleVersion++
    }

    fun removeScheduledLeave(member: StaffMember, record: LeaveDayRecord) {
        val groupedKeys = record.scheduleRawKeys
            .mapNotNull { encoded ->
                val parts = encoded.split("|", limit = 2)
                if (parts.size == 2) parts[0] to parts[1] else null
            }
            .groupBy({ it.first }, { it.second })

        groupedKeys.forEach { (monthKey, rawKeysToRemove) ->
            val schedule = repository.getSavedMonthlySchedules().find { it.monthYearKey == monthKey }
                ?: return@forEach
            val updatedSettings = schedule.settings.map { setting ->
                val matchesMember = setting.employeeId == member.id ||
                    EmployeeNameMapper.matchesSamePerson(setting.employeeName, member.fullName)
                if (!matchesMember) {
                    setting
                } else {
                    val cleanedOverrides = setting.dateOverrides.filterKeys { key ->
                        key !in rawKeysToRemove && DailyReport.docIdForDate(key) != record.date
                    }
                    setting.copy(dateOverrides = cleanedOverrides)
                }
            }
            val updatedSchedule = schedule.copy(settings = updatedSettings)
            FirestoreSyncManager.runWithSaveToast(context, "Leave Record Removed") { onCloudResult ->
                repository.saveMonthlySchedule(updatedSchedule, onCloudResult)
            }
        }
        localScheduleVersion++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MonthSwitcherCard(
            selectedMonthKey = selectedMonthKey,
            monthOptions = monthOptions,
            onSelectMonthKey = { selectedMonthKey = it },
            includeAllOption = true,
            allOptionKey = "ALL",
            allOptionLabel = "All Months",
            fallbackStepMonthKey = monthOptions.lastOrNull()?.key ?: currentMonthKey,
            restrictToMonthOptions = true
        )

        // Summary Header + Add Leave Button
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Total Leave Days: $totalLeaveDays",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$employeesWithLeaves of ${leaveSummaries.size} Staff • Daily Report & Scheduled",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            AppHaptics.trigger(context)
                            addLeaveTargetEmployee = activeStaffMembers.firstOrNull()
                            showAddLeaveDialog = true
                        },
                    shape = RoundedCornerShape(50),
                    color = accentBlue
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Leave",
                            tint = if (isDark) Color(0xFF0B1929) else Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Add Leave",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFF0B1929) else Color.White
                        )
                    }
                }
            }
        }

        if (leaveSummaries.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, cardBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "कोणताही कर्मचारी उपलब्ध नाही.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                items(
                    items = leaveSummaries,
                    key = { "leave_${it.member.id}_${it.member.fullName}" }
                ) { summary ->
                    val member = summary.member
                    val empPhoto = empPhotosMap[member.id]
                    val hasLeaves = summary.leaves.isNotEmpty()
                    val statusTint = if (hasLeaves) leaveRed else zeroGreen
                    val statusChipBg = if (hasLeaves) leaveBg else zeroBg

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(statusTint)
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = CircleShape,
                                        color = avatarBg
                                    ) {
                                        if (empPhoto != null) {
                                            Image(
                                                bitmap = empPhoto,
                                                contentDescription = member.fullName,
                                                contentScale = ContentScale.Crop,
                                                alignment = Alignment.TopCenter,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Person,
                                                    contentDescription = member.fullName,
                                                    tint = accentBlue,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = EmployeeNameMapper.toEnglishDisplayName(member.fullName),
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val empMeta = if (member.employeeNo.isNotBlank()) {
                                            "Emp No: ${member.employeeNo}"
                                        } else {
                                            "Security Guard"
                                        }
                                        Text(
                                            text = empMeta,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = statusChipBg,
                                        border = BorderStroke(0.8.dp, statusTint.copy(alpha = 0.35f))
                                    ) {
                                        val leaveWord = if (summary.leaves.size == 1) "Leave" else "Leaves"
                                        Text(
                                            text = "${summary.leaves.size} $leaveWord",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusTint,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Surface(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                AppHaptics.trigger(context)
                                                addLeaveTargetEmployee = member
                                                showAddLeaveDialog = true
                                            },
                                        shape = CircleShape,
                                        color = avatarBg
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add Leave for ${member.fullName}",
                                                tint = accentBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                if (summary.leaves.isEmpty()) {
                                    Text(
                                        text = "या कालावधीत कोणतीही रजा नोंदवलेली नाही.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    HorizontalDivider(color = cardBorder.copy(alpha = 0.7f))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        summary.leaves.forEach { leave ->
                                            val sourceTags = buildList {
                                                addAll(leave.shiftSources)
                                                if (leave.isScheduledLeave) add("Scheduled")
                                            }.joinToString(" • ")

                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                color = leaveBg.copy(alpha = if (isDark) 0.55f else 0.7f),
                                                border = BorderStroke(0.8.dp, leaveRed.copy(alpha = 0.25f))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CalendarMonth,
                                                            contentDescription = null,
                                                            tint = leaveRed,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Column {
                                                            val dateLabel = if (leave.dayOfWeek.isNotBlank()) {
                                                                "${leave.date} (${leave.dayOfWeek})"
                                                            } else {
                                                                leave.date
                                                            }
                                                            Text(
                                                                text = dateLabel,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            if (sourceTags.isNotBlank()) {
                                                                Text(
                                                                    text = sourceTags,
                                                                    fontSize = 10.5.sp,
                                                                    color = leaveRed,
                                                                    fontWeight = FontWeight.Medium
                                                                )
                                                            }
                                                        }
                                                    }

                                                    if (leave.isScheduledLeave) {
                                                        IconButton(
                                                            onClick = {
                                                                AppHaptics.trigger(context)
                                                                removeScheduledLeave(member, leave)
                                                            },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = "Remove Scheduled Leave",
                                                                tint = leaveRed,
                                                                modifier = Modifier.size(15.dp)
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
                    }
                }
            }
        }
    }

    if (showAddLeaveDialog && activeStaffMembers.isNotEmpty()) {
        val defaultDate = remember(selectedMonthKey) {
            val today = LocalDate.now()
            if (selectedMonthKey != "ALL") {
                val parts = selectedMonthKey.split("-")
                val m = parts.getOrNull(0)?.toIntOrNull()
                val y = parts.getOrNull(1)?.toIntOrNull()
                if (m != null && y != null && (m != today.monthValue || y != today.year)) {
                    LocalDate.of(y, m, 1).format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                } else {
                    today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                }
            } else {
                today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
            }
        }
        var chosenMember by remember(addLeaveTargetEmployee) {
            mutableStateOf(addLeaveTargetEmployee ?: activeStaffMembers.first())
        }
        var empMenuExpanded by remember { mutableStateOf(false) }
        var chosenDate by remember(defaultDate) { mutableStateOf(defaultDate) }

        AlertDialog(
            onDismissRequest = { showAddLeaveDialog = false },
            title = {
                Text(
                    text = "Add Leave Record",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    AppHaptics.trigger(context)
                                    empMenuExpanded = true
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "कर्मचारी (Employee)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = EmployeeNameMapper.toEnglishDisplayName(chosenMember.fullName),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = accentBlue
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = empMenuExpanded,
                            onDismissRequest = { empMenuExpanded = false }
                        ) {
                            activeStaffMembers.forEach { emp ->
                                DropdownMenuItem(
                                    text = {
                                        Text(EmployeeNameMapper.toEnglishDisplayName(emp.fullName))
                                    },
                                    trailingIcon = {
                                        if (emp.id == chosenMember.id) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = accentBlue)
                                        }
                                    },
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        chosenMember = emp
                                        empMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                val parts = DailyReport.docIdForDate(chosenDate).split("-")
                                val cal = Calendar.getInstance()
                                val initD = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                                val initM = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                                val initY = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        chosenDate = String.format(Locale.US, "%02d-%02d-%04d", d, m + 1, y)
                                    },
                                    initY,
                                    initM,
                                    initD
                                ).show()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "रजेची तारीख (Leave Date)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val dayLabel = resolveLeaveDayOfWeek(chosenDate, "")
                                Text(
                                    text = if (dayLabel.isNotBlank()) "$chosenDate ($dayLabel)" else chosenDate,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Pick Date",
                                tint = accentBlue
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        saveScheduledLeave(chosenMember, chosenDate)
                        showAddLeaveDialog = false
                    }
                ) {
                    Text("Save Leave")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        AppHaptics.trigger(context)
                        showAddLeaveDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

internal fun buildDynamicMonthChoices(): List<MonthChoice> {
    val list = mutableListOf<MonthChoice>()
    val keyFmt = SimpleDateFormat("MM-yyyy", Locale.US)
    val labelFmt = SimpleDateFormat("MMM yyyy", Locale.US)
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, -6)
    repeat(13) {
        val key = keyFmt.format(cal.time)
        val label = labelFmt.format(cal.time)
        list.add(MonthChoice(key, label))
        cal.add(Calendar.MONTH, 1)
    }
    return list
}

internal fun buildDataOnlyMonthChoices(
    dataMonthKeys: Collection<String>,
    fallbackMonthKey: String
): List<MonthChoice> {
    val valid = LinkedHashMap<String, MonthChoice>()
    dataMonthKeys.forEach { key ->
        if (key.matches(Regex("\\d{2}-\\d{4}")) && !valid.containsKey(key)) {
            valid[key] = MonthChoice(key, formatMonthDisplay(key))
        }
    }
    if (valid.isEmpty() && fallbackMonthKey.matches(Regex("\\d{2}-\\d{4}"))) {
        valid[fallbackMonthKey] = MonthChoice(fallbackMonthKey, formatMonthDisplay(fallbackMonthKey))
    }
    return valid.values.sortedBy { choice ->
        val parts = choice.key.split("-")
        val m = parts.getOrNull(0)?.toIntOrNull() ?: 1
        val y = parts.getOrNull(1)?.toIntOrNull() ?: 2026
        (y * 100) + m
    }
}

internal fun mergeDynamicAndReportMonthChoices(extraMonthKeys: Collection<String>): List<MonthChoice> {
    val dynamic = buildDynamicMonthChoices()
    val merged = LinkedHashMap<String, MonthChoice>()
    dynamic.forEach { merged[it.key] = it }
    extraMonthKeys.forEach { key ->
        if (key.matches(Regex("\\d{2}-\\d{4}")) && !merged.containsKey(key)) {
            merged[key] = MonthChoice(key, formatMonthDisplay(key))
        }
    }
    return merged.values.sortedBy { choice ->
        val parts = choice.key.split("-")
        val m = parts.getOrNull(0)?.toIntOrNull() ?: 1
        val y = parts.getOrNull(1)?.toIntOrNull() ?: 2026
        (y * 100) + m
    }
}

internal fun formatMonthDisplay(monthKey: String): String {
    return try {
        val parts = monthKey.split("-")
        val m = parts[0].toInt().coerceIn(1, 12)
        val y = parts[1].toInt()
        val cal = Calendar.getInstance()
        cal.set(y, m - 1, 1)
        SimpleDateFormat("MMM yyyy", Locale.US).format(cal.time)
    } catch (_: Exception) {
        monthKey
    }
}

internal fun getPreviousMonthKey(currentKey: String): String {
    return try {
        val parts = currentKey.split("-")
        var m = parts[0].toInt()
        var y = parts[1].toInt()
        m--
        if (m < 1) {
            m = 12
            y--
        }
        "${m.toString().padStart(2, '0')}-$y"
    } catch (_: Exception) {
        "10-2026"
    }
}

internal fun getNextMonthKey(currentKey: String): String {
    return try {
        val parts = currentKey.split("-")
        var m = parts[0].toInt()
        var y = parts[1].toInt()
        m++
        if (m > 12) {
            m = 1
            y++
        }
        "${m.toString().padStart(2, '0')}-$y"
    } catch (_: Exception) {
        "12-2026"
    }
}
