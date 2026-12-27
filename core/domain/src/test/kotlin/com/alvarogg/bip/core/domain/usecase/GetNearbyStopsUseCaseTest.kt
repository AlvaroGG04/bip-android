package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.repository.StopsRepository
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopLine
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetNearbyStopsUseCaseTest {

    private val repository: StopsRepository = mockk()
    private val getNearbyStops = GetNearbyStopsUseCase(repository)

    private val cibeles = Coordinates(latitude = 40.420268, longitude = -3.692139)

    @Test
    fun `asks for the stops within 500 meters of the point`() = runTest {
        coEvery { repository.getStopsAround(any(), any()) } returns DataResult.Success(emptyList())

        getNearbyStops(cibeles)

        coVerify(exactly = 1) { repository.getStopsAround(cibeles, 500) }
    }

    @Test
    fun `sorts stops closest first, keeping the order of equal distances`() = runTest {
        val far = nearbyStop("161", distance = 252)
        val sameA = nearbyStop("73", distance = 57)
        val closest = nearbyStop("72", distance = 0)
        val sameB = nearbyStop("74", distance = 57)
        coEvery { repository.getStopsAround(any(), any()) } returns DataResult.Success(listOf(far, sameA, closest, sameB))

        val result = getNearbyStops(cibeles)

        assertEquals(DataResult.Success(listOf(closest, sameA, sameB, far)), result)
    }

    @Test
    fun `searching another area measures and sorts from the user`() = runTest {
        val retiro = Coordinates(latitude = 40.4153, longitude = -3.6845)
        val farFromUser = nearbyStop("1", distance = 0).copy(coordinates = retiro)
        val closeToUser = nearbyStop("2", distance = 500).copy(coordinates = Coordinates(40.4193, -3.6900))
        coEvery { repository.getStopsAround(retiro, any()) } returns DataResult.Success(listOf(farFromUser, closeToUser))

        val result = getNearbyStops(center = retiro, from = cibeles)

        val expected = listOf(closeToUser, farFromUser).map { it.copy(distanceMeters = cibeles.distanceTo(it.coordinates)) }
        assertEquals(DataResult.Success(expected), result)
    }

    @Test
    fun `a line listed once per direction is shown once`() = runTest {
        val stop = nearbyStop(
            "4514",
            distance = 0,
            lines = listOf(
                StopLine("1", "PROSPERIDAD"),
                StopLine("1", "PLAZA DE CRISTO REY"),
                StopLine("132", "HOSPITAL LA PAZ"),
            ),
        )
        coEvery { repository.getStopsAround(any(), any()) } returns DataResult.Success(listOf(stop))

        val result = getNearbyStops(cibeles)

        assertEquals(
            listOf(StopLine("1", "PROSPERIDAD"), StopLine("132", "HOSPITAL LA PAZ")),
            (result as DataResult.Success).data.single().lines,
        )
    }

    @Test
    fun `lines come in line order, each once, keeping the first direction`() = runTest {
        // EMT's text order, with line 1 listed again for its other direction.
        val stop = nearbyStop(
            "69",
            distance = 0,
            lines = listOf(
                StopLine("001", "MONCLOA"),
                StopLine("1", "CRISTO REY"),
                StopLine("146", "CALLAO"),
                StopLine("15", "SOL SEVILLA"),
                StopLine("2", "REINA VICTORIA"),
                StopLine("N16", "LA PESETA"),
                StopLine("1", "PROSPERIDAD"),
            ),
        )
        coEvery { repository.getStopsAround(any(), any()) } returns DataResult.Success(listOf(stop))

        val result = getNearbyStops(cibeles)

        assertEquals(
            listOf(
                StopLine("1", "CRISTO REY"),
                StopLine("001", "MONCLOA"),
                StopLine("2", "REINA VICTORIA"),
                StopLine("15", "SOL SEVILLA"),
                StopLine("146", "CALLAO"),
                StopLine("N16", "LA PESETA"),
            ),
            (result as DataResult.Success).data.single().lines,
        )
    }

    @Test
    fun `no stops around is a success with an empty list`() = runTest {
        coEvery { repository.getStopsAround(any(), any()) } returns DataResult.Success(emptyList())

        assertEquals(DataResult.Success(emptyList<NearbyStop>()), getNearbyStops(cibeles))
    }

    @Test
    fun `passes repository errors through`() = runTest {
        coEvery { repository.getStopsAround(any(), any()) } returns DataResult.Error(DataError.NETWORK)

        assertEquals(DataResult.Error(DataError.NETWORK), getNearbyStops(cibeles))
    }

    private fun nearbyStop(id: String, distance: Int, lines: List<StopLine> = emptyList()) = NearbyStop(
        stop = Stop(id = id, name = "Stop $id"),
        address = null,
        coordinates = cibeles,
        distanceMeters = distance,
        lines = lines,
    )
}
