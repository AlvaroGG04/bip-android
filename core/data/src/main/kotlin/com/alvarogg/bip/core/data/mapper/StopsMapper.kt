package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopLine
import com.alvarogg.bip.core.network.dto.GeometryDto
import com.alvarogg.bip.core.network.dto.StopAroundDto
import com.alvarogg.bip.core.network.dto.StopLineDto

/**
 * Maps one stop of a stops-around answer; null when EMT sent no position for it, since a nearby
 * stop must be placeable (list distance now, map later). Uses EMT's distance, or computes it
 * from [center] when EMT left it out.
 */
internal fun StopAroundDto.toNearbyStop(center: Coordinates): NearbyStop? {
    val coordinates = geometry?.toCoordinates() ?: return null
    return NearbyStop(
        stop = Stop(id = stopId.trim(), name = stopName.trim()),
        address = address?.trim()?.takeIf { it.isNotEmpty() },
        coordinates = coordinates,
        distanceMeters = metersToPoint?.takeIf { it >= 0 } ?: center.distanceTo(coordinates),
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

internal fun GeometryDto.toCoordinates(): Coordinates? = coordinates.toCoordinates()

/** GeoJSON order: longitude first. Null when the point is incomplete. */
internal fun List<Double>.toCoordinates(): Coordinates? =
    if (size >= 2) Coordinates(latitude = this[1], longitude = this[0]) else null

private const val TERMINUS_A = "A"
