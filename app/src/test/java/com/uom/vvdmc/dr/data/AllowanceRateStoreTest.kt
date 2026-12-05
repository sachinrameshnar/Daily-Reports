package com.uom.vvdmc.dr.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AllowanceRateStoreTest {

    @Test
    fun normalizeDateKey_handlesDevanagariSeparatorsAndPadding() {
        assertEquals("05-04-2026", AllowanceRateStore.normalizeDateKey("५/४/२०२६"))
        assertEquals("15-11-2026", AllowanceRateStore.normalizeDateKey(" 15.11.2026 "))
        assertEquals("01-01-2026", AllowanceRateStore.normalizeDateKey("1-1-2026"))
    }

    @Test
    fun normalizeEmployeeName_collapsesExtraWhitespace() {
        assertEquals("श्री. सचिन रमेश नर", AllowanceRateStore.normalizeEmployeeName("  श्री.  सचिन   रमेश  नर "))
        assertEquals("", AllowanceRateStore.normalizeEmployeeName("   "))
        assertEquals("", AllowanceRateStore.normalizeEmployeeName(null))
    }

    @Test
    fun sortableDateKey_ordersChronologically() {
        val older = AllowanceRateStore.sortableDateKey("28-02-2026")
        val newer = AllowanceRateStore.sortableDateKey("01-03-2026")
        assertEquals(true, newer > older)
    }

    @Test
    fun resolveRates_prioritizesEmployeeSpecificOverrideThenAllEmployeesThenDefault() {
        val overridesByDate = mapOf(
            "15-08-2026" to listOf(
                DateRateOverride(
                    date = "15-08-2026",
                    employeeName = "",
                    otRate = 120.0,
                    foodRate = 150.0,
                    note = "All Staff Holiday"
                ),
                DateRateOverride(
                    date = "15-08-2026",
                    employeeName = "श्री. सचिन रमेश नर",
                    otRate = 800.0,
                    foodRate = null,
                    note = "Special Duty"
                )
            ),
            "16-08-2026" to listOf(
                DateRateOverride(
                    date = "16-08-2026",
                    employeeName = "श्री. राजेंद्र दत्ताराम बावकर",
                    otRate = null,
                    foodRate = 250.0,
                    note = "Extra Food"
                )
            )
        )

        // Specific employee on 15-08-2026 gets own OT rate, falls back to All-Employees Food rate
        assertEquals(
            800.0,
            AllowanceRateStore.resolveOtRate("१५/८/२०२६", "श्री. सचिन रमेश नर", 500.0, overridesByDate),
            0.001
        )
        assertEquals(
            150.0,
            AllowanceRateStore.resolveFoodRate("15-08-2026", "श्री. सचिन रमेश नर", 100.0, overridesByDate),
            0.001
        )

        // Other employee on 15-08-2026 gets All-Employees rate
        assertEquals(
            120.0,
            AllowanceRateStore.resolveOtRate("15-08-2026", "श्री. समीर अनाजी घाडी", 500.0, overridesByDate),
            0.001
        )
        assertEquals(
            150.0,
            AllowanceRateStore.resolveFoodRate("15-08-2026", "श्री. समीर अनाजी घाडी", 100.0, overridesByDate),
            0.001
        )

        // Specific employee on 16-08-2026 gets own Food rate, falls back to Default OT rate; others get Default
        assertEquals(
            500.0,
            AllowanceRateStore.resolveOtRate("16-08-2026", "श्री. राजेंद्र दत्ताराम बावकर", 500.0, overridesByDate),
            0.001
        )
        assertEquals(
            250.0,
            AllowanceRateStore.resolveFoodRate("16-08-2026", "श्री. राजेंद्र दत्ताराम बावकर", 100.0, overridesByDate),
            0.001
        )
        assertEquals(
            100.0,
            AllowanceRateStore.resolveFoodRate("16-08-2026", "श्री. सचिन रमेश नर", 100.0, overridesByDate),
            0.001
        )
    }

    @Test
    fun resolveRates_matchesMultipleSpecificEmployeesOnSameDate() {
        val overridesByDate = mapOf(
            "20-08-2026" to listOf(
                DateRateOverride("20-08-2026", "श्री. सचिन रमेश नर", 750.0, 150.0, "Emp 1"),
                DateRateOverride("20-08-2026", "श्री. समीर अनाजी घाडी", 650.0, 130.0, "Emp 2")
            )
        )

        assertEquals(750.0, AllowanceRateStore.resolveOtRate("20-08-2026", "सचिन रमेश नर", 500.0, overridesByDate), 0.001)
        assertEquals(150.0, AllowanceRateStore.resolveFoodRate("20-08-2026", "सचिन रमेश नर", 100.0, overridesByDate), 0.001)

        assertEquals(650.0, AllowanceRateStore.resolveOtRate("20-08-2026", "श्री. समीर अनाजी घाडी", 500.0, overridesByDate), 0.001)
        assertEquals(130.0, AllowanceRateStore.resolveFoodRate("20-08-2026", "श्री. समीर अनाजी घाडी", 100.0, overridesByDate), 0.001)

        assertEquals(500.0, AllowanceRateStore.resolveOtRate("20-08-2026", "श्री. राजेंद्र दत्ताराम बावकर", 500.0, overridesByDate), 0.001)
    }
}
