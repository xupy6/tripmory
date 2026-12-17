package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Cached geocoding result keyed by the 0.001° coordinate key. No photo data is
 * stored here; entries can be reused across scans.
 */
@Entity(tableName = "location_cache")
data class LocationCacheEntity(
    @PrimaryKey val cacheKey: String,
    val label: String,
    val city: String?,
    val district: String?,
    val fetchedAtEpochMs: Long,
)
