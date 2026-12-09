package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.repository.ArrivalsRepository
import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetStopArrivalsUseCaseTest {

    private val repository: ArrivalsRepository = mockk()
    private val getStopArrivals = GetStopArrivalsUseCase(repository)

    private val stop = Stop(id = "72", name = "Plaza de Castilla")

    @Test
    fun `sorts arrivals soonest first and puts buses without estimate last`() = runTest {
        val later = arrival(line = "27", seconds = 600)
        val beyondHorizon = arrival(line = "N1", seconds = null)
        val soonest = arrival(line = "5", seconds = 60)
        coEvery { repository.getStopArrivals("72") } returns
            DataResult.Success(StopArrivals(stop, listOf(later, beyondHorizon, soonest)))

        val result = getStopArrivals("72")

        assertEquals(
            DataResult.Success(StopArrivals(stop, listOf(soonest, later, beyondHorizon))),
            result,
        )
    }

    @Test
    fun `keeps the original order of arrivals with the same estimate`() = runTest {
        val first = arrival(line = "27", seconds = 120)
        val second = arrival(line = "5", seconds = 120)
        coEvery { repository.getStopArrivals("72") } returns
            DataResult.Success(StopArrivals(stop, listOf(first, second)))

        val result = getStopArrivals("72")

        assertEquals(DataResult.Success(StopArrivals(stop, listOf(first, second))), result)
    }

    @Test
    fun `trims the stop id before asking the repository`() = runTest {
        coEvery { repository.getStopArrivals("72") } returns
            DataResult.Success(StopArrivals(stop, emptyList()))

        getStopArrivals("  72 ")

        coVerify(exactly = 1) { repository.getStopArrivals("72") }
    }

    @Test
    fun `blank stop id returns NOT_FOUND without calling the repository`() = runTest {
        val result = getStopArrivals("   ")

        assertEquals(DataResult.Error(DataError.NOT_FOUND), result)
        coVerify(exactly = 0) { repository.getStopArrivals(any()) }
    }

    @Test
    fun `passes repository errors through`() = runTest {
        val error = DataResult.Error(DataError.NETWORK)
        coEvery { repository.getStopArrivals("72") } returns error

        val result = getStopArrivals("72")

        assertEquals(error, result)
    }

    private fun arrival(line: String, seconds: Int?) = Arrival(
        line = line,
        destination = "Destination $line",
        secondsToArrival = seconds,
        distanceMeters = 500,
    )
}
