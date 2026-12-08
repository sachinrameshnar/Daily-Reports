@file:Suppress("SpellCheckingInspection")

package com.uom.vvdmc.dr.ui

import android.net.Uri
import android.widget.Toast
import androidx.core.content.edit
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import android.content.Context
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Switch
import androidx.fragment.app.FragmentActivity
import com.uom.vvdmc.dr.security.BiometricAuthHelper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.data.AllowanceRateStore
import com.uom.vvdmc.dr.data.BackupManager
import com.uom.vvdmc.dr.data.DateRateOverride
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun MenuSubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    headerBlue: Color,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBlue)
            .padding(horizontal = 8.dp, vertical = 8.dp)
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
                tint = Color.White
            )
        }
        Text(
            text = title,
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
}

@Composable
fun AdminSettingsScreen(
    initialOtRate: String,
    initialFoodRate: String,
    onSaveAllowanceSettings: (otRate: String, foodRate: String, onCloudResult: (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    staffOptions: List<String> = emptyList(),
    onDateRateOverridesChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val buttonBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1B365D)

    var otRateInput by rememberSaveable(initialOtRate) { mutableStateOf(initialOtRate) }
    var foodRateInput by rememberSaveable(initialFoodRate) { mutableStateOf(initialFoodRate) }
    var showDateRateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MenuSubScreenTopBar(title = "Settings", onBack = onBack, headerBlue = headerBlue)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Admin Biometric Unlock Card
            val isBiometricSupported = remember(context) { BiometricAuthHelper.isBiometricHardwareAvailable(context) }
            var adminBiometricEnabled by remember {
                mutableStateOf(BiometricAuthHelper.isAdminBiometricEnabled(context))
            }

            if (isBiometricSupported) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color(0xFF1B3047) else Color(0xFFEBF3FC)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Biometric Unlock 🔓",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ॲडमिन प्रवेशासाठी फिंगरप्रिंट / फेस लॉक वापरा",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = adminBiometricEnabled,
                                onCheckedChange = { isChecked ->
                                    AppHaptics.trigger(context)
                                    if (isChecked) {
                                        val activity = context as? FragmentActivity
                                        if (activity != null) {
                                            BiometricAuthHelper.promptBiometricAuth(
                                                activity = activity,
                                                title = "Enable Admin Biometric Unlock",
                                                subtitle = "कृपया ॲडमिन प्रवेशासाठी फिंगरप्रिंट स्कॅन करा",
                                                onSuccess = {
                                                    BiometricAuthHelper.setAdminBiometricEnabled(context, true)
                                                    adminBiometricEnabled = true
                                                    Toast.makeText(context, "Admin Biometric Unlock Enabled ✓", Toast.LENGTH_SHORT).show()
                                                },
                                                onError = { err ->
                                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        } else {
                                            BiometricAuthHelper.setAdminBiometricEnabled(context, true)
                                            adminBiometricEnabled = true
                                        }
                                    } else {
                                        BiometricAuthHelper.setAdminBiometricEnabled(context, false)
                                        adminBiometricEnabled = false
                                        Toast.makeText(context, "Admin Biometric Disabled", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }
            }
            // Staff Changes Google Drive Link Card
            var staffChangesUrlInput by rememberSaveable {
                mutableStateOf(
                    context.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE)
                        .getString("staff_changes_drive_url", "https://drive.google.com/drive/folders/1EtA5_CenLxOEW_3LRyVEld95y2_2_3En?usp=drive_link") ?: ""
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderShared,
                            contentDescription = null,
                            tint = accentBlue
                        )
                        Text(
                            text = "Staff Changes Drive Link",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    OutlinedTextField(
                        value = staffChangesUrlInput,
                        onValueChange = { staffChangesUrlInput = it },
                        label = { Text("Staff Changes Google Drive Link") },
                        supportingText = { Text("वर्षनिहाय (२०२६, २०२७ इ.) कर्मचारी बदलीसंदर्भातील Google Drive लिंक येथे टाका") },
                        singleLine = false,
                        maxLines = 3,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FolderShared,
                                contentDescription = null,
                                tint = accentBlue
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            val cleanUrl = staffChangesUrlInput.trim()
                            if (cleanUrl.isNotBlank()) {
                                context.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE)
                                    .edit().putString("staff_changes_drive_url", cleanUrl).apply()
                                FirestoreSyncManager.pushStaffChangesDriveUrl(cleanUrl)
                                Toast.makeText(context, "Staff Changes Drive Link Saved ✓", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonBg,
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
                            text = "Save Drive Link",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            // Allowance Rate Settings Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = accentBlue
                        )
                        Text(
                            text = "Allowance Rate Settings",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    OutlinedTextField(
                        value = otRateInput,
                        onValueChange = { newVal ->
                            otRateInput = newVal.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("OT भत्ता दर (₹) सेट") },
                        supportingText = { Text("प्रति OT पाळी दर (PDF Bills -> OT Allowance साठी)") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFFFFCC80) else Color(0xFFE65100)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.CurrencyRupee,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = foodRateInput,
                        onValueChange = { newVal ->
                            foodRateInput = newVal.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("भोजन भत्ता दर (₹) सेट") },
                        supportingText = { Text("फक्त OT असेल तेव्हा भोजन भत्ता दर (PDF Bills -> Food Allowance)") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Restaurant,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF80CBC4) else Color(0xFF00695C)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.CurrencyRupee,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            val cleanOt = otRateInput.ifBlank { "500" }
                            val cleanFood = foodRateInput.ifBlank { "100" }
                            otRateInput = cleanOt
                            foodRateInput = cleanFood
                            FirestoreSyncManager.runWithSaveToast(
                                context,
                                "Allowance Settings Saved"
                            ) { onCloudResult ->
                                onSaveAllowanceSettings(cleanOt, cleanFood, onCloudResult)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonBg,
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
                            text = "Save Settings",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Specific Date Rate Overrides Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Specific Date Rate",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "विशेष तारखेला ठराविक कर्मचाऱ्यासाठी वेगळा OT / Food दर सेट करा",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                AppHaptics.trigger(context)
                                showDateRateDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = accentBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Add Date",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentBlue
                            )
                        }
                    }
                }
            }

            // Cloud Sync Status Card (Option 3)
            CloudSyncStatusCard(
                accentBlue = accentBlue,
                buttonBg = buttonBg
            )
        }
    }

    if (showDateRateDialog) {
        SpecificDateRateDialog(
            initialOverride = null,
            staffOptions = staffOptions,
            defaultOtRate = otRateInput.ifBlank { "500" },
            defaultFoodRate = foodRateInput.ifBlank { "100" },
            accentBlue = accentBlue,
            onDismiss = { showDateRateDialog = false },
            onSave = { override ->
                AllowanceRateStore.upsertOverride(
                    context = context,
                    override = override,
                )
                onDateRateOverridesChanged()
                showDateRateDialog = false
                val cleanOt = otRateInput.ifBlank { "500" }
                val cleanFood = foodRateInput.ifBlank { "100" }
                val empTag = override.employeeName.ifBlank { "All" }
                FirestoreSyncManager.runWithSaveToast(
                    context,
                    "Date Rate Saved (${override.date} • $empTag)"
                ) { onCloudResult ->
                    onSaveAllowanceSettings(cleanOt, cleanFood, onCloudResult)
                }
            }
        )
    }
}

@Composable
private fun SpecificDateRateDialog(
    initialOverride: DateRateOverride?,
    staffOptions: List<String>,
    defaultOtRate: String,
    defaultFoodRate: String,
    accentBlue: Color,
    onDismiss: () -> Unit,
    onSave: (DateRateOverride) -> Unit
) {
    val context = LocalContext.current
    val todayFormatted = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
    }
    val overrideKey = "${initialOverride?.date.orEmpty()}|${initialOverride?.employeeName.orEmpty()}"
    val dropdownOptions = remember(staffOptions, initialOverride?.employeeName) {
        buildList {
            add("")
            staffOptions.forEach { name ->
                val clean = EmployeeNameMapper.toEnglishDisplayName(AllowanceRateStore.normalizeEmployeeName(name))
                if (clean.isNotBlank() && none { EmployeeNameMapper.matchesSamePerson(it, clean) }) {
                    add(clean)
                }
            }
            val existingEmp = initialOverride?.employeeName?.takeIf { it.isNotBlank() }?.let {
                EmployeeNameMapper.toEnglishDisplayName(AllowanceRateStore.normalizeEmployeeName(it))
            }.orEmpty()
            if (existingEmp.isNotBlank() && none { EmployeeNameMapper.matchesSamePerson(it, existingEmp) }) {
                add(existingEmp)
            }
        }
    }
    var selectedEmployee by rememberSaveable(overrideKey) {
        val rawInitial = initialOverride?.employeeName ?: (staffOptions.firstOrNull() ?: "")
        val initialDisplay = if (rawInitial.isBlank()) {
            ""
        } else {
            EmployeeNameMapper.toEnglishDisplayName(AllowanceRateStore.normalizeEmployeeName(rawInitial))
        }
        mutableStateOf(initialDisplay)
    }
    var employeeMenuExpanded by remember { mutableStateOf(false) }
    var dateInput by rememberSaveable(overrideKey) {
        mutableStateOf(initialOverride?.date ?: todayFormatted)
    }
    var otInput by rememberSaveable(overrideKey) {
        mutableStateOf(
            initialOverride?.otRate?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }
    var foodInput by rememberSaveable(overrideKey) {
        mutableStateOf(
            initialOverride?.foodRate?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }
    var noteInput by rememberSaveable(overrideKey) {
        mutableStateOf(initialOverride?.note ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun openDatePicker() {
        val today = LocalDate.now()
        var initDay = today.dayOfMonth
        var initMonth = today.monthValue - 1
        var initYear = today.year
        val parts = AllowanceRateStore.normalizeDateKey(dateInput).split("-")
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
                dateInput = String.format(Locale.US, "%02d-%02d-%04d", dayOfMonth, month + 1, year)
                errorMsg = null
            },
            initYear,
            initMonth,
            initDay
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (initialOverride == null) "Add Specific Date Rate" else "Edit Specific Date Rate",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                employeeMenuExpanded = true
                            }
                    ) {
                        OutlinedTextField(
                            value = selectedEmployee.ifBlank { "सर्व कर्मचारी (All Employees)" },
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("कर्मचारी निवडा (Employee)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (selectedEmployee.isBlank()) Icons.Default.Groups else Icons.Default.Person,
                                    contentDescription = null,
                                    tint = accentBlue
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select Employee",
                                    tint = accentBlue
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = accentBlue,
                                disabledLabelColor = accentBlue
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    DropdownMenu(
                        expanded = employeeMenuExpanded,
                        onDismissRequest = { employeeMenuExpanded = false }
                    ) {
                        dropdownOptions.forEach { option ->
                            val isSelected = if (option.isBlank()) {
                                selectedEmployee.isBlank()
                            } else {
                                EmployeeNameMapper.matchesSamePerson(option, selectedEmployee)
                            }
                            val label = option.ifBlank { "All Employees" }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when {
                                            isSelected -> Icons.Default.Check
                                            option.isBlank() -> Icons.Default.Groups
                                            else -> Icons.Default.Person
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) accentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    AppHaptics.trigger(context)
                                    selectedEmployee = option
                                    employeeMenuExpanded = false
                                    errorMsg = null
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            AppHaptics.trigger(context)
                            openDatePicker()
                        }
                ) {
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text("दिनांक निवडा (Date)") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Select Date",
                                tint = accentBlue
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = accentBlue,
                            disabledLabelColor = accentBlue
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = otInput,
                    onValueChange = { newVal ->
                        otInput = newVal.filter { it.isDigit() || it == '.' }
                        errorMsg = null
                    },
                    label = { Text("OT भत्ता दर (₹)") },
                    placeholder = { Text("Default: ₹$defaultOtRate") },
                    supportingText = { Text("रिकामे ठेवल्यास Default (₹$defaultOtRate) लागू राहील") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = foodInput,
                    onValueChange = { newVal ->
                        foodInput = newVal.filter { it.isDigit() || it == '.' }
                        errorMsg = null
                    },
                    label = { Text("भोजन भत्ता दर (₹)") },
                    placeholder = { Text("Default: ₹$defaultFoodRate") },
                    supportingText = { Text("रिकामे ठेवल्यास Default (₹$defaultFoodRate) लागू राहील") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("टीप / कारण (ऐच्छिक)") },
                    placeholder = { Text("उदा. सार्वजनिक सुट्टी / विशेष ड्युटी") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    AppHaptics.trigger(context)
                    val parsedOt = otInput.trim().takeIf { it.isNotBlank() }?.toDoubleOrNull()
                    val parsedFood = foodInput.trim().takeIf { it.isNotBlank() }?.toDoubleOrNull()
                    if (otInput.isNotBlank() && (parsedOt == null || parsedOt < 0.0)) {
                        errorMsg = "कृपया वैध OT दर टाका."
                        return@Button
                    }
                    if (foodInput.isNotBlank() && (parsedFood == null || parsedFood < 0.0)) {
                        errorMsg = "कृपया वैध भोजन भत्ता दर टाका."
                        return@Button
                    }
                    if (parsedOt == null && parsedFood == null) {
                        errorMsg = "कृपया OT किंवा भोजन भत्ता पैकी किमान एक वेगळा दर टाका."
                        return@Button
                    }
                    onSave(
                        DateRateOverride(
                            date = AllowanceRateStore.normalizeDateKey(dateInput),
                            employeeName = if (selectedEmployee.isBlank()) {
                                ""
                            } else {
                                EmployeeNameMapper.toEnglishDisplayName(
                                    AllowanceRateStore.normalizeEmployeeName(selectedEmployee)
                                )
                            },
                            otRate = parsedOt,
                            foodRate = parsedFood,
                            note = noteInput.trim()
                        )
                    )
                }
            ) {
                Text("Save Date Rate")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                AppHaptics.trigger(context)
                onDismiss()
            }) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun BackupRestoreScreen(
    onBack: () -> Unit,
    onDataRestored: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val headerBlue = if (isDark) Color(0xFF01579B) else Color(0xFF0288D1)
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val buttonBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1B365D)

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val result = BackupManager.writeBackupToUri(context, uri)
            result.onSuccess { summary ->
                Toast.makeText(
                    context,
                    "बॅकअप यशस्वीरित्या सेव्ह झाला! (${summary.entryCount} नोंदी)",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    "बॅकअप सेव्ह करताना त्रुटी: ${err.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        MenuSubScreenTopBar(title = "Backup & Restore", onBack = onBack, headerBlue = headerBlue)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backup,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "Data Backup & Restore",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Save a secure JSON file on your phone.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentBlue.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "The backup includes all the following data:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentBlue
                            )
                            Text("• All Daily Reports", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("• Employee List & Monthly Duty Schedule", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("• Allowance Paid / Pending Records & Rate Settings", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("• Admin & Employee Login Password Settings", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Button(
                        onClick = {
                            AppHaptics.trigger(context)
                            val todayTag = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            exportBackupLauncher.launch("DailyReports_Backup_$todayTag.json")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonBg,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save New Backup File", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            AppHaptics.trigger(context)
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accentBlue)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            tint = accentBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore Data from Backup File",
                            color = accentBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("बॅकअप रिस्टोर करायचा का?") },
            text = {
                Text("यामुळे सध्याचे सर्व अहवाल, कर्मचारी व सेटिंग्ज निवडलेल्या बॅकअप फाइलमधील डेटाने बदलल्या जातील.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        pendingRestoreUri = null
                        val result = BackupManager.restoreBackupFromUri(context, uri)
                        result.onSuccess { summary ->
                            val restoredTime = DailyReminderHelper.getReminderTime(context)
                            if (DailyReminderHelper.isReminderEnabled(context)) {
                                DailyReminderHelper.scheduleDailyReminder(context, restoredTime.first, restoredTime.second)
                            } else {
                                DailyReminderHelper.cancelDailyReminder(context)
                            }
                            onDataRestored()
                            Toast.makeText(
                                context,
                                "डेटा यशस्वीरित्या रिस्टोर झाला! (${summary.entryCount} नोंदी)",
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                context,
                                "रिस्टोर करताना त्रुटी: ${err.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = buttonBg)
                ) {
                    Text("Yes, Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppHaptics.trigger(context)
                    pendingRestoreUri = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun folderSizeBytes(file: File?): Long {
    if (file == null || !file.exists()) return 0L
    if (file.isFile) return file.length()
    var sum = 0L
    file.listFiles()?.forEach { child ->
        sum += folderSizeBytes(child)
    }
    return sum
}

private fun deleteDirectoryContents(dir: File?) {
    if (dir == null || !dir.exists()) return
    dir.listFiles()?.forEach { child ->
        child.deleteRecursively()
    }
}

private fun formatCacheSize(bytes: Long): String {
    return when {
        bytes <= 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

@Composable
fun CacheCleanerDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isAppDarkTheme()
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val coroutineScope = rememberCoroutineScope()

    var scanTrigger by remember { mutableIntStateOf(0) }
    var isScanning by remember { mutableStateOf(true) }
    var isClearing by remember { mutableStateOf(false) }
    var pdfCacheBytes by remember { mutableLongStateOf(0L) }
    var updateCacheBytes by remember { mutableLongStateOf(0L) }
    var otherCacheBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(scanTrigger) {
        isScanning = true
        val (pdfBytes, updBytes, miscBytes) = withContext(Dispatchers.IO) {
            val cacheRoot = context.cacheDir
            val pdfDir = File(cacheRoot, "reports_pdf")
            val updatesDir = File(cacheRoot, "updates")
            val pdf = folderSizeBytes(pdfDir)
            val upd = folderSizeBytes(updatesDir)
            val totalInternal = folderSizeBytes(cacheRoot)
            val totalExternal = folderSizeBytes(context.externalCacheDir)
            val misc = (totalInternal - pdf - upd).coerceAtLeast(0L) + totalExternal
            Triple(pdf, upd, misc)
        }
        pdfCacheBytes = pdfBytes
        updateCacheBytes = updBytes
        otherCacheBytes = miscBytes
        isScanning = false
    }

    val totalBytes = pdfCacheBytes + updateCacheBytes + otherCacheBytes

    AlertDialog(
        onDismissRequest = { if (!isClearing) onDismiss() },
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Default.CleaningServices,
                contentDescription = null,
                tint = accentBlue,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Cache Cleaner",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accentBlue.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Total App Cache",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isScanning) "Calculating..." else formatCacheSize(totalBytes),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentBlue
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("PDF Bills & Previews", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatCacheSize(pdfCacheBytes), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Downloaded APK Updates", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatCacheSize(updateCacheBytes), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Camera & Temp Files", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatCacheSize(otherCacheBytes), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Text(
                    text = "Safe to clean: Reports, Staff records, and Profile photos will NOT be deleted.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isScanning && !isClearing && totalBytes > 0L,
                onClick = {
                    AppHaptics.trigger(context)
                    isClearing = true
                    val freedLabel = formatCacheSize(totalBytes)
                    coroutineScope.launch {
                        withContext(Dispatchers.IO) {
                            deleteDirectoryContents(context.cacheDir)
                            deleteDirectoryContents(context.externalCacheDir)
                        }
                        isClearing = false
                        scanTrigger++
                        Toast.makeText(
                            context,
                            "Cache cleared ($freedLabel freed)",
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isClearing) "Clearing..." else "Clear Cache",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isClearing,
                onClick = {
                    AppHaptics.trigger(context)
                    onDismiss()
                }
            ) {
                Text("Close")
            }
        }
    )
}
