package dev.tripmory.core.data.scan

import dev.tripmory.core.data.db.entity.PhotoEntity
import dev.tripmory.core.data.db.entity.ScanMetaEntity
import dev.tripmory.core.data.db.entity.TripEntity
import dev.tripmory.core.data.db.entity.TripPhotoEntity
import dev.tripmory.core.data.media.ScannedPhoto
import dev.tripmory.core.domain.scan.ScanDateRange
import dev.tripmory.core.domain.trip.TripCandidate
import dev.tripmory.core.domain.trip.TripCoverSelector
import java.time.Instant
import java.time.ZoneId

/**
 * Pure mapping from scan output to Room rows. Kept separate from the Android
 * scanner and worker so it can be tested directly.
 */
internal object ScanResultAssembler {
    fun assemble(
        range: ScanDateRange,
        photos: List<ScannedPhoto>,
        trips: List<TripCandidate>,
        zoneId: ZoneId,
        completedAtMs: Long,
        skippedCount: Int,
    ): ScanCommit {
        val photoById = photos.associateBy { it.mediaId }
        val screenshotIds = photos.asSequence()
            .filter { it.isScreenshot }
            .map { it.mediaId }
            .toSet()

        val photoEntities = photos.map { photo ->
            PhotoEntity(
                mediaId = photo.mediaId,
                contentUri = photo.contentUri,
                takenAtEpochMs = photo.takenAtEpochMs,
                takenAtSource = photo.takenAtSource.name,
                latitude = photo.latitude,
                longitude = photo.longitude,
                hasGps = photo.hasGps,
                width = photo.width,
                height = photo.height,
                orientation = photo.orientation,
                mimeType = photo.mimeType,
                sizeBytes = photo.sizeBytes,
                isScreenshot = photo.isScreenshot,
            )
        }

        val tripEntities = ArrayList<TripEntity>(trips.size)
        val tripPhotoEntities = ArrayList<TripPhotoEntity>()

        for (candidate in trips) {
            tripEntities += TripEntity(
                id = candidate.id,
                startAtEpochMs = candidate.startAt.toEpochMilli(),
                endAtEpochMs = candidate.endAt.toEpochMilli(),
                photoCount = candidate.photoIds.size,
                dayCount = candidate.dayKeys.size,
                title = null,
                coverPhotoId = TripCoverSelector.selectCover(candidate.photoIds, screenshotIds),
                primaryPlaceGroupId = null,
            )

            candidate.photoIds.forEachIndexed { index, mediaId ->
                val photo = requireNotNull(photoById[mediaId]) {
                    "Trip ${candidate.id} references photo $mediaId missing from scan result"
                }
                tripPhotoEntities += TripPhotoEntity(
                    tripId = candidate.id,
                    mediaId = mediaId,
                    sortOrder = index,
                    dayKey = Instant.ofEpochMilli(photo.takenAtEpochMs)
                        .atZone(zoneId)
                        .toLocalDate()
                        .toString(),
                    placeGroupId = null,
                    locationSource = if (photo.hasGps) LOCATION_EXACT else LOCATION_UNKNOWN,
                )
            }
        }

        return ScanCommit(
            photos = photoEntities,
            trips = tripEntities,
            tripPhotos = tripPhotoEntities,
            meta = ScanMetaEntity(
                rangeStartMs = range.startInclusiveMs,
                rangeEndMs = range.endExclusiveMs,
                completedAtMs = completedAtMs,
                scannedCount = photos.size,
                skippedCount = skippedCount,
            ),
        )
    }

    private const val LOCATION_EXACT = "EXACT"
    private const val LOCATION_UNKNOWN = "UNKNOWN"
}

internal data class ScanCommit(
    val photos: List<PhotoEntity>,
    val trips: List<TripEntity>,
    val tripPhotos: List<TripPhotoEntity>,
    val meta: ScanMetaEntity,
)
