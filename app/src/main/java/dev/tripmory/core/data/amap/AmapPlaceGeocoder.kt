package dev.tripmory.core.data.amap

import android.content.Context
import com.amap.api.services.core.AMapException
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.geocoder.GeocodeSearch
import com.amap.api.services.geocoder.RegeocodeAddress
import com.amap.api.services.geocoder.RegeocodeQuery
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.core.data.location.PlaceGeocoder
import dev.tripmory.core.domain.amap.GeocodeAreaCandidate
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import dev.tripmory.core.domain.amap.GeocodeOutcome
import dev.tripmory.core.domain.amap.GeocodePointCandidate
import dev.tripmory.core.domain.amap.PlaceLabelSelector
import dev.tripmory.core.domain.amap.ReverseGeocodeInput
import dev.tripmory.core.domain.geo.GeoMath
import dev.tripmory.core.domain.geo.GeoPoint
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class AmapPlaceGeocoder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val initializer: AmapSdkInitializer,
) : PlaceGeocoder {
    override suspend fun reverseGeocode(point: GeoPoint): GeocodeOutcome {
        return when (initializer.ensureInitialized()) {
            AmapInitResult.READY -> query(point)
            AmapInitResult.NOT_READY -> GeocodeOutcome.Failure(GeocodeFailureKind.NOT_READY)
            AmapInitResult.NEEDS_RESTART -> GeocodeOutcome.Failure(GeocodeFailureKind.NEEDS_RESTART)
            AmapInitResult.FAILED -> GeocodeOutcome.Failure(GeocodeFailureKind.UNKNOWN)
        }
    }

    private suspend fun query(point: GeoPoint): GeocodeOutcome = withContext(Dispatchers.IO) {
        try {
            val search = GeocodeSearch(context)
            val query = RegeocodeQuery(
                LatLonPoint(point.latitude, point.longitude),
                PlaceLabelSelector.DEFAULT_RELIABLE_RADIUS_METERS.toFloat(),
                GeocodeSearch.GPS,
            ).apply {
                // Without "all", AMap omits POIs/AOIs and label selection would
                // silently fall back to coarser address fields.
                extensions = GeocodeSearch.EXTENSIONS_ALL
            }
            val address = search.getFromLocation(query)
            val selected = PlaceLabelSelector.select(
                input = address.toInput(point),
                reliableRadiusMeters = PlaceLabelSelector.DEFAULT_RELIABLE_RADIUS_METERS,
            )
            if (selected != null) {
                GeocodeOutcome.Success(selected)
            } else {
                GeocodeOutcome.Failure(GeocodeFailureKind.EMPTY)
            }
        } catch (e: AMapException) {
            GeocodeOutcome.Failure(
                kind = AmapErrorClassifier.classify(e.errorCode),
                errorCode = e.errorCode,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GeocodeOutcome.Failure(GeocodeFailureKind.UNKNOWN)
        }
    }

    private fun RegeocodeAddress.toInput(point: GeoPoint): ReverseGeocodeInput =
        ReverseGeocodeInput(
            province = province,
            city = city,
            district = district,
            township = township,
            aois = aois.orEmpty().map { area ->
                GeocodeAreaCandidate(
                    name = area.aoiName,
                    distanceMeters = area.aoiCenterPoint?.let { center ->
                        GeoMath.haversineKm(
                            point,
                            GeoPoint(
                                latitude = center.latitude,
                                longitude = center.longitude,
                            ),
                        ) * 1_000.0
                    },
                )
            },
            pois = pois.orEmpty().map { poi ->
                GeocodePointCandidate(
                    name = poi.title,
                    distanceMeters = poi.distance.toDouble(),
                )
            },
        )
}
