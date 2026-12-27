package com.alvarogg.bip.feature.livebus

import androidx.lifecycle.SavedStateHandle
import com.alvarogg.bip.core.domain.livebus.LiveBusStatus
import com.alvarogg.bip.core.domain.usecase.GetRouteToStopUseCase
import com.alvarogg.bip.core.domain.usecase.GetStopArrivalsUseCase
import com.alvarogg.bip.core.domain.livebus.RouteToStop
import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.RouteDirection
import com.alvarogg.bip.core.model.RouteId
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.testing.MainDispatcherRule
import com.alvarogg.bip.feature.livebus.navigation.LiveBusRoute
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class) // virtual time: advanceTimeBy, runCurrent, testTimeSource
class LiveBusViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getStopArrivals: GetStopArrivalsUseCase = mockk()
    private val getRouteToStop: GetRouteToStopUseCase = mockk()

    private val stop = Coordinates(40.4357, -3.6885)
    private val routeId = RouteId("027", RouteDirection.TO_B)

    /** About 2200 m straight to the stop. */
    private val route = checkNotNull(RouteToStop.of(listOf(Coordinates(40.4157, -3.6885), stop), stop))

    @Test
    fun `shows the followed bus on its route, not the others of its line`() = runTest {
        answers(DataResult.Success(arrivals(bus(id = "578", meters = 200, seconds = 60), bus(meters = 541, seconds = 123))))
        val viewModel = createViewModel()
        observe(viewModel)

        val state = viewModel.uiState.value
        assertEquals("27", state.line)
        assertEquals(StopOnMap("Emilio Castelar", stop), state.stop)
        assertEquals(RouteState.Ready(route), state.route)
        assertEquals(541, state.track.markerMeters)
        assertEquals(0, state.secondsSinceUpdate)
    }

    @Test
    fun `asks every 12 seconds while visible, and for the route only once`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 541, seconds = 123))))
        val viewModel = createViewModel()
        observe(viewModel)

        advanceTimeBy(11.seconds)
        coVerify(exactly = 1) { getStopArrivals("5333") }
        advanceTimeBy(50.seconds)
        coVerify(exactly = 6) { getStopArrivals("5333") }
        coVerify(exactly = 1) { getRouteToStop(any(), any()) }
    }

    @Test
    fun `does not ask before the screen is visible, nor 5 seconds after it goes away`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 541, seconds = 123))))
        val viewModel = createViewModel()
        advanceTimeBy(1.minutes)
        coVerify(exactly = 0) { getStopArrivals(any()) }

        val screen = observe(viewModel)
        screen.cancel()
        advanceTimeBy(10.minutes)
        coVerify(exactly = 1) { getStopArrivals(any()) }

        observe(viewModel)
        coVerify(exactly = 2) { getStopArrivals(any()) }
    }

    @Test
    fun `stops asking when the bus arrives`() = runTest {
        answers(
            DataResult.Success(arrivals(bus(meters = 45, seconds = 11))),
            DataResult.Success(arrivals(bus(meters = 0, seconds = 0))),
        )
        val viewModel = createViewModel()
        observe(viewModel)

        advanceTimeBy(10.minutes)

        assertEquals(LiveBusStatus.ARRIVED, viewModel.uiState.value.track.status)
        assertFalse(viewModel.uiState.value.isStale)
        coVerify(exactly = 2) { getStopArrivals(any()) }
    }

    @Test
    fun `zero meters where the line starts is not an arrival`() = runTest {
        val startsHere = checkNotNull(RouteToStop.of(listOf(stop, Coordinates(40.45, -3.6885)), stop))
        coEvery { getRouteToStop(routeId, stop) } returns DataResult.Success(startsHere)
        coEvery { getStopArrivals("5333") } returns DataResult.Success(arrivals(bus(meters = 0, seconds = 10)))
        val viewModel = createViewModel()
        observe(viewModel)

        assertEquals(LiveBusStatus.WAITING_TO_START, viewModel.uiState.value.track.status)
        assertNull(viewModel.uiState.value.track.markerMeters)
    }

    @Test
    fun `a bus that vanishes while waiting has left, one on its way has not`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 0, seconds = 170))), DataResult.Success(arrivals()))
        val viewModel = createViewModel()
        observe(viewModel)
        assertFalse(viewModel.uiState.value.hasLeftTheStart)

        advanceTimeBy(13.seconds)
        assertTrue(viewModel.uiState.value.hasLeftTheStart)

        answers(DataResult.Success(arrivals(bus(meters = 541, seconds = 123))), DataResult.Success(arrivals()))
        val other = createViewModel()
        observe(other)
        advanceTimeBy(13.seconds)
        assertEquals(LiveBusStatus.MISSING, other.uiState.value.track.status)
        assertFalse(other.uiState.value.hasLeftTheStart)
    }

    @Test
    fun `without connection the data gets old, the bus stays still and it recovers alone`() = runTest {
        val bus = DataResult.Success(arrivals(bus(meters = 541, seconds = 123)))
        val offline = DataResult.Error(DataError.NETWORK)
        answers(bus, offline, offline, offline, DataResult.Success(arrivals(bus(meters = 300, seconds = 70))))
        val viewModel = createViewModel()
        observe(viewModel)

        advanceTimeBy(13.seconds)
        assertEquals(DataError.NETWORK, viewModel.uiState.value.error)
        assertEquals(13, viewModel.uiState.value.secondsSinceUpdate!! + 1)
        assertFalse(viewModel.uiState.value.isStale)

        advanceTimeBy(20.seconds)
        assertTrue(viewModel.uiState.value.isStale)
        assertEquals(541, viewModel.uiState.value.track.markerMeters)

        advanceTimeBy(16.seconds)
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isStale)
        assertEquals(300, viewModel.uiState.value.track.markerMeters)
    }

    @Test
    fun `an answer without the bus does not refresh the age of its data`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 541, seconds = 123))), DataResult.Success(arrivals()))
        val viewModel = createViewModel()
        observe(viewModel)

        advanceTimeBy(31.seconds)

        assertEquals(LiveBusStatus.MISSING, viewModel.uiState.value.track.status)
        assertTrue(viewModel.uiState.value.isStale)
    }

    @Test
    fun `gives up on a bus missing for two minutes, until the user retries`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 541, seconds = 123))), DataResult.Success(arrivals()))
        val viewModel = createViewModel()
        observe(viewModel)

        advanceTimeBy(10.minutes)
        assertTrue(viewModel.uiState.value.hasGivenUp)
        coVerify(exactly = 12) { getStopArrivals(any()) } // at 0 s and from 12 to 132 s

        viewModel.onRetry()
        runCurrent()
        assertFalse(viewModel.uiState.value.hasGivenUp)
        coVerify(exactly = 13) { getStopArrivals(any()) }
    }

    @Test
    fun `without a route it still follows the bus, and does not ask for it again`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 541, seconds = 123))))
        coEvery { getRouteToStop(any(), any()) } returns DataResult.Error(DataError.NOT_FOUND)
        val viewModel = createViewModel()
        observe(viewModel)
        advanceTimeBy(30.seconds)

        assertEquals(RouteState.Missing, viewModel.uiState.value.route)
        assertEquals(541, viewModel.uiState.value.track.reading?.metersLeft)
        coVerify(exactly = 1) { getRouteToStop(any(), any()) }
    }

    @Test
    fun `a route that failed for the connection is asked for again`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 541, seconds = 123))))
        coEvery { getRouteToStop(any(), any()) } returnsMany
            listOf(DataResult.Error(DataError.NETWORK), DataResult.Success(route))
        val viewModel = createViewModel()
        observe(viewModel)
        assertEquals(RouteState.Loading, viewModel.uiState.value.route)

        advanceTimeBy(13.seconds)

        assertEquals(RouteState.Ready(route), viewModel.uiState.value.route)
    }

    @Test
    fun `a failed first answer shows the error, and retry asks at once`() = runTest {
        answers(DataResult.Error(DataError.UNAUTHORIZED), DataResult.Success(arrivals(bus(meters = 541, seconds = 123))))
        val viewModel = createViewModel()
        observe(viewModel)
        assertEquals(DataError.UNAUTHORIZED, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.stop)

        viewModel.onRetry()
        runCurrent()

        assertNull(viewModel.uiState.value.error)
        assertEquals(541, viewModel.uiState.value.track.markerMeters)
    }

    @Test
    fun `a bus still on its previous trip is before the route`() = runTest {
        answers(DataResult.Success(arrivals(bus(meters = 5000, seconds = 170))))
        val viewModel = createViewModel()
        observe(viewModel)

        assertTrue(viewModel.uiState.value.isBeforeRoute)
    }

    private fun TestScope.createViewModel() = LiveBusViewModel(
        getStopArrivals = getStopArrivals,
        getRouteToStop = getRouteToStop,
        timeSource = testTimeSource,
        // Same keys and values type-safe navigation stores for LiveBusRoute.
        savedStateHandle = SavedStateHandle(
            mapOf(
                LiveBusRoute::stopId.name to "5333",
                LiveBusRoute::busId.name to "577",
                LiveBusRoute::line.name to "27",
                LiveBusRoute::destination.name to "PLAZA CASTILLA",
            ),
        ),
    )

    /** The screen becomes visible. */
    private fun TestScope.observe(viewModel: LiveBusViewModel): Job {
        val screen = backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return screen
    }

    /** One result per call; the last one repeats. */
    private fun answers(vararg results: DataResult<StopArrivals>) {
        coEvery { getStopArrivals("5333") } returnsMany results.toList()
        coEvery { getRouteToStop(routeId, stop) } returns DataResult.Success(route)
    }

    private fun arrivals(vararg buses: Arrival) =
        StopArrivals(Stop("5333", "Emilio Castelar"), buses.toList(), coordinates = stop)

    private fun bus(meters: Int, seconds: Int, id: String = "577") = Arrival(
        line = "27",
        destination = "PLAZA CASTILLA",
        estimate = ArrivalEstimate.InSeconds(seconds),
        distanceMeters = meters,
        busId = id,
        routeId = routeId,
    )
}
