package com.alvarogg.bip.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.alvarogg.bip.core.database.favorite.FavoriteStopEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Updating the app must keep the user's favourites. Starts from the exported schema of version 1. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val helper = MigrationTestHelper(instrumentation, BipDatabase::class.java)

    @Test
    fun from1To2_keepsTheFavourites_andAddsTheScans() = runTest {
        helper.createDatabase(NAME, 1).use { old ->
            old.execSQL("INSERT INTO favorite_stops (stop_id, name, saved_at) VALUES ('72', 'Cibeles', 1000)")
        }

        val database = Room.databaseBuilder(instrumentation.targetContext, BipDatabase::class.java, NAME).build()

        assertEquals(listOf(FavoriteStopEntity("72", "Cibeles", 1_000)), database.favoriteStopDao().observeAll().first())
        assertEquals(0, database.cardScanDao().observeLatest(limit = 1).first().size)
        database.close()
    }

    @Test
    fun from2To3_keepsTheFavouritesAndTheScans_andAddsTheRoutes() = runTest {
        helper.createDatabase(NAME, 2).use { old ->
            old.execSQL("INSERT INTO favorite_stops (stop_id, name, saved_at) VALUES ('72', 'Cibeles', 1000)")
            old.execSQL("INSERT INTO card_scans (scanned_at, technologies, uid_hash) VALUES (2000, 'NfcA', 'abc')")
        }

        val database = Room.databaseBuilder(instrumentation.targetContext, BipDatabase::class.java, NAME).build()

        assertEquals(listOf(FavoriteStopEntity("72", "Cibeles", 1_000)), database.favoriteStopDao().observeAll().first())
        assertEquals(listOf("abc"), database.cardScanDao().observeLatest(limit = 10).first().map { it.uidHash })
        assertEquals(null, database.lineRouteDao().find("027", "TO_B"))
        database.close()
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
