package dev.tripmory.core.domain.map

import java.time.Instant
import java.time.ZoneId

/** A real-GPS photo that belongs to a currently recognized trip. */
data class FootprintPoint(
    val mediaId: Long,
    val takenAt: Instant,
    val latitude: Double,
    val longitude: Double,
    val placeGroupId: String? = null,
    val contentUri: String? = null,
)

/** Photo points of one trip, ordered by capture time. */
data class FootprintTrip(
    val tripId: String,
    val points: List<FootprintPoint>,
)

/**
 * Year filtering for the footprint map. Only the presentation year is
 * filtered; the underlying coordinates and database rows are untouched.
 */
object FootprintYearFilter {
    fun availableYears(trips: List<FootprintTrip>, zoneId: ZoneId): List<Int> =
        trips.asSequence()
            .flatMap { it.points.asSequence() }
            .map { it.takenAt.atZone(zoneId).year }
            .distinct()
            .sortedDescending()
            .toList()

    /**
     * @param year null means "all years".
     */
    fun forYear(trips: List<FootprintTrip>, year: Int?, zoneId: ZoneId): List<FootprintTrip> {
        if (year == null) return trips
        return trips.mapNotNull { trip ->
            val points = trip.points.filter { point ->
                point.takenAt.atZone(zoneId).year == year
            }
            points.takeIf { it.isNotEmpty() }?.let { FootprintTrip(trip.tripId, it) }
        }
    }
}
