package com.alvarogg.bip.core.domain.livebus

import com.alvarogg.bip.core.model.Coordinates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteToStopTest {

    // North for 1000 m, then east for 1000 m.
    private val start = point(north = 0, east = 0)
    private val corner = point(north = 1000, east = 0)
    private val end = point(north = 1000, east = 1000)
    private val route = listOf(start, corner, end)

    @Test
    fun `the route is cut where the stop is, even if its sign is a few meters away`() {
        val toStop = routeTo(point(north = 985, east = 500))

        assertEquals(1500.0, toStop.length, 1.0)
        assertNear(point(north = 1000, east = 500), toStop.positionAt(0.0))
    }

    @Test
    fun `the meters left are measured along the streets, not in a straight line`() {
        val toStop = routeTo(point(north = 1000, east = 500))

        assertNear(point(north = 1000, east = 300), toStop.positionAt(200.0))
        assertNear(point(north = 700, east = 0), toStop.positionAt(800.0))
        assertNear(start, toStop.positionAt(1499.9))
    }

    @Test
    fun `the stretch goes from the bus to the stop through the corners in between`() {
        val stretch = routeTo(point(north = 1000, east = 500)).stretch(800.0)

        assertEquals(3, stretch.size)
        assertNear(point(north = 700, east = 0), stretch[0])
        assertNear(corner, stretch[1])
        assertNear(point(north = 1000, east = 500), stretch[2])
    }

    @Test
    fun `a bus further than the start of the route has no position`() {
        val toStop = routeTo(point(north = 1000, east = 500))

        assertNull(toStop.positionAt(1600.0))
        assertTrue(toStop.stretch(1600.0).isEmpty())
    }

    @Test
    fun `a stop far from the route is not on it`() {
        assertNull(RouteToStop.of(route, point(north = 500, east = 100)))
        assertNull(RouteToStop.of(emptyList(), start))
        assertNull(RouteToStop.of(listOf(start), start))
    }

    @Test
    fun `a circular line ends at its first stop`() {
        val circle = listOf(start, corner, end, point(north = 0, east = 1000), start)

        val toStop = checkNotNull(RouteToStop.of(circle, start))

        assertEquals(4000.0, toStop.length, 2.0)
        assertFalse(toStop.startsAtStop)
    }

    @Test
    fun `knows when the line starts at the stop`() {
        assertTrue(routeTo(point(north = 20, east = 0)).startsAtStop)
        assertFalse(routeTo(point(north = 200, east = 0)).startsAtStop)
    }

    @Test
    fun `repeated points do not break it`() {
        val toStop = checkNotNull(RouteToStop.of(listOf(start, start, corner, corner, end), end))

        assertEquals(2000.0, toStop.length, 1.0)
        assertNear(corner, toStop.positionAt(1000.0))
    }

    private fun routeTo(stop: Coordinates) = checkNotNull(RouteToStop.of(route, stop))

    private fun assertNear(expected: Coordinates, actual: Coordinates?) {
        val meters = expected.distanceTo(checkNotNull(actual))
        assertTrue("$actual is $meters m from $expected", meters <= 2)
    }

    /** Meters from Cibeles. */
    private fun point(north: Int, east: Int) = Coordinates(
        latitude = 40.42 + north / 111_195.0,
        longitude = -3.69 + east / (111_195.0 * 0.76132),
    )
}
