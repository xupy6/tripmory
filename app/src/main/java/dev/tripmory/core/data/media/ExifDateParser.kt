package dev.tripmory.core.data.media

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Parses EXIF DateTimeOriginal strings. EXIF stores local camera time; the
 * optional OffsetTimeOriginal disambiguates the offset when present.
 */
object ExifDateParser {
    private val formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.ROOT)

    fun parseEpochMs(
        dateTimeOriginal: String?,
        offsetTimeOriginal: String?,
        zoneId: ZoneId,
    ): Long? {
        val rawDate = dateTimeOriginal?.trim().orEmpty()
        if (rawDate.isEmpty()) return null

        val localDateTime = try {
            LocalDateTime.parse(rawDate, formatter)
        } catch (_: DateTimeParseException) {
            return null
        }

        val offset = offsetTimeOriginal
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { raw ->
                try {
                    ZoneOffset.of(raw)
                } catch (_: RuntimeException) {
                    null
                }
            }

        return if (offset != null) {
            OffsetDateTime.of(localDateTime, offset).toInstant().toEpochMilli()
        } else {
            localDateTime.atZone(zoneId).toInstant().toEpochMilli()
        }
    }
}
