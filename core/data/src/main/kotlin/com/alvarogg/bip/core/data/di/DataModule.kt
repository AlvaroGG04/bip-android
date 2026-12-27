package com.alvarogg.bip.core.data.di

import android.content.Context
import com.alvarogg.bip.core.data.location.DeviceLocationRepository
import com.alvarogg.bip.core.data.location.DeviceLocationSource
import com.alvarogg.bip.core.data.location.FusedLocationSource
import com.alvarogg.bip.core.data.repository.ArrivalsRepositoryImpl
import com.alvarogg.bip.core.data.repository.CardScansRepositoryImpl
import com.alvarogg.bip.core.data.repository.FavoritesRepositoryImpl
import com.alvarogg.bip.core.data.repository.RoutesRepositoryImpl
import com.alvarogg.bip.core.data.repository.StopsRepositoryImpl
import com.alvarogg.bip.core.data.scan.InstallationSalt
import com.alvarogg.bip.core.data.scan.PreferencesInstallationSalt
import com.alvarogg.bip.core.domain.repository.ArrivalsRepository
import com.alvarogg.bip.core.domain.repository.CardScansRepository
import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.domain.repository.LocationRepository
import com.alvarogg.bip.core.domain.repository.RoutesRepository
import com.alvarogg.bip.core.domain.repository.StopsRepository
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds
    abstract fun arrivalsRepository(impl: ArrivalsRepositoryImpl): ArrivalsRepository

    @Binds
    abstract fun stopsRepository(impl: StopsRepositoryImpl): StopsRepository

    @Binds
    abstract fun favoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository

    @Binds
    abstract fun cardScansRepository(impl: CardScansRepositoryImpl): CardScansRepository

    @Binds
    abstract fun routesRepository(impl: RoutesRepositoryImpl): RoutesRepository

    @Binds
    abstract fun installationSalt(impl: PreferencesInstallationSalt): InstallationSalt

    @Binds
    abstract fun locationRepository(impl: DeviceLocationRepository): LocationRepository

    @Binds
    abstract fun deviceLocationSource(impl: FusedLocationSource): DeviceLocationSource

    companion object {
        /** Wall clock in the device time zone; tests use a fixed one. */
        @Provides
        fun clock(): Clock = Clock.systemDefaultZone()

        @Provides
        fun fusedLocationClient(@ApplicationContext context: Context): FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)
    }
}
