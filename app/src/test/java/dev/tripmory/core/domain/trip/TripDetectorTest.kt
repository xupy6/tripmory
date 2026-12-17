package dev.tripmory.core.domain.trip

import dev.tripmory.core.domain.photo.PhotoSignal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripDetectorTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val detector = TripDetector(zone)

    @Test
    fun homeBasePlusTwoTrips() {
        val photos = homeBasePhotos() + listOf(
            photo(1, "2026-02-01T10:00:00", DALI),
            photo(2, "2026-02-02T09:00:00", DALI),
            photo(3, "2026-03-01T10:00:00", CHENGDU),
            photo(4, "2026-03-02T09:00:00", CHONGQING),
        )

        val trips = detector.detect(photos)

        assertEquals(2, trips.size)
        assertEquals(listOf(3L, 4L), trips[0].photoIds)
        assertEquals(listOf(1L, 2L), trips[1].photoIds)
        assertEquals(setOf(3L, 4L), trips[0].awayPhotoIds)
        assertEquals(setOf(1L, 2L), trips[1].awayPhotoIds)
        assertEquals(
            setOf(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2)),
            trips[0].dayKeys,
        )
        assertEquals(TripIds.fromPhotoIds(listOf(3L, 4L)), trips[0].id)
        assertEquals(
            LocalDateTime.of(2026, 3, 1, 10, 0).atZone(zone).toInstant(),
            trips[0].startAt,
        )
    }

    @Test
    fun detectionIsStableForReversedInput() {
        val photos = homeBasePhotos() + listOf(
            photo(1, "2026-02-01T10:00:00", DALI),
            photo(2, "2026-02-02T09:00:00", DALI),
            photo(3, "2026-03-01T10:00:00", CHENGDU),
            photo(4, "2026-03-02T09:00:00", CHONGQING),
        )

        assertEquals(detector.detect(photos), detector.detect(photos.reversed()))
    }

    @Test
    fun homePhotosAloneDoNotProduceTrips() {
        val trips = detector.detect(homeBasePhotos())

        assertTrue(trips.isEmpty())
    }

    @Test
    fun fallbackKeepsOvernightMultiCityTripTogether() {
        val photos = listOf(
            photo(1, "2026-04-01T10:00:00", CHENGDU),
            photo(2, "2026-04-01T18:00:00", CHENGDU),
            photo(3, "2026-04-02T09:00:00", CHONGQING),
            photo(4, "2026-04-02T17:00:00", CHONGQING),
        )

        val trips = detector.detect(photos)

        assertEquals(1, trips.size)
        assertEquals(listOf(1L, 2L, 3L, 4L), trips[0].photoIds)
        assertTrue(trips[0].awayPhotoIds.isEmpty())
        assertEquals(
            setOf(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 2)),
            trips[0].dayKeys,
        )
    }

    @Test
    fun fallbackSplitsOnlyAfterMoreThan24Hours() {
        val photos = listOf(
            photo(1, "2026-04-01T10:00:00", CHENGDU),
            photo(2, "2026-04-01T11:00:00", CHENGDU),
            photo(3, "2026-04-02T11:01:00", CHENGDU),
            photo(4, "2026-04-02T12:00:00", CHENGDU),
        )

        val trips = detector.detect(photos)

        assertEquals(2, trips.size)
        assertEquals(listOf(3L, 4L), trips[0].photoIds)
        assertEquals(listOf(1L, 2L), trips[1].photoIds)
    }

    @Test
    fun fallbackDoesNotSplitAtExactly24Hours() {
        val photos = listOf(
            photo(1, "2026-04-01T10:00:00", CHENGDU),
            photo(2, "2026-04-02T10:00:00", CHENGDU),
        )

        val trips = detector.detect(photos)

        assertEquals(1, trips.size)
        assertEquals(listOf(1L, 2L), trips[0].photoIds)
    }

    @Test
    fun homeTripsIncludeOnlyInWindowPhotosWithoutGps() {
        val photos = homeBasePhotos() + listOf(
            photo(1, "2026-02-01T10:00:00", DALI),
            photo(2, "2026-02-02T09:00:00", DALI),
            photo(3, "2026-02-01T08:00:00"),
            photo(4, "2026-02-01T12:00:00"),
            photo(5, "2026-02-02T09:00:00"),
            photo(6, "2026-02-02T10:00:00"),
        )

        val trips = detector.detect(photos)

        assertEquals(1, trips.size)
        assertEquals(listOf(1L, 4L, 2L, 5L), trips[0].photoIds)
        assertEquals(setOf(1L, 2L), trips[0].awayPhotoIds)
    }

    @Test
    fun singletonTripsAreFilteredOut() {
        val homeWithSingleAway = homeBasePhotos() + photo(
            1,
            "2026-02-01T10:00:00",
            DALI,
        )
        val singleWithoutGps = listOf(photo(1, "2026-05-01T10:00:00"))

        assertTrue(detector.detect(homeWithSingleAway).isEmpty())
        assertTrue(detector.detect(singleWithoutGps).isEmpty())
    }

    @Test
    fun aHomePhotoEndsTheCurrentTrip() {
        val photos = homeBasePhotos() + listOf(
            photo(1, "2026-02-01T10:00:00", DALI),
            photo(10, "2026-02-01T20:00:00", BEIJING),
            photo(2, "2026-02-02T10:00:00", DALI),
            photo(3, "2026-02-02T18:00:00", DALI),
        )

        val trips = detector.detect(photos)

        assertEquals(1, trips.size)
        assertEquals(listOf(2L, 3L), trips[0].photoIds)
    }

    @Test
    fun homeBaseRequiresThreeDaysAndFourteenDaySpan() {
        val twoDays = listOf(
            photo(1, "2026-01-01T09:00:00", BEIJING),
            photo(2, "2026-01-20T09:00:00", BEIJING),
        )
        val threeDaysShortSpan = listOf(
            photo(1, "2026-01-01T09:00:00", BEIJING),
            photo(2, "2026-01-07T09:00:00", BEIJING),
            photo(3, "2026-01-14T09:00:00", BEIJING),
        )
        val threeDaysLongSpan = listOf(
            photo(1, "2026-01-01T09:00:00", BEIJING),
            photo(2, "2026-01-08T09:00:00", BEIJING),
            photo(3, "2026-01-15T09:00:00", BEIJING),
        )

        assertNull(detector.inferHomeBase(twoDays))
        assertNull(detector.inferHomeBase(threeDaysShortSpan))
        assertNotNull(detector.inferHomeBase(threeDaysLongSpan))
    }

    @Test
    fun homeBaseIsTheCoordinateMedianOfNearbyPhotos() {
        val photos = listOf(
            photo(1, "2026-01-01T09:00:00", 39.8 to 116.4),
            photo(2, "2026-01-08T09:00:00", 40.0 to 116.4),
            photo(3, "2026-01-15T09:00:00", 39.9 to 116.4),
            photo(4, "2026-01-22T09:00:00", 40.2 to 116.4),
        )

        val homeBase = detector.inferHomeBase(photos)

        assertNotNull(homeBase)
        assertEquals(39.95, homeBase!!.latitude, 1e-9)
        assertEquals(116.4, homeBase.longitude, 1e-9)
    }

    private fun homeBasePhotos(): List<PhotoSignal> = listOf(
        photo(900, "2026-01-01T09:00:00", BEIJING),
        photo(901, "2026-01-10T09:00:00", BEIJING),
        photo(902, "2026-01-20T09:00:00", BEIJING),
    )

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

    private companion object {
        val BEIJING = 39.9042 to 116.4074
        val DALI = 25.6065 to 100.2676
        val CHENGDU = 30.5728 to 104.0668
        val CHONGQING = 29.5581 to 106.5516
    }
}
