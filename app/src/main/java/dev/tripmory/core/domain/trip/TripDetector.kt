package dev.tripmory.core.domain.trip

import dev.tripmory.core.domain.geo.GeoMath
import dev.tripmory.core.domain.geo.GeoPoint
import dev.tripmory.core.domain.photo.PhotoSignal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.floor

/**
 * Pure trip detection per docs/03-algorithm-design.md §2.
 *
 * All calendar-day decisions use [zoneId]; v0.1 intentionally does not try to
 * infer a different time zone for each photo.
 */
class TripDetector(
    private val zoneId: ZoneId,
    private val params: TripDetectionParams = TripDetectionParams(),
) {
    private val breakDuration: Duration = Duration.ofHours(params.tripBreakHours)

    init {
        require(params.homeRadiusKm > 0.0) { "homeRadiusKm must be positive" }
        require(params.homeGridDeg > 0.0) { "homeGridDeg must be positive" }
        require(params.homeMinDays >= 1) { "homeMinDays must be at least 1" }
        require(params.homeMinSpanDays >= 0) { "homeMinSpanDays must not be negative" }
        require(params.tripBreakHours > 0) { "tripBreakHours must be positive" }
        require(params.tripMinPhotos >= 1) { "tripMinPhotos must be at least 1" }
    }

    /**
     * Detect trips from [photos], sorted by start time descending.
     */
    fun detect(photos: List<PhotoSignal>): List<TripCandidate> {
        if (photos.isEmpty()) return emptyList()

        val ordered = photos.sortedWith(
            compareBy<PhotoSignal> { it.takenAt }.thenBy { it.mediaId },
        )
        val gpsPhotos = ordered.mapNotNull { signal ->
            gpsPoint(signal)?.let { point ->
                GpsPhoto(
                    signal = signal,
                    point = point,
                    localDate = signal.takenAt.atZone(zoneId).toLocalDate(),
                )
            }
        }

        val homeBase = inferHomeBase(gpsPhotos)
        val rawTrips = if (homeBase != null) {
            splitWithHomeBase(ordered, gpsPhotos, homeBase)
        } else {
            splitByTimeGap(ordered)
        }

        return rawTrips
            .mapNotNull(::buildCandidate)
            .sortedWith(
                compareByDescending<TripCandidate> { it.startAt }
                    .thenByDescending { it.endAt }
                    .thenBy { it.id },
            )
    }

    /**
     * Inferred home base, exposed for diagnostics and focused tests.
     * Returns null when the inputs do not meet the home-base thresholds.
     */
    internal fun inferHomeBase(photos: List<PhotoSignal>): HomeBase? {
        val gpsPhotos = photos.mapNotNull { signal ->
            gpsPoint(signal)?.let { point ->
                GpsPhoto(
                    signal = signal,
                    point = point,
                    localDate = signal.takenAt.atZone(zoneId).toLocalDate(),
                )
            }
        }
        return inferHomeBase(gpsPhotos)
    }

    private fun inferHomeBase(gpsPhotos: List<GpsPhoto>): HomeBase? {
        if (gpsPhotos.isEmpty()) return null

        val cells = LinkedHashSet<Cell>()
        for (photo in gpsPhotos) {
            val cellLat = floor(photo.point.latitude / params.homeGridDeg).toInt()
            val cellLng = floor(photo.point.longitude / params.homeGridDeg).toInt()
            for (deltaLat in -1..1) {
                for (deltaLng in -1..1) {
                    cells += Cell(cellLat + deltaLat, cellLng + deltaLng)
                }
            }
        }

        val candidates = cells.mapNotNull { cell ->
            val center = GeoPoint(
                latitude = (cell.latIndex + 0.5) * params.homeGridDeg,
                longitude = (cell.lngIndex + 0.5) * params.homeGridDeg,
            )
            if (!isValidPoint(center)) return@mapNotNull null

            val within = gpsPhotos.filter {
                GeoMath.haversineKm(center, it.point) <= params.homeRadiusKm
            }
            if (within.isEmpty()) return@mapNotNull null

            val dates = within.map { it.localDate }
            val dayCount = dates.distinct().size
            val spanDays = ChronoUnit.DAYS.between(dates.min(), dates.max())
            val averageDistanceKm = within.sumOf { GeoMath.haversineKm(center, it.point) } /
                within.size.toDouble()

            HomeCandidate(
                center = center,
                points = within,
                dayCount = dayCount,
                spanDays = spanDays,
                averageDistanceKm = averageDistanceKm,
            )
        }

        val best = candidates.minWithOrNull(
            compareByDescending<HomeCandidate> { it.dayCount }
                .thenBy { it.averageDistanceKm }
                .thenBy { it.center.latitude }
                .thenBy { it.center.longitude },
        ) ?: return null

        if (best.dayCount < params.homeMinDays || best.spanDays < params.homeMinSpanDays) {
            return null
        }

        return HomeBase(
            latitude = median(best.points.map { it.point.latitude }),
            longitude = median(best.points.map { it.point.longitude }),
        )
    }

    private fun splitWithHomeBase(
        ordered: List<PhotoSignal>,
        gpsPhotos: List<GpsPhoto>,
        homeBase: HomeBase,
    ): List<RawTrip> {
        val homePoint = GeoPoint(homeBase.latitude, homeBase.longitude)
        val homePhotoIds = gpsPhotos
            .filter { GeoMath.haversineKm(homePoint, it.point) <= params.homeRadiusKm }
            .map { it.signal.mediaId }
            .toSet()

        val seeds = mutableListOf<MutableList<PhotoSignal>>()
        var current: MutableList<PhotoSignal>? = null
        var lastAwayAt: Instant? = null

        f@ for (gpsPhoto in gpsPhotos) {
            if (gpsPhoto.signal.mediaId in homePhotoIds) {
                current?.let { seeds += it }
                current = null
                lastAwayAt = null
                continue@f
            }

            val startsNewTrip = current == null ||
                lastAwayAt == null ||
                Duration.between(lastAwayAt, gpsPhoto.signal.takenAt) > breakDuration
            if (startsNewTrip) {
                current?.let { seeds += it }
                current = mutableListOf()
            }
            current!!.add(gpsPhoto.signal)
            lastAwayAt = gpsPhoto.signal.takenAt
        }
        current?.let { seeds += it }

        return seeds.map { seed ->
            val firstAt = seed.first().takenAt
            val lastAt = seed.last().takenAt
            RawTrip(
                members = ordered.filter { signal ->
                    signal.takenAt >= firstAt &&
                        signal.takenAt <= lastAt &&
                        signal.mediaId !in homePhotoIds
                },
                awayPhotoIds = seed.mapTo(mutableSetOf()) { it.mediaId },
            )
        }
    }

    private fun splitByTimeGap(ordered: List<PhotoSignal>): List<RawTrip> {
        val trips = mutableListOf<RawTrip>()
        var current = mutableListOf<PhotoSignal>()
        var lastAt: Instant? = null

        for (signal in ordered) {
            if (lastAt != null && Duration.between(lastAt, signal.takenAt) > breakDuration) {
                trips += RawTrip(members = current, awayPhotoIds = emptySet())
                current = mutableListOf()
            }
            current.add(signal)
            lastAt = signal.takenAt
        }
        if (current.isNotEmpty()) {
            trips += RawTrip(members = current, awayPhotoIds = emptySet())
        }
        return trips
    }

    private fun buildCandidate(raw: RawTrip): TripCandidate? {
        if (raw.members.size < params.tripMinPhotos) return null

        val photoIds = raw.members.map { it.mediaId }
        val memberIds = photoIds.toSet()
        return TripCandidate(
            id = TripIds.fromPhotoIds(photoIds),
            photoIds = photoIds,
            startAt = raw.members.first().takenAt,
            endAt = raw.members.last().takenAt,
            dayKeys = raw.members.map { it.takenAt.atZone(zoneId).toLocalDate() }.toSet(),
            awayPhotoIds = raw.awayPhotoIds.intersect(memberIds),
        )
    }

    private fun gpsPoint(signal: PhotoSignal): GeoPoint? {
        val latitude = signal.latitude ?: return null
        val longitude = signal.longitude ?: return null
        val point = GeoPoint(latitude = latitude, longitude = longitude)
        return point.takeIf(::isValidPoint)
    }

    private fun isValidPoint(point: GeoPoint): Boolean =
        point.latitude.isFinite() &&
            point.longitude.isFinite() &&
            point.latitude in -90.0..90.0 &&
            point.longitude in -180.0..180.0

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[middle]
        } else {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        }
    }

    private data class Cell(val latIndex: Int, val lngIndex: Int)

    private data class GpsPhoto(
        val signal: PhotoSignal,
        val point: GeoPoint,
        val localDate: LocalDate,
    )

    private data class RawTrip(
        val members: List<PhotoSignal>,
        val awayPhotoIds: Set<Long>,
    )

    private data class HomeCandidate(
        val center: GeoPoint,
        val points: List<GpsPhoto>,
        val dayCount: Int,
        val spanDays: Long,
        val averageDistanceKm: Double,
    )
}
