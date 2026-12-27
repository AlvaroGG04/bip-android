package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.testing.FakeFavoritesRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ToggleFavoriteStopUseCaseTest {

    private val now = Instant.parse("2026-12-27T10:00:00Z")
    private val repository = FakeFavoritesRepository()
    private val toggleFavoriteStop = ToggleFavoriteStopUseCase(repository, Clock.fixed(now, ZoneOffset.UTC))

    private val cibeles = Stop(id = "72", name = "Cibeles")
    private val atocha = Stop(id = "62", name = "Atocha")

    @Test
    fun `saves a stop that is not a favourite, with the time`() = runTest {
        toggleFavoriteStop(cibeles)

        assertEquals(listOf(FavoriteStop(cibeles, now.toEpochMilli())), repository.favorites.value)
    }

    @Test
    fun `removes a stop that already is one, and only that one`() = runTest {
        toggleFavoriteStop(atocha)
        toggleFavoriteStop(cibeles)

        toggleFavoriteStop(cibeles)

        assertEquals(listOf(atocha), repository.favorites.value.map { it.stop })
    }
}
