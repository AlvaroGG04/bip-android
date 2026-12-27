package com.alvarogg.bip.core.model

/**
 * Real-time arrivals for one [stop].
 *
 * @property arrivals Buses expected at the stop; empty when no bus is expected right now.
 * @property coordinates Where the stop is, or null when EMT does not say.
 */
data class StopArrivals(
    val stop: Stop,
    val arrivals: List<Arrival>,
    val coordinates: Coordinates? = null,
)
