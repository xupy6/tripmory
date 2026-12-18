package dev.tripmory.core.domain.map

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FootprintYearFilterTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun availableYearsAreDistinctAndNewestFirst() {
        val trips = listOf(
            trip(
                "a",
                point(1, "2025-12-31T15:00:00Z"),
                point(2, "2026-01-01T01:00:00Z"),
            ),
            trip("b", point(3, "2026-05-01T08:00:00Z")),
        )

        assertEquals(listOf(2026, 2025), FootprintYearFilter.availableYears(trips, zone))
    }

    @Test
    fun nullYearKeepsEveryTripAndPoint() {
        val trips = listOf(
            trip("a", point(1, "2025-06-01T08:00:00Z")),
            trip("b", point(2, "2026-06-01T08:00:00Z")),
        )

        assertEquals(trips, FootprintYearFilter.forYear(trips, null, zone))
    }

    @Test
    fun filteringKeepsOnlySelectedYearPointsAndDropsEmptyTrips() {
        val trips = listOf(
            trip(
                "a",
                point(1, "2025-12-31T15:00:00Z"),
                point(2, "2026-01-01T01:00:00Z"),
            ),
            trip("b", point(3, "2025-05-01T08:00:00Z")),
        )

        val filtered = FootprintYearFilter.forYear(trips, 2026, zone)

        assertEquals(1, filtered.size)
        assertEquals("a", filtered.single().tripId)
        assertEquals(listOf(2L), filtered.single().points.map { it.mediaId })
    }

    @Test
    fun tripWithOnlyOtherYearIsRemoved() {
        val filtered = FootprintYearFilter.forYear(
            listOf(trip("a", point(1, "2025-06-01T08:00:00Z"))),
            year = 2026,
            zoneId = zone,
        )

        assertTrue(filtered.isEmpty())
    }

    private fun point(mediaId: Long, instant: String) = FootprintPoint(
        mediaId = mediaId,
        takenAt = Instant.parse(instant),
        latitude = 32.0,
        longitude = 118.0,
    )

    private fun trip(id: String, vararg points: FootprintPoint) = FootprintTrip(
        tripId = id,
        points = points.toList(),
    )
}
