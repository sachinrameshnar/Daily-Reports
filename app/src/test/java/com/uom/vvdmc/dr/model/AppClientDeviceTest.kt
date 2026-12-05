package com.uom.vvdmc.dr.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppClientDeviceTest {

    @Test
    fun getActivityStatus_classifiesNowRecentInactiveAndSignedOut() {
        val now = 1_700_000_000_000L

        val signedOut = AppClientDevice(
            uid = "u1",
            role = "EMPLOYEE",
            flavor = "employee",
            isLoggedIn = false,
            lastActiveAt = now - 1_000L
        )
        assertEquals(DeviceActivityStatus.SIGNED_OUT, AppClientStatusHelper.getActivityStatus(signedOut, now))
        assertFalse(AppClientStatusHelper.isDeviceActive(signedOut, now))

        val activeNow = AppClientDevice(
            uid = "u2",
            role = "EMPLOYEE",
            flavor = "employee",
            isLoggedIn = true,
            lastActiveAt = now - (10L * 60L * 1000L)
        )
        assertEquals(DeviceActivityStatus.ACTIVE_NOW, AppClientStatusHelper.getActivityStatus(activeNow, now))
        assertTrue(AppClientStatusHelper.isDeviceActive(activeNow, now))

        val activeRecent = AppClientDevice(
            uid = "u3",
            role = "EMPLOYEE",
            flavor = "employee",
            isLoggedIn = true,
            lastActiveAt = now - (2L * 24L * 60L * 60L * 1000L)
        )
        assertEquals(DeviceActivityStatus.ACTIVE_RECENT, AppClientStatusHelper.getActivityStatus(activeRecent, now))
        assertTrue(AppClientStatusHelper.isDeviceActive(activeRecent, now))

        val inactive = AppClientDevice(
            uid = "u4",
            role = "EMPLOYEE",
            flavor = "employee",
            isLoggedIn = true,
            lastActiveAt = now - (5L * 24L * 60L * 60L * 1000L)
        )
        assertEquals(DeviceActivityStatus.INACTIVE, AppClientStatusHelper.getActivityStatus(inactive, now))
        assertFalse(AppClientStatusHelper.isDeviceActive(inactive, now))

        val missingTimestamp = AppClientDevice(
            uid = "u5",
            role = "EMPLOYEE",
            flavor = "employee",
            isLoggedIn = true,
            lastActiveAt = 0L
        )
        assertEquals(DeviceActivityStatus.INACTIVE, AppClientStatusHelper.getActivityStatus(missingTimestamp, now))
        assertFalse(AppClientStatusHelper.isDeviceActive(missingTimestamp, now))
    }

    @Test
    fun isDeviceOutdated_comparesVersionsSafely() {
        assertTrue(AppClientStatusHelper.isDeviceOutdated("1.0.1", "1.0.2"))
        assertTrue(AppClientStatusHelper.isDeviceOutdated("v1.0.0", "1.0.2"))
        assertFalse(AppClientStatusHelper.isDeviceOutdated("1.0.2", "1.0.2"))
        assertFalse(AppClientStatusHelper.isDeviceOutdated("1.0.3", "1.0.2"))
        assertFalse(AppClientStatusHelper.isDeviceOutdated("", "1.0.2"))
        assertFalse(AppClientStatusHelper.isDeviceOutdated("1.0.2", ""))
    }

    @Test
    fun resolveLatestKnownVersion_picksHighestSemver() {
        assertEquals(
            "1.2.0",
            AppClientStatusHelper.resolveLatestKnownVersion(
                currentAdminVersion = "1.0.2",
                pushedVersion = "1.1.0",
                githubLatestVersion = "1.2.0"
            )
        )
        assertEquals(
            "1.0.5",
            AppClientStatusHelper.resolveLatestKnownVersion(
                currentAdminVersion = "1.0.5",
                pushedVersion = "1.0.3",
                githubLatestVersion = null
            )
        )
    }

    @Test
    fun findUnregisteredStaff_excludesLoggedInAndInactiveStaff() {
        val staff = listOf(
            StaffMember(id = "emp1", fullName = "Alice", isActive = true),
            StaffMember(id = "emp2", fullName = "Bob", isActive = true),
            StaffMember(id = "emp3", fullName = "Charlie", isActive = false),
            StaffMember(id = "emp4", fullName = "Zara", isActive = true)
        )
        val devices = listOf(
            AppClientDevice(uid = "d1", role = "EMPLOYEE", flavor = "employee", employeeId = "emp1", isLoggedIn = true),
            AppClientDevice(uid = "d2", role = "EMPLOYEE", flavor = "employee", employeeId = "emp2", isLoggedIn = false)
        )

        val missing = AppClientStatusHelper.findUnregisteredStaff(staff, devices)
        assertEquals(listOf("emp2", "emp4"), missing.map { it.id })
    }

    @Test
    fun formatRelativeTime_formatsRangesCorrectly() {
        val now = 1_700_000_000_000L
        assertEquals("Unknown", AppClientStatusHelper.formatRelativeTime(0L, now))
        assertEquals("Just now", AppClientStatusHelper.formatRelativeTime(now - 30_000L, now))
        assertEquals("12 min ago", AppClientStatusHelper.formatRelativeTime(now - 12L * 60_000L, now))
        assertEquals("3 hr ago", AppClientStatusHelper.formatRelativeTime(now - 3L * 3_600_000L, now))
        assertEquals("Yesterday", AppClientStatusHelper.formatRelativeTime(now - 24L * 3_600_000L, now))
        assertEquals("4 days ago", AppClientStatusHelper.formatRelativeTime(now - 4L * 86_400_000L, now))
    }
}
