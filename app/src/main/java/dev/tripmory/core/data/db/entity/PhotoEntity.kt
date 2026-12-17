package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cached MediaStore metadata. Photo pixels are never stored in Room.
 */
@Entity(
    tableName = "photos",
    indices = [
        Index(value = ["takenAtEpochMs"]),
        Index(value = ["hasGps"]),
    ],
)
data class PhotoEntity(
    @PrimaryKey val mediaId: Long,
    val contentUri: String,
    val takenAtEpochMs: Long,
    val takenAtSource: String,
    val latitude: Double?,
    val longitude: Double?,
    val hasGps: Boolean,
    val width: Int,
    val height: Int,
    val orientation: Int,
    val mimeType: String?,
    val sizeBytes: Long,
    val isScreenshot: Boolean,
)
