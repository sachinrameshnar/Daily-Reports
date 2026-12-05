package com.uom.vvdmc.dr.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FirebaseUsageTrackerTest {

    @Test
    fun estimateValueSizeBytes_handlesPrimitivesCollectionsAndMaps() {
        assertEquals(1L, FirebaseUsageTracker.estimateValueSizeBytes(null))
        assertEquals(1L, FirebaseUsageTracker.estimateValueSizeBytes(true))
        assertEquals(8L, FirebaseUsageTracker.estimateValueSizeBytes(42L))
        assertEquals(6L, FirebaseUsageTracker.estimateValueSizeBytes("hello"))
        assertEquals(12L, FirebaseUsageTracker.estimateValueSizeBytes(listOf("abc", 10L)))

        val nested = mapOf("k" to "v")
        // key ("k" = 1 + 1) + value ("v" = 1 + 1) = 4
        assertEquals(4L, FirebaseUsageTracker.estimateValueSizeBytes(nested))
    }

    @Test
    fun estimateDocumentSizeBytes_includesCollectionDocIdAndOverhead() {
        val data = mapOf(
            "name" to "Sachin",
            "count" to 3
        )
        val bytes = FirebaseUsageTracker.estimateDocumentSizeBytes("reports", "2026-12-04", data)
        // collection(7) + docId(10) + 16 + 32 = 65 + fields("name"(5)+"Sachin"(7)=12 + "count"(6)+8=14) = 91
        assertEquals(91L, bytes)
    }

    @Test
    fun formatByteSize_formatsUnitsCleanly() {
        assertEquals("0 B", FirebaseUsageTracker.formatByteSize(-50L))
        assertEquals("512 B", FirebaseUsageTracker.formatByteSize(512L))
        assertEquals("2.0 KB", FirebaseUsageTracker.formatByteSize(2048L))
        assertEquals("1.50 MB", FirebaseUsageTracker.formatByteSize((1.5 * 1024 * 1024).toLong()))
        assertEquals("1.00 GB", FirebaseUsageTracker.formatByteSize(FirebaseQuotaLimits.STORAGE_LIMIT_BYTES))
    }

    @Test
    fun buildSummary_aggregatesTodayMonthAndRecentSevenDays() {
        val today = LocalDate.of(2026, 12, 10)
        val records = linkedMapOf(
            "2026-11-29" to DailyFirebaseUsageRecord("2026-11-29", 999L, 50L, 5L, 1000L, 500L),
            "2026-12-01" to DailyFirebaseUsageRecord("2026-12-01", 100L, 10L, 1L, 200L, 100L),
            "2026-12-02" to DailyFirebaseUsageRecord("2026-12-02", 200L, 20L, 2L, 300L, 150L),
            "2026-12-03" to DailyFirebaseUsageRecord("2026-12-03", 50L, 5L, 0L, 100L, 50L),
            "2026-12-04" to DailyFirebaseUsageRecord("2026-12-04", 60L, 6L, 0L, 120L, 60L),
            "2026-12-05" to DailyFirebaseUsageRecord("2026-12-05", 70L, 7L, 0L, 140L, 70L),
            "2026-12-06" to DailyFirebaseUsageRecord("2026-12-06", 80L, 8L, 0L, 160L, 80L),
            "2026-12-07" to DailyFirebaseUsageRecord("2026-12-07", 90L, 9L, 0L, 180L, 90L),
            "2026-12-10" to DailyFirebaseUsageRecord("2026-12-10", 300L, 30L, 3L, 500L, 250L)
        )

        val summary = FirebaseUsageTracker.buildSummary(records, today)

        assertEquals("2026-12-10", summary.todayDate)
        assertEquals(300L, summary.todayReads)
        assertEquals(30L, summary.todayWrites)
        assertEquals(3L, summary.todayDeletes)
        assertEquals(500L, summary.todayBytesIn)
        assertEquals(250L, summary.todayBytesOut)

        // Month excludes 2026-11-29
        assertEquals(950L, summary.monthReads)
        assertEquals(95L, summary.monthWrites)
        assertEquals(6L, summary.monthDeletes)
        assertEquals(1700L, summary.monthBytesIn)
        assertEquals(850L, summary.monthBytesOut)

        assertEquals(7, summary.recentDays.size)
        assertEquals("2026-12-10", summary.recentDays.first().dateKey)
        assertTrue(summary.recentDays.none { it.dateKey == "2026-11-29" })
    }
}
