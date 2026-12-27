package com.alvarogg.bip.feature.livebus

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarogg.bip.core.domain.livebus.BusReading
import com.alvarogg.bip.core.domain.livebus.LiveBusStatus
import com.alvarogg.bip.core.domain.usecase.GetRouteToStopUseCase
import com.alvarogg.bip.core.domain.usecase.GetStopArrivalsUseCase
import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.feature.livebus.navigation.LiveBusRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Follows one bus until it arrives. While the screen observes [uiState] it asks EMT every
 * [REFRESH_INTERVAL]; it stops when the bus arrives, when it has been missing for [MISSING_LIMIT]
 * and [STOP_TIMEOUT] after the screen goes away.
 */
@HiltViewModel
class LiveBusViewModel @Inject constructor(
    private val getStopArrivals: GetStopArrivalsUseCase,
    private val getRouteToStop: GetRouteToStopUseCase,
    private val timeSource: TimeSource,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // The keys type-safe navigation uses for the arguments of LiveBusRoute.
    private val stopId: String = checkNotNull(savedStateHandle[LiveBusRoute::stopId.name])
    private val busId: String = checkNotNull(savedStateHandle[LiveBusRoute::busId.name])

    private val _uiState = MutableStateFlow(
        LiveBusUiState(
            line = checkNotNull(savedStateHandle[LiveBusRoute::line.name]),
            destination = checkNotNull(savedStateHandle[LiveBusRoute::destination.name]),
        ),
    )
    val uiState: StateFlow<LiveBusUiState> = _uiState.asStateFlow()

    /** Each new value starts over at once instead of waiting for the next refresh. */
    private val retries = MutableStateFlow(0)

    private var updatedAt: TimeMark? = null
    private var missingSince: TimeMark? = null

    init {
        viewModelScope.launch {
            combine(isObserved(), retries, ::Pair).collectLatest { (observed, _) -> if (observed) follow() }
        }
    }

    fun onRetry() {
        missingSince = null
        _uiState.update { it.copy(hasGivenUp = false, error = null) }
        retries.update { it + 1 }
    }

    private suspend fun follow() = coroutineScope {
        val clock = launch {
            while (true) {
                _uiState.update { it.copy(secondsSinceUpdate = updatedAt?.elapsedNow()?.inWholeSeconds?.toInt()) }
                delay(1.seconds)
            }
        }
        while (!_uiState.value.isOver) {
            refresh()
            if (!_uiState.value.isOver) delay(REFRESH_INTERVAL)
        }
        clock.cancel()
    }

    private suspend fun refresh() {
        when (val result = getStopArrivals(stopId)) {
            is DataResult.Success -> show(result.data)
            is DataResult.Error -> _uiState.update { it.copy(error = result.error) }
        }
    }

    private suspend fun show(answer: StopArrivals) {
        val receivedAt = timeSource.markNow()
        val coordinates = answer.coordinates
        if (coordinates == null) {
            _uiState.update { it.copy(error = DataError.SERVER) }
            return
        }
        val stop = StopOnMap(answer.stop.name, coordinates)
        val bus = answer.arrivals.firstOrNull { it.busId == busId && it.line == _uiState.value.line }
        // Before the bus: where the line starts decides whether 0 m is an arrival.
        val route = loadRoute(bus, stop)

        val reading = bus?.toReading()
        if (reading != null) {
            updatedAt = receivedAt
            missingSince = null
        } else if (missingSince == null) {
            missingSince = receivedAt
        }
        val lineStartsAtStop = route is RouteState.Ready && route.route.startsAtStop
        _uiState.update { state ->
            val track = state.track.next(reading, lineStartsAtStop)
            val hasGivenUp = track.status == LiveBusStatus.MISSING &&
                missingSince.let { it != null && it.elapsedNow() >= MISSING_LIMIT }
            state.copy(
                stop = stop,
                route = route,
                track = track,
                secondsSinceUpdate = updatedAt?.elapsedNow()?.inWholeSeconds?.toInt(),
                error = null,
                hasGivenUp = hasGivenUp,
            )
        }
    }

    /** Asked for once. After a failed connection it is tried again with the next answer about the bus. */
    private suspend fun loadRoute(bus: Arrival?, stop: StopOnMap): RouteState {
        val current = _uiState.value.route
        if (current != RouteState.Loading || bus == null) return current
        val id = bus.routeId ?: return RouteState.Missing
        return when (val result = getRouteToStop(id, stop.coordinates)) {
            is DataResult.Success -> RouteState.Ready(result.data)
            is DataResult.Error -> if (result.error == DataError.NETWORK) RouteState.Loading else RouteState.Missing
        }
    }

    /** True while the screen collects [uiState], and [STOP_TIMEOUT] more, so a rotation changes nothing. */
    @OptIn(FlowPreview::class)
    private fun isObserved(): Flow<Boolean> = _uiState.subscriptionCount
        .map { count -> count > 0 }
        .distinctUntilChanged()
        .debounce { observed -> if (observed) Duration.ZERO else STOP_TIMEOUT }
        .distinctUntilChanged()

    internal companion object {
        /** Five calls a minute for a bus three minutes away, out of the 250,000 a day EMT allows. */
        val REFRESH_INTERVAL: Duration = 12.seconds

        val STOP_TIMEOUT: Duration = 5.seconds

        /** EMT can lose a bus for a moment; after this long it is not coming back. */
        val MISSING_LIMIT: Duration = 2.minutes
    }
}

private val LiveBusUiState.isOver: Boolean
    get() = track.status == LiveBusStatus.ARRIVED || hasGivenUp

/** Without meters the bus cannot be placed, so it counts as missing. */
private fun Arrival.toReading(): BusReading? = distanceMeters?.let { meters ->
    BusReading(metersLeft = meters, secondsLeft = (estimate as? ArrivalEstimate.InSeconds)?.seconds)
}
