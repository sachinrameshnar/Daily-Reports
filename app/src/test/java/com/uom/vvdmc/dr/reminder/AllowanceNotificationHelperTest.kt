package com.uom.vvdmc.dr.reminder

import com.uom.vvdmc.dr.data.EmployeeNameMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowanceNotificationHelperTest {

    @Test
    fun alertToken_distinguishesRePaidAllowancesByTimestamp() {
        val key = "emp_month_ot_12-2026_Mr. Sachin Ramesh Nar"
        val firstToken = AllowanceNotificationHelper.alertToken(key, 1700000000000L)
        val secondToken = AllowanceNotificationHelper.alertToken(key, 1700000050000L)

        assertEquals("$key|1700000000000", firstToken)
        assertNotEquals(firstToken, secondToken)
    }

    @Test
    fun employeeNameMatching_matchesMarathiAndEnglishAlertNames() {
        assertTrue(
            EmployeeNameMapper.matchesSamePerson(
                "श्री. सचिन रमेश नर",
                "Mr. Sachin Ramesh Nar"
            )
        )
        assertTrue(
            EmployeeNameMapper.matchesSamePerson(
                "Mr. Sameer Anaji Ghadi",
                "श्री. समीर अनाजी घाडी"
            )
        )
    }
}
