package com.uom.vvdmc.dr.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EventAvailable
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.data.AllowanceRateStore
import com.uom.vvdmc.dr.data.DateRateOverride
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.PublicHolidayLeaveStore
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.data.YearPeriodType
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.pdf.PdfGeneratorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private const val ALL_EMPLOYEES_OPTION = "All Employees"
private const val PREFS_DRIVE_CONFIG = "pdf_bills_prefs"
private const val KEY_STAFF_CHANGES_DRIVE_URL = "staff_changes_drive_url"
private const val DEFAULT_STAFF_CHANGES_URL =
    "https://drive.google.com/drive/folders/1EtA5_CenLxOEW_3LRyVEld95y2_2_3En?usp=drive_link"

private enum class PdfBillSection(
    val title: String,
    val icon: ImageVector
) {
    DAILY_REPORTS("Daily Report", Icons.Outlined.Description),
    OT_ALLOWANCE("OT Allowance", Icons.Outlined.Schedule),
    FOOD_ALLOWANCE("Food Allowance", Icons.Default.Restaurant),
    HOLIDAY_SPECIAL_LEAVE("Holiday & Leave", Icons.Default.EventAvailable),
    YEARLY_ALLOWANCE("Yearly Paid", Icons.AutoMirrored.Outlined.ReceiptLong),
    STAFF_CHANGES("Staff Changes", Icons.Default.FolderShared)
}

private data class MonthlyPdfCardData(
    val title: String,
    val subtitle: String,
    val badge: String
)

private fun getStaffChangesFolderUrl(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS_DRIVE_CONFIG, Context.MODE_PRIVATE)
    return prefs.getString(KEY_STAFF_CHANGES_DRIVE_URL, DEFAULT_STAFF_CHANGES_URL) ?: DEFAULT_STAFF_CHANGES_URL
}

