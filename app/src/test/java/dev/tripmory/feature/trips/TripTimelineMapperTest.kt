package dev.tripmory.feature.trips

import dev.tripmory.core.data.trips.PlaceGroupDetail
import dev.tripmory.core.data.trips.TripDetail
import dev.tripmory.core.data.trips.TripDetailPhoto
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.core.domain.place.PlaceLabelStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripTimelineMapperTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun groupsPhotosByPlaceAndBuildsLabelsTimeRangesAndDaySummary() {
        val photos = listOf(
            photo(3, "2026-10-03T10:00:00", "g2", LocationSource.EXACT),
            photo(1, "2026-10-03T09:00:00", "g1", LocationSource.EXACT),
            photo(4, "2026-10-03T10:30:00", null, LocationSource.UNKNOWN),
            photo(2, "2026-10-03T09:30:00", "g1", LocationSource.INFERRED),
        )
        val groups = listOf(
            group("g1", label = "洱海西岸"),
            group("g2", label = null),
        )

        val ui = TripTimelineMapper.build(
            detail = detail(photos = photos, groups = groups),
            zoneId = zone,
        )

        assertEquals("10.03", ui.title)
        assertEquals(1, ui.dayCount)
        assertEquals(4, ui.photoCount)
        val day = ui.days.single()
        assertEquals(1, day.dayNumber)
        assertEquals(4, day.photoCount)
        assertEquals("09:00", day.firstPhotoTime)
        assertEquals("10:30", day.lastPhotoTime)
        assertEquals(1, day.resolvedPlaceCount)
        assertEquals(3, day.groups.size)

        val labelled = day.groups[0]
        assertEquals("g1", labelled.key)
        assertEquals("洱海西岸", labelled.label)
        assertFalse(labelled.isUnknownLocation)
        assertEquals("09:00–09:30", labelled.timeRangeLabel)
        assertEquals(2, labelled.photoCount)
        assertEquals(listOf(1L, 2L), labelled.photos.map { it.mediaId })
        assertEquals("洱海西岸", labelled.photos[1].placeLabel)
        assertEquals(LocationSource.INFERRED, labelled.photos[1].locationSource)
        assertEquals("2026.10.03 09:30", labelled.photos[1].dateTimeLabel)

        val unresolved = day.groups[1]
        assertEquals("g2", unresolved.key)
        assertNull(unresolved.label)
        assertFalse(unresolved.isUnknownLocation)
        assertEquals("10:00", unresolved.timeRangeLabel)
        assertEquals(1, unresolved.photoCount)

        val unknown = day.groups[2]
        assertEquals("unknown:2026-10-03", unknown.key)
        assertTrue(unknown.isUnknownLocation)
        assertNull(unknown.label)
        assertEquals("10:30", unknown.timeRangeLabel)
    }

    @Test
    fun crossDayInferredPhotoKeepsItsGroupLabelOnTheNextDay() {
        val photos = listOf(
            photo(1, "2026-10-03T23:30:00", "g1", LocationSource.EXACT),
            photo(2, "2026-10-04T00:10:00", "g1", LocationSource.INFERRED),
            photo(3, "2026-10-04T09:00:00", null, LocationSource.UNKNOWN),
        )
        val groups = listOf(group("g1", label = "洱海西岸"))

        val ui = TripTimelineMapper.build(
            detail = detail(photos = photos, groups = groups),
            zoneId = zone,
        )

        assertEquals("10.03–10.04", ui.title)
        assertEquals(2, ui.days.size)
        val secondDay = ui.days[1]
        assertEquals(2, secondDay.dayNumber)
        assertEquals(LocalDate.of(2026, 10, 4), secondDay.dayKey)
        assertEquals(2, secondDay.photoCount)
        assertEquals(1, secondDay.resolvedPlaceCount)
        assertEquals(2, secondDay.groups.size)

        val inferredSection = secondDay.groups[0]
        assertEquals("g1", inferredSection.key)
        assertEquals("洱海西岸", inferredSection.label)
        assertFalse(inferredSection.isUnknownLocation)
        assertEquals("00:10", inferredSection.timeRangeLabel)
        assertEquals(1, inferredSection.photoCount)
        assertEquals("洱海西岸", inferredSection.photos.single().placeLabel)
        assertEquals("00:10", inferredSection.photos.single().timeLabel)
        assertEquals(LocationSource.INFERRED, inferredSection.photos.single().locationSource)

        val unknownSection = secondDay.groups[1]
        assertEquals("unknown:2026-10-04", unknownSection.key)
        assertTrue(unknownSection.isUnknownLocation)
    }

    @Test
    fun resolvedPlaceCountDeduplicatesLabelsAndIsNullWithoutResolvedLabels() {
        val photos = listOf(
            photo(1, "2026-10-03T09:00:00", "g1", LocationSource.EXACT),
            photo(2, "2026-10-03T10:00:00", "g2", LocationSource.EXACT),
            photo(3, "2026-10-03T11:00:00", "g3", LocationSource.EXACT),
        )
        val deduplicated = TripTimelineMapper.build(
            detail = detail(
                title = "自定义标题",
                photos = photos,
                groups = listOf(
                    group("g1", label = "大理"),
                    group("g2", label = "大理"),
                    group("g3", label = null),
                ),
            ),
            zoneId = zone,
        )
        assertEquals("自定义标题", deduplicated.title)
        assertEquals(1, deduplicated.days.single().resolvedPlaceCount)

        val noneResolved = TripTimelineMapper.build(
            detail = detail(
                photos = photos,
                groups = listOf(group("g1"), group("g2"), group("g3")),
            ),
            zoneId = zone,
        )
        assertNull(noneResolved.days.single().resolvedPlaceCount)
    }

    private fun detail(
        title: String? = null,
        photos: List<TripDetailPhoto>,
        groups: List<PlaceGroupDetail>,
    ): TripDetail {
        val ordered = photos.sortedBy { it.takenAt }
        return TripDetail(
            id = "trip-1",
            title = title,
            startAt = ordered.first().takenAt,
            endAt = ordered.last().takenAt,
            photoCount = photos.size,
            dayCount = photos.map { it.dayKey }.distinct().size,
            photos = photos,
            placeGroups = groups.associateBy { it.id },
        )
    }

    private fun photo(
        mediaId: Long,
        localDateTime: String,
        placeGroupId: String?,
        locationSource: LocationSource,
    ): TripDetailPhoto {
        val takenAt = LocalDateTime.parse(localDateTime).atZone(zone).toInstant()
        return TripDetailPhoto(
            mediaId = mediaId,
            contentUri = "content://media/external/images/media/$mediaId",
            takenAt = takenAt,
            takenAtSource = "MEDIASTORE",
            dayKey = takenAt.atZone(zone).toLocalDate(),
            placeGroupId = placeGroupId,
            locationSource = locationSource,
            isScreenshot = false,
        )
    }

    private fun group(
        id: String,
        label: String? = null,
    ): PlaceGroupDetail {
        val around = LocalDateTime.parse("2026-10-03T09:00:00").atZone(zone).toInstant()
        return PlaceGroupDetail(
            id = id,
            dayKey = LocalDate.of(2026, 10, 3),
            startAt = around,
            endAt = around,
            representativeLat = 25.6,
            representativeLng = 100.2,
            cacheKey = "25.600,100.200",
            label = label,
            city = null,
            labelStatus = if (label == null) {
                PlaceLabelStatus.UNRESOLVED
            } else {
                PlaceLabelStatus.RESOLVED
            },
        )
    }
}
