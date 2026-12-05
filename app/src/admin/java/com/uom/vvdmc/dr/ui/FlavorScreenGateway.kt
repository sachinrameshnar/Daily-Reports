package com.uom.vvdmc.dr.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.StaffMember

object FlavorScreenGateway {
    @Composable
    fun LoginHost(
        staffRepository: StaffRepository,
        onAdminLoginSuccess: () -> Unit,
        onEmployeeLoginSuccess: (StaffMember) -> Unit,
        modifier: Modifier = Modifier
    ) {
        LoginScreen(
            staffRepository = staffRepository,
            allowAdminLogin = true,
            onAdminLoginSuccess = onAdminLoginSuccess,
            onEmployeeLoginSuccess = onEmployeeLoginSuccess,
            modifier = modifier
        )
    }

    @Composable
    fun CellProfileHost(
        isDarkMode: Boolean,
        onToggleDarkMode: (Boolean) -> Unit,
        onLogout: () -> Unit,
        onBack: () -> Unit,
        activeStaffCount: Int,
        savedReportsCount: Int,
        onUnauthorized: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        CellProfileScreen(
            isDarkMode = isDarkMode,
            onToggleDarkMode = onToggleDarkMode,
            onLogout = onLogout,
            onBack = onBack,
            modifier = modifier,
            activeStaffCount = activeStaffCount,
            savedReportsCount = savedReportsCount
        )
    }

    @Composable
    fun AdminSettingsHost(
        initialOtRate: String,
        initialFoodRate: String,
        staffOptions: List<String>,
        onSaveAllowanceSettings: (otRate: String, foodRate: String, onCloudResult: (Boolean) -> Unit) -> Unit,
        onBack: () -> Unit,
        onDateRateOverridesChanged: () -> Unit,
        onUnauthorized: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        AdminSettingsScreen(
            initialOtRate = initialOtRate,
            initialFoodRate = initialFoodRate,
            staffOptions = staffOptions,
            onSaveAllowanceSettings = onSaveAllowanceSettings,
            onBack = onBack,
            modifier = modifier,
            onDateRateOverridesChanged = onDateRateOverridesChanged
        )
    }

    @Composable
    fun BackupRestoreHost(
        onBack: () -> Unit,
        onDataRestored: () -> Unit,
        onUnauthorized: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        BackupRestoreScreen(
            onBack = onBack,
            onDataRestored = onDataRestored,
            modifier = modifier
        )
    }

    @Composable
    fun DailyEntryHost(
        staffRepository: StaffRepository,
        reportToEdit: DailyReport?,
        existingReportDates: Set<String>,
        preselectedDate: String?,
        onPreselectedDateConsumed: () -> Unit,
        onSaveReport: (DailyReport, (Boolean) -> Unit) -> Unit,
        onOpenMenu: () -> Unit,
        onUnauthorized: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        DailyEntryScreen(
            staffRepository = staffRepository,
            reportToEdit = reportToEdit,
            existingReportDates = existingReportDates,
            preselectedDate = preselectedDate,
            onPreselectedDateConsumed = onPreselectedDateConsumed,
            onSaveReport = onSaveReport,
            onOpenMenu = onOpenMenu,
            modifier = modifier
        )
    }

    @Composable
    fun StaffMasterHost(
        repository: StaffRepository,
        reports: List<DailyReport>,
        onOpenMenu: () -> Unit,
        onUnauthorized: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        StaffMasterScreen(
            repository = repository,
            reports = reports,
            onOpenMenu = onOpenMenu,
            modifier = modifier
        )
    }

    @Composable
    fun FirebaseUsageHost(
        onBack: () -> Unit,
        onUnauthorized: () -> Unit,
        modifier: Modifier = Modifier,
        onOpenAppUsers: () -> Unit = {}
    ) {
        FirebaseUsageScreen(
            onBack = onBack,
            onUnauthorized = onUnauthorized,
            modifier = modifier,
            onOpenAppUsers = onOpenAppUsers
        )
    }

    @Composable
    fun AppUsersHost(
        onBack: () -> Unit,
        onOpenAppUpdate: () -> Unit,
        onUnauthorized: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        AppUsersScreen(
            onBack = onBack,
            onOpenAppUpdate = onOpenAppUpdate,
            onUnauthorized = onUnauthorized,
            modifier = modifier
        )
    }
}
