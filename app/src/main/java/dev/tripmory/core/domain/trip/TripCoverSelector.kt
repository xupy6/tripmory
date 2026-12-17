package dev.tripmory.core.domain.trip

/**
 * Selects a trip cover. Screenshots are excluded when another photo exists.
 * More advanced quality-based cover selection is deferred.
 */
object TripCoverSelector {
    fun selectCover(photoIds: List<Long>, screenshotPhotoIds: Set<Long>): Long? =
        photoIds.firstOrNull { it !in screenshotPhotoIds } ?: photoIds.firstOrNull()
}
