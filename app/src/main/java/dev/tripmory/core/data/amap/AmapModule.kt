package dev.tripmory.core.data.amap

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.tripmory.core.data.geocode.DefaultPlaceGeocoder
import dev.tripmory.core.data.location.PlaceGeocoder
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AmapModule {
    @Binds
    @Singleton
    abstract fun bindPlaceGeocoder(impl: DefaultPlaceGeocoder): PlaceGeocoder
}
