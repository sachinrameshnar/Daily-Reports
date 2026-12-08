package com.uom.vvdmc.dr.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.fragment.app.FragmentActivity
import com.uom.vvdmc.dr.data.EmployeeNameMapper
import com.uom.vvdmc.dr.security.BiometricAuthHelper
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.StaffMember
import com.uom.vvdmc.dr.security.FlavorRolePolicy
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    staffRepository: StaffRepository,
    onAdminLoginSuccess: () -> Unit,
    onEmployeeLoginSuccess: (StaffMember) -> Unit,
    modifier: Modifier = Modifier,
    allowAdminLogin: Boolean = FlavorRolePolicy.ALLOW_ADMIN_ACCESS
) {
    val context = LocalContext.current
    val effectiveAllowAdmin = allowAdminLogin && RoleAccessController.isAdminFlavor()
    val authPrefs = remember { context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE) }
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val settingsSyncVersion by FirestoreSyncManager.settingsSyncVersion.collectAsState()
    val savedAdminUser = remember(settingsSyncVersion, effectiveAllowAdmin) {
        if (effectiveAllowAdmin) authPrefs.getString("admin_username", "admin") ?: "admin" else ""
    }
    val savedAdminPin = remember(settingsSyncVersion, effectiveAllowAdmin) {
        if (effectiveAllowAdmin) authPrefs.getString("admin_pin", "1234") ?: "1234" else ""
    }

    val allMembers = remember(staffSyncVersion) { staffRepository.getStaffMembers() }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val selectedRoleTab = pagerState.currentPage // 0 = Admin, 1 = Employee

    // Admin inputs (no prefilled ID or hint)
    var adminUserInput by rememberSaveable { mutableStateOf("") }
    var adminPinInput by rememberSaveable { mutableStateOf("") }
    var adminPinVisible by remember { mutableStateOf(false) }

    // Employee inputs (Username = Employee No.)
    var employeeUsernameInput by rememberSaveable { mutableStateOf("") }
    var employeePinInput by rememberSaveable { mutableStateOf("") }
    var employeePinVisible by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isBiometricAvailable = remember(context) { BiometricAuthHelper.isBiometricHardwareAvailable(context) }
    val isAdminBiometricEnabled = remember(context, settingsSyncVersion) {
        BiometricAuthHelper.isAdminBiometricEnabled(context)
    }

    val matchedEmployee = remember(allMembers, employeeUsernameInput) {
        allMembers.find {
            it.employeeNo.isNotBlank() && it.employeeNo.trim().equals(employeeUsernameInput.trim(), ignoreCase = true)
        }
    }
    val isEmployeeBiometricEnabled = remember(context, matchedEmployee) {
        matchedEmployee?.let { BiometricAuthHelper.isEmployeeBiometricEnabled(context, it.id) } ?: false
    }

    fun triggerBiometricLogin(forAdmin: Boolean) {
        val activity = context as? FragmentActivity ?: return
        AppHaptics.trigger(context)
        val title = if (forAdmin) "Admin Biometric Unlock 🔓" else "Employee Biometric Unlock 🔓"
        val subtitle = if (forAdmin) "ॲडमिन प्रवेशासाठी फिंगरप्रिंट स्कॅन करा" else "${EmployeeNameMapper.toEnglishDisplayName(matchedEmployee?.fullName.orEmpty())} - फिंगरप्रिंट स्कॅन करा"
        BiometricAuthHelper.promptBiometricAuth(
            activity = activity,
            title = title,
            subtitle = subtitle,
            onSuccess = {
                errorMessage = null
                if (forAdmin) {
                    onAdminLoginSuccess()
                } else if (matchedEmployee != null) {
                    onEmployeeLoginSuccess(matchedEmployee)
                } else if (allMembers.isNotEmpty()) {
                    onEmployeeLoginSuccess(allMembers.first())
                }
            },
            onError = { err ->
                errorMessage = err
            }
        )
    }

    LaunchedEffect(Unit) {
        if (isAdminBiometricEnabled && effectiveAllowAdmin) {
            triggerBiometricLogin(forAdmin = true)
        }
    }

    val isDark = isAppDarkTheme()
    val pageBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF3F6FA)
    val accentBlue = if (isDark) Color(0xFF4FC3F7) else Color(0xFF0288D1)
    val primaryBtnBg = if (isDark) Color(0xFF0288D1) else Color(0xFF1565C0)
    val headerBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF0B2545), Color(0xFF01579B))
        } else {
            listOf(Color(0xFF0F2942), Color(0xFF0288D1))
        }
    )

    fun submitAdminLogin() {
        if (!effectiveAllowAdmin) {
            errorMessage = "Admin login is disabled in Employee app."
            return
        }
        val enteredUser = adminUserInput.trim()
        val enteredPin = adminPinInput.trim()
        if (enteredUser.isBlank() || enteredPin.isBlank()) {
            errorMessage = "Please enter Admin ID and Password."
            return
        }
        if (enteredUser.equals(savedAdminUser, ignoreCase = true) && enteredPin == savedAdminPin) {
            errorMessage = null
            onAdminLoginSuccess()
        } else {
            errorMessage = "Invalid Admin ID or Password!"
        }
    }

    fun submitEmployeeLogin() {
        val enteredUsername = employeeUsernameInput.trim()
        val enteredPin = employeePinInput.trim()
        if (enteredUsername.isBlank()) {
            errorMessage = "Please enter Username (Employee No.)."
            return
        }
        if (enteredPin.isBlank()) {
            errorMessage = "Please enter Password."
            return
        }
        val member = allMembers.find {
            it.employeeNo.isNotBlank() && it.employeeNo.trim().equals(enteredUsername, ignoreCase = true)
        }
        if (member == null) {
            errorMessage = "Invalid Username or Password!"
            return
        }
        if (!member.isActive) {
            errorMessage = "Your account is currently Inactive. Please contact Admin."
            return
        }
        val customEmpPin = authPrefs.getString("emp_pin_${member.id}", null)?.trim()
        val isMatch = if (!customEmpPin.isNullOrEmpty()) {
            enteredPin == customEmpPin
        } else {
            val expectedPin = when {
                member.mobile.isNotBlank() -> member.mobile.trim()
                member.employeeNo.isNotBlank() -> member.employeeNo.trim()
                else -> "1234"
            }
            enteredPin == expectedPin ||
                (member.employeeNo.isNotBlank() && enteredPin.equals(member.employeeNo.trim(), ignoreCase = true))
        }
        if (isMatch) {
            errorMessage = null
            onEmployeeLoginSuccess(member)
        } else {
            errorMessage = "Invalid Username or Password!"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .verticalScroll(rememberScrollState())
    ) {
        // Branded Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = headerBrush,
                    shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(84.dp),
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 6.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.college_logo),
                        contentDescription = "University of Mumbai Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Daily Reports",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "University of Mumbai • VVDMC",
                    color = Color(0xFFFFD54F),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (effectiveAllowAdmin) {
            LaunchedEffect(pagerState.currentPage) {
                errorMessage = null
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Role Selector Segmented Card (Admin / Employee - tap OR swipe)
                var pillDragTotal by remember { mutableFloatStateOf(0f) }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { pillDragTotal = 0f },
                                onHorizontalDrag = { _, dragAmount -> pillDragTotal += dragAmount },
                                onDragEnd = {
                                    if (pillDragTotal < -30f && pagerState.currentPage == 0) {
                                        AppHaptics.trigger(context)
                                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                    } else if (pillDragTotal > 30f && pagerState.currentPage == 1) {
                                        AppHaptics.trigger(context)
                                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RoleTabPill(
                            label = "Admin Login",
                            icon = Icons.Default.AdminPanelSettings,
                            selected = selectedRoleTab == 0,
                            accentColor = primaryBtnBg,
                            onClick = {
                                AppHaptics.trigger(context)
                                errorMessage = null
                                coroutineScope.launch { pagerState.animateScrollToPage(0) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        RoleTabPill(
                            label = "Employee Login",
                            icon = Icons.Default.Person,
                            selected = selectedRoleTab == 1,
                            accentColor = primaryBtnBg,
                            onClick = {
                                AppHaptics.trigger(context)
                                errorMessage = null
                                coroutineScope.launch { pagerState.animateScrollToPage(1) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Swipeable Login Form Cards (HorizontalPager)
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    pageSpacing = 14.dp,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) { page ->
                    if (page == 0) {
                        AdminLoginCard(
                            adminUserInput = adminUserInput,
                            onAdminUserChange = {
                                adminUserInput = it
                                errorMessage = null
                            },
                            adminPinInput = adminPinInput,
                            onAdminPinChange = {
                                adminPinInput = it
                                errorMessage = null
                            },
                            adminPinVisible = adminPinVisible,
                            onTogglePinVisible = {
                                AppHaptics.trigger(context)
                                adminPinVisible = !adminPinVisible
                            },
                            errorMessage = if (pagerState.currentPage == 0) errorMessage else null,
                            accentBlue = accentBlue,
                            primaryBtnBg = primaryBtnBg,
                            isBiometricEnabled = isAdminBiometricEnabled,
                            onBiometricClick = { triggerBiometricLogin(forAdmin = true) },
                            onSubmit = {
                                AppHaptics.trigger(context)
                                submitAdminLogin()
                            }
                        )
                    } else {
                        EmployeeLoginCard(
                            employeeUsernameInput = employeeUsernameInput,
                            onUsernameChange = {
                                employeeUsernameInput = it
                                errorMessage = null
                            },
                            employeePinInput = employeePinInput,
                            onPinChange = {
                                employeePinInput = it
                                errorMessage = null
                            },
                            employeePinVisible = employeePinVisible,
                            onTogglePinVisible = {
                                AppHaptics.trigger(context)
                                employeePinVisible = !employeePinVisible
                            },
                            errorMessage = if (pagerState.currentPage == 1) errorMessage else null,
                            accentBlue = accentBlue,
                            primaryBtnBg = primaryBtnBg,
                            isBiometricEnabled = isEmployeeBiometricEnabled,
                            onBiometricClick = { triggerBiometricLogin(forAdmin = false) },
                            onSubmit = {
                                AppHaptics.trigger(context)
                                submitEmployeeLogin()
                            }
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                EmployeeLoginCard(
                    employeeUsernameInput = employeeUsernameInput,
                    onUsernameChange = {
                        employeeUsernameInput = it
                        errorMessage = null
                    },
                    employeePinInput = employeePinInput,
                    onPinChange = {
                        employeePinInput = it
                        errorMessage = null
                    },
                    employeePinVisible = employeePinVisible,
                    onTogglePinVisible = {
                        AppHaptics.trigger(context)
                        employeePinVisible = !employeePinVisible
                    },
                    errorMessage = errorMessage,
                    accentBlue = accentBlue,
                    primaryBtnBg = primaryBtnBg,
                    isBiometricEnabled = isEmployeeBiometricEnabled,
                    onBiometricClick = { triggerBiometricLogin(forAdmin = false) },
                    onSubmit = {
                        AppHaptics.trigger(context)
                        submitEmployeeLogin()
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminLoginCard(
    adminUserInput: String,
    onAdminUserChange: (String) -> Unit,
    adminPinInput: String,
    onAdminPinChange: (String) -> Unit,
    adminPinVisible: Boolean,
    onTogglePinVisible: () -> Unit,
    errorMessage: String?,
    accentBlue: Color,
    primaryBtnBg: Color,
    isBiometricEnabled: Boolean = false,
    onBiometricClick: (() -> Unit)? = null,
    onSubmit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Admin Portal Sign In",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            var fittedAdminSubtitleSize by remember { mutableFloatStateOf(12.5f) }
            Text(
                text = "दैनिक अहवाल, कर्मचारी व भत्ता व्यवस्थापनासाठी लॉगिन करा",
                fontSize = fittedAdminSubtitleSize.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layoutResult ->
                    if (layoutResult.hasVisualOverflow && fittedAdminSubtitleSize > 9.5f) {
                        fittedAdminSubtitleSize = (fittedAdminSubtitleSize - 0.5f).coerceAtLeast(9.5f)
                    }
                }
            )

            OutlinedTextField(
                value = adminUserInput,
                onValueChange = onAdminUserChange,
                label = { Text("Admin ID") },
                placeholder = { Text("Enter Admin ID") },
                leadingIcon = {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = accentBlue)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = adminPinInput,
                onValueChange = onAdminPinChange,
                label = { Text("Password") },
                placeholder = { Text("Enter Password") },
                leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = accentBlue)
                },
                trailingIcon = {
                    IconButton(onClick = onTogglePinVisible) {
                        Icon(
                            imageVector = if (adminPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (adminPinVisible) "Hide Password" else "Show Password"
                        )
                    }
                },
                visualTransformation = if (adminPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Button(
                onClick = onSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryBtnBg,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Login as Admin",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isBiometricEnabled && onBiometricClick != null) {
                OutlinedButton(
                    onClick = onBiometricClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, accentBlue)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Fingerprint / Face Unlock 🔓",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun EmployeeLoginCard(
    employeeUsernameInput: String,
    onUsernameChange: (String) -> Unit,
    employeePinInput: String,
    onPinChange: (String) -> Unit,
    employeePinVisible: Boolean,
    onTogglePinVisible: () -> Unit,
    errorMessage: String?,
    accentBlue: Color,
    primaryBtnBg: Color,
    isBiometricEnabled: Boolean = false,
    onBiometricClick: (() -> Unit)? = null,
    onSubmit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Employee Sign In",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            var fittedEmpSubtitleSize by remember { mutableFloatStateOf(12.5f) }
            Text(
                text = "तुमची माहिती, ड्युटी आणि भत्ता पाहण्यासाठी लॉगिन करा",
                fontSize = fittedEmpSubtitleSize.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layoutResult ->
                    if (layoutResult.hasVisualOverflow && fittedEmpSubtitleSize > 9.5f) {
                        fittedEmpSubtitleSize = (fittedEmpSubtitleSize - 0.5f).coerceAtLeast(9.5f)
                    }
                }
            )

            OutlinedTextField(
                value = employeeUsernameInput,
                onValueChange = onUsernameChange,
                label = { Text("Username") },
                placeholder = { Text("Enter Employee No.") },
                leadingIcon = {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = accentBlue)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = employeePinInput,
                onValueChange = onPinChange,
                label = { Text("Password") },
                placeholder = { Text("Enter Password") },
                leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = accentBlue)
                },
                trailingIcon = {
                    IconButton(onClick = onTogglePinVisible) {
                        Icon(
                            imageVector = if (employeePinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (employeePinVisible) "Hide Password" else "Show Password"
                        )
                    }
                },
                visualTransformation = if (employeePinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Button(
                onClick = onSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryBtnBg,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Login as Employee",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isBiometricEnabled && onBiometricClick != null) {
                OutlinedButton(
                    onClick = onBiometricClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, accentBlue)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Fingerprint / Face Unlock 🔓",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) accentColor else Color.Transparent,
        label = "role_tab_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "role_tab_fg"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
