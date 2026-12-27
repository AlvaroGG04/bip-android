package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import com.alvarogg.bip.core.model.RouteDirection
import com.alvarogg.bip.core.model.RouteId
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import com.alvarogg.bip.core.network.dto.ArriveDto
import com.alvarogg.bip.core.network.dto.StopLineDto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Maps EMT's arrivals block; null when EMT sent no stop details. */
internal fun ArrivalsDataDto.toStopArrivals(): StopArrivals? {
    val info = stopInfo.firstOrNull() ?: return null
    return StopArrivals(
        stop = Stop(id = info.stopId.trim(), name = info.stopName.trim()),
        arrivals = arrivals.map { it.toArrival(info.lines) },
        coordinates = info.geometry?.toCoordinates(),
    )
}

/** EMT pads some texts with spaces. [stopLines] are the lines of the stop, which know their route. */
internal fun ArriveDto.toArrival(stopLines: List<StopLineDto> = emptyList()): Arrival = Arrival(
    line = line.trim(),
    destination = destination.trim(),
    estimate = arrivalEstimate(estimateArrive),
    distanceMeters = distanceBus?.takeIf { it >= 0 },
    busId = bus?.trim()?.takeIf { it.isNotEmpty() },
    routeId = routeId(stopLines),
)

/**
 * The bus only has the public label, so its route comes from the line of the stop with that label.
 * A stop at the end of a line lists it once per direction: then the destination decides, and if it
 * does not, there is no route rather than a wrong one.
 */
private fun ArriveDto.routeId(stopLines: List<StopLineDto>): RouteId? {
    val candidates = stopLines.filter { it.label.trim() == line.trim() }
    val stopLine = candidates.singleOrNull()
        ?: candidates.singleOrNull { it.toStopLine().destination.equals(destination.trim(), ignoreCase = true) }
        ?: return null
    val lineCode = stopLine.line?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val direction = when (stopLine.to.trim().uppercase(Locale.ROOT)) {
        "A" -> RouteDirection.TO_A
        "B" -> RouteDirection.TO_B
        else -> return null
    }
    return RouteId(lineCode, direction)
}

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
