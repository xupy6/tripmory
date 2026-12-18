package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import dev.tripmory.core.data.db.model.MapPhotoRow
import kotlinx.coroutines.flow.Flow

@Dao
interface MapDao {
    /**
     * Only exact GPS photos (real coordinates on the photo) in trips of the
     * current scan that are not hidden. Inferred/no-GPS photos are excluded.
     */
    @Query(
        """
        SELECT
            t.id AS tripId,
            p.mediaId AS mediaId,
            p.takenAtEpochMs AS takenAtEpochMs,
            p.latitude AS latitude,
            p.longitude AS longitude,
            tp.placeGroupId AS placeGroupId,
            p.contentUri AS contentUri
        FROM trip_photos tp
        INNER JOIN trips t ON t.id = tp.tripId
        INNER JOIN photos p ON p.mediaId = tp.mediaId
        LEFT JOIN hidden_trips h ON h.tripId = t.id
        WHERE h.tripId IS NULL
          AND p.hasGps = 1
          AND p.latitude IS NOT NULL
          AND p.longitude IS NOT NULL
        ORDER BY t.startAtEpochMs DESC, t.id ASC, p.takenAtEpochMs ASC, p.mediaId ASC
        """,
    )
    fun observeMapPhotoRows(): Flow<List<MapPhotoRow>>
}
