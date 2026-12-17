package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "trip_photos",
    primaryKeys = ["tripId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["mediaId"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mediaId"]),
        Index(value = ["placeGroupId"]),
    ],
)
data class TripPhotoEntity(
    val tripId: String,
    val mediaId: Long,
    val sortOrder: Int,
    val dayKey: String,
    val placeGroupId: String?,
    val locationSource: String,
)
