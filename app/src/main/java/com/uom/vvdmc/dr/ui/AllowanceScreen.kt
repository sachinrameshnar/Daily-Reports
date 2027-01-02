package com.uom.vvdmc.dr.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.uom.vvdmc.dr.data.AllowancePaidStore
import com.uom.vvdmc.dr.data.AllowanceRateStore
import com.uom.vvdmc.dr.data.DateRateOverride
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.pdf.PdfGeneratorService
import com.uom.vvdmc.dr.reminder.AllowanceNotificationHelper
import com.uom.vvdmc.dr.reminder.PaidAllowanceAlert
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.widget.AllowanceWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private data class AllowanceMonthOption(
    val sortKey: Int,
    val year: Int,
    val monthKey: String,
    val displayTitle: String,
    val shortTitle: String
)

private data class MonthlyAllowanceCardItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val bottomLeftText: String,
    val amount: Int
)

@Composable
fun AllowanceScreen(
    reports: List<DailyReport>,
    staffRepository: StaffRepository,
    modifier: Modifier = Modifier,
    otRate: Double = 500.0,
    foodRate: Double = 100.0,
    dateRateOverrides: Map<String, List<DateRateOverride>> = emptyMap(),
    lockedEmployeeName: String? = null,
    isReadOnly: Boolean = false,
    onOpenMenu: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("allowance_paid_prefs", Context.MODE_PRIVATE) }
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    val allowancePaidSyncVersion by FirestoreSyncManager.allowancePaidSyncVersion.collectAsState()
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

    val isDark = isAppDarkTheme()
    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF3F6FA)
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF64B5F6) else Color(0xFF1962B3)
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF5A6778)
    val avatarBg = if (isDark) Color(0xFF1A324D) else Color(0xFFEDF4FF)
    val cardBorderColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    } else {
        Color(0xFFE7ECF3)
    }

    val reportMonthOptions = remember(reports) {
        reports.map { parseAllowanceMonthOption(it.date) }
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
    val selectedMonthOption = remember(selectedMonthKey) { parseAllowanceMonthKey(selectedMonthKey) }

    val monthReports = remember(reports, selectedMonthOption.monthKey) {
        reports.filter { parseAllowanceMonthOption(it.date).monthKey == selectedMonthOption.monthKey }
    }

    // Build employee options (Active Staff + any extra guard found in month OT logs)
    val employeeOptions = remember(activeStaffList, monthReports) {
        val list = activeStaffList.map { EmployeeNameMapper.toEnglishDisplayName(it) }.toMutableList()
        monthReports.forEach { report ->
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

    val empPagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { if (normalizedLockedEmployee != null) 1 else employeeOptions.size }
    )
    PagerSwipeHaptics(empPagerState)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(employeeOptions.size, normalizedLockedEmployee) {
        if (normalizedLockedEmployee == null && empPagerState.currentPage >= employeeOptions.size) {
            empPagerState.scrollToPage((employeeOptions.size - 1).coerceAtLeast(0))
        }
    }

    val selectedEmployee = normalizedLockedEmployee
        ?: employeeOptions.getOrElse(empPagerState.currentPage) { employeeOptions.first() }

    fun matchesEmployee(rawEntry: String, employeeName: String): Boolean {
        return EmployeeNameMapper.matchesRawEntry(rawEntry, employeeName)
    }

    fun buildMonthlyItemsForEmployee(employeeName: String): List<MonthlyAllowanceCardItem> {
        var otCount = 0
        var otAmtTotal = 0.0
        var foodAmtTotal = 0.0
        val appliedOtRates = linkedSetOf<Int>()
        val appliedFoodRates = linkedSetOf<Int>()

        monthReports.forEach { report ->
            val dayCount = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                raw.split("\n")
                    .map { it.trim() }
                    .count { it.isNotBlank() && matchesEmployee(it, employeeName) }
            }
            if (dayCount > 0) {
                val dayOtRate = AllowanceRateStore.resolveOtRate(report.date, employeeName, otRate, dateRateOverrides)
                val dayFoodRate = AllowanceRateStore.resolveFoodRate(report.date, employeeName, foodRate, dateRateOverrides)
                otCount += dayCount
                otAmtTotal += dayCount * dayOtRate
                foodAmtTotal += dayCount * dayFoodRate
                appliedOtRates.add(dayOtRate.roundToInt())
                appliedFoodRates.add(dayFoodRate.roundToInt())
            }
        }

        val otAmt = otAmtTotal.roundToInt()
        val foodAmt = foodAmtTotal.roundToInt()
        val otSubtitle = when {
            appliedOtRates.size > 1 || (appliedOtRates.size == 1 && appliedOtRates.first() != otRate.roundToInt()) ->
                "OT Allowance • Rates: ${appliedOtRates.joinToString(", ") { "₹$it" }}"
            else ->
                "OT Allowance • Rate: ₹${otRate.toInt()} / OT"
        }
        val foodSubtitle = when {
            appliedFoodRates.size > 1 || (appliedFoodRates.size == 1 && appliedFoodRates.first() != foodRate.roundToInt()) ->
                "OT Food Allowance • Rates: ${appliedFoodRates.joinToString(", ") { "₹$it" }}"
            else ->
                "OT Food Allowance • Rate: ₹${foodRate.toInt()} / Food"
        }

        return listOf(
            MonthlyAllowanceCardItem(
                key = AllowancePaidStore.allowancePaidKey(isFood = false, monthKey = selectedMonthOption.monthKey, employeeName = employeeName),
                title = "OT ALLOWANCE",
                subtitle = otSubtitle,
                bottomLeftText = "OT Duties: $otCount duties",
                amount = otAmt
            ),
            MonthlyAllowanceCardItem(
                key = AllowancePaidStore.allowancePaidKey(isFood = true, monthKey = selectedMonthOption.monthKey, employeeName = employeeName),
                title = "FOOD ALLOWANCE",
                subtitle = foodSubtitle,
                bottomLeftText = "OT Duties: $otCount duties",
                amount = foodAmt
            )
        )
    }

    // Track Paid / Unpaid map and Paid Date backed by SharedPreferences
    val paidStatusMap = remember { mutableStateMapOf<String, Boolean>() }
    val paidDateMap = remember { mutableStateMapOf<String, String?>() }
    var paidVersion by remember { mutableIntStateOf(0) }

    var pendingNotificationAlert by remember { mutableStateOf<PaidAllowanceAlert?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val pending = pendingNotificationAlert
        pendingNotificationAlert = null
        if (isGranted && pending != null) {
            AllowanceNotificationHelper.showPaidNotification(context, pending)
        }
    }

    fun handleTogglePaid(empName: String, item: MonthlyAllowanceCardItem) {
        if (isReadOnly || !RoleAccessController.isAdminSession(context)) return
        val currentlyPaid = paidStatusMap[item.key] == true
        val nextState = !currentlyPaid
        val formattedDate = if (nextState) {
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
        } else {
            null
        }
        val prefix = if (item.key.startsWith("emp_month_food_")) "emp_month_food" else "emp_month_ot"
        val engAltKey = "${prefix}_${selectedMonthOption.monthKey}_${EmployeeNameMapper.toEnglishDisplayName(empName)}"
        paidStatusMap[item.key] = nextState
        paidDateMap[item.key] = formattedDate
        prefs.edit {
            putBoolean(item.key, nextState)
            if (formattedDate != null) {
                putString("${item.key}_date", formattedDate)
            } else {
                remove("${item.key}_date")
            }
            if (engAltKey != item.key) {
                remove(engAltKey)
                remove("${engAltKey}_date")
            }
        }
        paidVersion++
        AllowanceWidgetUpdater.refreshAll(context)
        FirestoreSyncManager.runWithSaveToast(
            context,
            if (nextState) "Allowance Marked Paid" else "Allowance Marked Pending"
        ) { onCloudResult ->
            FirestoreSyncManager.pushAllowancePaid(
                key = item.key,
                isPaid = nextState,
                paidDate = formattedDate,
                onCloudResult = onCloudResult
            )
        }

        if (nextState && formattedDate != null) {
            AllowanceNotificationHelper.recordPaidAllowanceAndNotify(
                context = context,
                key = item.key,
                employeeName = empName,
                title = item.title,
                monthTitle = selectedMonthOption.shortTitle,
                amount = item.amount,
                paidDate = formattedDate
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasPermission) {
                    pendingNotificationAlert = PaidAllowanceAlert(
                        key = item.key,
                        employeeName = empName,
                        title = item.title,
                        monthTitle = selectedMonthOption.shortTitle,
                        amount = item.amount,
                        paidDate = formattedDate,
                        timestamp = System.currentTimeMillis()
                    )
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            AllowanceNotificationHelper.removePendingAlert(context, item.key)
        }
    }

    val activeEmployeesToTrack = remember(normalizedLockedEmployee, employeeOptions) {
        if (normalizedLockedEmployee != null) listOf(normalizedLockedEmployee) else employeeOptions
    }
    LaunchedEffect(selectedMonthOption.monthKey, activeEmployeesToTrack, allowancePaidSyncVersion) {
        activeEmployeesToTrack.forEach { empName ->
            listOf(false, true).forEach { isFood ->
                val canonicalKey = AllowancePaidStore.allowancePaidKey(isFood, selectedMonthOption.monthKey, empName)
                val (isItemPaid, paidDate) = AllowancePaidStore.readAllowancePaidState(prefs, isFood, selectedMonthOption.monthKey, empName)
                paidStatusMap[canonicalKey] = isItemPaid
                paidDateMap[canonicalKey] = if (isItemPaid) paidDate else null
            }
        }
        paidVersion++
    }

    val monthlyAllowanceItems = remember(monthReports, selectedEmployee, otRate, foodRate, dateRateOverrides, selectedMonthOption) {
        buildMonthlyItemsForEmployee(selectedEmployee)
    }

    val totalEmployeeAmount = monthlyAllowanceItems.sumOf { it.amount }
    val paidItems = monthlyAllowanceItems.filter { paidStatusMap[it.key] == true }
    val unpaidItems = monthlyAllowanceItems.filter { paidStatusMap[it.key] != true }
    val paidAmount = paidItems.sumOf { it.amount }
    val unpaidAmount = unpaidItems.sumOf { it.amount }
    val countUnit = "Bills"

    val heroPagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    PagerSwipeHaptics(heroPagerState)

    val selectedYear = selectedMonthOption.year
    val yearMonthOptions = remember(reportMonthOptions, selectedYear) {
        reportMonthOptions.filter { it.year == selectedYear }
    }
    val yearReports = remember(reports, selectedYear) {
        reports.filter { parseAllowanceMonthOption(it.date).year == selectedYear }
    }

    fun computeYearlyStatsForEmployee(employeeName: String): YearlyAllowanceStats {
        var totalOtCount = 0
        var totalOtAmt = 0
        var totalFoodAmt = 0
        var paidAmt = 0
        var unpaidAmt = 0
        var paidBills = 0
        var unpaidBills = 0
        var otPaidMonths = 0
        var foodPaidMonths = 0
        val appliedOtRates = linkedSetOf<Int>()
        val appliedFoodRates = linkedSetOf<Int>()

        yearMonthOptions.forEach { monthOpt ->
            val mReports = reports.filter { parseAllowanceMonthOption(it.date).monthKey == monthOpt.monthKey }
            var mOtCount = 0
            var mOtAmtDouble = 0.0
            var mFoodAmtDouble = 0.0
            mReports.forEach { report ->
                val dayCount = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                    raw.split("\n")
                        .map { it.trim() }
                        .count { it.isNotBlank() && matchesEmployee(it, employeeName) }
                }
                if (dayCount > 0) {
                    val dayOtRate = AllowanceRateStore.resolveOtRate(report.date, employeeName, otRate, dateRateOverrides)
                    val dayFoodRate = AllowanceRateStore.resolveFoodRate(report.date, employeeName, foodRate, dateRateOverrides)
                    mOtCount += dayCount
                    mOtAmtDouble += dayCount * dayOtRate
                    mFoodAmtDouble += dayCount * dayFoodRate
                    appliedOtRates.add(dayOtRate.roundToInt())
                    appliedFoodRates.add(dayFoodRate.roundToInt())
                }
            }
            val mOtAmt = mOtAmtDouble.roundToInt()
            val mFoodAmt = mFoodAmtDouble.roundToInt()
            totalOtCount += mOtCount
            totalOtAmt += mOtAmt
            totalFoodAmt += mFoodAmt

            val (isOtPaid, _) = AllowancePaidStore.readAllowancePaidState(prefs, isFood = false, monthOpt.monthKey, employeeName)
            val (isFoodPaid, _) = AllowancePaidStore.readAllowancePaidState(prefs, isFood = true, monthOpt.monthKey, employeeName)

            if (isOtPaid) {
                paidAmt += mOtAmt
                paidBills++
                otPaidMonths++
            } else {
                unpaidAmt += mOtAmt
                unpaidBills++
            }

            if (isFoodPaid) {
                paidAmt += mFoodAmt
                paidBills++
                foodPaidMonths++
            } else {
                unpaidAmt += mFoodAmt
                unpaidBills++
            }
        }

        return YearlyAllowanceStats(
            year = selectedYear,
            monthsCount = yearMonthOptions.size,
            totalOtCount = totalOtCount,
            totalOtAmount = totalOtAmt,
            totalFoodAmount = totalFoodAmt,
            totalAmount = totalOtAmt + totalFoodAmt,
            paidAmount = paidAmt,
            unpaidAmount = unpaidAmt,
            paidBillsCount = paidBills,
            unpaidBillsCount = unpaidBills,
            otPaidMonths = otPaidMonths,
            foodPaidMonths = foodPaidMonths,
            appliedOtRates = appliedOtRates.toList(),
            appliedFoodRates = appliedFoodRates.toList()
        )
    }

    fun computeYearlyUnpaidMonths(employeeName: String, isFood: Boolean): List<YearlyUnpaidMonthItem> {
        return yearMonthOptions.mapNotNull { monthOpt ->
            val (isPaid, _) = AllowancePaidStore.readAllowancePaidState(prefs, isFood, monthOpt.monthKey, employeeName)
            if (isPaid) return@mapNotNull null

            val mReports = reports.filter { parseAllowanceMonthOption(it.date).monthKey == monthOpt.monthKey }
            var mOtCount = 0
            var mAmtDouble = 0.0
            mReports.forEach { report ->
                val dayCount = listOf(report.shift1Ot, report.shift2Ot, report.shift3Ot).sumOf { raw ->
                    raw.split("\n")
                        .map { it.trim() }
                        .count { it.isNotBlank() && matchesEmployee(it, employeeName) }
                }
                if (dayCount > 0) {
                    val rate = if (isFood) {
                        AllowanceRateStore.resolveFoodRate(report.date, employeeName, foodRate, dateRateOverrides)
                    } else {
                        AllowanceRateStore.resolveOtRate(report.date, employeeName, otRate, dateRateOverrides)
                    }
                    mOtCount += dayCount
                    mAmtDouble += dayCount * rate
                }
            }
            YearlyUnpaidMonthItem(
                monthOption = monthOpt,
                reports = mReports,
                otCount = mOtCount,
                amount = mAmtDouble.roundToInt()
            )
        }
    }

    val yearlyStats = remember(reports, yearMonthOptions, selectedEmployee, otRate, foodRate, dateRateOverrides, paidVersion, allowancePaidSyncVersion) {
        computeYearlyStatsForEmployee(selectedEmployee)
    }
    val unpaidOtMonths = remember(reports, yearMonthOptions, selectedEmployee, otRate, dateRateOverrides, paidVersion, allowancePaidSyncVersion) {
        computeYearlyUnpaidMonths(selectedEmployee, isFood = false)
    }
    val unpaidFoodMonths = remember(reports, yearMonthOptions, selectedEmployee, foodRate, dateRateOverrides, paidVersion, allowancePaidSyncVersion) {
        computeYearlyUnpaidMonths(selectedEmployee, isFood = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Top Header Bar with Menu and Month Picker Pill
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
                text = "Allowance",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
            restrictToMonthOptions = true,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Swipeable Hero Allowance Summary Card at Top (Monthly <-> Yearly)
            val heroBorder = if (isDark) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            } else {
                Color(0xFFD8E4F2)
            }
            val paidBg = if (isDark) Color(0xFF143320) else Color(0xFFEBF7EE)
            val paidText = if (isDark) Color(0xFF81C784) else Color(0xFF237A32)
            val unpaidBg = if (isDark) Color(0xFF3A2512) else Color(0xFFFFF1DF)
            val unpaidText = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalPager(
                    state = heroPagerState,
                    modifier = Modifier.fillMaxWidth(),
                    pageSpacing = 12.dp
                ) { pageIndex ->
                    val isYearlyPage = pageIndex == 1
                    val headerTitle = if (isYearlyPage) {
                        "YEARLY ALLOWANCE EARNED ($selectedYear)"
                    } else {
                        "MONTHLY ALLOWANCE EARNED"
                    }
                    val displayTotal = if (isYearlyPage) yearlyStats.totalAmount else totalEmployeeAmount
                    val displayPaidAmount = if (isYearlyPage) yearlyStats.paidAmount else paidAmount
                    val displayUnpaidAmount = if (isYearlyPage) yearlyStats.unpaidAmount else unpaidAmount
                    val displayPaidCount = if (isYearlyPage) yearlyStats.paidBillsCount else paidItems.size
                    val displayUnpaidCount = if (isYearlyPage) yearlyStats.unpaidBillsCount else unpaidItems.size

                    AllowanceHeroSummaryCard(
                        headerTitle = headerTitle,
                        totalAmount = displayTotal,
                        paidAmount = displayPaidAmount,
                        unpaidAmount = displayUnpaidAmount,
                        paidCount = displayPaidCount,
                        unpaidCount = displayUnpaidCount,
                        countUnit = countUnit,
                        heroBorder = heroBorder,
                        labelMuted = labelMuted,
                        paidBg = paidBg,
                        paidText = paidText,
                        unpaidBg = unpaidBg,
                        unpaidText = unpaidText
                    )
                }

                HeroPagerIndicatorDots(
                    pageCount = heroPagerState.pageCount,
                    currentPage = heroPagerState.currentPage,
                    activeColor = accentBlue,
                    inactiveColor = labelMuted.copy(alpha = 0.30f),
                    onSelectPage = { targetPage ->
                        AppHaptics.trigger(context)
                        coroutineScope.launch {
                            heroPagerState.animateScrollToPage(targetPage)
                        }
                    }
                )
            }

            // 2. Employee Section: Swipeable across employees in Admin mode; fixed for Employee login
            if (normalizedLockedEmployee == null) {
                HorizontalPager(
                    state = empPagerState,
                    modifier = Modifier.fillMaxWidth(),
                    pageSpacing = 14.dp
                ) { empPage ->
                    val pageEmployee = employeeOptions.getOrElse(empPage) { employeeOptions.first() }
                    val pageMonthlyItems = remember(monthReports, pageEmployee, otRate, foodRate, dateRateOverrides, selectedMonthOption) {
                        buildMonthlyItemsForEmployee(pageEmployee)
                    }
                    val pageYearlyStats = remember(reports, yearMonthOptions, pageEmployee, otRate, foodRate, dateRateOverrides, paidVersion, allowancePaidSyncVersion) {
                        computeYearlyStatsForEmployee(pageEmployee)
                    }
                    val pageUnpaidOtMonths = remember(reports, yearMonthOptions, pageEmployee, otRate, dateRateOverrides, paidVersion, allowancePaidSyncVersion) {
                        computeYearlyUnpaidMonths(pageEmployee, isFood = false)
                    }
                    val pageUnpaidFoodMonths = remember(reports, yearMonthOptions, pageEmployee, foodRate, dateRateOverrides, paidVersion, allowancePaidSyncVersion) {
                        computeYearlyUnpaidMonths(pageEmployee, isFood = true)
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Swipeable Employee Card (N4 Minimal Underline Name Card + Photo)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                            border = BorderStroke(1.dp, if (isDark) cardBorderColor else Color(0xFFE2E8F0))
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
                                            if (empPage > 0) {
                                                AppHaptics.trigger(context)
                                                coroutineScope.launch {
                                                    empPagerState.animateScrollToPage(empPage - 1)
                                                }
                                            }
                                        },
                                        enabled = empPage > 0,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Previous Employee",
                                            tint = if (empPage > 0) accentBlue else labelMuted.copy(alpha = 0.3f),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    val empPhoto = findPhotoForEmployee(pageEmployee)
                                    val empInitials = remember(pageEmployee) {
                                        EmployeeNameMapper.toEnglishDisplayName(pageEmployee)
                                            .trim()
                                            .split(Regex("\\s+"))
                                            .filter { it.isNotBlank() }
                                            .take(2)
                                            .mapNotNull { part -> part.firstOrNull { ch -> ch.isLetter() }?.uppercaseChar() }
                                            .joinToString("")
                                    }
                                    var fittedNameSize by remember(pageEmployee) { mutableFloatStateOf(16.5f) }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, accentBlue, CircleShape)
                                                .background(if (isDark) avatarBg else Color(0xFFE0F2FE)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (empPhoto != null) {
                                                Image(
                                                    bitmap = empPhoto,
                                                    contentDescription = pageEmployee,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else if (empInitials.isNotEmpty()) {
                                                Text(
                                                    text = empInitials,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentBlue,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Person,
                                                    contentDescription = null,
                                                    tint = accentBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Text(
                                            text = pageEmployee,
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
                                            if (empPage < employeeOptions.lastIndex) {
                                                AppHaptics.trigger(context)
                                                coroutineScope.launch {
                                                    empPagerState.animateScrollToPage(empPage + 1)
                                                }
                                            }
                                        },
                                        enabled = empPage < employeeOptions.lastIndex,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Next Employee",
                                            tint = if (empPage < employeeOptions.lastIndex) accentBlue else labelMuted.copy(alpha = 0.3f),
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

                        EmployeeAllowanceBreakdownContent(
                            employeeName = pageEmployee,
                            isYearlyView = heroPagerState.currentPage == 1,
                            selectedYear = selectedYear,
                            monthlyItems = pageMonthlyItems,
                            yearlyStats = pageYearlyStats,
                            paidStatusMap = paidStatusMap,
                            paidDateMap = paidDateMap,
                            isReadOnly = isReadOnly,
                            otRate = otRate,
                            foodRate = foodRate,
                            monthReports = monthReports,
                            yearReports = yearReports,
                            unpaidOtMonths = pageUnpaidOtMonths,
                            unpaidFoodMonths = pageUnpaidFoodMonths,
                            onTogglePaid = { item ->
                                handleTogglePaid(pageEmployee, item)
                            }
                        )
                    }
                }
            } else {
                EmployeeAllowanceBreakdownContent(
                    employeeName = selectedEmployee,
                    isYearlyView = heroPagerState.currentPage == 1,
                    selectedYear = selectedYear,
                    monthlyItems = monthlyAllowanceItems,
                    yearlyStats = yearlyStats,
                    paidStatusMap = paidStatusMap,
                    paidDateMap = paidDateMap,
                    isReadOnly = isReadOnly,
                    otRate = otRate,
                    foodRate = foodRate,
                    monthReports = monthReports,
                    yearReports = yearReports,
                    unpaidOtMonths = unpaidOtMonths,
                    unpaidFoodMonths = unpaidFoodMonths,
                    onTogglePaid = { item ->
                        if (!isReadOnly) {
                            handleTogglePaid(selectedEmployee, item)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun EmployeeAllowanceBreakdownContent(
    employeeName: String,
    isYearlyView: Boolean,
    selectedYear: Int,
    monthlyItems: List<MonthlyAllowanceCardItem>,
    yearlyStats: YearlyAllowanceStats,
    paidStatusMap: Map<String, Boolean>,
    paidDateMap: Map<String, String?>,
    isReadOnly: Boolean,
    otRate: Double,
    foodRate: Double,
    monthReports: List<DailyReport>,
    yearReports: List<DailyReport>,
    unpaidOtMonths: List<YearlyUnpaidMonthItem>,
    unpaidFoodMonths: List<YearlyUnpaidMonthItem>,
    onTogglePaid: (MonthlyAllowanceCardItem) -> Unit
) {
    val context = LocalContext.current
    var yearlyPdfDialogIsFood by remember { mutableStateOf<Boolean?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isYearlyView) {
            Text(
                text = "Monthly Breakdown",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 2.dp)
            )

            monthlyItems.forEach { item ->
                val isPaid = paidStatusMap[item.key] == true
                val paidDate = paidDateMap[item.key]
                val isFoodCard = item.key.startsWith("emp_month_food_")
                AllowanceBreakdownCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    bottomLeftText = item.bottomLeftText,
                    amount = item.amount,
                    isPaid = isPaid,
                    paidDate = paidDate,
                    isReadOnly = isReadOnly,
                    isFood = isFoodCard,
                    onTogglePaid = { onTogglePaid(item) },
                    onCardClick = {
                        if (monthReports.isNotEmpty()) {
                            if (isFoodCard) {
                                PdfGeneratorService.generateAndOpenFoodAllowancePdf(
                                    context,
                                    monthReports,
                                    foodRate,
                                    employeeName
                                )
                            } else {
                                PdfGeneratorService.generateAndOpenOtAllowancePdf(
                                    context,
                                    monthReports,
                                    otRate,
                                    employeeName
                                )
                            }
                        } else {
                            Toast.makeText(context, "No reports available for the selected month", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

        } else {
            Text(
                text = "Yearly Breakdown ($selectedYear)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 2.dp)
            )

            val monthsWord = if (yearlyStats.monthsCount == 1) "Month" else "Months"
            val isAllOtPaid = yearlyStats.otPaidMonths == yearlyStats.monthsCount && yearlyStats.monthsCount > 0
            val isAllFoodPaid = yearlyStats.foodPaidMonths == yearlyStats.monthsCount && yearlyStats.monthsCount > 0

            val yearlyOtSubtitle = if (yearlyStats.appliedOtRates.size > 1 ||
                (yearlyStats.appliedOtRates.size == 1 && yearlyStats.appliedOtRates.first() != otRate.roundToInt())
            ) {
                "${yearlyStats.monthsCount} $monthsWord • Rates: ${yearlyStats.appliedOtRates.joinToString(", ") { "₹$it" }}"
            } else {
                "${yearlyStats.monthsCount} $monthsWord • Rate: ₹${otRate.toInt()} / OT"
            }
            val yearlyFoodSubtitle = if (yearlyStats.appliedFoodRates.size > 1 ||
                (yearlyStats.appliedFoodRates.size == 1 && yearlyStats.appliedFoodRates.first() != foodRate.roundToInt())
            ) {
                "${yearlyStats.monthsCount} $monthsWord • Rates: ${yearlyStats.appliedFoodRates.joinToString(", ") { "₹$it" }}"
            } else {
                "${yearlyStats.monthsCount} $monthsWord • Rate: ₹${foodRate.toInt()} / Food"
            }

            AllowanceBreakdownCard(
                title = "OT ALLOWANCE ($selectedYear)",
                subtitle = yearlyOtSubtitle,
                bottomLeftText = "OT Duties: ${yearlyStats.totalOtCount} duties",
                amount = yearlyStats.totalOtAmount,
                isPaid = isAllOtPaid,
                paidDate = null,
                isReadOnly = true,
                isFood = false,
                statusTextOverride = "${yearlyStats.otPaidMonths}/${yearlyStats.monthsCount} PAID",
                onTogglePaid = {},
                onCardClick = {
                    AppHaptics.trigger(context)
                    PdfGeneratorService.generateAndOpenYearlyPaidUnpaidPdf(
                        context = context,
                        reports = yearReports,
                        year = selectedYear,
                        otRate = otRate,
                        foodRate = foodRate,
                        employeeNameFilter = if (isReadOnly) employeeName else null
                    )
                }
            )

            AllowanceBreakdownCard(
                title = "FOOD ALLOWANCE ($selectedYear)",
                subtitle = yearlyFoodSubtitle,
                bottomLeftText = "OT Duties: ${yearlyStats.totalOtCount} duties",
                amount = yearlyStats.totalFoodAmount,
                isPaid = isAllFoodPaid,
                paidDate = null,
                isReadOnly = true,
                isFood = true,
                statusTextOverride = "${yearlyStats.foodPaidMonths}/${yearlyStats.monthsCount} PAID",
                onTogglePaid = {},
                onCardClick = {
                    AppHaptics.trigger(context)
                    PdfGeneratorService.generateAndOpenYearlyPaidUnpaidPdf(
                        context = context,
                        reports = yearReports,
                        year = selectedYear,
                        otRate = otRate,
                        foodRate = foodRate,
                        employeeNameFilter = if (isReadOnly) employeeName else null
                    )
                }
            )
        }
    }

    yearlyPdfDialogIsFood?.let { isFood ->
        val itemsForDialog = if (isFood) unpaidFoodMonths else unpaidOtMonths
        YearlyUnpaidPdfDialog(
            employeeName = employeeName,
            selectedYear = selectedYear,
            isFood = isFood,
            unpaidMonths = itemsForDialog,
            rate = if (isFood) foodRate else otRate,
            onDismiss = { yearlyPdfDialogIsFood = null }
        )
    }
}

@Composable
private fun YearlyUnpaidPdfDialog(
    employeeName: String,
    selectedYear: Int,
    isFood: Boolean,
    unpaidMonths: List<YearlyUnpaidMonthItem>,
    rate: Double,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF1962B3)
    val unpaidBg = if (isDark) Color(0xFF3E2714) else Color(0xFFFFF0DD)
    val unpaidText = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
    val paidText = if (isDark) Color(0xFF81C784) else Color(0xFF237A32)

    val titleText = if (isFood) {
        "Food Allowance PDFs ($selectedYear)"
    } else {
        "OT Allowance PDFs ($selectedYear)"
    }
    val statusText = if (unpaidMonths.isEmpty()) {
        "$employeeName • All Paid"
    } else {
        val mWord = if (unpaidMonths.size == 1) "Month" else "Months"
        "$employeeName • ${unpaidMonths.size} Unpaid $mWord"
    }
    val combinedUnpaidReports = remember(unpaidMonths) {
        unpaidMonths
            .sortedBy { it.monthOption.sortKey }
            .flatMap { it.reports }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBlue)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            color = Color.White,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusText,
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = {
                        AppHaptics.trigger(context)
                        onDismiss()
                    }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                if (unpaidMonths.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = paidText,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "All Months Marked as Paid",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "No unpaid ${if (isFood) "Food" else "OT"} allowance PDFs are pending for $selectedYear.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (combinedUnpaidReports.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        if (isFood) {
                                            PdfGeneratorService.generateAndOpenFoodAllowancePdf(
                                                context,
                                                combinedUnpaidReports,
                                                rate,
                                                employeeName,
                                                fileTag = "Unpaid"
                                            )
                                        } else {
                                            PdfGeneratorService.generateAndOpenOtAllowancePdf(
                                                context,
                                                combinedUnpaidReports,
                                                rate,
                                                employeeName,
                                                fileTag = "Unpaid"
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentBlue,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "View All Unpaid PDF",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        if (isFood) {
                                            PdfGeneratorService.generateAndShareFoodAllowancePdf(
                                                context,
                                                combinedUnpaidReports,
                                                rate,
                                                employeeName,
                                                fileTag = "Unpaid"
                                            )
                                        } else {
                                            PdfGeneratorService.generateAndShareOtAllowancePdf(
                                                context,
                                                combinedUnpaidReports,
                                                rate,
                                                employeeName,
                                                fileTag = "Unpaid"
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share All Unpaid PDF",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            unpaidMonths.forEach { item ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            AppHaptics.trigger(context)
                                            if (item.reports.isNotEmpty()) {
                                                if (isFood) {
                                                    PdfGeneratorService.generateAndOpenFoodAllowancePdf(
                                                        context,
                                                        item.reports,
                                                        rate,
                                                        employeeName
                                                    )
                                                } else {
                                                    PdfGeneratorService.generateAndOpenOtAllowancePdf(
                                                        context,
                                                        item.reports,
                                                        rate,
                                                        employeeName
                                                    )
                                                }
                                            }
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = item.monthOption.displayTitle,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = unpaidBg
                                                ) {
                                                    Text(
                                                        text = "UNPAID",
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = unpaidText,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${item.otCount} OT Duties • ₹${formatInr(item.amount)}",
                                                fontSize = 12.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    if (item.reports.isNotEmpty()) {
                                                        if (isFood) {
                                                            PdfGeneratorService.generateAndOpenFoodAllowancePdf(
                                                                context,
                                                                item.reports,
                                                                rate,
                                                                employeeName
                                                            )
                                                        } else {
                                                            PdfGeneratorService.generateAndOpenOtAllowancePdf(
                                                                context,
                                                                item.reports,
                                                                rate,
                                                                employeeName
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PictureAsPdf,
                                                    contentDescription = "View PDF",
                                                    tint = accentBlue,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    if (item.reports.isNotEmpty()) {
                                                        if (isFood) {
                                                            PdfGeneratorService.generateAndShareFoodAllowancePdf(
                                                                context,
                                                                item.reports,
                                                                rate,
                                                                employeeName
                                                            )
                                                        } else {
                                                            PdfGeneratorService.generateAndShareOtAllowancePdf(
                                                                context,
                                                                item.reports,
                                                                rate,
                                                                employeeName
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = "Share PDF",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    AppHaptics.trigger(context)
                                                    if (item.reports.isNotEmpty()) {
                                                        if (isFood) {
                                                            PdfGeneratorService.generateAndDownloadFoodAllowancePdf(
                                                                context,
                                                                item.reports,
                                                                rate,
                                                                employeeName
                                                            )
                                                        } else {
                                                            PdfGeneratorService.generateAndDownloadOtAllowancePdf(
                                                                context,
                                                                item.reports,
                                                                rate,
                                                                employeeName
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Download,
                                                    contentDescription = "Download PDF",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        AppHaptics.trigger(context)
                        onDismiss()
                    }) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private data class YearlyUnpaidMonthItem(
    val monthOption: AllowanceMonthOption,
    val reports: List<DailyReport>,
    val otCount: Int,
    val amount: Int
)

private data class YearlyAllowanceStats(
    val year: Int,
    val monthsCount: Int,
    val totalOtCount: Int,
    val totalOtAmount: Int,
    val totalFoodAmount: Int,
    val totalAmount: Int,
    val paidAmount: Int,
    val unpaidAmount: Int,
    val paidBillsCount: Int,
    val unpaidBillsCount: Int,
    val otPaidMonths: Int,
    val foodPaidMonths: Int,
    val appliedOtRates: List<Int> = emptyList(),
    val appliedFoodRates: List<Int> = emptyList()
)

@Composable
private fun HeroPagerIndicatorDots(
    pageCount: Int,
    currentPage: Int,
    activeColor: Color,
    inactiveColor: Color,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable {
                    onSelectPage(if (currentPage == 0) 1 else 0)
                }
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pageCount) { index ->
                val isSelected = index == currentPage
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 6.dp,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "hero_indicator_width_$index"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isSelected) activeColor else inactiveColor,
                    animationSpec = tween(durationMillis = 260),
                    label = "hero_indicator_color_$index"
                )
                Box(
                    modifier = Modifier
                        .size(width = dotWidth, height = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun AllowanceHeroSummaryCard(
    headerTitle: String,
    totalAmount: Int,
    paidAmount: Int,
    unpaidAmount: Int,
    paidCount: Int,
    unpaidCount: Int,
    countUnit: String,
    heroBorder: Color,
    labelMuted: Color,
    paidBg: Color,
    paidText: Color,
    unpaidBg: Color,
    unpaidText: Color
) {
    val animatedTotalAmount by animateIntAsState(
        targetValue = totalAmount,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "allowance_total_amount"
    )
    val animatedPaidAmount by animateIntAsState(
        targetValue = paidAmount,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "allowance_paid_amount"
    )
    val animatedUnpaidAmount by animateIntAsState(
        targetValue = unpaidAmount,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "allowance_unpaid_amount"
    )
    val targetPaidFraction = if (totalAmount > 0) {
        (paidAmount.toFloat() / totalAmount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedPaidFraction by animateFloatAsState(
        targetValue = targetPaidFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "allowance_paid_fraction"
    )
    val paidPercent = (animatedPaidFraction * 100f).roundToInt().coerceIn(0, 100)
    val pendingPercent = (100 - paidPercent).coerceIn(0, 100)
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val isDark = isAppDarkTheme()
    val bannerGradient = if (isDark) {
        Brush.horizontalGradient(listOf(Color(0xFF0B1E33), Color(0xFF0F355C)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF0E2A47), Color(0xFF01579B)))
    }
    val cardBorder = if (isDark) heroBorder else Color(0xFFD8E4F2)

    // H4: Navy Header + Clean White Body
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Navy Gradient Banner with Animated Paid Ring
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerGradient)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = headerTitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = Color(0xFFBAE6FD),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = "₹${formatInr(animatedTotalAmount)}.00",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            style = tabularStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Animated Circular Paid % Ring
                    Box(
                        modifier = Modifier.size(62.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 6.dp.toPx()
                            val pad = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            val topLeft = Offset(pad, pad)
                            drawArc(
                                color = Color.White.copy(alpha = 0.20f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            if (animatedPaidFraction > 0.002f) {
                                drawArc(
                                    color = Color(0xFF4ADE80),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedPaidFraction,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$paidPercent%",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                style = tabularStyle,
                                lineHeight = 13.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "PAID",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF86EFAC),
                                letterSpacing = 0.4.sp,
                                lineHeight = 8.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Full-width single-line rupees in words (keeps Monthly & Yearly card height identical)
                AnimatedContent(
                    targetState = numberToIndianRupeesWords(totalAmount),
                    transitionSpec = {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "allowance_total_words"
                ) { words ->
                    var fittedWordsSize by remember(words) { mutableFloatStateOf(11f) }
                    Text(
                        text = words,
                        fontSize = fittedWordsSize.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                        onTextLayout = { layoutResult ->
                            if (layoutResult.hasVisualOverflow && fittedWordsSize > 8.5f) {
                                fittedWordsSize = (fittedWordsSize - 0.5f).coerceAtLeast(8.5f)
                            }
                        }
                    )
                }
            }

            // Clean White (Surface) Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Received / Paid Sub-Card
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = paidBg
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Received / Paid",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = paidText
                            )
                            Text(
                                text = "₹${formatInr(animatedPaidAmount)}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = paidText,
                                style = tabularStyle
                            )
                            Text(
                                text = "$paidCount $countUnit",
                                fontSize = 11.sp,
                                color = paidText
                            )
                        }
                    }

                    // Pending / Unpaid Sub-Card
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = unpaidBg
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Pending / Unpaid",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = unpaidText
                            )
                            Text(
                                text = "₹${formatInr(animatedUnpaidAmount)}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = unpaidText,
                                style = tabularStyle
                            )
                            Text(
                                text = "$unpaidCount $countUnit",
                                fontSize = 11.sp,
                                color = unpaidText
                            )
                        }
                    }
                }

                // Animated Paid vs Unpaid Progress Bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paid vs Unpaid",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = labelMuted
                        )
                        Text(
                            text = buildAnnotatedString {
                                if (totalAmount <= 0) {
                                    withStyle(SpanStyle(color = labelMuted, fontWeight = FontWeight.Medium)) {
                                        append("0% Paid")
                                    }
                                } else {
                                    withStyle(SpanStyle(color = paidText, fontWeight = FontWeight.Bold)) {
                                        append("$paidPercent% Paid")
                                    }
                                    if (pendingPercent > 0) {
                                        withStyle(SpanStyle(color = labelMuted)) {
                                            append("  •  ")
                                        }
                                        withStyle(SpanStyle(color = unpaidText, fontWeight = FontWeight.Bold)) {
                                            append("$pendingPercent% Pending")
                                        }
                                    }
                                }
                            },
                            fontSize = 10.5.sp,
                            style = tabularStyle
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (totalAmount > 0) unpaidText.copy(alpha = 0.28f)
                                else labelMuted.copy(alpha = 0.16f)
                            )
                    ) {
                        if (animatedPaidFraction > 0.002f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedPaidFraction)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(paidText)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllowanceBreakdownCard(
    title: String,
    subtitle: String,
    bottomLeftText: String,
    amount: Int,
    isPaid: Boolean,
    paidDate: String?,
    isReadOnly: Boolean,
    onTogglePaid: () -> Unit,
    onCardClick: () -> Unit = {},
    statusTextOverride: String? = null,
    isFood: Boolean = false
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val typeAccent = if (isFood) {
        if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    } else {
        accentBlue
    }
    val typeIconBg = if (isFood) {
        if (isDark) Color(0xFF3E2414) else Color(0xFFFFF7ED)
    } else {
        if (isDark) Color(0xFF0E344D) else Color(0xFFE0F2FE)
    }
    val pdfChipBg = if (isDark) Color(0xFF14314A) else Color(0xFFEFF6FF)
    val dividerColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
    } else {
        Color(0xFFF1F5F9)
    }
    val labelMuted = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF64748B)
    val cardBorderColor = if (isDark) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    } else {
        Color(0xFFE7ECF3)
    }
    val targetBadgeBg = if (isPaid) {
        if (isDark) Color(0xFF1B3B26) else Color(0xFFEBF7EE)
    } else {
        if (isDark) Color(0xFF3E2714) else Color(0xFFFFF0DD)
    }
    val targetBadgeText = if (isPaid) {
        if (isDark) Color(0xFF81C784) else Color(0xFF237A32)
    } else {
        if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
    }
    val badgeBg by animateColorAsState(
        targetValue = targetBadgeBg,
        animationSpec = tween(durationMillis = 240),
        label = "allowance_badge_bg"
    )
    val badgeText by animateColorAsState(
        targetValue = targetBadgeText,
        animationSpec = tween(durationMillis = 240),
        label = "allowance_badge_text"
    )
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
    val defaultStatusLabel = when {
        isPaid -> "PAID"
        isReadOnly -> "UNPAID"
        else -> "MARK PAID"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                AppHaptics.trigger(context)
                onCardClick()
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
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(typeAccent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(typeIconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFood) Icons.Default.Restaurant else Icons.Default.Schedule,
                            contentDescription = if (isFood) "Food Allowance" else "OT Allowance",
                            tint = typeAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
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
                        Text(
                            text = bottomLeftText,
                            fontSize = 11.sp,
                            color = labelMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "₹${formatInr(amount)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = tabularStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                HorizontalDivider(color = dividerColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = badgeBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    if (!isReadOnly) {
                                        Modifier.clickable {
                                            AppHaptics.trigger(context)
                                            onTogglePaid()
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            AnimatedContent(
                                targetState = isPaid to (statusTextOverride ?: defaultStatusLabel),
                                transitionSpec = {
                                    (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.85f)) togetherWith
                                        (fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.85f))
                                },
                                label = "allowance_badge_content"
                            ) { (paidState, badgeLabel) ->
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (paidState) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Paid",
                                            tint = badgeText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = badgeLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (isPaid && !paidDate.isNullOrBlank()) {
                            Text(
                                text = paidDate,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = badgeText,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pdfChipBg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                onCardClick()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Open PDF",
                                tint = accentBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "PDF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentBlue,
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

private fun normalizeAllowanceDigits(input: String): String {
    val devanagariDigits = "०१२३४५६७८९"
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val idx = devanagariDigits.indexOf(ch)
        if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
    }
    return sb.toString()
}

private fun parseAllowanceMonthKey(monthKey: String): AllowanceMonthOption {
    return try {
        val parts = normalizeAllowanceDigits(monthKey).split("-")
        val monthNum = (parts.getOrNull(0)?.toIntOrNull() ?: 11).coerceIn(1, 12)
        val yearNum = parts.getOrNull(1)?.toIntOrNull() ?: 2026
        buildAllowanceMonthOption(monthNum, yearNum)
    } catch (_: Exception) {
        AllowanceMonthOption(202611, 2026, "11-2026", "NOVEMBER 2026", "NOV 2026")
    }
}

private fun parseAllowanceMonthOption(dateStr: String): AllowanceMonthOption {
    return try {
        val normalized = normalizeAllowanceDigits(dateStr)
        val parts = normalized.split("-")
        val monthNum = (parts.getOrNull(1)?.toIntOrNull() ?: 11).coerceIn(1, 12)
        val yearNum = parts.getOrNull(2)?.toIntOrNull() ?: 2026
        buildAllowanceMonthOption(monthNum, yearNum)
    } catch (_: Exception) {
        AllowanceMonthOption(202611, 2026, "11-2026", "NOVEMBER 2026", "NOV 2026")
    }
}

private fun buildAllowanceMonthOption(monthNum: Int, yearNum: Int): AllowanceMonthOption {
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
    return AllowanceMonthOption(
        sortKey = (yearNum * 100) + monthNum,
        year = yearNum,
        monthKey = monthKey,
        displayTitle = "$engMonth $yearNum",
        shortTitle = "$shortMonth $yearNum"
    )
}

private fun formatInr(amount: Int): String {
    return NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).format(amount)
}

private fun numberToIndianRupeesWords(number: Int): String {
    if (number <= 0) return "Rupees Zero Only"
    val units = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )
    val tens = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")

    fun convertBelowThousand(n: Int): String {
        return when {
            n == 0 -> ""
            n < 20 -> units[n]
            n < 100 -> tens[n / 10] + if (n % 10 != 0) " ${units[n % 10]}" else ""
            else -> "${units[n / 100]} Hundred" + if (n % 100 != 0) " ${convertBelowThousand(n % 100)}" else ""
        }
    }

    val parts = mutableListOf<String>()
    var rem = number
    if (rem >= 100000) {
        parts.add("${convertBelowThousand(rem / 100000)} Lakh")
        rem %= 100000
    }
    if (rem >= 1000) {
        parts.add("${convertBelowThousand(rem / 1000)} Thousand")
        rem %= 1000
    }
    if (rem > 0) {
        parts.add(convertBelowThousand(rem))
    }
    return "Rupees ${parts.joinToString(" ")} Only"
}

