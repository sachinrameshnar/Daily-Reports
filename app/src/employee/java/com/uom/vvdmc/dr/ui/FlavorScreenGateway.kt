package com.uom.vvdmc.dr.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.uom.vvdmc.dr.data.StaffRepository
import com.uom.vvdmc.dr.model.DailyReport
import com.uom.vvdmc.dr.model.StaffMember

object FlavorScreenGateway {
    @Composable
    fun LoginHost(
        staffRepository: StaffRepository,
        @Suppress("UNUSED_PARAMETER") onAdminLoginSuccess: () -> Unit,
        onEmployeeLoginSuccess: (StaffMember) -> Unit,
        modifier: Modifier = Modifier
    ) {
        LoginScreen(
            staffRepository = staffRepository,
            allowAdminLogin = false,
            onAdminLoginSuccess = {},
            onEmployeeLoginSuccess = onEmployeeLoginSuccess,
            modifier = modifier
        )
    }

    @Composable
    fun CellProfileHost(
        @Suppress("UNUSED_PARAMETER") isDarkMode: Boolean,
        @Suppress("UNUSED_PARAMETER") onToggleDarkMode: (Boolean) -> Unit,
        @Suppress("UNUSED_PARAMETER") onLogout: () -> Unit,
        @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
        @Suppress("UNUSED_PARAMETER") activeStaffCount: Int,
        @Suppress("UNUSED_PARAMETER") savedReportsCount: Int,
        onUnauthorized: () -> Unit,
        @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier
    ) {
        LaunchedEffect(Unit) { onUnauthorized() }
    }

    @Composable
    fun AdminSettingsHost(
        @Suppress("UNUSED_PARAMETER") initialOtRate: String,
        @Suppress("UNUSED_PARAMETER") initialFoodRate: String,
        @Suppress("UNUSED_PARAMETER") staffOptions: List<String>,
        @Suppress("UNUSED_PARAMETER") onSaveAllowanceSettings: (String, String, (Boolean) -> Unit) -> Unit,
        @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
        @Suppress("UNUSED_PARAMETER") onDateRateOverridesChanged: () -> Unit,
        onUnauthorized: () -> Unit,
        @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier
    ) {
        LaunchedEffect(Unit) { onUnauthorized() }
    }

    @Composable
    fun BackupRestoreHost(
        @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
        @Suppress("UNUSED_PARAMETER") onDataRestored: () -> Unit,
        onUnauthorized: () -> Unit,
        @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier
    ) {
        LaunchedEffect(Unit) { onUnauthorized() }
    }

    @Composable
    fun DailyEntryHost(
        @Suppress("UNUSED_PARAMETER") staffRepository: StaffRepository,
        @Suppress("UNUSED_PARAMETER") reportToEdit: DailyReport?,
        @Suppress("UNUSED_PARAMETER") existingReportDates: Set<String>,
        @Suppress("UNUSED_PARAMETER") preselectedDate: String?,
        @Suppress("UNUSED_PARAMETER") onPreselectedDateConsumed: () -> Unit,
        @Suppress("UNUSED_PARAMETER") onSaveReport: (DailyReport, (Boolean) -> Unit) -> Unit,
        @Suppress("UNUSED_PARAMETER") onOpenMenu: () -> Unit,
        onUnauthorized: () -> Unit,
        @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier
    ) {
        LaunchedEffect(Unit) { onUnauthorized() }
    }

    @Composable
    fun StaffMasterHost(
        @Suppress("UNUSED_PARAMETER") repository: StaffRepository,
        @Suppress("UNUSED_PARAMETER") reports: List<DailyReport>,
        @Suppress("UNUSED_PARAMETER") onOpenMenu: () -> Unit,
        onUnauthorized: () -> Unit,
        @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier
    ) {
        LaunchedEffect(Unit) { onUnauthorized() }
    }

    @Composable
    fun FirebaseUsageHost(
        @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
        onUnauthorized: () -> Unit,
        @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier,
        @Suppress("UNUSED_PARAMETER") onOpenAppUsers: () -> Unit = {}
    ) {
        LaunchedEffect(Unit) { onUnauthorized() }
    }

    @Composable
    fun AppUsersHost(
        @Suppress("UNUSED_PARAMETER") onBack: () -> Unit,
        @Suppress("UNUSED_PARAMETER") onOpenAppUpdate: () -> Unit,
        onUnauthorized: () -> Unit,
        @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier
    ) {
        LaunchedEffect(Unit) { onUnauthorized() }
    }
}
