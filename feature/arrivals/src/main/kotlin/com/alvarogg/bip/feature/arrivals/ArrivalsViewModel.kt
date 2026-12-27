package com.alvarogg.bip.feature.arrivals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.domain.usecase.GetStopArrivalsUseCase
import com.alvarogg.bip.core.domain.usecase.ToggleFavoriteStopUseCase
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.feature.arrivals.navigation.ArrivalsRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Real-time arrivals for one stop. While the screen observes [uiState] it reloads every
 * [REFRESH_INTERVAL]; it stops [STOP_TIMEOUT] after the screen goes away (background, another
 * tab) and reloads as soon as it comes back.
 */
@HiltViewModel
class ArrivalsViewModel @Inject constructor(
    private val getStopArrivals: GetStopArrivalsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
    favoritesRepository: FavoritesRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState(stopId = savedStateHandle[STOP_ID_KEY]))
    val uiState: StateFlow<ArrivalsUiState> = _uiState.asStateFlow()

    /** Pull-to-refresh requests; conflated so several pulls during one load count once. */
    private val refreshRequests = Channel<Unit>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            combine(isObserved(), savedStateHandle.getStateFlow<String?>(STOP_ID_KEY, null)) { observed, stopId ->
                stopId.takeIf { observed }
            }
                .distinctUntilChanged()
                .collectLatest { stopId -> if (stopId != null) refreshWhileObserved(stopId) }
        }
        viewModelScope.launch {
            favoritesRepository.observeFavorites().collect { favorites ->
                _uiState.update { state -> state.copy(favoriteStopIds = favorites.map { it.stop.id }.toSet()) }
            }
        }
    }

    /** The star next to the stop's name. */
    fun onToggleFavorite(stop: Stop) {
        viewModelScope.launch { toggleFavoriteStop(stop) }
    }

    /** Shows [query] as the stop. Searching the stop already on screen refreshes it. */
    fun onSearch(query: String) {
        val stopId = query.trim()
        if (stopId.isEmpty()) return
        if (stopId == _uiState.value.stopId) {
            onRefresh()
        } else {
            // Saved in the SavedStateHandle so the stop survives process death.
            savedStateHandle[STOP_ID_KEY] = stopId
        }
    }

    /** Pull-to-refresh, or retry after an error: reloads now and restarts the refresh interval. */
    fun onRefresh() {
        val state = _uiState.value
        if (state.stopId == null) return
        if (state.content.hasStopData) _uiState.update { it.copy(isRefreshing = true) }
        refreshRequests.trySend(Unit)
    }

    fun onRefreshErrorShown() {
        _uiState.update { it.copy(refreshError = null) }
    }

    private suspend fun refreshWhileObserved(stopId: String) {
        // A pull made before this loop started is already covered by its first load.
        refreshRequests.tryReceive()
        var manual = false
        while (true) {
            load(stopId, manual)
            manual = withTimeoutOrNull(REFRESH_INTERVAL) { refreshRequests.receive() } != null
        }
    }

    private suspend fun load(stopId: String, manual: Boolean) {
        val keepsContent = _uiState.value.let { it.stopId == stopId && it.content.hasStopData }
        _uiState.update { state ->
            when {
                !keepsContent -> initialState(stopId).copy(favoriteStopIds = state.favoriteStopIds)
                manual -> state.copy(isRefreshing = true)
                else -> state
            }
        }
        try {
            val result = getStopArrivals(stopId)
            _uiState.update { it.withResult(result, keepsContent) }
        } finally {
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    /**
     * True while the screen collects [uiState]. It turns false only after [STOP_TIMEOUT] without
     * collectors, like `WhileSubscribed(5_000)`, so a rotation does not restart the refresh loop.
     */
    @OptIn(FlowPreview::class)
    private fun isObserved(): Flow<Boolean> = _uiState.subscriptionCount
        .map { count -> count > 0 }
        .distinctUntilChanged()
        .debounce { observed -> if (observed) Duration.ZERO else STOP_TIMEOUT }
        .distinctUntilChanged()

    internal companion object {
        /** The key type-safe navigation uses for [ArrivalsRoute.stopId], so the argument arrives here. */
        val STOP_ID_KEY: String = ArrivalsRoute::stopId.name

        val REFRESH_INTERVAL: Duration = 30.seconds

        /** How long refreshing goes on after the screen stops observing. */
        val STOP_TIMEOUT: Duration = 5.seconds
    }
}

private fun initialState(stopId: String?) = ArrivalsUiState(
    stopId = stopId,
    content = if (stopId == null) ArrivalsContent.Idle else ArrivalsContent.Loading,
)

/** On a failed refresh with arrivals on screen, keep them and report the error once. */
private fun ArrivalsUiState.withResult(result: DataResult<StopArrivals>, keepsContent: Boolean) = when (result) {
    is DataResult.Success -> copy(content = result.data.toContent(), refreshError = null)
    is DataResult.Error ->
        if (keepsContent) copy(refreshError = result.error) else copy(content = ArrivalsContent.Error(result.error))
}

private fun StopArrivals.toContent(): ArrivalsContent =
    if (arrivals.isEmpty()) {
        ArrivalsContent.Empty(stop)
    } else {
        ArrivalsContent.Success(stop, arrivals.map { it.toArrivalItem() })
    }
