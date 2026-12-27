package com.alvarogg.bip.feature.livebus

import com.alvarogg.bip.core.domain.livebus.LiveBusStatus
import com.alvarogg.bip.core.domain.livebus.LiveBusTrack
import com.alvarogg.bip.core.domain.livebus.RouteToStop
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError

/** Everything the live bus screen shows. */
data class LiveBusUiState(
    val line: String,
    val destination: String,
    /** Null until the first answer. */
    val stop: StopOnMap? = null,
    val route: RouteState = RouteState.Loading,
    val track: LiveBusTrack = LiveBusTrack(),
    /** Age of what is known about the bus; null before the first answer about it. */
    val secondsSinceUpdate: Int? = null,
    /** The last request failed. It is tried again on its own. */
    val error: DataError? = null,
    /** The bus was missing for too long and EMT is no longer asked, until the user retries. */
    val hasGivenUp: Boolean = false,
) {
    /** The bus on the map does not move with old data, so the screen has to say it. */
    val isStale: Boolean
        get() = track.status != LiveBusStatus.ARRIVED && (secondsSinceUpdate ?: 0) >= STALE_SECONDS

    /** The bus is further away than its route goes back: usually it is ending its previous trip. */
    val isBeforeRoute: Boolean
        get() = route is RouteState.Ready && (track.markerMeters ?: 0) > route.route.length

    /** It vanished while waiting to start its trip, so it has not arrived anywhere. */
    val hasLeftTheStart: Boolean
        get() = track.status == LiveBusStatus.MISSING && track.reading != null && track.markerMeters == null

    companion object {
        const val STALE_SECONDS = 30
    }
}

data class StopOnMap(val name: String, val coordinates: Coordinates)

sealed interface RouteState {
    data object Loading : RouteState

    data class Ready(val route: RouteToStop) : RouteState

    /** Without the streets there is no way to place the bus: the map only has the stop. */
    data object Missing : RouteState
}
