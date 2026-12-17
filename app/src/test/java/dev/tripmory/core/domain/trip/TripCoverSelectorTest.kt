package dev.tripmory.core.domain.trip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripCoverSelectorTest {
    @Test
    fun picksFirstNonScreenshotPhoto() {
        val cover = TripCoverSelector.selectCover(
            photoIds = listOf(1L, 2L, 3L),
            screenshotPhotoIds = setOf(1L, 3L),
        )

        assertEquals(2L, cover)
    }

    @Test
    fun fallsBackToFirstPhotoWhenAllAreScreenshots() {
        val cover = TripCoverSelector.selectCover(
            photoIds = listOf(7L, 8L),
            screenshotPhotoIds = setOf(7L, 8L),
        )

        assertEquals(7L, cover)
    }

    @Test
    fun returnsNullForEmptyTrip() {
        assertNull(TripCoverSelector.selectCover(emptyList(), emptySet()))
    }
}
