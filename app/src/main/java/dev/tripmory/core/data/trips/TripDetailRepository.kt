package dev.tripmory.core.data.trips

import dev.tripmory.core.data.db.dao.PlaceGroupDao
import dev.tripmory.core.data.db.dao.TripDao
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.core.domain.place.PlaceLabelStatus
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

@Singleton
class TripDetailRepository @Inject constructor(
    private val tripDao: TripDao,
    private val placeGroupDao: PlaceGroupDao,
) {
    fun observeTripDetail(tripId: String): Flow<TripDetail?> = combine(
        tripDao.observeTrip(tripId),
        tripDao.observeTripPhotos(tripId),
        placeGroupDao.observeForTrip(tripId),
    ) { trip, photos, groups ->
        trip?.let {
            TripDetail(
                id = trip.id,
                title = trip.title,
                startAt = Instant.ofEpochMilli(trip.startAtEpochMs),
                endAt = Instant.ofEpochMilli(trip.endAtEpochMs),
                photoCount = trip.photoCount,
                dayCount = trip.dayCount,
                photos = photos.map { row ->
                    TripDetailPhoto(
                        mediaId = row.mediaId,
                        contentUri = row.contentUri,
                        takenAt = Instant.ofEpochMilli(row.takenAtEpochMs),
                        takenAtSource = row.takenAtSource,
                        dayKey = LocalDate.parse(row.dayKey),
                        placeGroupId = row.placeGroupId,
                        locationSource = runCatching {
                            LocationSource.valueOf(row.locationSource)
                        }.getOrDefault(LocationSource.UNKNOWN),
                        isScreenshot = row.isScreenshot,
                        width = row.width,
                        height = row.height,
                    )
                },
                placeGroups = groups.associate { group ->
                    group.id to PlaceGroupDetail(
                        id = group.id,
                        dayKey = LocalDate.parse(group.dayKey),
                        startAt = Instant.ofEpochMilli(group.startAtEpochMs),
                        endAt = Instant.ofEpochMilli(group.endAtEpochMs),
                        representativeLat = group.representativeLat,
                        representativeLng = group.representativeLng,
                        cacheKey = group.cacheKey,
                        label = group.label,
                        city = group.city,
                        labelStatus = runCatching {
                            PlaceLabelStatus.valueOf(group.labelStatus)
                        }.getOrDefault(PlaceLabelStatus.UNRESOLVED),
                    )
                },
            )
        }
    }
}

data class TripDetail(
    val id: String,
    val title: String?,
    val startAt: Instant,
    val endAt: Instant,
    val photoCount: Int,
    val dayCount: Int,
    val photos: List<TripDetailPhoto>,
    val placeGroups: Map<String, PlaceGroupDetail>,
)

data class TripDetailPhoto(
    val mediaId: Long,
    val contentUri: String,
    val takenAt: Instant,
    val takenAtSource: String,
    val dayKey: LocalDate,
    val placeGroupId: String?,
    val locationSource: LocationSource,
    val isScreenshot: Boolean,
    val width: Int = 0,
    val height: Int = 0,
)

data class PlaceGroupDetail(
    val id: String,
    val dayKey: LocalDate,
    val startAt: Instant,
    val endAt: Instant,
    val representativeLat: Double,
    val representativeLng: Double,
    val cacheKey: String,
    val label: String?,
    val city: String?,
    val labelStatus: PlaceLabelStatus,
)
