package com.uom.vvdmc.dr.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoleAccessControllerTest {

    @Test
    fun resolveEffectiveRole_blocksAdminWhenAdminFlavorDisabled() {
        assertEquals(
            RoleAccessController.ROLE_NONE,
            RoleAccessController.resolveEffectiveRole(RoleAccessController.ROLE_ADMIN, allowAdminFlavor = false)
        )
        assertEquals(
            RoleAccessController.ROLE_EMPLOYEE,
            RoleAccessController.resolveEffectiveRole(RoleAccessController.ROLE_EMPLOYEE, allowAdminFlavor = false)
        )
        assertEquals(
            RoleAccessController.ROLE_NONE,
            RoleAccessController.resolveEffectiveRole(null, allowAdminFlavor = false)
        )
    }

    @Test
    fun resolveEffectiveRole_allowsAdminAndEmployeeInAdminFlavor() {
        assertEquals(
            RoleAccessController.ROLE_ADMIN,
            RoleAccessController.resolveEffectiveRole(RoleAccessController.ROLE_ADMIN, allowAdminFlavor = true)
        )
        assertEquals(
            RoleAccessController.ROLE_EMPLOYEE,
            RoleAccessController.resolveEffectiveRole(RoleAccessController.ROLE_EMPLOYEE, allowAdminFlavor = true)
        )
        assertEquals(
            RoleAccessController.ROLE_NONE,
            RoleAccessController.resolveEffectiveRole("UNKNOWN", allowAdminFlavor = true)
        )
    }

    @Test
    fun canExecuteAdminOperation_strictlyRequiresAdminFlavorAndRole() {
        assertTrue(
            RoleAccessController.canExecuteAdminOperation(
                effectiveRole = RoleAccessController.ROLE_ADMIN,
                allowAdminFlavor = true
            )
        )
        assertFalse(
            RoleAccessController.canExecuteAdminOperation(
                effectiveRole = RoleAccessController.ROLE_ADMIN,
                allowAdminFlavor = false
            )
        )
        assertFalse(
            RoleAccessController.canExecuteAdminOperation(
                effectiveRole = RoleAccessController.ROLE_EMPLOYEE,
                allowAdminFlavor = true
            )
        )
        assertFalse(
            RoleAccessController.canExecuteAdminOperation(
                effectiveRole = RoleAccessController.ROLE_NONE,
                allowAdminFlavor = true
            )
        )
    }

    @Test
    fun canModifyStaffRecord_enforcesSelfOnlyForEmployeeAndFullAccessForAdmin() {
        assertTrue(
            RoleAccessController.canModifyStaffRecord(
                effectiveRole = RoleAccessController.ROLE_ADMIN,
                currentEmployeeId = null,
                targetEmployeeId = "emp-1",
                allowAdminFlavor = true
            )
        )
        assertFalse(
            RoleAccessController.canModifyStaffRecord(
                effectiveRole = RoleAccessController.ROLE_ADMIN,
                currentEmployeeId = null,
                targetEmployeeId = "emp-1",
                allowAdminFlavor = false
            )
        )
        assertTrue(
            RoleAccessController.canModifyStaffRecord(
                effectiveRole = RoleAccessController.ROLE_EMPLOYEE,
                currentEmployeeId = "emp-1",
                targetEmployeeId = "emp-1",
                allowAdminFlavor = false
            )
        )
        assertFalse(
            RoleAccessController.canModifyStaffRecord(
                effectiveRole = RoleAccessController.ROLE_EMPLOYEE,
                currentEmployeeId = "emp-1",
                targetEmployeeId = "emp-2",
                allowAdminFlavor = false
            )
        )
        assertFalse(
            RoleAccessController.canModifyStaffRecord(
                effectiveRole = RoleAccessController.ROLE_EMPLOYEE,
                currentEmployeeId = null,
                targetEmployeeId = "emp-1",
                allowAdminFlavor = false
            )
        )
        assertFalse(
            RoleAccessController.canModifyStaffRecord(
                effectiveRole = RoleAccessController.ROLE_EMPLOYEE,
                currentEmployeeId = "emp-1",
                targetEmployeeId = "",
                allowAdminFlavor = false
            )
        )
    }
}
