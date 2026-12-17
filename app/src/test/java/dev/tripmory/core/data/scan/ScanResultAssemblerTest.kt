package dev.tripmory.core.data.scan

import dev.tripmory.core.data.media.ScannedPhoto
import dev.tripmory.core.data.media.TakenAtSource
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
        )
        val candidate = TripCandidate(
            id = TripIds.fromPhotoIds(listOf(1L, 2L)),
            photoIds = listOf(1L, 2L),
            startAt = Instant.ofEpochMilli(epochMs(2026, 10, 3, 10, 0)),
            endAt = Instant.ofEpochMilli(epochMs(2026, 10, 3, 11, 0)),
            dayKeys = setOf(LocalDate.of(2026, 10, 3)),
            awayPhotoIds = setOf(1L),
        )

        val commit = ScanResultAssembler.assemble(
            range = range,
            photos = photos,
            trips = listOf(candidate),
            zoneId = zone,
            completedAtMs = 1_700_000_000_000L,
            skippedCount = 3,
        )

        assertEquals(2, commit.photos.size)
        assertEquals("MEDIASTORE", commit.photos[0].takenAtSource)
        assertEquals(true, commit.photos[0].hasGps)
        assertEquals(false, commit.photos[1].hasGps)

        val trip = commit.trips.single()
        assertEquals(candidate.id, trip.id)
        assertEquals(2, trip.photoCount)
        assertEquals(1, trip.dayCount)
        assertEquals(1L, trip.coverPhotoId)

        assertEquals(listOf(1L, 2L), commit.tripPhotos.map { it.mediaId })
        assertEquals(listOf(0, 1), commit.tripPhotos.map { it.sortOrder })
        assertEquals("2026-10-03", commit.tripPhotos[0].dayKey)
        assertEquals("EXACT", commit.tripPhotos[0].locationSource)
        assertEquals("UNKNOWN", commit.tripPhotos[1].locationSource)

        assertEquals(2, commit.meta.scannedCount)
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
