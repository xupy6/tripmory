package dev.tripmory.core.domain.place

/**
 * Place grouping and per-photo location assignments for one trip.
 */
data class TripPlaceResult(
    val tripId: String,
    val groups: List<PlaceGroupCandidate>,
    val photoLocations: List<PhotoLocation>,
)
