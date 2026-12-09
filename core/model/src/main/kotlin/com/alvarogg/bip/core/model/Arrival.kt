package com.alvarogg.bip.core.model

/**
 * A bus expected at a stop.
 *
 * @property line Line label shown to riders, e.g. "27" or "N1".
 * @property destination Destination of the itinerary.
 * @property secondsToArrival Estimated seconds until the bus arrives, or null when the bus is
 * beyond the estimation horizon (more than 45 minutes, or 90 for night lines).
 * @property distanceMeters Distance from the bus to the stop, or null when unknown.
 */
data class Arrival(
    val line: String,
    val destination: String,
    val secondsToArrival: Int?,
    val distanceMeters: Int?,
)