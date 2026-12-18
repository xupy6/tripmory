package dev.tripmory.core.data.location

import androidx.room.withTransaction
import dev.tripmory.core.data.db.TripmoryDatabase
import dev.tripmory.core.data.db.entity.LocationCacheEntity
import dev.tripmory.core.data.db.entity.PlaceGroupEntity
import dev.tripmory.core.data.trips.TripTitleUpdater
import dev.tripmory.core.domain.amap.SelectedPlaceLabel
import dev.tripmory.core.domain.geo.GeoPoint
import dev.tripmory.core.domain.place.PlaceLabelStatus
import javax.inject.Inject
import javax.inject.Singleton

data class UnresolvedPlaceGroup(
    val id: String,
    val tripId: String,
    val cacheKey: String,
    val representative: GeoPoint,
)

data class CachedPlaceLabel(
    val label: String,
    val city: String?,
    val district: String?,
)

/**
 * Database boundary for place enrichment. Every write re-checks the current
 * scan token inside the same transaction so an old localization job can never
 * overwrite a newer scan result.
 */
@Singleton
class LocationEnrichmentRepository @Inject constructor(
    private val database: TripmoryDatabase,
    private val tripTitleUpdater: TripTitleUpdater,
) {
    suspend fun currentScanToken(): Long? =
        database.scanMetaDao().get()?.completedAtMs

    suspend fun unresolvedGroups(): List<UnresolvedPlaceGroup> =
        database.placeGroupDao().getUnresolved().map { group -> group.toSnapshot() }

    suspend fun findCached(cacheKey: String): CachedPlaceLabel? =
        database.locationCacheDao().find(cacheKey)?.let { entry ->
            CachedPlaceLabel(label = entry.label, city = entry.city, district = entry.district)
        }

    suspend fun applyResolvedGroup(
        scanToken: Long,
        groupId: String,
        cacheKey: String,
        place: SelectedPlaceLabel,
        fetchedAtEpochMs: Long?,
    ): Boolean = database.withTransaction {
        if (currentScanToken() != scanToken) return@withTransaction false

        if (fetchedAtEpochMs != null) {
            database.locationCacheDao().upsert(
                LocationCacheEntity(
                    cacheKey = cacheKey,
                    label = place.label,
                    city = place.city,
                    district = place.district,
                    fetchedAtEpochMs = fetchedAtEpochMs,
                ),
            )
        }
        database.placeGroupDao().updateLabel(
            groupId = groupId,
            label = place.label,
            city = place.city,
            labelStatus = PlaceLabelStatus.RESOLVED.name,
        )
        true
    }

    suspend fun refreshTripTitles(scanToken: Long): Boolean = database.withTransaction {
        if (currentScanToken() != scanToken) return@withTransaction false
        tripTitleUpdater.refreshAllTrips()
        true
    }

    private fun PlaceGroupEntity.toSnapshot(): UnresolvedPlaceGroup = UnresolvedPlaceGroup(
        id = id,
        tripId = tripId,
        cacheKey = cacheKey,
        representative = GeoPoint(
            latitude = representativeLat,
            longitude = representativeLng,
        ),
    )
}
