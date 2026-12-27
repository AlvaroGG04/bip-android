package com.alvarogg.bip.feature.nearby

import app.cash.turbine.test
import com.alvarogg.bip.core.domain.repository.LocationRepository
import com.alvarogg.bip.core.domain.usecase.GetNearbyStopsUseCase
import com.alvarogg.bip.core.domain.usecase.ToggleFavoriteStopUseCase
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.LocationResult
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopLine
import com.alvarogg.bip.core.testing.FakeFavoritesRepository
import com.alvarogg.bip.core.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class) // virtual time: runCurrent
class NearbyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val locationRepository: LocationRepository = mockk()
    private val getNearbyStops: GetNearbyStopsUseCase = mockk()
    private val favorites = FakeFavoritesRepository()
    private val viewModel by lazy {
        NearbyViewModel(
            locationRepository = locationRepository,
            getNearbyStops = getNearbyStops,
            toggleFavoriteStop = ToggleFavoriteStopUseCase(favorites, Clock.systemUTC()),
            favoritesRepository = favorites,
        )
    }

    private val cibeles = Coordinates(latitude = 40.420268, longitude = -3.692139)
    private val stops = listOf(
        NearbyStop(Stop("72", "Cibeles-Casa de América"), "Pº de Recoletos, 2", cibeles, 0, listOf(StopLine("27", "PLAZA CASTILLA"))),
        NearbyStop(Stop("73", "Cibeles"), null, cibeles, 57, listOf(StopLine("27", "EMBAJADORES"), StopLine("N25", "VILLA VALLECAS"))),
    )
    private val items = listOf(
        NearbyStopItem("72", "Cibeles-Casa de América", "Pº de Recoletos, 2", cibeles, 0, listOf("27")),
        NearbyStopItem("73", "Cibeles", null, cibeles, 57, listOf("27", "N25")),
    )
    private val aroundUser = SearchArea(center = cibeles, userLocation = cibeles, isApproximate = false)
    private val atocha = Coordinates(latitude = 40.408, longitude = -3.6925)
    private val locating = NearbyUiState(content = NearbyContent.Locating)
    private val loading = NearbyUiState(content = NearbyContent.Loading)
    private val loaded = NearbyUiState(content = NearbyContent.Success(items, aroundUser))

    @Test
    fun `shows nothing until the screen has checked the permission`() = runTest {
        viewModel.uiState.test {
            assertEquals(NearbyUiState(), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `without the permission it explains and asks for it, without looking for the user`() = runTest {
        viewModel.uiState.test {
            skipItems(1)

            viewModel.onPermissionChecked(granted = false)

            assertEquals(permissionRequired(PermissionPrompt.FirstTime), awaitItem())
        }
        coVerify(exactly = 0) { locationRepository.getCurrentLocation() }
    }

    @Test
    fun `with the permission it finds the user, then the stops around them`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)

            viewModel.onPermissionChecked(granted = true)

            assertEquals(locating, awaitItem())
            assertEquals(loading, awaitItem())
            assertEquals(loaded, awaitItem())
        }
        coVerify(exactly = 1) { getNearbyStops(cibeles, cibeles) }
    }

    @Test
    fun `granting the permission in the dialog loads the stops`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = false)
            skipItems(1)

            viewModel.onPermissionResult(granted = true, shouldShowRationale = false)

            assertEquals(locating, awaitItem())
            assertEquals(loading, awaitItem())
            assertEquals(loaded, awaitItem())
        }
    }

    @Test
    fun `a denial that can be asked again shows the rationale`() = runTest {
        viewModel.uiState.test {
            skipItems(1)

            viewModel.onPermissionResult(granted = false, shouldShowRationale = true)

            assertEquals(permissionRequired(PermissionPrompt.Rationale), awaitItem())
        }
    }

    @Test
    fun `a denial for good points to the app settings, and coming back without it keeps that`() = runTest {
        viewModel.uiState.test {
            skipItems(1)

            viewModel.onPermissionResult(granted = false, shouldShowRationale = false)
            assertEquals(permissionRequired(PermissionPrompt.OpenSettings), awaitItem())

            viewModel.onPermissionChecked(granted = false) // back from the settings, still denied
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun `coming back from the settings with the permission loads the stops`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionResult(granted = false, shouldShowRationale = false)
            skipItems(1)

            viewModel.onPermissionChecked(granted = true)

            assertEquals(locating, awaitItem())
            assertEquals(loading, awaitItem())
            assertEquals(loaded, awaitItem())
        }
    }

    @Test
    fun `location turned off shows how to turn it on, and coming back loads again`() = runTest {
        locationAnswers(LocationResult.Disabled, found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            assertEquals(locating, awaitItem())
            assertEquals(NearbyUiState(content = NearbyContent.LocationDisabled), awaitItem())

            viewModel.onPermissionChecked(granted = true) // back from the location settings

            assertEquals(locating, awaitItem())
            assertEquals(loading, awaitItem())
            assertEquals(loaded, awaitItem())
        }
    }

    @Test
    fun `no position in time is an error that retry can fix`() = runTest {
        locationAnswers(LocationResult.Unavailable, found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            assertEquals(locating, awaitItem())
            assertEquals(NearbyUiState(content = NearbyContent.Error(NearbyError.LocationUnavailable)), awaitItem())

            viewModel.onRetry()

            assertEquals(locating, awaitItem())
            assertEquals(loading, awaitItem())
            assertEquals(loaded, awaitItem())
        }
    }

    @Test
    fun `a failed stops load shows its error`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Error(DataError.NETWORK))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(2) // locating, loading

            assertEquals(NearbyUiState(content = NearbyContent.Error(NearbyError.Data(DataError.NETWORK))), awaitItem())
        }
    }

    @Test
    fun `no stop around is empty`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(emptyList()))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(2)

            assertEquals(NearbyUiState(content = NearbyContent.Empty(aroundUser)), awaitItem())
        }
    }

    @Test
    fun `an approximate position is flagged so the screen can warn about it`() = runTest {
        locationAnswers(found(isApproximate = true))
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(2)

            assertEquals(NearbyUiState(content = NearbyContent.Success(items, aroundUser.copy(isApproximate = true))), awaitItem())
        }
    }

    @Test
    fun `a permission lost on the way asks for it again`() = runTest {
        locationAnswers(LocationResult.PermissionDenied)

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(1) // locating

            assertEquals(permissionRequired(PermissionPrompt.FirstTime), awaitItem())
        }
    }

    @Test
    fun `coming back with the stops on screen does not reload them`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onPermissionChecked(granted = true)
            runCurrent()

            expectNoEvents()
        }
        coVerify(exactly = 1) { locationRepository.getCurrentLocation() }
    }

    @Test
    fun `permission revoked while away asks for it again`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onPermissionChecked(granted = false)

            assertEquals(permissionRequired(PermissionPrompt.FirstTime), awaitItem())
        }
    }

    @Test
    fun `pull to refresh keeps the stops on screen with the indicator, then shows the new ones`() = runTest {
        val moved = listOf(stops[1])
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops), DataResult.Success(moved))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onRefresh()

            assertEquals(loaded.copy(isRefreshing = true), awaitItem())
            assertEquals(NearbyUiState(content = NearbyContent.Success(listOf(items[1]), aroundUser)), awaitItem())
        }
        coVerify(exactly = 2) { locationRepository.getCurrentLocation() }
    }

    @Test
    fun `a failed refresh keeps the stops and reports the error once`() = runTest {
        locationAnswers(found(), LocationResult.Unavailable)
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onRefresh()
            assertEquals(loaded.copy(isRefreshing = true), awaitItem())
            assertEquals(loaded.copy(refreshError = NearbyError.LocationUnavailable), awaitItem())

            viewModel.onRefreshErrorShown()
            assertEquals(loaded, awaitItem())
        }
    }

    @Test
    fun `switching to the map keeps the stops, and a refresh keeps the map`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onViewModeChange(NearbyViewMode.Map)
            assertEquals(loadedMap, awaitItem())

            viewModel.onRefresh()
            assertEquals(loadedMap.copy(isRefreshing = true), awaitItem())
            assertEquals(loadedMap, awaitItem())
        }
    }

    @Test
    fun `tapping a marker selects its stop, and tapping the map or leaving it clears it`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)
            viewModel.onViewModeChange(NearbyViewMode.Map)
            skipItems(1)

            viewModel.onStopSelected("73")
            assertEquals(loadedMap.copy(selectedStopId = "73"), awaitItem())
            viewModel.onStopSelected(null)
            assertEquals(loadedMap, awaitItem())

            viewModel.onStopSelected("73")
            skipItems(1)
            viewModel.onViewModeChange(NearbyViewMode.List)
            assertEquals(loaded, awaitItem())
        }
    }

    @Test
    fun `searching another area measures from the user and does not locate them again`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops), DataResult.Success(listOf(stops[1])))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onSearchArea(atocha)

            assertEquals(loaded.copy(isSearchingArea = true), awaitItem())
            val expected = NearbyContent.Success(listOf(items[1]), aroundUser.copy(center = atocha))
            assertEquals(NearbyUiState(content = expected), awaitItem())
        }
        coVerify(exactly = 1) { getNearbyStops(atocha, cibeles) }
        coVerify(exactly = 1) { locationRepository.getCurrentLocation() }
    }

    @Test
    fun `a failed area search keeps the stops and reports the error`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops), DataResult.Error(DataError.NETWORK))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onSearchArea(atocha)

            assertEquals(loaded.copy(isSearchingArea = true), awaitItem())
            assertEquals(loaded.copy(refreshError = NearbyError.Data(DataError.NETWORK)), awaitItem())
        }
    }

    @Test
    fun `the star saves and removes a stop, and losing the permission keeps the favourites`() = runTest {
        locationAnswers(found())
        stopsAnswer(DataResult.Success(stops))

        viewModel.uiState.test {
            skipItems(1)
            viewModel.onPermissionChecked(granted = true)
            skipItems(3)

            viewModel.onToggleFavorite(items[0])
            assertEquals(loaded.copy(favoriteStopIds = setOf("72")), awaitItem())
            viewModel.onToggleFavorite(items[1])
            assertEquals(loaded.copy(favoriteStopIds = setOf("72", "73")), awaitItem())
            viewModel.onToggleFavorite(items[0])
            assertEquals(loaded.copy(favoriteStopIds = setOf("73")), awaitItem())

            viewModel.onPermissionChecked(granted = false)
            assertEquals(permissionRequired(PermissionPrompt.FirstTime).copy(favoriteStopIds = setOf("73")), awaitItem())
        }
        assertEquals(listOf(Stop("73", "Cibeles")), favorites.favorites.value.map { it.stop })
    }

    private val loadedMap get() = loaded.copy(viewMode = NearbyViewMode.Map)

    private fun permissionRequired(prompt: PermissionPrompt) =
        NearbyUiState(content = NearbyContent.PermissionRequired(prompt))

    private fun found(isApproximate: Boolean = false) = LocationResult.Found(cibeles, isApproximate)

    /** Each answer takes [STEP_TIME]; once they run out, the last one repeats. */
    private fun locationAnswers(vararg results: LocationResult) {
        val queue = ArrayDeque(results.toList())
        coEvery { locationRepository.getCurrentLocation() } coAnswers {
            delay(STEP_TIME)
            if (queue.size > 1) queue.removeFirst() else queue.first()
        }
    }

    private fun stopsAnswer(vararg results: DataResult<List<NearbyStop>>) {
        val queue = ArrayDeque(results.toList())
        coEvery { getNearbyStops(any(), any()) } coAnswers {
            delay(STEP_TIME)
            if (queue.size > 1) queue.removeFirst() else queue.first()
        }
    }

    private companion object {
        val STEP_TIME = 100.milliseconds
    }
}