private fun openGoogleDriveFolder(context: Context, url: String) {
    AppHaptics.trigger(context)
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Google Drive Browser उघडता आले नाही.", Toast.LENGTH_SHORT).show()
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
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { visibleSections.size })
    val coroutineScope = rememberCoroutineScope()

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
    val staffChangesFolderUrl = remember(context) { getStaffChangesFolderUrl(context) }
    val staffChangesDrivePdfs = remember {
        listOf(
            MonthlyPdfCardData(
                title = "Staff Duty Changes & Postings Notice 2026",
                subtitle = "Staff Changes Google Drive Document · PDF",
                badge = "Google Drive PDF"
            ),
            MonthlyPdfCardData(
                title = "Security Guards Postings & Order 2026",
                subtitle = "Staff Changes Google Drive Document · PDF",
                badge = "Google Drive PDF"
            )
        )
    }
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

    val selectedEmployeeFilter: String? = when {
        normalizedLockedEmployee != null -> normalizedLockedEmployee
        selectedEmployee == ALL_EMPLOYEES_OPTION -> null
        else -> selectedEmployee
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

    val currentMonthKey = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MM-yyyy"))
    }
    val reportMonthKeys = remember(monthlyGroups) {
        monthlyGroups.map { it.monthKey }.distinct()
    }
    val latestReportMonthKey = reportMonthKeys.firstOrNull()
    val monthOptions = remember(reportMonthKeys) {
        mergeDynamicAndReportMonthChoices(reportMonthKeys)
    }
    var selectedMonthKey by rememberSaveable {
        mutableStateOf(latestReportMonthKey ?: currentMonthKey)
    }
    val filteredMonthlyGroups = remember(monthlyGroups, selectedMonthKey) {
        if (selectedMonthKey == "ALL") {
            monthlyGroups
        } else {
            monthlyGroups.filter { it.monthKey == selectedMonthKey }
        }
    }
    val yearlyReportYears = remember(monthlyGroups, selectedMonthKey) {
        if (selectedMonthKey == "ALL") {
            monthlyGroups.map { it.sortKey / 100 }.distinct().sortedDescending()
        } else {
            val selectedYear = normalizeDigits(selectedMonthKey).split("-").getOrNull(1)?.toIntOrNull()
                ?: LocalDate.now().year
            listOf(selectedYear)
        }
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

    val holidayYearOptions = remember(holidayLeaveSyncVersion) {
        PublicHolidayLeaveStore.getYearOptions(context, YearPeriodType.CALENDAR)
    }
    var selectedHolidayYearKey by rememberSaveable {
        mutableStateOf("AUTO")
    }
    var holidayYearDropdownExpanded by remember { mutableStateOf(false) }

    val holidayYearsForDisplay = remember(
        holidayYearOptions,
        selectedMonthKey,
        selectedHolidayYearKey
    ) {
        if (selectedHolidayYearKey != "AUTO" && selectedHolidayYearKey in holidayYearOptions) {
            listOf(selectedHolidayYearKey)
        } else if (selectedMonthKey == "ALL") {
            holidayYearOptions.sortedByDescending { PublicHolidayLeaveStore.extractStartYear(it) }
        } else {
            val parts = normalizeDigits(selectedMonthKey).split("-")
            val selectedYear = parts.getOrNull(1)?.toIntOrNull() ?: LocalDate.now().year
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

        // Month Switcher Card matching Monthly Duty / All Records / Allowance
        MonthSwitcherCard(
            selectedMonthKey = selectedMonthKey,
            monthOptions = monthOptions,
            onSelectMonthKey = { selectedMonthKey = it },
            includeAllOption = true,
            allOptionKey = "ALL",
            allOptionLabel = "All Months",
            fallbackStepMonthKey = latestReportMonthKey ?: currentMonthKey,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
        )

        // Independent Rounded Tiles (Daily Report | OT Allowance | Food Allowance | [Holiday & Leave] | Yearly Paid)
        val hasFiveTiles = visibleSections.size > 4
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .padding(
                    horizontal = if (hasFiveTiles) 12.dp else 16.dp,
                    vertical = 12.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(if (hasFiveTiles) 6.dp else 8.dp)
        ) {
            visibleSections.forEachIndexed { index, section ->
                val isSelected = pagerState.currentPage == index
                val selectedTileBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1A355B)
                val unselectedTileBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFECEFF4)
                val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) selectedTileBg else unselectedTileBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                vertical = 10.dp,
                                horizontal = if (hasFiveTiles) 3.dp else 4.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.title,
                            tint = contentColor,
                            modifier = Modifier.size(if (hasFiveTiles) 19.dp else 21.dp)
                        )
                        Text(
                            text = section.title,
                            color = contentColor,
                            fontSize = if (hasFiveTiles) 10.sp else 11.sp,
                            lineHeight = if (hasFiveTiles) 12.sp else 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIndex ->
            val section = visibleSections[pageIndex]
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

            val hasItemsForSection = when (section) {
                PdfBillSection.YEARLY_ALLOWANCE -> reports.isNotEmpty() && yearlyReportYears.isNotEmpty()
                PdfBillSection.HOLIDAY_SPECIAL_LEAVE -> targetHolidayStaffMembers.isNotEmpty() && holidayYearsForDisplay.isNotEmpty()
                else -> filteredMonthlyGroups.isNotEmpty()
            }

            if (!hasItemsForSection) {
                val emptyTitle = if (monthlyGroups.isEmpty()) {
                    "कोणताही अहवाल उपलब्ध नाही"
                } else {
                    "${formatMonthDisplay(selectedMonthKey)} साठी अहवाल उपलब्ध नाही"
                }
                val emptySubtitle = if (monthlyGroups.isEmpty()) {
                    "${section.title} PDF पाहण्यासाठी प्रथम Daily Entry मध्ये दैनिक अहवाल जतन करा."
                } else {
                    "कृपया वरून दुसरा महिना किंवा 'All Months' निवडा."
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
                        (section == PdfBillSection.OT_ALLOWANCE || section == PdfBillSection.FOOD_ALLOWANCE || section == PdfBillSection.HOLIDAY_SPECIAL_LEAVE)
                    if (showEmployeeSelector) {
                        item(key = "${section.name}_employee_selector") {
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
                                    leadingIcon = Icons.Default.EventAvailable,
                                    leadingTint = if (isDark) Color(0xFFFFB74D) else Color(0xFFE65100),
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
                        items(yearlyReportYears, key = { "${section.name}_yearly_$it" }) { year ->
                            MonthlyPdfBillCard(
                                monthTitle = "Yearly Report $year",
                                summaryBadge = if (normalizedLockedEmployee != null) "Paid / Unpaid" else "All Employees",
                                cardTitle = "Yearly Allowance Paid / Unpaid",
                                cardSubtitle = if (normalizedLockedEmployee != null) {
                                    "$normalizedLockedEmployee · OT & Food Register"
                                } else {
                                    "All Employees · OT & Food Register"
                                },
                                leadingIcon = Icons.Default.Description,
                                leadingTint = if (isDark) Color(0xFF90CAF9) else Color(0xFF1565C0),
                                onViewPdf = {
                                    PdfGeneratorService.generateAndOpenYearlyPaidUnpaidPdf(
                                        context = context,
                                        reports = reports,
                                        year = year,
                                        otRate = otRate,
                                        foodRate = foodRate,
                                        employeeNameFilter = normalizedLockedEmployee
                                    )
                                },
                                onSharePdf = {
                                    PdfGeneratorService.generateAndShareYearlyPaidUnpaidPdf(
                                        context = context,
                                        reports = reports,
                                        year = year,
                                        otRate = otRate,
                                        foodRate = foodRate,
                                        employeeNameFilter = normalizedLockedEmployee
                                    )
                                },
                                onDownloadPdf = {
                                    PdfGeneratorService.generateAndDownloadYearlyPaidUnpaidPdf(
                                        context = context,
                                        reports = reports,
                                        year = year,
                                        otRate = otRate,
                                        foodRate = foodRate,
                                        employeeNameFilter = normalizedLockedEmployee
                                    )
                                }
                            )
                        }
                    } else if (section == PdfBillSection.STAFF_CHANGES) {
                        item(key = "staff_changes_header_card") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, cardBorderColor),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(if (isDark) Color(0xFF0D47A1) else Color(0xFFE3F2FD)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FolderShared,
                                                contentDescription = null,
                                                tint = selectorAccentBlue,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Staff Changes (कर्मचारी बदल दस्तऐवज)",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Google Drive Folder • PDF Documents List",
                                                fontSize = 11.5.sp,
                                                color = labelMuted
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = cardBorderColor.copy(alpha = 0.6f))

                                    Button(
                                        onClick = {
                                            openGoogleDriveFolder(context, staffChangesFolderUrl)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = selectorAccentBlue,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Open Staff Changes Drive Folder 🌐",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        items(staffChangesDrivePdfs, key = { "drive_pdf_${it.title}" }) { drivePdf ->
                            MonthlyPdfBillCard(
                                monthTitle = "Staff Changes PDF",
                                summaryBadge = drivePdf.badge,
                                cardTitle = drivePdf.title,
                                cardSubtitle = drivePdf.subtitle,
                                leadingIcon = Icons.Default.FolderShared,
                                leadingTint = if (isDark) Color(0xFF64B5F6) else Color(0xFF1565C0),
                                onViewPdf = {
                                    openGoogleDriveFolder(context, staffChangesFolderUrl)
                                },
                                onSharePdf = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, drivePdf.title)
                                        putExtra(Intent.EXTRA_TEXT, "${drivePdf.title}\nGoogle Drive Folder Link:\n$staffChangesFolderUrl")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Staff Changes PDF Link"))
                                },
                                onDownloadPdf = {
                                    openGoogleDriveFolder(context, staffChangesFolderUrl)
                                }
                            )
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
                                        leadingIcon = Icons.Default.Description,
                                        leadingTint = if (isDark) Color(0xFFEF9A9A) else Color(0xFFD32F2F),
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
                                        leadingIcon = Icons.Default.Schedule,
                                        leadingTint = if (isDark) Color(0xFFFFCC80) else Color(0xFFE65100),
                                        onViewPdf = {
                                            PdfGeneratorService.generateAndOpenOtAllowancePdf(
                                                context,
                                                group.reports,
                                                otRate,
                                                selectedEmployeeFilter
                                            )
                                        },
                                        onSharePdf = {
                                            PdfGeneratorService.generateAndShareOtAllowancePdf(
                                                context,
                                                group.reports,
                                                otRate,
                                                selectedEmployeeFilter
                                            )
                                        },
                                        onDownloadPdf = {
                                            PdfGeneratorService.generateAndDownloadOtAllowancePdf(
                                                context,
                                                group.reports,
                                                otRate,
                                                selectedEmployeeFilter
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
                                        leadingIcon = Icons.Default.Restaurant,
                                        leadingTint = if (isDark) Color(0xFF80CBC4) else Color(0xFF00695C),
                                        onViewPdf = {
                                            PdfGeneratorService.generateAndOpenFoodAllowancePdf(
                                                context,
                                                group.reports,
                                                foodRate,
                                                selectedEmployeeFilter
                                            )
                                        },
                                        onSharePdf = {
                                            PdfGeneratorService.generateAndShareFoodAllowancePdf(
                                                context,
                                                group.reports,
                                                foodRate,
                                                selectedEmployeeFilter
                                            )
                                        },
                                        onDownloadPdf = {
                                            PdfGeneratorService.generateAndDownloadFoodAllowancePdf(
                                                context,
                                                group.reports,
                                                foodRate,
                                                selectedEmployeeFilter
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

@Composable
private fun MonthlyPdfBillCard(
    monthTitle: String,
    summaryBadge: String,
    cardTitle: String,
    cardSubtitle: String,
    leadingIcon: ImageVector,
    leadingTint: Color,
    onViewPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val buttonBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1A355B)
    val badgeBg = if (isDark) Color(0xFF0D3B5E) else Color(0xFFE3F2FD)
    val badgeText = if (isDark) Color(0xFF4FC3F7) else Color(0xFF1565C0)
    val innerCardBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF3F4F6)
    val iconBoxBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month Header Row: "December 2026" + "1 Day · 2 Pages" pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = monthTitle,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg
                ) {
                    Text(
                        text = summaryBadge,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Inner Soft Gray Card matching reference screenshot
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = innerCardBg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // File Row: Icon Box + Title & Subtitle + Chevron
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onViewPdf()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(iconBoxBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = null,
                                tint = leadingTint,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = cardTitle,
                                fontSize = 15.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cardSubtitle,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Action Row: View PDF pill button + Share + Download icon buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                AppHaptics.trigger(context)
                                onViewPdf()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = buttonBg,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "View PDF",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    AppHaptics.trigger(context)
                                    onSharePdf()
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = iconBoxBg
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share PDF",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    AppHaptics.trigger(context)
                                    onDownloadPdf()
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = iconBoxBg
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download PDF",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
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

    Box(modifier = Modifier.fillMaxWidth()) {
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
                    .padding(horizontal = 4.dp, vertical = 6.dp),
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
                        tint = if (canGoPrev) accentBlue else labelMuted.copy(alpha = 0.3f)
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
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(avatarBg),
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

                    Spacer(modifier = Modifier.width(8.dp))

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
                        tint = if (canGoNext) accentBlue else labelMuted.copy(alpha = 0.3f)
                    )
                }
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
