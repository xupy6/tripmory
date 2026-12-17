package dev.tripmory.core.domain.place

import dev.tripmory.core.domain.geo.GeoMath
import dev.tripmory.core.domain.geo.GeoPoint
import dev.tripmory.core.domain.photo.PhotoSignal
import dev.tripmory.core.domain.trip.TripCandidate
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure place grouping and no-GPS inference per docs/03-algorithm-design.md §3.
 */
class PlaceGrouper(
    private val zoneId: ZoneId,
    private val params: PlaceGroupingParams = PlaceGroupingParams(),
) {
    init {
        require(params.placeRadiusMeters > 0.0) { "placeRadiusMeters must be positive" }
        require(params.inferenceWindowMinutes >= 0) {
            "inferenceWindowMinutes must not be negative"
        }
        require(params.cacheKeyDecimals in 0..6) { "cacheKeyDecimals must be between 0 and 6" }
    }

    /**
     * Group GPS photos into per-day, continuously-visited places, then attach
     * no-GPS photos to the nearest GPS group within the inference window.
     */
    fun group(trip: TripCandidate, photos: List<PhotoSignal>): TripPlaceResult {
        val byId = photos.associateBy { it.mediaId }
        val signals = trip.photoIds
            .mapNotNull { byId[it] }
            .sortedWith(compareBy<PhotoSignal> { it.takenAt }.thenBy { it.mediaId })
        if (signals.isEmpty()) {
            return TripPlaceResult(tripId = trip.id, groups = emptyList(), photoLocations = emptyList())
        }

        val gpsPhotos = signals.mapNotNull { signal ->
            gpsPoint(signal)?.let { point ->
                GpsPhoto(
                    signal = signal,
                    point = point,
                    localDate = signal.takenAt.atZone(zoneId).toLocalDate(),
                )
            }
        }

        val rawGroups = buildRawGroups(gpsPhotos)

        val workingGroups = rawGroups.map { raw ->
            WorkingGroup(
                id = PlaceGroupIds.from(
                    tripId = trip.id,
                    dayKey = raw.dayKey,
                    gpsPhotoIds = raw.gpsPhotos.map { it.signal.mediaId },
                ),
                dayKey = raw.dayKey,
                gpsPhotos = raw.gpsPhotos,
            )
        }

        val groupByMediaId = mutableMapOf<Long, String>()
        val associated = linkedMapOf<String, MutableList<PhotoSignal>>()
        for (group in workingGroups) {
            associated[group.id] = mutableListOf()
            for (gpsPhoto in group.gpsPhotos) {
                groupByMediaId[gpsPhoto.signal.mediaId] = group.id
                associated.getValue(group.id).add(gpsPhoto.signal)
            }
        }

        val locations = linkedMapOf<Long, PhotoLocation>()
        for (gpsPhoto in gpsPhotos) {
            locations[gpsPhoto.signal.mediaId] = PhotoLocation(
                mediaId = gpsPhoto.signal.mediaId,
                placeGroupId = groupByMediaId[gpsPhoto.signal.mediaId],
                locationSource = LocationSource.EXACT,
            )
        }

        val inferenceWindow = Duration.ofMinutes(params.inferenceWindowMinutes)
        val gpsMediaIds = gpsPhotos.mapTo(mutableSetOf()) { it.signal.mediaId }
        for (signal in signals) {
            if (signal.mediaId in gpsMediaIds) continue

            val nearest = gpsPhotos.minWithOrNull(
                compareBy<GpsPhoto> {
                    Duration.between(it.signal.takenAt, signal.takenAt).abs()
                }
                    .thenBy { it.signal.takenAt }
                    .thenBy { it.signal.mediaId },
            )

            if (nearest != null &&
                Duration.between(nearest.signal.takenAt, signal.takenAt).abs() <= inferenceWindow
            ) {
                val groupId = groupByMediaId.getValue(nearest.signal.mediaId)
                associated.getValue(groupId).add(signal)
                locations[signal.mediaId] = PhotoLocation(
                    mediaId = signal.mediaId,
                    placeGroupId = groupId,
                    locationSource = LocationSource.INFERRED,
                )
            } else {
                locations[signal.mediaId] = PhotoLocation(
                    mediaId = signal.mediaId,
                    placeGroupId = null,
                    locationSource = LocationSource.UNKNOWN,
                )
            }
        }

        val candidates = workingGroups.map { group ->
            val members = associated.getValue(group.id)
                .sortedWith(compareBy<PhotoSignal> { it.takenAt }.thenBy { it.mediaId })
            val representative = representativePoint(group.gpsPhotos)

            PlaceGroupCandidate(
                id = group.id,
                tripId = trip.id,
                dayKey = group.dayKey,
                gpsPhotoIds = group.gpsPhotos.map { it.signal.mediaId },
                photoIds = members.map { it.mediaId },
                startAt = members.first().takenAt,
                endAt = members.last().takenAt,
                representative = representative,
                cacheKey = LocationCacheKey.from(
                    latitude = representative.latitude,
                    longitude = representative.longitude,
                    decimals = params.cacheKeyDecimals,
                ),
            )
        }.sortedWith(
            compareBy<PlaceGroupCandidate> { it.dayKey }
                .thenBy { it.startAt }
                .thenBy { it.id },
        )

        return TripPlaceResult(
            tripId = trip.id,
            groups = candidates,
            photoLocations = signals.map { signal ->
                locations[signal.mediaId] ?: PhotoLocation(
                    mediaId = signal.mediaId,
                    placeGroupId = null,
                    locationSource = LocationSource.UNKNOWN,
                )
            },
        )
    }

    private fun buildRawGroups(gpsPhotos: List<GpsPhoto>): List<RawGroup> {
        val rawGroups = mutableListOf<RawGroup>()
        val groupedByDay = gpsPhotos.groupBy { it.localDate }.toSortedMap()

        for ((dayKey, dayPhotos) in groupedByDay) {
            val ordered = dayPhotos.sortedWith(
                compareBy<GpsPhoto> { it.signal.takenAt }.thenBy { it.signal.mediaId },
            )
            var current: RawGroup? = null
            var previous: GpsPhoto? = null

            for (gpsPhoto in ordered) {
                val startsNewGroup = current == null ||
                    previous == null ||
                    GeoMath.haversineKm(previous.point, gpsPhoto.point) * 1_000.0 > params.placeRadiusMeters
                if (startsNewGroup) {
                    current = RawGroup(dayKey = dayKey, gpsPhotos = mutableListOf())
                    rawGroups += current
                }
                current!!.gpsPhotos += gpsPhoto
                previous = gpsPhoto
            }
        }

        return rawGroups
    }

    private fun representativePoint(gpsPhotos: List<GpsPhoto>): GeoPoint {
        val center = GeoPoint(
            latitude = median(gpsPhotos.map { it.point.latitude }),
            longitude = median(gpsPhotos.map { it.point.longitude }),
        )
        val representative = gpsPhotos.minWithOrNull(
            compareBy<GpsPhoto> { GeoMath.haversineKm(center, it.point) }
                .thenBy { it.signal.takenAt }
                .thenBy { it.signal.mediaId },
        ) ?: error("A place group must contain at least one GPS photo")
        return representative.point
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[middle]
        } else {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        }
    }

    private fun gpsPoint(signal: PhotoSignal): GeoPoint? {
        val latitude = signal.latitude ?: return null
        val longitude = signal.longitude ?: return null
        if (!latitude.isFinite() || !longitude.isFinite()) return null
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
        return GeoPoint(latitude = latitude, longitude = longitude)
    }

    private data class GpsPhoto(
        val signal: PhotoSignal,
        val point: GeoPoint,
        val localDate: LocalDate,
    )

    private class RawGroup(
        val dayKey: LocalDate,
        val gpsPhotos: MutableList<GpsPhoto>,
    )

    private data class WorkingGroup(
        val id: String,
        val dayKey: LocalDate,
        val gpsPhotos: List<GpsPhoto>,
    )
}
