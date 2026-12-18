package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * On-device content classification for a trip photo. `categoryId == "__none__"`
 * records that a photo was examined but matched no collection; it prevents the
 * worker from retrying the same photo forever.
 */
@Entity(
    tableName = "photo_categories",
    primaryKeys = ["mediaId", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["mediaId"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["categoryId"])],
)
data class PhotoCategoryEntity(
    val mediaId: Long,
    val categoryId: String,
    val confidence: Float,
    val classifiedAtEpochMs: Long,
)
