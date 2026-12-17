package dev.tripmory.core.domain.trip

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Date-range title used while a trip has no geocoded title.
 * Examples: "10.03–10.05" and, across years, "2025.12.30–2026.01.02".
 */
object TripTitleFormatter {
    private val monthDay: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM.dd", Locale.ROOT)
    private val yearMonthDay: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.ROOT)

    fun resolvedTitle(city: String, dayCount: Int): String =
        "${city.trim()} · $dayCount 天"

    fun fallbackTitle(startAt: Instant, endAt: Instant, zoneId: ZoneId): String {
        val startDate = startAt.atZone(zoneId).toLocalDate()
        val endDate = endAt.atZone(zoneId).toLocalDate()
        return when {
            startDate == endDate -> startDate.format(monthDay)
            startDate.year == endDate.year ->
                "${startDate.format(monthDay)}–${endDate.format(monthDay)}"
            else ->
                "${startDate.format(yearMonthDay)}–${endDate.format(yearMonthDay)}"
        }
    }
}
