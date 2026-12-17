package dev.tripmory.core.domain.place

import dev.tripmory.core.domain.geo.GeoPoint
import java.time.Instant
import java.time.LocalDate

/**
 * A location group inside one trip. GPS photos are the group's anchors;
 * inferred no-GPS photos may extend its bounds after the group is formed.
 */
data class PlaceGroupCandidate(
    val id: String,
    val tripId: String,
    val dayKey: LocalDate,
    val gpsPhotoIds: List<Long>,
    val photoIds: List<Long>,
    val startAt: Instant,
    val endAt: Instant,
    val representative: GeoPoint,
    val cacheKey: String,
)
