package dev.tripmory.core.data.db.model

/**
 * Projection for the footprint map: real-GPS photos that belong to a currently
 * recognized, non-hidden trip.
 */
data class MapPhotoRow(
    val tripId: String,
    val mediaId: Long,
    val takenAtEpochMs: Long,
    val latitude: Double,
    val longitude: Double,
    val placeGroupId: String?,
    val contentUri: String?,
)
