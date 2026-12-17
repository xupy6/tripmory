package dev.tripmory.core.data.trips

import dev.tripmory.core.data.db.dao.PlaceGroupDao
import dev.tripmory.core.data.db.dao.TripDao
import dev.tripmory.core.data.db.entity.TripEntity
import dev.tripmory.core.domain.place.PlaceLabelStatus
import dev.tripmory.core.domain.trip.TripPlaceGroupSummary
import dev.tripmory.core.domain.trip.TripTitleResolver
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Recomputes stored trip titles from resolved place groups. Unresolved groups
 * contribute nothing, so the title falls back to the date range when no city
 * is known.
 */
@Singleton
class TripTitleUpdater @Inject constructor(
    private val tripDao: TripDao,
    private val placeGroupDao: PlaceGroupDao,
) {
    suspend fun refreshAllTrips() {
        tripDao.getAllTrips().forEach { trip -> refreshTrip(trip) }
    }

    suspend fun refreshTrip(trip: TripEntity) {
        val groups = placeGroupDao.getForTrip(trip.id)
        val photoCounts = placeGroupDao.getPhotoCountsForTrip(trip.id)
            .associate { it.placeGroupId to it.photoCount }
        val summaries = groups.map { group ->
            TripPlaceGroupSummary(
                groupId = group.id,
                dayKey = LocalDate.parse(group.dayKey),
                city = group.city,
                labelStatus = runCatching {
                    PlaceLabelStatus.valueOf(group.labelStatus)
                }.getOrDefault(PlaceLabelStatus.UNRESOLVED),
                photoCount = photoCounts[group.id] ?: 0,
            )
        }
        val resolution = TripTitleResolver.resolve(
            groups = summaries,
            dayCount = trip.dayCount,
        )
        tripDao.updateTitle(
            tripId = trip.id,
            title = resolution?.title,
            primaryPlaceGroupId = resolution?.primaryPlaceGroupId,
        )
    }
}
