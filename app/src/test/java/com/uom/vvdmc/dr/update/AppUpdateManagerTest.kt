package com.uom.vvdmc.dr.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    private val bothFlavorAssets = listOf(
        ApkAssetInfo(
            downloadUrl = "https://github.com/org/repo/releases/download/v2.5/Daily-Reports-admin.apk",
            name = "Daily-Reports-admin.apk",
            sizeBytes = 8_600_000L
        ),
        ApkAssetInfo(
            downloadUrl = "https://github.com/org/repo/releases/download/v2.5/Daily-Reports-employee.apk",
            name = "Daily-Reports-employee.apk",
            sizeBytes = 8_300_000L
        )
    )

    @Test
    fun selectApkAsset_picksMatchingFlavorWhenBothUploadedTogether() {
        val adminPicked = AppUpdateManager.selectApkAsset(bothFlavorAssets, AppUpdateManager.FLAVOR_ADMIN)
        val empPicked = AppUpdateManager.selectApkAsset(bothFlavorAssets, AppUpdateManager.FLAVOR_EMPLOYEE)

        assertEquals("Daily-Reports-admin.apk", adminPicked?.name)
        assertEquals("Daily-Reports-employee.apk", empPicked?.name)
    }

    @Test
    fun selectApkAsset_neverGivesAdminApkToEmployeeOrViceVersa() {
        val adminOnly = listOf(bothFlavorAssets[0])
        val empOnly = listOf(bothFlavorAssets[1])

        assertNull(AppUpdateManager.selectApkAsset(adminOnly, AppUpdateManager.FLAVOR_EMPLOYEE))
        assertNull(AppUpdateManager.selectApkAsset(empOnly, AppUpdateManager.FLAVOR_ADMIN))
    }

    @Test
    fun selectApkAsset_fallsBackToGenericApkForLegacySingleApkRelease() {
        val legacyOnly = listOf(
            ApkAssetInfo(
                downloadUrl = "https://github.com/org/repo/releases/download/v2.0/Daily-Reports.apk",
                name = "Daily-Reports.apk",
                sizeBytes = 8_000_000L
            )
        )

        assertEquals(
            "Daily-Reports.apk",
            AppUpdateManager.selectApkAsset(legacyOnly, AppUpdateManager.FLAVOR_ADMIN)?.name
        )
        assertEquals(
            "Daily-Reports.apk",
            AppUpdateManager.selectApkAsset(legacyOnly, AppUpdateManager.FLAVOR_EMPLOYEE)?.name
        )
    }

    @Test
    fun isApkAllowedForFlavor_enforcesFlavorIsolation() {
        assertFalse(
            AppUpdateManager.isApkAllowedForFlavor(
                "https://github.com/org/repo/releases/download/v2.5/Daily-Reports-admin.apk",
                AppUpdateManager.FLAVOR_EMPLOYEE
            )
        )
        assertTrue(
            AppUpdateManager.isApkAllowedForFlavor(
                "https://github.com/org/repo/releases/download/v2.5/Daily-Reports-employee.apk",
                AppUpdateManager.FLAVOR_EMPLOYEE
            )
        )
        assertFalse(
            AppUpdateManager.isApkAllowedForFlavor(
                "Daily-Reports-employee.apk",
                AppUpdateManager.FLAVOR_ADMIN
            )
        )
        assertTrue(
            AppUpdateManager.isApkAllowedForFlavor(
                "Daily-Reports-admin.apk",
                AppUpdateManager.FLAVOR_ADMIN
            )
        )
        assertTrue(
            AppUpdateManager.isApkAllowedForFlavor(
                "Daily-Reports.apk",
                AppUpdateManager.FLAVOR_EMPLOYEE
            )
        )
    }

    @Test
    fun isNewerVersion_requiresStrictlyHigherVersion() {
        assertFalse(AppUpdateManager.isNewerVersion("2.4", "2.4"))
        assertFalse(AppUpdateManager.isNewerVersion("v2.4", "2.4"))
        assertTrue(AppUpdateManager.isNewerVersion("2.5", "2.4"))
    }
}
