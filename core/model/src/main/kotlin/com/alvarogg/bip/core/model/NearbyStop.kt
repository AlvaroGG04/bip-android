package com.alvarogg.bip.core.model

/**
 * A stop near a point.
 *
 * @property address Street address of the stop, or null when unknown. Many stops share a name
 * (e.g. several "Cibeles"), so the address tells them apart.
 * @property distanceMeters Distance from the point that was searched around.
 * @property lines Lines that call at the stop.
 */
data class NearbyStop(
    val stop: Stop,
    val address: String?,
    val coordinates: Coordinates,
    val distanceMeters: Int,
    val lines: List<StopLine>,
)

/**
 * A line calling at a stop.
 *
 * @property label Line label shown to riders, e.g. "27", "N1" or "001".
 * @property destination Where the line goes from this stop.
 */
data class StopLine(
    val label: String,
    val destination: String,
)
