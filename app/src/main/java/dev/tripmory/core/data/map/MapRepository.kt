package dev.tripmory.core.data.map

import dev.tripmory.core.data.db.TripmoryDatabase
import dev.tripmory.core.domain.geo.GeoMath
import dev.tripmory.core.domain.map.FootprintPoint
import dev.tripmory.core.domain.map.FootprintTrip
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class MapRepository @Inject constructor(
    private val database: TripmoryDatabase,
) {
    /**
     * Trips of the current scan that have at least one valid real-GPS photo,
     * in trip-list order. Invalid placeholders such as (0, 0) are ignored.
     */
    fun observeFootprint(): Flow<List<FootprintTrip>> =
        database.mapDao().observeMapPhotoRows()
            .map { rows ->
                rows.asSequence()
                    .filter { row -> GeoMath.isValidPhotoLocation(row.latitude, row.longitude) }
                    .groupBy { it.tripId }
                    .map { (tripId, tripRows) ->
                        FootprintTrip(
                            tripId = tripId,
                            points = tripRows.map { row ->
                                FootprintPoint(
                                    mediaId = row.mediaId,
                                    takenAt = Instant.ofEpochMilli(row.takenAtEpochMs),
                                    latitude = row.latitude,
                                    longitude = row.longitude,
                                    placeGroupId = row.placeGroupId,
                                    contentUri = row.contentUri,
                                )
                            },
                        )
                    }
            }
            .distinctUntilChanged()
}
