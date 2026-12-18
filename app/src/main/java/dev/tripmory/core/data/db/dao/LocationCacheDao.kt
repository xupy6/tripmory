package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.tripmory.core.data.db.entity.LocationCacheEntity

@Dao
interface LocationCacheDao {
    @Query("SELECT * FROM location_cache WHERE cacheKey = :cacheKey")
    suspend fun find(cacheKey: String): LocationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: LocationCacheEntity)
}
