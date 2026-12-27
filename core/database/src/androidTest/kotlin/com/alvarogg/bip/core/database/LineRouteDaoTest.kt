package com.alvarogg.bip.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.alvarogg.bip.core.database.route.LineRouteEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LineRouteDaoTest {

    private val database = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        BipDatabase::class.java,
    ).build()
    private val dao = database.lineRouteDao()

    private val toA = LineRouteEntity("027", "TO_A", points = "40.4,-3.7", savedAt = 1_000)
    private val toB = LineRouteEntity("027", "TO_B", points = "40.5,-3.6", savedAt = 1_000)

    @After
    fun close() = database.close()

    @Test
    fun keepsEachDirectionApart() = runTest {
        dao.upsert(listOf(toA, toB))

        assertEquals(toA, dao.find("027", "TO_A"))
        assertEquals(toB, dao.find("027", "TO_B"))
        assertNull(dao.find("001", "TO_A"))
    }

    @Test
    fun savingItAgainReplacesIt() = runTest {
        dao.upsert(listOf(toA))
        dao.upsert(listOf(toA.copy(points = "40.6,-3.5", savedAt = 2_000)))

        assertEquals(2_000L, dao.find("027", "TO_A")?.savedAt)
    }
}
