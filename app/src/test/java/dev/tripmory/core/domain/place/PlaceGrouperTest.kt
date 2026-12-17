package dev.tripmory.core.domain.place

import dev.tripmory.core.domain.photo.PhotoSignal
import dev.tripmory.core.domain.trip.TripCandidate
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceGrouperTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val grouper = PlaceGrouper(zone)

    @Test
    fun continuousGpsWithinRadiusStaysInOneGroup() {
        val photos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T10:05:00", 25.6075 to 100.2676),
            photo(3, "2026-10-03T10:10:00", 25.6085 to 100.2676),
        )

        val result = grouper.group(trip(photos), photos)

        val group = result.groups.single()
        assertEquals(
            PlaceGroupIds.from("trip-test", LocalDate.of(2026, 10, 3), listOf(1L, 2L, 3L)),
            group.id,
        )
        assertEquals(listOf(1L, 2L, 3L), group.gpsPhotoIds)
        assertEquals(listOf(1L, 2L, 3L), group.photoIds)
        assertEquals(25.6075, group.representative.latitude, 1e-9)
        assertEquals(100.2676, group.representative.longitude, 1e-9)
        assertEquals(
            LocationCacheKey.from(25.6075, 100.2676),
            group.cacheKey,
        )
        assertEquals(
            localInstant("2026-10-03T10:00:00"),
            group.startAt,
        )
        assertEquals(
            localInstant("2026-10-03T10:10:00"),
            group.endAt,
        )

        result.photoLocations.forEach { location ->
            assertEquals(group.id, location.placeGroupId)
            assertEquals(LocationSource.EXACT, location.locationSource)
        }
    }

    @Test
    fun movingOverRadiusStartsNewGroupAndReturningStartsAnother() {
        val photos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T10:10:00", 25.6200 to 100.2676),
            photo(3, "2026-10-03T10:20:00", 25.6065 to 100.2676),
        )

        val result = grouper.group(trip(photos), photos)

        assertEquals(3, result.groups.size)
        assertEquals(listOf(listOf(1L), listOf(2L), listOf(3L)), result.groups.map { it.gpsPhotoIds })
        assertNotEquals(result.groups[0].id, result.groups[1].id)
        assertNotEquals(result.groups[1].id, result.groups[2].id)
        assertEquals(result.groups[0].id, result.photoLocations.first { it.mediaId == 1L }.placeGroupId)
        assertEquals(result.groups[1].id, result.photoLocations.first { it.mediaId == 2L }.placeGroupId)
        assertEquals(result.groups[2].id, result.photoLocations.first { it.mediaId == 3L }.placeGroupId)
    }

    @Test
    fun gpsIsGroupedSeparatelyAcrossLocalMidnight() {
        val photos = listOf(
            photo(1, "2026-10-03T23:50:00", 25.6065 to 100.2676),
            photo(2, "2026-10-04T00:10:00", 25.6065 to 100.2676),
        )

        val result = grouper.group(trip(photos), photos)

        assertEquals(2, result.groups.size)
        assertEquals(
            listOf(LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 4)),
            result.groups.map { it.dayKey },
        )
        assertEquals(listOf(listOf(1L), listOf(2L)), result.groups.map { it.gpsPhotoIds })
    }

    @Test
    fun noGpsWithinWindowIsInferredToNearestGroupAndExtendsBounds() {
        val photos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T10:30:00", 25.6075 to 100.2676),
            photo(3, "2026-10-03T11:00:00"),
        )

        val result = grouper.group(trip(photos), photos)

        val group = result.groups.single()
        assertEquals(listOf(1L, 2L, 3L), group.photoIds)
        assertEquals(localInstant("2026-10-03T10:00:00"), group.startAt)
        assertEquals(localInstant("2026-10-03T11:00:00"), group.endAt)

        val inferred = result.photoLocations.first { it.mediaId == 3L }
        assertEquals(group.id, inferred.placeGroupId)
        assertEquals(LocationSource.INFERRED, inferred.locationSource)
    }

    @Test
    fun noGpsAtExactlyTheInferenceWindowIsInferred() {
        val photos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T12:00:00"),
        )

        val result = grouper.group(trip(photos), photos)

        val group = result.groups.single()
        assertEquals(listOf(1L, 2L), group.photoIds)
        assertEquals(
            LocationSource.INFERRED,
            result.photoLocations.first { it.mediaId == 2L }.locationSource,
        )
        assertEquals(
            group.id,
            result.photoLocations.first { it.mediaId == 2L }.placeGroupId,
        )
    }

    @Test
    fun noGpsBeyondWindowIsUnknownAndDoesNotExtendBounds() {
        val photos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T12:01:00"),
        )

        val result = grouper.group(trip(photos), photos)

        val group = result.groups.single()
        assertEquals(listOf(1L), group.photoIds)
        assertEquals(localInstant("2026-10-03T10:00:00"), group.endAt)
        assertEquals(
            LocationSource.UNKNOWN,
            result.photoLocations.first { it.mediaId == 2L }.locationSource,
        )
        assertNull(result.photoLocations.first { it.mediaId == 2L }.placeGroupId)
    }

    @Test
    fun nearestGpsGroupWinsAndEqualTimesUseTheEarlierGpsPhoto() {
        val nearestPhotos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T11:00:00", 25.6200 to 100.2676),
            photo(3, "2026-10-03T10:40:00"),
        )

        val nearestResult = grouper.group(trip(nearestPhotos), nearestPhotos)
        val nearestGroup = nearestResult.groups.first { 2L in it.photoIds }
        assertEquals(
            nearestGroup.id,
            nearestResult.photoLocations.first { it.mediaId == 3L }.placeGroupId,
        )

        val tiePhotos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T12:00:00", 25.6200 to 100.2676),
            photo(3, "2026-10-03T11:00:00"),
        )

        val tieResult = grouper.group(trip(tiePhotos), tiePhotos)
        val earlierGroup = tieResult.groups.first { 1L in it.photoIds }
        assertEquals(
            earlierGroup.id,
            tieResult.photoLocations.first { it.mediaId == 3L }.placeGroupId,
        )
    }

    @Test
    fun noGpsPhotosDoNotCreateGroupBoundaries() {
        val photos = listOf(
            photo(1, "2026-10-03T10:00:00", 25.6065 to 100.2676),
            photo(2, "2026-10-03T10:05:00"),
            photo(3, "2026-10-03T10:10:00", 25.6075 to 100.2676),
        )

        val result = grouper.group(trip(photos), photos)

        assertEquals(1, result.groups.size)
        assertEquals(listOf(1L, 2L, 3L), result.groups.single().photoIds)
    }

    @Test
    fun noGpsOnlyTripHasNoGroupsAndUnknownLocations() {
        val photos = listOf(
            photo(1, "2026-10-03T10:00:00"),
            photo(2, "2026-10-03T10:30:00"),
        )

        val result = grouper.group(trip(photos), photos)

        assertTrue(result.groups.isEmpty())
        assertEquals(2, result.photoLocations.size)
        result.photoLocations.forEach { location ->
            assertEquals(LocationSource.UNKNOWN, location.locationSource)
            assertNull(location.placeGroupId)
        }
    }

    @Test
    fun medoidPrefersEarlierPhotoAndThenLowerMediaId() {
        val earlier = grouper.group(
            trip(
                listOf(
                    photo(1, "2026-10-03T10:00:00", 25.6000 to 100.2676),
                    photo(2, "2026-10-03T10:05:00", 25.6010 to 100.2676),
                ),
            ),
            listOf(
                photo(1, "2026-10-03T10:00:00", 25.6000 to 100.2676),
                photo(2, "2026-10-03T10:05:00", 25.6010 to 100.2676),
            ),
        )
        assertEquals(25.6000, earlier.groups.single().representative.latitude, 1e-9)

        val tiedMedia = listOf(
            photo(2, "2026-10-03T10:00:00", 25.6000 to 100.2676),
            photo(1, "2026-10-03T10:00:00", 25.6010 to 100.2676),
        )
        val mediaTie = grouper.group(trip(tiedMedia), tiedMedia)
        assertEquals(25.6010, mediaTie.groups.single().representative.latitude, 1e-9)
    }

    private fun trip(photos: List<PhotoSignal>): TripCandidate {
        val ordered = photos.sortedWith(
            compareBy<PhotoSignal> { it.takenAt }.thenBy { it.mediaId },
        )
        return TripCandidate(
            id = "trip-test",
            photoIds = ordered.map { it.mediaId },
            startAt = ordered.first().takenAt,
            endAt = ordered.last().takenAt,
            dayKeys = ordered.map { it.takenAt.atZone(zone).toLocalDate() }.toSet(),
            awayPhotoIds = emptySet(),
        )
    }

    private fun photo(
        mediaId: Long,
        localDateTime: String,
        location: Pair<Double, Double>? = null,
    ): PhotoSignal = PhotoSignal(
        mediaId = mediaId,
        takenAt = LocalDateTime.parse(localDateTime).atZone(zone).toInstant(),
        latitude = location?.first,
        longitude = location?.second,
        isScreenshot = false,
    )

    private fun localInstant(localDateTime: String) =
        LocalDateTime.parse(localDateTime).atZone(zone).toInstant()
}
