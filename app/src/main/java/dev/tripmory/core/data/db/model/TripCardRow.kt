package dev.tripmory.core.data.db.model

/**
 * Projection used by the trips list: trip summary plus its cover URI.
 */
data class TripCardRow(
    val id: String,
    val startAtEpochMs: Long,
    val endAtEpochMs: Long,
    val photoCount: Int,
    val dayCount: Int,
    val title: String?,
    val coverPhotoId: Long?,
    val coverContentUri: String?,
    val placeGroupCount: Int,
    val locationCount: Int,
)
