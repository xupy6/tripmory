package dev.tripmory.core.data.media

enum class TakenAtSource {
    EXIF,
    MEDIASTORE,
    ESTIMATED,
}

/**
 * Metadata extracted for one readable photo. Photo pixels are not copied.
 */
data class ScannedPhoto(
    val mediaId: Long,
    val contentUri: String,
    val takenAtEpochMs: Long,
    val takenAtSource: TakenAtSource,
    val latitude: Double?,
    val longitude: Double?,
    val width: Int,
    val height: Int,
    val orientation: Int,
    val mimeType: String?,
    val sizeBytes: Long,
    val isScreenshot: Boolean,
) {
    val hasGps: Boolean
        get() = latitude != null && longitude != null
}

data class PhotoReadResult(
    val photos: List<ScannedPhoto>,
    val skippedCount: Int,
)
