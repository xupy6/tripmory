package dev.tripmory.core.domain.scan

import java.time.Instant
import java.time.ZoneId

/**
 * Preset scan windows shown in the first scan UI. A custom date picker is a
 * later slice; see GitHub issue #7.
 */
enum class ScanRangePreset(val months: Int) {
    ONE_MONTH(1),
    THREE_MONTHS(3),
    SIX_MONTHS(6),
}

object ScanDateRanges {
    /**
     * Whole local calendar days: from the start of the day [preset] months ago
     * through the end of today in [zoneId].
     */
    fun rangeFor(preset: ScanRangePreset, now: Instant, zoneId: ZoneId): ScanDateRange {
        val today = now.atZone(zoneId).toLocalDate()
        val start = today.minusMonths(preset.months.toLong()).atStartOfDay(zoneId)
        val end = today.plusDays(1).atStartOfDay(zoneId)
        return ScanDateRange(
            startInclusiveMs = start.toInstant().toEpochMilli(),
            endExclusiveMs = end.toInstant().toEpochMilli(),
        )
    }
}
