package com.alvarogg.bip.core.model

/**
 * A bus expected at a stop.
 *
 * @property line Line label shown to riders, e.g. "27" or "N1".
 * @property destination Destination of the itinerary.
 * @property estimate When the bus is expected, as far as EMT knows.
 * @property distanceMeters Distance from the bus to the stop, or null when unknown.
 */
data class Arrival(
    val line: String,
    val destination: String,
    val estimate: ArrivalEstimate,
    val distanceMeters: Int?,
)

/** What EMT knows about when a bus arrives. */
sealed interface ArrivalEstimate {

    /** Estimated seconds until the bus arrives. */
    data class InSeconds(val seconds: Int) : ArrivalEstimate

    /** Too far to estimate: more than 45 minutes away, or 90 for night lines. */
    data object BeyondHorizon : ArrivalEstimate

    /** EMT gives no time for this bus. */
    data object Unavailable : ArrivalEstimate
}
