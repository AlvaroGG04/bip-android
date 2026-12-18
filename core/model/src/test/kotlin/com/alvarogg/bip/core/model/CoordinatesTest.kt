package com.alvarogg.bip.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinatesTest {

    private val cibeles = Coordinates(latitude = 40.420268054530624, longitude = -3.692139136326868)

    // Positions of three stops in the live stops-around answer for Cibeles (fixture stops_around_cibeles.json).
    private val stop73 = Coordinates(latitude = 40.420142475537524, longitude = -3.692800526964468)
    private val stop161 = Coordinates(latitude = 40.42059198344461, longitude = -3.689185988636252)
    private val stop68 = Coordinates(latitude = 40.422803338874, longitude = -3.691513092828737)

    @Test
    fun `the same point is 0 m away`() {
        assertEquals(0, cibeles.distanceTo(cibeles))
    }

    @Test
    fun `matches EMT's distances around Cibeles, truncated to whole meters`() {
        // EMT's metersToPoint: 57, 252 and 286. The exact distances are 57.7, 252.6 and 286.8 m,
        // so rounding would give 58, 253 and 287.
        assertEquals(listOf(57, 252, 286), listOf(stop73, stop161, stop68).map { cibeles.distanceTo(it) })
    }

    @Test
    fun `one degree of latitude along a meridian is 111194 m`() {
        // 6,371 km Earth radius × π / 180 = 111,194.9 m.
        assertEquals(111_194, Coordinates(0.0, 0.0).distanceTo(Coordinates(1.0, 0.0)))
    }

    @Test
    fun `it is the same in both directions`() {
        listOf(stop73, stop161, stop68).forEach { stop ->
            assertEquals(cibeles.distanceTo(stop), stop.distanceTo(cibeles))
        }
    }
}
