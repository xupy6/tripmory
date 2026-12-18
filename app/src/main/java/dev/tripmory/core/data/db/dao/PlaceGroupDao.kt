package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.tripmory.core.data.db.entity.PlaceGroupEntity
import dev.tripmory.core.data.db.model.PlaceGroupPhotoCount
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceGroupDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(groups: List<PlaceGroupEntity>)

    @Query(
        """
        SELECT * FROM place_groups
        WHERE tripId = :tripId
        ORDER BY dayKey ASC, startAtEpochMs ASC, id ASC
        """,
    )
    fun observeForTrip(tripId: String): Flow<List<PlaceGroupEntity>>

    @Query(
        """
        SELECT * FROM place_groups
        WHERE tripId = :tripId
        ORDER BY dayKey ASC, startAtEpochMs ASC, id ASC
        """,
    )
    suspend fun getForTrip(tripId: String): List<PlaceGroupEntity>

    @Query(
        """
        SELECT * FROM place_groups
        WHERE labelStatus = 'UNRESOLVED'
        ORDER BY tripId ASC, dayKey ASC, startAtEpochMs ASC, id ASC
        """,
    )
    suspend fun getUnresolved(): List<PlaceGroupEntity>

    @Query(
        """
        SELECT placeGroupId AS placeGroupId, COUNT(*) AS photoCount
        FROM trip_photos
        WHERE tripId = :tripId AND placeGroupId IS NOT NULL
        GROUP BY placeGroupId
        """,
    )
    suspend fun getPhotoCountsForTrip(tripId: String): List<PlaceGroupPhotoCount>

    @Query(
        """
        UPDATE place_groups
        SET label = :label, city = :city, labelStatus = :labelStatus
        WHERE id = :groupId
        """,
    )
    suspend fun updateLabel(groupId: String, label: String?, city: String?, labelStatus: String)
}
