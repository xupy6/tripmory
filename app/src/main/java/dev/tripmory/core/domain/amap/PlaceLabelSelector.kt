package dev.tripmory.core.domain.amap

data class GeocodeAreaCandidate(
    val name: String?,
    val distanceMeters: Double?,
)

data class GeocodePointCandidate(
    val name: String?,
    val distanceMeters: Double?,
)

/**
 * AMap address fields plus nearby AOI/POI candidates. The data layer fills
 * these without leaking the AMap SDK into the domain.
 */
data class ReverseGeocodeInput(
    val province: String? = null,
    val city: String? = null,
    val district: String? = null,
    val township: String? = null,
    val aois: List<GeocodeAreaCandidate> = emptyList(),
    val pois: List<GeocodePointCandidate> = emptyList(),
)

data class SelectedPlaceLabel(
    val label: String,
    val city: String?,
    val district: String?,
)

/**
 * Implements docs/03-algorithm-design.md §3.3 priority:
 * nearest AOI/POI within the reliable radius, then township, district, and
 * finally city/province. Names are never synthesized from coordinates.
 */
object PlaceLabelSelector {
    const val DEFAULT_RELIABLE_RADIUS_METERS = 500.0

    fun select(
        input: ReverseGeocodeInput,
        reliableRadiusMeters: Double = DEFAULT_RELIABLE_RADIUS_METERS,
    ): SelectedPlaceLabel? {
        require(reliableRadiusMeters > 0.0 && reliableRadiusMeters.isFinite()) {
            "reliableRadiusMeters must be positive and finite"
        }

        val city = input.city.cleaned() ?: input.province.cleaned()
        val district = input.district.cleaned()

        val nearby = buildList {
            input.aois.forEach { candidate ->
                candidate.name.cleaned()?.let { name ->
                    candidate.distanceMeters?.takeIf { it.isValidDistance(reliableRadiusMeters) }?.let {
                        add(NearbyCandidate(name = name, distanceMeters = it, isArea = true))
                    }
                }
            }
            input.pois.forEach { candidate ->
                candidate.name.cleaned()?.let { name ->
                    candidate.distanceMeters?.takeIf { it.isValidDistance(reliableRadiusMeters) }?.let {
                        add(NearbyCandidate(name = name, distanceMeters = it, isArea = false))
                    }
                }
            }
        }.minWithOrNull(
            compareBy<NearbyCandidate> { it.distanceMeters }
                .thenBy { if (it.isArea) 0 else 1 }
                .thenBy { it.name },
        )
        if (nearby != null) {
            return SelectedPlaceLabel(label = nearby.name, city = city, district = district)
        }

        input.township.cleaned()?.let { township ->
            return SelectedPlaceLabel(label = township, city = city, district = district)
        }
        district?.let {
            return SelectedPlaceLabel(label = it, city = city, district = district)
        }
        city?.let {
            return SelectedPlaceLabel(label = it, city = it, district = district)
        }
        return null
    }

    private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun Double.isValidDistance(radiusMeters: Double): Boolean =
        isFinite() && this >= 0.0 && this <= radiusMeters

    private data class NearbyCandidate(
        val name: String,
        val distanceMeters: Double,
        val isArea: Boolean,
    )
}
