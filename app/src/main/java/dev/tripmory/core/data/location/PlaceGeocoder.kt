package dev.tripmory.core.data.location

import dev.tripmory.core.domain.amap.GeocodeOutcome
import dev.tripmory.core.domain.geo.GeoPoint

/**
 * External reverse-geocoding boundary. Implementations must only make network
 * calls after the user has enabled the network geocoding consent; a configured
 * AMap key is optional, with a free keyless provider used by default.
 */
fun interface PlaceGeocoder {
    suspend fun reverseGeocode(point: GeoPoint): GeocodeOutcome
}
