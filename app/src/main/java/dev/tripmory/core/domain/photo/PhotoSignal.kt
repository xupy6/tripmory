package dev.tripmory.core.domain.photo

import java.time.Instant

/**
 * The minimal photo information needed by the pure trip detection algorithm.
 *
 * [takenAt] is the photo's capture time. [latitude]/[longitude] are WGS84
 * coordinates when the photo has usable GPS metadata.
 */
data class PhotoSignal(
    val mediaId: Long,
    val takenAt: Instant,
    val latitude: Double?,
    val longitude: Double?,
    val isScreenshot: Boolean,
)
