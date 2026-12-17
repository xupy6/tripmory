package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A stable trip ID hidden by the user. This row survives rescans and is only
 * removed when the user restores the trip (or later clears local data).
 */
@Entity(
    tableName = "hidden_trips",
    indices = [Index(value = ["hiddenAtEpochMs"])],
)
data class HiddenTripEntity(
    @PrimaryKey val tripId: String,
    val startAtEpochMs: Long,
    val endAtEpochMs: Long,
    val titleSnapshot: String,
    val hiddenAtEpochMs: Long,
)
