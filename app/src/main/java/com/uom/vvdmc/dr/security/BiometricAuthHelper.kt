package com.uom.vvdmc.dr.security

import android.content.Context
import android.content.SharedPreferences
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity

object BiometricAuthHelper {
    private const val PREFS_BIOMETRIC = "biometric_prefs"
    private const val KEY_ADMIN_BIOMETRIC_ENABLED = "admin_biometric_enabled"
    private const val KEY_EMP_BIOMETRIC_PREFIX = "emp_biometric_enabled_"

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_BIOMETRIC, Context.MODE_PRIVATE)
    }

    fun isBiometricHardwareAvailable(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context.applicationContext)
        val canAuth = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        return canAuth == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun isAdminBiometricEnabled(context: Context): Boolean {
        return isBiometricHardwareAvailable(context) &&
            prefs(context).getBoolean(KEY_ADMIN_BIOMETRIC_ENABLED, false)
    }

    fun setAdminBiometricEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit {
            putBoolean(KEY_ADMIN_BIOMETRIC_ENABLED, enabled)
        }
    }

    fun isEmployeeBiometricEnabled(context: Context, employeeId: String): Boolean {
        if (employeeId.isBlank()) return false
        return isBiometricHardwareAvailable(context) &&
            prefs(context).getBoolean(KEY_EMP_BIOMETRIC_PREFIX + employeeId.trim(), false)
    }

    fun setEmployeeBiometricEnabled(context: Context, employeeId: String, enabled: Boolean) {
        if (employeeId.isBlank()) return
        prefs(context).edit {
            putBoolean(KEY_EMP_BIOMETRIC_PREFIX + employeeId.trim(), enabled)
        }
    }

    fun clearAllBiometricOnLogout(context: Context) {
        val p = prefs(context)
        p.edit {
            remove(KEY_ADMIN_BIOMETRIC_ENABLED)
            p.all.keys.filter { it.startsWith(KEY_EMP_BIOMETRIC_PREFIX) }.forEach { remove(it) }
        }
    }

    fun isCurrentSessionBiometricEnabled(context: Context): Boolean {
        val appContext = context.applicationContext
        val role = RoleAccessController.getEffectiveSessionRole(appContext)
        return when (role) {
            RoleAccessController.ROLE_ADMIN -> isAdminBiometricEnabled(appContext)
            RoleAccessController.ROLE_EMPLOYEE -> {
                val empId = RoleAccessController.currentEmployeeId(appContext).orEmpty()
                isEmployeeBiometricEnabled(appContext, empId)
            }
            else -> false
        }
    }

    fun promptBiometricAuth(
        activity: FragmentActivity,
        title: String = "Daily Reports Unlock 🔓",
        subtitle: String = "प्रवेशासाठी फिंगरप्रिंट / फेस लॉक वापरा",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("बायोमेट्रिक जुळले नाही. पुन्हा प्रयत्न करा.")
                }
            }
        )

        biometricPrompt.authenticate(promptInfo)
    }
}
