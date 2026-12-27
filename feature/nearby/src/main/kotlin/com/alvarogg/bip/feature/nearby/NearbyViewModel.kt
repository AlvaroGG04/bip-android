package com.alvarogg.bip.feature.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.domain.repository.LocationRepository
import com.alvarogg.bip.core.domain.usecase.GetNearbyStopsUseCase
import com.alvarogg.bip.core.domain.usecase.ToggleFavoriteStopUseCase
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.LocationResult
import com.alvarogg.bip.core.model.Stop
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Finds the user and the stops around them. The screen owns the Android permission APIs and
 * only reports plain facts here (granted, can ask again), so every path is unit-testable.
 */
@HiltViewModel
class NearbyViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val getNearbyStops: GetNearbyStopsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
    favoritesRepository: FavoritesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NearbyUiState())
    val uiState: StateFlow<NearbyUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            favoritesRepository.observeFavorites().collect { favorites ->
                _uiState.update { state -> state.copy(favoriteStopIds = favorites.map { it.stop.id }.toSet()) }
            }
        }
    }

    /** The star of a stop, in the list or on the map's card. */
    fun onToggleFavorite(item: NearbyStopItem) {
        viewModelScope.launch { toggleFavoriteStop(Stop(id = item.stopId, name = item.name)) }
    }

    /**
     * The screen checked the permission: when it first shows and every time it comes back, e.g.
     * from the settings. Stops already on screen are not reloaded just because it came back.
     */
    fun onPermissionChecked(granted: Boolean) {
        val content = _uiState.value.content
        when {
            // Asked for already (maybe sent to the settings): keep that prompt until it is granted.
            !granted && content is NearbyContent.PermissionRequired -> Unit
            !granted -> showPermissionRequired(PermissionPrompt.FirstTime)
            content == NearbyContent.Initial ||
                content is NearbyContent.PermissionRequired ||
                // The user may have turned location on while away.
                content == NearbyContent.LocationDisabled -> load()
        }
    }

    /** Answer to the system permission dialog. */
    fun onPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        when {
            granted -> load()
            shouldShowRationale -> showPermissionRequired(PermissionPrompt.Rationale)
            else -> showPermissionRequired(PermissionPrompt.OpenSettings)
        }
    }

    /** Pull-to-refresh: finds the user again, keeping the current stops on screen meanwhile. */
    fun onRefresh() = load(manual = true)

    /** Retry button of the error state. */
    fun onRetry() = load()

    fun onRefreshErrorShown() = _uiState.update { it.copy(refreshError = null) }

    fun onViewModeChange(viewMode: NearbyViewMode) =
        _uiState.update { it.copy(viewMode = viewMode, selectedStopId = null) }

    /** A marker was tapped, or the map itself ([stopId] null), which closes the card. */
    fun onStopSelected(stopId: String?) = _uiState.update { it.copy(selectedStopId = stopId) }

    /** "Search this area" on the map: same radius around [center], still measured from the user. */
    fun onSearchArea(center: Coordinates) {
        val area = _uiState.value.content.area ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingArea = true, isRefreshing = false) }
            loadStops(area.copy(center = center), keepAnswer = true)
        }
    }

    private fun showPermissionRequired(prompt: PermissionPrompt) {
        loadJob?.cancel()
        // Starts over, except for what does not depend on the location.
        _uiState.update {
            NearbyUiState(
                content = NearbyContent.PermissionRequired(prompt),
                viewMode = it.viewMode,
                favoriteStopIds = it.favoriteStopIds,
            )
        }
    }

    private fun load(manual: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val keepAnswer = _uiState.value.content.area != null
            when {
                !keepAnswer -> _uiState.update { it.copy(content = NearbyContent.Locating) }
                manual -> _uiState.update { it.copy(isRefreshing = true, isSearchingArea = false) }
            }

            when (val location = locationRepository.getCurrentLocation()) {
                is LocationResult.Found -> loadStops(
                    area = SearchArea(
                        center = location.coordinates,
                        userLocation = location.coordinates,
                        isApproximate = location.isApproximate,
                    ),
                    keepAnswer = keepAnswer,
                )
                LocationResult.PermissionDenied -> show(NearbyContent.PermissionRequired(PermissionPrompt.FirstTime))
                LocationResult.Disabled -> show(NearbyContent.LocationDisabled)
                LocationResult.Unavailable -> showError(NearbyError.LocationUnavailable, keepAnswer)
            }
        }
    }

    private suspend fun loadStops(area: SearchArea, keepAnswer: Boolean) {
        if (!keepAnswer) _uiState.update { it.copy(content = NearbyContent.Loading) }

        when (val result = getNearbyStops(center = area.center, from = area.userLocation)) {
            is DataResult.Success -> show(
                if (result.data.isEmpty()) {
                    NearbyContent.Empty(area)
                } else {
                    NearbyContent.Success(result.data.map { it.toNearbyStopItem() }, area)
                },
            )
            is DataResult.Error -> showError(NearbyError.Data(result.error), keepAnswer)
        }
    }

    private fun show(content: NearbyContent) =
        _uiState.update { it.copy(content = content, isRefreshing = false, isSearchingArea = false, selectedStopId = null) }

    /** On a refresh the stops stay on screen and the error is reported once. */
    private fun showError(error: NearbyError, keepAnswer: Boolean) = if (keepAnswer) {
        _uiState.update { it.copy(refreshError = error, isRefreshing = false, isSearchingArea = false) }
    } else {
        show(NearbyContent.Error(error))
    }
}
