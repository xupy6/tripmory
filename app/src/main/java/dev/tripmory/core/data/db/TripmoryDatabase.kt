package dev.tripmory.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.tripmory.core.data.db.dao.PhotoDao
import dev.tripmory.core.data.db.dao.ScanMetaDao
import dev.tripmory.core.data.db.dao.TripDao
import dev.tripmory.core.data.db.entity.PhotoEntity
import dev.tripmory.core.data.db.entity.ScanMetaEntity
import dev.tripmory.core.data.db.entity.TripEntity
import dev.tripmory.core.data.db.entity.TripPhotoEntity

@Database(
    entities = [
        PhotoEntity::class,
        TripEntity::class,
        TripPhotoEntity::class,
        ScanMetaEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class TripmoryDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    abstract fun tripDao(): TripDao

    abstract fun scanMetaDao(): ScanMetaDao
}
