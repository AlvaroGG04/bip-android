package com.alvarogg.bip.feature.arrivals

import com.alvarogg.bip.core.model.Arrival

internal fun Arrival.toArrivalItem(): ArrivalItem = ArrivalItem(
    line = line,
    destination = destination,
    eta = arrivalEta(secondsToArrival = secondsToArrival, line = line),
)

/**
 * Under a minute is "arriving"; otherwise whole minutes rounded down (61-119 s is 1 min), so the
 * screen never promises more time than there is. No estimate means the bus is beyond EMT's
 * horizon: 45 minutes, or 90 for night lines (labelled "N1", "N2"...).
 */
internal fun arrivalEta(secondsToArrival: Int?, line: String): ArrivalEta = when {
    secondsToArrival == null -> ArrivalEta.BeyondHorizon(
        minutes = if (line.startsWith(NIGHT_LINE_PREFIX, ignoreCase = true)) NIGHT_HORIZON_MINUTES else DAY_HORIZON_MINUTES,
    )
    secondsToArrival < SECONDS_PER_MINUTE -> ArrivalEta.Arriving
    else -> ArrivalEta.Minutes(secondsToArrival / SECONDS_PER_MINUTE)
}

private const val SECONDS_PER_MINUTE = 60
private const val DAY_HORIZON_MINUTES = 45
private const val NIGHT_HORIZON_MINUTES = 90
private const val NIGHT_LINE_PREFIX = "N"
