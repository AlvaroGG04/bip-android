package com.alvarogg.bip.feature.arrivals

import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.Stop

/** Everything the arrivals screen shows. */
data class ArrivalsUiState(
    /** Stop being shown; null until the user searches for one or arrives with one. */
    val stopId: String? = null,
    val content: ArrivalsContent = ArrivalsContent.Idle,
    /** True only while a pull-to-refresh is in progress; automatic refreshes are silent. */
    val isRefreshing: Boolean = false,
    /** A refresh failed while arrivals were on screen; the screen shows it once as a snackbar. */
    val refreshError: DataError? = null,
    /** Ids of the saved stops: decides whether the star of the stop on screen is filled. */
    val favoriteStopIds: Set<String> = emptySet(),
)

sealed interface ArrivalsContent {

    /** No stop chosen yet. */
    data object Idle : ArrivalsContent

    /** First load of a stop. */
    data object Loading : ArrivalsContent

    data class Success(val stop: Stop, val arrivals: List<ArrivalItem>) : ArrivalsContent

    /** The stop exists but no bus is expected right now. */
    data class Empty(val stop: Stop) : ArrivalsContent

    /** The first load of the stop failed. */
    data class Error(val error: DataError) : ArrivalsContent
}

/** True when the screen is showing an answer for the stop (with or without buses). */
internal val ArrivalsContent.hasStopData: Boolean
    get() = this is ArrivalsContent.Success || this is ArrivalsContent.Empty

/** One bus as the screen shows it. */
data class ArrivalItem(
    val line: String,
    val destination: String,
    val eta: ArrivalEta,
    /** Set only when the bus is close enough to follow it on the map. */
    val followableBusId: String? = null,
)

/** When the bus arrives, already in the units the screen shows. */
sealed interface ArrivalEta {

    /** Less than a minute away. */
    data object Arriving : ArrivalEta

    /** Whole minutes left, rounded down so the screen never promises more time than there is. */
    data class Minutes(val minutes: Int) : ArrivalEta

    /** Beyond EMT's estimation horizon: more than 45 minutes, or 90 for night lines. */
    data class BeyondHorizon(val minutes: Int) : ArrivalEta

    /** EMT gives no time for this bus. */
    data object NoEstimate : ArrivalEta
}
