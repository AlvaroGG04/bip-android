package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.RouteDirection
import com.alvarogg.bip.core.network.dto.LineRouteDto
import com.alvarogg.bip.core.network.dto.RouteFeaturesDto

/** The directions EMT has streets for. Some lines only run in one. */
internal fun LineRouteDto.toRoutes(): Map<RouteDirection, List<Coordinates>> = mapOf(
    RouteDirection.TO_A to itinerary?.toA.toPoints(),
    RouteDirection.TO_B to itinerary?.toB.toPoints(),
).filterValues { it.size >= 2 }

/** Joins the pieces of the route; each one starts where the previous one ends. */
private fun RouteFeaturesDto?.toPoints(): List<Coordinates> {
    val points = this?.features.orEmpty()
        .flatMap { it.geometry?.coordinates.orEmpty().flatten() }
        .mapNotNull { it.toCoordinates() }
    return points.filterIndexed { index, point -> index == 0 || point != points[index - 1] }
}

internal fun List<Coordinates>.toPointsColumn(): String =
    joinToString(POINT_SEPARATOR) { "${it.latitude}$COORDINATE_SEPARATOR${it.longitude}" }

/** Empty when the column cannot be read, so the route is asked for again. */
internal fun String.toRoutePoints(): List<Coordinates> = split(POINT_SEPARATOR).map { pair ->
    val latitude = pair.substringBefore(COORDINATE_SEPARATOR).toDoubleOrNull() ?: return emptyList()
    val longitude = pair.substringAfter(COORDINATE_SEPARATOR).toDoubleOrNull() ?: return emptyList()
    Coordinates(latitude, longitude)
}

private const val POINT_SEPARATOR = " "
private const val COORDINATE_SEPARATOR = ","
