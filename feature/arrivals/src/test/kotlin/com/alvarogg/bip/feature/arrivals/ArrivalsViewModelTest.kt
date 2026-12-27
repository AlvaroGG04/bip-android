package com.alvarogg.bip.feature.arrivals

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.alvarogg.bip.core.domain.usecase.GetStopArrivalsUseCase
import com.alvarogg.bip.core.domain.usecase.ToggleFavoriteStopUseCase
import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.testing.FakeFavoritesRepository
import com.alvarogg.bip.core.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class) // virtual time: advanceTimeBy, runCurrent
class ArrivalsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getStopArrivals: GetStopArrivalsUseCase = mockk()
    private val favorites = FakeFavoritesRepository()

    private val stop72 = Stop(id = "72", name = "Cibeles-Casa de America")
    private val arrivals72 = StopArrivals(
        stop = stop72,
        arrivals = listOf(
            Arrival(line = "27", destination = "PLAZA CASTILLA", estimate = ArrivalEstimate.InSeconds(30), distanceMeters = 100),
            Arrival(line = "5", destination = "CHAMARTIN", estimate = ArrivalEstimate.InSeconds(190), distanceMeters = 900),
            Arrival(line = "N1", destination = "SANCHINARRO", estimate = ArrivalEstimate.BeyondHorizon, distanceMeters = null),
            Arrival(line = "N22", destination = "BARRIO DE LA PAZ", estimate = ArrivalEstimate.Unavailable, distanceMeters = 12986),
        ),
    )
    private val loading72 = ArrivalsUiState(stopId = "72", content = ArrivalsContent.Loading)
    private val loaded72 = ArrivalsUiState(
        stopId = "72",
        content = ArrivalsContent.Success(
            stop = stop72,
            arrivals = listOf(
                ArrivalItem("27", "PLAZA CASTILLA", ArrivalEta.Arriving),
                ArrivalItem("5", "CHAMARTIN", ArrivalEta.Minutes(3)),
                ArrivalItem("N1", "SANCHINARRO", ArrivalEta.BeyondHorizon(90)),
                ArrivalItem("N22", "BARRIO DE LA PAZ", ArrivalEta.NoEstimate),
            ),
        ),
    )

    @Test
    fun `without a stop it stays idle and loads nothing`() = runTest {
        val viewModel = createViewModel(stopId = null)

        viewModel.uiState.test {
            assertEquals(ArrivalsUiState(), awaitItem())
            advanceTimeBy(5.minutes)
            expectNoEvents()
        }
        coVerify(exactly = 0) { getStopArrivals(any()) }
    }

    @Test
    fun `a stop from navigation shows loading, then its arrivals`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            assertEquals(loading72, awaitItem())
            assertEquals(loaded72, awaitItem())
        }
    }

    @Test
    fun `a stop without buses right now is empty`() = runTest {
        answerInOrder("72", DataResult.Success(StopArrivals(stop72, emptyList())))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            assertEquals(loading72, awaitItem())
            assertEquals(ArrivalsUiState(stopId = "72", content = ArrivalsContent.Empty(stop72)), awaitItem())
        }
    }

    @Test
    fun `a failed first load shows its error`() = runTest {
        answerInOrder("99999", DataResult.Error(DataError.NOT_FOUND))
        val viewModel = createViewModel(stopId = "99999")

        viewModel.uiState.test {
            assertEquals(ArrivalsUiState(stopId = "99999", content = ArrivalsContent.Loading), awaitItem())
            assertEquals(
                ArrivalsUiState(stopId = "99999", content = ArrivalsContent.Error(DataError.NOT_FOUND)),
                awaitItem(),
            )
        }
    }

    @Test
    fun `retry after an error shows loading again, then the arrivals`() = runTest {
        answerInOrder("72", DataResult.Error(DataError.NETWORK), DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            assertEquals(loading72, awaitItem())
            assertEquals(ArrivalsUiState(stopId = "72", content = ArrivalsContent.Error(DataError.NETWORK)), awaitItem())

            viewModel.onRefresh()

            assertEquals(loading72, awaitItem())
            assertEquals(loaded72, awaitItem())
        }
    }

    @Test
    fun `searching a stop trims it, loads it and saves it for process death`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)

        viewModel.uiState.test {
            assertEquals(ArrivalsUiState(), awaitItem())

            viewModel.onSearch(" 72 ")

            assertEquals(loading72, awaitItem())
            assertEquals(loaded72, awaitItem())
        }
        assertEquals("72", savedStateHandle.get<String>(ArrivalsViewModel.STOP_ID_KEY))
    }

    @Test
    fun `a blank search does nothing`() = runTest {
        val viewModel = createViewModel(stopId = null)

        viewModel.uiState.test {
            assertEquals(ArrivalsUiState(), awaitItem())

            viewModel.onSearch("   ")
            runCurrent()

            expectNoEvents()
        }
        coVerify(exactly = 0) { getStopArrivals(any()) }
    }

    @Test
    fun `searching another stop stops refreshing the previous one`() = runTest {
        val stop62 = Stop(id = "62", name = "Castellana-Ministerio Interior")
        answerInOrder("72", DataResult.Success(arrivals72))
        answerInOrder("62", DataResult.Success(StopArrivals(stop62, emptyList())))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            skipItems(2) // loading and loaded stop 72

            viewModel.onSearch("62")

            assertEquals(ArrivalsUiState(stopId = "62", content = ArrivalsContent.Loading), awaitItem())
            assertEquals(ArrivalsUiState(stopId = "62", content = ArrivalsContent.Empty(stop62)), awaitItem())
            advanceTimeBy(31.seconds)
            coVerify(exactly = 1) { getStopArrivals("72") }
            coVerify(exactly = 2) { getStopArrivals("62") }
        }
    }

    @Test
    fun `reloads every 30 seconds while the screen observes it`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            skipItems(2) // first load done at 0.1 s

            advanceTimeBy(29.seconds)
            coVerify(exactly = 1) { getStopArrivals("72") }

            advanceTimeBy(2.seconds)
            coVerify(exactly = 2) { getStopArrivals("72") }
        }
    }

    @Test
    fun `stops refreshing 5 seconds after the screen goes away and reloads when it comes back`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        val firstVisit = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceTimeBy(1.seconds)
        firstVisit.cancel()
        advanceTimeBy(10.minutes)
        coVerify(exactly = 1) { getStopArrivals("72") }

        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        coVerify(exactly = 2) { getStopArrivals("72") }
    }

    @Test
    fun `a short absence like a rotation keeps the refresh schedule`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        val beforeRotation = backgroundScope.launch { viewModel.uiState.collect {} }
        advanceTimeBy(1.seconds)
        beforeRotation.cancel()
        advanceTimeBy(3.seconds)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        coVerify(exactly = 1) { getStopArrivals("72") }

        advanceTimeBy(27.seconds) // past the 30 s mark of the original schedule
        coVerify(exactly = 2) { getStopArrivals("72") }
    }

    @Test
    fun `pull to refresh shows the indicator, reloads now and restarts the interval`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            skipItems(2) // first load done at 0.1 s
            advanceTimeBy(20.seconds)

            viewModel.onRefresh()

            assertEquals(loaded72.copy(isRefreshing = true), awaitItem())
            assertEquals(loaded72, awaitItem())
            coVerify(exactly = 2) { getStopArrivals("72") }

            advanceTimeBy(25.seconds) // the original 30 s mark has passed: no reload
            coVerify(exactly = 2) { getStopArrivals("72") }

            advanceTimeBy(10.seconds) // 30 s after the pull
            coVerify(exactly = 3) { getStopArrivals("72") }
        }
    }

    @Test
    fun `searching the stop on screen refreshes it`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            skipItems(2)

            viewModel.onSearch("72")

            assertEquals(loaded72.copy(isRefreshing = true), awaitItem())
            assertEquals(loaded72, awaitItem())
            coVerify(exactly = 2) { getStopArrivals("72") }
        }
    }

    @Test
    fun `a failed refresh keeps the arrivals and reports the error once`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72), DataResult.Error(DataError.NETWORK))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            skipItems(2)

            advanceTimeBy(31.seconds)
            assertEquals(loaded72.copy(refreshError = DataError.NETWORK), awaitItem())

            viewModel.onRefreshErrorShown()
            assertEquals(loaded72, awaitItem())
        }
    }

    @Test
    fun `the star saves and removes the stop on screen`() = runTest {
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = "72")

        viewModel.uiState.test {
            skipItems(2)

            viewModel.onToggleFavorite(stop72)
            assertEquals(loaded72.copy(favoriteStopIds = setOf("72")), awaitItem())

            viewModel.onToggleFavorite(stop72)
            assertEquals(loaded72, awaitItem())
        }
    }

    @Test
    fun `searching another stop keeps knowing the favourites`() = runTest {
        favorites.save(FavoriteStop(stop72, savedAtMillis = 0))
        answerInOrder("72", DataResult.Success(arrivals72))
        val viewModel = createViewModel(stopId = null)

        viewModel.uiState.test {
            skipItems(1)
            assertEquals(ArrivalsUiState(favoriteStopIds = setOf("72")), awaitItem())

            viewModel.onSearch("72")

            assertEquals(loading72.copy(favoriteStopIds = setOf("72")), awaitItem())
            assertEquals(loaded72.copy(favoriteStopIds = setOf("72")), awaitItem())
        }
    }

    // Same key and value type-safe navigation stores for ArrivalsRoute(stopId).
    private fun createViewModel(stopId: String?) =
        createViewModel(SavedStateHandle(mapOf(ArrivalsViewModel.STOP_ID_KEY to stopId)))

    private fun createViewModel(savedStateHandle: SavedStateHandle) = ArrivalsViewModel(
        getStopArrivals = getStopArrivals,
        toggleFavoriteStop = ToggleFavoriteStopUseCase(favorites, Clock.systemUTC()),
        favoritesRepository = favorites,
        savedStateHandle = savedStateHandle,
    )

    /** Each call takes [LOAD_TIME]; once the results run out, the last one repeats. */
    private fun answerInOrder(stopId: String, vararg results: DataResult<StopArrivals>) {
        val queue = ArrayDeque(results.toList())
        coEvery { getStopArrivals(stopId) } coAnswers {
            delay(LOAD_TIME)
            if (queue.size > 1) queue.removeFirst() else queue.first()
        }
    }

    private companion object {
        val LOAD_TIME = 100.milliseconds
    }
}
