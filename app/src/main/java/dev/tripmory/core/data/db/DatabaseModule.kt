package dev.tripmory.core.data.db

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.tripmory.core.data.db.dao.HiddenTripDao
import dev.tripmory.core.data.db.dao.LocationCacheDao
import dev.tripmory.core.data.db.dao.PhotoCategoryDao
import dev.tripmory.core.data.db.dao.PhotoDao
import dev.tripmory.core.data.db.dao.PlaceGroupDao
import dev.tripmory.core.data.db.dao.ScanMetaDao
import dev.tripmory.core.data.db.dao.TripDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TripmoryDatabase =
        Room.databaseBuilder(context, TripmoryDatabase::class.java, "tripmory.db").build()

    @Provides
    fun providePhotoDao(database: TripmoryDatabase): PhotoDao = database.photoDao()

    @Provides
    fun providePhotoCategoryDao(database: TripmoryDatabase): PhotoCategoryDao = database.photoCategoryDao()

    @Provides
    fun provideTripDao(database: TripmoryDatabase): TripDao = database.tripDao()

    @Provides
    fun provideScanMetaDao(database: TripmoryDatabase): ScanMetaDao = database.scanMetaDao()

    @Provides
    fun provideHiddenTripDao(database: TripmoryDatabase): HiddenTripDao = database.hiddenTripDao()

    @Provides
    fun providePlaceGroupDao(database: TripmoryDatabase): PlaceGroupDao = database.placeGroupDao()

    @Provides
    fun provideLocationCacheDao(database: TripmoryDatabase): LocationCacheDao = database.locationCacheDao()
}
