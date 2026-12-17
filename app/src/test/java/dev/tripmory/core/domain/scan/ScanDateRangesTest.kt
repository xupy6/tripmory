package dev.tripmory.core.domain.scan

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanDateRangesTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = Instant.parse("2026-12-17T10:00:00Z") // 18:00 local

    @Test
    fun threeMonthPresetUsesWholeLocalCalendarDays() {
        val range = ScanDateRanges.rangeFor(ScanRangePreset.THREE_MONTHS, now, zone)

        assertEquals(startOfDay(2026, 9, 17), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 12, 18), range.endExclusiveMs)
    }

    @Test
    fun oneMonthPresetEndsAfterToday() {
        val range = ScanDateRanges.rangeFor(ScanRangePreset.ONE_MONTH, now, zone)

        assertEquals(startOfDay(2026, 11, 17), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 12, 18), range.endExclusiveMs)
    }

    @Test
    fun sixMonthPresetUsesHalfOpenInterval() {
        val range = ScanDateRanges.rangeFor(ScanRangePreset.SIX_MONTHS, now, zone)

        assertEquals(startOfDay(2026, 6, 17), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 12, 18), range.endExclusiveMs)
    }

    private fun startOfDay(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()
}
