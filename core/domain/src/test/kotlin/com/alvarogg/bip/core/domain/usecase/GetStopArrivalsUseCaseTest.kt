package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.repository.ArrivalsRepository
import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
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
    fun `sorts arrivals soonest first, then beyond the horizon, then without estimate`() = runTest {
        val noEstimate = arrival(line = "N22", ArrivalEstimate.Unavailable)
        val later = arrival(line = "27", ArrivalEstimate.InSeconds(600))
        val beyondHorizon = arrival(line = "N1", ArrivalEstimate.BeyondHorizon)
        val soonest = arrival(line = "5", ArrivalEstimate.InSeconds(60))
        coEvery { repository.getStopArrivals("72") } returns
            DataResult.Success(StopArrivals(stop, listOf(noEstimate, later, beyondHorizon, soonest)))

        val result = getStopArrivals("72")

        assertEquals(
            DataResult.Success(StopArrivals(stop, listOf(soonest, later, beyondHorizon, noEstimate))),
            result,
        )
    }

    @Test
    fun `keeps the original order of arrivals with the same estimate`() = runTest {
        val first = arrival(line = "27", ArrivalEstimate.InSeconds(120))
        val second = arrival(line = "5", ArrivalEstimate.InSeconds(120))
        val firstWithout = arrival(line = "N4", ArrivalEstimate.Unavailable)
        val secondWithout = arrival(line = "N24", ArrivalEstimate.Unavailable)
        coEvery { repository.getStopArrivals("72") } returns
            DataResult.Success(StopArrivals(stop, listOf(firstWithout, first, secondWithout, second)))

        val result = getStopArrivals("72")

        assertEquals(
            DataResult.Success(StopArrivals(stop, listOf(first, second, firstWithout, secondWithout))),
            result,
        )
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

    private fun arrival(line: String, estimate: ArrivalEstimate) = Arrival(
        line = line,
        destination = "Destination $line",
        estimate = estimate,
        distanceMeters = 500,
    )
}
