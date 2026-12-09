package com.alvarogg.bip.core.model

/**
 * Real-time arrivals for one [stop].
 *
 * @property arrivals Buses expected at the stop; empty when no bus is expected right now.
 */
data class StopArrivals(
    val stop: Stop,
    val arrivals: List<Arrival>,
)
