package dev.tripmory.core.data.scan

import dev.tripmory.core.data.media.ScannedPhoto
import dev.tripmory.core.data.media.TakenAtSource
import dev.tripmory.core.domain.photo.PhotoSignal
import dev.tripmory.core.domain.place.LocationCacheKey
import dev.tripmory.core.domain.place.PlaceGrouper
import dev.tripmory.core.domain.place.PlaceLabelStatus
import dev.tripmory.core.domain.scan.ScanDateRange
import dev.tripmory.core.domain.trip.TripCandidate
import dev.tripmory.core.domain.trip.TripIds
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanResultAssemblerTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val range = ScanDateRange(
        startInclusiveMs = Instant.parse("2026-09-01T00:00:00Z").toEpochMilli(),
        endExclusiveMs = Instant.parse("2026-12-01T00:00:00Z").toEpochMilli(),
    )

    @Test
    fun mapsTripPhotosCoverAndMeta() {
        val photos = listOf(
            scannedPhoto(
                mediaId = 1,
                takenAtMs = epochMs(2026, 10, 3, 10, 0),
                latitude = 25.6,
                longitude = 100.2,
                isScreenshot = false,
            ),
            scannedPhoto(
                mediaId = 2,
                takenAtMs = epochMs(2026, 10, 3, 11, 0),
                isScreenshot = true,
            ),
            scannedPhoto(
                mediaId = 3,
                takenAtMs = epochMs(2026, 10, 3, 15, 0),
            ),
        )
        val candidate = TripCandidate(
            id = TripIds.fromPhotoIds(listOf(1L, 2L, 3L)),
            photoIds = listOf(1L, 2L, 3L),
            startAt = Instant.ofEpochMilli(epochMs(2026, 10, 3, 10, 0)),
            endAt = Instant.ofEpochMilli(epochMs(2026, 10, 3, 15, 0)),
            dayKeys = setOf(LocalDate.of(2026, 10, 3)),
            awayPhotoIds = setOf(1L),
        )

        val signals = photos.map { photo ->
            PhotoSignal(
                mediaId = photo.mediaId,
                takenAt = Instant.ofEpochMilli(photo.takenAtEpochMs),
                latitude = photo.latitude,
                longitude = photo.longitude,
                isScreenshot = photo.isScreenshot,
            )
        }
        val placeResults = mapOf(
            candidate.id to PlaceGrouper(zone).group(candidate, signals),
        )

        val commit = ScanResultAssembler.assemble(
            range = range,
            photos = photos,
            trips = listOf(candidate),
            placeResults = placeResults,
            zoneId = zone,
            completedAtMs = 1_700_000_000_000L,
            skippedCount = 3,
        )

        assertEquals(3, commit.photos.size)
        assertEquals("MEDIASTORE", commit.photos[0].takenAtSource)
        assertEquals(true, commit.photos[0].hasGps)
        assertEquals(false, commit.photos[1].hasGps)
        assertEquals(false, commit.photos[2].hasGps)

        val trip = commit.trips.single()
        assertEquals(candidate.id, trip.id)
        assertEquals(3, trip.photoCount)
        assertEquals(1, trip.dayCount)
        assertEquals(1L, trip.coverPhotoId)

        assertEquals(listOf(1L, 2L, 3L), commit.tripPhotos.map { it.mediaId })
        assertEquals(listOf(0, 1, 2), commit.tripPhotos.map { it.sortOrder })
        assertEquals("2026-10-03", commit.tripPhotos[0].dayKey)

        val placeGroup = commit.placeGroups.single()
        assertEquals(candidate.id, placeGroup.tripId)
        assertEquals("2026-10-03", placeGroup.dayKey)
        assertEquals(epochMs(2026, 10, 3, 10, 0), placeGroup.startAtEpochMs)
        assertEquals(epochMs(2026, 10, 3, 11, 0), placeGroup.endAtEpochMs)
        assertEquals(25.6, placeGroup.representativeLat, 1e-9)
        assertEquals(100.2, placeGroup.representativeLng, 1e-9)
        assertEquals(LocationCacheKey.from(25.6, 100.2), placeGroup.cacheKey)
        assertEquals(null, placeGroup.label)
        assertEquals(null, placeGroup.city)
        assertEquals(PlaceLabelStatus.UNRESOLVED.name, placeGroup.labelStatus)

        // 11:00 is 60 minutes after the only GPS photo, so it is inferred.
        assertEquals(placeGroup.id, commit.tripPhotos[0].placeGroupId)
        assertEquals("EXACT", commit.tripPhotos[0].locationSource)
        assertEquals(placeGroup.id, commit.tripPhotos[1].placeGroupId)
        assertEquals("INFERRED", commit.tripPhotos[1].locationSource)
        // 15:00 is outside the 120-minute window, so it stays unknown.
        assertEquals(null, commit.tripPhotos[2].placeGroupId)
        assertEquals("UNKNOWN", commit.tripPhotos[2].locationSource)

        assertEquals(3, commit.meta.scannedCount)
        assertEquals(3, commit.meta.skippedCount)
        assertEquals(range.startInclusiveMs, commit.meta.rangeStartMs)
        assertEquals(range.endExclusiveMs, commit.meta.rangeEndMs)
    }

    private fun scannedPhoto(
        mediaId: Long,
        takenAtMs: Long,
        latitude: Double? = null,
        longitude: Double? = null,
        isScreenshot: Boolean = false,
    ): ScannedPhoto = ScannedPhoto(
        mediaId = mediaId,
        contentUri = "content://media/external/images/media/$mediaId",
        takenAtEpochMs = takenAtMs,
        takenAtSource = TakenAtSource.MEDIASTORE,
        latitude = latitude,
        longitude = longitude,
        width = 4000,
        height = 3000,
        orientation = 0,
        mimeType = "image/jpeg",
        sizeBytes = 2_000_000,
        isScreenshot = isScreenshot,
    )

    private fun epochMs(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
    ): Long = java.time.LocalDateTime.of(year, month, day, hour, minute)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()
}
