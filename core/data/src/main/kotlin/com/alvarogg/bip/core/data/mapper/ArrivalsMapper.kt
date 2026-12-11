package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import com.alvarogg.bip.core.network.dto.ArriveDto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Maps EMT's arrivals block; null when EMT sent no stop details. */
internal fun ArrivalsDataDto.toStopArrivals(): StopArrivals? {
    val info = stopInfo.firstOrNull() ?: return null
    return StopArrivals(
        stop = Stop(id = info.stopId.trim(), name = info.stopName.trim()),
        arrivals = arrivals.map { it.toArrival() },
    )
}

/** EMT pads some texts with spaces. */
internal fun ArriveDto.toArrival(): Arrival = Arrival(
    line = line.trim(),
    destination = destination.trim(),
    estimate = arrivalEstimate(estimateArrive),
    distanceMeters = distanceBus?.takeIf { it >= 0 },
)

/**
 * EMT sends a code instead of a time when it has none: 999999 (documented, beyond the horizon) or
 * 888888 (seen live, no estimate). A missing, negative or other out-of-range value is no estimate.
 */
private fun arrivalEstimate(seconds: Int?): ArrivalEstimate = when {
    seconds == ArriveDto.BEYOND_HORIZON_SECONDS -> ArrivalEstimate.BeyondHorizon
    seconds == null || seconds !in 0 until ArriveDto.NO_ESTIMATE_SECONDS -> ArrivalEstimate.Unavailable
    else -> ArrivalEstimate.InSeconds(seconds)
}

/** Arrivals request for [date]: stop details and estimates, no incidents. */
internal fun arrivalsRequest(date: LocalDate, locale: Locale): ArrivalsRequestDto = ArrivalsRequestDto(
    cultureInfo = if (locale.language == SPANISH) "ES" else "EN",
    incidencesDate = date.format(DateTimeFormatter.BASIC_ISO_DATE), // yyyyMMdd
)

private const val SPANISH = "es"
