package com.uom.vvdmc.dr.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicHolidayLeaveStoreTest {

    @Test
    fun normalizeAndValidateDate_handlesDevanagariAndLeapYears() {
        assertEquals("26-01-2026", PublicHolidayLeaveStore.normalizeDate("२६/१/२०२६"))
        assertEquals("15-08-2026", PublicHolidayLeaveStore.normalizeDate(" 15.8.2026 "))
        assertTrue(PublicHolidayLeaveStore.isValidDate("29-02-2024"))
        assertFalse(PublicHolidayLeaveStore.isValidDate("29-02-2026"))
        assertFalse(PublicHolidayLeaveStore.isValidDate("31-04-2026"))
    }

    @Test
    fun dayCalculation_returnsAccurateEnglishAndMarathiDays() {
        // 26-01-2026 is Monday, 15-08-2026 is Saturday
        assertEquals("Monday", PublicHolidayLeaveStore.getEnglishDayName("26-01-2026"))
        assertEquals("सोमवार", PublicHolidayLeaveStore.getMarathiDayName("26-01-2026"))
        assertEquals("Monday (सोमवार)", PublicHolidayLeaveStore.formatCombinedDayName("26-01-2026"))

        assertEquals("Saturday", PublicHolidayLeaveStore.getEnglishDayName("15-08-2026"))
        assertEquals("शनिवार", PublicHolidayLeaveStore.getMarathiDayName("15-08-2026"))
        assertEquals("", PublicHolidayLeaveStore.formatCombinedDayName("invalid-date"))
    }

    @Test
    fun yearFormatting_generatesCalendarAndAcademicKeys() {
        assertEquals("2026", PublicHolidayLeaveStore.formatCalendarYearKey(2026))
        assertEquals("2026-27", PublicHolidayLeaveStore.formatAcademicYearKey(2026))
        assertEquals("2099-00", PublicHolidayLeaveStore.formatAcademicYearKey(2099))
        assertEquals(YearPeriodType.CALENDAR, PublicHolidayLeaveStore.detectYearType("2026"))
        assertEquals(YearPeriodType.ACADEMIC, PublicHolidayLeaveStore.detectYearType("2026-27"))
    }

    @Test
    fun buildSpecialLeaveSlots_alwaysReturnsTenSlotsAndCountsRemainingAccurately() {
        val slots = PublicHolidayLeaveStore.buildSpecialLeaveSlots(
            mapOf(
                1 to "10-02-2026",
                3 to "18-04-2026",
                7 to "09-07-2026",
                10 to "20-11-2026"
            )
        )

        assertEquals(10, slots.size)
        assertEquals("Special Leave 01", slots[0].label)
        assertEquals("Special Leave 10", slots[9].label)

        val availed = slots.count { it.isAvailed }
        val remaining = PublicHolidayLeaveStore.TOTAL_SPECIAL_LEAVES_PER_YEAR - availed
        assertEquals(4, availed)
        assertEquals(6, remaining)
        assertEquals("Tuesday", slots[0].dayEnglish)
        assertEquals("मंगळवार", slots[0].dayMarathi)
        assertFalse(slots[1].isAvailed)
    }

    @Test
    fun validateSpecialLeaveDateEntry_blocksDuplicatesAndAllowsEditingSameSlot() {
        val existingSpecial = mapOf(
            1 to "10-02-2026",
            2 to "15-03-2026"
        )
        val existingPhAvailed = listOf("28-01-2026", "18-08-2026")

        // Editing slot 1 with its own current date is allowed
        assertTrue(
            PublicHolidayLeaveStore.validateSpecialLeaveDateEntry(
                candidateDate = "10-02-2026",
                targetSlot = 1,
                existingSpecialDatesBySlot = existingSpecial,
                existingPhAvailedDates = existingPhAvailed
            ).isSuccess
        )

        // Assigning slot 1's date to slot 3 must fail
        val dupSpecial = PublicHolidayLeaveStore.validateSpecialLeaveDateEntry(
            candidateDate = "१०/२/२०२६",
            targetSlot = 3,
            existingSpecialDatesBySlot = existingSpecial,
            existingPhAvailedDates = existingPhAvailed
        )
        assertTrue(dupSpecial.isFailure)
        assertTrue(dupSpecial.exceptionOrNull()?.message?.contains("Special Leave 01") == true)

        // Assigning a Public Holiday availed date to slot 3 must fail
        val dupPh = PublicHolidayLeaveStore.validateSpecialLeaveDateEntry(
            candidateDate = "28-01-2026",
            targetSlot = 3,
            existingSpecialDatesBySlot = existingSpecial,
            existingPhAvailedDates = existingPhAvailed
        )
        assertTrue(dupPh.isFailure)
        assertTrue(dupPh.exceptionOrNull()?.message?.contains("Public Holiday") == true)

        // Distinct valid date succeeds
        assertTrue(
            PublicHolidayLeaveStore.validateSpecialLeaveDateEntry(
                candidateDate = "05-05-2026",
                targetSlot = 3,
                existingSpecialDatesBySlot = existingSpecial,
                existingPhAvailedDates = existingPhAvailed
            ).isSuccess
        )
    }
}
