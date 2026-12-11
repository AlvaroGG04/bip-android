package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.liveStopsAroundCibeles
import com.alvarogg.bip.core.data.liveStopsAroundNoStops
import com.alvarogg.bip.core.data.stopsAroundResponse
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.network.api.EmtApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class StopsRepositoryImplTest {

    private val api: EmtApi = mockk()
    private val repository = StopsRepositoryImpl(api)

    private val cibeles = Coordinates(latitude = 40.420268054530624, longitude = -3.692139136326868)

    @Test
    fun `sends longitude and latitude in EMT's order with the radius`() = runTest {
        coEvery { api.getStopsAround(any(), any(), any()) } returns liveStopsAroundCibeles()

        repository.getStopsAround(cibeles, radiusMeters = 300)

        coVerify(exactly = 1) { api.getStopsAround(longitude = -3.692139136326868, latitude = 40.420268054530624, radiusMeters = 300) }
    }

    @Test
    fun `the live answer around Cibeles is a success with its thirteen stops`() = runTest {
        coEvery { api.getStopsAround(any(), any(), any()) } returns liveStopsAroundCibeles()

        val stops = (repository.getStopsAround(cibeles, 300) as DataResult.Success).data

        assertEquals(13, stops.size)
        assertEquals(listOf("72", "73", "69"), stops.take(3).map { it.stop.id })
    }

    @Test
    fun `no stop in the radius - live answer, code 01 without data - is an empty list`() = runTest {
        coEvery { api.getStopsAround(any(), any(), any()) } returns liveStopsAroundNoStops()

        assertEquals(DataResult.Success(emptyList<NearbyStop>()), repository.getStopsAround(cibeles, 50))
    }

    @Test
    fun `stops without a position are left out`() = runTest {
        coEvery { api.getStopsAround(any(), any(), any()) } returns stopsAroundResponse(
            """{"code": "00", "data": [
                {"stopId": 72, "stopName": "Cibeles", "metersToPoint": 0, "geometry": {"type": "Point", "coordinates": [-3.69, 40.42]}},
                {"stopId": 73, "stopName": "Cibeles", "metersToPoint": 57}
            ]}""",
        )

        val stops = (repository.getStopsAround(cibeles, 300) as DataResult.Success).data

        assertEquals(listOf("72"), stops.map { it.stop.id })
    }

    @Test
    fun `any other EMT code is a SERVER error`() = runTest {
        coEvery { api.getStopsAround(any(), any(), any()) } returns stopsAroundResponse("""{"code": "90", "data": []}""")

        assertError(DataError.SERVER, repository.getStopsAround(cibeles, 300))
    }

    @Test
    fun `failures go through the shared EMT error mapping`() = runTest {
        coEvery { api.getStopsAround(any(), any(), any()) } throws IOException("timeout")
        assertError(DataError.NETWORK, repository.getStopsAround(cibeles, 300))

        coEvery { api.getStopsAround(any(), any(), any()) } throws HttpException(Response.error<Any>(401, "".toResponseBody()))
        assertError(DataError.UNAUTHORIZED, repository.getStopsAround(cibeles, 300))
    }

    private fun assertError(expected: DataError, result: DataResult<List<NearbyStop>>) {
        assertEquals(expected, (result as DataResult.Error).error)
    }
}
