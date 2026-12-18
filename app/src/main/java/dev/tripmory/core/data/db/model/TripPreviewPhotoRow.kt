package dev.tripmory.core.data.db.model

/** One trip photo used for the multi-photo collage on a home trip card. */
data class TripPreviewPhotoRow(
    val tripId: String,
    val contentUri: String,
)
