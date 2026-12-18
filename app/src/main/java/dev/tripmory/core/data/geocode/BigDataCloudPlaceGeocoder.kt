package dev.tripmory.core.data.geocode

import dev.tripmory.core.data.location.PlaceGeocoder
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import dev.tripmory.core.domain.amap.GeocodeOutcome
import dev.tripmory.core.domain.amap.PlaceLabelSelector
import dev.tripmory.core.domain.amap.ReverseGeocodeInput
import dev.tripmory.core.domain.amap.SelectedPlaceLabel
import dev.tripmory.core.domain.geo.GeoPoint
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Keyless default reverse geocoder backed by the free BigDataCloud reverse
 * geocode API. It returns administrative names (city/district/street), not
 * POI names; AMap remains an optional upgrade for richer Chinese POI labels.
 */
@Singleton
class BigDataCloudPlaceGeocoder @Inject constructor() : PlaceGeocoder {
    override suspend fun reverseGeocode(point: GeoPoint): GeocodeOutcome = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(
                "https://api.bigdatacloud.net/data/reverse-geocode-client" +
                    "?latitude=${String.format(Locale.ROOT, "%.6f", point.latitude)}" +
                    "&longitude=${String.format(Locale.ROOT, "%.6f", point.longitude)}" +
                    "&localityLanguage=zh",
            )
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                return@withContext GeocodeOutcome.Failure(
                    kind = when (code) {
                        429 -> GeocodeFailureKind.QUOTA
                        408 -> GeocodeFailureKind.TIMEOUT
                        in 500..599 -> GeocodeFailureKind.SERVICE
                        else -> GeocodeFailureKind.SERVICE
                    },
                    errorCode = code,
                )
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            BigDataCloudParser.parse(body, point)
        } catch (e: CancellationException) {
            throw e
        } catch (_: SocketTimeoutException) {
            GeocodeOutcome.Failure(GeocodeFailureKind.TIMEOUT)
        } catch (_: IOException) {
            GeocodeOutcome.Failure(GeocodeFailureKind.NETWORK)
        } catch (_: Exception) {
            GeocodeOutcome.Failure(GeocodeFailureKind.UNKNOWN)
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        const val USER_AGENT = "Tripmory/0.1 (+https://github.com/xupy6/tripmory)"
        const val ATTRIBUTION = "BigDataCloud"
    }
}

internal object BigDataCloudParser {
    fun parse(body: String, point: GeoPoint): GeocodeOutcome {
        return try {
            val root = JSONObject(body)
            val city = root.cleanString("city")
            val province = root.cleanString("principalSubdivision")
            val locality = root.cleanString("locality")
            val country = root.cleanString("countryName")
            if (city == null && province == null && locality == null) {
                return GeocodeOutcome.Failure(GeocodeFailureKind.EMPTY)
            }

            val administrative = root.optJSONObject("localityInfo")
                ?.optJSONArray("administrative")
            var township: String? = null
            var townshipLevel = -1
            if (administrative != null) {
                for (i in 0 until administrative.length()) {
                    val item = administrative.optJSONObject(i) ?: continue
                    val name = item.cleanString("name") ?: continue
                    val level = item.optInt("adminLevel", -1)
                    if (level >= 7 && name != city && name != locality && name != province && name != country &&
                        level > townshipLevel
                    ) {
                        township = name
                        townshipLevel = level
                    }
                }
            }

            val selected = PlaceLabelSelector.select(
                ReverseGeocodeInput(
                    province = province,
                    city = city ?: province,
                    district = locality,
                    township = township,
                ),
            )
            if (selected != null) {
                GeocodeOutcome.Success(selected)
            } else {
                GeocodeOutcome.Failure(GeocodeFailureKind.EMPTY)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GeocodeOutcome.Failure(GeocodeFailureKind.UNKNOWN)
        }
    }

    private fun JSONObject.cleanString(key: String): String? =
        optString(key).trim().takeIf { it.isNotEmpty() && it != "null" }
}
