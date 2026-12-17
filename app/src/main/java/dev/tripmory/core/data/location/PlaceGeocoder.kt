package dev.tripmory.core.data.location

import dev.tripmory.core.domain.amap.GeocodeOutcome
import dev.tripmory.core.domain.geo.GeoPoint

/**
 * External reverse-geocoding boundary. Implementations must obtain user
 * consent and use the user's key before making network calls.
 */
fun interface PlaceGeocoder {
    suspend fun reverseGeocode(point: GeoPoint): GeocodeOutcome
}
