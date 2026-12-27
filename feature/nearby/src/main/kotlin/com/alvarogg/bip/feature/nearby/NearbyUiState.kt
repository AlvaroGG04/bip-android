package com.alvarogg.bip.feature.nearby

import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError

/** Everything the nearby stops screen shows. */
data class NearbyUiState(
    val content: NearbyContent = NearbyContent.Initial,
    /** True only while a pull-to-refresh is in progress. */
    val isRefreshing: Boolean = false,
    /** A refresh failed while stops were on screen; the screen shows it once as a snackbar. */
    val refreshError: NearbyError? = null,
    /** List or map; both show the same stops. */
    val viewMode: NearbyViewMode = NearbyViewMode.List,
    /** Marker tapped on the map, whose card is shown; null when none is. */
    val selectedStopId: String? = null,
    /** True while the stops of another area of the map are loading. */
    val isSearchingArea: Boolean = false,
    /** Ids of the saved stops: their star is filled. */
    val favoriteStopIds: Set<String> = emptySet(),
)

enum class NearbyViewMode { List, Map }

/** Where the stops on screen were searched. */
data class SearchArea(
    val center: Coordinates,
    /** Distances are measured from here, whatever the center is. */
    val userLocation: Coordinates,
    /** True when the user's position can be off by a few hundred meters. */
    val isApproximate: Boolean,
) {
    val isAroundUser: Boolean get() = center == userLocation
}

sealed interface NearbyContent {

    /** The permission has not been checked yet: lasts one frame, draws nothing. */
    data object Initial : NearbyContent

    /** No location permission; [prompt] says how to ask for it. */
    data class PermissionRequired(val prompt: PermissionPrompt) : NearbyContent

    /** Location is turned off in the system settings. */
    data object LocationDisabled : NearbyContent

    /** Waiting for the device position. */
    data object Locating : NearbyContent

    /** Position known, waiting for the stops around it. */
    data object Loading : NearbyContent

    /** Stops around the user, closest first. */
    data class Success(val stops: List<NearbyStopItem>, val area: SearchArea) : NearbyContent

    /** No stop within the search radius. */
    data class Empty(val area: SearchArea) : NearbyContent

    /** The first load failed. */
    data class Error(val error: NearbyError) : NearbyContent
}

/** The area of the answer on screen (with or without stops), which a refresh keeps; null without one. */
internal val NearbyContent.area: SearchArea?
    get() = when (this) {
        is NearbyContent.Success -> area
        is NearbyContent.Empty -> area
        else -> null
    }

/** How to ask for the location permission, following Android's recommended flow. */
enum class PermissionPrompt {
    /** Not asked yet: explain why, then show the system dialog. */
    FirstTime,

    /** Denied once: explain better and show the system dialog again. */
    Rationale,

    /** Denied for good: the system dialog no longer appears, only the app settings help. */
    OpenSettings,
}

sealed interface NearbyError {

    /** The device could not get a position in time. */
    data object LocationUnavailable : NearbyError

    /** The stops could not be loaded. */
    data class Data(val error: DataError) : NearbyError
}

/** One stop as the list shows it. */
data class NearbyStopItem(
    val stopId: String,
    val name: String,
    val address: String?,
    val coordinates: Coordinates,
    val distanceMeters: Int,
    /** Line labels, each once, in natural line order (1, 001, 2, 15, C1, N5…). */
    val lines: List<String>,
)
