package com.uom.vvdmc.dr.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmployeeNameMapperTest {

    @Test
    fun toEnglishDisplayName_mapsKnownMarathiNamesAndPreservesSuffixes() {
        assertEquals(
            "Mr. Sachin Ramesh Nar",
            EmployeeNameMapper.toEnglishDisplayName("श्री. सचिन रमेश नर")
        )
        assertEquals(
            "Mr. Rajendra Dattaram Bavkar",
            EmployeeNameMapper.toEnglishDisplayName("श्री. राजेंद्र दत्ताराम बावकर")
        )
        assertEquals(
            "Mr. Sameer Anaji Ghadi",
            EmployeeNameMapper.toEnglishDisplayName("श्री. समीर अनाजी घाडी")
        )
        assertEquals(
            "Mr. Sachin Ramesh Nar (OT)",
            EmployeeNameMapper.toEnglishDisplayName("श्री. सचिन रमेश नर (OT)")
        )
        assertEquals(
            "Mr. Rajendra Dattaram Bavkar (OFF OT)",
            EmployeeNameMapper.toEnglishDisplayName("श्री. राजेंद्र दत्ताराम बावकर (OFF OT)")
        )
        assertEquals(
            "Mr. Sameer Anaji Ghadi (OFF)",
            EmployeeNameMapper.toEnglishDisplayName("श्री. समीर अनाजी घाडी (OFF)")
        )
        assertEquals(
            "Mr. Sachin Ramesh Nar Weekly OFF",
            EmployeeNameMapper.toEnglishDisplayName("श्री. सचिन रमेश नर Weekly OFF")
        )
        assertEquals(
            "अतिरिक्त काम",
            EmployeeNameMapper.toEnglishDisplayName("अतिरिक्त काम")
        )
    }

    @Test
    fun toMarathiPdfName_mapsKnownEnglishNamesAndPreservesSuffixes() {
        assertEquals(
            "श्री. सचिन रमेश नर",
            EmployeeNameMapper.toMarathiPdfName("Mr. Sachin Ramesh Nar")
        )
        assertEquals(
            "श्री. राजेंद्र दत्ताराम बावकर",
            EmployeeNameMapper.toMarathiPdfName("Mr. Rajendra Dattaram Bavkar")
        )
        assertEquals(
            "श्री. समीर अनाजी घाडी",
            EmployeeNameMapper.toMarathiPdfName("Mr. Sameer Anaji Ghadi")
        )
        assertEquals(
            "श्री. सचिन रमेश नर (OT)",
            EmployeeNameMapper.toMarathiPdfName("Mr. Sachin Ramesh Nar (OT)")
        )
        assertEquals(
            "श्री. राजेंद्र दत्ताराम बावकर (OFF OT)",
            EmployeeNameMapper.toMarathiPdfName("mr rajendra dattaram bavkar (OFF OT)")
        )
        assertEquals(
            "श्री. समीर अनाजी घाडी Weekly OFF",
            EmployeeNameMapper.toMarathiPdfName("Mr. Sameer Anaji Ghadi Weekly OFF")
        )
    }

    @Test
    fun replaceNamesToMarathiInText_replacesEnglishNamesInsideFreeText() {
        val input = "Note: Mr. Sachin Ramesh Nar replaced Mr. Sameer Anaji Ghadi (OT)"
        val expected = "Note: श्री. सचिन रमेश नर replaced श्री. समीर अनाजी घाडी (OT)"
        assertEquals(expected, EmployeeNameMapper.replaceNamesToMarathiInText(input))
    }

    @Test
    fun matchesSamePerson_and_matchesRawEntry_workCrossScript() {
        assertTrue(
            EmployeeNameMapper.matchesSamePerson(
                "Mr. Sachin Ramesh Nar",
                "श्री. सचिन रमेश नर"
            )
        )
        assertTrue(
            EmployeeNameMapper.matchesSamePerson(
                "श्री. राजेंद्र दत्ताराम बावकर (OFF OT)",
                "Mr. Rajendra Dattaram Bavkar"
            )
        )
        assertTrue(
            EmployeeNameMapper.matchesRawEntry(
                "श्री. समीर अनाजी घाडी (OT)",
                "Mr. Sameer Anaji Ghadi"
            )
        )
        assertTrue(
            EmployeeNameMapper.matchesRawEntry(
                "Mr. Sameer Anaji Ghadi (OFF OT)",
                "श्री. समीर अनाजी घाडी"
            )
        )
        assertFalse(
            EmployeeNameMapper.matchesSamePerson(
                "Mr. Sachin Ramesh Nar",
                "Mr. Sameer Anaji Ghadi"
            )
        )
    }
}
