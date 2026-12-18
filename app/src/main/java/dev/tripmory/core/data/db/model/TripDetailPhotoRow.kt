package dev.tripmory.core.data.db.model

/**
 * Projection for one trip photo in the detail timeline. The photo metadata
 * comes from the cached `photos` row; grouping fields come from `trip_photos`.
 */
data class TripDetailPhotoRow(
    val tripId: String,
    val mediaId: Long,
    val contentUri: String,
    val takenAtEpochMs: Long,
    val takenAtSource: String,
    val dayKey: String,
    val placeGroupId: String?,
    val locationSource: String,
    val isScreenshot: Boolean,
    val width: Int = 0,
    val height: Int = 0,
)
