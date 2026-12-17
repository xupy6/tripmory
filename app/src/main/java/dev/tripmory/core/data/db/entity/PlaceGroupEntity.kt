package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A place group for the current scan. `label`/`city` stay null and
 * `labelStatus` unresolved until the geocoding slice fills them.
 */
@Entity(
    tableName = "place_groups",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["tripId"]),
        Index(value = ["cacheKey"]),
        Index(value = ["dayKey"]),
    ],
)
data class PlaceGroupEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val dayKey: String,
    val startAtEpochMs: Long,
    val endAtEpochMs: Long,
    val representativeLat: Double,
    val representativeLng: Double,
    val cacheKey: String,
    val label: String?,
    val city: String?,
    val labelStatus: String,
)
