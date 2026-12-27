package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.mapper.toPointsColumn
import com.alvarogg.bip.core.data.mapper.toRoutePoints
import com.alvarogg.bip.core.data.readFixture
import com.alvarogg.bip.core.database.route.LineRouteDao
import com.alvarogg.bip.core.database.route.LineRouteEntity
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.RouteDirection
import com.alvarogg.bip.core.model.RouteId
import com.alvarogg.bip.core.network.EmtJson
import com.alvarogg.bip.core.network.api.EmtApi
import com.alvarogg.bip.core.network.dto.LineRouteResponseDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.days

class RoutesRepositoryImplTest {

    private val api: EmtApi = mockk()
    private val dao = FakeLineRouteDao()
    private val now = Instant.parse("2026-12-27T08:00:00Z")
    private val repository = RoutesRepositoryImpl(api, dao, Clock.fixed(now, ZoneOffset.UTC))

    private val toB = RouteId("027", RouteDirection.TO_B)
    private val savedPoints = listOf(Coordinates(40.4, -3.7), Coordinates(40.5, -3.6))

    @Test
    fun `joins the pieces of EMT's route in order, without repeating where they meet`() = runTest {
        coEvery { api.getLineRoute("027") } returns liveRoute()

        val route = (repository.getRoute(toB) as DataResult.Success).data

        assertEquals(Coordinates(latitude = 40.40523, longitude = -3.70187), route.first())
        assertEquals(route.distinct(), route)
        assertTrue(route.zipWithNext().all { (from, to) -> from.distanceTo(to) < 100 })
    }

    @Test
    fun `a route is asked for once, in both directions`() = runTest {
        coEvery { api.getLineRoute("027") } returns liveRoute()

        val first = repository.getRoute(toB)
        val again = repository.getRoute(toB)
        repository.getRoute(toB.copy(direction = RouteDirection.TO_A))

        assertEquals(first, again)
        coVerify(exactly = 1) { api.getLineRoute(any()) }
    }

    @Test
    fun `after a week it is asked for again`() = runTest {
        save(age = 7.days.inWholeMilliseconds)
        coEvery { api.getLineRoute("027") } returns liveRoute()

        val route = (repository.getRoute(toB) as DataResult.Success).data

        assertTrue(route != savedPoints)
        assertEquals(now.toEpochMilli(), dao.find("027", "TO_B")?.savedAt)
    }

    @Test
    fun `an old route is better than none`() = runTest {
        save(age = 30.days.inWholeMilliseconds)
        coEvery { api.getLineRoute("027") } throws IOException("no connection")

        assertEquals(DataResult.Success(savedPoints), repository.getRoute(toB))
    }

    @Test
    fun `without a saved route the error is the one of the call`() = runTest {
        coEvery { api.getLineRoute("027") } throws IOException("no connection")

        assertEquals(DataError.NETWORK, (repository.getRoute(toB) as DataResult.Error).error)
    }

    @Test
    fun `a line without streets in that direction is NOT_FOUND`() = runTest {
        // Hand-made: the live shape with nothing inside.
        coEvery { api.getLineRoute("027") } returns
            EmtJson.decodeFromString("""{"code": "00", "data": {"itinerary": {"toA": {"features": []}}}}""")

        assertEquals(DataResult.Error(DataError.NOT_FOUND), repository.getRoute(toB))
    }

    @Test
    fun `an unreadable saved route is replaced`() = runTest {
        dao.upsert(listOf(LineRouteEntity("027", "TO_B", points = "broken", savedAt = now.toEpochMilli())))
        coEvery { api.getLineRoute("027") } returns liveRoute()

        assertTrue(repository.getRoute(toB) is DataResult.Success)
        coVerify(exactly = 1) { api.getLineRoute(any()) }
    }

    @Test
    fun `points survive being saved`() {
        assertEquals(savedPoints, savedPoints.toPointsColumn().toRoutePoints())
    }

    private fun liveRoute(): LineRouteResponseDto = EmtJson.decodeFromString(readFixture("route_line_27.json"))

    private suspend fun save(age: Long) = dao.upsert(
        listOf(LineRouteEntity("027", "TO_B", savedPoints.toPointsColumn(), savedAt = now.toEpochMilli() - age)),
    )

    private class FakeLineRouteDao : LineRouteDao {
        private val routes = mutableMapOf<Pair<String, String>, LineRouteEntity>()

        override suspend fun find(lineCode: String, direction: String) = routes[lineCode to direction]

        override suspend fun upsert(routes: List<LineRouteEntity>) =
            routes.forEach { this.routes[it.lineCode to it.direction] = it }
    }
}
