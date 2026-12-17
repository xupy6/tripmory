package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.tripmory.core.data.db.entity.TripEntity
import dev.tripmory.core.data.db.entity.TripPhotoEntity
import dev.tripmory.core.data.db.model.TripCardRow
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
               p.contentUri AS coverContentUri
        FROM trips AS t
        LEFT JOIN photos AS p ON p.mediaId = t.coverPhotoId
        WHERE NOT EXISTS (
            SELECT 1 FROM hidden_trips AS h WHERE h.tripId = t.id
        )
        ORDER BY t.startAtEpochMs DESC
        """,
    )
    fun observeTripCards(): Flow<List<TripCardRow>>

    @Query("DELETE FROM trips")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTrips(trips: List<TripEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTripPhotos(tripPhotos: List<TripPhotoEntity>)
}
