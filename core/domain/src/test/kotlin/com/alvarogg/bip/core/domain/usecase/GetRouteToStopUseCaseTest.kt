package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.repository.RoutesRepository
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.RouteDirection
import com.alvarogg.bip.core.model.RouteId
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetRouteToStopUseCaseTest {

    private val repository: RoutesRepository = mockk()
    private val getRouteToStop = GetRouteToStopUseCase(repository)

    private val id = RouteId("027", RouteDirection.TO_B)
    private val route = listOf(Coordinates(40.42, -3.69), Coordinates(40.43, -3.69))

    @Test
    fun `cuts the route at the stop`() = runTest {
        coEvery { repository.getRoute(id) } returns DataResult.Success(route)

        val result = getRouteToStop(id, Coordinates(40.425, -3.69))

        assertEquals(556.0, (result as DataResult.Success).data.length, 1.0)
    }

    @Test
    fun `a stop that is not on the route is NOT_FOUND`() = runTest {
        coEvery { repository.getRoute(id) } returns DataResult.Success(route)

        assertEquals(DataResult.Error(DataError.NOT_FOUND), getRouteToStop(id, Coordinates(40.425, -3.68)))
    }

    @Test
    fun `passes on the error of the repository`() = runTest {
        coEvery { repository.getRoute(id) } returns DataResult.Error(DataError.NETWORK)

        val result = getRouteToStop(id, route.first())

        assertTrue(result is DataResult.Error && result.error == DataError.NETWORK)
    }
}
