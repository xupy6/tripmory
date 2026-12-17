package dev.tripmory.core.domain.trip

import java.security.MessageDigest

object TripIds {
    /**
     * Stable, order-independent ID for a set of trip member photos.
     * The version prefix is part of the design (see docs/03-algorithm-design.md).
     */
    fun fromPhotoIds(photoIds: Collection<Long>): String {
        require(photoIds.isNotEmpty()) { "A trip must contain at least one photo" }

        val payload = photoIds.distinct().sorted().joinToString(",")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("v1:$payload".toByteArray(Charsets.UTF_8))

        return buildString(digest.size * 2) {
            digest.forEach { byte ->
                append(byte.toInt().and(0xff).toString(16).padStart(2, '0'))
            }
        }
    }
}
