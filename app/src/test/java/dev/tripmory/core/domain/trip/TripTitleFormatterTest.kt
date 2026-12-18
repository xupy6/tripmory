package dev.tripmory.core.domain.trip

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class TripTitleFormatterTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun resolvedTitleUsesCityAndDayCount() {
        assertEquals("大理 · 3 天", TripTitleFormatter.resolvedTitle("大理", 3))
        assertEquals("大理 · 2 天", TripTitleFormatter.resolvedTitle(" 大理 ", 2))
    }

    @Test
    fun formatsSameYearRange() {
        val title = TripTitleFormatter.fallbackTitle(
            startAt = local(2026, 10, 3, 10, 0),
            endAt = local(2026, 10, 5, 12, 0),
            zoneId = zone,
        )

        assertEquals("10.03–10.05", title)
    }

    @Test
    fun formatsSingleDay() {
        val title = TripTitleFormatter.fallbackTitle(
            startAt = local(2026, 10, 3, 9, 0),
            endAt = local(2026, 10, 3, 18, 0),
            zoneId = zone,
        )

        assertEquals("10.03", title)
    }

    @Test
    fun includesYearsAcrossYearBoundary() {
        val title = TripTitleFormatter.fallbackTitle(
            startAt = local(2025, 12, 30, 9, 0),
            endAt = local(2026, 1, 2, 18, 0),
            zoneId = zone,
        )

        assertEquals("2025.12.30–2026.01.02", title)
    }

    private fun local(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
    ): Instant = LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant()
}
