package com.uom.vvdmc.dr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.getMarathiDay
import com.uom.vvdmc.dr.pdf.PdfGeneratorService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DailyEntryScreen(
    staffRepository: StaffRepository,
    onSaveReport: (DailyReport, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    reportToEdit: DailyReport? = null,
    existingReportDates: Set<String> = emptySet(),
    preselectedDate: String? = null,
    onPreselectedDateConsumed: () -> Unit = {},
    onOpenMenu: () -> Unit = {}
) {
    val context = LocalContext.current
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val staffListOptions = remember(staffSyncVersion) {
        staffRepository.getStaffList().map { EmployeeNameMapper.toMarathiPdfName(it) }
    }

    var dateText by remember {
        mutableStateOf(
            reportToEdit?.date
                ?: preselectedDate
                ?: LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        )
    }
    var dayText by remember {
        mutableStateOf(
            reportToEdit?.dayOfWeek
                ?: parseDateDayOrToday(preselectedDate)
        )
    }
    var showOverwriteConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(preselectedDate) {
        if (preselectedDate != null && reportToEdit == null) {
            dateText = preselectedDate
            dayText = parseDateDayOrToday(preselectedDate)
            onPreselectedDateConsumed()
        }
    }

    val normalizedExistingDates = remember(existingReportDates.toList()) {
        existingReportDates.map { normalizeEntryDigits(it.trim()) }.toSet()
    }
    val isDuplicateDate = remember(dateText, reportToEdit, normalizedExistingDates) {
        reportToEdit == null && normalizedExistingDates.contains(normalizeEntryDigits(dateText.trim()))
    }

    // Helper to open Native DatePicker Calendar Dialog
    val openCalendarPicker = {
        val cal = java.util.Calendar.getInstance()
        val parts = dateText.split("-")
        var initDay = cal.get(java.util.Calendar.DAY_OF_MONTH)
        var initMonth = cal.get(java.util.Calendar.MONTH)
        var initYear = cal.get(java.util.Calendar.YEAR)

        if (parts.size == 3) {
            val d = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val y = parts[2].toIntOrNull()
            if (d != null && m != null && y != null) {
                initDay = d
                initMonth = m - 1
                initYear = y
            }
        }

        android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val formattedDate = String.format(java.util.Locale.US, "%02d-%02d-%04d", dayOfMonth, month + 1, year)
                dateText = formattedDate
                val localDate = LocalDate.of(year, month + 1, dayOfMonth)
                dayText = getMarathiDay(localDate.dayOfWeek.value)
            },
            initYear,
            initMonth,
            initDay
        ).show()
    }

    // 1. Duty Staff & Reliever Options
    val dutyStaffOptions = remember(staffListOptions) {
        val list = mutableListOf<String>()
        staffListOptions.forEach { name -> list.add(name) }
        staffListOptions.forEach { name -> list.add("$name (OT)") }
        staffListOptions.forEach { name -> list.add("$name (OFF OT)") }
        list
    }

    // 2. OT Options
    val otStaffOptions = remember(staffListOptions) {
        val list = mutableListOf<String>()
        staffListOptions.forEach { name -> list.add("$name (OT)") }
        staffListOptions.forEach { name -> list.add("$name (OFF OT)") }
        list
    }

    // 3. Absent Options
    val absentStaffOptions = remember(staffListOptions) {
        val list = mutableListOf<String>()
        staffListOptions.forEach { name -> list.add(name) }
        staffListOptions.forEach { name -> list.add("$name (OFF)") }
        list.add("अतिरिक्त काम")
        list.add("अतिरिक्त काम (Weekly OFF OT)")
        list
    }

    fun mapLinesToMarathi(raw: String): String {
        return raw.split("\n").joinToString("\n") { line ->
            val trimmed = line.trim()
            when {
                trimmed.isBlank() -> ""
                trimmed == "अतिरिक्त काम" || trimmed == "अतिरिक्त काम (Weekly OFF OT)" -> trimmed
                else -> EmployeeNameMapper.toMarathiPdfName(trimmed)
            }
        }
    }

    val shift1Staff = remember {
        mutableStateListOf<String>().apply {
            addAll(reportToEdit?.shift1Staff?.map { EmployeeNameMapper.toMarathiPdfName(it) }?.ifEmpty { listOf("") } ?: listOf(""))
        }
    }
    val shift2Staff = remember {
        mutableStateListOf<String>().apply {
            addAll(reportToEdit?.shift2Staff?.map { EmployeeNameMapper.toMarathiPdfName(it) }?.ifEmpty { listOf("") } ?: listOf(""))
        }
    }
    val shift3Staff = remember {
        mutableStateListOf<String>().apply {
            addAll(reportToEdit?.shift3Staff?.map { EmployeeNameMapper.toMarathiPdfName(it) }?.ifEmpty { listOf("", "") } ?: listOf("", ""))
        }
    }
    val relievers = remember {
        mutableStateListOf<String>().apply {
            addAll(reportToEdit?.relievers?.map { EmployeeNameMapper.toMarathiPdfName(it) }?.ifEmpty { listOf("") } ?: listOf(""))
        }
    }

    var shift1Absent by remember { mutableStateOf(mapLinesToMarathi(reportToEdit?.shift1Absent ?: "")) }
    var shift1Ot by remember { mutableStateOf(mapLinesToMarathi(reportToEdit?.shift1Ot ?: "")) }
    var shift2Absent by remember { mutableStateOf(mapLinesToMarathi(reportToEdit?.shift2Absent ?: "")) }
    var shift2Ot by remember { mutableStateOf(mapLinesToMarathi(reportToEdit?.shift2Ot ?: "")) }

    val initialShift3AbsentLines = mapLinesToMarathi(reportToEdit?.shift3Absent ?: "").split("\n")
    val initialShift3OtLines = mapLinesToMarathi(reportToEdit?.shift3Ot ?: "").split("\n")

    var shift3Absent1 by remember { mutableStateOf(initialShift3AbsentLines.getOrNull(0) ?: "") }
    var shift3Ot1 by remember { mutableStateOf(initialShift3OtLines.getOrNull(0) ?: "") }
    var shift3Absent2 by remember { mutableStateOf(initialShift3AbsentLines.getOrNull(1) ?: "") }
    var shift3Ot2 by remember { mutableStateOf(initialShift3OtLines.getOrNull(1) ?: "") }
    var specialNote by remember { mutableStateOf(reportToEdit?.specialNote ?: "") }

    val clearEntryFields: () -> Unit = {
        shift1Staff.clear()
        shift1Staff.add("")
        shift2Staff.clear()
        shift2Staff.add("")
        shift3Staff.clear()
        shift3Staff.add("")
        shift3Staff.add("") // Ensure 2 dropdowns for Shift 3 on clear
        relievers.clear()
        relievers.add("")
        shift1Absent = ""
        shift1Ot = ""
        shift2Absent = ""
        shift2Ot = ""
        shift3Absent1 = ""
        shift3Ot1 = ""
        shift3Absent2 = ""
        shift3Ot2 = ""
        specialNote = ""
    }

    // Populate fields only when editing an existing report (no prefilled schedule for new entry)
    LaunchedEffect(reportToEdit) {
        if (reportToEdit == null) {
            clearEntryFields()
        } else {
            dateText = reportToEdit.date
            dayText = reportToEdit.dayOfWeek
            shift1Staff.clear()
            shift1Staff.addAll(reportToEdit.shift1Staff.map { EmployeeNameMapper.toMarathiPdfName(it) }.ifEmpty { listOf("") })
            shift2Staff.clear()
            shift2Staff.addAll(reportToEdit.shift2Staff.map { EmployeeNameMapper.toMarathiPdfName(it) }.ifEmpty { listOf("") })
            shift3Staff.clear()
            shift3Staff.addAll(reportToEdit.shift3Staff.map { EmployeeNameMapper.toMarathiPdfName(it) }.ifEmpty { listOf("", "") })
            relievers.clear()
            relievers.addAll(reportToEdit.relievers.map { EmployeeNameMapper.toMarathiPdfName(it) }.ifEmpty { listOf("") })
            shift1Absent = mapLinesToMarathi(reportToEdit.shift1Absent)
            shift1Ot = mapLinesToMarathi(reportToEdit.shift1Ot).ifBlank {
                shift1Staff.map { it.trim() }.filter { isOtSelection(it) }.joinToString("\n")
            }
            shift2Absent = mapLinesToMarathi(reportToEdit.shift2Absent)
            shift2Ot = mapLinesToMarathi(reportToEdit.shift2Ot).ifBlank {
                shift2Staff.map { it.trim() }.filter { isOtSelection(it) }.joinToString("\n")
            }
            val absLines = mapLinesToMarathi(reportToEdit.shift3Absent).split("\n")
            val otLines = mapLinesToMarathi(reportToEdit.shift3Ot).split("\n")
            shift3Absent1 = absLines.getOrNull(0) ?: ""
            shift3Absent2 = absLines.getOrNull(1) ?: ""
            val shift3OtFromStaff = shift3Staff.map { it.trim() }.filter { isOtSelection(it) }
            shift3Ot1 = (otLines.getOrNull(0) ?: "").ifBlank { shift3OtFromStaff.getOrNull(0) ?: "" }
            shift3Ot2 = (otLines.getOrNull(1) ?: "").ifBlank { shift3OtFromStaff.getOrNull(1) ?: "" }
            specialNote = reportToEdit.specialNote
        }
    }

    val syncShift1Ot: (Boolean) -> Unit = { hadOtChange ->
        val otList = shift1Staff.map { it.trim() }.filter { isOtSelection(it) }
        if (otList.isNotEmpty() || hadOtChange) {
            shift1Ot = otList.joinToString("\n")
        }
    }

    val syncShift2Ot: (Boolean) -> Unit = { hadOtChange ->
        val otList = shift2Staff.map { it.trim() }.filter { isOtSelection(it) }
        if (otList.isNotEmpty() || hadOtChange) {
            shift2Ot = otList.joinToString("\n")
        }
    }

    val syncShift3Ot: (Boolean) -> Unit = { hadOtChange ->
        val otList = shift3Staff.map { it.trim() }.filter { isOtSelection(it) }
        if (otList.isNotEmpty() || hadOtChange) {
            shift3Ot1 = otList.getOrNull(0) ?: ""
            shift3Ot2 = otList.drop(1).joinToString("\n")
        }
    }

    val combinedShift3Absent = listOf(shift3Absent1, shift3Absent2).filter { it.isNotBlank() }.joinToString("\n")
    val combinedShift3Ot = listOf(shift3Ot1, shift3Ot2).filter { it.isNotBlank() }.joinToString("\n")

    val currentReport = DailyReport(
        id = reportToEdit?.id ?: DailyReport.docIdForDate(dateText),
        date = dateText,
        dayOfWeek = dayText,
        shift1Staff = shift1Staff.toList(),
        shift2Staff = shift2Staff.toList(),
        shift3Staff = shift3Staff.toList(),
        relievers = relievers.toList(),
        shift1Absent = shift1Absent,
        shift1Ot = shift1Ot,
        shift2Absent = shift2Absent,
        shift2Ot = shift2Ot,
        shift3Absent = combinedShift3Absent,
        shift3Ot = combinedShift3Ot,
        specialNote = specialNote
    )

    val isDark = isAppDarkTheme()
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val shift1Color = if (isDark) Color(0xFFFFB74D) else Color(0xFFE65100)
    val shift2Color = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val shift3Color = if (isDark) Color(0xFF9FA8DA) else Color(0xFF3F51B5)
    val relieverColor = if (isDark) Color(0xFF4DB6AC) else Color(0xFF00897B)
    val deleteRed = if (isDark) Color(0xFFEF9A9A) else Color(0xFFC62828)

    val view = LocalView.current
    val density = LocalDensity.current
    var bottomCoveredByParentPx by remember { mutableIntStateOf(0) }
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val neededImeBottomDp = with(density) {
        (imeBottomPx - bottomCoveredByParentPx).coerceAtLeast(0).toDp()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { coords ->
                val windowHeight = view.rootView.height
                if (windowHeight > 0) {
                    val screenBottom = coords.boundsInWindow().bottom.roundToInt()
                    bottomCoveredByParentPx = (windowHeight - screenBottom).coerceAtLeast(0)
                }
            }
    ) {
        // Top Header Bar matching all screens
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
                text = "Daily Entry",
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

        val scrollState = rememberScrollState()
        val coroutineScope = rememberCoroutineScope()
        val specialRemarksBringIntoView = remember { BringIntoViewRequester() }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = neededImeBottomDp)
                .verticalScroll(scrollState)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        // 1. तारीख आणि वार Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "तारीख आणि वार",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = accentBlue
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Date Field opens Calendar Picker on Click!
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = dateText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("दिनांक (Date)") },
                            trailingIcon = {
                                IconButton(onClick = {
                                    AppHaptics.trigger(context)
                                    openCalendarPicker()
                                }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = "Open Calendar", tint = accentBlue)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        // Transparent overlay to capture clicks anywhere on the field
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable {
                                    AppHaptics.trigger(context)
                                    openCalendarPicker()
                                }
                        )
                    }

                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { dayText = it },
                        label = { Text("वार (Day)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isDuplicateDate) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF3A280A) else Color(0xFFFFF4E5)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFFFFB74D) else Color(0xFFE65100),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$dateText चा अहवाल आधीच सेव्ह आहे (सेव्ह केल्यास अपडेट होईल)",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                color = if (isDark) Color(0xFFFFE0B2) else Color(0xFF8D4004),
                                modifier = Modifier
                                    .weight(1f)
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 1200,
                                        initialDelayMillis = 600,
                                        velocity = 36.dp
                                    )
                            )
                        }
                    }
                }
            }
        }

        // 2. कर्तव्य पाळी सुरक्षारक्षक Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "कर्तव्य पाळी सुरक्षारक्षक",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = accentBlue
                    )
                }

                // पहिली पाळी
                ShiftDutyItem(
                    shiftTitle = "पहिली पाळी (07:00 ते 15:00)",
                    titleColor = shift1Color,
                    indicatorColor = shift1Color,
                    icon = Icons.Default.WbSunny,
                    staffList = shift1Staff,
                    staffOptions = dutyStaffOptions,
                    minCompulsoryCount = 1,
                    onStaffChanged = syncShift1Ot
                )

                // दुसरी पाळी
                ShiftDutyItem(
                    shiftTitle = "दुसरी पाळी (15:00 ते 23:00)",
                    titleColor = shift2Color,
                    indicatorColor = shift2Color,
                    icon = Icons.Default.WbCloudy,
                    staffList = shift2Staff,
                    staffOptions = dutyStaffOptions,
                    minCompulsoryCount = 1,
                    onStaffChanged = syncShift2Ot
                )

                // तिसरी पाळी (2 Compulsory Guard Dropdowns)
                ShiftDutyItem(
                    shiftTitle = "तिसरी पाळी (23:00 ते 07:00)",
                    titleColor = shift3Color,
                    indicatorColor = shift3Color,
                    icon = Icons.Default.Nightlight,
                    staffList = shift3Staff,
                    staffOptions = dutyStaffOptions,
                    minCompulsoryCount = 2,
                    onStaffChanged = syncShift3Ot
                )
            }
        }

        // 3. रिलीव्हर Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .background(relieverColor, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = relieverColor,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "रिलीव्हर (Reliever)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = relieverColor
                    )
                }

                relievers.forEachIndexed { idx, name ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StaffDropdownTextField(
                            value = name,
                            onValueChange = { relievers[idx] = it },
                            label = "रिलीव्हर",
                            staffOptions = dutyStaffOptions,
                            modifier = Modifier.weight(1f)
                        )
                        if (relievers.size > 1) {
                            IconButton(onClick = {
                                AppHaptics.trigger(context)
                                relievers.removeAt(idx)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = deleteRed)
                            }
                        }
                    }
                }
            }
        }

        // 4. अतिरिक्त काम / गैरहजर व ओटी Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "अतिरिक्त काम / गैरहजर व ओटी विवरण",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = accentBlue
                )

                // Shift 1 OT & Absent
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShiftHeaderRow(
                        shiftTitle = "पहिली पाळी (07:00 ते 15:00)",
                        titleColor = shift1Color,
                        indicatorColor = shift1Color,
                        icon = Icons.Default.WbSunny
                    )
                    StaffDropdownTextField(
                        value = shift1Absent,
                        onValueChange = { shift1Absent = it },
                        label = "गैरहजर (Shift 1)",
                        staffOptions = absentStaffOptions
                    )
                    StaffDropdownTextField(
                        value = shift1Ot,
                        onValueChange = { shift1Ot = it },
                        label = "ओटी करणारे (Shift 1)",
                        staffOptions = otStaffOptions
                    )
                }

                // Shift 2 OT & Absent
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShiftHeaderRow(
                        shiftTitle = "दुसरी पाळी (15:00 ते 23:00)",
                        titleColor = shift2Color,
                        indicatorColor = shift2Color,
                        icon = Icons.Default.WbCloudy
                    )
                    StaffDropdownTextField(
                        value = shift2Absent,
                        onValueChange = { shift2Absent = it },
                        label = "गैरहजर (Shift 2)",
                        staffOptions = absentStaffOptions
                    )
                    StaffDropdownTextField(
                        value = shift2Ot,
                        onValueChange = { shift2Ot = it },
                        label = "ओटी करणारे (Shift 2)",
                        staffOptions = otStaffOptions
                    )
                }

                // Shift 3 OT & Absent
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShiftHeaderRow(
                        shiftTitle = "तिसरी पाळी (23:00 ते 07:00)",
                        titleColor = shift3Color,
                        indicatorColor = shift3Color,
                        icon = Icons.Default.Nightlight
                    )
                    StaffDropdownTextField(
                        value = shift3Absent1,
                        onValueChange = { shift3Absent1 = it },
                        label = "गैरहजर १ (Shift 3)",
                        staffOptions = absentStaffOptions
                    )
                    StaffDropdownTextField(
                        value = shift3Ot1,
                        onValueChange = { shift3Ot1 = it },
                        label = "ओटी करणारे १ (Shift 3)",
                        staffOptions = otStaffOptions
                    )
                    StaffDropdownTextField(
                        value = shift3Absent2,
                        onValueChange = { shift3Absent2 = it },
                        label = "गैरहजर २ (Shift 3)",
                        staffOptions = absentStaffOptions
                    )
                    StaffDropdownTextField(
                        value = shift3Ot2,
                        onValueChange = { shift3Ot2 = it },
                        label = "ओटी करणारे २ (Shift 3)",
                        staffOptions = otStaffOptions
                    )
                }
            }
        }

        // 5. विशेष टिप Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(specialRemarksBringIntoView),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "विशेष टिप (Special Remarks)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = accentBlue
                    )
                }
                OutlinedTextField(
                    value = specialNote,
                    onValueChange = { specialNote = it },
                    placeholder = { Text("काही महत्त्वाच्या नोंदी किंवा टिप...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                coroutineScope.launch {
                                    delay(220)
                                    specialRemarksBringIntoView.bringIntoView()
                                }
                            }
                        },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Bottom Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    AppHaptics.trigger(context)
                    clearEntryFields()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = deleteRed)
            ) {
                Icon(Icons.Default.Close, contentDescription = null, tint = deleteRed)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    AppHaptics.trigger(context)
                    if (isDuplicateDate) {
                        showOverwriteConfirmDialog = true
                    } else {
                        val savedReport = currentReport
                        clearEntryFields()
                        FirestoreSyncManager.runWithSaveToast(context, "Report Saved") { onCloudResult ->
                            onSaveReport(savedReport, onCloudResult)
                        }
                        val pdfFile = PdfGeneratorService.generatePdf(context, listOf(savedReport))
                        PdfGeneratorService.openPdfFile(context, pdfFile)
                    }
                },
                modifier = Modifier
                    .weight(1.5f)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0288D1),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save & View PDF", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showOverwriteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showOverwriteConfirmDialog = false },
            title = { Text("अहवाल आधीच अस्तित्वात आहे") },
            text = {
                Text("$dateText चा अहवाल आधीच जतन केलेला आहे. जुना अहवाल बदलून नवीन माहिती सेव्ह करायची का?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        showOverwriteConfirmDialog = false
                        val savedReport = currentReport
                        clearEntryFields()
                        FirestoreSyncManager.runWithSaveToast(context, "Report Updated") { onCloudResult ->
                            onSaveReport(savedReport, onCloudResult)
                        }
                        val pdfFile = PdfGeneratorService.generatePdf(context, listOf(savedReport))
                        PdfGeneratorService.openPdfFile(context, pdfFile)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1))
                ) {
                    Text("Yes, Update")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    showOverwriteConfirmDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun normalizeEntryDigits(input: String): String {
    val devanagariDigits = "०१२३४५६७८९"
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val idx = devanagariDigits.indexOf(ch)
        if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
    }
    return sb.toString()
}

