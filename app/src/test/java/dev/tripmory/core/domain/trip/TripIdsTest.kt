package dev.tripmory.core.domain.trip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TripIdsTest {
    @Test
    fun knownInputProducesStableId() {
        assertEquals(
            "3bd482e70bc1c8b6b9b9965d50326c5dce3cb8cfb2a312baff1bd2b113caa0ab",
            TripIds.fromPhotoIds(listOf(1L, 2L, 3L)),
        )
    }

    @Test
    fun orderOfInputDoesNotMatter() {
        assertEquals(
            TripIds.fromPhotoIds(listOf(3L, 1L, 2L)),
            TripIds.fromPhotoIds(listOf(1L, 2L, 3L)),
        )
    }

    @Test
    fun duplicateIdsAreTreatedAsASet() {
        assertEquals(
            TripIds.fromPhotoIds(listOf(1L, 2L, 3L)),
            TripIds.fromPhotoIds(listOf(1L, 1L, 2L, 3L)),
        )
    }

    @Test
    fun differentMembershipChangesId() {
        assertNotEquals(
            TripIds.fromPhotoIds(listOf(1L, 2L, 3L)),
            TripIds.fromPhotoIds(listOf(1L, 2L, 4L)),
        )
    }

    @Test
    fun idIsLowercaseSha256Hex() {
        val id = TripIds.fromPhotoIds(listOf(42L))

        assertEquals(64, id.length)
        assertTrue(id.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun emptyMembershipIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            TripIds.fromPhotoIds(emptyList())
        }
    }
}
