package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.tripmory.core.data.db.entity.PlaceGroupEntity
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
}
