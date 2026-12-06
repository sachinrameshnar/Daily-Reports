@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.ui

import android.app.DatePickerDialog
import android.widget.Toast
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.PublicHoliday
import com.uom.vvdmc.dr.data.PublicHolidayLeaveStore
import com.uom.vvdmc.dr.data.SpecialLeaveSlot
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.data.YearPeriodType
import com.uom.vvdmc.dr.pdf.PdfGeneratorService
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import java.time.LocalDate
import java.util.Locale

private enum class HolidaySectionFilter(val label: String) {
    PUBLIC_HOLIDAYS("Public Holidays"),
    SPECIAL_LEAVE("Special Leave (10)")
}

@Composable
fun PublicHolidaySpecialLeaveSection(
    repository: StaffRepository
) {
    val context = LocalContext.current
    val isAdmin = RoleAccessController.isAdminSession(context)
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    val holidayLeaveSyncVersion by FirestoreSyncManager.holidayLeaveSyncVersion.collectAsState()
    val syncStatus by FirestoreSyncManager.syncStatus.collectAsState()
    var storeVersion by remember { mutableIntStateOf(0) }

    val isDark = isAppDarkTheme()
    val navyPrimary = if (isDark) Color(0xFF153458) else Color(0xFF1B365D)
    val navyDeep = if (isDark) Color(0xFF0D213A) else Color(0xFF0F2645)
    val orangeAccent = if (isDark) Color(0xFFFFB74D) else Color(0xFFE65100)
    val orangeButtonBg = if (isDark) Color(0xFFE67E22) else Color(0xFFFF8C00)
    val orangeSoftBg = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF4E5)
    val blueSoftBg = if (isDark) Color(0xFF152B44) else Color(0xFFEBF3FC)
    val greenFg = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val greenBg = if (isDark) Color(0xFF143320) else Color(0xFFE8F5E9)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f) else Color(0xFFDCE6F2)

    val allMembers = remember(staffSyncVersion) {
        repository.getStaffMembers()
    }
    val staffMembers = remember(allMembers) {
        allMembers.filter { it.isActive }.ifEmpty { allMembers }
    }

    val yearOptions = remember(storeVersion, holidayLeaveSyncVersion) {
        PublicHolidayLeaveStore.getYearOptions(context, YearPeriodType.CALENDAR)
    }

    var selectedYearKey by rememberSaveable {
        mutableStateOf(PublicHolidayLeaveStore.formatCalendarYearKey(LocalDate.now().year))
    }

    LaunchedEffect(yearOptions) {
        if (selectedYearKey !in yearOptions) {
            val startYr = PublicHolidayLeaveStore.extractStartYear(selectedYearKey)
            val mapped = PublicHolidayLeaveStore.formatCalendarYearKey(startYr)
            selectedYearKey = if (mapped in yearOptions) mapped else yearOptions.first()
        }
    }

    var selectedEmployeeId by rememberSaveable {
        mutableStateOf(staffMembers.firstOrNull()?.id.orEmpty())
    }
    LaunchedEffect(staffMembers) {
        if (staffMembers.isNotEmpty() && staffMembers.none { it.id == selectedEmployeeId }) {
            selectedEmployeeId = staffMembers.first().id
        }
    }
    val selectedMember = remember(staffMembers, selectedEmployeeId) {
        staffMembers.firstOrNull { it.id == selectedEmployeeId } ?: staffMembers.firstOrNull()
    }

    val summary = remember(selectedYearKey, selectedMember, storeVersion, holidayLeaveSyncVersion) {
        selectedMember?.let { member ->
            PublicHolidayLeaveStore.getEmployeeSummary(context, selectedYearKey, member)
        }
    }

    var activeFilter by rememberSaveable { mutableStateOf(HolidaySectionFilter.PUBLIC_HOLIDAYS) }
    var empMenuExpanded by remember { mutableStateOf(false) }
    var yearMenuExpanded by remember { mutableStateOf(false) }

    // Holiday Add/Edit & Lock Dialog State
    var isRecordLockedState by remember(selectedYearKey, selectedMember?.id, storeVersion, holidayLeaveSyncVersion) {
        mutableStateOf(selectedMember?.let { PublicHolidayLeaveStore.isRecordLocked(context, selectedYearKey, it.id) } ?: false)
    }
    var showHolidayDialog by remember { mutableStateOf(false) }
    var showLockConfirmDialog by remember { mutableStateOf(false) }
    var editingHoliday by remember { mutableStateOf<PublicHoliday?>(null) }
    var deletingHoliday by remember { mutableStateOf<PublicHoliday?>(null) }
    var duplicateBannerMessage by remember { mutableStateOf<String?>(null) }

    fun openCalendarPicker(initialDateStr: String, onPicked: (String) -> Unit) {
        val parsed = PublicHolidayLeaveStore.parseDateOrNull(initialDateStr)
        val fallbackYear = PublicHolidayLeaveStore.extractStartYear(selectedYearKey)
        val now = LocalDate.now()
        val initYear = parsed?.year ?: fallbackYear
        val initMonthZeroBased = (parsed?.monthValue ?: now.monthValue) - 1
        val initDay = parsed?.dayOfMonth ?: now.dayOfMonth
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val formatted = String.format(Locale.US, "%02d-%02d-%04d", d, m + 1, y)
                onPicked(formatted)
            },
            initYear,
            initMonthZeroBased,
            initDay
        ).show()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Hero Header + Year Selector Card (Navy + White + Orange)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, navyPrimary.copy(alpha = 0.28f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Navy Gradient Top Banner
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(listOf(navyDeep, navyPrimary))
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val currentIdx = yearOptions.indexOf(selectedYearKey).coerceAtLeast(0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = "Public Holiday & Special Leave",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "सार्वजनिक रजा व विशेष रजा व्यवस्थापन (वर्ष $selectedYearKey)",
                                    color = Color(0xFFFFD180),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CloudSyncTopBarAction(compact = true)

                                // Calendar Year Stepper & Dropdown right beside "Public Holiday & Special Leave"
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (currentIdx > 0) {
                                                    AppHaptics.trigger(context)
                                                    selectedYearKey = yearOptions[currentIdx - 1]
                                                    duplicateBannerMessage = null
                                                }
                                            },
                                            enabled = currentIdx > 0,
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "Previous Year",
                                                tint = if (currentIdx > 0) Color.White else Color.White.copy(alpha = 0.35f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Box {
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        AppHaptics.trigger(context)
                                                        yearMenuExpanded = true
                                                    },
                                                shape = RoundedCornerShape(50),
                                                color = orangeButtonBg
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = selectedYearKey,
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = "Select Year",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }

                                            DropdownMenu(
                                                expanded = yearMenuExpanded,
                                                onDismissRequest = { yearMenuExpanded = false }
                                            ) {
                                                yearOptions.forEach { yr ->
                                                    DropdownMenuItem(
                                                        text = { Text(yr, fontWeight = FontWeight.SemiBold) },
                                                        trailingIcon = {
                                                            if (yr == selectedYearKey) {
                                                                Icon(Icons.Default.Check, contentDescription = null, tint = navyPrimary)
                                                            }
                                                        },
                                                        onClick = {
                                                            AppHaptics.trigger(context)
                                                            selectedYearKey = yr
                                                            yearMenuExpanded = false
                                                            duplicateBannerMessage = null
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                if (currentIdx < yearOptions.lastIndex) {
                                                    AppHaptics.trigger(context)
                                                    selectedYearKey = yearOptions[currentIdx + 1]
                                                    duplicateBannerMessage = null
                                                }
                                            },
                                            enabled = currentIdx < yearOptions.lastIndex,
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Next Year",
                                                tint = if (currentIdx < yearOptions.lastIndex) Color.White else Color.White.copy(alpha = 0.35f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom White KPI Strip
                    if (summary != null) {
                        val phAvailed = summary.holidays.count { it.isAvailed }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactKpiBox(
                                label = "Public Holidays",
                                value = "${summary.holidays.size} (Availed $phAvailed)",
                                bgColor = blueSoftBg,
                                fgColor = if (isDark) Color(0xFF90CAF9) else navyPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            CompactKpiBox(
                                label = "Special Availed",
                                value = "${summary.availedSpecialLeaves} / ${summary.totalSpecialLeaves}",
                                bgColor = orangeSoftBg,
                                fgColor = orangeAccent,
                                modifier = Modifier.weight(1f)
                            )
                            CompactKpiBox(
                                label = "Remaining",
                                value = "${summary.remainingSpecialLeaves} Leaves",
                                bgColor = greenBg,
                                fgColor = greenFg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Staff Selection + Employee Number + PDF Report Buttons
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (selectedMember == null) {
                        Text(
                            text = "Staff Master मध्ये कोणताही कर्मचारी उपलब्ध नाही.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val currentEmpIndex = staffMembers.indexOfFirst { it.id == selectedMember.id }.coerceAtLeast(0)
                        val empPhoto = remember(selectedMember.id, photosSyncVersion) {
                            loadEmployeePhotoBitmap(context, selectedMember.id)
                        }
                        var fittedNameSize by remember(selectedMember.id) { mutableFloatStateOf(16.5f) }
                        val displayName = EmployeeNameMapper.toEnglishDisplayName(selectedMember.fullName)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Previous Employee Stepper Arrow
                                IconButton(
                                    onClick = {
                                        if (currentEmpIndex > 0) {
                                            AppHaptics.trigger(context)
                                            selectedEmployeeId = staffMembers[currentEmpIndex - 1].id
                                            duplicateBannerMessage = null
                                        }
                                    },
                                    enabled = currentEmpIndex > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous Employee",
                                        tint = if (currentEmpIndex > 0) navyPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                AppHaptics.trigger(context)
                                                empMenuExpanded = true
                                            }
                                            .padding(vertical = 4.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(blueSoftBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (empPhoto != null) {
                                                Image(
                                                    bitmap = empPhoto,
                                                    contentDescription = displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = navyPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Text(
                                            text = displayName,
                                            fontSize = fittedNameSize.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                            onTextLayout = { layoutResult ->
                                                if (layoutResult.hasVisualOverflow && fittedNameSize > 13.5f) {
                                                    fittedNameSize = (fittedNameSize - 0.5f).coerceAtLeast(13.5f)
                                                }
                                            }
                                        )

                                        Spacer(modifier = Modifier.width(4.dp))

                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Select Staff",
                                            tint = if (isDark) Color(0xFF90CAF9) else navyPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = empMenuExpanded,
                                        onDismissRequest = { empMenuExpanded = false }
                                    ) {
                                        staffMembers.forEach { emp ->
                                            val empNo = emp.employeeNo.ifBlank { emp.id }
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = EmployeeNameMapper.toEnglishDisplayName(emp.fullName),
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.5.sp
                                                        )
                                                        Text(
                                                            text = "Emp No: $empNo",
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                trailingIcon = {
                                                    if (emp.id == selectedMember.id) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = navyPrimary)
                                                    }
                                                },
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    selectedEmployeeId = emp.id
                                                    empMenuExpanded = false
                                                    duplicateBannerMessage = null
                                                }
                                            )
                                        }
                                    }
                                }

                                // Next Employee Stepper Arrow
                                IconButton(
                                    onClick = {
                                        if (currentEmpIndex < staffMembers.lastIndex) {
                                            AppHaptics.trigger(context)
                                            selectedEmployeeId = staffMembers[currentEmpIndex + 1].id
                                            duplicateBannerMessage = null
                                        }
                                    },
                                    enabled = currentEmpIndex < staffMembers.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next Employee",
                                        tint = if (currentEmpIndex < staffMembers.lastIndex) navyPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    )
                                }
                            }
                        }

                        val isHolidaySynced = syncStatus.pendingHolidayLeavesCount == 0 && !syncStatus.isSyncing
                        val syncBadgeBg = if (isHolidaySynced) greenBg else orangeSoftBg
                        val syncBadgeFg = if (isHolidaySynced) greenFg else orangeAccent
                        val syncBadgeIcon = if (isHolidaySynced) Icons.Default.CloudDone else Icons.Default.CloudUpload
                        val syncBadgeText = if (isHolidaySynced) "Cloud Synced ✓" else if (syncStatus.isSyncing) "Syncing..." else "Pending Cloud Sync (${syncStatus.pendingHolidayLeavesCount})"

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    AppHaptics.trigger(context)
                                    FirestoreSyncManager.pushHolidayLeaveYear(context, selectedYearKey)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = syncBadgeBg,
                            border = BorderStroke(1.dp, syncBadgeFg.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = syncBadgeIcon,
                                        contentDescription = null,
                                        tint = syncBadgeFg,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = syncBadgeText,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = syncBadgeFg
                                    )
                                }
                                Text(
                                    text = "Tap to Sync 🔄",
                                    fontSize = 10.5.sp,
                                    color = syncBadgeFg.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (isRecordLockedState) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = orangeSoftBg,
                                border = BorderStroke(1.dp, orangeAccent.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = orangeAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Record Locked 🔒 — चुकून बदल किंवा डिलीट होणे टाळण्यासाठी ही नोंद सुरक्षित ठेवली आहे. (बदलांसाठी प्रथम Unlock करा).",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = orangeAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // A4 Portrait PDF & Lock/Unlock Actions Row
                        if (summary != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        PdfGeneratorService.generateAndOpenPublicHolidaySpecialLeavePdf(context, summary)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = navyPrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("View A4 PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                val isLocked = isRecordLockedState
                                val lockBorderColor = if (isLocked) orangeAccent else MaterialTheme.colorScheme.outline
                                val lockContentColor = if (isLocked) orangeAccent else MaterialTheme.colorScheme.onSurface

                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        val member = selectedMember ?: return@OutlinedButton
                                        if (isLocked) {
                                            isRecordLockedState = false
                                            PublicHolidayLeaveStore.setRecordLocked(
                                                context,
                                                selectedYearKey,
                                                member.id,
                                                false
                                            )
                                            storeVersion++
                                            Toast.makeText(context, "Record Unlocked 🔓", Toast.LENGTH_SHORT).show()
                                        } else {
                                            showLockConfirmDialog = true
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, lockBorderColor),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                        contentDescription = if (isLocked) "Unlock Record" else "Lock Record",
                                        tint = lockContentColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isLocked) "Unlock 🔓" else "Lock Record 🔒",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = lockContentColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Duplicate Warning Banner (if triggered)
        if (!duplicateBannerMessage.isNullOrBlank()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = duplicateBannerMessage.orEmpty(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { duplicateBannerMessage = null },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Compact Section Filter Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HolidaySectionFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                activeFilter = filter
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) navyPrimary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) navyPrimary else cardBorder
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filter.label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. PUBLIC HOLIDAY MANAGEMENT SECTION
        if (activeFilter == HolidaySectionFilter.PUBLIC_HOLIDAYS) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "1. Public Holidays ($selectedYearKey)",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "सार्वजनिक सुट्टी आणि बदली रजा घेतलेली तारीख",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isAdmin && !isRecordLockedState) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        AppHaptics.trigger(context)
                                        editingHoliday = null
                                        showHolidayDialog = true
                                    },
                                shape = RoundedCornerShape(50),
                                color = orangeButtonBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Holiday",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Add Holiday",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val holidays = summary?.holidays.orEmpty()
            if (holidays.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$selectedYearKey साठी अजून Public Holiday जोडलेली नाही.",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isAdmin && !isRecordLockedState) {
                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        editingHoliday = null
                                        showHolidayDialog = true
                                    },
                                    border = BorderStroke(1.dp, orangeAccent)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = orangeAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Add First Public Holiday",
                                        color = orangeAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = holidays,
                    key = { _, item -> "ph_${selectedYearKey}_${selectedEmployeeId}_${item.holiday.id}" }
                ) { idx, entry ->
                    val holiday = entry.holiday
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, cardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = navyPrimary
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%02d", idx + 1),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = holiday.name,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${holiday.date} • ${holiday.resolvedCombinedDay()}",
                                                fontSize = 11.5.sp,
                                                color = if (isDark) Color(0xFF90CAF9) else navyPrimary,
                                                fontWeight = FontWeight.Medium
                                            )
                                            val isPhSynced = syncStatus.pendingHolidayLeavesCount == 0 && !syncStatus.isSyncing
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isPhSynced) greenBg else orangeSoftBg
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPhSynced) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                                                        contentDescription = null,
                                                        tint = if (isPhSynced) greenFg else orangeAccent,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Text(
                                                        text = if (isPhSynced) "Cloud Synced ✓" else "Pending",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isPhSynced) greenFg else orangeAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (isAdmin && !isRecordLockedState) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                AppHaptics.trigger(context)
                                                editingHoliday = holiday
                                                showHolidayDialog = true
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Holiday",
                                                tint = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                AppHaptics.trigger(context)
                                                deletingHoliday = holiday
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Holiday",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = cardBorder.copy(alpha = 0.7f))

                            // Per-Staff Availed Date Picker Row
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = isAdmin && selectedMember != null && !isRecordLockedState) {
                                        AppHaptics.trigger(context)
                                        val member = selectedMember ?: return@clickable
                                        val seedDate = entry.availedDate.ifBlank { holiday.date }
                                        openCalendarPicker(seedDate) { pickedDate ->
                                            val result = PublicHolidayLeaveStore.setHolidayAvailedDate(
                                                context = context,
                                                yearKey = selectedYearKey,
                                                employeeId = member.id,
                                                holidayId = holiday.id,
                                                rawDate = pickedDate
                                            )
                                            result.onSuccess {
                                                duplicateBannerMessage = null
                                                storeVersion++
                                                Toast.makeText(
                                                    context,
                                                    "Public Holiday Leave Saved: $pickedDate",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }.onFailure { err ->
                                                duplicateBannerMessage = err.message
                                                Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (entry.isAvailed) greenBg else orangeSoftBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (entry.isAvailed) greenFg.copy(alpha = 0.35f) else orangeAccent.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (entry.isAvailed) Icons.Default.EventAvailable else Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = if (entry.isAvailed) greenFg else orangeAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Leave Availed Date (बदली रजा तारीख)",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (entry.isAvailed) {
                                                Text(
                                                    text = "${entry.availedDate} • ${entry.availedDayEnglish} (${entry.availedDayMarathi})",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = greenFg
                                                )
                                            } else {
                                                Text(
                                                    text = "Not Availed • Tap to Select Date",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = orangeAccent
                                                )
                                            }
                                        }
                                    }

                                    if (entry.isAvailed && isAdmin && selectedMember != null && !isRecordLockedState) {
                                        IconButton(
                                            onClick = {
                                                AppHaptics.trigger(context)
                                                PublicHolidayLeaveStore.clearHolidayAvailedDate(
                                                    context = context,
                                                    yearKey = selectedYearKey,
                                                    employeeId = selectedMember.id,
                                                    holidayId = holiday.id
                                                )
                                                duplicateBannerMessage = null
                                                storeVersion++
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear Availed Date",
                                                tint = greenFg,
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

        // 5. SPECIAL LEAVE MANAGEMENT SECTION (01 to 10)
        if (activeFilter == HolidaySectionFilter.SPECIAL_LEAVE && summary != null) {
            item {
                val availed = summary.availedSpecialLeaves
                val total = summary.totalSpecialLeaves
                val remaining = summary.remainingSpecialLeaves
                val progress = (availed.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "2. Special Leave ($selectedYearKey) : 01 to 10",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "विशेष रजा (एकूण: $total • घेतलेल्या: $availed • शिल्लक: $remaining)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (remaining > 0) greenBg else orangeSoftBg
                            ) {
                                Text(
                                    text = "$remaining Left",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (remaining > 0) greenFg else orangeAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = orangeButtonBg,
                            trackColor = blueSoftBg
                        )
                    }
                }
            }

            itemsIndexed(
                items = summary.specialLeaves,
                key = { _, slot -> "sp_${selectedYearKey}_${selectedEmployeeId}_${slot.slotNumber}" }
            ) { _, slot ->
                SpecialLeaveSlotRow(
                    slot = slot,
                    isAdmin = isAdmin,
                    isLocked = summary.isLocked,
                    navyPrimary = navyPrimary,
                    orangeAccent = orangeAccent,
                    orangeSoftBg = orangeSoftBg,
                    greenFg = greenFg,
                    greenBg = greenBg,
                    cardBorder = cardBorder,
                    isDark = isDark,
                    onPickDate = {
                        val member = selectedMember ?: return@SpecialLeaveSlotRow
                        openCalendarPicker(slot.availedDate) { pickedDate ->
                            val result = PublicHolidayLeaveStore.setSpecialLeaveDate(
                                context = context,
                                yearKey = selectedYearKey,
                                employeeId = member.id,
                                slotNumber = slot.slotNumber,
                                rawDate = pickedDate
                            )
                            result.onSuccess {
                                duplicateBannerMessage = null
                                storeVersion++
                                Toast.makeText(
                                    context,
                                    "${slot.label} Saved: $pickedDate",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure { err ->
                                duplicateBannerMessage = err.message
                                Toast.makeText(context, err.message ?: "Duplicate date", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onClearDate = {
                        val member = selectedMember ?: return@SpecialLeaveSlotRow
                        PublicHolidayLeaveStore.clearSpecialLeaveDate(
                            context = context,
                            yearKey = selectedYearKey,
                            employeeId = member.id,
                            slotNumber = slot.slotNumber
                        )
                        duplicateBannerMessage = null
                        storeVersion++
                    }
                )
            }
        }
    }

    // Lock Record Confirmation Dialog
    if (showLockConfirmDialog && selectedMember != null) {
        AlertDialog(
            onDismissRequest = { showLockConfirmDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = orangeAccent)
                    Text("Lock Record (नोंद लॉक करा)?", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Text(
                    "\"${EmployeeNameMapper.toEnglishDisplayName(selectedMember.fullName)}\" यांची $selectedYearKey ची नोंद लॉक करायची का?\n\nलॉक केल्यानंतर चुकून बदल किंवा डिलीट होणे टाळले जाईल. गरज पडल्यास नंतर Unlock करता येईल.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        isRecordLockedState = true
                        PublicHolidayLeaveStore.setRecordLocked(
                            context,
                            selectedYearKey,
                            selectedMember.id,
                            true
                        )
                        showLockConfirmDialog = false
                        storeVersion++
                        Toast.makeText(context, "Record Locked 🔒", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = navyPrimary)
                ) {
                    Text("Lock Record 🔒", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLockConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add / Edit Public Holiday Dialog
    if (showHolidayDialog) {
        PublicHolidayEditorDialog(
            yearKey = selectedYearKey,
            existing = editingHoliday,
            navyPrimary = navyPrimary,
            orangeButtonBg = orangeButtonBg,
            cardBorder = cardBorder,
            onDismiss = { showHolidayDialog = false },
            onSave = { name, dateStr ->
                val result = if (editingHoliday == null) {
                    PublicHolidayLeaveStore.addPublicHoliday(context, selectedYearKey, name, dateStr)
                } else {
                    PublicHolidayLeaveStore.updatePublicHoliday(
                        context,
                        selectedYearKey,
                        editingHoliday!!.id,
                        name,
                        dateStr
                    )
                }
                result.onSuccess {
                    storeVersion++
                    showHolidayDialog = false
                    Toast.makeText(
                        context,
                        if (editingHoliday == null) "Public Holiday Added ✓" else "Public Holiday Updated ✓",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Save failed", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    // Delete Public Holiday Confirmation Dialog
    val targetDelete = deletingHoliday
    if (targetDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingHoliday = null },
            title = { Text("Delete Public Holiday?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${targetDelete.name}\" (${targetDelete.date}) ही सार्वजनिक सुट्टी आणि संबंधित कर्मचारी रजा नोंदी हटवायच्या का?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        PublicHolidayLeaveStore.deletePublicHoliday(context, selectedYearKey, targetDelete.id)
                        deletingHoliday = null
                        storeVersion++
                        Toast.makeText(context, "Public Holiday Deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingHoliday = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CompactKpiBox(
    label: String,
    value: String,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpecialLeaveSlotRow(
    slot: SpecialLeaveSlot,
    isAdmin: Boolean,
    isLocked: Boolean,
    navyPrimary: Color,
    orangeAccent: Color,
    orangeSoftBg: Color,
    greenFg: Color,
    greenBg: Color,
    cardBorder: Color,
    isDark: Boolean,
    onPickDate: () -> Unit,
    onClearDate: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = isAdmin && !isLocked) {
                AppHaptics.trigger(context)
                onPickDate()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (slot.isAvailed) orangeAccent.copy(alpha = 0.4f) else cardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (slot.isAvailed) orangeAccent else navyPrimary.copy(alpha = if (isDark) 0.85f else 0.12f)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", slot.slotNumber),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (slot.isAvailed) Color.White else if (isDark) Color.White else navyPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = slot.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val syncStatus by FirestoreSyncManager.syncStatus.collectAsState()
                        val isSpSynced = syncStatus.pendingHolidayLeavesCount == 0 && !syncStatus.isSyncing
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSpSynced) greenBg else orangeSoftBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpSynced) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    tint = if (isSpSynced) greenFg else orangeAccent,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = if (isSpSynced) "Cloud Synced ✓" else "Pending",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSpSynced) greenFg else orangeAccent
                                )
                            }
                        }
                    }
                    if (slot.isAvailed) {
                        Text(
                            text = "${slot.availedDate} • ${slot.dayEnglish} (${slot.dayMarathi})",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = orangeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Available • Tap to select date",
                            fontSize = 11.sp,
                            color = greenFg,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (slot.isAvailed) orangeSoftBg else greenBg
                ) {
                    Icon(
                        imageVector = if (slot.isAvailed) Icons.Default.Edit else Icons.Default.CalendarMonth,
                        contentDescription = if (slot.isAvailed) "Edit Date" else "Select Date",
                        tint = if (slot.isAvailed) orangeAccent else greenFg,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                if (slot.isAvailed && isAdmin && !isLocked) {
                    IconButton(
                        onClick = {
                            AppHaptics.trigger(context)
                            onClearDate()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear Special Leave",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicHolidayEditorDialog(
    yearKey: String,
    existing: PublicHoliday?,
    navyPrimary: Color,
    orangeButtonBg: Color,
    cardBorder: Color,
    onDismiss: () -> Unit,
    onSave: (name: String, dateStr: String) -> Unit
) {
    val context = LocalContext.current
    val initialDate = remember(existing, yearKey) {
        if (existing != null && existing.date.isNotBlank()) {
            existing.date
        } else {
            val targetYear = PublicHolidayLeaveStore.extractStartYear(yearKey)
            val today = LocalDate.now()
            if (today.year == targetYear) {
                String.format(Locale.US, "%02d-%02d-%04d", today.dayOfMonth, today.monthValue, today.year)
            } else {
                String.format(Locale.US, "26-01-%04d", targetYear)
            }
        }
    }
    var holidayName by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var holidayDate by remember(initialDate) { mutableStateOf(initialDate) }
    val dayDisplay = PublicHolidayLeaveStore.formatCombinedDayName(holidayDate)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Public Holiday" else "Edit Public Holiday",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = holidayName,
                    onValueChange = { holidayName = it },
                    label = { Text("Holiday Name (सुट्टीचे नाव)") },
                    placeholder = { Text("उदा. Republic Day / गणेश चतुर्थी") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            val parsed = PublicHolidayLeaveStore.parseDateOrNull(holidayDate)
                            val fallbackYear = PublicHolidayLeaveStore.extractStartYear(yearKey)
                            val initY = parsed?.year ?: fallbackYear
                            val initM = (parsed?.monthValue ?: 1) - 1
                            val initD = parsed?.dayOfMonth ?: 26
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    holidayDate = String.format(Locale.US, "%02d-%02d-%04d", d, m + 1, y)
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
                                text = "Holiday Date & Day (तारीख व वार)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (dayDisplay.isNotBlank()) "$holidayDate • $dayDisplay" else holidayDate,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Select Holiday Date",
                            tint = orangeButtonBg
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    AppHaptics.trigger(context)
                    onSave(holidayName, holidayDate)
                },
                colors = ButtonDefaults.buttonColors(containerColor = navyPrimary)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (existing == null) "Save Holiday" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
