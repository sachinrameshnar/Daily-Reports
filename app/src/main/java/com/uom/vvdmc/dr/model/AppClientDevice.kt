package com.uom.vvdmc.dr.model

import com.uom.vvdmc.dr.update.AppUpdateManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppClientDevice(
    val uid: String,
    val role: String,
    val flavor: String,
    val employeeId: String = "",
    val employeeName: String = "",
    val appVersionName: String = "",
    val appVersionCode: Long = 0L,
    val deviceModel: String = "",
    val androidVersion: String = "",
    val isLoggedIn: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val batteryUnrestricted: Boolean = false,
    val lastActiveAt: Long = 0L,
    val updatedAt: Long = 0L,
    val forceLogoutAt: Long = 0L
)

enum class DeviceActivityStatus {
    ACTIVE_NOW,
    ACTIVE_RECENT,
    INACTIVE,
    SIGNED_OUT
}

object AppClientStatusHelper {
    const val ACTIVE_NOW_WINDOW_MS: Long = 15L * 60L * 1000L
    const val ACTIVE_WINDOW_MS: Long = 3L * 24L * 60L * 60L * 1000L

    fun getActivityStatus(
        device: AppClientDevice,
        nowMs: Long = System.currentTimeMillis()
    ): DeviceActivityStatus {
        if (!device.isLoggedIn) return DeviceActivityStatus.SIGNED_OUT
        if (device.lastActiveAt <= 0L) return DeviceActivityStatus.INACTIVE
        val elapsed = (nowMs - device.lastActiveAt).coerceAtLeast(0L)
        return when {
            elapsed <= ACTIVE_NOW_WINDOW_MS -> DeviceActivityStatus.ACTIVE_NOW
            elapsed <= ACTIVE_WINDOW_MS -> DeviceActivityStatus.ACTIVE_RECENT
            else -> DeviceActivityStatus.INACTIVE
        }
    }

    fun isDeviceActive(
        device: AppClientDevice,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val status = getActivityStatus(device, nowMs)
        return status == DeviceActivityStatus.ACTIVE_NOW || status == DeviceActivityStatus.ACTIVE_RECENT
    }

    fun isDeviceOutdated(
        deviceVersion: String,
        latestVersion: String
    ): Boolean {
        val dev = deviceVersion.trim()
        val latest = latestVersion.trim()
        if (dev.isBlank() || latest.isBlank()) return false
        return AppUpdateManager.isNewerVersion(latest, dev)
    }

    fun resolveLatestKnownVersion(
        currentAdminVersion: String,
        pushedVersion: String?,
        githubLatestVersion: String?
    ): String {
        val candidates = listOfNotNull(
            currentAdminVersion.trim().takeIf { it.isNotBlank() },
            pushedVersion?.trim()?.takeIf { it.isNotBlank() },
            githubLatestVersion?.trim()?.takeIf { it.isNotBlank() }
        )
        if (candidates.isEmpty()) return ""
        return candidates.reduce { best, candidate ->
            if (AppUpdateManager.isNewerVersion(candidate, best)) candidate else best
        }
    }

    fun findUnregisteredStaff(
        staffMembers: List<StaffMember>,
        devices: List<AppClientDevice>
    ): List<StaffMember> {
        val registeredEmpIds = devices
            .filter { it.isLoggedIn }
            .map { it.employeeId.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        return staffMembers
            .filter { it.isActive && it.id.trim() !in registeredEmpIds }
            .sortedBy { it.fullName.lowercase(Locale.ENGLISH) }
    }

    fun formatRelativeTime(
        timestampMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        if (timestampMs <= 0L) return "Unknown"
        val diff = (nowMs - timestampMs).coerceAtLeast(0L)
        val minutes = diff / (60L * 1000L)
        val hours = diff / (60L * 60L * 1000L)
        val days = diff / (24L * 60L * 60L * 1000L)
        return when {
            minutes < 2L -> "Just now"
            minutes < 60L -> "$minutes min ago"
            hours < 24L -> "$hours hr ago"
            days == 1L -> "Yesterday"
            days < 7L -> "$days days ago"
            else -> try {
                SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(timestampMs))
            } catch (_: Exception) {
                "$days days ago"
            }
        }
    }
}
