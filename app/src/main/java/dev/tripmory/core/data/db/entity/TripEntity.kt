package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Current-scan trip. `title` and `primaryPlaceGroupId` are filled after location
 * enrichment; until then the UI falls back to a date range title.
 */
@Entity(
    tableName = "trips",
    indices = [Index(value = ["startAtEpochMs"])],
)
data class TripEntity(
    @PrimaryKey val id: String,
    val startAtEpochMs: Long,
    val endAtEpochMs: Long,
    val photoCount: Int,
    val dayCount: Int,
    val title: String?,
    val coverPhotoId: Long?,
    val primaryPlaceGroupId: String?,
)
