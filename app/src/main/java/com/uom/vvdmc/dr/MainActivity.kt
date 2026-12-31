package com.uom.vvdmc.dr

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import com.uom.vvdmc.dr.ui.theme.isAppDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.uom.vvdmc.dr.security.BiometricAuthHelper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import com.uom.vvdmc.dr.data.AllowanceRateStore
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.data.ReportRepository
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.reminder.AllowanceAlertWorkScheduler
import com.uom.vvdmc.dr.reminder.AllowanceNotificationHelper
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import com.uom.vvdmc.dr.reminder.EmployeeAlertServiceController
import com.uom.vvdmc.dr.reminder.PaidAllowanceAlert
import com.uom.vvdmc.dr.security.RoleAccessController
import com.uom.vvdmc.dr.ui.AllowanceScreen
import com.uom.vvdmc.dr.ui.AppHaptics
import com.uom.vvdmc.dr.ui.AppUpdateDialog
import com.uom.vvdmc.dr.ui.CacheCleanerDialog
import com.uom.vvdmc.dr.ui.EmployeeDutySummaryScreen
import com.uom.vvdmc.dr.ui.EmployeeProfileScreen
import com.uom.vvdmc.dr.ui.FlavorScreenGateway
import com.uom.vvdmc.dr.ui.PdfBillsScreen
import com.uom.vvdmc.dr.ui.ReportsListScreen
import com.uom.vvdmc.dr.ui.SplashScreen
import com.uom.vvdmc.dr.widget.AllowanceWidgetUpdater
import com.uom.vvdmc.dr.ui.loadEmployeePhotoBitmap
import com.uom.vvdmc.dr.ui.theme.DailyReportsTheme
import com.uom.vvdmc.dr.update.AppUpdateManager
import com.uom.vvdmc.dr.update.UpdateCheckResult
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private var foregroundCheckVersion by mutableIntStateOf(0)
    private var pendingOpenAllowanceFromNotification by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(AllowanceNotificationHelper.EXTRA_OPEN_ALLOWANCE_TAB, false) == true) {
            pendingOpenAllowanceFromNotification = true
        }
        enableEdgeToEdge()
        setContent {
            DailyReportsApp(
                foregroundVersion = foregroundCheckVersion,
                openAllowanceTabRequested = pendingOpenAllowanceFromNotification,
                onOpenAllowanceTabConsumed = { pendingOpenAllowanceFromNotification = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AllowanceNotificationHelper.EXTRA_OPEN_ALLOWANCE_TAB, false)) {
            pendingOpenAllowanceFromNotification = true
        }
    }

    override fun onResume() {
        super.onResume()
        foregroundCheckVersion++
        FirestoreSyncManager.onAppForeground(this)
    }
}

