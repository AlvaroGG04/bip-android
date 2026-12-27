package com.alvarogg.bip.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.alvarogg.bip.core.database.scan.CardScanEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CardScanDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        BipDatabase::class.java,
    ).build()
    private val dao = database.cardScanDao()

    @After
    fun close() = database.close()

    @Test
    fun listsNewestFirst_upToTheLimit() = runTest {
        listOf(1_000L, 3_000L, 2_000L).forEach { dao.insert(scan(it)) }

        assertEquals(listOf(3_000L, 2_000L), dao.observeLatest(limit = 2).first().map { it.scannedAt })
    }

    @Test
    fun deleteAllEmptiesTheHistory() = runTest {
        dao.insert(scan(1_000))

        dao.deleteAll()

        assertEquals(emptyList<CardScanEntity>(), dao.observeLatest(limit = 10).first())
    }

    private fun scan(at: Long) = CardScanEntity(scannedAt = at, technologies = "IsoDep,NfcA", uidHash = "abc")
}
