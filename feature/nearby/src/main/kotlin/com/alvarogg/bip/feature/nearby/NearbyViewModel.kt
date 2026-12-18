package com.alvarogg.bip.feature.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarogg.bip.core.domain.repository.LocationRepository
import com.alvarogg.bip.core.domain.usecase.GetNearbyStopsUseCase
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.LocationResult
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
) : ViewModel() {

    private val _uiState = MutableStateFlow(NearbyUiState())
    val uiState: StateFlow<NearbyUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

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

    private fun showPermissionRequired(prompt: PermissionPrompt) {
        loadJob?.cancel()
        _uiState.value = NearbyUiState(content = NearbyContent.PermissionRequired(prompt))
    }

    private fun load(manual: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val keepAnswer = _uiState.value.content.hasStopsAnswer
            when {
                !keepAnswer -> _uiState.update { it.copy(content = NearbyContent.Locating) }
                manual -> _uiState.update { it.copy(isRefreshing = true) }
            }

            when (val location = locationRepository.getCurrentLocation()) {
                is LocationResult.Found -> loadStops(location, keepAnswer)
                LocationResult.PermissionDenied -> show(NearbyContent.PermissionRequired(PermissionPrompt.FirstTime))
                LocationResult.Disabled -> show(NearbyContent.LocationDisabled)
                LocationResult.Unavailable -> showError(NearbyError.LocationUnavailable, keepAnswer)
            }
        }
    }

    private suspend fun loadStops(location: LocationResult.Found, keepAnswer: Boolean) {
        if (!keepAnswer) _uiState.update { it.copy(content = NearbyContent.Loading) }

        when (val result = getNearbyStops(location.coordinates)) {
            is DataResult.Success -> show(
                if (result.data.isEmpty()) {
                    NearbyContent.Empty(location.isApproximate)
                } else {
                    NearbyContent.Success(result.data.map { it.toNearbyStopItem() }, location.isApproximate)
                },
            )
            is DataResult.Error -> showError(NearbyError.Data(result.error), keepAnswer)
        }
    }

    private fun show(content: NearbyContent) =
        _uiState.update { it.copy(content = content, isRefreshing = false) }

    /** On a refresh the stops stay on screen and the error is reported once. */
    private fun showError(error: NearbyError, keepAnswer: Boolean) = if (keepAnswer) {
        _uiState.update { it.copy(refreshError = error, isRefreshing = false) }
    } else {
        show(NearbyContent.Error(error))
    }
}
