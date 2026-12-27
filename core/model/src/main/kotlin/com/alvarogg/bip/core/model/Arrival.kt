package com.alvarogg.bip.core.model

/**
 * A bus expected at a stop.
 *
 * @property line Line label shown to riders, e.g. "27" or "N1".
 * @property destination Destination of the itinerary.
 * @property estimate When the bus is expected, as far as EMT knows.
 * @property distanceMeters Meters left to the stop along the route, or null when unknown.
 * @property busId Fleet number of the bus, which tells it apart from the next one of its line.
 * @property routeId Route the bus follows to the stop, or null when EMT does not say which one.
 */
data class Arrival(
    val line: String,
    val destination: String,
    val estimate: ArrivalEstimate,
    val distanceMeters: Int?,
    val busId: String? = null,
    val routeId: RouteId? = null,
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
