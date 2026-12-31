package com.uom.vvdmc.dr.security

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.uom.vvdmc.dr.BuildConfig
import com.uom.vvdmc.dr.reminder.DailyReminderHelper
import com.uom.vvdmc.dr.widget.AllowanceWidgetUpdater

object RoleAccessController {
    const val ROLE_NONE = "NONE"
    const val ROLE_ADMIN = "ADMIN"
    const val ROLE_EMPLOYEE = "EMPLOYEE"

    private const val PREFS_AUTH = "auth_prefs"
    private const val KEY_SESSION_ROLE = "session_role"
    private const val KEY_SESSION_EMPLOYEE_ID = "session_employee_id"
    private const val KEY_SESSION_LOGIN_AT = "session_login_at"
    private const val KEY_ADMIN_USERNAME = "admin_username"
    private const val KEY_ADMIN_PIN = "admin_pin"
    private const val KEY_ADMIN_LOGOUT_ALL_AT = "admin_logout_all_at"

    fun isAdminFlavor(): Boolean {
        return FlavorRolePolicy.ALLOW_ADMIN_ACCESS && BuildConfig.ALLOW_ADMIN_ACCESS
    }

    fun resolveEffectiveRole(
        storedRole: String?,
        allowAdminFlavor: Boolean = isAdminFlavor()
    ): String {
        return when (storedRole) {
            ROLE_ADMIN -> if (allowAdminFlavor) ROLE_ADMIN else ROLE_NONE
            ROLE_EMPLOYEE -> ROLE_EMPLOYEE
            else -> ROLE_NONE
        }
    }

    fun canExecuteAdminOperation(
        effectiveRole: String,
        allowAdminFlavor: Boolean = isAdminFlavor()
    ): Boolean {
        return allowAdminFlavor && effectiveRole == ROLE_ADMIN
    }

    fun canModifyStaffRecord(
        effectiveRole: String,
        currentEmployeeId: String?,
        targetEmployeeId: String,
        allowAdminFlavor: Boolean = isAdminFlavor()
    ): Boolean {
        if (targetEmployeeId.isBlank()) return false
        if (canExecuteAdminOperation(effectiveRole, allowAdminFlavor)) return true
        return effectiveRole == ROLE_EMPLOYEE &&
            !currentEmployeeId.isNullOrBlank() &&
            currentEmployeeId == targetEmployeeId
    }

    private fun authPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_AUTH, Context.MODE_PRIVATE)
    }

    fun getEffectiveSessionRole(context: Context): String {
        val prefs = authPrefs(context)
        val rawRole = prefs.getString(KEY_SESSION_ROLE, ROLE_NONE)
        val resolved = resolveEffectiveRole(rawRole)
        if (resolved == ROLE_EMPLOYEE) {
            val empId = prefs.getString(KEY_SESSION_EMPLOYEE_ID, null)
            if (empId.isNullOrBlank()) return ROLE_NONE
        }
        return resolved
    }

    fun isAdminSession(context: Context): Boolean {
        return canExecuteAdminOperation(getEffectiveSessionRole(context))
    }

    fun isEmployeeSession(context: Context): Boolean {
        return getEffectiveSessionRole(context) == ROLE_EMPLOYEE
    }

    fun currentEmployeeId(context: Context): String? {
        if (!isEmployeeSession(context)) return null
        return authPrefs(context).getString(KEY_SESSION_EMPLOYEE_ID, null)?.takeIf { it.isNotBlank() }
    }

    fun isEmployeeSelf(context: Context, targetEmployeeId: String): Boolean {
        return targetEmployeeId.isNotBlank() && currentEmployeeId(context) == targetEmployeeId
    }

    fun canModifyEmployee(context: Context, targetEmployeeId: String): Boolean {
        return canModifyStaffRecord(
            effectiveRole = getEffectiveSessionRole(context),
            currentEmployeeId = currentEmployeeId(context),
            targetEmployeeId = targetEmployeeId
        )
    }

    fun sanitizeSession(context: Context) {
        val appContext = context.applicationContext
        val prefs = authPrefs(appContext)
        val rawRole = prefs.getString(KEY_SESSION_ROLE, ROLE_NONE)
        if (!isAdminFlavor()) {
            prefs.edit {
                if (rawRole == ROLE_ADMIN) {
                    putString(KEY_SESSION_ROLE, ROLE_NONE)
                    remove(KEY_SESSION_EMPLOYEE_ID)
                    remove(KEY_SESSION_LOGIN_AT)
                }
                remove(KEY_ADMIN_USERNAME)
                remove(KEY_ADMIN_PIN)
                remove(KEY_ADMIN_LOGOUT_ALL_AT)
            }
        } else if (rawRole == ROLE_EMPLOYEE && prefs.getString(KEY_SESSION_EMPLOYEE_ID, null).isNullOrBlank()) {
            prefs.edit {
                putString(KEY_SESSION_ROLE, ROLE_NONE)
                remove(KEY_SESSION_EMPLOYEE_ID)
            }
        }
    }

    fun performLogout(context: Context) {
        val appContext = context.applicationContext
        authPrefs(appContext).edit {
            putString(KEY_SESSION_ROLE, ROLE_NONE)
            remove(KEY_SESSION_EMPLOYEE_ID)
            remove(KEY_SESSION_LOGIN_AT)
        }
        BiometricAuthHelper.clearAllBiometricOnLogout(appContext)
        DailyReminderHelper.cancelShiftWaReminders(appContext)
        AllowanceWidgetUpdater.refreshAll(appContext)
    }
}
