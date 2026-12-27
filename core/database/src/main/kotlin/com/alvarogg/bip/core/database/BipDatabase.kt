package com.alvarogg.bip.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.alvarogg.bip.core.database.favorite.FavoriteStopDao
import com.alvarogg.bip.core.database.favorite.FavoriteStopEntity
import com.alvarogg.bip.core.database.route.LineRouteDao
import com.alvarogg.bip.core.database.route.LineRouteEntity
import com.alvarogg.bip.core.database.scan.CardScanDao
import com.alvarogg.bip.core.database.scan.CardScanEntity

/**
 * The app's only database. Each version's schema is exported to schemas/ and kept in git.
 *
 * - 1: favourite stops.
 * - 2: NFC scan history.
 * - 3: routes of the lines followed on the map.
 */
@Database(
    entities = [FavoriteStopEntity::class, CardScanEntity::class, LineRouteEntity::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class BipDatabase : RoomDatabase() {

    abstract fun favoriteStopDao(): FavoriteStopDao

    abstract fun cardScanDao(): CardScanDao

    abstract fun lineRouteDao(): LineRouteDao

    companion object {
        const val NAME = "bip.db"
    }
}
