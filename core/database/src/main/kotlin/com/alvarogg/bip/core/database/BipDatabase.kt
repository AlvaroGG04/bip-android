package com.alvarogg.bip.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.alvarogg.bip.core.database.favorite.FavoriteStopDao
import com.alvarogg.bip.core.database.favorite.FavoriteStopEntity
import com.alvarogg.bip.core.database.scan.CardScanDao
import com.alvarogg.bip.core.database.scan.CardScanEntity

/**
 * The app's only database. Each version's schema is exported to schemas/ and kept in git.
 *
 * - 1: favourite stops.
 * - 2: NFC scan history.
 */
@Database(
    entities = [FavoriteStopEntity::class, CardScanEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class BipDatabase : RoomDatabase() {

    abstract fun favoriteStopDao(): FavoriteStopDao

    abstract fun cardScanDao(): CardScanDao

    companion object {
        const val NAME = "bip.db"
    }
}
