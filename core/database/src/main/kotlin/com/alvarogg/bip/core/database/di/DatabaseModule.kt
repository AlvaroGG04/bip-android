package com.alvarogg.bip.core.database.di

import android.content.Context
import androidx.room.Room
import com.alvarogg.bip.core.database.BipDatabase
import com.alvarogg.bip.core.database.favorite.FavoriteStopDao
import com.alvarogg.bip.core.database.route.LineRouteDao
import com.alvarogg.bip.core.database.scan.CardScanDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): BipDatabase =
        Room.databaseBuilder(context, BipDatabase::class.java, BipDatabase.NAME).build()

    @Provides
    fun favoriteStopDao(database: BipDatabase): FavoriteStopDao = database.favoriteStopDao()

    @Provides
    fun cardScanDao(database: BipDatabase): CardScanDao = database.cardScanDao()

    @Provides
    fun lineRouteDao(database: BipDatabase): LineRouteDao = database.lineRouteDao()
}
