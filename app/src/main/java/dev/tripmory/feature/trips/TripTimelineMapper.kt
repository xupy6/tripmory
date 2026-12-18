package dev.tripmory.feature.trips

import dev.tripmory.core.data.trips.PlaceGroupDetail
import dev.tripmory.core.data.trips.TripDetail
import dev.tripmory.core.data.trips.TripDetailPhoto
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.core.domain.trip.TripTitleFormatter
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PhotoUi(
    val mediaId: Long,
    val contentUri: String,
    val timeLabel: String,
    val dateTimeLabel: String,
    val locationSource: LocationSource,
    val placeLabel: String?,
)

data class PlaceGroupUi(
    val key: String,
    val placeGroupId: String?,
    val label: String?,
    val isUnknownLocation: Boolean,
    val gpsCoordinates: String?,
    val timeRangeLabel: String,
    val photoCount: Int,
    val photos: List<PhotoUi>,
)

data class DayUi(
    val dayKey: LocalDate,
    val dayNumber: Int,
    val photoCount: Int,
    val firstPhotoTime: String,
    val lastPhotoTime: String,
    val resolvedPlaceCount: Int?,
    val groups: List<PlaceGroupUi>,
)

data class TripDetailUi(
    val title: String,
    val dayCount: Int,
    val photoCount: Int,
    val days: List<DayUi>,
)

/**
 * Builds the day timeline and photo groups from the persisted trip detail.
 * Kept pure so grouping, fallback labels and summary counts can be unit-tested.
 */
internal object TripTimelineMapper {
    fun build(detail: TripDetail, zoneId: ZoneId): TripDetailUi {
        val title = detail.title ?: TripTitleFormatter.fallbackTitle(
            startAt = detail.startAt,
            endAt = detail.endAt,
            zoneId = zoneId,
        )
        val days = detail.photos
            .groupBy { it.dayKey }
            .toSortedMap()
            .entries
            .mapIndexed { index, (dayKey, dayPhotos) ->
                buildDay(
                    dayKey = dayKey,
                    dayNumber = index + 1,
                    dayPhotos = dayPhotos,
                    placeGroups = detail.placeGroups,
                    zoneId = zoneId,
                )
            }

        return TripDetailUi(
            title = title,
            dayCount = detail.dayCount,
            photoCount = detail.photoCount,
            days = days,
        )
    }

    private fun buildDay(
        dayKey: LocalDate,
        dayNumber: Int,
        dayPhotos: List<TripDetailPhoto>,
        placeGroups: Map<String, PlaceGroupDetail>,
        zoneId: ZoneId,
    ): DayUi {
        val sorted = dayPhotos.sortedWith(
            compareBy<TripDetailPhoto> { it.takenAt }.thenBy { it.mediaId },
        )
        val groups = buildGroups(
            dayKey = dayKey,
            sortedPhotos = sorted,
            placeGroups = placeGroups,
            zoneId = zoneId,
        )
        val resolvedPlaceCount = groups
            .mapNotNull { it.label }
            .distinct()
            .size
            .takeIf { it > 0 }

        return DayUi(
            dayKey = dayKey,
            dayNumber = dayNumber,
            photoCount = sorted.size,
            firstPhotoTime = sorted.first().takenAt.atZone(zoneId).format(TIME_FORMAT),
            lastPhotoTime = sorted.last().takenAt.atZone(zoneId).format(TIME_FORMAT),
            resolvedPlaceCount = resolvedPlaceCount,
            groups = groups,
        )
    }

    private fun buildGroups(
        dayKey: LocalDate,
        sortedPhotos: List<TripDetailPhoto>,
        placeGroups: Map<String, PlaceGroupDetail>,
        zoneId: ZoneId,
    ): List<PlaceGroupUi> {
        val photosBySection = linkedMapOf<String, MutableList<TripDetailPhoto>>()
        for (photo in sortedPhotos) {
            val key = photo.placeGroupId ?: "$UNKNOWN_SECTION_PREFIX$dayKey"
            photosBySection.getOrPut(key) { mutableListOf() }.add(photo)
        }

        return photosBySection.map { (key, members) ->
            val placeGroupId = members.first().placeGroupId
            val placeGroup = placeGroupId?.let { placeGroups[it] }
            val photos = members.map { photo ->
                PhotoUi(
                    mediaId = photo.mediaId,
                    contentUri = photo.contentUri,
                    timeLabel = photo.takenAt.atZone(zoneId).format(TIME_FORMAT),
                    dateTimeLabel = photo.takenAt.atZone(zoneId).format(DATE_TIME_FORMAT),
                    locationSource = photo.locationSource,
                    placeLabel = placeGroup?.label,
                )
            }
            PlaceGroupUi(
                key = key,
                placeGroupId = placeGroupId,
                label = placeGroup?.label,
                isUnknownLocation = placeGroupId == null,
                gpsCoordinates = placeGroup?.let {
                    String.format(
                        Locale.ROOT,
                        "%.4f, %.4f",
                        it.representativeLat,
                        it.representativeLng,
                    )
                },
                timeRangeLabel = timeRangeLabel(members, zoneId),
                photoCount = photos.size,
                photos = photos,
            )
        }
    }

    private fun timeRangeLabel(
        photos: List<TripDetailPhoto>,
        zoneId: ZoneId,
    ): String {
        val start = photos.first().takenAt.atZone(zoneId).format(TIME_FORMAT)
        val end = photos.last().takenAt.atZone(zoneId).format(TIME_FORMAT)
        return if (start == end) start else "$start–$end"
    }

    private const val UNKNOWN_SECTION_PREFIX = "unknown:"
    private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val DATE_TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.ROOT)
}
