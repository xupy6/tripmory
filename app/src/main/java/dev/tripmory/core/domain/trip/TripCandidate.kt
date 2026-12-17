package dev.tripmory.core.domain.trip

import java.time.Instant
import java.time.LocalDate

/**
 * A detected trip before it is persisted or enriched with place names.
 */
data class TripCandidate(
    val id: String,
    val photoIds: List<Long>,
    val startAt: Instant,
    val endAt: Instant,
    val dayKeys: Set<LocalDate>,
    val awayPhotoIds: Set<Long>,
)
