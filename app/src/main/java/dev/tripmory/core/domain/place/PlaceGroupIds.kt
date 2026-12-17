package dev.tripmory.core.domain.place

import java.security.MessageDigest
import java.time.LocalDate

object PlaceGroupIds {
    /**
     * Stable ID for a GPS-defined place group. The version prefix and member
     * set follow the same idea as TripIds, with tripId/day as namespaces.
     */
    fun from(
        tripId: String,
        dayKey: LocalDate,
        gpsPhotoIds: Collection<Long>,
    ): String {
        require(gpsPhotoIds.isNotEmpty()) { "A place group must contain at least one GPS photo" }

        val payload = "place-v1:$tripId:$dayKey:" +
            gpsPhotoIds.distinct().sorted().joinToString(",")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))

        return buildString(digest.size * 2) {
            digest.forEach { byte ->
                append(byte.toInt().and(0xff).toString(16).padStart(2, '0'))
            }
        }
    }
}
