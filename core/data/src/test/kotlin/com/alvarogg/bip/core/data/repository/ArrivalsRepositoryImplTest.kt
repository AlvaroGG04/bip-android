package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.arrivalsResponse
import com.alvarogg.bip.core.data.officialArrivalsExample
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.network.api.EmtApi
import com.alvarogg.bip.core.network.auth.EmtAuthException
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

class ArrivalsRepositoryImplTest {

    private val api: EmtApi = mockk()

    // 00:30 in Madrid on 10 December, still 9 December in UTC: the device's zone must win.
    private val clock = Clock.fixed(Instant.parse("2026-12-09T23:30:00Z"), ZoneId.of("Europe/Madrid"))
    private val repository = ArrivalsRepositoryImpl(api, clock)

    @Test
    fun `returns the stop and its buses when EMT answers 00`() = runTest {
        coEvery { api.getArrivals("62", any()) } returns officialArrivalsExample()

        val result = repository.getStopArrivals("62")

        val stopArrivals = (result as DataResult.Success).data
        assertEquals(Stop(id = "62", name = "Castellana-Ministerio Interior"), stopArrivals.stop)
        assertEquals(10, stopArrivals.arrivals.size)
    }

    @Test
    fun `asks for the device's date with stop details, estimates and no incidents`() = runTest {
        val request = slot<ArrivalsRequestDto>()
        coEvery { api.getArrivals("62", capture(request)) } returns officialArrivalsExample()

        repository.getStopArrivals("62")

        assertEquals("20261210", request.captured.incidencesDate)
        assertEquals("Y", request.captured.stopRequired)
        assertEquals("Y", request.captured.estimationsRequired)
        assertEquals("N", request.captured.incidencesRequired)
    }

    @Test
    fun `a stop with no buses right now is a success with no arrivals`() = runTest {
        // Hand-made: shape of the official example with an empty Arrive list.
        coEvery { api.getArrivals("72", any()) } returns arrivalsResponse(
            """{"code": "00", "data": [{"Arrive": [], "StopInfo": [{"stopId": "72", "stopName": "Cibeles"}]}]}""",
        )

        val result = repository.getStopArrivals("72")

        assertEquals(DataResult.Success(StopArrivals(Stop("72", "Cibeles"), emptyList())), result)
    }

    @Test
    fun `unknown stop - code 00 without stop details - is NOT_FOUND (assumption to verify)`() = runTest {
        coEvery { api.getArrivals("99999", any()) } returns arrivalsResponse("""{"code": "00", "data": []}""")

        assertEquals(DataResult.Error(DataError.NOT_FOUND), repository.getStopArrivals("99999"))
    }

    @Test
    fun `code 00 with buses but no stop details is NOT_FOUND too`() = runTest {
        coEvery { api.getArrivals("99999", any()) } returns arrivalsResponse(
            """{"code": "00", "data": [{"Arrive": [{"line": "27"}], "StopInfo": []}]}""",
        )

        assertEquals(DataResult.Error(DataError.NOT_FOUND), repository.getStopArrivals("99999"))
    }

    @Test
    fun `token still rejected after the interceptor's retry is UNAUTHORIZED`() = runTest {
        coEvery { api.getArrivals("62", any()) } returns arrivalsResponse("""{"code": "80", "data": []}""")

        assertEquals(DataResult.Error(DataError.UNAUTHORIZED), repository.getStopArrivals("62"))
    }

    @Test
    fun `any other EMT code is a SERVER error`() = runTest {
        coEvery { api.getArrivals("62", any()) } returns arrivalsResponse("""{"code": "90", "data": []}""")

        assertError(DataError.SERVER, repository.getStopArrivals("62"))
    }

    @Test
    fun `login failure is UNAUTHORIZED`() = runTest {
        coEvery { api.getArrivals(any(), any()) } throws EmtAuthException(EmtAuthException.Reason.REJECTED, "84")

        assertError(DataError.UNAUTHORIZED, repository.getStopArrivals("62"))
    }

    @Test
    fun `connection problem is NETWORK`() = runTest {
        coEvery { api.getArrivals(any(), any()) } throws IOException("timeout")

        assertError(DataError.NETWORK, repository.getStopArrivals("62"))
    }

    @Test
    fun `HTTP error without an EMT envelope is SERVER`() = runTest {
        coEvery { api.getArrivals(any(), any()) } throws HttpException(Response.error<Any>(502, "".toResponseBody()))

        assertError(DataError.SERVER, repository.getStopArrivals("62"))
    }

    @Test
    fun `unreadable answer is SERVER`() = runTest {
        coEvery { api.getArrivals(any(), any()) } throws SerializationException("unexpected JSON")

        assertError(DataError.SERVER, repository.getStopArrivals("62"))
    }

    @Test
    fun `anything else is UNKNOWN`() = runTest {
        coEvery { api.getArrivals(any(), any()) } throws IllegalStateException("bug")

        assertError(DataError.UNKNOWN, repository.getStopArrivals("62"))
    }

    @Test
    fun `cancellation is rethrown, not turned into an error`() = runTest {
        coEvery { api.getArrivals(any(), any()) } throws CancellationException("screen closed")

        val thrown = runCatching { repository.getStopArrivals("62") }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    private fun assertError(expected: DataError, result: DataResult<StopArrivals>) {
        assertEquals(expected, (result as DataResult.Error).error)
    }
}
