package dev.tripmory.core.domain.place

/**
 * Per-photo location result. [placeGroupId] is null only for UNKNOWN.
 */
data class PhotoLocation(
    val mediaId: Long,
    val placeGroupId: String?,
    val locationSource: LocationSource,
)
