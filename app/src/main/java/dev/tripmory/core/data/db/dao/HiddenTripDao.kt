package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.tripmory.core.data.db.entity.HiddenTripEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HiddenTripDao {
    @Query("SELECT * FROM hidden_trips ORDER BY hiddenAtEpochMs DESC")
    fun observeAll(): Flow<List<HiddenTripEntity>>

    @Upsert
    suspend fun hide(hiddenTrip: HiddenTripEntity)

    @Query("DELETE FROM hidden_trips WHERE tripId = :tripId")
    suspend fun restore(tripId: String)
}
