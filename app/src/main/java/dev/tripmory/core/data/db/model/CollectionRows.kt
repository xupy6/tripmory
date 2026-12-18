package dev.tripmory.core.data.db.model

data class ClassifyPhotoRow(
    val mediaId: Long,
    val contentUri: String,
)

data class CategorySummaryRow(
    val categoryId: String,
    val photoCount: Int,
    val tripCount: Int,
)

data class CategoryCoverRow(
    val categoryId: String,
    val contentUri: String,
    val takenAtEpochMs: Long,
)

data class CategoryPhotoRow(
    val mediaId: Long,
    val contentUri: String,
    val takenAtEpochMs: Long,
    val placeLabel: String?,
)

data class CategoryTripRow(
    val categoryId: String,
    val tripId: String,
)
