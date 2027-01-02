package com.uom.vvdmc.dr.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.pdf.PdfGeneratorService
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import com.uom.vvdmc.dr.reminder.ShiftWhatsAppFormatter
import com.uom.vvdmc.dr.security.RoleAccessController
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun ReportsListScreen(
    reports: List<DailyReport>,
    onEditReport: (DailyReport) -> Unit,
    onDeleteReport: (DailyReport, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    isReadOnly: Boolean = false,
    onOpenMenu: () -> Unit = {},
    onAddMissingDate: (String) -> Unit = {},
    focusMonthKey: String? = null,
    onFocusMonthConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val syncStatus by FirestoreSyncManager.syncStatus.collectAsState()
    val settingsSyncVersion by FirestoreSyncManager.settingsSyncVersion.collectAsState()
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val waLeadMinutes = remember(settingsSyncVersion) { DailyReminderHelper.getWaLeadMinutes(context) }
    val waLocationName = remember(settingsSyncVersion) { ShiftWhatsAppFormatter.getLocationName(context) }
    val isEmployeeSession = remember(context) { RoleAccessController.isEmployeeSession(context) }
    val currentEmployeeName = remember(context, isEmployeeSession, staffSyncVersion) {
        if (!isEmployeeSession) {
            null
        } else {
            val empId = RoleAccessController.currentEmployeeId(context)
            if (empId.isNullOrBlank()) {
                null
            } else {
                StaffRepository(context).getStaffMembers().find { it.id == empId }?.fullName
            }
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedReportForPreview by remember { mutableStateOf<DailyReport?>(null) }
    var reportToDelete by remember { mutableStateOf<DailyReport?>(null) }
    var nowDateTime by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(waLeadMinutes) {
        while (true) {
            val current = LocalDateTime.now()
            nowDateTime = current
            delay(millisUntilNextShiftBoundary(current, waLeadMinutes).milliseconds)
        }
    }

    val reportMonthKeys = remember(reports) {
        reports.map { getReportMonthKey(it.date) }.distinct()
    }
    val latestReportMonthKey = remember(reportMonthKeys) {
        reportMonthKeys.maxByOrNull { key ->
            val parts = key.split("-")
            val m = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val y = parts.getOrNull(1)?.toIntOrNull() ?: 0
            (y * 100) + m
        }
    }
    val currentMonthKey = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MM-yyyy"))
    }
    val monthOptions = remember(reportMonthKeys, currentMonthKey) {
        buildDataOnlyMonthChoices(reportMonthKeys, fallbackMonthKey = currentMonthKey)
    }

    var selectedMonthKey by rememberSaveable { mutableStateOf(focusMonthKey ?: latestReportMonthKey ?: currentMonthKey) }
    var showMissingDates by remember { mutableStateOf(true) }

    LaunchedEffect(monthOptions, focusMonthKey) {
        if (focusMonthKey.isNullOrBlank() && selectedMonthKey != "ALL" && monthOptions.none { it.key == selectedMonthKey }) {
            selectedMonthKey = latestReportMonthKey ?: currentMonthKey
        }
    }

    LaunchedEffect(focusMonthKey) {
        if (!focusMonthKey.isNullOrBlank()) {
            selectedMonthKey = focusMonthKey
            onFocusMonthConsumed()
        }
    }

    val missingDates = remember(reports, selectedMonthKey) {
        if (selectedMonthKey == "ALL") {
            emptyList()
        } else {
            computeMissingDatesForMonth(selectedMonthKey, reports)
        }
    }

    // Filter reports by Selected Month and Search Query
    val filteredReports = remember(reports, selectedMonthKey, searchQuery) {
        var list = if (selectedMonthKey == "ALL") {
            reports
        } else {
            reports.filter { getReportMonthKey(it.date) == selectedMonthKey }
        }

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            fun matchesQuery(name: String): Boolean {
                return name.lowercase().contains(q) ||
                    EmployeeNameMapper.toEnglishDisplayName(name).lowercase().contains(q) ||
                    EmployeeNameMapper.toMarathiPdfName(name).lowercase().contains(q)
            }
            list = list.filter { r ->
                r.date.lowercase().contains(q) ||
                r.dayOfWeek.lowercase().contains(q) ||
                r.shift1Staff.any { matchesQuery(it) } ||
                r.shift2Staff.any { matchesQuery(it) } ||
                r.shift3Staff.any { matchesQuery(it) } ||
                r.relievers.any { matchesQuery(it) }
            }
        }
        list
    }

    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)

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
                text = "Saved Reports",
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 10.dp)
        ) {
            // Monthly Duty Style Month Switcher Card
            MonthSwitcherCard(
                selectedMonthKey = selectedMonthKey,
                monthOptions = monthOptions,
                onSelectMonthKey = { selectedMonthKey = it },
                includeAllOption = true,
                allOptionKey = "ALL",
                allOptionLabel = "All Months",
                fallbackStepMonthKey = latestReportMonthKey ?: currentMonthKey,
                restrictToMonthOptions = true,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            // Search Bar matching screenshot
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by date or employee...", fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = accentBlue
                    )
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )

            if (missingDates.isNotEmpty() && searchQuery.isBlank()) {
                val warnBg = if (isDark) Color(0xFF3A280A) else Color(0xFFFFF4E5)
                val warnFg = if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = warnBg),
                    border = BorderStroke(1.dp, warnFg.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppHaptics.trigger(context)
                                    showMissingDates = !showMissingDates
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = warnFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "या महिन्यातील ${missingDates.size} दिवसांचे अहवाल भरायचे बाकी आहेत",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = warnFg
                                )
                            }
                            val missingArrowRotation by animateFloatAsState(
                                targetValue = if (showMissingDates) 180f else 0f,
                                animationSpec = tween(durationMillis = 240),
                                label = "missing_dates_arrow"
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = warnFg,
                                modifier = Modifier.graphicsLayer { rotationZ = missingArrowRotation }
                            )
                        }

                        AnimatedVisibility(
                            visible = showMissingDates,
                            enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                            exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(missingDates) { missingDate ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, warnFg.copy(alpha = 0.55f)),
                                        modifier = if (!isReadOnly) {
                                            Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable {
                                                    AppHaptics.trigger(context)
                                                    onAddMissingDate(missingDate)
                                                }
                                        } else {
                                            Modifier
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (!isReadOnly) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = null,
                                                    tint = warnFg,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = missingDate.substring(0, 5),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = warnFg
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredReports.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val displayMonth = if (selectedMonthKey == "ALL") {
                        "सर्व महिने"
                    } else {
                        formatMonthDisplay(selectedMonthKey)
                    }
                    Text(
                        text = "$displayMonth मधील कोणतेही अहवाल आढळले नाहीत.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(filteredReports, key = { it.id }) { report ->
                        val canonicalId = DailyReport.docIdForDate(report.date)
                        val isCloudSynced = report.id !in syncStatus.pendingReportIds &&
                            canonicalId !in syncStatus.pendingReportIds
                        ReportItemCard(
                            report = report,
                            nowDateTime = nowDateTime,
                            waLeadMinutes = waLeadMinutes,
                            waLocationName = waLocationName,
                            isEmployeeSession = isEmployeeSession,
                            currentEmployeeName = currentEmployeeName,
                            isReadOnly = isReadOnly,
                            isCloudSynced = isCloudSynced,
                            onEdit = { onEditReport(report) },
                            onViewPdf = {
                                val file = PdfGeneratorService.generatePdf(context, listOf(report))
                                PdfGeneratorService.openPdfFile(context, file)
                            },
                            onSharePdf = {
                                val file = PdfGeneratorService.generatePdf(context, listOf(report))
                                PdfGeneratorService.sharePdfFile(context, file)
                            },
                            onDelete = { reportToDelete = report },
                            onClickPreview = { selectedReportForPreview = report },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    // Report Preview Dialog (Wide mobile-friendly dialog)
    selectedReportForPreview?.let { report ->
        Dialog(
            onDismissRequest = { selectedReportForPreview = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .heightIn(max = 700.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerBlue)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "PDF Report Preview",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${report.date} • ${report.dayOfWeek}",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                        IconButton(onClick = {
                            AppHaptics.trigger(context)
                            selectedReportForPreview = null
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }

                    // PDF Document Body
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        ReportDocumentView(report = report)
                    }

                    // Bottom Action Bar
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                val file = PdfGeneratorService.generatePdf(context, listOf(report))
                                PdfGeneratorService.sharePdfFile(context, file)
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                AppHaptics.trigger(context)
                                val file = PdfGeneratorService.generatePdf(context, listOf(report))
                                PdfGeneratorService.openPdfFile(context, file)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentBlue,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View PDF", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            AppHaptics.trigger(context)
                            selectedReportForPreview = null
                        }) {
                            Text("Close", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    reportToDelete?.let { report ->
        AlertDialog(
            onDismissRequest = { reportToDelete = null },
            title = { Text("अहवाल हटवा?") },
            text = { Text("${report.date} चा दैनिक अहवाल कायमस्वरूपी हटवायचा आहे का?") },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        reportToDelete = null
                        FirestoreSyncManager.runWithSaveToast(context, "Report Deleted") { onCloudResult ->
                            onDeleteReport(report, onCloudResult)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    reportToDelete = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ReportItemCard(
    report: DailyReport,
    nowDateTime: LocalDateTime,
    waLeadMinutes: Int,
    waLocationName: String,
    isEmployeeSession: Boolean,
    currentEmployeeName: String?,
    isReadOnly: Boolean,
    isCloudSynced: Boolean,
    onEdit: () -> Unit,
    onViewPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onDelete: () -> Unit,
    onClickPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val dateData = parseDateBadgeData(report.date, report.dayOfWeek)
    val parsedReportDate = remember(report.date) { parseReportDateStrict(report.date) }
    val isShift1Live = report.shift1Staff.any { it.isNotBlank() } &&
        isShiftWhatsAppActive(parsedReportDate, 1, nowDateTime, waLeadMinutes)
    val isShift2Live = report.shift2Staff.any { it.isNotBlank() } &&
        isShiftWhatsAppActive(parsedReportDate, 2, nowDateTime, waLeadMinutes)
    val isShift3Live = report.shift3Staff.any { it.isNotBlank() } &&
        isShiftWhatsAppActive(parsedReportDate, 3, nowDateTime, waLeadMinutes)
    val editColor = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val redColor = if (isDark) Color(0xFFEF9A9A) else Color(0xFFD32F2F)
    val shareColor = if (isDark) Color(0xFFCE93D8) else Color(0xFF7B1FA2)
    val syncFg = if (isCloudSynced) {
        if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    } else {
        if (isDark) Color(0xFFFFB74D) else Color(0xFFD96408)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                AppHaptics.trigger(context)
                onClickPreview()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
            // Left Date Badge + Cloud Sync Pill
            Column(
                modifier = Modifier.width(68.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    // Navy Top Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1B365D))
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = dateData.dayNumber,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = dateData.monthShort,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = dateData.year,
                                color = Color.White,
                                fontSize = 10.sp
                            )
                        }
                    }
                    // Orange Bottom Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFF8C00))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dateData.dayShort,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // Cloud Sync Status Badge
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            Toast.makeText(
                                context,
                                if (isCloudSynced) {
                                    "Saved & Synced to Cloud ✓"
                                } else {
                                    "Pending Cloud Upload (Will sync when online)"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCloudSynced) Icons.Default.CloudDone else Icons.Default.CloudUpload,
                            contentDescription = if (isCloudSynced) "Synced to Cloud" else "Pending Cloud Sync",
                            tint = syncFg,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Middle Shift Summary matching screenshot
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1st Shift
                ShiftSummaryRow(
                    iconEmoji = "☀️",
                    shiftLabel = "1st ",
                    guards = report.shift1Staff,
                    isLive = isShift1Live,
                    isDark = isDark
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // 2nd Shift
                ShiftSummaryRow(
                    iconEmoji = "🌤️",
                    shiftLabel = "2nd",
                    guards = report.shift2Staff,
                    isLive = isShift2Live,
                    isDark = isDark
                )
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // 3rd Shift
                ShiftSummaryRow(
                    iconEmoji = "🌙",
                    shiftLabel = "3rd ",
                    guards = report.shift3Staff,
                    isLive = isShift3Live,
                    isDark = isDark
                )

                if (report.specialNote.isNotBlank()) {
                    val noteRedColor = if (isDark) Color(0xFFEF5350) else Color(0xFFD32F2F)
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append("विशेष टिप : ")
                            }
                            append(report.specialNote.trim())
                        },
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = noteRedColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right Action Buttons Column matching screenshot
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isReadOnly) {
                    // Edit Button
                    ActionCircleIconButton(
                        icon = Icons.Default.Edit,
                        color = editColor,
                        onClick = onEdit
                    )
                }
                // PDF Button
                ActionCircleIconButton(
                    icon = Icons.Default.Description,
                    color = redColor,
                    onClick = onViewPdf
                )
                // Share Button
                ActionCircleIconButton(
                    icon = Icons.Default.Share,
                    color = shareColor,
                    onClick = onSharePdf
                )
                if (!isReadOnly) {
                    // Delete Button
                    ActionCircleIconButton(
                        icon = Icons.Default.Delete,
                        color = redColor,
                        onClick = onDelete
                    )
                }
            }
            }

            // Option B: Per-shift WhatsApp send chips
            // Admin sees all 3 shifts; Employee sees ONLY shifts where they have Duty or OT
            val shiftItems = listOf(
                Triple(1, "1st Shift", report.shift1Staff),
                Triple(2, "2nd Shift", report.shift2Staff),
                Triple(3, "3rd Shift", report.shift3Staff)
            )
            val visibleWaItems = if (isEmployeeSession) {
                shiftItems.filter { (_, _, staffList) ->
                    !currentEmployeeName.isNullOrBlank() &&
                        staffList.any { entry ->
                            entry.isNotBlank() && EmployeeNameMapper.matchesSamePerson(entry, currentEmployeeName)
                        }
                }
            } else {
                shiftItems
            }
            if (visibleWaItems.isNotEmpty()) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleWaItems.forEach { (shiftNumber, label, staffList) ->
                        val shiftTime = ShiftWhatsAppFormatter.shiftTimeLabel(shiftNumber)
                        val isShiftOn = when (shiftNumber) {
                            1 -> isShift1Live
                            2 -> isShift2Live
                            else -> isShift3Live
                        }
                        ShiftWhatsAppChip(
                            label = label,
                            enabled = isShiftOn,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                DailyReminderHelper.markShiftWaSent(context, report.date, shiftNumber)
                                val msg = ShiftWhatsAppFormatter.buildMessage(
                                    shiftTime = shiftTime,
                                    staffList = staffList,
                                    locationName = waLocationName
                                )
                                ShiftWhatsAppFormatter.shareToWhatsApp(context, msg)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftWhatsAppChip(
    label: String,
    enabled: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeBg = if (isDark) Color(0xFF143322) else Color(0xFFE7F8EE)
    val activeBorder = if (isDark) Color(0xFF25D366).copy(alpha = 0.50f) else Color(0xFF25D366).copy(alpha = 0.65f)
    val activeFg = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val disabledBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val disabledBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val disabledFg = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .then(
                if (enabled) {
                    Modifier.clickable {
                        AppHaptics.trigger(context)
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(9.dp),
        color = if (enabled) activeBg else disabledBg,
        border = BorderStroke(1.dp, if (enabled) activeBorder else disabledBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Send $label on WhatsApp",
                tint = if (enabled) activeFg else disabledFg,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) activeFg else disabledFg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActionCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .border(1.dp, color.copy(alpha = 0.6f), CircleShape)
            .clip(CircleShape)
            .clickable {
                AppHaptics.trigger(context)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ShiftSummaryRow(
    iconEmoji: String,
    shiftLabel: String,
    guards: List<String>,
    isLive: Boolean = false,
    isDark: Boolean = false
) {
    val activeGuards = guards.filter { it.isNotBlank() }
    val liveLabelColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val liveGuardColor = if (isDark) Color(0xFFDCFCE7) else Color(0xFF14532D)
    val liveBg = if (isDark) Color(0xFF143322) else Color(0xFFE7F8EE)
    val liveBorder = Color(0xFF25D366).copy(alpha = if (isDark) 0.50f else 0.45f)
    val livePillBg = if (isDark) Color(0xFF22C55E) else Color(0xFF16A34A)
    val labelColor = if (isLive) liveLabelColor else MaterialTheme.colorScheme.onSurface
    val guardColor = if (isLive) liveGuardColor else MaterialTheme.colorScheme.onSurface

    val rowContent: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isLive) Modifier.padding(horizontal = 5.dp, vertical = 5.dp) else Modifier
                )
        ) {
            Column(
                modifier = Modifier.width(52.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = iconEmoji,
                        fontSize = 11.5.sp,
                        modifier = Modifier.width(18.dp)
                    )
                    Text(
                        text = shiftLabel.trim(),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = labelColor,
                        modifier = Modifier.width(26.dp)
                    )
                    Text(
                        text = ":",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = labelColor,
                        modifier = Modifier.width(8.dp)
                    )
                }
                if (isLive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = livePillBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = "LIVE",
                                fontSize = 7.5.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            if (activeGuards.isEmpty()) {
                Text("-", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    activeGuards.forEach { guardName ->
                        val displayGuardName = remember(guardName) {
                            EmployeeNameMapper.toMarathiPdfName(guardName).replace("\n", " ").trim()
                        }
                        var fittedFontSize by remember(displayGuardName) { mutableFloatStateOf(13f) }
                        Text(
                            text = displayGuardName,
                            fontSize = fittedFontSize.sp,
                            fontWeight = if (isLive) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = guardColor,
                            modifier = Modifier.fillMaxWidth(),
                            onTextLayout = { layoutResult ->
                                if (layoutResult.hasVisualOverflow && fittedFontSize > 9.0f) {
                                    fittedFontSize = (fittedFontSize - 0.5f).coerceAtLeast(9.0f)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (isLive) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = liveBg,
            border = BorderStroke(1.dp, liveBorder)
        ) {
            rowContent()
        }
    } else {
        rowContent()
    }
}

private data class DateBadgeData(
    val dayNumber: String,
    val monthShort: String,
    val year: String,
    val dayShort: String
)

private fun parseDateBadgeData(dateStr: String, dayOfWeek: String): DateBadgeData {
    return try {
        val parts = dateStr.split("-")
        val day = parts.getOrNull(0) ?: "01"
        val monthNum = parts.getOrNull(1)?.toIntOrNull() ?: 11
        val yr = parts.getOrNull(2) ?: "2026"
        val monthShort = when (monthNum) {
            1 -> "JAN"; 2 -> "FEB"; 3 -> "MAR"; 4 -> "APR"; 5 -> "MAY"; 6 -> "JUN"
            7 -> "JUL"; 8 -> "AUG"; 9 -> "SEP"; 10 -> "OCT"; 11 -> "NOV"; 12 -> "DEC"
            else -> "NOV"
        }
        val marathiDay = when (dayOfWeek.trim().lowercase()) {
            "सोमवार", "monday", "mon" -> "सोमवार"
            "मंगळवार", "tuesday", "tue" -> "मंगळवार"
            "बुधवार", "wednesday", "wed" -> "बुधवार"
            "गुरुवार", "thursday", "thu" -> "गुरुवार"
            "शुक्रवार", "friday", "fri" -> "शुक्रवार"
            "शनिवार", "saturday", "sat" -> "शनिवार"
            "रविवार", "sunday", "sun" -> "रविवार"
            else -> dayOfWeek.trim().ifBlank { "सोमवार" }
        }
        DateBadgeData(day, monthShort, yr, marathiDay)
    } catch (_: Exception) {
        DateBadgeData("30", "NOV", "2026", "सोमवार")
    }
}

private fun normalizeReportDigits(input: String): String {
    val devanagariDigits = "०१२३४५६७८९"
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val idx = devanagariDigits.indexOf(ch)
        if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
    }
    return sb.toString()
}

private fun parseReportDateStrict(rawDate: String): LocalDate? {
    val norm = normalizeReportDigits(rawDate.trim()).replace('/', '-')
    return try {
        val parts = norm.split("-")
        if (parts.size != 3) return null
        val d = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val y = parts[2].toIntOrNull() ?: return null
        LocalDate.of(y, m, d)
    } catch (_: Exception) {
        null
    }
}

private fun isShiftWhatsAppActive(
    reportDate: LocalDate?,
    shiftNumber: Int,
    now: LocalDateTime,
    leadMinutes: Int = DailyReminderHelper.DEFAULT_WA_LEAD_MINUTES
): Boolean {
    if (reportDate == null) return false
    val today = now.toLocalDate()
    val minutesNow = now.hour * 60 + now.minute
    val safeLead = leadMinutes.coerceIn(1, 120)
    val shift1Start = 7 * 60 - safeLead
    val shift2Start = 15 * 60 - safeLead
    val shift3Start = 23 * 60 - safeLead

    return when (shiftNumber) {
        1 -> reportDate == today && minutesNow in shift1Start until shift2Start
        2 -> reportDate == today && minutesNow in shift2Start until shift3Start
        3 -> (reportDate == today && minutesNow >= shift3Start) ||
            (reportDate == today.minusDays(1) && minutesNow < shift1Start)
        else -> false
    }
}

private fun millisUntilNextShiftBoundary(
    now: LocalDateTime,
    leadMinutes: Int = DailyReminderHelper.DEFAULT_WA_LEAD_MINUTES
): Long {
    val today = now.toLocalDate()
    val (h1, m1) = DailyReminderHelper.waReminderHourMinute(1, leadMinutes)
    val (h2, m2) = DailyReminderHelper.waReminderHourMinute(2, leadMinutes)
    val (h3, m3) = DailyReminderHelper.waReminderHourMinute(3, leadMinutes)
    val boundaries = listOf(
        LocalDateTime.of(today, LocalTime.of(h1, m1)),
        LocalDateTime.of(today, LocalTime.of(h2, m2)),
        LocalDateTime.of(today, LocalTime.of(h3, m3)),
        LocalDateTime.of(today.plusDays(1), LocalTime.MIDNIGHT),
        LocalDateTime.of(today.plusDays(1), LocalTime.of(h1, m1))
    )
    val next = boundaries.firstOrNull { it.isAfter(now) }
        ?: LocalDateTime.of(today.plusDays(1), LocalTime.of(h1, m1))
    return Duration.between(now, next).toMillis().coerceIn(1_000L, 30_000L)
}

private fun getReportMonthKey(dateStr: String): String {
    return try {
        val parts = normalizeReportDigits(dateStr).split("-")
        val monthNum = (parts.getOrNull(1)?.toIntOrNull() ?: 11).coerceIn(1, 12)
        val yearNum = parts.getOrNull(2)?.toIntOrNull() ?: 2026
        String.format(java.util.Locale.US, "%02d-%04d", monthNum, yearNum)
    } catch (_: Exception) {
        "11-2026"
    }
}

private fun computeMissingDatesForMonth(monthKey: String, reports: List<DailyReport>): List<String> {
    val parts = monthKey.split("-")
    if (parts.size < 2) return emptyList()
    val monthNum = parts[0].toIntOrNull() ?: return emptyList()
    val yearNum = parts[1].toIntOrNull() ?: return emptyList()

    val targetYm = YearMonth.of(yearNum, monthNum)
    val today = LocalDate.now()
    val currentYm = YearMonth.from(today)
    if (targetYm.isAfter(currentYm)) return emptyList()

    val endDay = if (targetYm == currentYm) today.dayOfMonth else targetYm.lengthOfMonth()
    val existingDates = reports
        .filter { getReportMonthKey(it.date) == monthKey }
        .map { normalizeReportDigits(it.date.trim()) }
        .toSet()

    val formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    val missing = mutableListOf<String>()
    for (day in 1..endDay) {
        val formatted = LocalDate.of(yearNum, monthNum, day).format(formatter)
        if (formatted !in existingDates) {
            missing.add(formatted)
        }
    }
    return missing
}
