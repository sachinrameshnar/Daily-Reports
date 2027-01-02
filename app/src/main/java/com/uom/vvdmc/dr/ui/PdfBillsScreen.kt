package com.uom.vvdmc.dr.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.core.content.edit
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.AllowanceRateStore
import com.uom.vvdmc.dr.data.DateRateOverride
import com.uom.vvdmc.dr.data.DriveFolderItem
import com.uom.vvdmc.dr.data.DriveFoldersStore
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.PublicHolidayLeaveStore
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.data.YearPeriodType
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.pdf.PdfGeneratorService
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.theme.DailyReportsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val ALL_EMPLOYEES_OPTION = "All Employees"
private const val GOOGLE_DRIVE_PACKAGE = "com.google.android.apps.docs"

private enum class PdfBillSection(
    val title: String,
    val folderTitle: String,
    val chipTitle: String,
    val badgeText: String,
    val icon: ImageVector
) {
    DAILY_REPORTS("Daily Report", "Daily Reports", "Daily", "PDF", Icons.Outlined.Description),
    OT_ALLOWANCE("OT Allowance", "OT Allowance", "OT", "PDF", Icons.Outlined.Schedule),
    FOOD_ALLOWANCE("Food Allowance", "Food Allowance", "Food", "PDF", Icons.Default.Restaurant),
    HOLIDAY_SPECIAL_LEAVE("Holiday & Leave", "Holiday & Leave", "Holiday", "PDF", Icons.Default.EventAvailable),
    YEARLY_ALLOWANCE("Yearly Paid", "Yearly Paid", "Yearly", "PDF", Icons.AutoMirrored.Outlined.ReceiptLong),
    STAFF_CHANGES("Staff Changes", "Staff Changes", "Staff", "DRIVE", Icons.Default.FolderShared)
}

private fun pdfSectionAccent(section: PdfBillSection, isDark: Boolean): Color = when (section) {
    PdfBillSection.DAILY_REPORTS -> if (isDark) Color(0xFF60A5FA) else Color(0xFF1A355B)
    PdfBillSection.OT_ALLOWANCE -> if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    PdfBillSection.FOOD_ALLOWANCE -> if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    PdfBillSection.HOLIDAY_SPECIAL_LEAVE -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    PdfBillSection.YEARLY_ALLOWANCE -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    PdfBillSection.STAFF_CHANGES -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
}

private fun openGoogleDriveFolder(context: Context, url: String) {
    AppHaptics.trigger(context)
    val cleanUrl = url.trim()
    if (!DriveFoldersStore.isValidHttpsUrl(cleanUrl)) {
        Toast.makeText(context, "वैध https:// Drive लिंक नाही.", Toast.LENGTH_SHORT).show()
        return
    }

    val uri = Uri.parse(cleanUrl)
    val driveAppIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage(GOOGLE_DRIVE_PACKAGE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
        context.startActivity(driveAppIntent)
        return
    } catch (_: ActivityNotFoundException) {
        // Drive app not installed; fall back to browser
    } catch (_: Exception) {
        // Fall back to browser
    }

    val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(browserIntent)
    } catch (_: Exception) {
        try {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "Google Drive किंवा ब्राऊझर उघडता आले नाही.", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun copyDriveLinkToClipboard(context: Context, url: String) {
    AppHaptics.trigger(context)
    val cleanUrl = url.trim()
    if (cleanUrl.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (clipboard != null) {
        clipboard.setPrimaryClip(ClipData.newPlainText("Google Drive Link", cleanUrl))
        Toast.makeText(context, "Drive लिंक कॉपी झाली!", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "लिंक कॉपी करता आली नाही.", Toast.LENGTH_SHORT).show()
    }
}

private fun shareDriveFolderLink(context: Context, folder: DriveFolderItem, displayYear: String) {
    AppHaptics.trigger(context)
    val yearSuffix = if (folder.year == DriveFoldersStore.YEAR_ALL) {
        if (displayYear.matches(Regex("\\d{4}"))) " ($displayYear)" else ""
    } else {
        " (${folder.year})"
    }
    val shareTitle = "${folder.title}$yearSuffix"
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, shareTitle)
        putExtra(Intent.EXTRA_TEXT, "$shareTitle\nGoogle Drive Link:\n${folder.url}")
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, "Share Drive Link"))
    } catch (_: Exception) {
        Toast.makeText(context, "लिंक शेअर करता आली नाही.", Toast.LENGTH_SHORT).show()
    }
}

private data class MonthlyPdfGroup(
    val sortKey: Int,
    val monthKey: String,
    val englishTitle: String,
    val marathiTitle: String,
    val reports: List<DailyReport>
)

