package dev.tripmory.feature.trips

import dev.tripmory.core.domain.scan.ScanRangeSelection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

internal fun formatScanDate(date: LocalDate): String =
    "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

internal fun formatScanDateRange(startDate: LocalDate, endDateInclusive: LocalDate): String =
    if (startDate == endDateInclusive) {
        formatScanDate(startDate)
    } else {
        "${formatScanDate(startDate)} – ${formatScanDate(endDateInclusive)}"
    }

/** Inclusive start/end local dates for a selection, relative to [today]. */
internal fun ScanRangeSelection.dates(today: LocalDate): Pair<LocalDate, LocalDate> = when (this) {
    is ScanRangeSelection.Preset -> today.minusMonths(preset.months.toLong()) to today
    is ScanRangeSelection.Custom -> startDate to endDateInclusive
}

// Material3 date pickers represent calendar dates as UTC midnight; these helpers
// convert between those UTC millis and plain LocalDate values without ever
// shifting the calendar day through the device time zone.
internal fun LocalDate.toUtcEpochMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun Long.toUtcLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
