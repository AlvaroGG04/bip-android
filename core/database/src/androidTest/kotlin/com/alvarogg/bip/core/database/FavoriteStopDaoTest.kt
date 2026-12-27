package com.alvarogg.bip.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.alvarogg.bip.core.database.favorite.FavoriteStopEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the real SQL on a device, in an in-memory database. */
@RunWith(AndroidJUnit4::class)
class FavoriteStopDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        BipDatabase::class.java,
    ).build()
    private val dao = database.favoriteStopDao()

    private val cibeles = FavoriteStopEntity("72", "Cibeles", savedAt = 1_000)
    private val atocha = FavoriteStopEntity("62", "Atocha", savedAt = 2_000)

    @After
    fun close() = database.close()

    @Test
    fun listsFirstSavedFirst() = runTest {
        dao.upsert(atocha)
        dao.upsert(cibeles)

        assertEquals(listOf(cibeles, atocha), dao.observeAll().first())
    }

    @Test
    fun savingTheSameStopReplacesIt() = runTest {
        dao.upsert(cibeles)
        dao.upsert(cibeles.copy(name = "Cibeles-Casa de América"))

        assertEquals(listOf("Cibeles-Casa de América"), dao.observeAll().first().map { it.name })
    }

    @Test
    fun deletesOnlyThatStop() = runTest {
        dao.upsert(cibeles)
        dao.upsert(atocha)

        dao.delete("72")

        assertFalse(dao.exists("72"))
        assertTrue(dao.exists("62"))
    }
}
