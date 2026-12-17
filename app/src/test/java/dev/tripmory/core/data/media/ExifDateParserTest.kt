package dev.tripmory.core.data.media

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExifDateParserTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun parsesExifTimeUsingPhotoZoneWhenOffsetIsMissing() {
        val expected = LocalDateTime.of(2026, 10, 3, 10, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val actual = ExifDateParser.parseEpochMs(
            dateTimeOriginal = "2026:10:03 10:00:00",
            offsetTimeOriginal = null,
            zoneId = zone,
        )

        assertEquals(expected, actual)
    }

    @Test
    fun prefersOffsetTimeWhenPresent() {
        val expected = OffsetDateTime.of(
            2026,
            10,
            3,
            10,
            0,
            0,
            0,
            ZoneOffset.ofHours(8),
        ).toInstant().toEpochMilli()

        val actual = ExifDateParser.parseEpochMs(
            dateTimeOriginal = "2026:10:03 10:00:00",
            offsetTimeOriginal = "+08:00",
            zoneId = ZoneId.of("UTC"),
        )

        assertEquals(expected, actual)
    }

    @Test
    fun returnsNullForMissingOrMalformedExifTime() {
        assertNull(ExifDateParser.parseEpochMs(null, null, zone))
        assertNull(ExifDateParser.parseEpochMs("not-a-date", null, zone))
    }
}