private fun parseDateDayOrToday(dateStr: String?): String {
    if (!dateStr.isNullOrBlank()) {
        try {
            val parts = normalizeEntryDigits(dateStr.trim()).split("-")
            if (parts.size == 3) {
                val d = parts[0].toInt()
                val m = parts[1].toInt()
                val y = parts[2].toInt()
                return getMarathiDay(LocalDate.of(y, m, d).dayOfWeek.value)
            }
        } catch (_: Exception) {
        }
    }
    return getMarathiDay(LocalDate.now().dayOfWeek.value)
}

@Composable
private fun ShiftHeaderRow(
    shiftTitle: String,
    titleColor: Color,
    indicatorColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .background(indicatorColor, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = titleColor,
            modifier = Modifier.padding(end = 6.dp)
        )
        Text(
            text = shiftTitle,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = titleColor
        )
    }
}

private fun isOtSelection(value: String): Boolean {
    val trimmed = value.trim()
    return trimmed.contains("(OT)", ignoreCase = true) ||
        trimmed.contains("(OFF OT)", ignoreCase = true) ||
        trimmed.endsWith(" OT", ignoreCase = true)
}

@Composable
private fun ShiftDutyItem(
    shiftTitle: String,
    titleColor: Color,
    indicatorColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    staffList: MutableList<String>,
    staffOptions: List<String>,
    minCompulsoryCount: Int = 1,
    onStaffChanged: (hadOtChange: Boolean) -> Unit = {}
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ShiftHeaderRow(
            shiftTitle = shiftTitle,
            titleColor = titleColor,
            indicatorColor = indicatorColor,
            icon = icon
        )

        val context = LocalContext.current
        val isDark = isAppDarkTheme()
        val addBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
        val deleteRed = if (isDark) Color(0xFFEF9A9A) else Color.Red

        staffList.forEachIndexed { idx, name ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val labelText = if (minCompulsoryCount > 1 || staffList.size > 1) {
                    "सुरक्षारक्षक ${idx + 1}"
                } else {
                    "सुरक्षारक्षक"
                }

                StaffDropdownTextField(
                    value = name,
                    onValueChange = { newValue ->
                        val hadOtBefore = isOtSelection(name)
                        staffList[idx] = newValue
                        onStaffChanged(hadOtBefore || isOtSelection(newValue))
                    },
                    label = labelText,
                    staffOptions = staffOptions,
                    modifier = Modifier.weight(1f)
                )

                if (staffList.size > minCompulsoryCount && idx >= minCompulsoryCount) {
                    IconButton(onClick = {
                        AppHaptics.trigger(context)
                        val removed = staffList.removeAt(idx)
                        onStaffChanged(isOtSelection(removed))
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = deleteRed)
                    }
                }
            }
        }

        TextButton(
            onClick = {
                AppHaptics.trigger(context)
                staffList.add("")
            },
            modifier = Modifier.padding(top = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = addBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Add More Guard",
                color = addBlue,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDropdownTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    staffOptions: List<String>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            staffOptions.forEach { staffName ->
                DropdownMenuItem(
                    text = { Text(staffName) },
                    onClick = {
                        AppHaptics.trigger(context)
                        onValueChange(staffName)
                        expanded = false
                    }
                )
            }
        }
    }
}
