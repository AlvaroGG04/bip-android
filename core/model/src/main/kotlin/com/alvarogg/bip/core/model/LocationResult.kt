package com.alvarogg.bip.core.model

/** Outcome of asking the device where the user is. */
sealed interface LocationResult {

    /**
     * @property isApproximate True when the user only allowed approximate location, so the
     * position can be off by a few hundred meters or more.
     */
    data class Found(val coordinates: Coordinates, val isApproximate: Boolean) : LocationResult

    /** The app has no location permission. */
    data object PermissionDenied : LocationResult

    /** Location is turned off in the system settings. */
    data object Disabled : LocationResult

    /** The device could not get a position in time (e.g. indoors, no signal). */
    data object Unavailable : LocationResult
}
