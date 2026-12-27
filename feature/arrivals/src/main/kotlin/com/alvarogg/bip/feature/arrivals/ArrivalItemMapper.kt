package com.alvarogg.bip.feature.arrivals

import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate

internal fun Arrival.toArrivalItem(): ArrivalItem = ArrivalItem(
    line = line,
    destination = destination,
    eta = arrivalEta(estimate = estimate, line = line),
    followableBusId = busId.takeIf { estimate.isWithin(MAX_SECONDS_TO_FOLLOW) },
)

/** Buses this close can be followed on the map: further away, EMT's meters say too little. */
internal const val MAX_SECONDS_TO_FOLLOW = 180

private fun ArrivalEstimate.isWithin(maxSeconds: Int) = this is ArrivalEstimate.InSeconds && seconds <= maxSeconds

/**
 * Under a minute is "arriving"; otherwise whole minutes rounded down (61-119 s is 1 min), so the
 * screen never promises more time than there is. Beyond EMT's horizon means more than 45 minutes,
 * or 90 for night lines (labelled "N1", "N2"...).
 */
internal fun arrivalEta(estimate: ArrivalEstimate, line: String): ArrivalEta = when (estimate) {
    is ArrivalEstimate.InSeconds ->
        if (estimate.seconds < SECONDS_PER_MINUTE) ArrivalEta.Arriving else ArrivalEta.Minutes(estimate.seconds / SECONDS_PER_MINUTE)
    ArrivalEstimate.BeyondHorizon -> ArrivalEta.BeyondHorizon(
        minutes = if (line.startsWith(NIGHT_LINE_PREFIX, ignoreCase = true)) NIGHT_HORIZON_MINUTES else DAY_HORIZON_MINUTES,
    )
    ArrivalEstimate.Unavailable -> ArrivalEta.NoEstimate
}

private const val SECONDS_PER_MINUTE = 60
private const val DAY_HORIZON_MINUTES = 45
private const val NIGHT_HORIZON_MINUTES = 90
private const val NIGHT_LINE_PREFIX = "N"