@PreviewScreenSizes
@Composable
fun DailyReportsApp(
    foregroundVersion: Int = 0,
    openAllowanceTabRequested: Boolean = false,
    onOpenAllowanceTabConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val staffRepository = remember { StaffRepository(context) }
    val reportRepository = remember { ReportRepository(context) }
    val prefs = remember { context.getSharedPreferences("pdf_bills_prefs", Context.MODE_PRIVATE) }
    val authPrefs = remember { context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE) }

    var themeMode by rememberSaveable {
        mutableStateOf(prefs.getString("app_theme_mode", "SYSTEM") ?: "SYSTEM")
    }
    val systemDark = isSystemInDarkTheme()
    val effectiveDarkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }
    val toggleDarkMode: (Boolean) -> Unit = { enabled ->
        val newMode = if (enabled) "DARK" else "LIGHT"
        themeMode = newMode
        prefs.edit { putString("app_theme_mode", newMode) }
    }

    val reportsSyncVersion by FirestoreSyncManager.reportsSyncVersion.collectAsState()
    val staffSyncVersion by FirestoreSyncManager.staffSyncVersion.collectAsState()
    val allowanceAlertsSyncVersion by FirestoreSyncManager.allowanceAlertsSyncVersion.collectAsState()
    val settingsSyncVersion by FirestoreSyncManager.settingsSyncVersion.collectAsState()
    val appUpdateSyncVersion by FirestoreSyncManager.appUpdateSyncVersion.collectAsState()
    val photosSyncVersion by FirestoreSyncManager.photosSyncVersion.collectAsState()
    val deviceForceLogoutVersion by FirestoreSyncManager.deviceForceLogoutVersion.collectAsState()

    LaunchedEffect(Unit) {
        RoleAccessController.sanitizeSession(context)
        FirestoreSyncManager.startSync(context)
    }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var loginRole by rememberSaveable {
        RoleAccessController.sanitizeSession(context)
        mutableStateOf(
            RoleAccessController.resolveEffectiveRole(
                authPrefs.getString("session_role", RoleAccessController.ROLE_NONE)
            )
        )
    } // NONE, ADMIN, EMPLOYEE
    var loggedInEmployeeId by rememberSaveable {
        mutableStateOf(authPrefs.getString("session_employee_id", null))
    }

    LaunchedEffect(foregroundVersion) {
        RoleAccessController.sanitizeSession(context)
        val resolved = RoleAccessController.resolveEffectiveRole(
            authPrefs.getString("session_role", RoleAccessController.ROLE_NONE)
        )
        if (resolved != loginRole) {
            loginRole = resolved
            if (resolved == RoleAccessController.ROLE_NONE) {
                loggedInEmployeeId = null
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (RoleAccessController.isAdminSession(context) && DailyReminderHelper.isReminderEnabled(context)) {
                DailyReminderHelper.scheduleShiftDutyAlerts(context)
            }
            if (RoleAccessController.isEmployeeSession(context)) {
                DailyReminderHelper.scheduleShiftWaReminders(context)
                AllowanceNotificationHelper.notifyActiveEmployeeForPendingAlerts(context)
            }
        }
    }

    LaunchedEffect(showSplash) {
        if (!showSplash && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            val alreadyAsked = authPrefs.getBoolean("notif_perm_asked_on_launch", false)
            if (!hasPerm && !alreadyAsked) {
                authPrefs.edit { putBoolean("notif_perm_asked_on_launch", true) }
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(loginRole, foregroundVersion) {
        if (RoleAccessController.isAdminSession(context) && DailyReminderHelper.isReminderEnabled(context)) {
            DailyReminderHelper.scheduleShiftDutyAlerts(context)
        } else if (!RoleAccessController.isAdminSession(context)) {
            DailyReminderHelper.cancelDailyReminder(context)
        }
        if (RoleAccessController.isEmployeeSession(context)) {
            DailyReminderHelper.scheduleShiftWaReminders(context)
            EmployeeAlertServiceController.startIfEmployee(context)
            AllowanceAlertWorkScheduler.ensureScheduled(context)
        } else {
            if (!RoleAccessController.isAdminSession(context) || !DailyReminderHelper.isReminderEnabled(context)) {
                DailyReminderHelper.cancelShiftWaReminders(context)
            }
            EmployeeAlertServiceController.stop(context)
            AllowanceAlertWorkScheduler.cancel(context)
        }
    }

    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.DAILY_ENTRY) }
    var activeMenuSection by rememberSaveable { mutableStateOf(MenuSection.NONE) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val statusBarBgColor = when {
        showSplash -> Color(0xFF0B2545)
        loginRole == "NONE" -> if (effectiveDarkTheme) Color(0xFF0B2545) else Color(0xFF0F2942)
        activeMenuSection == MenuSection.PROFILE -> if (effectiveDarkTheme) Color(0xFF172638) else Color(0xFFE5EFFD)
        else -> if (effectiveDarkTheme) Color(0xFF01579B) else Color(0xFF0288D1)
    }
    val useDarkStatusBarIcons = !showSplash &&
        loginRole != "NONE" &&
        !effectiveDarkTheme &&
        (activeMenuSection == MenuSection.PROFILE || drawerState.isOpen)
    val useDarkNavBarContent = showSplash || effectiveDarkTheme

    val activity = context as? ComponentActivity
    val view = LocalView.current
    DisposableEffect(activity, view, useDarkStatusBarIcons, useDarkNavBarContent) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (useDarkStatusBarIcons) {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            } else {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (useDarkNavBarContent) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            }
        )
        activity?.window?.let { window ->
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useDarkStatusBarIcons
            controller.isAppearanceLightNavigationBars = !useDarkNavBarContent
        }
        onDispose {}
    }

    var otRateText by rememberSaveable { mutableStateOf(prefs.getString("ot_rate", "500") ?: "500") }
    var foodRateText by rememberSaveable { mutableStateOf(prefs.getString("food_rate", "100") ?: "100") }
    var dateRateOverrides by remember { mutableStateOf(AllowanceRateStore.getOverridesByDateMap(context)) }

    val savedReports = remember { mutableStateListOf<DailyReport>().apply { addAll(reportRepository.getAllReports()) } }
    var reportToEdit by remember { mutableStateOf<DailyReport?>(null) }
    var preselectedEntryDate by rememberSaveable { mutableStateOf<String?>(null) }
    var lastSavedMonthKey by rememberSaveable { mutableStateOf<String?>(null) }

    fun refreshReports() {
        savedReports.clear()
        savedReports.addAll(reportRepository.getAllReports())
    }

    LaunchedEffect(reportsSyncVersion) {
        if (reportsSyncVersion > 0) {
            refreshReports()
            AllowanceWidgetUpdater.refreshAll(context)
        }
    }

    LaunchedEffect(settingsSyncVersion) {
        if (settingsSyncVersion > 0) {
            otRateText = prefs.getString("ot_rate", "500") ?: "500"
            foodRateText = prefs.getString("food_rate", "100") ?: "100"
            dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)
            AllowanceWidgetUpdater.refreshAll(context)
        }
    }

    DailyReportsTheme(darkTheme = effectiveDarkTheme) {
        Crossfade(
            targetState = showSplash,
            animationSpec = tween(durationMillis = 420),
            label = "splash_crossfade"
        ) { isShowingSplash ->
        if (isShowingSplash) {
            SplashScreen(
                onSplashFinished = { showSplash = false }
            )
            return@Crossfade
        }

    val effectiveLoginRole = RoleAccessController.resolveEffectiveRole(loginRole)
    if (effectiveLoginRole != loginRole) {
        loginRole = effectiveLoginRole
    }

    val isBiometricEnabledForSession = remember(effectiveLoginRole, context) {
        BiometricAuthHelper.isCurrentSessionBiometricEnabled(context)
    }

    var isAppUnlockedByBiometric by remember(effectiveLoginRole) {
        mutableStateOf(!isBiometricEnabledForSession)
    }
    var shouldPromptAppLockBiometric by remember(effectiveLoginRole) {
        mutableStateOf(isBiometricEnabledForSession)
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, effectiveLoginRole) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                if (BiometricAuthHelper.isCurrentSessionBiometricEnabled(context)) {
                    isAppUnlockedByBiometric = false
                    shouldPromptAppLockBiometric = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val triggerAppLockBiometricPrompt: () -> Unit = {
        val fragActivity = context as? FragmentActivity
        if (fragActivity != null && BiometricAuthHelper.isCurrentSessionBiometricEnabled(context)) {
            BiometricAuthHelper.promptBiometricAuth(
                activity = fragActivity,
                title = "Daily Reports Locked 🔒",
                subtitle = "Use fingerprint sensor to unlock app",
                onSuccess = {
                    isAppUnlockedByBiometric = true
                    shouldPromptAppLockBiometric = false
                },
                onError = {
                    isAppUnlockedByBiometric = false
                }
            )
        } else {
            isAppUnlockedByBiometric = true
            shouldPromptAppLockBiometric = false
        }
    }

    LaunchedEffect(shouldPromptAppLockBiometric, effectiveLoginRole) {
        if (shouldPromptAppLockBiometric && effectiveLoginRole != RoleAccessController.ROLE_NONE) {
            triggerAppLockBiometricPrompt()
        }
    }

    if (!isAppUnlockedByBiometric && effectiveLoginRole != RoleAccessController.ROLE_NONE) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (effectiveDarkTheme) Color(0xFF0B1929) else Color(0xFF0F2942)),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0288D1).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = Color(0xFF0288D1),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = "Daily Reports Locked 🔒",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Use fingerprint sensor to unlock app",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = triggerAppLockBiometricPrompt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Unlock App 🔓",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        return@Crossfade
    }

    if (effectiveLoginRole == RoleAccessController.ROLE_NONE) {
        FlavorScreenGateway.LoginHost(
            staffRepository = staffRepository,
            onAdminLoginSuccess = {
                if (!RoleAccessController.isAdminFlavor()) return@LoginHost
                authPrefs.edit {
                    putString("session_role", RoleAccessController.ROLE_ADMIN)
                    putLong("session_login_at", System.currentTimeMillis())
                    remove("session_employee_id")
                }
                loginRole = RoleAccessController.ROLE_ADMIN
                loggedInEmployeeId = null
                activeMenuSection = MenuSection.NONE
                currentDestination = AppDestinations.DAILY_ENTRY
                FirestoreSyncManager.syncRoleSession(context) {
                    FirestoreSyncManager.flushPendingSync(context)
                }
                AllowanceWidgetUpdater.refreshAll(context)
                if (DailyReminderHelper.isReminderEnabled(context)) {
                    DailyReminderHelper.scheduleShiftDutyAlerts(context)
                }
            },
            onEmployeeLoginSuccess = { member ->
                authPrefs.edit {
                    putString("session_role", RoleAccessController.ROLE_EMPLOYEE)
                    putString("session_employee_id", member.id)
                    putLong("session_login_at", System.currentTimeMillis())
                }
                DailyReminderHelper.cancelDailyReminder(context)
                loginRole = RoleAccessController.ROLE_EMPLOYEE
                loggedInEmployeeId = member.id
                activeMenuSection = MenuSection.NONE
                currentDestination = AppDestinations.ALL_RECORDS
                AllowanceAlertWorkScheduler.ensureScheduled(context, triggerImmediateCheck = true)
                EmployeeAlertServiceController.startIfEmployee(context)
                FirestoreSyncManager.syncRoleSession(context) {
                    FirestoreSyncManager.flushPendingSync(context)
                }
                AllowanceWidgetUpdater.refreshAll(context)
            }
        )
        return@Crossfade
    }

    val isEmployeeMode = !RoleAccessController.isAdminFlavor() ||
        effectiveLoginRole == RoleAccessController.ROLE_EMPLOYEE
    val loggedInEmployee = remember(isEmployeeMode, loggedInEmployeeId, staffSyncVersion) {
        if (isEmployeeMode) {
            staffRepository.getStaffMembers().find { it.id == loggedInEmployeeId && it.isActive }
        } else {
            null
        }
    }

    if (isEmployeeMode && loggedInEmployee == null) {
        authPrefs.edit {
            putString("session_role", RoleAccessController.ROLE_NONE)
            remove("session_employee_id")
        }
        EmployeeAlertServiceController.stop(context)
        AllowanceAlertWorkScheduler.cancel(context)
        FirestoreSyncManager.clearRoleSession(context)
        loginRole = RoleAccessController.ROLE_NONE
        loggedInEmployeeId = null
        return@Crossfade
    }

    val visibleDestinations = if (isEmployeeMode) {
        listOf(
            AppDestinations.ALL_RECORDS,
            AppDestinations.DUTY_SUMMARY,
            AppDestinations.ALLOWANCE,
            AppDestinations.PDF_BILLS
        )
    } else {
        listOf(
            AppDestinations.DAILY_ENTRY,
            AppDestinations.ALL_RECORDS,
            AppDestinations.ALLOWANCE,
            AppDestinations.PDF_BILLS,
            AppDestinations.STAFF_MASTER
        )
    }

    if (currentDestination !in visibleDestinations) {
        currentDestination = visibleDestinations.first()
    }

    if (isEmployeeMode && (
            activeMenuSection == MenuSection.SETTINGS ||
                activeMenuSection == MenuSection.BACKUP_RESTORE ||
                activeMenuSection == MenuSection.FIREBASE_USAGE ||
                activeMenuSection == MenuSection.APP_USERS
            )
    ) {
        activeMenuSection = MenuSection.NONE
    }

    val coroutineScope = rememberCoroutineScope()

    val openMenu: () -> Unit = {
        AppHaptics.trigger(context)
        coroutineScope.launch { drawerState.open() }
    }

    BackHandler(enabled = drawerState.isOpen || activeMenuSection != MenuSection.NONE) {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else if (activeMenuSection != MenuSection.NONE) {
            activeMenuSection = MenuSection.NONE
        }
    }

    val isDark = effectiveDarkTheme
    val navSelectedColor = if (isDark) Color(0xFF4FC3F7) else Color(0xFF1565C0)
    val drawerHeaderBg = if (isDark) Color(0xFF172638) else Color(0xFFE5EFFD)
    val drawerTitleText = if (isDark) Color.White else Color(0xFF0F2942)
    val drawerMutedText = if (isDark) Color(0xFFB0BEC5) else Color(0xFF5A6778)
    var empPhotoVersion by remember { mutableIntStateOf(0) }
    var empDrawerPhoto by remember(loggedInEmployee?.id) { mutableStateOf<ImageBitmap?>(null) }
    var pendingEmpPaidAlerts by remember { mutableStateOf<List<PaidAllowanceAlert>>(emptyList()) }
    var showCacheCleanerDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var preloadedPushedUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var activePushedAt by rememberSaveable { mutableLongStateOf(0L) }
    var dismissedPushedAtInSession by rememberSaveable { mutableLongStateOf(0L) }
    var dismissedVersionInSession by rememberSaveable { mutableStateOf<String?>(null) }
    var lastGithubAutoCheckMs by rememberSaveable { mutableLongStateOf(0L) }
    var isBatteryUnrestricted by remember(foregroundVersion) {
        mutableStateOf(EmployeeAlertServiceController.isBatteryOptimizationIgnored(context))
    }
    var showBatteryOptPromptDialog by rememberSaveable { mutableStateOf(false) }
    val batterySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isBatteryUnrestricted = EmployeeAlertServiceController.isBatteryOptimizationIgnored(context)
        if (RoleAccessController.isEmployeeSession(context)) {
            EmployeeAlertServiceController.startIfEmployee(context)
        }
    }
    val openBatteryOptimizationSettings: () -> Unit = {
        try {
            batterySettingsLauncher.launch(
                EmployeeAlertServiceController.createBatteryOptimizationIntent(context)
            )
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "App Info > Battery > Unrestricted निवडा.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    val appVersionName = remember { AppUpdateManager.getCurrentAppVersionName(context) }
    val appVersionCode = remember { AppUpdateManager.getCurrentAppVersionCode(context) }

    LaunchedEffect(
        isEmployeeMode,
        loggedInEmployee?.id,
        isBatteryUnrestricted,
        pendingEmpPaidAlerts.size,
        showUpdateDialog
    ) {
        val emp = loggedInEmployee
        if (isEmployeeMode &&
            emp != null &&
            !isBatteryUnrestricted &&
            pendingEmpPaidAlerts.isEmpty() &&
            !showUpdateDialog &&
            !authPrefs.getBoolean("battery_opt_prompt_shown_${emp.id}", false)
        ) {
            authPrefs.edit { putBoolean("battery_opt_prompt_shown_${emp.id}", true) }
            showBatteryOptPromptDialog = true
        }
    }

    LaunchedEffect(isEmployeeMode, loggedInEmployee?.id, allowanceAlertsSyncVersion) {
        val alerts = if (isEmployeeMode && loggedInEmployee != null) {
            AllowanceNotificationHelper.getPendingAlertsForEmployee(context, loggedInEmployee.fullName)
        } else {
            emptyList()
        }
        pendingEmpPaidAlerts = alerts
        if (isEmployeeMode && alerts.isNotEmpty()) {
            AllowanceNotificationHelper.notifyUnnotifiedAlertsForEmployee(context, alerts)
        }
    }

    LaunchedEffect(openAllowanceTabRequested, isEmployeeMode, loggedInEmployee?.id) {
        if (openAllowanceTabRequested) {
            if (isEmployeeMode) {
                activeMenuSection = MenuSection.NONE
                currentDestination = AppDestinations.ALLOWANCE
            }
            onOpenAllowanceTabConsumed()
        }
    }

    LaunchedEffect(
        loginRole,
        loggedInEmployee?.id,
        appUpdateSyncVersion,
        pendingEmpPaidAlerts.size,
        foregroundVersion
    ) {
        if (isEmployeeMode) {
            val localPushed = AppUpdateManager.getPendingPushedUpdateForCurrentApp(context)
            if (localPushed != null) {
                AppUpdateManager.notifyIfNewPushedUpdate(context, localPushed)
                if (!showUpdateDialog &&
                    pendingEmpPaidAlerts.isEmpty() &&
                    localPushed.pushedAt != dismissedPushedAtInSession &&
                    localPushed.version != dismissedVersionInSession
                ) {
                    preloadedPushedUpdate = localPushed.toUpdateAvailable(appVersionName)
                    activePushedAt = localPushed.pushedAt
                    showUpdateDialog = true
                    return@LaunchedEffect
                }
            }

            FirestoreSyncManager.refreshAppUpdateFromCloud(context)
            val refreshedPushed = AppUpdateManager.getPendingPushedUpdateForCurrentApp(context)
            if (refreshedPushed != null) {
                AppUpdateManager.notifyIfNewPushedUpdate(context, refreshedPushed)
                if (!showUpdateDialog &&
                    pendingEmpPaidAlerts.isEmpty() &&
                    refreshedPushed.pushedAt != dismissedPushedAtInSession &&
                    refreshedPushed.version != dismissedVersionInSession
                ) {
                    preloadedPushedUpdate = refreshedPushed.toUpdateAvailable(appVersionName)
                    activePushedAt = refreshedPushed.pushedAt
                    showUpdateDialog = true
                    return@LaunchedEffect
                }
            }
        }

        val now = System.currentTimeMillis()
        val shouldCheckGithub = lastGithubAutoCheckMs == 0L || (now - lastGithubAutoCheckMs) >= 10 * 60 * 1000L
        if (shouldCheckGithub && !showUpdateDialog && (!isEmployeeMode || pendingEmpPaidAlerts.isEmpty())) {
            val repo = AppUpdateManager.getConfiguredRepo(context)
            if (repo.isNotBlank()) {
                when (val res = AppUpdateManager.checkForUpdate(context, repo)) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        lastGithubAutoCheckMs = System.currentTimeMillis()
                        val hasInstallTarget = !res.apkDownloadUrl.isNullOrBlank() ||
                            (RoleAccessController.isAdminFlavor() && res.releasePageUrl.isNotBlank())
                        if (res.latestVersion != dismissedVersionInSession && hasInstallTarget) {
                            preloadedPushedUpdate = res
                            activePushedAt = 0L
                            showUpdateDialog = true
                        }
                    }
                    is UpdateCheckResult.UpToDate -> {
                        lastGithubAutoCheckMs = System.currentTimeMillis()
                    }
                    is UpdateCheckResult.Error -> {
                        if (res.noReleasePublished) {
                            lastGithubAutoCheckMs = System.currentTimeMillis()
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(loggedInEmployee?.id, empPhotoVersion, drawerState.isOpen, photosSyncVersion) {
        empDrawerPhoto = if (isEmployeeMode && loggedInEmployee != null) {
            withContext(Dispatchers.IO) {
                loadEmployeePhotoBitmap(context, loggedInEmployee.id)
            }
        } else {
            null
        }
    }

    val performLogout: () -> Unit = {
        coroutineScope.launch {
            drawerState.close()
            RoleAccessController.performLogout(context)
            FirestoreSyncManager.clearRoleSession(context)
            DailyReminderHelper.cancelDailyReminder(context)
            EmployeeAlertServiceController.stop(context)
            AllowanceAlertWorkScheduler.cancel(context)
            loginRole = RoleAccessController.ROLE_NONE
            loggedInEmployeeId = null
            activeMenuSection = MenuSection.NONE
        }
    }

    LaunchedEffect(
        effectiveLoginRole,
        loggedInEmployeeId,
        settingsSyncVersion,
        deviceForceLogoutVersion,
        foregroundVersion
    ) {
        var sessionLoginAt = authPrefs.getLong("session_login_at", 0L)
        if (sessionLoginAt <= 0L) {
            sessionLoginAt = System.currentTimeMillis()
            authPrefs.edit { putLong("session_login_at", sessionLoginAt) }
        }
        val roleLogoutAt = when (effectiveLoginRole) {
            RoleAccessController.ROLE_ADMIN -> authPrefs.getLong("admin_logout_all_at", 0L)
            RoleAccessController.ROLE_EMPLOYEE -> {
                val empId = loggedInEmployeeId.orEmpty()
                if (empId.isNotBlank()) authPrefs.getLong("emp_logout_all_$empId", 0L) else 0L
            }
            else -> 0L
        }
        val deviceForceLogoutAt = authPrefs.getLong("device_force_logout_at", 0L)
        val remoteLogoutAt = maxOf(roleLogoutAt, deviceForceLogoutAt)
        if (remoteLogoutAt > sessionLoginAt) {
            Toast.makeText(context, "Signed out from all devices.", Toast.LENGTH_SHORT).show()
            performLogout()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen ||
            (currentDestination != AppDestinations.PDF_BILLS && currentDestination != AppDestinations.ALLOWANCE),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                windowInsets = WindowInsets(0)
            ) {
                // Soft Ice-Blue Drawer Header with App Logo + Clickable White Profile Card (matching reference design)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(drawerHeaderBg)
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(54.dp),
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 3.dp
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.college_logo),
                                contentDescription = "University of Mumbai Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(7.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Reports",
                                color = drawerTitleText,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "University of Mumbai • VVDMC",
                                color = drawerMutedText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Clickable White Profile Card inside Header
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                AppHaptics.trigger(context)
                                activeMenuSection = MenuSection.PROFILE
                                coroutineScope.launch { drawerState.close() }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (activeMenuSection == MenuSection.PROFILE) {
                                navSelectedColor
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            }
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = CircleShape,
                                color = navSelectedColor.copy(alpha = 0.14f)
                            ) {
                                if (isEmployeeMode && empDrawerPhoto != null) {
                                    Image(
                                        bitmap = empDrawerPhoto!!,
                                        contentDescription = loggedInEmployee?.fullName ?: "Employee",
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isEmployeeMode) {
                                                Icons.Default.Person
                                            } else {
                                                Icons.Default.AdminPanelSettings
                                            },
                                            contentDescription = null,
                                            tint = navSelectedColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEmployeeMode && loggedInEmployee != null) {
                                        com.uom.vvdmc.dr.data.EmployeeNameMapper.toEnglishDisplayName(loggedInEmployee.fullName)
                                    } else {
                                        "Administrator"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isEmployeeMode) {
                                        "VVDMC Security Staff"
                                    } else {
                                        "Admin Portal"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Open Profile & Preferences",
                                tint = navSelectedColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp)
                ) {
                    if (isEmployeeMode) {
                        Text(
                            text = "APP NAVIGATION & ACTIONS",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = navSelectedColor,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )

                        visibleDestinations.forEach { item ->
                            val isSelected = activeMenuSection == MenuSection.NONE && currentDestination == item
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = item.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                selected = isSelected,
                                onClick = {
                                    AppHaptics.trigger(context)
                                    activeMenuSection = MenuSection.NONE
                                    currentDestination = item
                                    coroutineScope.launch { drawerState.close() }
                                },
                                icon = {
                                    Icon(
                                        painter = painterResource(item.icon),
                                        contentDescription = item.label,
                                        tint = if (isSelected) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color.Transparent,
                                    selectedTextColor = navSelectedColor
                                ),
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                        }

                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = "Cache Cleaner",
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            selected = false,
                            onClick = {
                                AppHaptics.trigger(context)
                                coroutineScope.launch { drawerState.close() }
                                showCacheCleanerDialog = true
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = "Cache Cleaner",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        NavigationDrawerItem(
                            label = {
                                Column {
                                    Text(
                                        text = "Live Paid Notification",
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = if (isBatteryUnrestricted) {
                                            "Active (Unrestricted Battery)"
                                        } else {
                                            "Tap to allow background run"
                                        },
                                        fontSize = 11.5.sp,
                                        color = if (isBatteryUnrestricted) {
                                            Color(0xFF2E7D32)
                                        } else {
                                            Color(0xFFE65100)
                                        }
                                    )
                                }
                            },
                            selected = false,
                            onClick = {
                                AppHaptics.trigger(context)
                                coroutineScope.launch { drawerState.close() }
                                openBatteryOptimizationSettings()
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = "Live Paid Notification",
                                    tint = if (isBatteryUnrestricted) {
                                        Color(0xFF2E7D32)
                                    } else {
                                        Color(0xFFE65100)
                                    }
                                )
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = "App Update Check",
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            selected = false,
                            onClick = {
                                AppHaptics.trigger(context)
                                coroutineScope.launch { drawerState.close() }
                                preloadedPushedUpdate = null
                                activePushedAt = 0L
                                showUpdateDialog = true
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "App Update Check",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    } else {
                        var expandedCategoriesKey by rememberSaveable {
                            mutableStateOf(AdminMenuCategory.REPORTS_BILLING.name)
                        }
                        val expandedCategories = remember(expandedCategoriesKey) {
                            expandedCategoriesKey.split(",")
                                .mapNotNull { name ->
                                    AdminMenuCategory.entries.firstOrNull { it.name == name }
                                }
                                .toSet()
                        }
                        val toggleCategory: (AdminMenuCategory) -> Unit = { category ->
                            AppHaptics.trigger(context)
                            val updated = if (category in expandedCategories) {
                                expandedCategories - category
                            } else {
                                expandedCategories + category
                            }
                            expandedCategoriesKey = updated.joinToString(",") { it.name }
                        }

                        LaunchedEffect(activeMenuSection, currentDestination) {
                            val activeCategory = when (activeMenuSection) {
                                MenuSection.SETTINGS,
                                MenuSection.BACKUP_RESTORE,
                                MenuSection.FIREBASE_USAGE,
                                MenuSection.APP_USERS -> AdminMenuCategory.CLOUD_CONFIG
                                MenuSection.PROFILE -> null
                                MenuSection.NONE -> when (currentDestination) {
                                    AppDestinations.DAILY_ENTRY,
                                    AppDestinations.ALL_RECORDS,
                                    AppDestinations.ALLOWANCE,
                                    AppDestinations.PDF_BILLS,
                                    AppDestinations.STAFF_MASTER -> AdminMenuCategory.REPORTS_BILLING
                                    AppDestinations.DUTY_SUMMARY -> null
                                }
                            }
                            if (activeCategory != null && activeCategory !in expandedCategories) {
                                expandedCategoriesKey = (expandedCategories + activeCategory)
                                    .joinToString(",") { it.name }
                            }
                        }

                        val reportDestinations = listOf(
                            AppDestinations.DAILY_ENTRY,
                            AppDestinations.ALL_RECORDS,
                            AppDestinations.ALLOWANCE,
                            AppDestinations.PDF_BILLS,
                            AppDestinations.STAFF_MASTER
                        )
                        val reportsActive = activeMenuSection == MenuSection.NONE &&
                            currentDestination in reportDestinations

                        AdminDrawerCategory(
                            title = AdminMenuCategory.REPORTS_BILLING.title,
                            icon = Icons.Default.Description,
                            expanded = AdminMenuCategory.REPORTS_BILLING in expandedCategories,
                            hasActiveChild = reportsActive,
                            accentColor = navSelectedColor,
                            categoryColor = if (effectiveDarkTheme) Color(0xFF64B5F6) else Color(0xFF1565C0),
                            onToggle = { toggleCategory(AdminMenuCategory.REPORTS_BILLING) }
                        ) {
                            reportDestinations.forEach { item ->
                                val isSelected = activeMenuSection == MenuSection.NONE && currentDestination == item
                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            text = item.label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        activeMenuSection = MenuSection.NONE
                                        currentDestination = item
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(item.icon),
                                            contentDescription = item.label,
                                            tint = if (isSelected) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = Color.Transparent,
                                        selectedTextColor = navSelectedColor
                                    ),
                                    modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        val cloudConfigActive = activeMenuSection == MenuSection.SETTINGS ||
                            activeMenuSection == MenuSection.BACKUP_RESTORE ||
                            activeMenuSection == MenuSection.FIREBASE_USAGE ||
                            activeMenuSection == MenuSection.APP_USERS

                        AdminDrawerCategory(
                            title = AdminMenuCategory.CLOUD_CONFIG.title,
                            icon = Icons.Default.Tune,
                            expanded = AdminMenuCategory.CLOUD_CONFIG in expandedCategories,
                            hasActiveChild = cloudConfigActive,
                            accentColor = navSelectedColor,
                            categoryColor = if (effectiveDarkTheme) Color(0xFFB388FF) else Color(0xFF5E35B1),
                            onToggle = { toggleCategory(AdminMenuCategory.CLOUD_CONFIG) }
                        ) {
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = "Settings (Allowance & Cloud)",
                                        fontWeight = if (activeMenuSection == MenuSection.SETTINGS) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                selected = activeMenuSection == MenuSection.SETTINGS,
                                onClick = {
                                    AppHaptics.trigger(context)
                                    activeMenuSection = MenuSection.SETTINGS
                                    coroutineScope.launch { drawerState.close() }
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = if (activeMenuSection == MenuSection.SETTINGS) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color.Transparent,
                                    selectedTextColor = navSelectedColor
                                ),
                                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                            )

                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = "Backup & Restore",
                                        fontWeight = if (activeMenuSection == MenuSection.BACKUP_RESTORE) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                selected = activeMenuSection == MenuSection.BACKUP_RESTORE,
                                onClick = {
                                    AppHaptics.trigger(context)
                                    activeMenuSection = MenuSection.BACKUP_RESTORE
                                    coroutineScope.launch { drawerState.close() }
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Backup,
                                        contentDescription = "Backup & Restore",
                                        tint = if (activeMenuSection == MenuSection.BACKUP_RESTORE) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = Color.Transparent,
                                    selectedTextColor = navSelectedColor
                                ),
                                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                            )

                            if (RoleAccessController.isAdminFlavor()) {
                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            text = "Firebase Usage & Storage",
                                            fontWeight = if (activeMenuSection == MenuSection.FIREBASE_USAGE) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    selected = activeMenuSection == MenuSection.FIREBASE_USAGE,
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        activeMenuSection = MenuSection.FIREBASE_USAGE
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.CloudQueue,
                                            contentDescription = "Firebase Usage & Storage",
                                            tint = if (activeMenuSection == MenuSection.FIREBASE_USAGE) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = Color.Transparent,
                                        selectedTextColor = navSelectedColor
                                    ),
                                    modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                                )

                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            text = "App Users & Devices",
                                            fontWeight = if (activeMenuSection == MenuSection.APP_USERS) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    selected = activeMenuSection == MenuSection.APP_USERS,
                                    onClick = {
                                        AppHaptics.trigger(context)
                                        activeMenuSection = MenuSection.APP_USERS
                                        coroutineScope.launch { drawerState.close() }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Default.Devices,
                                            contentDescription = "App Users & Devices",
                                            tint = if (activeMenuSection == MenuSection.APP_USERS) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = Color.Transparent,
                                        selectedTextColor = navSelectedColor
                                    ),
                                    modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        val maintenanceActive = showCacheCleanerDialog || showUpdateDialog

                        AdminDrawerCategory(
                            title = AdminMenuCategory.SYSTEM_MAINTENANCE.title,
                            icon = Icons.Default.Build,
                            expanded = AdminMenuCategory.SYSTEM_MAINTENANCE in expandedCategories,
                            hasActiveChild = maintenanceActive,
                            accentColor = navSelectedColor,
                            categoryColor = if (effectiveDarkTheme) Color(0xFF80CBC4) else Color(0xFF00796B),
                            onToggle = { toggleCategory(AdminMenuCategory.SYSTEM_MAINTENANCE) }
                        ) {
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = "Cache Cleaner",
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                selected = false,
                                onClick = {
                                    AppHaptics.trigger(context)
                                    coroutineScope.launch { drawerState.close() }
                                    showCacheCleanerDialog = true
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.CleaningServices,
                                        contentDescription = "Cache Cleaner",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                            )

                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = "App Update Check",
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                selected = false,
                                onClick = {
                                    AppHaptics.trigger(context)
                                    coroutineScope.launch { drawerState.close() }
                                    preloadedPushedUpdate = null
                                    activePushedAt = 0L
                                    showUpdateDialog = true
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = "App Update Check",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = "Sign Out / Switch Account",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        selected = false,
                        onClick = {
                            AppHaptics.trigger(context)
                            performLogout()
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign Out",
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "App Version v$appVersionName (Build $appVersionCode)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    ) {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                visibleDestinations.forEach { item ->
                    val isSelected = activeMenuSection == MenuSection.NONE && item == currentDestination
                    item(
                        icon = {
                            Icon(
                                painter = painterResource(item.icon),
                                contentDescription = item.label,
                                tint = if (isSelected) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        label = {
                            Text(
                                text = item.label,
                                maxLines = 1,
                                softWrap = false,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) navSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        selected = isSelected,
                        onClick = {
                            AppHaptics.trigger(context)
                            activeMenuSection = MenuSection.NONE
                            currentDestination = item
                        }
                    )
                }
            }
        ) {
            val onUnauthorizedAdminAccess: () -> Unit = {
                activeMenuSection = MenuSection.NONE
                if (!RoleAccessController.isAdminFlavor() && effectiveLoginRole != RoleAccessController.ROLE_EMPLOYEE) {
                    performLogout()
                } else if (currentDestination !in visibleDestinations) {
                    currentDestination = visibleDestinations.first()
                }
            }

            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = activeMenuSection to currentDestination,
                        animationSpec = tween(durationMillis = 220),
                        label = "screen_crossfade"
                    ) { (displayedMenuSection, displayedDestination) ->
                    when (displayedMenuSection) {
                        MenuSection.PROFILE -> {
                            if (isEmployeeMode && loggedInEmployee != null) {
                                EmployeeProfileScreen(
                                    employee = loggedInEmployee,
                                    isDarkMode = effectiveDarkTheme,
                                    onToggleDarkMode = toggleDarkMode,
                                    onLogout = performLogout,
                                    onBack = { activeMenuSection = MenuSection.NONE },
                                    modifier = Modifier.padding(innerPadding),
                                    onPhotoUpdated = { empPhotoVersion++ },
                                    onUpdateProfile = { updatedMember, onCloudResult ->
                                        staffRepository.updateStaffMember(updatedMember, onCloudResult)
                                    }
                                )
                            } else {
                                FlavorScreenGateway.CellProfileHost(
                                    isDarkMode = effectiveDarkTheme,
                                    onToggleDarkMode = toggleDarkMode,
                                    onLogout = performLogout,
                                    onBack = { activeMenuSection = MenuSection.NONE },
                                    activeStaffCount = staffRepository.getStaffList().size,
                                    savedReportsCount = savedReports.size,
                                    onUnauthorized = onUnauthorizedAdminAccess,
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                        MenuSection.SETTINGS -> {
                            if (isEmployeeMode) {
                                LaunchedEffect(Unit) { onUnauthorizedAdminAccess() }
                            } else {
                                val activeStaffOptions = remember(staffSyncVersion) {
                                    staffRepository.getStaffList()
                                }
                                FlavorScreenGateway.AdminSettingsHost(
                                    initialOtRate = otRateText,
                                    initialFoodRate = foodRateText,
                                    staffOptions = activeStaffOptions,
                                    onSaveAllowanceSettings = { newOt, newFood, onCloudResult ->
                                        if (!RoleAccessController.isAdminSession(context)) {
                                            onCloudResult(false)
                                            return@AdminSettingsHost
                                        }
                                        otRateText = newOt
                                        foodRateText = newFood
                                        prefs.edit {
                                            putString("ot_rate", newOt)
                                            putString("food_rate", newFood)
                                        }
                                        dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)
                                        FirestoreSyncManager.pushRates(
                                            otRate = newOt,
                                            foodRate = newFood,
                                            dateRateOverridesJson = AllowanceRateStore.getOverridesJson(context),
                                            onCloudResult = onCloudResult
                                        )
                                    },
                                    onBack = { activeMenuSection = MenuSection.NONE },
                                    onDateRateOverridesChanged = {
                                        dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)
                                    },
                                    onUnauthorized = onUnauthorizedAdminAccess,
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                        MenuSection.BACKUP_RESTORE -> {
                            if (isEmployeeMode) {
                                LaunchedEffect(Unit) { onUnauthorizedAdminAccess() }
                            } else {
                                FlavorScreenGateway.BackupRestoreHost(
                                    onBack = { activeMenuSection = MenuSection.NONE },
                                    onDataRestored = {
                                        otRateText = prefs.getString("ot_rate", "500") ?: "500"
                                        foodRateText = prefs.getString("food_rate", "100") ?: "100"
                                        dateRateOverrides = AllowanceRateStore.getOverridesByDateMap(context)
                                        refreshReports()
                                    },
                                    onUnauthorized = onUnauthorizedAdminAccess,
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                        MenuSection.FIREBASE_USAGE -> {
                            if (isEmployeeMode || !RoleAccessController.isAdminFlavor()) {
                                LaunchedEffect(Unit) { onUnauthorizedAdminAccess() }
                            } else {
                                FlavorScreenGateway.FirebaseUsageHost(
                                    onBack = { activeMenuSection = MenuSection.NONE },
                                    onUnauthorized = onUnauthorizedAdminAccess,
                                    onOpenAppUsers = { activeMenuSection = MenuSection.APP_USERS },
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                        MenuSection.APP_USERS -> {
                            if (isEmployeeMode || !RoleAccessController.isAdminFlavor()) {
                                LaunchedEffect(Unit) { onUnauthorizedAdminAccess() }
                            } else {
                                FlavorScreenGateway.AppUsersHost(
                                    onBack = { activeMenuSection = MenuSection.NONE },
                                    onOpenAppUpdate = {
                                        preloadedPushedUpdate = null
                                        activePushedAt = 0L
                                        showUpdateDialog = true
                                    },
                                    onUnauthorized = onUnauthorizedAdminAccess,
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                        MenuSection.NONE -> {
                            when (displayedDestination) {
                                AppDestinations.DAILY_ENTRY -> {
                                    if (isEmployeeMode) {
                                        LaunchedEffect(Unit) { onUnauthorizedAdminAccess() }
                                    } else {
                                        FlavorScreenGateway.DailyEntryHost(
                                            staffRepository = staffRepository,
                                            reportToEdit = reportToEdit,
                                            existingReportDates = savedReports.map { it.date.trim() }.toSet(),
                                            preselectedDate = preselectedEntryDate,
                                            onPreselectedDateConsumed = { preselectedEntryDate = null },
                                            onSaveReport = { report, onCloudResult ->
                                                if (!RoleAccessController.isAdminSession(context)) {
                                                    onCloudResult(false)
                                                    return@DailyEntryHost
                                                }
                                                reportRepository.saveReport(report, onCloudResult)
                                                refreshReports()
                                                val parts = report.date.trim().split("-")
                                                if (parts.size >= 3) {
                                                    val m = parts[1].toIntOrNull()
                                                    val y = parts[2].toIntOrNull()
                                                    if (m != null && y != null) {
                                                        lastSavedMonthKey = String.format(java.util.Locale.US, "%02d-%04d", m, y)
                                                    }
                                                }
                                                reportToEdit = null
                                            },
                                            onOpenMenu = openMenu,
                                            onUnauthorized = onUnauthorizedAdminAccess,
                                            modifier = Modifier
                                                .padding(innerPadding)
                                                .consumeWindowInsets(innerPadding)
                                        )
                                    }
                                }
                                AppDestinations.ALL_RECORDS -> {
                                    ReportsListScreen(
                                        reports = savedReports.toList(),
                                        onEditReport = { report ->
                                            if (!isEmployeeMode && RoleAccessController.isAdminSession(context)) {
                                                reportToEdit = report
                                                currentDestination = AppDestinations.DAILY_ENTRY
                                            }
                                        },
                                        onDeleteReport = { report, onCloudResult ->
                                            if (!isEmployeeMode && RoleAccessController.isAdminSession(context)) {
                                                reportRepository.deleteReport(report.id, onCloudResult)
                                                refreshReports()
                                            } else {
                                                onCloudResult(false)
                                            }
                                        },
                                        isReadOnly = isEmployeeMode,
                                        onOpenMenu = openMenu,
                                        onAddMissingDate = { missingDate ->
                                            if (!isEmployeeMode && RoleAccessController.isAdminSession(context)) {
                                                reportToEdit = null
                                                preselectedEntryDate = missingDate
                                                currentDestination = AppDestinations.DAILY_ENTRY
                                            }
                                        },
                                        focusMonthKey = lastSavedMonthKey,
                                        onFocusMonthConsumed = { lastSavedMonthKey = null },
                                        modifier = Modifier.padding(innerPadding)
                                    )
                                }
                                AppDestinations.ALLOWANCE -> {
                                    AllowanceScreen(
                                        reports = savedReports.toList(),
                                        staffRepository = staffRepository,
                                        otRate = otRateText.toDoubleOrNull() ?: 500.0,
                                        foodRate = foodRateText.toDoubleOrNull() ?: 100.0,
                                        dateRateOverrides = dateRateOverrides,
                                        lockedEmployeeName = loggedInEmployee?.fullName,
                                        isReadOnly = isEmployeeMode,
                                        onOpenMenu = openMenu,
                                        modifier = Modifier.padding(innerPadding)
                                    )
                                }
                                AppDestinations.PDF_BILLS -> {
                                    PdfBillsScreen(
                                        reports = savedReports.toList(),
                                        staffRepository = staffRepository,
                                        otRate = otRateText.toDoubleOrNull() ?: 500.0,
                                        foodRate = foodRateText.toDoubleOrNull() ?: 100.0,
                                        onOpenMenu = openMenu,
                                        modifier = Modifier.padding(innerPadding),
                                        lockedEmployeeName = loggedInEmployee?.fullName,
                                        dateRateOverrides = dateRateOverrides
                                    )
                                }
                                AppDestinations.STAFF_MASTER -> {
                                    if (isEmployeeMode) {
                                        LaunchedEffect(Unit) { onUnauthorizedAdminAccess() }
                                    } else {
                                        FlavorScreenGateway.StaffMasterHost(
                                            repository = staffRepository,
                                            reports = savedReports.toList(),
                                            onOpenMenu = openMenu,
                                            onUnauthorized = onUnauthorizedAdminAccess,
                                            modifier = Modifier.padding(innerPadding)
                                        )
                                    }
                                }
                                AppDestinations.DUTY_SUMMARY -> {
                                    if (loggedInEmployee != null) {
                                        EmployeeDutySummaryScreen(
                                            employee = loggedInEmployee,
                                            reports = savedReports.toList(),
                                            staffRepository = staffRepository,
                                            onOpenMenu = openMenu,
                                            modifier = Modifier.padding(innerPadding)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .background(statusBarBgColor)
                            .align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    if (isEmployeeMode && loggedInEmployee != null && pendingEmpPaidAlerts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {
                AllowanceNotificationHelper.markAlertsSeen(
                    context,
                    pendingEmpPaidAlerts.map { it.key }.toSet()
                )
                pendingEmpPaidAlerts = emptyList()
            },
            title = {
                Text(
                    text = "भत्ता Paid सूचना",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${com.uom.vvdmc.dr.data.EmployeeNameMapper.toEnglishDisplayName(loggedInEmployee.fullName)}, तुमचा खालील भत्ता Admin ने Paid केला आहे:",
                        fontSize = 14.sp
                    )
                    pendingEmpPaidAlerts.forEach { alert ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${alert.title} (${alert.monthTitle}) — ₹${alert.amount}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp
                                )
                                Text(
                                    text = "Paid Date: ${alert.paidDate}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        AllowanceNotificationHelper.markAlertsSeen(
                            context,
                            pendingEmpPaidAlerts.map { it.key }.toSet()
                        )
                        pendingEmpPaidAlerts = emptyList()
                        activeMenuSection = MenuSection.NONE
                        currentDestination = AppDestinations.ALLOWANCE
                    }
                ) {
                    Text("View Allowance")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        AppHaptics.trigger(context)
                        AllowanceNotificationHelper.markAlertsSeen(
                            context,
                            pendingEmpPaidAlerts.map { it.key }.toSet()
                        )
                        pendingEmpPaidAlerts = emptyList()
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }

    if (showBatteryOptPromptDialog && isEmployeeMode) {
        AlertDialog(
            onDismissRequest = { showBatteryOptPromptDialog = false },
            title = {
                Text(
                    text = "Live Paid Notification सेटअप",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "अॅप पूर्णपणे बंद (Swipe/Kill) केले तरी Admin ने OT किंवा Food Allowance Paid करताच तात्काळ Notification मिळण्यासाठी बॅटरी सवलत (Allow / Unrestricted) परवानगी द्या.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppHaptics.trigger(context)
                        showBatteryOptPromptDialog = false
                        openBatteryOptimizationSettings()
                    }
                ) {
                    Text("Allow करा")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        AppHaptics.trigger(context)
                        showBatteryOptPromptDialog = false
                    }
                ) {
                    Text("नंतर")
                }
            }
        )
    }

    if (showCacheCleanerDialog) {
        CacheCleanerDialog(
            onDismiss = { showCacheCleanerDialog = false }
        )
    }

    if (showUpdateDialog) {
        AppUpdateDialog(
            isAdmin = !isEmployeeMode && RoleAccessController.isAdminSession(context),
            preloadedAvailable = preloadedPushedUpdate,
            onDismiss = {
                if (activePushedAt > 0L) {
                    dismissedPushedAtInSession = activePushedAt
                }
                preloadedPushedUpdate?.latestVersion?.let { ver ->
                    dismissedVersionInSession = ver
                }
                preloadedPushedUpdate = null
                activePushedAt = 0L
                showUpdateDialog = false
            }
        )
    }
    }
    }
}

@Composable
private fun AdminDrawerCategory(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    hasActiveChild: Boolean,
    accentColor: Color,
    categoryColor: Color = if (isAppDarkTheme()) Color(0xFFFFB74D) else Color(0xFF1B365D),
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val isDark = isAppDarkTheme()
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "drawer_category_arrow"
    )

    val headerTint = if (hasActiveChild) accentColor else categoryColor

    val headerBg = when {
        hasActiveChild -> accentColor.copy(alpha = 0.12f)
        expanded -> categoryColor.copy(alpha = if (isDark) 0.18f else 0.10f)
        else -> categoryColor.copy(alpha = if (isDark) 0.10f else 0.05f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle),
            shape = RoundedCornerShape(12.dp),
            color = headerBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = headerTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = headerTint,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (hasActiveChild && !expanded) {
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(7.dp),
                        shape = CircleShape,
                        color = accentColor
                    ) {}
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = headerTint,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = arrowRotation }
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp)
            ) {
                content()
            }
        }
    }
}

enum class AdminMenuCategory(val title: String) {
    REPORTS_BILLING("Reports & Billing"),
    CLOUD_CONFIG("Cloud, Backup & Settings"),
    SYSTEM_MAINTENANCE("System & Maintenance"),
}

enum class MenuSection {
    NONE,
    PROFILE,
    SETTINGS,
    BACKUP_RESTORE,
    FIREBASE_USAGE,
    APP_USERS,
}

enum class AppDestinations(
    val label: String,
    val icon: Int,
) {
    DAILY_ENTRY("Daily Entry", R.drawable.ic_daily_entry),
    ALL_RECORDS("All Records", R.drawable.ic_all_records),
    DUTY_SUMMARY("Duty Summary", R.drawable.ic_assignment),
    ALLOWANCE("Allowance", R.drawable.ic_allowance),
    PDF_BILLS("PDF Bills", R.drawable.ic_pdf_bills),
    STAFF_MASTER("Staff Master", R.drawable.ic_staff_master),
}

@Preview(showBackground = true)
@Composable
fun DailyReportsAppPreview() {
    DailyReportsTheme {
        DailyReportsApp()
    }
}
