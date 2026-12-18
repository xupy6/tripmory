package dev.tripmory.core.data.geocode

import dev.tripmory.core.data.amap.AmapPlaceGeocoder
import dev.tripmory.core.data.location.PlaceGeocoder
import dev.tripmory.core.data.settings.AmapSettingsRepository
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import dev.tripmory.core.domain.amap.GeocodeOutcome
import dev.tripmory.core.domain.geo.GeoPoint
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves place names without requiring any user-supplied key: the free
 * BigDataCloud API is the default, and a configured AMap key is an optional
 * upgrade for richer Chinese POI names. Coordinates leave the device only
 * after the user has enabled the network geocoding consent.
 */
@Singleton
class DefaultPlaceGeocoder @Inject constructor(
    private val amap: AmapPlaceGeocoder,
    private val free: BigDataCloudPlaceGeocoder,
    private val settings: AmapSettingsRepository,
) : PlaceGeocoder {
    override suspend fun reverseGeocode(point: GeoPoint): GeocodeOutcome {
        if (!settings.isConsentGranted()) {
            return GeocodeOutcome.Failure(GeocodeFailureKind.NOT_READY)
        }
        if (settings.isReady()) {
            val amapOutcome = amap.reverseGeocode(point)
            if (amapOutcome is GeocodeOutcome.Success) return amapOutcome
        }
        return free.reverseGeocode(point)
    }
}
