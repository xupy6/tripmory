package dev.tripmory.core.domain.place

/**
 * Parameters for docs/03-algorithm-design.md §3.
 */
data class PlaceGroupingParams(
    val placeRadiusMeters: Double = 500.0,
    val inferenceWindowMinutes: Long = 120,
    val cacheKeyDecimals: Int = 3,
)
