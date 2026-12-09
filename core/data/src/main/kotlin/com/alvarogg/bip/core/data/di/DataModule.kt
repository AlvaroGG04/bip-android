package com.alvarogg.bip.core.data.di

import com.alvarogg.bip.core.data.repository.ArrivalsRepositoryImpl
import com.alvarogg.bip.core.domain.repository.ArrivalsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds
    abstract fun arrivalsRepository(impl: ArrivalsRepositoryImpl): ArrivalsRepository

    companion object {
        /** Wall clock in the device time zone; tests use a fixed one. */
        @Provides
        fun clock(): Clock = Clock.systemDefaultZone()
    }
}
