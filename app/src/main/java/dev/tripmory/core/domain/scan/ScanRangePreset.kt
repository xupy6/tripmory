package dev.tripmory.core.domain.scan

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Preset scan windows shown in the scan UI. The custom range has no preset and
 * is represented by [ScanRangeSelection.Custom].
 */
enum class ScanRangePreset(val months: Int) {
    ONE_MONTH(1),
    THREE_MONTHS(3),
    SIX_MONTHS(6),
    ONE_YEAR(12),
}

/**
 * The scan window the user picked: either a preset or explicit inclusive
 * calendar dates (start day through end day, both whole local days).
 */
sealed interface ScanRangeSelection {
    data class Preset(val preset: ScanRangePreset) : ScanRangeSelection

    data class Custom(
        val startDate: LocalDate,
        val endDateInclusive: LocalDate,
    ) : ScanRangeSelection
}

object ScanDateRanges {
    /**
     * Whole local calendar days: from the start of the day [preset] months ago
     * through the end of today in [zoneId].
     */
    fun rangeFor(preset: ScanRangePreset, now: Instant, zoneId: ZoneId): ScanDateRange {
        val today = now.atZone(zoneId).toLocalDate()
        return rangeFor(ScanRangeSelection.Preset(preset), today, zoneId)
    }

    /**
     * Resolves the selected preset or custom range into a half-open scan
     * interval. Presets end after today; custom ranges include the whole end
     * date.
     */
    fun rangeFor(selection: ScanRangeSelection, now: Instant, zoneId: ZoneId): ScanDateRange =
        rangeFor(selection, now.atZone(zoneId).toLocalDate(), zoneId)

    /**
     * Whole local calendar days: the start date is inclusive and the end date is
     * inclusive too, so the returned interval ends at the start of the day after
     * [endDateInclusive] in [zoneId].
     */
    fun customRange(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
        zoneId: ZoneId,
    ): ScanDateRange = dayRange(startDate, endDateInclusive, zoneId)

    private fun rangeFor(selection: ScanRangeSelection, today: LocalDate, zoneId: ZoneId): ScanDateRange {
        val (startDate, endDateInclusive) = when (selection) {
            is ScanRangeSelection.Preset -> today.minusMonths(selection.preset.months.toLong()) to today
            is ScanRangeSelection.Custom -> selection.startDate to selection.endDateInclusive
        }
        return dayRange(startDate, endDateInclusive, zoneId)
    }

    private fun dayRange(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
        zoneId: ZoneId,
    ): ScanDateRange {
        require(!endDateInclusive.isBefore(startDate)) {
            "Scan range end date must not be before start date"
        }
        val start = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = endDateInclusive.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return ScanDateRange(
            startInclusiveMs = start,
            endExclusiveMs = end,
        )
    }
}