@Composable
fun PdfBillsScreen(
    reports: List<DailyReport>,
    staffRepository: StaffRepository,
    otRate: Double,
    foodRate: Double,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    lockedEmployeeName: String? = null,
    dateRateOverrides: Map<String, List<DateRateOverride>> = emptyMap()
) {
    val context = LocalContext.current
    val visibleSections = remember {
        listOf(
            PdfBillSection.DAILY_REPORTS,
            PdfBillSection.OT_ALLOWANCE,
            PdfBillSection.FOOD_ALLOWANCE,
            PdfBillSection.HOLIDAY_SPECIAL_LEAVE,
            PdfBillSection.YEARLY_ALLOWANCE,
            PdfBillSection.STAFF_CHANGES
        )
    }
    val specialSections = remember {
        listOf(
            PdfBillSection.HOLIDAY_SPECIAL_LEAVE,
            PdfBillSection.YEARLY_ALLOWANCE,
            PdfBillSection.STAFF_CHANGES
        )
    }
    var activeSpecialPage by rememberSaveable { mutableStateOf<Int?>(null) }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = activeSpecialPage != null) {
        AppHaptics.trigger(context)
        activeSpecialPage = null
    }

    val isDark = isAppDarkTheme()
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val selectorAccentBlue = if (isDark) Color(0xFF64B5F6) else Color(0xFF1962B3)
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5A6778)
    val avatarBg = if (isDark) Color(0xFF1A324D) else Color(0xFFEDF4FF)
    val cardBorderColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    } else {
        Color(0xFFE7ECF3)
    }
    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF6F7FA)

    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    val holidayLeaveSyncVersion by FirestoreSyncManager.holidayLeaveSyncVersion.collectAsState()
    val allowancePaidSyncVersion by FirestoreSyncManager.allowancePaidSyncVersion.collectAsState()
    val settingsSyncVersion by FirestoreSyncManager.settingsSyncVersion.collectAsState()
    var yearlyStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var localDriveVersion by remember { mutableStateOf(0) }
    val canEditDrive = remember(lockedEmployeeName) {
        lockedEmployeeName == null && RoleAccessController.isAdminSession(context)
    }
    val allDriveFolders = remember(context, settingsSyncVersion, localDriveVersion) {
        DriveFoldersStore.getFolders(context)
    }
    var showAddEditDriveDialog by remember { mutableStateOf(false) }
    var editingDriveFolder by remember { mutableStateOf<DriveFolderItem?>(null) }
    var previewingDriveFolder by remember { mutableStateOf<DriveFolderItem?>(null) }
    val activeStaffList = remember(reports, staffSyncVersion) { staffRepository.getStaffList() }
    val allStaffMembers = remember(reports, staffSyncVersion) { staffRepository.getStaffMembers() }
    var empPhotosById by remember { mutableStateOf<Map<String, ImageBitmap?>>(emptyMap()) }
    LaunchedEffect(allStaffMembers, photosSyncVersion) {
        val loaded = withContext(Dispatchers.IO) {
            allStaffMembers.associate { it.id to loadEmployeePhotoBitmap(context, it.id) }
        }
        empPhotosById = loaded
    }

    fun findPhotoForEmployee(employeeName: String): ImageBitmap? {
        val clean = employeeName.trim()
        val member = allStaffMembers.find { m ->
            EmployeeNameMapper.matchesSamePerson(m.fullName, clean)
        } ?: return null
        return empPhotosById[member.id]
    }
    val employeeOptions = remember(activeStaffList, reports) {
        val list = activeStaffList.map { EmployeeNameMapper.toEnglishDisplayName(it) }.toMutableList()
        reports.forEach { report ->
            listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
                raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                    val base = EmployeeNameMapper.toEnglishDisplayName(entry.substringBefore(" (").trim())
                    if (base.isNotBlank() && list.none { EmployeeNameMapper.matchesSamePerson(it, base) }) {
                        list.add(base)
                    }
                }
            }
        }
        list.ifEmpty { listOf("Mr. Sachin Ramesh Nar") }
    }

    val normalizedLockedEmployee = remember(lockedEmployeeName) {
        lockedEmployeeName?.let { EmployeeNameMapper.toEnglishDisplayName(it) }
    }

    var selectedEmployee by rememberSaveable(normalizedLockedEmployee) {
        mutableStateOf(normalizedLockedEmployee ?: employeeOptions.first())
    }
    if (normalizedLockedEmployee != null) {
        selectedEmployee = normalizedLockedEmployee
    } else if (selectedEmployee != ALL_EMPLOYEES_OPTION && selectedEmployee !in employeeOptions) {
        selectedEmployee = employeeOptions.first()
    }
    var employeeDropdownExpanded by remember { mutableStateOf(false) }

    var selectedYearlyEmployee by rememberSaveable(normalizedLockedEmployee) {
        mutableStateOf(normalizedLockedEmployee ?: ALL_EMPLOYEES_OPTION)
    }
    if (normalizedLockedEmployee != null) {
        selectedYearlyEmployee = normalizedLockedEmployee
    } else if (selectedYearlyEmployee != ALL_EMPLOYEES_OPTION && selectedYearlyEmployee !in employeeOptions) {
        selectedYearlyEmployee = ALL_EMPLOYEES_OPTION
    }
    var yearlyEmployeeDropdownExpanded by remember { mutableStateOf(false) }

    val selectedEmployeeFilter: String? = when {
        normalizedLockedEmployee != null -> normalizedLockedEmployee
        selectedEmployee == ALL_EMPLOYEES_OPTION -> null
        else -> selectedEmployee
    }
    val selectedYearlyEmployeeFilter: String? = when {
        normalizedLockedEmployee != null -> normalizedLockedEmployee
        selectedYearlyEmployee == ALL_EMPLOYEES_OPTION -> null
        else -> selectedYearlyEmployee
    }

    val monthlyGroups = remember(reports) {
        reports
            .groupBy { parseMonthSortInfo(it.date) }
            .entries
            .sortedByDescending { it.key.sortKey }
            .map { (info, monthReports) ->
                MonthlyPdfGroup(
                    sortKey = info.sortKey,
                    monthKey = info.monthKey,
                    englishTitle = info.englishTitle,
                    marathiTitle = info.marathiTitle,
                    reports = monthReports.sortedBy { normalizeDigits(it.date) }
                )
            }
    }

    val currentYearInt = remember { LocalDate.now().year }
    val reportYears = remember(monthlyGroups) {
        monthlyGroups.map { it.sortKey / 100 }.distinct().sortedDescending()
    }
    val holidayYearOptions = remember(holidayLeaveSyncVersion, reportYears, currentYearInt) {
        reportYears.ifEmpty { listOf(currentYearInt) }.map {
            PublicHolidayLeaveStore.formatCalendarYearKey(it)
        }
    }
    val availableYears = remember(reportYears, currentYearInt) {
        reportYears.ifEmpty { listOf(currentYearInt) }
    }
    val latestReportYearKey = remember(availableYears) {
        availableYears.first().toString()
    }
    var selectedYearKey by rememberSaveable {
        mutableStateOf(latestReportYearKey)
    }
    LaunchedEffect(availableYears) {
        if (selectedYearKey != "ALL" && selectedYearKey.toIntOrNull() !in availableYears) {
            selectedYearKey = latestReportYearKey
        }
    }
    var yearDropdownExpanded by remember { mutableStateOf(false) }

    val filteredMonthlyGroups = remember(monthlyGroups, selectedYearKey) {
        if (selectedYearKey == "ALL") {
            monthlyGroups
        } else {
            val selectedYear = selectedYearKey.toIntOrNull() ?: currentYearInt
            monthlyGroups.filter { it.sortKey / 100 == selectedYear }
        }
    }
    val yearlyReportYears = remember(monthlyGroups, selectedYearKey, currentYearInt) {
        if (selectedYearKey == "ALL") {
            reportYears
        } else {
            val selectedYear = selectedYearKey.toIntOrNull() ?: currentYearInt
            listOf(selectedYear)
        }
    }

    var expandedMonthKey by rememberSaveable(selectedYearKey) {
        mutableStateOf<String?>(null)
    }
    var userToggledAccordion by rememberSaveable(selectedYearKey) {
        mutableStateOf(false)
    }
    val effectiveExpandedMonthKey = if (userToggledAccordion) {
        expandedMonthKey
    } else {
        filteredMonthlyGroups.firstOrNull()?.monthKey
    }

    val lockedStaffMember = remember(allStaffMembers, normalizedLockedEmployee) {
        if (normalizedLockedEmployee.isNullOrBlank()) {
            null
        } else {
            allStaffMembers.firstOrNull {
                EmployeeNameMapper.matchesSamePerson(it.fullName, normalizedLockedEmployee)
            } ?: StaffMember(
                id = normalizedLockedEmployee,
                fullName = normalizedLockedEmployee,
                employeeNo = ""
            )
        }
    }

    var selectedHolidayYearKey by rememberSaveable {
        mutableStateOf("AUTO")
    }
    var holidayYearDropdownExpanded by remember { mutableStateOf(false) }

    val holidayYearsForDisplay = remember(
        holidayYearOptions,
        selectedYearKey,
        selectedHolidayYearKey,
        currentYearInt
    ) {
        if (selectedHolidayYearKey != "AUTO" && selectedHolidayYearKey in holidayYearOptions) {
            listOf(selectedHolidayYearKey)
        } else if (selectedYearKey == "ALL") {
            holidayYearOptions.sortedByDescending { PublicHolidayLeaveStore.extractStartYear(it) }
        } else {
            val selectedYear = selectedYearKey.toIntOrNull() ?: currentYearInt
            listOf(PublicHolidayLeaveStore.formatCalendarYearKey(selectedYear))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Consistent Top Header Bar with Menu Button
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
                text = "PDF Bills",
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

        // PY4 — Year Switcher Bar (switches full year with month-wise stack below)
        PdfYearSwitcherBar(
            selectedYearKey = selectedYearKey,
            availableYears = availableYears,
            dropdownExpanded = yearDropdownExpanded,
            onDropdownExpandChange = { yearDropdownExpanded = it },
            onSelectYearKey = { newKey ->
                selectedYearKey = newKey
                yearDropdownExpanded = false
            },
            isDark = isDark,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
        )

        val activeYearDisplay = remember(selectedYearKey) {
            if (selectedYearKey == "ALL") "All Years" else "Year $selectedYearKey"
        }
        val targetHolidayStaffMembers = remember(lockedStaffMember, selectedEmployeeFilter, allStaffMembers) {
            if (lockedStaffMember != null) {
                listOf(lockedStaffMember)
            } else if (!selectedEmployeeFilter.isNullOrBlank()) {
                val match = allStaffMembers.firstOrNull {
                    EmployeeNameMapper.matchesSamePerson(it.fullName, selectedEmployeeFilter)
                } ?: StaffMember(id = selectedEmployeeFilter, fullName = selectedEmployeeFilter, employeeNo = "")
                listOf(match)
            } else {
                allStaffMembers.filter { it.isActive }.ifEmpty { allStaffMembers }
            }
        }
        val yearlySummariesByYear = remember(
            reports,
            yearlyReportYears,
            otRate,
            foodRate,
            selectedYearlyEmployeeFilter,
            allowancePaidSyncVersion,
            staffSyncVersion,
            dateRateOverrides
        ) {
            yearlyReportYears.associateWith { year ->
                PdfGeneratorService.buildYearlyPaidSummaries(
                    context = context,
                    reports = reports,
                    year = year,
                    otRate = otRate,
                    foodRate = foodRate,
                    employeeNameFilter = selectedYearlyEmployeeFilter
                )
            }
        }

        // PY4 — 3 Yearly Quick Section Pills (Holiday | Yearly | Drive)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Py4QuickSectionButton(
                label = "Holiday",
                icon = Icons.Default.EventAvailable,
                isSelected = activeSpecialPage == 0,
                lightBg = Color(0xFFECFDF5),
                lightBorder = Color(0xFFA7F3D0),
                lightFg = Color(0xFF065F46),
                lightIcon = Color(0xFF059669),
                darkBg = Color(0xFF064E3B),
                darkBorder = Color(0xFF059669),
                darkFg = Color(0xFFA7F3D0),
                isDark = isDark,
                onClick = {
                    activeSpecialPage = if (activeSpecialPage == 0) null else 0
                },
                modifier = Modifier.weight(1f)
            )
            Py4QuickSectionButton(
                label = "Yearly",
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                isSelected = activeSpecialPage == 1,
                lightBg = Color(0xFFF5F3FF),
                lightBorder = Color(0xFFDDD6FE),
                lightFg = Color(0xFF5B21B6),
                lightIcon = Color(0xFF7C3AED),
                darkBg = Color(0xFF2E1065),
                darkBorder = Color(0xFF7C3AED),
                darkFg = Color(0xFFDDD6FE),
                isDark = isDark,
                onClick = {
                    activeSpecialPage = if (activeSpecialPage == 1) null else 1
                },
                modifier = Modifier.weight(1f)
            )
            Py4QuickSectionButton(
                label = "Drive",
                icon = Icons.Default.FolderShared,
                isSelected = activeSpecialPage == 2,
                lightBg = Color(0xFFF0FDFA),
                lightBorder = Color(0xFF99F6E4),
                lightFg = Color(0xFF115E59),
                lightIcon = Color(0xFF0F766E),
                darkBg = Color(0xFF134E4A),
                darkBorder = Color(0xFF0F766E),
                darkFg = Color(0xFF99F6E4),
                isDark = isDark,
                onClick = {
                    activeSpecialPage = if (activeSpecialPage == 2) null else 2
                },
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedContent(
            targetState = activeSpecialPage != null,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "py4_view_transition",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { isSpecialOpen ->
            if (!isSpecialOpen) {
                if (filteredMonthlyGroups.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (monthlyGroups.isEmpty()) {
                                        "कोणताही अहवाल उपलब्ध नाही"
                                    } else {
                                        "$activeYearDisplay साठी अहवाल उपलब्ध नाही"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (monthlyGroups.isEmpty()) {
                                        "PDF पाहण्यासाठी प्रथम Daily Entry मध्ये दैनिक अहवाल जतन करा."
                                    } else {
                                        "कृपया वरून दुसरे वर्ष किंवा 'All Years' निवडा."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (lockedEmployeeName == null) {
                            item(key = "py4_employee_selector") {
                                PdfEmployeeSelectorCard(
                                    selectedEmployee = selectedEmployee,
                                    isCombinedSelected = selectedEmployeeFilter == null,
                                    employeePhoto = selectedEmployeeFilter?.let { findPhotoForEmployee(it) },
                                    employeeOptions = employeeOptions,
                                    expanded = employeeDropdownExpanded,
                                    onExpandChange = { employeeDropdownExpanded = it },
                                    onSelectEmployee = {
                                        selectedEmployee = it
                                        employeeDropdownExpanded = false
                                    },
                                    accentBlue = selectorAccentBlue,
                                    labelMuted = labelMuted,
                                    avatarBg = avatarBg,
                                    cardBorderColor = cardBorderColor
                                )
                            }
                        }

                        items(
                            items = filteredMonthlyGroups,
                            key = { "py4_month_${it.sortKey}" }
                        ) { group ->
                            val isExpanded = effectiveExpandedMonthKey == group.monthKey
                            val daysCount = group.reports.size
                            val totalPages = ((daysCount + 1) / 2) + 1
                            val otCount = countMonthOtDuties(group.reports, selectedEmployeeFilter)
                            val otAmount = calculateMonthOtAmount(
                                reports = group.reports,
                                defaultOtRate = otRate,
                                overridesMap = dateRateOverrides,
                                employeeFilter = selectedEmployeeFilter
                            )
                            val foodAmount = calculateMonthFoodAmount(
                                reports = group.reports,
                                defaultFoodRate = foodRate,
                                overridesMap = dateRateOverrides,
                                employeeFilter = selectedEmployeeFilter
                            )

                            Py4MonthAccordionCard(
                                group = group,
                                isExpanded = isExpanded,
                                daysCount = daysCount,
                                totalPages = totalPages,
                                otCount = otCount,
                                otAmount = otAmount,
                                foodAmount = foodAmount,
                                isDark = isDark,
                                cardBorderColor = cardBorderColor,
                                onToggleExpand = {
                                    userToggledAccordion = true
                                    expandedMonthKey = if (isExpanded) null else group.monthKey
                                },
                                onViewDaily = {
                                    PdfGeneratorService.generateAndOpenMonthlyPdf(context, group.reports)
                                },
                                onShareDaily = {
                                    PdfGeneratorService.generateAndShareMonthlyPdf(context, group.reports)
                                },
                                onDownloadDaily = {
                                    PdfGeneratorService.generateAndDownloadMonthlyPdf(context, group.reports)
                                },
                                onViewOt = {
                                    PdfGeneratorService.generateAndOpenOtAllowancePdf(
                                        context, group.reports, otRate, selectedEmployeeFilter, showSummaryForAll = false
                                    )
                                },
                                onShareOt = {
                                    PdfGeneratorService.generateAndShareOtAllowancePdf(
                                        context, group.reports, otRate, selectedEmployeeFilter, showSummaryForAll = false
                                    )
                                },
                                onDownloadOt = {
                                    PdfGeneratorService.generateAndDownloadOtAllowancePdf(
                                        context, group.reports, otRate, selectedEmployeeFilter, showSummaryForAll = false
                                    )
                                },
                                onViewFood = {
                                    PdfGeneratorService.generateAndOpenFoodAllowancePdf(
                                        context, group.reports, foodRate, selectedEmployeeFilter, showSummaryForAll = false
                                    )
                                },
                                onShareFood = {
                                    PdfGeneratorService.generateAndShareFoodAllowancePdf(
                                        context, group.reports, foodRate, selectedEmployeeFilter, showSummaryForAll = false
                                    )
                                },
                                onDownloadFood = {
                                    PdfGeneratorService.generateAndDownloadFoodAllowancePdf(
                                        context, group.reports, foodRate, selectedEmployeeFilter, showSummaryForAll = false
                                    )
                                }
                            )
                        }
                    }
                }
            } else {
                val pagerState = rememberPagerState(
                    initialPage = (activeSpecialPage ?: 0).coerceIn(0, specialSections.lastIndex),
                    pageCount = { specialSections.size }
                )
                PagerSwipeHaptics(pagerState)
                LaunchedEffect(pagerState.currentPage) {
                    activeSpecialPage = pagerState.currentPage
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    AppHaptics.trigger(context)
                                    activeSpecialPage = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Months",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Months",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        val currentSection = specialSections[pagerState.currentPage]
                        Text(
                            text = currentSection.folderTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = pdfSectionAccent(currentSection, isDark),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { pageIndex ->
                        val section = specialSections[pageIndex]

                        val hasItemsForSection = when (section) {
                            PdfBillSection.YEARLY_ALLOWANCE -> reports.isNotEmpty() && yearlyReportYears.isNotEmpty()
                            PdfBillSection.HOLIDAY_SPECIAL_LEAVE -> targetHolidayStaffMembers.isNotEmpty() && holidayYearsForDisplay.isNotEmpty()
                            PdfBillSection.STAFF_CHANGES -> true
                            else -> filteredMonthlyGroups.isNotEmpty()
                        }

            if (!hasItemsForSection) {
                val emptyTitle = if (monthlyGroups.isEmpty()) {
                    "कोणताही अहवाल उपलब्ध नाही"
                } else {
                    "$activeYearDisplay साठी अहवाल उपलब्ध नाही"
                }
                val emptySubtitle = if (monthlyGroups.isEmpty()) {
                    "${section.title} PDF पाहण्यासाठी प्रथम Daily Entry मध्ये दैनिक अहवाल जतन करा."
                } else {
                    "कृपया वरून दुसरे वर्ष किंवा 'All Years' निवडा."
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = emptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = emptySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val showEmployeeSelector = lockedEmployeeName == null &&
                        (section == PdfBillSection.OT_ALLOWANCE ||
                            section == PdfBillSection.FOOD_ALLOWANCE ||
                            section == PdfBillSection.HOLIDAY_SPECIAL_LEAVE ||
                            section == PdfBillSection.YEARLY_ALLOWANCE)
                    if (showEmployeeSelector) {
                        val isYearlyTab = section == PdfBillSection.YEARLY_ALLOWANCE
                        val selectorEmp = if (isYearlyTab) selectedYearlyEmployee else selectedEmployee
                        val selectorFilter = if (isYearlyTab) selectedYearlyEmployeeFilter else selectedEmployeeFilter
                        val selectorExpanded = if (isYearlyTab) yearlyEmployeeDropdownExpanded else employeeDropdownExpanded
                        item(key = "${section.name}_employee_selector") {
                            PdfEmployeeSelectorCard(
                                selectedEmployee = selectorEmp,
                                isCombinedSelected = selectorFilter == null,
                                employeePhoto = selectorFilter?.let { findPhotoForEmployee(it) },
                                employeeOptions = employeeOptions,
                                expanded = selectorExpanded,
                                onExpandChange = {
                                    if (isYearlyTab) {
                                        yearlyEmployeeDropdownExpanded = it
                                    } else {
                                        employeeDropdownExpanded = it
                                    }
                                },
                                onSelectEmployee = {
                                    if (isYearlyTab) {
                                        selectedYearlyEmployee = it
                                        yearlyEmployeeDropdownExpanded = false
                                    } else {
                                        selectedEmployee = it
                                        employeeDropdownExpanded = false
                                    }
                                },
                                accentBlue = selectorAccentBlue,
                                labelMuted = labelMuted,
                                avatarBg = avatarBg,
                                cardBorderColor = cardBorderColor
                            )
                        }
                    }

                    if (section == PdfBillSection.HOLIDAY_SPECIAL_LEAVE) {
                        item(key = "${section.name}_year_mode_card") {
                            HolidayYearModeSelectorCard(
                                selectedYearKey = selectedHolidayYearKey,
                                yearOptions = holidayYearOptions,
                                dropdownExpanded = holidayYearDropdownExpanded,
                                onDropdownExpandChange = { holidayYearDropdownExpanded = it },
                                onSelectYearKey = { key ->
                                    selectedHolidayYearKey = key
                                    holidayYearDropdownExpanded = false
                                },
                                accentBlue = selectorAccentBlue,
                                cardBorderColor = cardBorderColor
                            )
                        }
                        targetHolidayStaffMembers.forEach { staffMember ->
                            items(holidayYearsForDisplay, key = { "${section.name}_holiday_${staffMember.id}_$it" }) { yearKey ->
                                val summary = remember(yearKey, staffMember, holidayLeaveSyncVersion) {
                                    PublicHolidayLeaveStore.getEmployeeSummary(context, yearKey, staffMember)
                                }
                                val phAvailed = summary.holidays.count { it.isAvailed }
                                val yearLabel = "Calendar Year $yearKey"
                                MonthlyPdfBillCard(
                                    monthTitle = yearLabel,
                                    summaryBadge = "PH $phAvailed/${summary.holidays.size} · SL ${summary.availedSpecialLeaves}/${summary.totalSpecialLeaves}",
                                    cardTitle = "Public Holiday & Special Leave",
                                    cardSubtitle = "${EmployeeNameMapper.toEnglishDisplayName(summary.employeeName)} · ${summary.remainingSpecialLeaves} SL Remaining",
                                    leadingTint = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                    railTopColor = if (isDark) Color(0xFF064E3B) else Color(0xFF065F46),
                                    railBottomColor = if (isDark) Color(0xFF0F766E) else Color(0xFF059669),
                                    onViewPdf = {
                                        PdfGeneratorService.generateAndOpenPublicHolidaySpecialLeavePdf(
                                            context = context,
                                            summary = summary
                                        )
                                    },
                                    onSharePdf = {
                                        PdfGeneratorService.generateAndSharePublicHolidaySpecialLeavePdf(
                                            context = context,
                                            summary = summary
                                        )
                                    },
                                    onDownloadPdf = {
                                        PdfGeneratorService.generateAndDownloadPublicHolidaySpecialLeavePdf(
                                            context = context,
                                            summary = summary
                                        )
                                    }
                                )
                            }
                        }
                    } else if (section == PdfBillSection.YEARLY_ALLOWANCE) {
                        yearlyReportYears.forEach { year ->
                            val yearlySummaries = yearlySummariesByYear[year].orEmpty()

                            val totalPaidAll = yearlySummaries.sumOf { it.paidGrandTotal }
                            val totalPendingAll = yearlySummaries.sumOf { it.unpaidGrandTotal }
                            val totalYearlyAll = yearlySummaries.sumOf { it.yearlyGrandTotal }
                            val pendingEmpCount = yearlySummaries.count { it.unpaidGrandTotal > 0 }
                            val paidEmpCount = yearlySummaries.count { it.activeMonthsCount > 0 && it.unpaidGrandTotal == 0 }

                            val filteredSummaries = if (yearlySummaries.size > 1 && normalizedLockedEmployee == null) {
                                when (yearlyStatusFilter) {
                                    "PENDING" -> yearlySummaries.filter { it.unpaidGrandTotal > 0 }
                                    "PAID" -> yearlySummaries.filter { it.activeMonthsCount > 0 && it.unpaidGrandTotal == 0 }
                                    else -> yearlySummaries
                                }
                            } else {
                                yearlySummaries
                            }

                            item(key = "${section.name}_yearly_header_$year") {
                                MonthlyPdfBillCard(
                                    monthTitle = "Yearly Report $year",
                                    summaryBadge = when {
                                        normalizedLockedEmployee != null -> if (totalPendingAll > 0) "₹${formatYearlyInr(totalPendingAll)} Pending" else "All Paid"
                                        selectedYearlyEmployeeFilter != null -> if (totalPendingAll > 0) "₹${formatYearlyInr(totalPendingAll)} Pending" else "All Paid"
                                        else -> "${yearlySummaries.size} Employees"
                                    },
                                    cardTitle = "OT & FOOD $year Register PDF",
                                    cardSubtitle = when {
                                        normalizedLockedEmployee != null -> "$normalizedLockedEmployee · Paid / Unpaid Table"
                                        selectedYearlyEmployeeFilter != null -> "$selectedYearlyEmployeeFilter · Single Page Register"
                                        else -> "Summary + ${yearlySummaries.size} Individual Employee Sheets"
                                    },
                                    leadingTint = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4338CA),
                                    railTopColor = if (isDark) Color(0xFF1E1B4B) else Color(0xFF312E81),
                                    railBottomColor = if (isDark) Color(0xFF4338CA) else Color(0xFF4F46E5),
                                    onViewPdf = {
                                        PdfGeneratorService.generateAndOpenYearlyPaidUnpaidPdf(
                                            context = context,
                                            reports = reports,
                                            year = year,
                                            otRate = otRate,
                                            foodRate = foodRate,
                                            employeeNameFilter = selectedYearlyEmployeeFilter
                                        )
                                    },
                                    onSharePdf = {
                                        PdfGeneratorService.generateAndShareYearlyPaidUnpaidPdf(
                                            context = context,
                                            reports = reports,
                                            year = year,
                                            otRate = otRate,
                                            foodRate = foodRate,
                                            employeeNameFilter = selectedYearlyEmployeeFilter
                                        )
                                    },
                                    onDownloadPdf = {
                                        PdfGeneratorService.generateAndDownloadYearlyPaidUnpaidPdf(
                                            context = context,
                                            reports = reports,
                                            year = year,
                                            otRate = otRate,
                                            foodRate = foodRate,
                                            employeeNameFilter = selectedYearlyEmployeeFilter
                                        )
                                    }
                                )
                            }

                            if (normalizedLockedEmployee == null && yearlySummaries.size > 1) {
                                item(key = "${section.name}_yearly_admin_overview_$year") {
                                    YearlyAdminOverviewBar(
                                        totalPaid = totalPaidAll,
                                        totalPending = totalPendingAll,
                                        totalYearly = totalYearlyAll,
                                        allCount = yearlySummaries.size,
                                        pendingCount = pendingEmpCount,
                                        paidCount = paidEmpCount,
                                        selectedFilter = yearlyStatusFilter,
                                        onSelectFilter = { yearlyStatusFilter = it }
                                    )
                                }
                            }

                            if (filteredSummaries.isEmpty()) {
                                item(key = "${section.name}_yearly_empty_filter_$year") {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, cardBorderColor)
                                    ) {
                                        Text(
                                            text = if (yearlyStatusFilter == "PENDING") {
                                                "सर्व कर्मचाऱ्यांचे भत्ते पूर्ण भरले आहेत! कोणतीही थकबाकी नाही."
                                            } else {
                                                "सध्या या फिल्टरसाठी कोणतेही कर्मचारी उपलब्ध नाहीत."
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp)
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = filteredSummaries,
                                    key = { "${section.name}_yearly_card_${year}_${it.employeeRawName}" }
                                ) { empSummary ->
                                    val isSingleOrSmallList = filteredSummaries.size <= 5 || normalizedLockedEmployee != null
                                    YearlyOtFoodRegisterCard(
                                        summary = empSummary,
                                        initiallyExpanded = isSingleOrSmallList,
                                        showCollapsibleHeader = normalizedLockedEmployee == null && yearlySummaries.size > 1,
                                        onViewPdf = {
                                            PdfGeneratorService.generateAndOpenYearlyPaidUnpaidPdf(
                                                context = context,
                                                reports = reports,
                                                year = year,
                                                otRate = otRate,
                                                foodRate = foodRate,
                                                employeeNameFilter = empSummary.employeeRawName
                                            )
                                        },
                                        onSharePdf = {
                                            PdfGeneratorService.generateAndShareYearlyPaidUnpaidPdf(
                                                context = context,
                                                reports = reports,
                                                year = year,
                                                otRate = otRate,
                                                foodRate = foodRate,
                                                employeeNameFilter = empSummary.employeeRawName
                                            )
                                        },
                                        onDownloadPdf = {
                                            PdfGeneratorService.generateAndDownloadYearlyPaidUnpaidPdf(
                                                context = context,
                                                reports = reports,
                                                year = year,
                                                otRate = otRate,
                                                foodRate = foodRate,
                                                employeeNameFilter = empSummary.employeeRawName
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    } else if (section == PdfBillSection.STAFF_CHANGES) {
                        val visibleDriveFolders = DriveFoldersStore.filterForYear(allDriveFolders, selectedYearKey)
                        val effectiveDriveYear = if (selectedYearKey == DriveFoldersStore.YEAR_ALL) {
                            latestReportYearKey
                        } else {
                            selectedYearKey
                        }
                        val tealAccent = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)

                        item(key = "drive_section_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (selectedYearKey == DriveFoldersStore.YEAR_ALL) {
                                        "Drive Folders (${visibleDriveFolders.size})"
                                    } else {
                                        "Drive Folders • $selectedYearKey (${visibleDriveFolders.size})"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canEditDrive) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = tealAccent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                AppHaptics.trigger(context)
                                                editingDriveFolder = null
                                                showAddEditDriveDialog = true
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add Drive Folder",
                                                tint = if (isDark) Color(0xFF042F2E) else Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Add",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFF042F2E) else Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (visibleDriveFolders.isEmpty()) {
                            item(key = "drive_empty_$selectedYearKey") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isDark) Color(0xFF0F2D2B) else Color(0xFFE6FAF7)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 26.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FolderShared,
                                            contentDescription = null,
                                            tint = tealAccent,
                                            modifier = Modifier.size(38.dp)
                                        )
                                        Text(
                                            text = "$activeYearDisplay साठी Drive फोल्डर उपलब्ध नाही",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        if (canEditDrive) {
                                            Button(
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    editingDriveFolder = null
                                                    showAddEditDriveDialog = true
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = tealAccent,
                                                    contentColor = if (isDark) Color(0xFF042F2E) else Color.White
                                                )
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Add Drive Folder", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(
                                items = visibleDriveFolders,
                                key = { "drive_card_${it.id}" }
                            ) { folder ->
                                DriveFolderBannerCard(
                                    folder = folder,
                                    isDark = isDark,
                                    cardBorderColor = cardBorderColor,
                                    canEdit = canEditDrive,
                                    onOpenDrive = { openGoogleDriveFolder(context, folder.url) },
                                    onPreviewInApp = {
                                        AppHaptics.trigger(context)
                                        previewingDriveFolder = folder
                                    },
                                    onCopyLink = { copyDriveLinkToClipboard(context, folder.url) },
                                    onShareLink = { shareDriveFolderLink(context, folder, effectiveDriveYear) },
                                    onEdit = {
                                        AppHaptics.trigger(context)
                                        editingDriveFolder = folder
                                        showAddEditDriveDialog = true
                                    }
                                )
                            }
                        }
                    } else {
                        items(filteredMonthlyGroups, key = { "${section.name}_${it.sortKey}" }) { group ->
                            when (section) {
                                PdfBillSection.DAILY_REPORTS -> {
                                    val totalPages = ((group.reports.size + 1) / 2) + 1
                                    val dayWord = if (group.reports.size == 1) "Day" else "Days"
                                    val pageWord = if (totalPages == 1) "Page" else "Pages"
                                    val reportWord = if (group.reports.size == 1) "Report" else "Reports"
                                    MonthlyPdfBillCard(
                                        monthTitle = group.englishTitle,
                                        summaryBadge = "${group.reports.size} $dayWord · $totalPages $pageWord",
                                        cardTitle = "Daily Report",
                                        cardSubtitle = "${group.englishTitle} · ${group.reports.size} $reportWord",
                                        leadingTint = if (isDark) Color(0xFF93C5FD) else Color(0xFF1A355B),
                                        railTopColor = if (isDark) Color(0xFF0B1E33) else Color(0xFF0E2A47),
                                        railBottomColor = if (isDark) Color(0xFF1B3B63) else Color(0xFF1A355B),
                                        onViewPdf = {
                                            PdfGeneratorService.generateAndOpenMonthlyPdf(context, group.reports)
                                        },
                                        onSharePdf = {
                                            PdfGeneratorService.generateAndShareMonthlyPdf(context, group.reports)
                                        },
                                        onDownloadPdf = {
                                            PdfGeneratorService.generateAndDownloadMonthlyPdf(context, group.reports)
                                        }
                                    )
                                }

                                PdfBillSection.OT_ALLOWANCE -> {
                                    val otCount = countMonthOtDuties(group.reports, selectedEmployeeFilter)
                                    val totalOtAmount = calculateMonthOtAmount(
                                        reports = group.reports,
                                        defaultOtRate = otRate,
                                        overridesMap = dateRateOverrides,
                                        employeeFilter = selectedEmployeeFilter
                                    )
                                    val subtitlePrefix = if (lockedEmployeeName != null) {
                                        group.englishTitle
                                    } else {
                                        selectedEmployeeFilter ?: "All Employees"
                                    }
                                    MonthlyPdfBillCard(
                                        monthTitle = group.englishTitle,
                                        summaryBadge = "$otCount OT · ₹$totalOtAmount",
                                        cardTitle = "OT Allowance Report",
                                        cardSubtitle = "$subtitlePrefix · $otCount OT Entries",
                                        leadingTint = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1),
                                        railTopColor = if (isDark) Color(0xFF0B1E33) else Color(0xFF0E2A47),
                                        railBottomColor = if (isDark) Color(0xFF0369A1) else Color(0xFF0288D1),
                                        onViewPdf = {
                                            PdfGeneratorService.generateAndOpenOtAllowancePdf(
                                                context,
                                                group.reports,
                                                otRate,
                                                selectedEmployeeFilter,
                                                showSummaryForAll = false
                                            )
                                        },
                                        onSharePdf = {
                                            PdfGeneratorService.generateAndShareOtAllowancePdf(
                                                context,
                                                group.reports,
                                                otRate,
                                                selectedEmployeeFilter,
                                                showSummaryForAll = false
                                            )
                                        },
                                        onDownloadPdf = {
                                            PdfGeneratorService.generateAndDownloadOtAllowancePdf(
                                                context,
                                                group.reports,
                                                otRate,
                                                selectedEmployeeFilter,
                                                showSummaryForAll = false
                                            )
                                        }
                                    )
                                }

                                PdfBillSection.FOOD_ALLOWANCE -> {
                                    val otCount = countMonthOtDuties(group.reports, selectedEmployeeFilter)
                                    val totalFoodAmount = calculateMonthFoodAmount(
                                        reports = group.reports,
                                        defaultFoodRate = foodRate,
                                        overridesMap = dateRateOverrides,
                                        employeeFilter = selectedEmployeeFilter
                                    )
                                    val subtitlePrefix = if (lockedEmployeeName != null) {
                                        group.englishTitle
                                    } else {
                                        selectedEmployeeFilter ?: "All Employees"
                                    }
                                    MonthlyPdfBillCard(
                                        monthTitle = group.englishTitle,
                                        summaryBadge = "$otCount OT · ₹$totalFoodAmount",
                                        cardTitle = "Food Allowance Report",
                                        cardSubtitle = "$subtitlePrefix · $otCount OT Entries",
                                        leadingTint = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C),
                                        railTopColor = if (isDark) Color(0xFF5A1E0B) else Color(0xFF7C2D12),
                                        railBottomColor = if (isDark) Color(0xFFC2410C) else Color(0xFFEA580C),
                                        onViewPdf = {
                                            PdfGeneratorService.generateAndOpenFoodAllowancePdf(
                                                context,
                                                group.reports,
                                                foodRate,
                                                selectedEmployeeFilter,
                                                showSummaryForAll = false
                                            )
                                        },
                                        onSharePdf = {
                                            PdfGeneratorService.generateAndShareFoodAllowancePdf(
                                                context,
                                                group.reports,
                                                foodRate,
                                                selectedEmployeeFilter,
                                                showSummaryForAll = false
                                            )
                                        },
                                        onDownloadPdf = {
                                            PdfGeneratorService.generateAndDownloadFoodAllowancePdf(
                                                context,
                                                group.reports,
                                                foodRate,
                                                selectedEmployeeFilter,
                                                showSummaryForAll = false
                                            )
                                        }
                                    )
                                }

                                else -> Unit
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

    if (canEditDrive && showAddEditDriveDialog) {
        val dialogYearOptions = remember(availableYears, currentYearInt) {
            (availableYears + currentYearInt + (currentYearInt + 1))
                .distinct()
                .sortedDescending()
                .map { it.toString() }
        }
        val initialYear = editingDriveFolder?.year ?: if (selectedYearKey.matches(Regex("\\d{4}"))) {
            selectedYearKey
        } else {
            DriveFoldersStore.YEAR_ALL
        }
        DriveFolderEditDialog(
            existingFolder = editingDriveFolder,
            defaultYear = initialYear,
            yearOptions = dialogYearOptions,
            isDark = isDark,
            onDismiss = {
                showAddEditDriveDialog = false
                editingDriveFolder = null
            },
            onSave = { title, year, url ->
                val savedJson = DriveFoldersStore.upsertFolder(
                    context = context,
                    id = editingDriveFolder?.id,
                    title = title,
                    year = year,
                    url = url
                )
                localDriveVersion++
                showAddEditDriveDialog = false
                editingDriveFolder = null
                FirestoreSyncManager.runWithSaveToast(context, "Drive Folder Saved") { onCloudResult ->
                    FirestoreSyncManager.pushDriveFolders(savedJson, onCloudResult)
                }
            },
            onDelete = { folderId ->
                val updatedJson = DriveFoldersStore.deleteFolder(context, folderId)
                localDriveVersion++
                showAddEditDriveDialog = false
                editingDriveFolder = null
                FirestoreSyncManager.runWithSaveToast(context, "Drive Folder Deleted") { onCloudResult ->
                    FirestoreSyncManager.pushDriveFolders(updatedJson, onCloudResult)
                }
            }
        )
    }

    previewingDriveFolder?.let { folder ->
        DriveWebViewPreviewDialog(
            folder = folder,
            isDark = isDark,
            onOpenExternal = { openGoogleDriveFolder(context, folder.url) },
            onDismiss = { previewingDriveFolder = null }
        )
    }
}

@Composable
private fun DriveFolderBannerCard(
    folder: DriveFolderItem,
    isDark: Boolean,
    cardBorderColor: Color,
    canEdit: Boolean,
    onOpenDrive: () -> Unit,
    onPreviewInApp: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit,
    onEdit: () -> Unit
) {
    val context = LocalContext.current
    val isAllYears = folder.year == DriveFoldersStore.YEAR_ALL
    val yearBadgeText = if (isAllYears) "ALL" else folder.year
    val railColors = if (isAllYears) {
        if (isDark) listOf(Color(0xFF0A3A36), Color(0xFF0F766E)) else listOf(Color(0xFF115E59), Color(0xFF0F766E))
    } else {
        if (isDark) listOf(Color(0xFF082F49), Color(0xFF0369A1)) else listOf(Color(0xFF0C4A6E), Color(0xFF0284C7))
    }
    val accent = if (isAllYears) {
        if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
    } else {
        if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    }
    val openBtnTextColor = if (isDark) Color(0xFF042F2E) else Color.White
    val iconTileBg = accent.copy(alpha = if (isDark) 0.18f else 0.11f)

    // DF2 — Left Banner Card (Matches All Records, E8, D1 & PB1)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                AppHaptics.trigger(context)
                onOpenDrive()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 1.dp else 2.dp),
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left Full-Height Drive Year Banner Rail
            Column(
                modifier = Modifier
                    .width(70.dp)
                    .fillMaxHeight()
                    .background(Brush.verticalGradient(railColors)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderShared,
                        contentDescription = folder.title,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = yearBadgeText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.24f))
                        .padding(vertical = 3.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "DRIVE",
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Right Content + Action Bar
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
                    Text(
                        text = folder.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (canEdit) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF1F5F9)
                                )
                                .clickable {
                                    AppHaptics.trigger(context)
                                    onEdit()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit ${folder.title}",
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = accent,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onOpenDrive()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = openBtnTextColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Open Drive",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = openBtnTextColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(iconTileBg)
                            .clickable {
                                AppHaptics.trigger(context)
                                onPreviewInApp()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = "Preview in App",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(iconTileBg)
                            .clickable {
                                AppHaptics.trigger(context)
                                onCopyLink()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Link",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(iconTileBg)
                            .clickable {
                                AppHaptics.trigger(context)
                                onShareLink()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Link",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DriveFolderEditDialog(
    existingFolder: DriveFolderItem?,
    defaultYear: String,
    yearOptions: List<String>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, year: String, url: String) -> Unit,
    onDelete: (folderId: String) -> Unit
) {
    val context = LocalContext.current
    val isEditing = existingFolder != null
    var title by remember(existingFolder) { mutableStateOf(existingFolder?.title.orEmpty()) }
    var selectedYear by remember(existingFolder, defaultYear) { mutableStateOf(defaultYear) }
    var url by remember(existingFolder) { mutableStateOf(existingFolder?.url.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val tealAccent = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)

    if (showDeleteConfirm && existingFolder != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Drive Folder?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${existingFolder.title}\" हे फोल्डर यादीतून काढून टाकायचे का?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        AppHaptics.trigger(context)
                        showDeleteConfirm = false
                        onDelete(existingFolder.id)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditing) "Edit Drive Folder" else "Add Drive Folder",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isEditing && existingFolder != null) {
                    IconButton(
                        onClick = {
                            AppHaptics.trigger(context)
                            showDeleteConfirm = true
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Folder",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMsg = null
                    },
                    label = { Text("Folder Name") },
                    placeholder = { Text("e.g. Staff Changes PDF") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Year",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val chipYears = listOf(DriveFoldersStore.YEAR_ALL) + yearOptions
                        items(chipYears, key = { "drive_yr_chip_$it" }) { yr ->
                            val isSelected = selectedYear == yr
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) tealAccent else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        AppHaptics.trigger(context)
                                        selectedYear = yr
                                    }
                            ) {
                                Text(
                                    text = if (yr == DriveFoldersStore.YEAR_ALL) "All Years" else yr,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) {
                                        if (isDark) Color(0xFF042F2E) else Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorMsg = null
                    },
                    label = { Text("Google Drive Link") },
                    placeholder = { Text("https://drive.google.com/...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let { msg ->
                    Text(
                        text = msg,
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
                    val cleanTitle = title.trim()
                    val cleanUrl = url.trim()
                    when {
                        cleanTitle.isBlank() -> errorMsg = "कृपया फोल्डरचे नाव लिहा."
                        !DriveFoldersStore.isValidHttpsUrl(cleanUrl) -> errorMsg = "कृपया वैध https:// Google Drive लिंक द्या."
                        else -> {
                            AppHaptics.trigger(context)
                            onSave(cleanTitle, selectedYear, cleanUrl)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = tealAccent,
                    contentColor = if (isDark) Color(0xFF042F2E) else Color.White
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DriveWebViewPreviewDialog(
    folder: DriveFolderItem,
    isDark: Boolean,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tealHeader = if (isDark) Color(0xFF0F2D2B) else Color(0xFF0F766E)
    var loadProgress by remember { mutableStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val allowedHosts = remember {
        setOf(
            "drive.google.com",
            "docs.google.com",
            "accounts.google.com",
            "ssl.gstatic.com",
            "lh3.googleusercontent.com"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tealHeader)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderShared,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = folder.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            AppHaptics.trigger(context)
                            onOpenExternal()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in Google Drive App",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            AppHaptics.trigger(context)
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        color = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!DriveFoldersStore.isValidHttpsUrl(folder.url)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "वैध https:// Google Drive लिंक नाही.",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.javaScriptCanOpenWindowsAutomatically = false
                                settings.setSupportMultipleWindows(false)
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val reqUri = request?.url ?: return true
                                        val scheme = reqUri.scheme?.lowercase(Locale.ENGLISH)
                                        if (scheme != "https") return true
                                        val host = reqUri.host?.lowercase(Locale.ENGLISH).orEmpty()
                                        val isAllowed = allowedHosts.any { host == it || host.endsWith(".$it") }
                                        if (isAllowed) return false
                                        openGoogleDriveFolder(ctx, reqUri.toString())
                                        return true
                                    }
                                }
                                loadUrl(folder.url)
                                webViewRef = this
                            }
                        }
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            } catch (_: Exception) {
                // Ignore WebView cleanup errors
            }
            webViewRef = null
        }
    }
}

@Composable
private fun PdfYearSwitcherBar(
    selectedYearKey: String,
    availableYears: List<Int>,
    dropdownExpanded: Boolean,
    onDropdownExpandChange: (Boolean) -> Unit,
    onSelectYearKey: (String) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gradientColors = if (isDark) {
        listOf(Color(0xFF07192E), Color(0xFF01579B))
    } else {
        listOf(Color(0xFF0B2545), Color(0xFF0288D1))
    }
    val yearOptions = remember(availableYears) {
        availableYears.sortedDescending().map { it.toString() }
    }
    val currentIdx = yearOptions.indexOf(selectedYearKey)
    val canGoOlder = selectedYearKey != "ALL" && currentIdx >= 0 && currentIdx < yearOptions.lastIndex
    val canGoNewer = selectedYearKey != "ALL" && currentIdx > 0

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(gradientColors))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (canGoOlder) 0.18f else 0.08f))
                    .clickable(enabled = canGoOlder) {
                        AppHaptics.trigger(context)
                        onSelectYearKey(yearOptions[currentIdx + 1])
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous Year",
                    tint = Color.White.copy(alpha = if (canGoOlder) 1f else 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable {
                            AppHaptics.trigger(context)
                            onDropdownExpandChange(true)
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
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
                        text = if (selectedYearKey == "ALL") "All Years" else "Year $selectedYearKey",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Select Year",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { onDropdownExpandChange(false) }
                ) {
                    if (yearOptions.size > 1) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "All Years",
                                    fontWeight = if (selectedYearKey == "ALL") FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (selectedYearKey == "ALL") {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF0288D1),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                AppHaptics.trigger(context)
                                onSelectYearKey("ALL")
                            }
                        )
                        HorizontalDivider()
                    }
                    yearOptions.forEach { yr ->
                        val isSelected = yr == selectedYearKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Year $yr",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF0288D1),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                AppHaptics.trigger(context)
                                onSelectYearKey(yr)
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (canGoNewer) 0.18f else 0.08f))
                    .clickable(enabled = canGoNewer) {
                        AppHaptics.trigger(context)
                        onSelectYearKey(yearOptions[currentIdx - 1])
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next Year",
                    tint = Color.White.copy(alpha = if (canGoNewer) 1f else 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun Py4QuickSectionButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    lightBg: Color,
    lightBorder: Color,
    lightFg: Color,
    lightIcon: Color,
    darkBg: Color,
    darkBorder: Color,
    darkFg: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val baseBg = if (isDark) darkBg else lightBg
    val activeBg = if (isDark) darkBorder else lightIcon
    val bg by animateColorAsState(
        targetValue = if (isSelected) activeBg else baseBg,
        animationSpec = tween(180),
        label = "py4_quick_bg_$label"
    )
    val borderColor = if (isSelected) Color.Transparent else if (isDark) darkBorder.copy(alpha = 0.7f) else lightBorder
    val fg = if (isSelected) Color.White else if (isDark) darkFg else lightFg
    val iconTint = if (isSelected) Color.White else if (isDark) darkFg else lightIcon

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                AppHaptics.trigger(context)
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Py4MonthAccordionCard(
    group: MonthlyPdfGroup,
    isExpanded: Boolean,
    daysCount: Int,
    totalPages: Int,
    otCount: Int,
    otAmount: Int,
    foodAmount: Int,
    isDark: Boolean,
    cardBorderColor: Color,
    onToggleExpand: () -> Unit,
    onViewDaily: () -> Unit,
    onShareDaily: () -> Unit,
    onDownloadDaily: () -> Unit,
    onViewOt: () -> Unit,
    onShareOt: () -> Unit,
    onDownloadOt: () -> Unit,
    onViewFood: () -> Unit,
    onShareFood: () -> Unit,
    onDownloadFood: () -> Unit
) {
    val context = LocalContext.current
    val (shortMonth, _) = remember(group.englishTitle) { parsePdfRailDate(group.englishTitle) }
    val activeAccent = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val headerBg = if (isExpanded) {
        if (isDark) Color(0xFF0C2D48) else Color(0xFFE0F2FE)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val badgeBg = if (isExpanded) {
        if (isDark) Color(0xFF0369A1) else Color(0xFF0288D1)
    } else {
        if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF1F5F9)
    }
    val badgeTextColor = if (isExpanded) {
        Color.White
    } else {
        if (isDark) Color(0xFF93C5FD) else Color(0xFF1A355B)
    }
    val titleColor = if (isExpanded) {
        if (isDark) Color(0xFFE0F2FE) else Color(0xFF0C4A6E)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val summaryColor = if (isExpanded) {
        if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderStroke = if (isExpanded) {
        BorderStroke(1.5.dp, activeAccent)
    } else {
        BorderStroke(1.dp, cardBorderColor)
    }
    val dayLabel = if (isExpanded) {
        if (daysCount == 1) "1 Day" else "$daysCount Days"
    } else {
        "${daysCount}d"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isExpanded) 16.dp else 14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 2.dp else 0.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .clickable {
                        AppHaptics.trigger(context)
                        onToggleExpand()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shortMonth,
                        color = badgeTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.englishTitle,
                        fontSize = if (isExpanded) 14.sp else 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$dayLabel • OT ₹${formatYearlyInr(otAmount)} • Food ₹${formatYearlyInr(foodAmount)}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = summaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = if (isExpanded) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val dailyColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF1A355B)
                    val otColor = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
                    val foodColor = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                    val dividerColor = if (isDark) {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    } else {
                        Color(0xFFF1F5F9)
                    }
                    val pageWord = if (totalPages == 1) "Page" else "Pages"
                    val dayWord = if (daysCount == 1) "Day" else "Days"

                    Py4ReportRow(
                        label = "Daily Report",
                        meta = "$daysCount $dayWord • $totalPages $pageWord A4",
                        accentColor = dailyColor,
                        onView = onViewDaily,
                        onShare = onShareDaily,
                        onDownload = onDownloadDaily
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 12.dp))
                    Py4ReportRow(
                        label = "OT Allowance",
                        meta = "$otCount OT • ₹${formatYearlyInr(otAmount)}",
                        accentColor = otColor,
                        onView = onViewOt,
                        onShare = onShareOt,
                        onDownload = onDownloadOt
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 12.dp))
                    Py4ReportRow(
                        label = "Food Allowance",
                        meta = "$otCount OT • ₹${formatYearlyInr(foodAmount)}",
                        accentColor = foodColor,
                        onView = onViewFood,
                        onShare = onShareFood,
                        onDownload = onDownloadFood
                    )
                }
            }
        }
    }
}

@Composable
private fun Py4ReportRow(
    label: String,
    meta: String,
    accentColor: Color,
    onView: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                AppHaptics.trigger(context)
                onView()
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = accentColor,
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .clickable {
                    AppHaptics.trigger(context)
                    onView()
                }
        ) {
            Text(
                text = "View PDF",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable {
                    AppHaptics.trigger(context)
                    onShare()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Share $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable {
                    AppHaptics.trigger(context)
                    onDownload()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Download $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun HolidayYearModeSelectorCard(
    selectedYearKey: String,
    yearOptions: List<String>,
    dropdownExpanded: Boolean,
    onDropdownExpandChange: (Boolean) -> Unit,
    onSelectYearKey: (String) -> Unit,
    accentBlue: Color,
    cardBorderColor: Color
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val pillBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFEDF2F8)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Calendar Year",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Box {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            onDropdownExpandChange(true)
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = pillBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (selectedYearKey == "AUTO") "Auto Year" else selectedYearKey,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Select Year",
                            tint = accentBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { onDropdownExpandChange(false) }
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Auto (Month Synced)",
                                fontWeight = if (selectedYearKey == "AUTO") FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        trailingIcon = if (selectedYearKey == "AUTO") {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            AppHaptics.trigger(context)
                            onSelectYearKey("AUTO")
                        }
                    )
                    HorizontalDivider()
                    yearOptions.sortedByDescending { PublicHolidayLeaveStore.extractStartYear(it) }.forEach { yr ->
                        val isSelected = yr == selectedYearKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = yr,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                AppHaptics.trigger(context)
                                onSelectYearKey(yr)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun parsePdfRailDate(monthTitle: String): Pair<String, String> {
    val trimmed = monthTitle.trim()
    val year = Regex("""\b(20\d{2})\b""").find(trimmed)?.value.orEmpty()
    val lower = trimmed.lowercase(Locale.ENGLISH)
    val primary = when {
        lower.startsWith("calendar year") || lower.contains("holiday") -> "HOL"
        lower.startsWith("yearly") -> "YEAR"
        lower.startsWith("staff changes") -> "STAFF"
        lower.startsWith("jan") -> "JAN"
        lower.startsWith("feb") -> "FEB"
        lower.startsWith("mar") -> "MAR"
        lower.startsWith("apr") -> "APR"
        lower.startsWith("may") -> "MAY"
        lower.startsWith("jun") -> "JUN"
        lower.startsWith("jul") -> "JUL"
        lower.startsWith("aug") -> "AUG"
        lower.startsWith("sep") -> "SEP"
        lower.startsWith("oct") -> "OCT"
        lower.startsWith("nov") -> "NOV"
        lower.startsWith("dec") -> "DEC"
        else -> trimmed.substringBefore(" ").take(4).uppercase(Locale.ENGLISH).ifBlank { "PDF" }
    }
    return primary to year
}

@Composable
private fun MonthlyPdfBillCard(
    monthTitle: String,
    summaryBadge: String,
    cardTitle: String,
    cardSubtitle: String,
    leadingTint: Color,
    railTopColor: Color,
    railBottomColor: Color,
    onViewPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onDownloadPdf: () -> Unit,
    railLabel: String = "PDF"
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val (railPrimary, railYear) = remember(monthTitle) { parsePdfRailDate(monthTitle) }
    val railBrush = remember(railTopColor, railBottomColor) {
        Brush.verticalGradient(listOf(railTopColor, railBottomColor))
    }
    val buttonBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1A355B)
    val badgeBg = leadingTint.copy(alpha = if (isDark) 0.18f else 0.10f)
    val badgeBorder = leadingTint.copy(alpha = if (isDark) 0.42f else 0.30f)
    val shareBg = if (isDark) Color(0xFF2D1E36) else Color(0xFFF3E5F5)
    val shareFg = if (isDark) Color(0xFFCE93D8) else Color(0xFF7B1FA2)
    val saveBg = if (isDark) Color(0xFF0E344D) else Color(0xFFE0F2FE)
    val saveFg = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val cardBorderColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    } else {
        Color(0xFFE2E8F0)
    }

    // PB1 — Left Month Banner Card (Matches All Records, E8 & D1)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                AppHaptics.trigger(context)
                onViewPdf()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left Full-Height Month / Type Banner Rail
            Column(
                modifier = Modifier
                    .width(74.dp)
                    .fillMaxHeight()
                    .background(railBrush),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = railPrimary,
                        fontSize = if (railPrimary.length <= 3) 18.sp else 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                    if (railYear.isNotBlank()) {
                        Text(
                            text = railYear,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(vertical = 4.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = railLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Right Content + Action Bar
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = cardTitle,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cardSubtitle,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg,
                        border = BorderStroke(0.7.dp, badgeBorder)
                    ) {
                        Text(
                            text = summaryBadge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = leadingTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = buttonBg,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onViewPdf()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "View PDF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = shareBg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onSharePdf()
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share PDF",
                                tint = shareFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = saveBg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onDownloadPdf()
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download PDF",
                                tint = saveFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfEmployeeSelectorCard(
    selectedEmployee: String,
    isCombinedSelected: Boolean,
    employeePhoto: ImageBitmap?,
    employeeOptions: List<String>,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSelectEmployee: (String) -> Unit,
    accentBlue: Color,
    labelMuted: Color,
    avatarBg: Color,
    cardBorderColor: Color
) {
    val context = LocalContext.current
    val switcherOptions = remember(employeeOptions) {
        listOf(ALL_EMPLOYEES_OPTION) + employeeOptions
    }
    val currentIndex = switcherOptions.indexOf(selectedEmployee).let { idx ->
        if (idx >= 0) idx else 0
    }
    val canGoPrev = currentIndex > 0
    val canGoNext = currentIndex < switcherOptions.lastIndex

    val isDark = isAppDarkTheme()
    val switcherBorder = if (isDark) cardBorderColor else Color(0xFFE2E8F0)
    val switcherAvatarBg = if (isDark) avatarBg else Color(0xFFE0F2FE)
    val empInitials = remember(selectedEmployee, isCombinedSelected) {
        if (isCombinedSelected) {
            ""
        } else {
            EmployeeNameMapper.toEnglishDisplayName(selectedEmployee)
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .mapNotNull { part -> part.firstOrNull { ch -> ch.isLetter() }?.uppercaseChar() }
                .joinToString("")
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // N4 Minimal Underline Name Card + Photo (matches AllowanceScreen)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            border = BorderStroke(1.dp, switcherBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (canGoPrev) {
                                AppHaptics.trigger(context)
                                onSelectEmployee(switcherOptions[currentIndex - 1])
                            }
                        },
                        enabled = canGoPrev,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous Employee",
                            tint = if (canGoPrev) accentBlue else labelMuted.copy(alpha = 0.3f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    var fittedNameSize by remember(selectedEmployee) { mutableFloatStateOf(16.5f) }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onExpandChange(true)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, accentBlue, CircleShape)
                                .background(switcherAvatarBg),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isCombinedSelected -> {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = "All Employees",
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                employeePhoto != null -> {
                                    Image(
                                        bitmap = employeePhoto,
                                        contentDescription = selectedEmployee,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                empInitials.isNotEmpty() -> {
                                    Text(
                                        text = empInitials,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentBlue,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = selectedEmployee,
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
                    }

                    IconButton(
                        onClick = {
                            if (canGoNext) {
                                AppHaptics.trigger(context)
                                onSelectEmployee(switcherOptions[currentIndex + 1])
                            }
                        },
                        enabled = canGoNext,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next Employee",
                            tint = if (canGoNext) accentBlue else labelMuted.copy(alpha = 0.3f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(accentBlue)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandChange(false) }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = ALL_EMPLOYEES_OPTION,
                        fontWeight = if (selectedEmployee == ALL_EMPLOYEES_OPTION) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = if (selectedEmployee == ALL_EMPLOYEES_OPTION) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    null
                },
                onClick = {
                    AppHaptics.trigger(context)
                    onSelectEmployee(ALL_EMPLOYEES_OPTION)
                }
            )
            HorizontalDivider()
            employeeOptions.forEach { empName ->
                val isSelected = empName == selectedEmployee
                DropdownMenuItem(
                    text = {
                        Text(
                            text = empName,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        AppHaptics.trigger(context)
                        onSelectEmployee(empName)
                    }
                )
            }
        }
    }
}

private fun countMonthOtDuties(
    reports: List<DailyReport>,
    employeeFilter: String? = null
): Int {
    var count = 0
    reports.forEach { report ->
        listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
            val entries = raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }
            count += if (employeeFilter.isNullOrBlank()) {
                entries.size
            } else {
                entries.count { entry ->
                    EmployeeNameMapper.matchesRawEntry(entry, employeeFilter)
                }
            }
        }
    }
    return count
}

private fun calculateMonthOtAmount(
    reports: List<DailyReport>,
    defaultOtRate: Double,
    overridesMap: Map<String, List<DateRateOverride>>,
    employeeFilter: String? = null
): Int {
    var total = 0.0
    reports.forEach { report ->
        listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
            raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                val base = entry.substringBefore(" (").trim()
                val matches = employeeFilter.isNullOrBlank() ||
                    EmployeeNameMapper.matchesRawEntry(entry, employeeFilter)
                if (matches) {
                    val targetEmp = employeeFilter?.takeIf { it.isNotBlank() } ?: base
                    total += AllowanceRateStore.resolveOtRate(report.date, targetEmp, defaultOtRate, overridesMap)
                }
            }
        }
    }
    return total.roundToInt()
}

private fun calculateMonthFoodAmount(
    reports: List<DailyReport>,
    defaultFoodRate: Double,
    overridesMap: Map<String, List<DateRateOverride>>,
    employeeFilter: String? = null
): Int {
    var total = 0.0
    reports.forEach { report ->
        listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).forEach { raw ->
            raw.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { entry ->
                val base = entry.substringBefore(" (").trim()
                val matches = employeeFilter.isNullOrBlank() ||
                    EmployeeNameMapper.matchesRawEntry(entry, employeeFilter)
                if (matches) {
                    val targetEmp = employeeFilter?.takeIf { it.isNotBlank() } ?: base
                    total += AllowanceRateStore.resolveFoodRate(report.date, targetEmp, defaultFoodRate, overridesMap)
                }
            }
        }
    }
    return total.roundToInt()
}

private data class MonthSortInfo(
    val sortKey: Int,
    val monthKey: String,
    val englishTitle: String,
    val marathiTitle: String
)

private fun normalizeDigits(input: String): String {
    val devanagariDigits = "०१२३४५६७८९"
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val idx = devanagariDigits.indexOf(ch)
        if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
    }
    return sb.toString()
}

private fun parseMonthSortInfo(dateStr: String): MonthSortInfo {
    return try {
        val normalized = normalizeDigits(dateStr)
        val parts = normalized.split("-")
        val monthNum = (parts.getOrNull(1)?.toIntOrNull() ?: 11).coerceIn(1, 12)
        val yearNum = parts.getOrNull(2)?.toIntOrNull() ?: 2026

        val englishMonth = when (monthNum) {
            1 -> "January"
            2 -> "February"
            3 -> "March"
            4 -> "April"
            5 -> "May"
            6 -> "June"
            7 -> "July"
            8 -> "August"
            9 -> "September"
            10 -> "October"
            11 -> "November"
            12 -> "December"
            else -> "November"
        }

        val marathiMonth = when (monthNum) {
            1 -> "जानेवारी"
            2 -> "फेब्रुवारी"
            3 -> "मार्च"
            4 -> "एप्रिल"
            5 -> "मे"
            6 -> "जून"
            7 -> "जुलै"
            8 -> "ऑगस्ट"
            9 -> "सप्टेंबर"
            10 -> "ऑक्टोबर"
            11 -> "नोव्हेंबर"
            12 -> "डिसेंबर"
            else -> "नोव्हेंबर"
        }

        MonthSortInfo(
            sortKey = yearNum * 100 + monthNum,
            monthKey = "%02d-%04d".format(monthNum, yearNum),
            englishTitle = "$englishMonth $yearNum",
            marathiTitle = "$marathiMonth $yearNum"
        )
    } catch (_: Exception) {
        MonthSortInfo(
            sortKey = 202611,
            monthKey = "11-2026",
            englishTitle = "November 2026",
            marathiTitle = "नोव्हेंबर 2026"
        )
    }
}

private val RegisterTitleRed = Color(0xFFE60000)
private val RegisterHeaderBlue = Color(0xFF0B4F8C)
private val RegisterBlushBg = Color(0xFFF6D0D2)
private val RegisterBorderRose = Color(0xFFE8B7BA)
private val RegisterAltRowBg = Color(0xFFF2F2F2)
private val RegisterPaidGreen = Color(0xFF2E7D32)
private val RegisterPaidSoftBg = Color(0xFFE8F5E9)
private val RegisterUnpaidRed = Color(0xFFE10000)
private val RegisterUnpaidSoftBg = Color(0xFFFFEBEE)
private val RegisterInProgressAmber = Color(0xFFD96408)
private val RegisterYellowBg = Color(0xFFFFFF00)
private val RegisterYearlyBlueBg = Color(0xFFE3F2FD)

private val RegisterSerifFamily = FontFamily(
    Font(R.font.times_new_roman_serif, FontWeight.Normal),
    Font(R.font.times_new_roman_serif, FontWeight.Bold)
)

private fun formatYearlyInr(amount: Int): String {
    return NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).format(amount)
}

@Composable
private fun YearlyAdminOverviewBar(
    totalPaid: Int,
    totalPending: Int,
    totalYearly: Int,
    allCount: Int,
    pendingCount: Int,
    paidCount: Int,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                YearlySummaryStatPill(
                    label = "Total Paid",
                    value = "₹${formatYearlyInr(totalPaid)}",
                    bgColor = if (isDark) Color(0xFF143521) else RegisterPaidSoftBg,
                    valueColor = if (isDark) Color(0xFF81C784) else RegisterPaidGreen,
                    modifier = Modifier.weight(1f)
                )
                YearlySummaryStatPill(
                    label = "Total Pending",
                    value = "₹${formatYearlyInr(totalPending)}",
                    bgColor = if (totalPending > 0) {
                        if (isDark) Color(0xFF44181A) else RegisterUnpaidSoftBg
                    } else {
                        if (isDark) Color(0xFF143521) else RegisterPaidSoftBg
                    },
                    valueColor = if (totalPending > 0) {
                        if (isDark) Color(0xFFEF9A9A) else RegisterUnpaidRed
                    } else {
                        if (isDark) Color(0xFF81C784) else RegisterPaidGreen
                    },
                    modifier = Modifier.weight(1f)
                )
                YearlySummaryStatPill(
                    label = "Yearly Total",
                    value = "₹${formatYearlyInr(totalYearly)}",
                    bgColor = if (isDark) Color(0xFF112D46) else RegisterYearlyBlueBg,
                    valueColor = if (isDark) Color(0xFF90CAF9) else RegisterHeaderBlue,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filterItems = listOf(
                    Triple("ALL", "All ($allCount)", if (isDark) Color(0xFF0288D1) else Color(0xFF1A355B)),
                    Triple("PENDING", "Pending ($pendingCount)", RegisterUnpaidRed),
                    Triple("PAID", "Paid ($paidCount)", RegisterPaidGreen)
                )
                filterItems.forEach { (key, label, activeColor) ->
                    val isSelected = selectedFilter == key
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onSelectFilter(key)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            activeColor
                        } else if (isDark) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            Color(0xFFECEFF4)
                        }
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YearlySummaryStatPill(
    label: String,
    value: String,
    bgColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun YearlyOtFoodRegisterCard(
    summary: PdfGeneratorService.EmployeeYearlyPaidSummary,
    initiallyExpanded: Boolean,
    showCollapsibleHeader: Boolean,
    onViewPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    var expanded by rememberSaveable(summary.employeeRawName, summary.year) {
        mutableStateOf(initiallyExpanded)
    }

    val colSrW = 0.68f
    val colMonthW = 1.42f
    val colOtW = 1.25f
    val colOtDateW = 1.78f
    val colFoodW = 1.22f
    val colFoodDateW = 1.78f
    val borderThickness = 1.dp

    val tableRowTextColorPaid = RegisterPaidGreen
    val tableRowTextColorUnpaid = RegisterUnpaidRed
    val tableRowTextColorInProgress = RegisterInProgressAmber
    val hasInProgressRow = remember(summary.rows) {
        summary.rows.any { row ->
            row.isCurrentMonth && row.hasAnyUnpaid
        }
    }
    val buttonBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1A355B)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, RegisterBorderRose)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Optional collapsible header bar for Admin multi-employee view
            if (showCollapsibleHeader) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            expanded = !expanded
                        }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (summary.unpaidGrandTotal > 0) RegisterUnpaidSoftBg else RegisterPaidSoftBg
                    ) {
                        Text(
                            text = when {
                                summary.activeMonthsCount == 0 -> "No Duties"
                                summary.unpaidGrandTotal == 0 -> "All Paid (${summary.fullyPaidMonthsCount}/${summary.activeMonthsCount})"
                                else -> "Pending: ₹${formatYearlyInr(summary.unpaidGrandTotal)}"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.unpaidGrandTotal > 0) RegisterUnpaidRed else RegisterPaidGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (expanded) "Hide Table" else "Show Table",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RegisterHeaderBlue
                        )
                        val expandArrowRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = tween(durationMillis = 240),
                            label = "yearly_table_arrow"
                        )
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = RegisterHeaderBlue,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = expandArrowRotation }
                        )
                    }
                }
            }

            // Red Centered Bold Title: "OT & FOOD 2026"
            Text(
                text = "OT & FOOD ${summary.year}",
                fontFamily = RegisterSerifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = RegisterTitleRed,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            )

            // Left-aligned Blue Bold Name: "NAME:   RAJENDRA DATTARAM BAVAKAR"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "NAME:",
                    fontFamily = RegisterSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = RegisterHeaderBlue
                )
                Text(
                    text = summary.displayNameUpper,
                    fontFamily = RegisterSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = RegisterHeaderBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(280)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(240)) + fadeOut(tween(180))
            ) {
                // Exact Image-Style 6-Column Bordered Table
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RegisterBorderRose)
                        .padding(borderThickness),
                    verticalArrangement = Arrangement.spacedBy(borderThickness)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(borderThickness)
                    ) {
                        RegisterCell("Sr. No.", colSrW, RegisterBlushBg, RegisterHeaderBlue, true, 9.sp)
                        RegisterCell("Month", colMonthW, RegisterBlushBg, RegisterHeaderBlue, true, 9.5.sp)
                        RegisterCell("OT", colOtW, RegisterBlushBg, RegisterHeaderBlue, true, 9.5.sp)
                        RegisterCell("Paid Date", colOtDateW, RegisterBlushBg, RegisterHeaderBlue, true, 9.sp)
                        RegisterCell("Food", colFoodW, RegisterBlushBg, RegisterHeaderBlue, true, 9.5.sp)
                        RegisterCell("Paid Date", colFoodDateW, RegisterBlushBg, RegisterHeaderBlue, true, 9.sp)
                    }

                    // 12 Month Rows (Jan..Dec)
                    summary.rows.forEachIndexed { idx, row ->
                        val rowBg = if (idx % 2 == 1) RegisterAltRowBg else Color.White
                        val isCurrentOngoingUnpaid = row.isCurrentMonth && row.hasAnyUnpaid
                        val srMonthColor = when {
                            row.isMonthGreen -> tableRowTextColorPaid
                            isCurrentOngoingUnpaid -> tableRowTextColorInProgress
                            else -> tableRowTextColorUnpaid
                        }
                        val otUnpaidLabel = if (row.isCurrentMonth) "In Progress" else "Unpaid"
                        val otUnpaidColor = if (row.isCurrentMonth) tableRowTextColorInProgress else tableRowTextColorUnpaid
                        val otColor = if (row.isOtPaid) tableRowTextColorPaid else otUnpaidColor

                        val foodUnpaidLabel = if (row.isCurrentMonth) "In Progress" else "Unpaid"
                        val foodUnpaidColor = if (row.isCurrentMonth) tableRowTextColorInProgress else tableRowTextColorUnpaid
                        val foodColor = if (row.isFoodPaid) tableRowTextColorPaid else foodUnpaidColor

                        val otAmtText = if (row.hasOtAmount) "₹${formatYearlyInr(row.otAmount)}" else ""
                        val otDateStr = row.otPaidDate?.takeIf { it.isNotBlank() }
                        val hasOtPaidDate = row.isOtPaid && otDateStr != null
                        val otDateText = when {
                            !row.hasOtAmount -> ""
                            hasOtPaidDate -> otDateStr
                            else -> otUnpaidLabel
                        }
                        val otDateColor = if (hasOtPaidDate) tableRowTextColorPaid else otUnpaidColor

                        val foodAmtText = if (row.hasFoodAmount) "₹${formatYearlyInr(row.foodAmount)}" else ""
                        val foodDateStr = row.foodPaidDate?.takeIf { it.isNotBlank() }
                        val hasFoodPaidDate = row.isFoodPaid && foodDateStr != null
                        val foodDateText = when {
                            !row.hasFoodAmount -> ""
                            hasFoodPaidDate -> foodDateStr
                            else -> foodUnpaidLabel
                        }
                        val foodDateColor = if (hasFoodPaidDate) tableRowTextColorPaid else foodUnpaidColor

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(borderThickness)
                        ) {
                            RegisterCell(row.srNo.toString(), colSrW, rowBg, srMonthColor, false, 9.5.sp)
                            RegisterCell(row.monthLabel, colMonthW, rowBg, srMonthColor, false, 9.5.sp)
                            RegisterCell(otAmtText, colOtW, rowBg, otColor, false, 9.3.sp)
                            RegisterCell(otDateText, colOtDateW, rowBg, otDateColor, false, 8.8.sp)
                            RegisterCell(foodAmtText, colFoodW, rowBg, foodColor, false, 9.3.sp)
                            RegisterCell(foodDateText, colFoodDateW, rowBg, foodDateColor, false, 8.8.sp)
                        }
                    }

                    // Total Footer (Exact match to image: "Total :" spans 2 rows left, Pending OT/Food top right, Yellow Grand Pending bottom right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(borderThickness)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(colSrW + colMonthW)
                                .fillMaxHeight()
                                .background(RegisterBlushBg)
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Total :",
                                fontFamily = RegisterSerifFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = RegisterHeaderBlue,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }

                        Column(
                            modifier = Modifier.weight(colOtW + colOtDateW + colFoodW + colFoodDateW),
                            verticalArrangement = Arrangement.spacedBy(borderThickness)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(borderThickness)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(colOtW + colOtDateW)
                                        .background(RegisterBlushBg)
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "₹${formatYearlyInr(summary.unpaidOtTotal)}",
                                        fontFamily = RegisterSerifFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.8.sp,
                                        color = if (summary.unpaidOtTotal > 0) RegisterHeaderBlue else RegisterPaidGreen,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(colFoodW + colFoodDateW)
                                        .background(RegisterBlushBg)
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "₹${formatYearlyInr(summary.unpaidFoodTotal)}",
                                        fontFamily = RegisterSerifFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.8.sp,
                                        color = if (summary.unpaidFoodTotal > 0) RegisterHeaderBlue else RegisterPaidGreen,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            val hasPending = summary.unpaidGrandTotal > 0
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (hasPending) RegisterYellowBg else RegisterPaidSoftBg)
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (hasPending) {
                                        "₹${formatYearlyInr(summary.unpaidGrandTotal)}"
                                    } else {
                                        "₹0  (All Paid)"
                                    },
                                    fontFamily = RegisterSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (hasPending) RegisterUnpaidRed else RegisterPaidGreen,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Compact Paid / Pending / Yearly Total Strip inside each card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = RegisterPaidSoftBg
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Paid", fontSize = 9.sp, color = Color(0xFF4B5563), fontWeight = FontWeight.Medium)
                        Text(
                            "₹${formatYearlyInr(summary.paidGrandTotal)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RegisterPaidGreen,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = if (summary.unpaidGrandTotal > 0) RegisterUnpaidSoftBg else RegisterPaidSoftBg
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Pending", fontSize = 9.sp, color = Color(0xFF4B5563), fontWeight = FontWeight.Medium)
                        Text(
                            "₹${formatYearlyInr(summary.unpaidGrandTotal)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.unpaidGrandTotal > 0) RegisterUnpaidRed else RegisterPaidGreen,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = RegisterYearlyBlueBg
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Yearly Total", fontSize = 9.sp, color = Color(0xFF4B5563), fontWeight = FontWeight.Medium)
                        Text(
                            "₹${formatYearlyInr(summary.yearlyGrandTotal)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RegisterHeaderBlue,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Legend + quick per-employee PDF buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(RegisterPaidGreen)
                        )
                        Text("Paid", fontSize = 9.5.sp, color = RegisterPaidGreen, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(RegisterUnpaidRed)
                        )
                        Text("Unpaid", fontSize = 9.5.sp, color = RegisterUnpaidRed, fontWeight = FontWeight.SemiBold)
                    }
                    if (hasInProgressRow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(RegisterInProgressAmber)
                            )
                            Text("In Progress", fontSize = 9.5.sp, color = RegisterInProgressAmber, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            onViewPdf()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBg, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = "View PDF",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onSharePdf()
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share PDF",
                                tint = RegisterHeaderBlue,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onDownloadPdf()
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download PDF",
                                tint = RegisterHeaderBlue,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.RegisterCell(
    text: String,
    weight: Float,
    bgColor: Color,
    textColor: Color,
    bold: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .background(bgColor)
            .padding(horizontal = 2.dp, vertical = 5.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = RegisterSerifFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontSize = fontSize,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

@Preview(name = "Yearly OT & FOOD Register", showBackground = true, widthDp = 380)
@Composable
private fun YearlyOtFoodRegisterCardPreview() {
    val sampleRows = listOf(
        PdfGeneratorService.YearlyMonthAllowanceRow(1, "01-2026", "Jan 2026", 2560, true, "02/04/2026", 1120, true, "06/04/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(2, "02-2026", "Feb 2026", 8000, true, "18/05/2026", 3500, true, "13/05/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(3, "03-2026", "Mar 2026", 5760, true, "25/06/2026", 2520, true, "06/07/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(4, "04-2026", "Apr 2026", 2240, true, "22/08/2026", 980, true, "25/08/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(5, "05-2026", "May 2026", 8000, true, "22/09/2026", 3500, true, "22/09/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(6, "06-2026", "Jun 2026", 5120, true, "22/09/2026", 2240, true, "09/09/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(7, "07-2026", "Jul 2026", 2240, true, "22/10/2026", 980, true, "22/10/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(8, "08-2026", "Aug 2026", 8320, true, "06/11/2026", 3640, true, "07/11/2026"),
        PdfGeneratorService.YearlyMonthAllowanceRow(9, "09-2026", "Sep 2026", 5760, true, "10/12/2026", 2520, false, null),
        PdfGeneratorService.YearlyMonthAllowanceRow(10, "10-2026", "Oct 2026", 2560, false, null, 1600, false, null),
        PdfGeneratorService.YearlyMonthAllowanceRow(11, "11-2026", "Nov 2026", 0, false, null, 0, false, null),
        PdfGeneratorService.YearlyMonthAllowanceRow(12, "12-2026", "Dec 2026", 0, false, null, 0, false, null)
    )
    val sampleSummary = PdfGeneratorService.EmployeeYearlyPaidSummary(
        employeeRawName = "Mr. Rajendra Dattaram Bavkar",
        employeeDisplayName = "Mr. Rajendra Dattaram Bavkar",
        displayNameUpper = "RAJENDRA DATTARAM BAVAKAR",
        year = 2026,
        rows = sampleRows,
        unpaidOtTotal = 2560,
        unpaidFoodTotal = 4120,
        unpaidGrandTotal = 6680,
        paidOtTotal = 48000,
        paidFoodTotal = 18480,
        paidGrandTotal = 66480,
        yearlyOtTotal = 50560,
        yearlyFoodTotal = 22600,
        yearlyGrandTotal = 73160,
        activeMonthsCount = 10,
        fullyPaidMonthsCount = 8
    )
    DailyReportsTheme {
        Box(modifier = Modifier.padding(12.dp)) {
            YearlyOtFoodRegisterCard(
                summary = sampleSummary,
                initiallyExpanded = true,
                showCollapsibleHeader = false,
                onViewPdf = {},
                onSharePdf = {},
                onDownloadPdf = {}
            )
        }
    }
}
