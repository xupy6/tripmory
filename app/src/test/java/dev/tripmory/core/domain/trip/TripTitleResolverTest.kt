package dev.tripmory.core.domain.trip

import dev.tripmory.core.domain.place.PlaceLabelStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripTitleResolverTest {
    @Test
    fun selectsCityWithMostDistinctDays() {
        val resolution = TripTitleResolver.resolve(
            groups = listOf(
                group("g1", "大理", day = 1, photos = 2),
                group("g2", "大理", day = 2, photos = 1),
                group("g3", "昆明", day = 1, photos = 8),
            ),
            dayCount = 3,
        )

        assertEquals("大理 · 3 天", resolution?.title)
        assertEquals("g1", resolution?.primaryPlaceGroupId)
    }

    @Test
    fun tiesBreakOnPhotoCountThenCityName() {
        val photoCountTieBreak = TripTitleResolver.resolve(
            groups = listOf(
                group("g1", "昆明", day = 1, photos = 1),
                group("g2", "大理", day = 1, photos = 5),
            ),
            dayCount = 2,
        )
        assertEquals("大理 · 2 天", photoCountTieBreak?.title)

        val nameTieBreak = TripTitleResolver.resolve(
            groups = listOf(
                group("g1", "昆明", day = 1, photos = 3),
                group("g2", "大理", day = 1, photos = 3),
            ),
            dayCount = 2,
        )
        assertEquals("大理 · 2 天", nameTieBreak?.title)
    }

    @Test
    fun primaryGroupForWinningCityUsesMostPhotosThenEarliestDayThenId() {
        val resolution = TripTitleResolver.resolve(
            groups = listOf(
                group("g-late", "大理", day = 2, photos = 5),
                group("g-early", "大理", day = 1, photos = 5),
                group("g-small", "大理", day = 1, photos = 1),
            ),
            dayCount = 2,
        )

        assertEquals("g-early", resolution?.primaryPlaceGroupId)
    }

    @Test
    fun ignoresUnresolvedOrBlankCityGroups() {
        assertNull(
            TripTitleResolver.resolve(
                groups = listOf(
                    group("g1", "大理", day = 1, photos = 2, status = PlaceLabelStatus.UNRESOLVED),
                    group("g2", "  ", day = 1, photos = 2),
                    group("g3", null, day = 1, photos = 2),
                ),
                dayCount = 2,
            ),
        )
    }

    private fun group(
        id: String,
        city: String?,
        day: Int,
        photos: Int,
        status: PlaceLabelStatus = PlaceLabelStatus.RESOLVED,
    ): TripPlaceGroupSummary = TripPlaceGroupSummary(
        groupId = id,
        dayKey = LocalDate.of(2026, 10, day),
        city = city,
        labelStatus = status,
        photoCount = photos,
    )
}
