package com.alvarogg.bip.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alvarogg.bip.core.database.favorite.FavoriteStopDao
import com.alvarogg.bip.core.database.favorite.FavoriteStopEntity

/** The app's only database. Each version's schema is exported to schemas/ and kept in git. */
@Database(entities = [FavoriteStopEntity::class], version = 1)
abstract class BipDatabase : RoomDatabase() {

    abstract fun favoriteStopDao(): FavoriteStopDao

    companion object {
        const val NAME = "bip.db"
    }
}
