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

    @Test
    fun oneYearPresetUsesWholeLocalCalendarDays() {
        val range = ScanDateRanges.rangeFor(ScanRangePreset.ONE_YEAR, now, zone)

        assertEquals(startOfDay(2025, 12, 17), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 12, 18), range.endExclusiveMs)
    }

    @Test
    fun customRangeIncludesWholeEndDay() {
        val range = ScanDateRanges.customRange(
            startDate = LocalDate.of(2026, 1, 5),
            endDateInclusive = LocalDate.of(2026, 1, 7),
            zoneId = zone,
        )

        assertEquals(startOfDay(2026, 1, 5), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 1, 8), range.endExclusiveMs)
    }

    @Test
    fun customRangeOfSingleDayCoversThatDay() {
        val range = ScanDateRanges.customRange(
            startDate = LocalDate.of(2026, 3, 1),
            endDateInclusive = LocalDate.of(2026, 3, 1),
            zoneId = zone,
        )

        assertEquals(startOfDay(2026, 3, 1), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 3, 2), range.endExclusiveMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun customRangeRejectsEndBeforeStart() {
        ScanDateRanges.customRange(
            startDate = LocalDate.of(2026, 3, 2),
            endDateInclusive = LocalDate.of(2026, 3, 1),
            zoneId = zone,
        )
    }

    @Test
    fun selectionRangeForPresetMatchesPresetRange() {
        val selection = ScanRangeSelection.Preset(ScanRangePreset.ONE_YEAR)

        val range = ScanDateRanges.rangeFor(selection, now, zone)

        assertEquals(startOfDay(2025, 12, 17), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 12, 18), range.endExclusiveMs)
    }

    @Test
    fun selectionRangeForCustomUsesSelectedDates() {
        val selection = ScanRangeSelection.Custom(
            startDate = LocalDate.of(2026, 1, 5),
            endDateInclusive = LocalDate.of(2026, 1, 7),
        )

        val range = ScanDateRanges.rangeFor(selection, now, zone)

        assertEquals(startOfDay(2026, 1, 5), range.startInclusiveMs)
        assertEquals(startOfDay(2026, 1, 8), range.endExclusiveMs)
    }

    private fun startOfDay(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()
}
