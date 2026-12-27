package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.database.favorite.FavoriteStopDao
import com.alvarogg.bip.core.database.favorite.FavoriteStopEntity
import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.core.model.Stop
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FavoritesRepositoryImplTest {

    private val dao: FavoriteStopDao = mockk(relaxed = true)
    private val repository = FavoritesRepositoryImpl(dao)

    private val entity = FavoriteStopEntity(stopId = "72", name = "Cibeles", savedAt = 1_000)
    private val favorite = FavoriteStop(Stop(id = "72", name = "Cibeles"), savedAtMillis = 1_000)

    @Test
    fun `reads the saved stops as domain models`() = runTest {
        every { dao.observeAll() } returns flowOf(listOf(entity))

        assertEquals(listOf(favorite), repository.observeFavorites().first())
    }

    @Test
    fun `saves and removes by stop`() = runTest {
        repository.save(favorite)
        repository.remove("72")

        coVerify(exactly = 1) { dao.upsert(entity) }
        coVerify(exactly = 1) { dao.delete("72") }
    }
}
