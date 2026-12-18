package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopLine
import com.alvarogg.bip.core.network.dto.StopAroundDto
import com.alvarogg.bip.core.network.dto.StopLineDto
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Maps one stop of a stops-around answer; null when EMT sent no position for it, since a nearby
 * stop must be placeable (list distance now, map later). Uses EMT's distance, or computes it
 * from [center] when EMT left it out.
 */
internal fun StopAroundDto.toNearbyStop(center: Coordinates): NearbyStop? {
    val point = geometry?.coordinates?.takeIf { it.size >= 2 } ?: return null
    // GeoJSON order: longitude first.
    val coordinates = Coordinates(latitude = point[1], longitude = point[0])
    return NearbyStop(
        stop = Stop(id = stopId.trim(), name = stopName.trim()),
        address = address?.trim()?.takeIf { it.isNotEmpty() },
        coordinates = coordinates,
        distanceMeters = metersToPoint?.takeIf { it >= 0 } ?: distanceMeters(center, coordinates),
        lines = lines.map { it.toStopLine() },
    )
}

/**
 * `to` says which terminus the line heads to from this stop. Circular lines leave one terminus
 * blank (e.g. C2: nameA "CIRCULAR 2", nameB " "), so the other one is used then.
 */
internal fun StopLineDto.toStopLine(): StopLine {
    val (towards, other) = if (to.trim().equals(TERMINUS_A, ignoreCase = true)) nameA to nameB else nameB to nameA
    return StopLine(label = label.trim(), destination = towards.trim().ifEmpty { other.trim() })
}

/** Great-circle (haversine) distance in whole meters, truncated like EMT's `metersToPoint`. */
internal fun distanceMeters(from: Coordinates, to: Coordinates): Int {
    val dLat = Math.toRadians(to.latitude - from.latitude)
    val dLon = Math.toRadians(to.longitude - from.longitude)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(from.latitude)) * cos(Math.toRadians(to.latitude)) * sin(dLon / 2) * sin(dLon / 2)
    return (2 * EARTH_RADIUS_METERS * asin(sqrt(a))).toInt()
}

private const val TERMINUS_A = "A"
private const val EARTH_RADIUS_METERS = 6_371_000.0
