package dev.tripmory.core.domain.place

/**
 * Resolution state of a place group's display label. Grouping itself is local;
 * labels are filled by the geocoding slice later.
 */
enum class PlaceLabelStatus {
    UNRESOLVED,
    RESOLVED,
}
