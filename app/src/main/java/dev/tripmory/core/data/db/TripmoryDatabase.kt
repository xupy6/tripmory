package dev.tripmory.core.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import dev.tripmory.core.data.db.dao.HiddenTripDao
import dev.tripmory.core.data.db.dao.LocationCacheDao
import dev.tripmory.core.data.db.dao.MapDao
import dev.tripmory.core.data.db.dao.PhotoCategoryDao
import dev.tripmory.core.data.db.dao.PhotoDao
import dev.tripmory.core.data.db.dao.PlaceGroupDao
import dev.tripmory.core.data.db.dao.ScanMetaDao
import dev.tripmory.core.data.db.dao.TripDao
import dev.tripmory.core.data.db.entity.HiddenTripEntity
import dev.tripmory.core.data.db.entity.LocationCacheEntity
import dev.tripmory.core.data.db.entity.PhotoCategoryEntity
import dev.tripmory.core.data.db.entity.PhotoEntity
import dev.tripmory.core.data.db.entity.PlaceGroupEntity
import dev.tripmory.core.data.db.entity.ScanMetaEntity
import dev.tripmory.core.data.db.entity.TripEntity
import dev.tripmory.core.data.db.entity.TripPhotoEntity

@Database(
    entities = [
        PhotoEntity::class,
        TripEntity::class,
        TripPhotoEntity::class,
        ScanMetaEntity::class,
        HiddenTripEntity::class,
        PlaceGroupEntity::class,
        LocationCacheEntity::class,
        PhotoCategoryEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
    ],
)
abstract class TripmoryDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    abstract fun photoCategoryDao(): PhotoCategoryDao

    abstract fun tripDao(): TripDao

    abstract fun scanMetaDao(): ScanMetaDao

    abstract fun hiddenTripDao(): HiddenTripDao

    abstract fun placeGroupDao(): PlaceGroupDao

    abstract fun locationCacheDao(): LocationCacheDao

    abstract fun mapDao(): MapDao
}
