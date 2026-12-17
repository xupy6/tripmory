package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.tripmory.core.data.db.entity.PhotoEntity

@Dao
interface PhotoDao {
    @Upsert
    suspend fun upsertAll(photos: List<PhotoEntity>)

    /**
     * Replaces the photo index within the successful scan range. Metadata from
     * other ranges accumulates across scans.
     */
    @Query(
        "DELETE FROM photos WHERE takenAtEpochMs >= :startInclusiveMs AND takenAtEpochMs < :endExclusiveMs",
    )
    suspend fun deleteInRange(startInclusiveMs: Long, endExclusiveMs: Long)
}
