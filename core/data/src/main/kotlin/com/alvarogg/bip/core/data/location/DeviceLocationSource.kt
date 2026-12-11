package com.alvarogg.bip.core.data.location

import com.alvarogg.bip.core.model.Coordinates

/**
 * The device's location services, reduced to what [DeviceLocationRepository] decides with. Kept
 * apart from the decisions so they can be tested without Google Play services.
 *
 * The fix methods may throw: [SecurityException] if the permission was revoked, other exceptions
 * if Play services fail. The repository turns all of them into a [LocationResult][com.alvarogg.bip.core.model.LocationResult].
 */
internal interface DeviceLocationSource {

    fun permission(): LocationPermission

    /** False when location is turned off in the system settings. */
    fun isLocationEnabled(): Boolean

    /**
     * A new or recent fix, or null when none came within [timeoutMillis]. Cancelling the caller
     * cancels the request to the location services.
     */
    suspend fun currentFix(accuracy: LocationAccuracy, timeoutMillis: Long): Fix?

    /** The last fix the location services remember, however old, or null. */
    suspend fun lastFix(): Fix?
}

internal enum class LocationPermission { NONE, APPROXIMATE, PRECISE }

internal enum class LocationAccuracy {
    /** Wi-Fi and cell towers: about a block, low battery use. Emulators often cannot answer it. */
    BALANCED,

    /** GPS: meters, more battery and time to start. Needs the precise permission. */
    HIGH,
}

/** A position and how old it is, measured on a clock that ignores changes to the device time. */
internal data class Fix(val coordinates: Coordinates, val ageMillis: Long)
