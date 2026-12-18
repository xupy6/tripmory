package dev.tripmory.core.domain.trip

import dev.tripmory.core.domain.place.PlaceLabelStatus
import java.time.LocalDate

/**
 * Input for resolving a trip's city-level title and primary place group. A
 * place group counts only after its geocoded label has resolved; unresolved
 * groups never contribute fake city names.
 */
data class TripPlaceGroupSummary(
    val groupId: String,
    val dayKey: LocalDate,
    val city: String?,
    val labelStatus: PlaceLabelStatus,
    val photoCount: Int,
)

data class TripPrimaryPlaceResolution(
    val title: String,
    val primaryPlaceGroupId: String,
)

object TripTitleResolver {
    /**
     * City selection follows docs/01-prd.md: most distinct days, then most
     * photos, then city name. The primary group is a deterministic
     * representative of the winning city (most photos, then earliest day,
     * then group ID).
     */
    fun resolve(
        groups: List<TripPlaceGroupSummary>,
        dayCount: Int,
    ): TripPrimaryPlaceResolution? {
        val resolvedGroups = groups.filter { group ->
            group.labelStatus == PlaceLabelStatus.RESOLVED &&
                !group.city.isNullOrBlank()
        }
        if (resolvedGroups.isEmpty()) return null

        val candidates = resolvedGroups.groupBy { it.city!!.trim() }.map { (city, members) ->
            val dayCountForCity = members.map { it.dayKey }.distinct().size
            val photoCountForCity = members.sumOf { it.photoCount }
            val primaryGroup = members.sortedWith(
                compareByDescending<TripPlaceGroupSummary> { it.photoCount }
                    .thenBy { it.dayKey }
                    .thenBy { it.groupId },
            ).first()
            CityCandidate(
                city = city,
                dayCount = dayCountForCity,
                photoCount = photoCountForCity,
                primaryPlaceGroupId = primaryGroup.groupId,
            )
        }

        val winner = candidates.minWithOrNull(
            compareByDescending<CityCandidate> { it.dayCount }
                .thenByDescending { it.photoCount }
                .thenBy { it.city },
        ) ?: return null

        return TripPrimaryPlaceResolution(
            title = TripTitleFormatter.resolvedTitle(winner.city, dayCount),
            primaryPlaceGroupId = winner.primaryPlaceGroupId,
        )
    }

    private data class CityCandidate(
        val city: String,
        val dayCount: Int,
        val photoCount: Int,
        val primaryPlaceGroupId: String,
    )
}
