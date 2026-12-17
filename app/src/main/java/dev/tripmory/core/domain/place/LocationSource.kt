package dev.tripmory.core.domain.place

/**
 * How a photo's place association was obtained.
 */
enum class LocationSource {
    EXACT,
    INFERRED,
    UNKNOWN,
}
