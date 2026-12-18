package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.tripmory.core.data.db.entity.TripEntity
import dev.tripmory.core.data.db.entity.TripPhotoEntity
import dev.tripmory.core.data.db.model.TripCardRow
import dev.tripmory.core.data.db.model.TripDetailPhotoRow
import dev.tripmory.core.data.db.model.TripPreviewPhotoRow
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Query(
        """
        SELECT t.id AS id,
               t.startAtEpochMs AS startAtEpochMs,
               t.endAtEpochMs AS endAtEpochMs,
               t.photoCount AS photoCount,
               t.dayCount AS dayCount,
               t.title AS title,
               t.coverPhotoId AS coverPhotoId,
               p.contentUri AS coverContentUri,
               (
                   SELECT COUNT(*)
                   FROM place_groups AS pg
                   WHERE pg.tripId = t.id
               ) AS placeGroupCount,
               (
                   SELECT COUNT(DISTINCT pg.label)
                   FROM place_groups AS pg
                   WHERE pg.tripId = t.id
                     AND pg.labelStatus = 'RESOLVED'
                     AND pg.label IS NOT NULL
                     AND pg.label != ''
               ) AS locationCount
        FROM trips AS t
        LEFT JOIN photos AS p ON p.mediaId = t.coverPhotoId
        WHERE NOT EXISTS (
            SELECT 1 FROM hidden_trips AS h WHERE h.tripId = t.id
        )
        ORDER BY t.startAtEpochMs DESC
        """,
    )
    fun observeTripCards(): Flow<List<TripCardRow>>

    @Query(
        """
        SELECT tp.tripId AS tripId, p.contentUri AS contentUri
        FROM trip_photos tp
        INNER JOIN photos p ON p.mediaId = tp.mediaId
        WHERE NOT EXISTS (
            SELECT 1 FROM hidden_trips h WHERE h.tripId = tp.tripId
        )
        ORDER BY tp.tripId ASC, p.takenAtEpochMs ASC, tp.mediaId ASC
        """,
    )
    fun observeTripPreviewPhotos(): Flow<List<TripPreviewPhotoRow>>

    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun observeTrip(tripId: String): Flow<TripEntity?>

    @Query("SELECT * FROM trips")
    suspend fun getAllTrips(): List<TripEntity>

    @Query("UPDATE trips SET title = :title, primaryPlaceGroupId = :primaryPlaceGroupId WHERE id = :tripId")
    suspend fun updateTitle(tripId: String, title: String?, primaryPlaceGroupId: String?)

    @Query(
        """
        SELECT tp.tripId AS tripId,
               tp.mediaId AS mediaId,
               p.contentUri AS contentUri,
               p.takenAtEpochMs AS takenAtEpochMs,
               p.takenAtSource AS takenAtSource,
               tp.dayKey AS dayKey,
               tp.placeGroupId AS placeGroupId,
               tp.locationSource AS locationSource,
               p.isScreenshot AS isScreenshot,
               p.width AS width,
               p.height AS height
        FROM trip_photos AS tp
        INNER JOIN photos AS p ON p.mediaId = tp.mediaId
        WHERE tp.tripId = :tripId
        ORDER BY tp.sortOrder ASC
        """,
    )
    fun observeTripPhotos(tripId: String): Flow<List<TripDetailPhotoRow>>

    @Query("DELETE FROM trips")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTrips(trips: List<TripEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTripPhotos(tripPhotos: List<TripPhotoEntity>)
}
