package dev.tripmory.core.domain.trip

/**
 * Tunable thresholds for trip detection. See docs/03-algorithm-design.md §2.8.
 */
data class TripDetectionParams(
    val homeRadiusKm: Double = 50.0,
    val homeGridDeg: Double = 0.25,
    val homeMinDays: Int = 3,
    val homeMinSpanDays: Int = 14,
    val tripBreakHours: Long = 24,
    val tripMinPhotos: Int = 2,
)
