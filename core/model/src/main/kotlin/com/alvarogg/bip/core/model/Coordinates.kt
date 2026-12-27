package com.alvarogg.bip.core.model

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A point on Earth in WGS84 degrees, as GPS and EMT use them. */
data class Coordinates(
    val latitude: Double,
    val longitude: Double,
) {
    /** Great-circle (haversine) distance to [other] in whole meters, truncated like EMT's `metersToPoint`. */
    fun distanceTo(other: Coordinates): Int {
        val dLat = Math.toRadians(other.latitude - latitude)
        val dLon = Math.toRadians(other.longitude - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) * sin(dLon / 2) * sin(dLon / 2)
        return (2 * EARTH_RADIUS_METERS * asin(sqrt(a))).toInt()
    }

    private companion object {
        const val EARTH_RADIUS_METERS = 6_371_000.0
    }
}
