package com.alvarogg.bip.core.domain.livebus

import com.alvarogg.bip.core.model.Coordinates
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

/**
 * The part of a line's route that ends at a stop. It turns "meters left" into a point on the street,
 * which is how the app places a bus.
 */
class RouteToStop private constructor(
    private val points: List<Coordinates>,
    /** Meters from the start of the line to each point. */
    private val metersFromStart: List<Double>,
) {
    /** Meters from the start of the line to the stop. */
    val length: Double get() = metersFromStart.last()

    /** The line starts here: buses wait at this stop, so being at it does not mean arriving. */
    val startsAtStop: Boolean get() = length <= LINE_START_METERS

    /** Null when the bus is further away than this route goes back, e.g. still on its previous trip. */
    fun positionAt(metersLeft: Double): Coordinates? = stretch(metersLeft).firstOrNull()

    /** The streets between the bus and the stop, starting at the bus; empty when it is not on the route. */
    fun stretch(metersLeft: Double): List<Coordinates> {
        val start = length - metersLeft.coerceAtLeast(0.0)
        if (start < 0) return emptyList()
        val next = metersFromStart.indexOfFirst { it > start }
        if (next <= 0) return listOf(points.last())

        val previous = next - 1
        val fraction = (start - metersFromStart[previous]) / (metersFromStart[next] - metersFromStart[previous])
        return listOf(points[previous].towards(points[next], fraction)) + points.subList(next, points.size)
    }

    companion object {
        /** A stop further than this from the route is not on it: the route is wrong or out of date. */
        const val MAX_STOP_OFFSET_METERS = 60.0

        private const val LINE_START_METERS = 50.0

        /** Two places of the route this similar in distance to the stop count as the same. */
        private const val TIE_METERS = 1.0

        /** Cuts [route] at the point closest to [stop]; null when the stop is not on it. */
        fun of(route: List<Coordinates>, stop: Coordinates): RouteToStop? {
            val passes = route.zipWithNext { from, to -> closestPoint(stop, from, to) }
            val closest = passes.minOfOrNull { it.offset } ?: return null
            if (closest > MAX_STOP_OFFSET_METERS) return null
            // A circular line starts and ends at the same stop: the bus on its way there is at the end.
            val segment = passes.indexOfLast { it.offset <= closest + TIE_METERS }

            val points = route.subList(0, segment + 1) + passes[segment].point
            val metersFromStart = points.zipWithNext { from, to -> from.metersTo(to) }.runningFold(0.0, Double::plus)
            return RouteToStop(points, metersFromStart)
        }

        private class Pass(val point: Coordinates, val offset: Double)

        private fun closestPoint(stop: Coordinates, from: Coordinates, to: Coordinates): Pass {
            val (toX, toY) = from.offsetTo(to)
            val (stopX, stopY) = from.offsetTo(stop)
            val squaredLength = toX * toX + toY * toY
            val fraction = if (squaredLength == 0.0) 0.0 else ((stopX * toX + stopY * toY) / squaredLength).coerceIn(0.0, 1.0)
            val point = from.towards(to, fraction)
            return Pass(point, offset = point.metersTo(stop))
        }
    }
}

private fun Coordinates.towards(other: Coordinates, fraction: Double) = Coordinates(
    latitude = latitude + (other.latitude - latitude) * fraction,
    longitude = longitude + (other.longitude - longitude) * fraction,
)

/** [Coordinates.distanceTo] drops the decimals, which add up over hundreds of short segments. */
private fun Coordinates.metersTo(other: Coordinates): Double = offsetTo(other).let { (x, y) -> hypot(x, y) }

/** Meters east and north, as if the Earth were flat: exact enough between points of a street. */
private fun Coordinates.offsetTo(other: Coordinates): Pair<Double, Double> = Pair(
    (other.longitude - longitude) * METERS_PER_DEGREE * cos(latitude * PI / 180),
    (other.latitude - latitude) * METERS_PER_DEGREE,
)

private const val METERS_PER_DEGREE = 6_371_000.0 * PI / 180
